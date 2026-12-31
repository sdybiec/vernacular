// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Dropping objects on an object, or a group or partition node, as the desktop's navigator does through EMF's drag and
 * drop command: the drop policy for the target's class decides first, and otherwise a drop on an object moves or
 * copies the objects into the containment reference that can hold them, a drop near the top or bottom of an object's
 * row puts them before or after it in its container's list, and a link adds them to a reference that can refer to
 * them. As EMF's command does, a drop that can't go on the object goes before or after it instead, one near the top or
 * bottom that can't go beside it goes on it, and a move that can't be done is a copy where the drag allows copying.
 */

import type { EObject, EReference } from "@emf-sapwood/core";
import type { Command } from "@emf-sapwood/edit";
import {
  ChangeCommand, changeRefusal, copyAll, holdingReference, holds, noPlace, putInto, type EditingContext,
} from "./clipboard.ts";
import { DeletionPlan, fixedReason, selectionLabel, type SelectionVerb, some } from "./deletion.ts";
import type { TreeNode } from "./navigator.ts";
import { isEObject } from "./path.ts";
import { Drop, type DropOperation, type DropRequest } from "./policies.ts";
import { isComputed } from "./feature-maps.ts";
import { msg } from "./texts.ts";

/** Where in a target's row a drop lands: on the object, or before or after it in its container's ordered reference. */
export type DropPlace = "on" | "before" | "after";

/** A drop's place for a location in a row, from 0 (top) to 1 (bottom): its top and bottom fifths are between rows. */
export function placeAt(location: number): DropPlace {
  return location <= 0.2 ? "before" : location >= 0.8 ? "after" : "on";
}

/** How a drop is asked for. */
export interface DropOptions {
  /** Where in the target's row, from 0 (top) to 1 (bottom); 0.5, on the object, by default. */
  readonly location?: number;
  /** The operation the user asked for; a move by default. */
  readonly operation?: DropOperation;
  /** The operations the drag allows; all three by default. */
  readonly operations?: readonly DropOperation[];
}

/** What a drop would do: its operation and place, and its command; or why it is refused. */
export interface DropPlan {
  /** What the drop does, or null when it is refused. */
  readonly operation: DropOperation | null;
  /** Where the objects go: on the target, or before or after it. */
  readonly place: DropPlace;
  /** Why the drop is refused, as a phrase that completes "Can't drop here: ", or null. */
  readonly reason: string | null;
  /** The drop's undo label, such as "Move Dune" or "Copy 2 Books"; empty when it is refused. */
  readonly label: string;
  /** The command that carries the drop out, or null when it is refused. */
  readonly command: Command | null;
  /** Whether the drop policy of the target's class decided, rather than Vernacular. */
  readonly byPolicy?: true;
}

/** Something a drop on a target can do: what its menu item says, and the plan that does it. */
export interface DropChoice {
  readonly label: string;
  readonly plan: DropPlan;
}

const VERBS = { move: "Move", copy: "Copy", link: "Link" } as const satisfies Record<DropOperation, SelectionVerb>;

/** What the menu item for a drop says: what it does, and where beside the object labelled, or on it. */
function choiceLabel(operation: DropOperation, place: DropPlace, label: string): string {
  switch (operation) {
    case "move":
      return place === "on" ? msg("drop.moveHere") : place === "before" ? msg("drop.moveBefore", label) : msg("drop.moveAfter", label);
    case "copy":
      return place === "on" ? msg("drop.copyHere") : place === "before" ? msg("drop.copyBefore", label) : msg("drop.copyAfter", label);
    case "link":
      return place === "on" ? msg("drop.linkHere") : place === "before" ? msg("drop.linkBefore", label) : msg("drop.linkAfter", label);
  }
}

/**
 * What dropping objects on a target would do, without changing anything: the drop policy's decision for the target's
 * class, or else Vernacular's own.
 */
