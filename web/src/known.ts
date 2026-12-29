// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Reads values so that one nobody knows is no value, rather than its type's default, as the desktop's KnownValues. A model
// says that a value can be unknown with EMF's own setting: an unsettable attribute, such as a year of birth, that isn't set.

import { EAttribute, type EObject, type EStructuralFeature } from "@emf-sapwood/core";

/** Whether a feature's value can be unknown: it is a single-valued unsettable attribute, and not derived. */
export function canBeUnknown(feature: EStructuralFeature | null): boolean {
  return feature instanceof EAttribute && feature.unsettable && !feature.many && !feature.derived;
}

/** An object's value for a feature, or null if it is unknown: it can be, and isn't set. */
export function knownValue(object: EObject, feature: EStructuralFeature): unknown {
  return canBeUnknown(feature) && !object.eIsSet(feature) ? null : object.eGet(feature);
}

/** Whether a feature is a single yes or no. */
export function isYesOrNo(feature: EStructuralFeature | null): boolean {
  return feature instanceof EAttribute && !feature.many
    && /^(boolean|java\.lang\.Boolean)$/.test(feature.eAttributeType?.instanceClassName ?? "");
}
