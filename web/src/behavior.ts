// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Behavior written in code, as the desktop's Behavior: derived values, operations, reactions and conversions, with
// the same names. Java EMF runs it through setting, invocation and conversion delegates; Sapwood keeps behavior on
// the class, so installing a behavior makes a package's classes create objects of a class that asks it for derived
// values and operations, and gives the package's factory the conversions. Reactions run on the document's commands.
import {
  BasicEObject,
  create,
  EClass,
  EDataType,
  EEnum,
  EOperation,
  EPackage,
  setInstanceConstructor,
  type EList,
  type EObject,
  type EStructuralFeature,
  type Notification,
} from "@emf-sapwood/core";
import type { Command, EditingDomain } from "@emf-sapwood/edit";
import { ObjectAction } from "./actions.ts";
import { domainAnnotation } from "./annotations.ts";
import { builtInConversion } from "./days.ts";
import { canAskFor, operationName } from "./operations.ts";
import { ModelPath } from "./path.ts";
import { classesIn, connectPackages, factoryOf, modelPackages, superPackage } from "./packages.ts";

/** How a data type's values are stored as text: parsed from and formatted to the text saved in a model file. */
export interface Conversion {
  readonly parse: (text: string) => unknown;
  readonly format: (value: unknown) => string;
}

/**
 * What follows a change to a feature: a command to run after it, in the same undo step, or null for nothing.
 * `change` is the notification of the change.
 */
export type Reaction = (domain: EditingDomain, object: EObject, change: Notification) => Command | null;

/** A new object's initial value for a feature, from the object and the object it is made in (null if not known). */
export type Initial = (object: EObject, parent: EObject | null) => unknown;

/** Narrows the values offered for an object's feature, chosen from those that would otherwise be, null among them. */
export type Choices = (object: EObject, offered: readonly unknown[]) => readonly unknown[] | null;

/** An operation's implementation: what it does to an object with its arguments, in parameter order, and returns. */
export type Invocation = (object: EObject, args: unknown[]) => unknown;

/** Sets a derived feature's value on an object by changing what it is computed from; null for none. */
export type Assign = (object: EObject, value: unknown) => void;

interface Derived {
  readonly compute: (object: EObject) => unknown;
  readonly paths: readonly ModelPath[];
  readonly assign: Assign | null;
}

/** The behavior installed for each package. */
const installed = new Map<EPackage, Behavior>();

/** The conversions a behavior gave a factory, so installing another removes only those. */
const conversionsInstalled = new WeakSet<object>();
/** What each new object still being filled in will be created in. */
const parents = new WeakMap<EObject, WeakRef<EObject>>();

/**
 * Behavior that the model runs, written in code: derived values and conversions.
 *
 * A derived value is computed by a function of the object, and declares the paths it is computed from, so what
 * watches the derived feature is told when any of them changes, as a `dependsOn` annotation does:
 *
 * ```ts
 * const behavior = Behavior.create()
 *   .derived(bookCount, (writer) => (writer.eGet(books) as EList<EObject>).size, "books");
 * ```
 *
 * {@link install} puts it in place for a package. Sapwood keeps behavior on the class, not in delegates, so:
 * - Install a behavior before its objects are made: a document given one installs it before it opens, and objects
 *   made earlier don't compute.
 * - A class with generated code keeps it: installing reports each derived value registered for one as having no
 *   effect, as the desktop does for generated code without a delegate.
 *
 * A registration belongs to its feature, so subclasses inherit it. Installing another behavior for the same package
 * replaces it.
 */
export class Behavior {
  readonly #derived = new Map<EStructuralFeature, Derived>();
  readonly #conversions = new Map<EDataType, Conversion>();
  readonly #operations = new Map<EOperation, Invocation>();
  readonly #reactions = new Map<EStructuralFeature, Reaction[]>();
  readonly #initials = new Map<EStructuralFeature, Initial>();
  readonly #editable = new Map<EStructuralFeature, ((object: EObject) => boolean)[]>();
  readonly #choices = new Map<EStructuralFeature, Choices[]>();