export function planDrop(context: EditingContext, target: EObject | TreeNode, objects: readonly EObject[],
  options: DropOptions = {}): DropPlan {
  const node = isEObject(target) ? null : target;
  const owner = isEObject(target) ? target : target.kind === "object" ? target.object : target.owner;
  const reference = node === null || node.kind === "object" ? null : node.reference;
  const location = options.location ?? 0.5;
  const operation = options.operation ?? "move";
  const operations = options.operations ?? ["move", "copy", "link"];
  const place = reference === null ? placeAt(location) : "on";
  const refuse = (reason: string): DropPlan => ({ operation: null, place, reason, label: "", command: null });
  if (objects.length === 0) {
    return refuse(msg("drop.nothingIsDragged"));
  }
  if (!operations.includes(operation)) {
    return refuse(operation === "move" ? msg("drop.theyCantBeMoved") : operation === "copy" ? msg("drop.theyCantBeCopied")
      : msg("drop.theyCantBeLinked"));
  }
  const ownerRefusal = changeRefusal(context, owner);
  if (ownerRefusal !== null) {
    return refuse(ownerRefusal);
  }
  if (operation === "move") {
    for (const object of objects) {
      const refusal = changeRefusal(context, object) ?? changeRefusal(context, object.eContainer());
      if (refusal !== null) {
        return refuse(refusal);
      }
      if (DeletionPlan.isFixed(object)) {
        return refuse(msg("drop.is", context.names.labelText(object) || context.names.nameOf(object.eClass()), fixedReason()));
      }
    }
  }
  const policy = context.interaction.getDropPolicy(owner.eClass());
  if (policy !== null) {
    const request: DropRequest = { domain: context.domain, target: owner, reference, objects, location, operations, operation };
    const drop = policy(request);
    if (drop !== null) {
      return fromPolicy(drop, place, objects, context);
    }
  }
  if (reference !== null) {
    return dropOn(context, owner, reference, objects, operation, operations);
  }
  // As EMF's command: near the top or bottom, beside the target, else on it; in the middle, on it, else beside it.
  const beside: DropPlace = place === "on" ? (location <= 0.5 ? "before" : "after") : place;
  const attempts = place === "on"
    ? [() => dropOn(context, owner, null, objects, operation, operations),
      () => dropBeside(context, owner, objects, beside, operation, operations)]
    : [() => dropBeside(context, owner, objects, beside, operation, operations),
      () => dropOn(context, owner, null, objects, operation, operations)];
  const first = attempts[0]();
  return first.operation !== null ? first : (() => {
    const second = attempts[1]();
    // The drop on the object says best why it can't be done.
    return second.operation !== null ? second : place === "on" ? first : second;
  })();
}

/**
 * What can be done with objects at a target without dragging them: moving, copying and linking them on it, before it and
 * after it, those that aren't refused. A policy that decides the same wherever the drop lands gives one choice.
 */
export function dropChoices(context: EditingContext, target: EObject | TreeNode, objects: readonly EObject[]): DropChoice[] {
  const choices: DropChoice[] = [];
  const object = isEObject(target) ? target : target.kind === "object" ? target.object : null;
  const label = object === null ? "" : context.names.labelText(object) || context.names.nameOf(object.eClass());
  for (const operation of ["move", "copy", "link"] as const) {
    const decided = new Set<string>();
    for (const location of object === null ? [0.5] : [0.5, 0, 1]) {
      const plan = planDrop(context, target, objects, { location, operation, operations: [operation] });
      const place = placeAt(location);
      if (plan.operation !== operation || plan.place !== place || (plan.byPolicy && decided.has(plan.label))) {
        continue;
      }
      if (plan.byPolicy) {
        decided.add(plan.label);
      }
      choices.push({ plan, label: choiceLabel(operation, place, label) });
    }
  }
  return choices;
}

function fromPolicy(drop: Drop, place: DropPlace, objects: readonly EObject[], context: EditingContext): DropPlan {
  if (!drop.isAllowed || drop.operation === null) {
    return { operation: null, place, reason: drop.reason ?? msg("drop.theyCantBeDroppedHere"), label: "", command: null, byPolicy: true };
  }
  const label = drop.command!.label || selectionLabel(VERBS[drop.operation], objects, context.names);
  return { operation: drop.operation, place, reason: null, label, command: drop.command, byPolicy: true };
}

/** A drop on the target: into its reference that can hold or refer to the objects; a move that can't is a copy. */
function dropOn(context: EditingContext, target: EObject, given: EReference | null, objects: readonly EObject[],
  operation: DropOperation, operations: readonly DropOperation[]): DropPlan {
  const plan = ownDrop(context, target, given, objects, "on", operation);
  if (plan.operation === null && operation === "move" && operations.includes("copy")) {
    const copy = ownDrop(context, target, given, objects, "on", "copy");
    return copy.operation !== null ? copy : plan;
  }
  return plan;
}

/** A drop before or after the target, in its container's list; a move that can't is a copy. */
function dropBeside(context: EditingContext, target: EObject, objects: readonly EObject[], place: DropPlace,
  operation: DropOperation, operations: readonly DropOperation[]): DropPlan {
  const plan = ownDrop(context, target, null, objects, place, operation);
  if (plan.operation === null && operation === "move" && operations.includes("copy")) {
    const copy = ownDrop(context, target, null, objects, place, "copy");
    return copy.operation !== null ? copy : plan;
  }
  return plan;
}

