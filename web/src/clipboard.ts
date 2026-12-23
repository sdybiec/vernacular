// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Copying objects and pasting copies, as the desktop's Copy, Cut and Paste do through EMF's commands: a copy holds the
 * object's contents and refers to what the original refers to, a copy policy sets it up, and a paste adds copies to the
 * containment reference that can hold them, kept by the paste policy of the class pasted into.
 */

import {
  create, createFeatureMapEntry, EReference, type EClass, type EObject, type EStructuralFeature, type FeatureMap,
} from "@emf-sapwood/core";
import { RecordingCommand, type Command, type EditingDomain } from "@emf-sapwood/edit";
import type { Interaction } from "./actions.ts";
import { selectionLabel, some, type DeletionNames } from "./deletion.ts";
import type { TreeNode } from "./navigator.ts";
import { isEObject } from "./path.ts";
import type { PasteRequest } from "./policies.ts";
import { isComputed, isFeatureMap, isInFeatureMap } from "./feature-maps.ts";

/** What copying, pasting and dropping need of a document. */
export interface EditingContext {
  readonly domain: EditingDomain;
  readonly interaction: Interaction;
  readonly names: DeletionNames;
  /** Whether the document can't be changed at all. */
  readonly isReadOnly: boolean;
  /** Why a guard says an object can't be changed now, as a phrase that completes "{label} is …"; or null. */
  guardRefusal(object: EObject): string | null;
}

/** Why an object can't be changed: the document is read-only, or a guard refuses it; or null. */
export function changeRefusal(context: EditingContext, object: EObject | null): string | null {
  if (context.isReadOnly) {
    return "the document is read-only";
  }
  if (object === null) {
    return null;
  }
  const reason = context.guardRefusal(object);
  return reason === null ? null : `${context.names.labelText(object)} is ${reason}`;
}

/**
 * Copies objects as EMF's copier does: each with its contents, its copied children in place of the originals, and its
 * references to objects outside the copy kept, unless the reference has an opposite, which would take the object from
 * the original. An object inside another of the objects is copied with it, not again. Each copy, the children's too,
 * is then set up by the copy policy for its class.
 */
export function copyAll(objects: Iterable<EObject>, interaction: Interaction | null = null): EObject[] {
  const tops = outermost(objects);
  const copies = new Map<EObject, EObject>();
  const result = tops.map((object) => copyTree(object, copies));
  for (const [original, copy] of copies) {
    copyReferences(original, copy, copies);
  }
  if (interaction !== null) {
    for (const [original, copy] of copies) {
      interaction.getCopyPolicy(original.eClass())?.apply(original, copy);
    }
  }
  return result;
}

/** The objects that aren't inside another of them, in order, once each. */
export function outermost(objects: Iterable<EObject>): EObject[] {
  const all = [...new Set(objects)];
  const set = new Set(all);
  return all.filter((object) => {
    for (let up = object.eContainer(); up !== null; up = up.eContainer()) {
      if (set.has(up)) {
        return false;
      }
    }
    return true;
  });
}

function copied(feature: EStructuralFeature): boolean {
  return feature.changeable && !isComputed(feature);
}

function copyTree(original: EObject, copies: Map<EObject, EObject>): EObject {
  const copy = create(original.eClass());
  copies.set(original, copy);
  for (const feature of original.eClass().eAllStructuralFeatures) {
    if (!copied(feature) || isInFeatureMap(feature) || !original.eIsSet(feature)) {
      continue;
    }
    if (isFeatureMap(feature)) {
      copyMap(original, copy, feature, copies);
      continue;
    }
    if (feature instanceof EReference) {
      if (!feature.containment) {
        continue;
      }
      if (feature.many) {
        const list = copy.eGet(feature) as { add(value: unknown): boolean };
        for (const child of listOf(original, feature)) {
          list.add(copyTree(child as EObject, copies));
        }
      } else {
        const child = original.eGet(feature) as EObject | null;
        copy.eSet(feature, child === null ? null : copyTree(child, copies));
      }
    } else if (feature.many) {
      const list = copy.eGet(feature) as { addAll(values: Iterable<unknown>): boolean };
      list.addAll(listOf(original, feature));
    } else {
      copy.eSet(feature, original.eGet(feature));
    }
  }
  return copy;
}

/** Copies what a feature map holds, in its order; the references in it are copied with the others. */
function copyMap(original: EObject, copy: EObject, feature: EStructuralFeature, copies: Map<EObject, EObject>): void {
  const map = copy.eGet(feature) as FeatureMap;
  for (const { eStructuralFeature: of, value } of original.eGet(feature) as FeatureMap) {
    if (!(of instanceof EReference)) {
      map.add(createFeatureMapEntry(of, value));
    } else if (of.containment) {
      map.add(createFeatureMapEntry(of, copyTree(value as EObject, copies)));
    }
  }
}

