// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Paths through a model, as the desktop's ModelPath: `author.name`, `^.name`, `^(Library).name`, `parent*`, `^*`, `~item`.
import { EClass, EcorePackage, EReference, type EObject, type EStructuralFeature } from "@emf-sapwood/core";
import { knownValue } from "./known.ts";
import { hasFeature, items } from "./annotations.ts";
import { IncomingReferences } from "./incoming.ts";
import { classesIn, packagesAround } from "./packages.ts";

/** A step that follows a feature: for the last step, the feature watched. */
export interface FeatureStep {
  readonly kind: "feature";
  readonly feature: EStructuralFeature;
  /** Whether the reference is followed any number of times. */
  readonly repeated: boolean;
}

/** A step to the object's container, `^`, optionally of a class, `^(Library)`. */
export interface ContainerStep {
  readonly kind: "container";
  /** The class the container must be, or null for any container. */
  readonly type: EClass | null;
  /** Whether it goes on to every object that contains the object, directly or not. */
  readonly repeated: boolean;
}

/** A step to the objects that refer to the object, `~item`: from a book, the loans whose `item` it is. */
export interface IncomingStep {
  readonly kind: "incoming";
  /** The reference they refer to it with, which has no opposite. */
  readonly reference: EReference;
  /** The class they must be, or null for any that has the reference. */
  readonly type: EClass | null;
  /** Whether it is followed any number of times. */
  readonly repeated: boolean;
}

export type Step = FeatureStep | ContainerStep | IncomingStep;

/** The class of the objects a step reaches, or null if it reaches values, or containers of any class. */
export function reachedBy(step: Step): EClass | null {
  if (step.kind === "feature") {
    return step.feature instanceof EReference ? step.feature.eReferenceType : null;
  }
  return step.kind === "container" ? step.type : step.type ?? step.reference.eContainingClass;
}

/** Whether a name in a list of features, such as a table's columns, is a path rather than a feature's name. */
export function isPath(name: string): boolean {
  const text = name.trim();
  return text.includes(".") || text.startsWith("^") || text.startsWith("~");
}

/** Whether a step can reach more than one object or value from one object. */
export function isMany(step: Step): boolean {
  return step.kind === "feature" ? step.repeated || step.feature.many : step.kind === "incoming" || step.repeated;
}

/** Whether a container step goes on to `container`. */
export function accepts(step: ContainerStep, container: EObject | null): container is EObject {
  return container !== null && (step.type === null || step.type.isInstance(container));
}

function stepText(step: Step): string {
  if (step.kind === "feature") {
    return `${step.feature.name}${step.repeated ? "*" : ""}`;
  }
  if (step.kind === "incoming") {
    return `~${step.reference.name}${step.type === null ? "" : `(${step.type.name})`}${step.repeated ? "*" : ""}`;
  }
  return `^${step.type === null ? "" : `(${step.type.name})`}${step.repeated ? "*" : ""}`;
}

/** A path through a model, from objects of one class. */
export class ModelPath {
  readonly steps: readonly Step[];

  constructor(steps: readonly Step[]) {
    if (steps.length === 0) {
      throw new Error("A path needs a step");
    }
    this.steps = [...steps];
  }

  /**
   * Reads one path, such as `author.name` or `^(Library).name`, from objects of a class.
   * @throws Error with a message that names the problem
   */
  static parse(eClass: EClass, text: string): ModelPath {
    return parse(eClass, text);
  }

  /**
   * Reads paths separated by commas, such as `"first, last"`.
   * @throws Error if there is none, or one is wrong; the message starts with the path, as in `In 'first.length', ...`
   */
  static parseList(eClass: EClass, spec: string): ModelPath[] {
    const paths: ModelPath[] = [];
    for (const raw of spec.split(",")) {
      const text = raw.trim();
      if (text !== "") {
        try {
          paths.push(parse(eClass, text));
        } catch (e) {
          throw new Error(`In '${text}', ${(e as Error).message}`, { cause: e });
        }
      }
    }
    if (paths.length === 0) {
      throw new Error(`No paths in '${spec}'`);
    }
    return paths;
  }

  /** The last step. */
  get last(): Step {
    return this.steps[this.steps.length - 1];
  }

  /** Whether every step but the last reaches one object at most. */
  get isSingleBeforeLast(): boolean {
    return this.steps.slice(0, -1).every((step) => !isMany(step));
  }

  /**
   * Follows the path from an object as the model is now: the values of the last feature (a many-valued feature's
   * values one by one), or the objects a last container step reaches, each once.
   */
  reach(object: EObject): unknown[] {
    let current: unknown[] = [object];
    for (const step of this.steps) {
      const next = new Set<unknown>();
      const seen = new Set<EObject>();
      for (const value of current) {
        if (isEObject(value)) {
          follow(step, value, next, seen);
        }
      }
      current = [...next];
    }
    return current;
  }

  toString(): string {
    return this.steps.map(stepText).join(".");
  }
}