  private constructor() {}

  /** A behavior with nothing registered. */
  static create(): Behavior {
    return new Behavior();
  }

  /**
   * Computes a derived feature with a function, and declares the paths it is computed from, in the `dependsOn`
   * syntax (see {@link ModelPath}). Without paths, a `dependsOn` annotation on the feature says what it reads, if
   * it has one. A many-valued feature's function returns an array or another iterable.
   *
   * With `assign`, the feature can also be set: the function changes the features it is computed from, so forms offer
   * it as a field, a document sets it as one undoable command, and a form shows it as required if one of those is.
   * A many-valued feature is set as a whole, to an array.
   * @throws Error if the feature is not derived, a path can't be read, or it is to be set and isn't changeable
   */
  derived(
    feature: EStructuralFeature, compute: (object: EObject) => unknown, dependsOn?: string | null,
    assign: Assign | null = null,
  ): this {
    if (!feature.derived) {
      throw new Error(`${name(feature)} is not derived`);
    }
    const owner = feature.eContainingClass;
    if (owner === null) {
      throw new Error(`${name(feature)} belongs to no class`);
    }
    if (assign !== null && !feature.changeable) {
      throw new Error(`${name(feature)} is not changeable, so it can't be set`);
    }
    const paths = dependsOn === undefined || dependsOn === null || dependsOn.trim() === ""
      ? []
      : ModelPath.parseList(owner, dependsOn);
    this.#derived.set(feature, { compute, paths, assign });
    return this;
  }

  /**
   * Implements an operation with a function. Each operation is also an object action (see {@link getActions}).
   * @throws Error if the operation belongs to no class
   */
  operation(operation: EOperation, invocation: Invocation): this {
    if (operation.eContainingClass === null) {
      throw new Error(`${operation.name} belongs to no class`);
    }
    this.#operations.set(operation, invocation);
    return this;
  }

  /**
   * Adds a reaction to changes of a feature, of any object that has it. Reactions run after a command the document
   * runs, as part of it, and not for changes that come in from elsewhere, such as Update on a shared model.
   */
  react(feature: EStructuralFeature, reaction: Reaction): this {
    const registered = this.#reactions.get(feature);
    if (registered === undefined) {
      this.#reactions.set(feature, [reaction]);
    } else {
      registered.push(reaction);
    }
    return this;
  }

  /**
   * Gives new objects that have a feature an initial value. Registering another for the same feature replaces it.
   * @throws Error if the feature can't be set
   */
  initial(feature: EStructuralFeature, initial: Initial): this {
    if (feature.derived || !feature.changeable) {
      throw new Error(`${name(feature)} can't be set, so it has no initial value`);
    }
    this.#initials.set(feature, initial);
    return this;
  }

  /**
   * Sets the initial values registered for a new object's features, except those it already has, and returns the
   * features set.
   * @throws Error if a many-valued feature's initial value isn't an array or another iterable
   */
  initialize(object: EObject, parent: EObject | null = null): EStructuralFeature[] {
    const set: EStructuralFeature[] = [];
    if (parent !== null) {
      parents.set(object, new WeakRef(parent));
    }
    for (const feature of object.eClass().eAllStructuralFeatures) {
      const initial = this.#initials.get(feature);
      if (initial === undefined || object.eIsSet(feature)) {
        continue;
      }
      const value = initial(object, parent);
      if (value === null || value === undefined) {
        continue;
      }
      if (feature.many) {
        if (typeof value === "string" || typeof (value as Iterable<unknown>)[Symbol.iterator] !== "function") {
          throw new Error(`${name(feature)} is many-valued, so its initial value must be an array or another iterable`);
        }
        const values = [...(value as Iterable<unknown>)];
        if (values.length === 0) {
          continue;
        }
        object.eSet(feature, values);
      } else {
        object.eSet(feature, value);
      }
      set.push(feature);
    }
    return set;
  }