function copyReferences(original: EObject, copy: EObject, copies: ReadonlyMap<EObject, EObject>): void {
  for (const reference of original.eClass().eAllReferences) {
    if (reference.containment || reference.container || !copied(reference) || !original.eIsSet(reference)) {
      continue;
    }
    const target = (value: EObject): EObject | null =>
      copies.get(value) ?? (reference.eOpposite === null ? value : null);
    if (reference.many) {
      const list = copy.eGet(reference) as { add(value: unknown): boolean };
      for (const value of listOf(original, reference)) {
        const to = target(value as EObject);
        if (to !== null) {
          list.add(to);
        }
      }
    } else {
      const value = original.eGet(reference) as EObject | null;
      const to = value === null ? null : target(value);
      if (to !== null) {
        copy.eSet(reference, to);
      }
    }
  }
}

function listOf(object: EObject, feature: EStructuralFeature): unknown[] {
  return [...object.eGet(feature) as Iterable<unknown>];
}

/** Whether objects of `eClass` can be values of a reference. */
export function holds(reference: EReference, eClass: EClass): boolean {
  const type = reference.eReferenceType;
  return type !== null && (type === eClass || type.isSuperTypeOf(eClass));
}

/**
 * Whether a containment reference of `owner` can take `objects`: it can be changed, holds their classes and has room
 * for those not already in it.
 */
export function canHold(owner: EObject, reference: EReference, objects: readonly EObject[]): boolean {
  if (!reference.containment || !copied(reference) || objects.length === 0
    || !owner.eClass().eAllStructuralFeatures.includes(reference)
    || !objects.every((object) => holds(reference, object.eClass()))) {
    return false;
  }
  if (!reference.many) {
    return objects.length === 1 && (!owner.eIsSet(reference) || owner.eGet(reference) === objects[0]);
  }
  const values = listOf(owner, reference);
  const coming = objects.filter((object) => !values.includes(object)).length;
  return reference.upperBound < 0 || values.length + coming <= reference.upperBound;
}

/** The containment reference of `owner` that can take `objects`: `reference` if given, else the first that can. */
export function holdingReference(owner: EObject, objects: readonly EObject[], reference: EReference | null = null): EReference | null {
  if (reference !== null) {
    return canHold(owner, reference, objects) ? reference : null;
  }
  return owner.eClass().eAllContainments.find((each) => canHold(owner, each, objects)) ?? null;
}

/** "City has no place for Dune": why objects can't go into an object. */
export function noPlace(owner: EObject, objects: readonly EObject[], names: DeletionNames): string {
  return `${names.labelText(owner) || names.nameOf(owner.eClass())} has no place for ${some(objects, names)}`;
}

/**
 * A change made by running code once, recorded so it can be undone and redone, as the desktop's EMF commands are.
 */
export class ChangeCommand extends RecordingCommand {
  readonly #canRun: () => boolean;
  readonly #run: () => readonly unknown[];
  #result: readonly unknown[] = [];

  constructor(domain: EditingDomain, label: string, canRun: () => boolean, run: () => readonly unknown[]) {
    super(domain, label);
    this.#canRun = canRun;
    this.#run = run;
  }

  protected prepare(): boolean {
    return this.#canRun();
  }

  protected doExecute(): void {
    this.#result = this.#run();
  }

  override get result(): readonly unknown[] {
    return this.#result;
  }
}

/** Puts objects into a containment reference at an index, or at its end for -1, taking them out of where they were. */
export function putInto(owner: EObject, reference: EReference, objects: readonly EObject[], index = -1): void {
  if (!reference.many) {
    owner.eSet(reference, objects[0]);
    return;
  }
  const list = owner.eGet(reference) as {
    indexOf(value: unknown): number; get(index: number): unknown; move(to: number, from: number): unknown;
    addAt(index: number, value: unknown): void; add(value: unknown): boolean; readonly size: number;
  };
  // They go before the first value at or after `index` that isn't one of them, or at the end.
  const moving = new Set<unknown>(objects);
  let anchor: unknown = null;
  for (let i = index; i >= 0 && i < list.size; i++) {
    if (!moving.has(list.get(i))) {
      anchor = list.get(i);
      break;
    }
  }
  for (const object of objects) {
    const before = anchor === null ? list.size : list.indexOf(anchor);
    const from = list.indexOf(object);
    if (from >= 0) {
      const to = from < before ? before - 1 : before;
      if (to !== from) {
        list.move(to, from);
      }
    } else if (anchor === null) {
      list.add(object);
    } else {
      list.addAt(before, object);
    }
  }
}

