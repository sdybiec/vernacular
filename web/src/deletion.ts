// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Safe deletion, as the desktop's `DeletionRules`, `DeletionPlan` and `SafeDeleteCommand` do it: what happens to an
 * object when an object it refers to is deleted, what deleting a selection would do worked out without changing
 * anything, and the deletion itself as one undoable command.
 */

import { EReference, type EClass, type EObject, type EStructuralFeature, type Resource, type ResourceSet } from "@emf-sapwood/core";
import {
  CompoundCommand, RemoveCommand, SetCommand, UNSET_VALUE, type Command, type EditingDomain,
} from "@emf-sapwood/edit";

import { domainAnnotation } from "./annotations.ts";
import type { TreeNode } from "./navigator.ts";
import { isEObject } from "./path.ts";
import { isComputed } from "./feature-maps.ts";
import { msg, type TextKey } from "./texts.ts";

/** Annotation key for a reference's deletion rule. */
export const ON_DELETE = "onDelete";

/**
 * What happens to a referring object when an object it refers to is deleted: its reference is cleared and it stays,
 * it is deleted too, or the deletion is refused while it stays.
 */
export type DeletionAction = "clear" | "cascade" | "restrict";

const ACTIONS: readonly DeletionAction[] = ["clear", "cascade", "restrict"];

/**
 * What happens to an object when an object it refers to is deleted. The rule belongs to the referring reference: for
 * a book's `author`, it says what happens to the book when its author is deleted.
 *
 * Declare rules with an `onDelete` domain annotation on the reference, whose value is `clear`, `cascade` or
 * `restrict`, or in code, which wins. References without a rule are cleared. Containment references have no rule: an
 * object's contents are always deleted with it.
 */
export class DeletionRules {
  readonly #useAnnotations: boolean;
  readonly #actions = new Map<EReference, DeletionAction>();

  protected constructor(useAnnotations: boolean) {
    this.#useAnnotations = useAnnotations;
  }

  /** Rules read from the model's annotations. */
  static fromAnnotations(): DeletionRules {
    return new DeletionRules(true);
  }

  /** Rules set up only in code: every reference is cleared unless set otherwise. */
  static clearAll(): DeletionRules {
    return new DeletionRules(false);
  }

  /** Sets the rule for a non-containment reference. */
  onDelete(reference: EReference, action: DeletionAction): this {
    if (reference.containment || reference.container) {
      throw new Error(`Containment references have no deletion rule: ${reference.name}`);
    }
    if (!ACTIONS.includes(action)) {
      throw new Error(`A deletion rule is clear, cascade or restrict, not '${action}'`);
    }
    this.#actions.set(reference, action);
    return this;
  }

  /**
   * The rule for a reference.
   * @throws Error if its `onDelete` annotation is not `clear`, `cascade` or `restrict`
   */
  actionFor(reference: EReference): DeletionAction {
    const action = this.#actions.get(reference);
    if (action !== undefined) {
      return action;
    }
    if (!this.#useAnnotations || reference.containment || reference.container) {
      return "clear";
    }
    const value = domainAnnotation(reference, ON_DELETE);
    if (value === null || value.trim() === "") {
      return "clear";
    }
    const named = value.trim().toLowerCase() as DeletionAction;
    if (!ACTIONS.includes(named)) {
      throw new Error(`onDelete of ${reference.eContainingClass?.name}.${reference.name} must be clear, cascade or `
        + `restrict, not '${value}'`);
    }
    return named;
  }
}

/** A reference from `object` to `target`, an object being deleted. */
export interface Usage {
  readonly object: EObject;
  readonly reference: EReference;
  readonly target: EObject;
}

/** An object deleted because of its rule for a reference to a deleted object. */
export interface Cascade {
  readonly object: EObject;
  readonly cause: Usage;
}

/**
 * An object the deletion would change that can't be changed now, and why: a phrase that completes "{label} is …".
 */
export interface Refusal {
  readonly target: EObject;
  readonly object: EObject;
  readonly reason: string;
}

