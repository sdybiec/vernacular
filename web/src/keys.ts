/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/**
 * Business keys (docs/developers/validation.md, Business keys), as the desktop has them: what Bindery's key policies
 * find in a model, in place of Sapwood's own check of `eKeys`, and whether the object in a form has a key that another
 * object in a list with it has already.
 */
import type { EAttribute, EClass, EFactory, EObject, EReference } from "@emf-sapwood/core";
import {
  type EDocumentDuplicateKey, EDocumentKeyCheck, type EDocumentKeyPolicies, type EDocumentKeyPolicy,
} from "@humanfactor/bindery-web";

import { isEObject } from "./path.ts";
import type { Presentation } from "./presentation.ts";
import type { Problem, Rule } from "./validation.ts";
import { msg } from "./texts.ts";

/** Whether Sapwood's check of a reference's `eKeys` is left to its policy, even one that allows duplicates. */
export function replacesStructuralCheck(policies: EDocumentKeyPolicies, reference: EReference): boolean {
  return policies.getPolicy(reference) !== null;
}

/** The problems that key policies find. */
export class KeyProblems {
  readonly #check: EDocumentKeyCheck;
  readonly #presentation: Presentation;
  readonly #rulesFor: (eClass: EClass) => readonly Rule[];
  readonly #label: (object: EObject) => string;

  /**
   * @param rulesFor a class's rules: a duplicate that one of them reports already isn't reported again
   * @param label how messages name an object
   */
  constructor(policies: EDocumentKeyPolicies, presentation: Presentation, rulesFor: (eClass: EClass) => readonly Rule[],
    label: (object: EObject) => string) {
    this.#check = new EDocumentKeyCheck(policies);
    this.#presentation = presentation;
    this.#rulesFor = rulesFor;
    this.#label = label;
  }

