// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's model and model file, read from the example, so the browser reads the same files as the desktop.
import { readFileSync } from "node:fs";
import { EClass, EPackage } from "@emf-sapwood/core";
import { loadEcore } from "../src/metamodels.ts";

export const LIBRARIAN = new URL("../../examples/com.humanfactor.emf.vernacular.examples.library/", import.meta.url);
export const LIBRARIAN_FILE = new URL("model/library.vernacular", LIBRARIAN).href;

export function librarianText(path: string): string {
  return readFileSync(new URL(path, LIBRARIAN), "utf8");
}

let library: Promise<EPackage> | null = null;

/** Librarian's current model, version 2.0.0. */
export function libraryPackage(): Promise<EPackage> {
  library ??= loadEcore([
    { uri: new URL("model/versions/2.0.0/library.ecore", LIBRARIAN).href, contents: librarianText("model/versions/2.0.0/library.ecore") },
  ]).then(([ePackage]) => ePackage);
  return library;
}

export function eClass(ePackage: EPackage, name: string): EClass {
  const classifier = ePackage.getEClassifier(name);
  if (!(classifier instanceof EClass)) {
    throw new Error(`no class ${name}`);
  }
  return classifier;
}
