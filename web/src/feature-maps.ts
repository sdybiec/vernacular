// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Feature maps, as the desktop's FeatureMaps: one list, such as a library's `books`, that keeps the values of several
// features in one order. Ecore marks those features, such as `borrowedBooks` and `returnedBooks`, derived, though they
// are where users see and change the values. The list itself is only storage.
import { EAttribute, EcorePackage, type EStructuralFeature } from "@emf-sapwood/core";
import { annotation } from "./annotations.ts";

const EXTENDED_META_DATA = "http:///org/eclipse/emf/ecore/util/ExtendedMetaData";

/** Whether a feature is a feature map, which users never see as such. */
export function isFeatureMap(feature: EStructuralFeature): boolean {
  return feature instanceof EAttribute && feature.eType !== null
    && feature.eType === EcorePackage.getEClassifier("EFeatureMapEntry");
}

/** Whether a feature's values are kept in a feature map. */
export function isInFeatureMap(feature: EStructuralFeature): boolean {
  return feature.derived && annotation(feature, EXTENDED_META_DATA, "group") !== null;
}

/** Whether a feature's value is computed: it is derived, and not one whose values a feature map keeps. */
export function isComputed(feature: EStructuralFeature): boolean {
  return feature.derived && !isInFeatureMap(feature);
}