  /** Lets an object's feature be changed only while a condition holds of the object. All must hold. */
  editable(feature: EStructuralFeature, when: (object: EObject) => boolean): this {
    const registered = this.#editable.get(feature);
    if (registered === undefined) {
      this.#editable.set(feature, [when]);
    } else {
      registered.push(when);
    }
    return this;
  }

  /** Whether every condition registered for a feature holds of an object: true if none is. */
  canEdit(object: EObject, feature: EStructuralFeature): boolean {
    return (this.#editable.get(feature) ?? []).every((when) => when(object));
  }

  /** Narrows the values offered for a feature, of any object that has it, in the order they were added. */
  choices(feature: EStructuralFeature, narrow: Choices): this {
    const registered = this.#choices.get(feature);
    if (registered === undefined) {
      this.#choices.set(feature, [narrow]);
    } else {
      registered.push(narrow);
    }
    return this;
  }

  /** The values to offer for an object's feature: those given, narrowed by what is registered for it. */
  getChoices(object: EObject, feature: EStructuralFeature, offered: readonly unknown[]): unknown[] {
    let narrowed = offered;
    for (const narrow of this.#choices.get(feature) ?? []) {
      narrowed = narrow(object, narrowed) ?? [];
    }
    return [...narrowed];
  }

  /**
   * Stores a data type's values as text with functions, where Sapwood doesn't convert them itself.
   * @throws Error if the type is an enumeration, which is stored by its literals
   */
  conversion<T>(type: EDataType, parse: (text: string) => T, format: (value: T) => string): this {
    if (type instanceof EEnum) {
      throw new Error(`${type.name} is an enumeration, stored by its literals`);
    }
    this.#conversions.set(type, { parse, format: (value) => format(value as T) });
    return this;
  }

  /** The data types this behavior converts. */
  getConvertedTypes(): Set<EDataType> {
    return new Set(this.#conversions.keys());
  }

  /** The derived features this behavior computes. */
  getDerivedFeatures(): Set<EStructuralFeature> {
    return new Set(this.#derived.keys());
  }

  /** The paths a derived feature's function declared, or none. */
  getDependencies(feature: EStructuralFeature): ModelPath[] {
    return [...(this.#derived.get(feature)?.paths ?? [])];
  }

  /** Whether a derived feature has a function to set it. */
  isAssignable(feature: EStructuralFeature): boolean {
    return (this.#derived.get(feature)?.assign ?? null) !== null;
  }

  /**
   * Sets a derived feature of an object with its function.
   * @throws Error if no function sets it
   */
  assign(object: EObject, feature: EStructuralFeature, value: unknown): void {
    const assign = this.#derived.get(feature)?.assign ?? null;
    if (assign === null) {
      throw new Error(`No function sets ${name(feature)}`);
    }
    assign(object, feature.many ? [...((value ?? []) as Iterable<unknown>)] : value ?? null);
  }

  /** The reactions to changes of a feature, in the order they were added; empty if none. */
  getReactions(feature: EStructuralFeature): Reaction[] {
    return [...(this.#reactions.get(feature) ?? [])];
  }

  /** Whether a feature has a reaction. */
  hasReactionsTo(feature: EStructuralFeature): boolean {
    return this.#reactions.has(feature);
  }

  /** Whether any feature has a reaction. */
  hasReactions(): boolean {
    return this.#reactions.size > 0;
  }

  /** The operations that have a function, in the order they were registered. */
  getOperations(): EOperation[] {
    return [...this.#operations.keys()];
  }

  /** Whether this behavior implements an operation. */
  implements(operation: EOperation): boolean {
    return this.#operations.has(operation);
  }

  /**
   * Runs an operation's function, as `eInvoke` does once the behavior is installed.
   * @throws Error if no function implements it
   */
  invoke(object: EObject, operation: EOperation, args: readonly unknown[] = []): unknown {
    const invocation = this.#operations.get(operation);
    if (invocation === undefined) {
      throw new Error(`No function implements ${operationName(operation)}`);
    }
    return invocation(object, [...args]);
  }

  /** An object action for each operation whose parameters can be asked for, in the order they were registered. */
  getActions(): ObjectAction[] {
    return this.getOperations().filter(canAskFor).map((operation) => ObjectAction.forOperation(operation));
  }

  /** Whether this behavior computes a feature. */
  computes(feature: EStructuralFeature): boolean {
    return this.#derived.has(feature);
  }

  /**
   * Computes a derived feature of an object with its function.
   * @throws Error if no function computes it
   */
  compute(object: EObject, feature: EStructuralFeature): unknown {
    const registered = this.#derived.get(feature);
    if (registered === undefined) {
      throw new Error(`No function computes ${name(feature)}`);
    }
    return registered.compute(object);
  }

  /**
   * Whether an object can compute this behavior's derived values and run its operations: false only for a dynamic
   * object made before a behavior was installed for its class, which reads its stored values instead.
   */
  isComputedBy(object: EObject): boolean {
    return object instanceof BehaviorEObject || Object.getPrototypeOf(object) !== BasicEObject.prototype;
  }

  /**
   * The object that contains another or, for a new one still being filled in, that it will be created in: what
   * {@link initialize} was last given. Null if there is none. {@link Choices} and derived values of a new object use it
   * to find where the object will be.
   */
  static parentOf(object: EObject): EObject | null {
    return object.eContainer() ?? parents.get(object)?.deref() ?? null;
  }

  /** The behavior installed for an object's class, or null. */
  static of(objectOrClass: EObject | EClass | null): Behavior | null {
    if (objectOrClass === null) {
      return null;
    }
    const eClass = objectOrClass instanceof EClass ? objectOrClass : objectOrClass.eClass();
    for (const each of [eClass, ...eClass.eAllSuperTypes]) {
      const found = installedFor(each.ePackage);
      if (found !== null) {
        return found;
      }
    }
    return null;
  }

  /**
   * Installs this behavior for a package, its subpackages and the other packages of its model that it registers
   * something for, or, without one, for every package its registrations belong to. Returns what has no effect, such as
   * a derived value of a class with generated code.
   */
  install(ePackage?: EPackage): string[] {
    const problems: string[] = [];
    const packages = ePackage === undefined ? this.#packages() : [ePackage, ...this.#othersOf(ePackage)];
    for (const each of packages) {
      connectPackages(each);
      installed.set(each, this);
      this.#install(each, problems);
    }
    return problems;
  }

  /** The packages of a package's model that this registers something for, outside the package itself. */
  #othersOf(ePackage: EPackage): EPackage[] {
    const model = modelPackages(ePackage);
    return [...this.#packages()].filter((each) => model.includes(each) && !isWithin(each, ePackage));
  }

  /**
   * Removes the behavior installed for a package, and for the other packages of its model that it was installed for:
   * their classes create plain objects again, and their conversions go.
   */
  static uninstall(ePackage: EPackage): void {
    const behavior = installed.get(ePackage);
    for (const each of modelPackages(ePackage)) {
      if (each === ePackage || isWithin(each, ePackage) || (behavior !== undefined && installed.get(each) === behavior)) {
        Behavior.#uninstall(each);
      }
    }
  }

  static #uninstall(ePackage: EPackage): void {
    installed.delete(ePackage);
    for (const eClass of classesIn(ePackage)) {
      if (isConcrete(eClass) && create(eClass) instanceof BehaviorEObject) {
        setInstanceConstructor(eClass, null);
      }
    }
    const factory = factoryOf(ePackage);
    for (const type of dataTypesOf(ePackage)) {
      if (conversionsInstalled.has(type)) {
        factory?.setConversion(type, builtInConversion(type));
        conversionsInstalled.delete(type);
      }
    }
  }

  /** Whether this behavior computes a feature or implements an operation of a class in a package or its subpackages. */
  declaresAny(ePackage: EPackage): boolean {
    for (const member of [...this.#derived.keys(), ...this.#operations.keys()]) {
      for (let p: EPackage | null = member.eContainingClass?.ePackage ?? null; p !== null; p = superPackage(p)) {
        if (p === ePackage) {
          return true;
        }
      }
    }
    return false;
  }

  /** A derived feature's value for an object, checked: a many-valued one is a read-only list. @internal */
  value(object: EObject, feature: EStructuralFeature): unknown {
    const value = this.compute(object, feature);
    if (!feature.many) {
      return value ?? null;
    }
    if (value === null || value === undefined) {
      return new ComputedList([]);
    }
    if (typeof value === "string" || typeof (value as Iterable<unknown>)[Symbol.iterator] !== "function") {
      throw new Error(`The function for ${name(feature)} must return an array or another iterable`);
    }
    return new ComputedList([...(value as Iterable<unknown>)]);
  }

  #packages(): EPackage[] {
    const packages = new Set<EPackage>();
    for (const member of [...this.#derived.keys(), ...this.#operations.keys(), ...this.#reactions.keys(),
      ...this.#initials.keys(), ...this.#editable.keys(), ...this.#choices.keys()]) {
      const ePackage = member.eContainingClass?.ePackage ?? null;
      if (ePackage !== null) {
        packages.add(ePackage);
      }
    }
    for (const type of this.#conversions.keys()) {
      if (type.ePackage !== null) {
        packages.add(type.ePackage);
      }
    }
    return [...packages];
  }

  #install(ePackage: EPackage, problems: string[]): void {
    for (const eClass of classesIn(ePackage)) {
      const computed = eClass.eAllStructuralFeatures.filter((feature) => this.#derived.has(feature));
      const implemented = eClass.eAllOperations.filter((operation) => this.#operations.has(operation));
      if (computed.length + implemented.length === 0 || !isConcrete(eClass)) {
        continue;
      }
      const probe = create(eClass);
      if (probe instanceof BehaviorEObject) {
        continue;
      }
      if (Object.getPrototypeOf(probe) !== BasicEObject.prototype) {
        for (const feature of computed) {
          problems.push(`${eClass.name}.${feature.name} is computed by ${eClass.name}'s generated code, so its`
            + " function has no effect");
        }
        for (const operation of implemented) {
          problems.push(`${eClass.name}.${operation.name}() is implemented by ${eClass.name}'s generated code, so`
            + " its function has no effect");
        }
        continue;
      }
      setInstanceConstructor(eClass, BehaviorEObject);
    }
    const factory = factoryOf(ePackage);
    for (const type of ePackage.eClassifiers.toArray().filter(isConvertible)) {
      const conversion = this.#conversions.get(type);
      if (conversion !== undefined) {
        factory?.setConversion(type, {
          createFromString: (literal) => conversion.parse(literal),
          convertToString: (value) => conversion.format(value),
        });
        conversionsInstalled.add(type);
      } else if (conversionsInstalled.has(type)) {
        factory?.setConversion(type, builtInConversion(type));
        conversionsInstalled.delete(type);
      }
    }
    for (const subpackage of ePackage.eSubpackages) {
      this.#install(subpackage, problems);
    }
  }
}

/** Whether an object's derived feature can be set, by the behavior installed for it. @internal */
export function isAssignable(object: EObject, feature: EStructuralFeature): boolean {
  return feature.derived && (Behavior.of(object)?.isAssignable(feature) ?? false);
}

/**
 * The object's own features that setting a feature changes: for a derived one that can be set, those among the paths
 * it is computed from; else the feature itself.
 * @internal
 */
export function storedIn(object: EObject, feature: EStructuralFeature): EStructuralFeature[] {
  if (!isAssignable(object, feature)) {
    return [feature];
  }
  const stored = derivedDependencies(feature).flatMap((path) => {
    const step = path.steps[0];
    return path.steps.length === 1 && step.kind === "feature" ? [step.feature] : [];
  });
  return stored.length === 0 ? [feature] : stored;
}

/** Sets a feature, or unsets it for null, by its function if it is a derived one that can be set. @internal */
export function setValue(object: EObject, feature: EStructuralFeature, value: unknown): void {
  if (isAssignable(object, feature)) {
    Behavior.of(object)!.assign(object, feature, value);
  } else if (value === null || value === undefined) {
    object.eUnset(feature);
  } else {
    object.eSet(feature, value);
  }
}

/**
 * The paths a derived feature is computed from: those its behavior's function declared, else its `dependsOn`
 * annotation's, else none. The dependency engine follows them where a path reaches the derived feature.
 */
export function derivedDependencies(feature: EStructuralFeature): ModelPath[] {
  if (!feature.derived || feature.eContainingClass === null) {
    return [];
  }
  const declared = Behavior.of(feature.eContainingClass)?.getDependencies(feature) ?? [];
  if (declared.length > 0) {
    return declared;
  }
  const dependsOn = domainAnnotation(feature, "dependsOn");
  if (dependsOn === null || dependsOn.trim() === "") {
    return [];
  }
  try {
    return ModelPath.parseList(feature.eContainingClass, dependsOn);
  } catch {
    return []; // the model file check reports a path it can't read
  }
}

/** An object whose class's installed behavior computes derived values. */
class BehaviorEObject extends BasicEObject {
  protected override eDerivedGet(id: number, feature: EStructuralFeature): unknown {
    const behavior = Behavior.of(this);
    if (behavior !== null && behavior.computes(feature)) {
      return behavior.value(this, feature);
    }
    return super.eDerivedGet(id, feature);
  }

  protected override eDerivedInvoke(id: number, operation: EOperation, args: readonly unknown[]): unknown {
    const behavior = Behavior.of(this);
    if (behavior !== null && behavior.implements(operation)) {
      return behavior.invoke(this, operation, args);
    }
    return super.eDerivedInvoke(id, operation, args);
  }
}

/** A many-valued derived feature's values, which can't be changed. */
class ComputedList<T> implements EList<T> {
  readonly #items: readonly T[];

  constructor(items: readonly T[]) {
    this.#items = items;
  }

  get size(): number {
    return this.#items.length;
  }

  get(index: number): T {
    if (index < 0 || index >= this.#items.length) {
      throw new RangeError(`index ${index} is out of bounds for size ${this.#items.length}`);
    }
    return this.#items[index];
  }

  contains(value: T): boolean {
    return this.#items.includes(value);
  }

  indexOf(value: T): number {
    return this.#items.indexOf(value);
  }

  toArray(): T[] {
    return [...this.#items];
  }

  [Symbol.iterator](): Iterator<T> {
    return this.#items[Symbol.iterator]();
  }

  add(): boolean { return unchangeable(); }
  addAt(): void { unchangeable(); }
  addAll(): boolean { return unchangeable(); }
  addAllAt(): boolean { return unchangeable(); }
  set(): T { return unchangeable(); }
  remove(): boolean { return unchangeable(); }
  removeAt(): T { return unchangeable(); }
  removeAll(): boolean { return unchangeable(); }
  move(): T { return unchangeable(); }
  clear(): void { unchangeable(); }
}

function unchangeable(): never {
  throw new Error("A derived value can't be changed");
}

function isWithin(ePackage: EPackage, outer: EPackage): boolean {
  for (let p: EPackage | null = ePackage; p !== null; p = superPackage(p)) {
    if (p === outer) {
      return true;
    }
  }
  return false;
}

function installedFor(ePackage: EPackage | null): Behavior | null {
  for (let p = ePackage; p !== null; p = superPackage(p)) {
    const found = installed.get(p);
    if (found !== undefined) {
      return found;
    }
  }
  return null;
}

function dataTypesOf(ePackage: EPackage): EDataType[] {
  return ePackage.eClassifiers.toArray().filter(isConvertible);
}

function isConvertible(classifier: unknown): classifier is EDataType {
  return classifier instanceof EDataType && !(classifier instanceof EEnum);
}

function isConcrete(eClass: EClass): boolean {
  return !eClass.abstract && !eClass.interface;
}

function name(feature: EStructuralFeature): string {
  return `${feature.eContainingClass?.name ?? "?"}.${feature.name}`;
}

