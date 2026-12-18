// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Reading annotations on an Ecore model, as the desktop's ModelAnnotations and Presentation do.
import type { EModelElement, EObject } from "@emf-sapwood/core";
import { EClass, EStructuralFeature, ENamedElement } from "@emf-sapwood/core";

/** The source of domain annotations: `onDelete`, `dependsOn` and `category`. */
export const MODEL_SOURCE = "http://www.humanfactor.com/vernacular/model";

/** The source of presentation annotations, the shortcuts a Vernacular model file can replace. */
export const PRESENTATION_SOURCE = "http://www.humanfactor.com/vernacular/presentation";

/** The domain keys still read from the presentation source, with a warning. */
const MOVED = new Set(["onDelete", "dependsOn"]);

const warned = new WeakMap<EModelElement, Set<string>>();

let warnings: (message: string) => void = (message) => console.warn(message);

/** Sends the warnings about domain keys under the presentation source somewhere else; by default, the console. */
export function setAnnotationWarnings(handler: (message: string) => void): void {
  warnings = handler;
}

/** The value of a key in an element's annotation from `source`, or null if it has none. */
export function annotation(element: EModelElement, source: string, key: string): string | null {
  const found = element.getEAnnotation(source);
  if (found === null) {
    return null;
  }
  for (const entry of items(found.eGet("details"))) {
    if ((entry as EObject).eGet("key") === key) {
      const value = (entry as EObject).eGet("value");
      return typeof value === "string" ? value : null;
    }
  }
  return null;
}

/**
 * An element's domain annotation for a key, or null. An `onDelete` or `dependsOn` found only under the presentation
 * source is returned too, with a warning, once per element and key.
 */
export function domainAnnotation(element: EModelElement, key: string): string | null {
  const value = annotation(element, MODEL_SOURCE, key);
  if (value !== null || !MOVED.has(key)) {
    return value;
  }
  const old = annotation(element, PRESENTATION_SOURCE, key);
  if (old !== null) {
    let keys = warned.get(element);
    if (keys === undefined) {
      keys = new Set();
      warned.set(element, keys);
    }
    if (!keys.has(key)) {
      keys.add(key);
      warnings(
        `The '${key}' annotation of ${elementName(element)} is under ${PRESENTATION_SOURCE}; ` +
          `it belongs under ${MODEL_SOURCE}, where it is read first`,
      );
    }
  }
  return old;
}

/** A feature's category, or null if it has none. */
export function category(feature: EStructuralFeature): string | null {
  const value = domainAnnotation(feature, "category");
  return value === null || value.trim() === "" ? null : value.trim();
}

/** An element's presentation annotation for a key, or null. */
export function presentationAnnotation(element: EModelElement, key: string): string | null {
  return annotation(element, PRESENTATION_SOURCE, key);
}

/** `Class.feature` for a feature, otherwise the element's name. */
export function elementName(element: EModelElement): string {
  if (element instanceof EStructuralFeature && element.eContainingClass !== null) {
    return `${element.eContainingClass.name}.${element.name}`;
  }
  return element instanceof ENamedElement ? String(element.name) : String(element);
}

/** The values of a many-valued feature, or of a single one, as an array. */
export function items(value: unknown): unknown[] {
  if (value === null || value === undefined) {
    return [];
  }
  if (typeof (value as { toArray?: unknown }).toArray === "function") {
    return (value as { toArray(): unknown[] }).toArray();
  }
  if (typeof value === "object" && Symbol.iterator in value) {
    return [...(value as Iterable<unknown>)];
  }
  return [value];
}

/** Whether `feature` is one of the class's features, its own or inherited. */
export function hasFeature(eClass: EClass, feature: EStructuralFeature): boolean {
  return eClass.eAllStructuralFeatures.includes(feature);
}