function ownDrop(context: EditingContext, target: EObject, given: EReference | null, objects: readonly EObject[],
  place: DropPlace, operation: DropOperation): DropPlan {
  const names = context.names;
  const refuse = (reason: string): DropPlan => ({ operation: null, place, reason, label: "", command: null });
  const label = selectionLabel(VERBS[operation], objects, names);
  if (operation === "link") {
    if (place !== "on") {
      return refuse(msg("drop.linksAreMadeOnAnObject"));
    }
    const reference = linkReference(target, objects, given);
    if (reference === null) {
      return refuse(msg("drop.cantReferTo", names.labelText(target) || names.nameOf(target.eClass()), some(objects, names)));
    }
    const command = new ChangeCommand(context.domain, label, () => true, () => {
      if (reference.many) {
        const list = target.eGet(reference) as { add(value: unknown): boolean };
        for (const object of objects) {
          list.add(object);
        }
      } else {
        target.eSet(reference, objects[0]);
      }
      return [...objects];
    });
    return { operation, place, reason: null, label, command };
  }
  const fit = (into: EObject, candidate: EReference | null) => operation === "move"
    ? holdingReference(into, objects, candidate)
    : copyReference(into, objects, candidate);
  let owner = target;
  let reference: EReference | null;
  let index = -1;
  if (place === "on") {
    reference = fit(target, given);
    if (reference === null) {
      return refuse(noPlace(target, objects, names));
    }
  } else {
    // Beside the target: into its container's list, next to it.
    const container = target.eContainer();
    const feature = target.eContainmentFeature();
    if (container === null || feature === null || !feature.many) {
      return refuse(msg("drop.nothingCanGoBeside", names.labelText(target) || names.nameOf(target.eClass())));
    }
    reference = fit(container, feature);
    if (reference === null) {
      return refuse(noPlace(container, objects, names));
    }
    owner = container;
    index = [...container.eGet(feature) as Iterable<unknown>].indexOf(target) + (place === "after" ? 1 : 0);
  }
  const into = reference;
  if (operation === "move") {
    for (const object of objects) {
      if (object.eContainer() === null) {
        return refuse(msg("drop.isTheDocumentsRoot", names.labelText(object) || names.nameOf(object.eClass())));
      }
      for (let up: EObject | null = owner; up !== null; up = up.eContainer()) {
        if (up === object) {
          return refuse(msg("drop.cantGoInsideItself", names.labelText(object) || names.nameOf(object.eClass())));
        }
      }
    }
    if (index < 0 && objects.every((object) => object.eContainer() === owner && object.eContainmentFeature() === into)) {
      return refuse(msg("drop.theyAreAlreadyThere"));
    }
    const command = new ChangeCommand(context.domain, label, () => true, () => {
      putInto(owner, into, objects, index);
      return [...objects];
    });
    return { operation, place, reason: null, label, command };
  }
  const command = new ChangeCommand(context.domain, label, () => true, () => {
    const copies = copyAll(objects, context.interaction);
    putInto(owner, into, copies, index);
    return copies;
  });
  return { operation, place, reason: null, label, command };
}

/** The containment reference copies of `objects` could go into: as {@link holdingReference}, counting them as new. */
function copyReference(owner: EObject, objects: readonly EObject[], given: EReference | null): EReference | null {
  const candidates = given !== null ? [given] : owner.eClass().eAllContainments;
  return candidates.find((reference) => {
    if (!reference.changeable || isComputed(reference) || !objects.every((object) => holds(reference, object.eClass()))) {
      return false;
    }
    if (!reference.many) {
      return objects.length === 1 && !owner.eIsSet(reference);
    }
    const size = [...owner.eGet(reference) as Iterable<unknown>].length;
    return reference.upperBound < 0 || size + objects.length <= reference.upperBound;
  }) ?? null;
}

/** A reference of `owner` that can refer to `objects` without holding them: `given` if it can, else the first. */
function linkReference(owner: EObject, objects: readonly EObject[], given: EReference | null): EReference | null {
  const candidates = given !== null ? [given] : owner.eClass().eAllReferences;
  return candidates.find((reference) => {
    if (reference.containment || reference.container || !reference.changeable || isComputed(reference)
      || !objects.every((object) => holds(reference, object.eClass()))) {
      return false;
    }
    if (!reference.many) {
      return objects.length === 1;
    }
    const values = [...owner.eGet(reference) as Iterable<unknown>];
    const coming = objects.filter((object) => !values.includes(object)).length;
    return coming > 0 && (reference.upperBound < 0 || values.length + coming <= reference.upperBound);
  }) ?? null;
}