/** Whether a value is a model object. */
export function isEObject(value: unknown): value is EObject {
  return typeof value === "object" && value !== null && typeof (value as EObject).eClass === "function";
}

/**
 * Adds what one step reaches from one object: the values of a feature (a many-valued feature's values one by one), or
 * the container, or the objects that refer to it. A repeated step adds the object itself too, then what it reaches again from each object it reached,
 * once each.
 */
export function follow(step: Step, from: EObject, into: Set<unknown>, seen: Set<EObject>): void {
  if (step.kind === "container") {
    if (!step.repeated) {
      if (accepts(step, from.eContainer())) {
        into.add(from.eContainer());
      }
      return;
    }
    for (let object: EObject | null = from; object !== null && !seen.has(object); object = object.eContainer()) {
      seen.add(object);
      if (step.type === null || step.type.isInstance(object)) {
        into.add(object);
      }
    }
    return;
  }
  if (step.repeated) {
    if (seen.has(from)) {
      return;
    }
    seen.add(from);
    into.add(from);
  }
  if (step.kind === "incoming") {
    for (const source of IncomingReferences.to(from, step.reference)) {
      if (step.type !== null && !step.type.isInstance(source)) {
        continue;
      }
      if (step.repeated) {
        follow(step, source, into, seen);
      } else {
        into.add(source);
      }
    }
    return;
  }
  if (!hasFeature(from.eClass(), step.feature)) {
    return; // reached through a subclass's reference, or an object of another class
  }
  let value: unknown;
  try {
    value = knownValue(from, step.feature);
  } catch {
    return;
  }
  for (const element of step.feature.many ? items(value) : value === null || value === undefined ? [] : [value]) {
    if (!step.repeated) {
      into.add(element);
    } else if (isEObject(element)) {
      follow(step, element, into, seen);
    }
  }
}

function parse(start: EClass, text: string): ModelPath {
  const steps: Step[] = [];
  // The classes the next step starts from; empty after an attribute.
  let current: Set<EClass> = new Set([start]);
  let previous: string | null = null;
  for (const raw of text.split(".")) {
    let name = raw.trim();
    if (current.size === 0) {
      throw new Error(`'${previous}' is not a reference to an object, so '.${name}' cannot follow it`);
    }
    const repeated = name.endsWith("*");
    if (repeated) {
      name = name.slice(0, -1).trim();
    }
    if (name.startsWith("^")) {
      const step = containerStep(name, repeated, current);
      steps.push(step);
      current = step.type !== null ? new Set([step.type]) : repeated ? withAncestors(current) : containersOf(current);
    } else if (name.startsWith("~")) {
      const step = incomingStep(name, repeated, current);
      steps.push(step);
      current = new Set([reachedBy(step)!]);
    } else {
      const step = featureStep(name, repeated, current);
      steps.push(step);
      current = step.feature instanceof EReference && step.feature.eReferenceType !== null
        ? new Set([step.feature.eReferenceType])
        : new Set();
    }
    previous = raw.trim();
  }
  return new ModelPath(steps);
}

function featureStep(name: string, repeated: boolean, from: Set<EClass>): FeatureStep {
  if (name === "") {
    throw new Error("a step is empty");
  }
  let feature: EStructuralFeature | null = null;
  for (const eClass of from) {
    const found = eClass.getEStructuralFeature(name);
    if (found === null) {
      throw new Error(from.size === 1 ? `${eClass.name} has no feature '${name}'` : missing(name, from));
    }
    if (feature !== null && feature !== found) {
      throw new Error(missing(name, from));
    }
    feature = found;
  }
  const reference = feature instanceof EReference ? feature : null;
  if (repeated && !(reference?.eReferenceType && hasFeature(reference.eReferenceType, reference))) {
    throw new Error(`'${name}*' repeats a reference, but ${name} is not a reference that its own values have`);
  }
  return { kind: "feature", feature: feature!, repeated };
}

function missing(name: string, from: Set<EClass>): string {
  return `the classes reached here (${names(from)}) don't all have the same feature '${name}'; name the one you mean, ` +
    `as in ^(${[...from][0].name}).${name}`;
}

function containerStep(name: string, repeated: boolean, from: Set<EClass>): ContainerStep {
  const rest = name.slice(1).trim();
  const containers = repeated ? withAncestors(from) : containersOf(from);
  if (!repeated && containers.size === 0) {
    throw new Error(`${names(from)} ${from.size === 1 ? "is" : "are"} never contained, so '^' reaches nothing`);
  }
  if (rest === "") {
    return { kind: "container", type: null, repeated };
  }
  if (!rest.startsWith("(") || !rest.endsWith(")")) {
    throw new Error(`'^${rest}' should be '^' or '^(Class)'`);
  }
  const className = rest.slice(1, -1).trim();
  for (const container of containers) {
    if (container.name === className) {
      return { kind: "container", type: container, repeated };
    }
  }
  for (const container of containersWith(from, true)) {
    if (container.name === className) {
      return { kind: "container", type: container, repeated }; // it holds only some subclasses
    }
  }
  throw new Error(`no ${className} can contain ${names(from)}; what can is ${names(containers)}`);
}