/** Why an object can't be changed now, or null if it can. */
export type DeletionGuard = (object: EObject) => string | null;

/** Why an object can't be taken out of a list the model says can't change; completes "{label} is …". */
export const fixedReason = (): string => msg("deletion.aFixedPartOfTheModel");

/**
 * What deleting some objects would do, worked out without changing anything: which objects go (the selection, their
 * contents, and objects that cascade), which references to them are cleared, and which references forbid the
 * deletion. Show it to the user before deleting; {@link safeDeleteCommand} carries it out.
 *
 * References are looked for in the resource set and in the trees of any selected objects outside it.
 */
export class DeletionPlan {
  /**
   * Whether the model fixes an object in its container: the containment reference that holds it is not changeable, so
   * the object can't be deleted, cut or moved.
   */
  static isFixed(object: EObject): boolean {
    return object.eContainer() !== null && object.eContainmentFeature()?.changeable === false;
  }

  /** The model objects the user chose to delete. */
  readonly selected: readonly EObject[];
  readonly #deleted = new Set<EObject>();
  readonly #cascades: Cascade[] = [];
  readonly #cleared: Usage[] = [];
  readonly #vetoes: Usage[] = [];
  readonly #roots: EObject[] = [];
  readonly #refusals: Refusal[] = [];

  private constructor(selected: readonly EObject[]) {
    this.selected = selected;
  }

  /**
   * Plans the deletion of a selection, refused if it would change an object `guard` says can't be changed now: a
   * deleted object, the container it is removed from, or an object whose reference is cleared. An object fixed in its
   * container is always refused. Group and partition nodes in the selection stand for their values.
   * @throws Error if a deletion rule is malformed
   */
  static create(
    selection: Iterable<EObject | TreeNode>,
    rules: DeletionRules,
    resourceSet: ResourceSet | null,
    guard: DeletionGuard = () => null,
  ): DeletionPlan {
    const plan = new DeletionPlan(DeletionPlan.expand(selection));
    plan.#work(rules, scope(plan.selected, resourceSet));
    plan.#guard(guard);
    return plan;
  }

  /** The model objects a selection stands for, in order, once each. */
  static expand(selection: Iterable<EObject | TreeNode>): EObject[] {
    const objects = new Set<EObject>();
    for (const item of selection) {
      if (isEObject(item)) {
        objects.add(item);
      } else if (item.kind === "object") {
        objects.add(item.object);
      } else if (item.kind === "partition") {
        item.values.forEach((value) => objects.add(value));
      } else {
        for (const value of values(item.owner, item.reference)) {
          objects.add(value);
        }
      }
    }
    return [...objects];
  }

  /** Every object that goes, contents and cascades included. */
  get deleted(): ReadonlySet<EObject> {
    return this.#deleted;
  }

