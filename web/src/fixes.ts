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
 * Quick fixes, as the desktop's `Fix` and `ModelChanges`: named changes to the model that a rule offers with a problem,
 * for the user to choose. A fix only describes its changes, so a document can make them as one undoable command
 * (`VernacularDocument.fix`).
 */

import type { EObject, EStructuralFeature } from "@emf-sapwood/core";

/** The changes a fix can make. They are collected first, and made together once all of them are allowed. */
export interface ModelChanges {
  /** Sets a feature's value. */
  set(object: EObject, feature: EStructuralFeature, value: unknown): void;
  /** Unsets a feature. */
  unset(object: EObject, feature: EStructuralFeature): void;
  /** Adds a value to a many-valued feature. */
  add(owner: EObject, feature: EStructuralFeature, value: unknown): void;
  /** Removes a value from a many-valued feature. */
  remove(owner: EObject, feature: EStructuralFeature, value: unknown): void;
  /** Deletes an object from its container and removes references to it. */
  delete(object: EObject): void;
}

export interface Fix {
  /** The label shown to the user, such as "Set Pages to 900", which is also the undo label. */
  readonly label: string;
  /** Describes the changes. Called once each time the fix is applied. */
  apply(changes: ModelChanges): void;
}

export const Fix = {
  of(label: string, apply: (changes: ModelChanges) => void): Fix {
    return { label, apply };
  },

  /** A fix that sets one feature. */
  set(label: string, object: EObject, feature: EStructuralFeature, value: unknown): Fix {
    return { label, apply: (changes) => changes.set(object, feature, value) };
  },

  /** A fix that unsets one feature. */
  unset(label: string, object: EObject, feature: EStructuralFeature): Fix {
    return { label, apply: (changes) => changes.unset(object, feature) };
  },

  /** A fix that deletes an object, removing references to it. */
  delete(label: string, object: EObject): Fix {
    return { label, apply: (changes) => changes.delete(object) };
  },
};
