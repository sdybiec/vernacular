// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Feature maps, as the desktop's FeatureMaps: one list, such as a library's `books`, that keeps the values of several
// features in one order. Ecore marks those features, such as `borrowedBooks` and `returnedBooks`, derived, though they
// are where users see and change the values. The list itself is shown only where a form names it, to order them all.
import { EAttribute, EcorePackage, EEnum, EReference, isFeatureMapEntry, type EClass, type EStructuralFeature } from "@emf-sapwood/core";
import { annotation } from "./annotations.ts";

const EXTENDED_META_DATA = "http:///org/eclipse/emf/ecore/util/ExtendedMetaData";

/** Whether a feature is a feature map, which users see only where a form names it. */
export function isFeatureMap(feature: EStructuralFeature): boolean {
  return feature instanceof EAttribute && feature.eType !== null
    && feature.eType === EcorePackage.getEClassifier("EFeatureMapEntry");
}

/** Whether a feature's values are kept in a feature map. */
export function isInFeatureMap(feature: EStructuralFeature): boolean {
  return feature.derived && annotation(feature, EXTENDED_META_DATA, "group") !== null;
}

/** The features of a class whose values a feature map keeps, in the class's order. */
export function listsOf(eClass: EClass, map: EStructuralFeature): EStructuralFeature[] {
  const name = annotation(map, EXTENDED_META_DATA, "name") ?? map.name;
  return [...eClass.eAllStructuralFeatures].filter((each) => {
    const group = each.derived ? annotation(each, EXTENDED_META_DATA, "group") : null;
    return group !== null && group.slice(group.lastIndexOf("#") + 1) === name;
  });
}

/**
 * Whether a form can show a feature map of a class as one list: all that it keeps is chosen from what there is, objects
 * that it refers to or enumeration values, and is neither contained nor typed.
 */
export function isChosen(eClass: EClass, map: EStructuralFeature): boolean {
  const lists = listsOf(eClass, map);
  return isFeatureMap(map) && lists.length > 0 && lists.every((each) => each.eType instanceof EEnum
    || (each instanceof EReference && !each.containment && !each.container));
}

/** The value of a feature map's entry, or any other value as it is. */
export function valueOf(value: unknown): unknown {
  return isFeatureMapEntry(value) ? value.value : value;
}

/** Whether two values are the same: for entries of a feature map, the same value in the same list. */
export function sameValue(one: unknown, other: unknown): boolean {
  return one === other || (isFeatureMapEntry(one) && isFeatureMapEntry(other)
    && one.eStructuralFeature === other.eStructuralFeature && one.value === other.value);
}

/** Whether a feature's value is computed: it is derived, and not one whose values a feature map keeps. */
export function isComputed(feature: EStructuralFeature): boolean {
  return feature.derived && !isInFeatureMap(feature);
}