  /** The deleted objects whose containers stay: these are removed from their containers. */
  get roots(): readonly EObject[] {
    return [...this.#roots];
  }

  /** Objects deleted because they refer to deleted objects through cascading references. */
  get cascades(): readonly Cascade[] {
    return [...this.#cascades];
  }

  /** References from staying objects to deleted ones, which are cleared. */
  get clearedReferences(): readonly Usage[] {
    return [...this.#cleared];
  }

  /** References from staying objects that forbid the deletion. */
  get vetoes(): readonly Usage[] {
    return [...this.#vetoes];
  }

  /** Objects the deletion would change that can't be changed now. */
  get refusals(): readonly Refusal[] {
    return [...this.#refusals];
  }

  /** Whether the deletion may go ahead: something is deleted and nothing forbids it. */
  get isAllowed(): boolean {
    return this.selected.length > 0 && this.#vetoes.length === 0 && this.#refusals.length === 0;
  }

  /** Whether the deletion changes objects other than the selection and its contents. */
  get changesOthers(): boolean {
    return this.#cascades.length > 0 || this.#cleared.length > 0;
  }

  /**
   * Describes the plan in sentences for the user, one per effect: what is refused, what is deleted, and which
   * references are cleared.
   * @param label an object's label, as the user sees it
   * @param name a reference's name, as the user sees it
   */
  describe(label: (object: EObject) => string, name: (reference: EReference) => string): string[] {
    const lines = this.describeRefusals(label, name);
    for (const object of this.selected) {
      lines.push(msg("deletion.deleteOne", label(object)));
    }
    for (const cascade of this.#cascades) {
      lines.push(msg("deletion.alsoDelete", label(cascade.object), name(cascade.cause.reference), label(cascade.cause.target)));
    }
    for (const usage of this.#cleared) {
      lines.push(usage.reference.many
        ? msg("deletion.removeFrom", label(usage.target), name(usage.reference), label(usage.object))
        : msg("deletion.clear", name(usage.reference), label(usage.object), label(usage.target)));
    }
    return lines;
  }

  /** The sentences of {@link describe} that say why the deletion is refused; none if it is allowed. */
  describeRefusals(label: (object: EObject) => string, name: (reference: EReference) => string): string[] {
    return [
      ...this.#refusals.map((refusal) => refusal.object === refusal.target
        ? msg("deletion.refused", label(refusal.target), refusal.reason)
        : msg("deletion.refusedFor", label(refusal.target), label(refusal.object), refusal.reason)),
      ...this.#vetoes.map((veto) =>
        msg("deletion.vetoed", label(veto.target), name(veto.reference), label(veto.object))),
    ];
  }

  /**
   * The message above the effects, as the desktop's deletion dialog shows it.
   * @param label an object's label, as the user sees it
   */
  message(label: (object: EObject) => string): string {
    const count = this.selected.length;
    const what = count === 1 ? label(this.selected[0]) : msg("deletion.objects", count);
    if (!this.isAllowed) {
      return this.#vetoes.length === 0 ? msg("deletion.notNow", what)
        : count === 1 ? msg("deletion.referredTo", what)
        : msg("deletion.severalReferredTo", what);
    }
    return this.changesOthers ? msg("deletion.changesOthers", what) : msg("deletion.deleteQuestion", what);
  }

  #work(rules: DeletionRules, scope: readonly Scope[]): void {
    let added: EObject[] = [];
    for (const object of this.selected) {
      this.#addWithContents(object, added);
    }
    const usages: Usage[] = [];
    while (added.length > 0) {
      const batch = added;
      added = [];
      for (const usage of findUsages(batch, scope)) {
        usages.push(usage);
        if (!this.#deleted.has(usage.object) && rules.actionFor(usage.reference) === "cascade") {
          this.#cascades.push({ object: usage.object, cause: usage });
          this.#addWithContents(usage.object, added);
        }
      }
    }
    for (const usage of usages) {
      if (this.#deleted.has(usage.object)) {
        continue;
      }
      if (rules.actionFor(usage.reference) === "restrict") {
        this.#vetoes.push(usage);
      } else {
        this.#cleared.push(usage);
      }
    }
    for (const object of this.#deleted) {
      const container = object.eContainer();
      if (container === null || !this.#deleted.has(container)) {
        this.#roots.push(object);
      }
    }
  }

  #addWithContents(object: EObject, added: EObject[]): void {
    for (const each of [object, ...object.eAllContents()]) {
      if (!this.#deleted.has(each)) {
        this.#deleted.add(each);
        added.push(each);
      }
    }
  }

  #guard(guard: DeletionGuard): void {
    const refused = new Set<EObject>();
    const refuse = (target: EObject, object: EObject | null) => {
      if (object !== null && !refused.has(object)) {
        const reason = guard(object);
        if (reason !== null) {
          refused.add(object);
          this.#refusals.push({ target, object, reason });
        }
      }
    };
    for (const object of this.#deleted) {
      refuse(object, object);
    }
    for (const root of this.#roots) {
      if (DeletionPlan.isFixed(root) && !refused.has(root)) {
        refused.add(root);
        this.#refusals.push({ target: root, object: root, reason: fixedReason() });
      }
      refuse(root, root.eContainer());
    }
    for (const usage of this.#cleared) {
      refuse(usage.target, usage.object);
    }
  }
}

