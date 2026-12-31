// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What Librarian says in code, from the properties files beside its model file, as the Java example's Library.text().
import type { EOperation, EClass, EPackage } from "@emf-sapwood/core";
import { formatMessage, modelText, Presentation } from "../../src/index.ts";

/** A text by its key, with its places filled in. */
export function text(ePackage: EPackage, key: string, ...values: readonly unknown[]): string {
  const found = modelText(ePackage, `%${key}`);
  return found === null ? key : values.length === 0 ? found : formatMessage(found, ...values);
}

/** The model file names no operations, so the one there is, and its parameter, are named here. */
export function librarianPresentation(ePackage: EPackage): Presentation {
  const addBook = (ePackage.getEClassifier("Writer") as EClass).eOperations.get(0) as EOperation;
  return Presentation.fromAnnotations()
    .name(addBook, text(ePackage, "addBook"))
    .name(addBook.eParameters.get(0), text(ePackage, "title"));
}