function incomingStep(text: string, repeated: boolean, from: Set<EClass>): IncomingStep {
  let name = text.slice(1).trim();
  let className: string | null = null;
  const open = name.indexOf("(");
  if (open >= 0) {
    if (!name.endsWith(")")) {
      throw new Error(`'~${name}' should be '~reference' or '~reference(Class)'`);
    }
    className = name.slice(open + 1, -1).trim();
    name = name.slice(0, open).trim();
  }
  if (name === "") {
    throw new Error("'~' needs the name of a reference, as in '~item'");
  }
  const all = [...classesInScope(from)].flatMap((each) => items(each.eReferences) as EReference[])
    .filter((reference) => [...from].every((each) => canReferTo(reference, each)));
  const named = all.filter((reference) => reference.name === name);
  if (named.length === 0) {
    const others = new Set(all.filter((each) => incomingProblem(each) === null).map((each) => each.name));
    throw new Error(`no reference '${name}' can refer to ${names(from)}` +
      (others.size === 0 ? "" : `; what can is ${[...others].join(", ")}`));
  }
  const owners = names(new Set(named.map((each) => each.eContainingClass!)));
  let reference: EReference | undefined;
  let type: EClass | null = null;
  if (className !== null) {
    type = [...classesInScope(from)].find((each) => each.name === className) ?? null;
    reference = named.find((each) => type !== null && hasFeature(type, each));
    if (reference === undefined) {
      throw new Error(`no ${className} has a reference '${name}' to ${names(from)}; what has is ${owners}`);
    }
  } else if (named.length > 1) {
    throw new Error(`more than one class refers to ${names(from)} with '${name}' (${owners}); name the one you mean, ` +
      `as in ~${name}(${named[0].eContainingClass!.name})`);
  } else {
    reference = named[0];
  }
  const problem = incomingProblem(reference);
  if (problem !== null) {
    throw new Error(problem);
  }
  const step: IncomingStep = { kind: "incoming", reference, type, repeated };
  if (repeated && !canReferTo(reference, reachedBy(step)!)) {
    throw new Error(`'${stepText(step)}' repeats a step, but nothing refers to a ${reachedBy(step)!.name} with '${name}'`);
  }
  return step;
}

function canReferTo(reference: EReference, eClass: EClass): boolean {
  const type = reference.eReferenceType;
  return type !== null
    && (type === EcorePackage.getEClassifier("EObject") || type.isSuperTypeOf(eClass) || eClass.isSuperTypeOf(type));
}

/** Why a reference can't be followed back, or null. */
function incomingProblem(reference: EReference): string | null {
  const name = `${reference.eContainingClass!.name}.${reference.name}`;
  if (reference.containment) {
    return `${name} contains the object, so use '^'`;
  }
  if (reference.eOpposite !== null) {
    return `${name} has an opposite, so use '${reference.eOpposite.name}'`;
  }
  if (reference.derived || reference.volatile) {
    return `${name} is computed, so it can't be followed back`;
  }
  return null;
}

function withAncestors(from: Set<EClass>): Set<EClass> {
  const all = new Set(from);
  let next = from;
  while (next.size > 0) {
    const found = new Set([...containersOf(next)].filter((each) => !all.has(each)));
    found.forEach((each) => all.add(each));
    next = found;
  }
  return all;
}

function names(classes: Set<EClass>): string {
  return [...classes].map((each) => each.name).join(", ");
}

/**
 * The classes that can contain an object of any of the given classes: each class with a containment reference, its own
 * or inherited, whose type is the object's class, a superclass of it, or `EObject`. If there are none, those that can
 * contain an object of a subclass, as for an abstract class that is only contained as one of its subclasses.
 */
export function containersOf(classes: Set<EClass>): Set<EClass> {
  const containers = containersWith(classes, false);
  return containers.size === 0 ? containersWith(classes, true) : containers;
}

/** The classes that can contain any of the given classes, or if asked, also those that can contain only some subclasses. */
function containersWith(classes: Set<EClass>, subclasses: boolean): Set<EClass> {
  const eObject = EcorePackage.getEClassifier("EObject");
  const containers = new Set<EClass>();
  for (const candidate of classesInScope(classes)) {
    for (const containment of candidate.eAllContainments) {
      const type = containment.eReferenceType;
      if (type === null) {
        continue;
      }
      for (const contained of classes) {
        if (type === eObject || type.isSuperTypeOf(contained) || (subclasses && contained.isSuperTypeOf(type))) {
          containers.add(candidate);
        }
      }
    }
  }
  return containers;
}

/** Every class of the packages in scope of the given classes. */
function classesInScope(classes: Set<EClass>): Set<EClass> {
  return new Set([...packagesAround(classes)].flatMap(classesIn));
}