/** Where a paste goes: the object pasted into and its reference, or why it can't go there. */
export interface PastePlan {
  readonly owner: EObject;
  readonly reference: EReference | null;
  /** Why the paste isn't allowed, as a phrase that completes "Can't paste: ", or null. */
  readonly reason: string | null;
  /** The paste's undo label, such as "Paste Dune" or "Paste 2 Books". */
  readonly label: string;
}

/** Copies kept for pasting, as the desktop's editing domain keeps its clipboard. */
export class Clipboard {
  #objects: readonly EObject[] = [];

  /** The copies on the clipboard. */
  get objects(): readonly EObject[] {
    return this.#objects;
  }

  get isEmpty(): boolean {
    return this.#objects.length === 0;
  }

  /** Puts copies of objects on the clipboard, made by the copy policies, replacing what was there. */
  copy(objects: Iterable<EObject>, interaction: Interaction | null = null): void {
    this.#objects = copyAll(objects, interaction);
  }

  /** Puts objects already copied on the clipboard, replacing what was there. */
  set(copies: readonly EObject[]): void {
    this.#objects = [...copies];
  }

  clear(): void {
    this.#objects = [];
  }

  /**
   * What pasting into an object, or a group or partition node, would do, without changing anything.
   */
  plan(context: EditingContext, target: EObject | TreeNode): PastePlan {
    const owner = isEObject(target) ? target : target.kind === "object" ? target.object : target.owner;
    const given = isEObject(target) || target.kind === "object" ? null : target.reference;
    const objects = this.#objects;
    const label = objects.length === 0 ? "Paste" : selectionLabel("Paste", objects, context.names);
    const refuse = (reason: string) => ({ owner, reference: given, reason, label });
    if (objects.length === 0) {
      return refuse("nothing has been copied");
    }
    const refusal = changeRefusal(context, owner);
    if (refusal !== null) {
      return refuse(refusal);
    }
    const reference = holdingReference(owner, objects, given);
    if (reference === null) {
      return refuse(noPlace(owner, objects, context.names));
    }
    const policy = context.interaction.getPastePolicy(owner.eClass());
    const request: PasteRequest = { owner, feature: reference, objects };
    const reason = policy?.whyNot(request) ?? null;
    return { owner, reference, reason, label };
  }

  /**
   * The command that pastes fresh copies of the clipboard's objects as a plan says, followed by the paste policy's
   * changes in the same undo step. Its result is the pasted copies.
   * @throws Error if the plan isn't allowed
   */
  command(context: EditingContext, plan: PastePlan): Command {
    if (plan.reason !== null || plan.reference === null) {
      throw new Error(`Can't paste: ${plan.reason ?? "there is no place for the copies"}.`);
    }
    const reference = plan.reference;
    const copies = copyAll(this.#objects, context.interaction);
    const paste = new ChangeCommand(context.domain, plan.label, () => true, () => {
      putInto(plan.owner, reference, copies);
      return copies;
    });
    const policy = context.interaction.getPastePolicy(plan.owner.eClass());
    return policy === null ? paste : new ThenCommand(paste, () => policy.afterwards(context.domain, plan.owner, copies));
  }
}

/**
 * A command followed by one made once it has run, undone and redone with it as one, as the desktop's
 * `PolicyPasteCommand` runs a paste policy's changes.
 */
export class ThenCommand implements Command {
  readonly #first: Command;
  readonly #then: () => Command | null;
  #second: Command | null = null;

  constructor(first: Command, then: () => Command | null) {
    this.#first = first;
    this.#then = then;
  }

  get label(): string {
    return this.#first.label;
  }

  get description(): string {
    return this.#first.description;
  }

  canExecute(): boolean {
    return this.#first.canExecute();
  }

  execute(): void {
    this.#first.execute();
    const second = this.#then();
    if (second !== null) {
      if (second.canExecute()) {
        second.execute();
        this.#second = second;
      } else {
        second.dispose();
      }
    }
  }

  canUndo(): boolean {
    return this.#first.canUndo() && (this.#second?.canUndo() ?? true);
  }

  undo(): void {
    this.#second?.undo();
    this.#first.undo();
  }

  redo(): void {
    this.#first.redo();
    this.#second?.redo();
  }

  get result(): readonly unknown[] {
    return this.#first.result;
  }

  get affectedObjects(): readonly unknown[] {
    return this.#first.affectedObjects;
  }

  dispose(): void {
    this.#second?.dispose();
    this.#first.dispose();
  }

  chain(command: Command): Command {
    return new ThenCommand(this, () => command);
  }
}