/** What references are looked for in: a resource set, a resource, or the tree of an object outside both. */
type Scope = ResourceSet | Resource | EObject;

function scope(objects: readonly EObject[], resourceSet: ResourceSet | null): Scope[] {
  const found = new Set<Scope>();
  if (resourceSet !== null) {
    found.add(resourceSet);
  }
  for (const object of objects) {
    const resource = object.eResource();
    if (resource === null) {
      let root = object;
      for (let container = root.eContainer(); container !== null; container = container.eContainer()) {
        root = container;
      }
      found.add(root);
    } else if (resource.resourceSet !== resourceSet || resourceSet === null) {
      found.add(resource.resourceSet ?? resource);
    }
  }
  return [...found];
}

function* objectsIn(scope: Scope): Iterable<EObject> {
  if (isEObject(scope)) {
    yield scope;
    yield* scope.eAllContents();
    return;
  }
  const resources = "resources" in scope ? scope.resources : [scope];
  for (const resource of resources) {
    for (const root of resource.contents) {
      yield root;
      yield* root.eAllContents();
    }
  }
}

/** References to the targets from the objects in scope, through changeable, non-derived, non-containment references. */
function findUsages(targets: readonly EObject[], scopes: readonly Scope[]): Usage[] {
  const wanted = new Set(targets);
  const found = new Map<EObject, Usage[]>();
  const seen = new Set<EObject>();
  for (const each of scopes) {
    for (const object of objectsIn(each)) {
      if (seen.has(object)) {
        continue;
      }
      seen.add(object);
      for (const feature of object.eClass().eAllStructuralFeatures) {
        if (!(feature instanceof EReference) || feature.containment || feature.container || !feature.changeable
          || isComputed(feature) || !object.eIsSet(feature)) {
          continue;
        }
        for (const value of values(object, feature)) {
          if (wanted.has(value)) {
            let list = found.get(value);
            if (list === undefined) {
              list = [];
              found.set(value, list);
            }
            list.push({ object, reference: feature, target: value });
          }
        }
      }
    }
  }
  // In the order of the targets, as the desktop lists them.
  return targets.flatMap((target) => found.get(target) ?? []);
}

function values(object: EObject, feature: EStructuralFeature): EObject[] {
  const value = object.eGet(feature);
  if (feature.many) {
    return [...(value as Iterable<unknown>)].filter(isEObject);
  }
  return isEObject(value) ? [value] : [];
}

/**
 * A command that carries out an allowed plan as one undoable change, labelled "Delete": it clears references to the
 * deleted objects from objects that stay, then removes the deleted objects whose containers stay, one command per
 * list. The changes are made with the editing domain's commands, so they can still be refused.
 * @throws Error if the plan isn't allowed
 */
export function safeDeleteCommand(domain: EditingDomain, plan: DeletionPlan, label: string = msg("delete.delete")): Command {
  if (!plan.isAllowed) {
    throw new Error("The deletion isn't allowed.");
  }
  const commands: Command[] = [];
  const byOwner = <V>(entries: Iterable<[EObject, EStructuralFeature, V]>) => {
    const grouped = new Map<EObject, Map<EStructuralFeature, V[]>>();
    for (const [owner, feature, value] of entries) {
      let features = grouped.get(owner);
      if (features === undefined) {
        features = new Map();
        grouped.set(owner, features);
      }
      let list = features.get(feature);
      if (list === undefined) {
        list = [];
        features.set(feature, list);
      }
      list.push(value);
    }
    return grouped;
  };
  const clearOrRemove = (owner: EObject, feature: EStructuralFeature, targets: readonly EObject[]) => {
    commands.push(feature.many
      ? new RemoveCommand(domain, owner, feature, targets)
      : new SetCommand(domain, owner, feature, feature.unsettable ? UNSET_VALUE : null));
  };
  const cleared = byOwner(plan.clearedReferences.map((usage) => [usage.object, usage.reference, usage.target]));
  cleared.forEach((features, owner) => features.forEach((targets, feature) => clearOrRemove(owner, feature, targets)));
  const contained = byOwner(plan.roots.flatMap((root) => {
    const container = root.eContainer();
    const feature = root.eContainingFeature();
    return container === null || feature === null ? [] : [[container, feature, root] as [EObject, EStructuralFeature, EObject]];
  }));
  contained.forEach((features, owner) => features.forEach((roots, feature) => clearOrRemove(owner, feature, roots)));
  const inResources = plan.roots.filter((root) => root.eContainer() === null && root.eResource() !== null);
  if (inResources.length > 0) {
    throw new Error("A document's root can't be deleted.");
  }
  return new CompoundCommand(commands, label, msg("deletion.description"));
}

