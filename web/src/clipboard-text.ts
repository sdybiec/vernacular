// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Copied objects as text, for the system clipboard: an XMI document that another document or browser tab with the same
 * model reads back. What is read comes from outside, so it is parsed as a document is, and refused unless every object
 * in it is of the model it is pasted into.
 */

import { EReference, PackageRegistry, ResourceSet, type EObject, type EPackage, type EStructuralFeature } from "@emf-sapwood/core";
import { loadXmi, rootNsURI, saveXmi } from "@emf-sapwood/xmi";
import { items } from "./annotations.ts";
import { copyApart } from "./clipboard.ts";
import { isFeatureMap } from "./feature-maps.ts";
import { msg } from "./texts.ts";

/** Says in the text how many references to objects that weren't copied were left out. */
const LEFT_OUT = /<!--vernacular-left-out:(\d{1,9})-->\s*$/;

/** Objects read from text, and how many references to objects outside it were left out. */
export interface ObjectsRead {
  readonly objects: readonly EObject[];
  readonly leftOut: number;
}

/** Why text that holds objects can't be pasted: a phrase that completes "Can't paste: ". */
export class ClipboardTextError extends Error {
  override readonly name = "ClipboardTextError";
}

/**
 * Writes copies as text, without their references to objects outside them and without the values of features that
 * `isSecret` names, such as passwords. Null if a value can't be written as XMI.
 * @param leftOut how many references copying has already left out
 */
export function writeObjects(copies: readonly EObject[], leftOut: number,
  isSecret: (feature: EStructuralFeature) => boolean = () => false): string | null {
  if (copies.length === 0) {
    return null;
  }
  const apart = copyApart(copies);
  const resource = new ResourceSet().createResource("clipboard:/objects.xmi");
  for (const object of apart.copies) {
    withContents(object, (each) => {
      for (const feature of each.eClass().eAllAttributes) {
        if (feature.changeable && isSecret(feature) && each.eIsSet(feature)) {
          each.eUnset(feature);
        }
      }
    });
    resource.contents.add(object);
  }
  try {
    return `${saveXmi(resource, { encoding: "UTF-8" }).trimEnd()}\n<!--vernacular-left-out:${leftOut + apart.leftOut}-->\n`;
  } catch {
    return null; // such as a character XML can't hold
  }
}

/**
 * Reads objects of a model from text. Null if the text isn't XML at all, as when a word was copied.
 * @param packages the model's packages; an object of any other is refused
 * @throws ClipboardTextError if it is XML but not objects of the model, or can't be read
 */
export function readObjects(text: string, packages: Iterable<EPackage>): ObjectsRead | null {
  const xml = text.trim();
  if (!xml.startsWith("<")) {
    return null;
  }
  const known = new Set(packages);
  const set = new ResourceSet();
  let nsURI: string | null = null;
  try {
    nsURI = rootNsURI(new TextEncoder().encode(xml));
  } catch {
    // Not XML, or not that far; said below.
  }
  if (nsURI === null) {
    return null;
  }
  const registry: PackageRegistry = set.packageRegistry;
  known.forEach((each) => each.nsURI !== null && registry.register(each));
  if (![...known].some((each) => each.nsURI === nsURI)) {
    throw new ClipboardTextError(msg("clipboardText.ofAnotherModel"));
  }
  const resource = set.createResource("clipboard:/objects.xmi");
  try {
    loadXmi(resource, xml);
  } catch (e) {
    throw new ClipboardTextError(msg("clipboardText.cantBeRead", (e as Error).message));
  }
  if (resource.errors.length > 0) {
    throw new ClipboardTextError(msg("clipboardText.cantBeRead", resource.errors[0].message));
  }
  const objects = items(resource.contents) as EObject[];
  let leftOut = Number(LEFT_OUT.exec(xml)?.[1] ?? 0);
  for (const root of objects) {
    withContents(root, (each) => {
      if (each.eIsProxy() || !known.has(each.eClass().ePackage!)) {
        throw new ClipboardTextError(msg("clipboardText.ofAnotherModel"));
      }
      leftOut += dropProxies(each);
    });
  }
  return objects.length === 0 ? null : { objects, leftOut };
}

/** Visits an object, then everything it contains. */
function withContents(object: EObject, visit: (each: EObject) => void): void {
  visit(object);
  for (const child of [...object.eContents()]) {
    withContents(child, visit);
  }
}

/** Takes out an object's references into other documents, which nothing here may load; returns how many there were. */
function dropProxies(object: EObject): number {
  let dropped = 0;
  for (const feature of object.eClass().eAllStructuralFeatures) {
    if (feature.derived || !object.eIsSet(feature)) {
      continue;
    }
    if (isFeatureMap(feature)) {
      const map = object.eGet(feature) as Iterable<{ value: unknown }> & { remove(entry: unknown): boolean };
      for (const entry of [...map].filter((each) => isProxy(each.value))) {
        map.remove(entry);
        dropped++;
      }
    } else if (feature instanceof EReference && !feature.container) {
      const value = object.eGet(feature);
      if (!feature.many) {
        if (isProxy(value)) {
          object.eUnset(feature);
          dropped++;
        }
        continue;
      }
      const list = value as Iterable<unknown> & { remove(value: unknown): boolean };
      for (const each of [...list].filter(isProxy)) {
        list.remove(each);
        dropped++;
      }
    }
  }
  return dropped;
}

function isProxy(value: unknown): boolean {
  return value !== null && typeof value === "object" && "eIsProxy" in value && (value as EObject).eIsProxy();
}
