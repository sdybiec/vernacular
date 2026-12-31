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
 * A shared document's history (docs/customization.md, Stage 30): what changed between a past commit and now, as the
 * desktop's HistoryComparison lists it, and a commit's time as text.
 */
import { EAttribute, type EFactory, EReference, type EObject, type EStructuralFeature } from "@emf-sapwood/core";
import type { EDocumentCommit } from "@humanfactor/bindery-web";
import { knownValue } from "./known.ts";
import type { VernacularDocument } from "./document.ts";
import { conflictText } from "./offline.ts";
import { isFeatureMap } from "./feature-maps.ts";
import { locale } from "./texts.ts";

/** One feature that changed, with its value then and now as text. */
export interface ChangedFeature {
  readonly feature: EStructuralFeature;
  readonly name: string;
  readonly then: string;
  readonly now: string;
}

/** One object added, deleted or changed since a commit. */
export interface ChangedObject {
  /** The object now, or null if it was deleted. */
  readonly now: EObject | null;
  /** The object as the commit left it, in the past version's own model, or null if it was added since. */
  readonly then: EObject | null;
  readonly label: string;
  readonly change: "added" | "deleted" | "changed";
  /** The features that changed, for a changed object. */
  readonly features: readonly ChangedFeature[];
}

/**
 * What changed between a past version and the document now: the objects of the model now that were added or changed, in
 * tree order, then those deleted since. Derived, transient and containment features are left out, as on the desktop: an
 * object added to or removed from a list is listed itself.
 */
export function compareWithPast(past: VernacularDocument, present: VernacularDocument): ChangedObject[] {
  const nows = [present.root, ...present.root.eAllContents()] as EObject[];
  // Each object is matched once, since finding a counterpart searches the other version.
  const thenOf = new Map<EObject, EObject>();
  const nowOf = new Map<EObject, EObject>();
  for (const now of nows) {
    const then = present.counterpart(now, past);
    if (then !== null) {
      thenOf.set(now, then);
      nowOf.set(then, now);
    }
  }
  const same = (then: unknown, now: unknown): boolean =>
    // An object outside the document, such as in another resource, has no counterpart: it is compared as it is.
    then === now || (then !== null && nowOf.get(then as EObject) === now);

  const rows: ChangedObject[] = [];
  for (const now of nows) {
    const then = thenOf.get(now);
    const label = present.presentation.labelText(now);
    if (then === undefined) {
      rows.push({ now, then: null, label, change: "added", features: [] });
      continue;
    }
    const features: ChangedFeature[] = [];
    for (const feature of now.eClass().eAllStructuralFeatures) {
      if (!isCompared(feature)) {
        continue;
      }
      const thens = valuesOf(then, feature);
      const values = valuesOf(now, feature);
      const equal = feature instanceof EAttribute
        ? (a: unknown, b: unknown) => sameValue(feature, a, b)
        : same;
      if (thens.length !== values.length || thens.some((each, i) => !equal(each, values[i]))) {
        features.push({
          feature,
          name: present.presentation.nameOf(feature),
          then: conflictText(past, feature, feature.many ? thens : thens[0]),
          now: conflictText(present, feature, feature.many ? values : values[0]),
        });
      }
    }
    if (features.length > 0) {
      rows.push({ now, then, label, change: "changed", features });
    }
  }
  for (const then of [past.root, ...past.root.eAllContents()] as EObject[]) {
    if (!nowOf.has(then)) {
      rows.push({ now: null, then, label: past.presentation.labelText(then), change: "deleted", features: [] });
    }
  }
  return rows;
}

/** A commit's time in the user's language, or "" when the server recorded none (Bindery then gives the epoch). */
export function commitTime(commit: EDocumentCommit): string {
  return commit.time.getTime() === 0 ? ""
    : new Intl.DateTimeFormat(locale(), { dateStyle: "medium", timeStyle: "short" }).format(commit.time);
}

/** Whether a feature is compared: stored, not derived, and not a containment or its container. */
function isCompared(feature: EStructuralFeature): boolean {
  return !isFeatureMap(feature) && !feature.derived && !feature.transient && !feature.volatile
    && !(feature instanceof EReference && (feature.containment || feature.container));
}

/** A feature's values as a list; a single value is a list of one, null when there is none. */
function valuesOf(object: EObject, feature: EStructuralFeature): unknown[] {
  const value = knownValue(object, feature);
  return feature.many ? [...(value as Iterable<unknown>)] : [value ?? null];
}

/** Whether two attribute values are the same: identical, or, for values that are objects, such as dates, as text. */
function sameValue(feature: EAttribute, a: unknown, b: unknown): boolean {
  if (Object.is(a, b)) {
    return true;
  }
  const type = feature.eAttributeType;
  const factory = (type?.ePackage?.eGet("eFactoryInstance") as EFactory | null | undefined) ?? null;
  return a !== null && b !== null && typeof a === "object" && typeof b === "object" && type !== null && factory !== null
    && factory.convertToString(type, a) === factory.convertToString(type, b);
}