/** How labels and names read, for {@link deletionLabel}. */
export interface DeletionNames {
  /** An object's label as the user sees it. */
  labelText(object: EObject): string;
  /** A class's name. */
  nameOf(eClass: EClass): string;
  /** A class's plural name: its own, else its singular name. */
  pluralOf(eClass: EClass): string;
}

/**
 * A deletion's undo label, as the desktop's: "Delete Frank Herbert" for one object (its class's name if its label is
 * empty), else "Delete 3 Writers", by the plural of the classes' common class, or "Delete 2 Objects".
 */
export function deletionLabel(plan: DeletionPlan, names: DeletionNames): string {
  return selectionLabel("Delete", plan.selected, names);
}

/**
 * A command's label for what it does to some objects, as the desktop's: "Move Frank Herbert" for one object (its
 * class's name if its label is empty), else "Copy 3 Writers", by the plural of the classes' common class, or "Paste 2
 * Objects".
 */
export function selectionLabel(verb: SelectionVerb, objects: readonly EObject[], names: DeletionNames): string {
  return msg(SELECTION_LABELS[verb], some(objects, names));
}

/** What a command does to the objects its label names. */
export type SelectionVerb = "Delete" | "Cut" | "Paste" | "Move" | "Copy" | "Link";

const SELECTION_LABELS = {
  Delete: "commands.delete",
  Cut: "commands.cut",
  Paste: "commands.paste",
  Move: "commands.move",
  Copy: "commands.copy",
  Link: "commands.link",
} as const satisfies Record<SelectionVerb, TextKey>;

/** Objects as a command's label names them: one object's label, else "3 Writers" or "2 Objects". */
export function some(objects: readonly EObject[], names: DeletionNames): string {
  if (objects.length === 1) {
    const text = names.labelText(objects[0]);
    return text.trim() === "" ? names.nameOf(objects[0].eClass()) : text;
  }
  let common: EClass | null = objects[0]?.eClass() ?? null;
  for (const object of objects) {
    while (common !== null && !(common === object.eClass() || object.eClass().eAllSuperTypes.includes(common))) {
      common = [...common.eSuperTypes][0] ?? null;
    }
  }
  if (common === null) {
    return msg("commands.objects", objects.length);
  }
  const plural = names.pluralOf(common);
  // A class without a plural of its own has an English one, which another language's text can leave out for its name.
  return plural === names.nameOf(common) ? msg("commands.severalWithoutPlural", objects.length, english(plural), plural)
    : msg("commands.several", objects.length, plural);
}

/** A plural by English's regular rules, for a class without a plural of its own: "Books", "Libraries", "Boxes". */
export function english(singular: string): string {
  const lower = singular.toLowerCase();
  if (/[^aeiou]y$/.test(lower)) {
    return `${singular.slice(0, -1)}ies`;
  }
  if (/(s|x|z|ch|sh)$/.test(lower)) {
    return `${singular}es`;
  }
  return singular === "" ? singular : `${singular}s`;
}
