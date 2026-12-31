// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Editing policies, as the desktop's `DropPolicy`, `CopyPolicy`, `PastePolicy` and `EditGuard`: what dropping objects
 * on an object of a class does, what a copy contains, what may be pasted into an object, and which objects can't be
 * changed now. Register the first three on an {@link Interaction}, by class, and guards on a document.
 */

import type { EClass, EObject, EReference, EStructuralFeature } from "@emf-sapwood/core";
import type { Command, EditingDomain } from "@emf-sapwood/edit";
import { msg } from "./texts.ts";

/** What a drop does: moves the objects, copies them, or links to them. */
export type DropOperation = "move" | "copy" | "link";

/** A drop being considered. */
export interface DropRequest {
  readonly domain: EditingDomain;
  /** The object dropped on, or the owner of the group node dropped on. */
  readonly target: EObject;
  /** The group node's reference, or null when dropped on the object itself. */
  readonly reference: EReference | null;
  /** The dropped objects. */
  readonly objects: readonly EObject[];
  /** Where in the target's row, from 0 (top) to 1 (bottom). */
  readonly location: number;
  /** The operations the drag allows. */
  readonly operations: readonly DropOperation[];
  /** The operation the user asked for. */
  readonly operation: DropOperation;
}

/** What a drop does: its operation, shown while dragging, and its command; or a refusal and why. */
export class Drop {
  readonly operation: DropOperation | null;
  readonly command: Command | null;
  /** Why the drop is refused, as a phrase that completes "Can't drop here: ", or null. */
  readonly reason: string | null;

  private constructor(operation: DropOperation | null, command: Command | null, reason: string | null) {
    this.operation = operation;
    this.command = command;
    this.reason = reason;
  }

  /** Moves the objects with a command. */
  static move(command: Command): Drop {
    return new Drop("move", command, null);
  }

  /** Copies the objects with a command. */
  static copy(command: Command): Drop {
    return new Drop("copy", command, null);
  }

  /** Links to the objects with a command. */
  static link(command: Command): Drop {
    return new Drop("link", command, null);
  }

  /** Refuses the drop, saying why. */
  static refuse(reason = msg("policies.theyCantBeDroppedHere")): Drop {
    return new Drop(null, null, reason);
  }

  get isAllowed(): boolean {
    return this.command !== null;
  }
}

/**
 * Decides what dropping objects on an object of a class does. Returning null leaves the drop to Vernacular's own: a
 * drop on an object moves or copies into the containment reference that can hold what is dropped.
 */
export type DropPolicy = (request: DropRequest) => Drop | null;

/**
 * Decides what a copy of an object of a class contains and how it is set up: features cleared on the copy (a
 * containment reference leaves out the copied children) and code that sets up the copy, such as a new identifier. It
 * applies to copies made by Copy, Paste and copying drops.
 */
export class CopyPolicy {
  readonly cleared: readonly EStructuralFeature[];
  readonly #setUp: ((original: EObject, copy: EObject) => void) | null;

  private constructor(cleared: readonly EStructuralFeature[], setUp: ((original: EObject, copy: EObject) => void) | null) {
    this.cleared = cleared;
    this.#setUp = setUp;
  }

  /** A copy without these features' values. */
  static clearing(...features: EStructuralFeature[]): CopyPolicy {
    return new CopyPolicy([...features], null);
  }

  /** A copy set up by code, given the original and the copy. */
  static settingUp(setUp: (original: EObject, copy: EObject) => void): CopyPolicy {
    return new CopyPolicy([], setUp);
  }

  /** This policy, also clearing these features. */
  thenClearing(...features: EStructuralFeature[]): CopyPolicy {
    return new CopyPolicy([...this.cleared, ...features], this.#setUp);
  }

  /** This policy, then setting the copy up with code. */
  thenSettingUp(more: (original: EObject, copy: EObject) => void): CopyPolicy {
    const first = this.#setUp;
    return new CopyPolicy(this.cleared, first === null ? more : (original, copy) => {
      first(original, copy);
      more(original, copy);
    });
  }

  /** Applies the policy to a fresh copy. */
  apply(original: EObject, copy: EObject): void {
    for (const feature of this.cleared) {
      if (copy.eClass().eAllStructuralFeatures.includes(feature) && feature.changeable) {
        copy.eUnset(feature);
      }
    }
    this.#setUp?.(original, copy);
  }
}

/** A paste being considered. */
export interface PasteRequest {
  /** The object pasted into, or the owner of the group node pasted into. */
  readonly owner: EObject;
  /** The feature pasted into, or null to let Vernacular choose. */
  readonly feature: EStructuralFeature | null;
  /** What would be pasted: the clipboard's objects. */
  readonly objects: readonly EObject[];
}

/** What changes once pasted copies are in: a command, or null. */
export type PasteAfterwards = (domain: EditingDomain, owner: EObject, pasted: readonly EObject[]) => Command | null;

/**
 * Decides pasting into an object of a class: where objects may go, and what changes as they come in. A refused paste
 * leaves Paste disabled. The changes are one command, run after the pasted copies are added and undone with them.
 */
export class PastePolicy {
  readonly #refusal: ((request: PasteRequest) => string | null) | null;
  readonly #afterwards: PasteAfterwards | null;

  private constructor(refusal: ((request: PasteRequest) => string | null) | null, afterwards: PasteAfterwards | null) {
    this.#refusal = refusal;
    this.#afterwards = afterwards;
  }

  /** Allows a paste unless the function gives the reason it isn't. */
  static allowWhen(refusal: (request: PasteRequest) => string | null): PastePolicy {
    return new PastePolicy(refusal, null);
  }

  /** Allows every paste, then changes what came in. */
  static afterwards(afterwards: PasteAfterwards): PastePolicy {
    return new PastePolicy(null, afterwards);
  }

  /** This policy, then changing what came in. */
  then(more: PasteAfterwards): PastePolicy {
    return new PastePolicy(this.#refusal, more);
  }

  /** The reason a paste isn't allowed, or null. */
  whyNot(request: PasteRequest): string | null {
    return this.#refusal === null ? null : this.#refusal(request);
  }

  /** The command that changes pasted copies, or null. */
  afterwards(domain: EditingDomain, owner: EObject, pasted: readonly EObject[]): Command | null {
    return this.#afterwards === null ? null : this.#afterwards(domain, owner, pasted);
  }
}

/**
 * Says which objects can't be changed now, and why, such as objects another user of a shared model has locked. Added to
 * a document, it makes their features read-only in tables and forms, and refuses drops, pastes and deletions that would
 * change them.
 * @returns why the object can't be changed, as a phrase that completes "{label} is …", such as "locked by Bo"; or null
 */
export type EditGuard = (object: EObject) => string | null;

/** The value registered for a class itself, or else for its nearest superclass, breadth first; or null. */
export function nearest<T>(byClass: ReadonlyMap<EClass, T>, eClass: EClass): T | null {
  const seen = new Set<EClass>();
  let level: EClass[] = [eClass];
  while (level.length > 0) {
    const next: EClass[] = [];
    for (const candidate of level) {
      if (seen.has(candidate)) {
        continue;
      }
      seen.add(candidate);
      const value = byClass.get(candidate);
      if (value !== undefined) {
        return value;
      }
      next.push(...candidate.eSuperTypes);
    }
    level = next;
  }
  return null;
}