  /**
   * The duplicates in a model: one problem on the owner of a list, or, where the key is compared across the document,
   * one on each object that has it.
   */
  find(root: EObject): Problem[] {
    const problems: Problem[] = [];
    for (const duplicate of this.#check.check([root])) {
      const { policy, owner, elements } = duplicate;
      if (this.#isReported(duplicate)) {
        continue;
      }
      const severity = policy.onDuplicate === "warn" ? "warning" : "error";
      const rule = keyRuleId(policy.reference);
      if (owner !== null) {
        const values = policy.keys.map((key, i) => literal(key, duplicate.values[i])).join(", ");
        problems.push({
          severity,
          message: msg(severity === "error" ? "keys.mustBeUnique" : "keys.shouldBeUnique",
            this.#presentation.nameOf(policy.reference), values, elements.length),
          object: owner,
          feature: policy.reference,
          rule,
        });
        continue;
      }
      for (const element of elements) {
        const others = elements.filter((other) => other !== element);
        const keys = allOf(policy.keys.map((key) =>
          msg("keys.value", this.#presentation.nameOf(key), literal(key, element.eGet(key)))));
        const other = this.#label(others[0]);
        const more = others.length - 1;
        problems.push({
          severity,
          message: policy.keys.length === 1
            ? more === 0 ? msg("keys.alsoUsed", keys, other) : msg("keys.alsoUsedByMore", keys, other, more)
            : more === 0 ? msg("keys.alsoUsedTogether", keys, other) : msg("keys.alsoUsedTogetherByMore", keys, other, more),
          object: element,
          feature: policy.keys[0],
          rule,
        });
      }
    }
    return problems;
  }

  /**
   * Whether a rule reports the duplicate already. A rule compares values as they are and within one list, so it doesn't
   * stand for a policy that finds more than that.
   */
  #isReported(duplicate: EDocumentDuplicateKey): boolean {
    const { policy, elements } = duplicate;
    const owner = duplicate.owner ?? commonOwner(duplicate);
    return owner !== null
      && policy.keys.every((key) => elements.every((each) => (each.eGet(key) ?? null) === (elements[0].eGet(key) ?? null)))
      && this.#rulesFor(owner.eClass()).some((rule) => rule.checksKey?.(policy.reference, policy.keys) ?? false);
  }
}

/** As a rule's ID is: `library.Library.books.key`. */
function keyRuleId(reference: EReference): string {
  const owner = reference.eContainingClass!;
  return `${owner.ePackage?.nsPrefix}.${owner.name}.${reference.name}.key`;
}

/** The object that contains all the elements in the policy's list, or null if there isn't one. */
function commonOwner({ policy, elements }: EDocumentDuplicateKey): EObject | null {
  const owner = elements[0].eContainer();
  return policy.reference.containment && elements.every((each) => each.eContainer() === owner) ? owner : null;
}

/** A key's value as files write it, as the desktop's messages do. */
function literal(key: EAttribute, value: unknown): string {
  if (value === null || value === undefined) {
    return "";
  }
  const type = key.eAttributeType;
  try {
    const factory = (type?.ePackage?.eGet("eFactoryInstance") as EFactory | null | undefined) ?? null;
    return factory !== null && type !== null ? factory.convertToString(type, value) ?? String(value) : String(value);
  } catch {
    return String(value);
  }
}

/** A key that the object in a form shares with another object. */
export interface KeyProblem {
  /** The key policy of the list that both are, or will be, in. */
  readonly policy: EDocumentKeyPolicy;
  /** The other object, or the first of them. */
  readonly other: EObject;
  /** What to show beside the fields of the key. */
  readonly message: string;
  /** Whether the policy rejects the duplicate, so a new object can't be created with it. */
  readonly rejected: boolean;
}

/** The list a new object will be added to. */
export interface KeyTarget {
  readonly owner: EObject;
  readonly reference: EReference;
  /** The document's root, under which a key that is unique in the whole document is compared. */
  readonly document: EObject;
}

interface Holder {
  readonly owner: EObject;
  readonly reference: EReference;
}

/**
 * Finds objects that already have the key of the object in a form, in the lists that hold it: the one it is contained
 * in or will be added to, and those at the other end of its own references. It loads nothing.
 */
export class KeyChecks {
  readonly #policies: EDocumentKeyPolicies;
  readonly #object: EObject;
  readonly #presentation: Presentation;
  readonly #text: (key: EAttribute, value: unknown) => string;
  readonly #target: KeyTarget | null;
  /** The elements across the document, read once: nothing else changes while a new object is filled in. */
  readonly #across = new Map<EReference, ReadonlySet<EObject>>();

  /** @param text how a key's value is shown */
  constructor(policies: EDocumentKeyPolicies, object: EObject, presentation: Presentation,
    text: (key: EAttribute, value: unknown) => string, target: KeyTarget | null = null) {
    this.#policies = policies;
    this.#object = object;
    this.#presentation = presentation;
    this.#text = text;
    this.#target = target;
  }

  /** The keys that other objects have too, of the policies wanted. */
  find(wanted: (policy: EDocumentKeyPolicy) => boolean): KeyProblem[] {
    const problems: KeyProblem[] = [];
    for (const holder of this.#holders()) {
      const policy = this.#policies.getPolicy(holder.reference);
      const elements = policy === null || !wanted(policy) ? null : this.#elements(holder, policy);
      if (policy === null || elements === null) {
        continue;
      }
      elements.add(this.#object);
      for (const duplicate of EDocumentKeyCheck.checkElements(policy, holder.owner, elements)) {
        if (duplicate.elements.includes(this.#object)) {
          const other = duplicate.elements.find((each) => each !== this.#object)!;
          problems.push({ policy, other, message: this.#message(policy, other), rejected: policy.onDuplicate === "reject" });
        }
      }
    }
    return problems;
  }

  #holders(): Holder[] {
    const holders: Holder[] = [];
    const add = (owner: EObject, reference: EReference) => {
      if (reference.many && !holders.some((each) => each.owner === owner && each.reference === reference)) {
        holders.push({ owner, reference });
      }
    };
    if (this.#target !== null) {
      add(this.#target.owner, this.#target.reference);
    }
    const container = this.#object.eContainer();
    const containment = this.#object.eContainmentFeature();
    if (container !== null && containment !== null) {
      add(container, containment);
    }
    for (const reference of this.#object.eClass().eAllReferences) {
      const list = reference.eOpposite;
      if (list === null || !list.many || list.containment) {
        continue;
      }
      for (const owner of listed(this.#object, reference)) {
        add(owner, list);
      }
    }
    return holders;
  }

  /**
   * The elements to compare the object with, or null for an existing object whose key is compared across the document:
   * validation finds those, and a form would read the whole document at every change.
   */
  #elements({ owner, reference }: Holder, policy: EDocumentKeyPolicy): Set<EObject> | null {
    if (policy.scope === "owner") {
      return new Set(listed(owner, reference));
    }
    const target = this.#target;
    if (target === null || owner !== target.owner || reference !== target.reference) {
      return null;
    }
    let across = this.#across.get(reference);
    if (across === undefined) {
      across = new Set([target.document, ...target.document.eAllContents()]
        .filter((each) => each.eClass().eAllReferences.includes(reference)).flatMap((each) => listed(each, reference)));
      this.#across.set(reference, across);
    }
    return new Set(across);
  }

  #message(policy: EDocumentKeyPolicy, other: EObject): string {
    const keys = allOf(policy.keys.map((key) =>
      msg("keys.value", this.#presentation.nameOf(key), this.#text(key, this.#object.eGet(key)))));
    const name = this.#presentation.nameOf(other.eClass());
    return policy.keys.length === 1 ? msg("keys.usedByAnother", keys, name)
      : msg("keys.usedTogetherByAnother", keys, name);
  }
}

/** Texts joined as in "Title 'Dune' and Pages '412'". */
function allOf(texts: readonly string[]): string {
  return texts.reduce((all, each) => msg("keys.and", all, each));
}

/** The objects a reference holds, without those that aren't loaded. */
function listed(owner: EObject, reference: EReference): EObject[] {
  const value = owner.eGet(reference);
  const all = reference.many ? [...(value as Iterable<unknown>)] : [value];
  return all.filter(isEObject).filter((each) => !each.eIsProxy());
}
