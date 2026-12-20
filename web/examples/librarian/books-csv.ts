// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Books as CSV, as the desktop example's BooksCsv: one book a line, title, ISBN, pages, category and author's name,
// after a header line. Importing adds the books to the library, and a writer for each author it doesn't know yet.
import { create, EDataType, EEnum, type EClass, type EFactory, type EList, type EObject, type EPackage,
  type EStructuralFeature } from "@emf-sapwood/core";
import { AddCommand, CompoundCommand, type Command } from "@emf-sapwood/edit";
import type { Exporter, Importer } from "../../src/index.ts";

export const HEADER = ["title", "isbn", "pages", "category", "author"] as const;

/** File > Export's "Books as CSV" and File > Import's "Books from CSV", for Librarian's package. */
export function booksCsv(ePackage: EPackage): { readonly importer: Importer; readonly exporter: Exporter } {
  const bookClass = ePackage.getEClassifier("Book") as EClass;
  const writerClass = ePackage.getEClassifier("Writer") as EClass;
  const feature = (name: string) => bookClass.getEStructuralFeature(name)!;
  const writerName = writerClass.getEStructuralFeature("name")!;
  const list = (owner: EObject, name: string) => owner.eGet(name) as EList<EObject>;

  const exporter: Exporter = {
    name: "Books as CSV",
    extensions: ["csv"],
    mediaType: "text/csv",
    write(document) {
      let text = line(HEADER);
      for (const book of list(document.root, "books")) {
        text += line(HEADER.map((name) => {
          const each = feature(name);
          const type = each.eType;
          // A category always has a value: the first, Fiction, unless set.
          const value = book.eIsSet(each) || type instanceof EEnum ? book.eGet(each) : null;
          if (value === null || value === undefined) {
            return "";
          }
          if (type instanceof EDataType) {
            return factoryOf(type).convertToString(type, value) ?? "";
          }
          return String((value as EObject).eGet(writerName) ?? "");
        }));
      }
      return text;
    },
  };

  const importer: Importer = {
    name: "Books from CSV",
    extensions: ["csv"],
    async read(document, source) {
      const library = document.root;
      const writers = new Map<string, EObject>();
      for (const writer of list(library, "writers")) {
        const name = String(writer.eGet(writerName) ?? "");
        if (!writers.has(name)) {
          writers.set(name, writer);
        }
      }
      const newWriters: EObject[] = [];
      const books: EObject[] = [];
      const lines = (await source.text()).split(/\r?\n/);
      for (let i = 1; i < lines.length; i++) {
        const text = lines[i];
        if (text.trim() === "") {
          continue;
        }
        const fields = parseLine(text);
        const book = create(bookClass);
        for (let f = 0; f < HEADER.length - 1 && f < fields.length; f++) {
          if (fields[f] !== "") {
            set(book, feature(HEADER[f]), fields[f], i + 1);
          }
        }
        const author = fields.length >= HEADER.length ? fields[HEADER.length - 1] : "";
        if (author !== "") {
          let writer = writers.get(author);
          if (writer === undefined) {
            writer = create(writerClass);
            writer.eSet(writerName, author);
            writers.set(author, writer);
            newWriters.push(writer);
          }
          book.eSet(feature("author"), writer);
        }
        books.push(book);
      }
      if (books.length === 0) {
        return null;
      }
      const domain = document.document.editingDomain;
      const commands: Command[] = [];
      if (newWriters.length > 0) {
        commands.push(new AddCommand(domain, library, library.eClass().getEStructuralFeature("writers")!, newWriters));
      }
      commands.push(new AddCommand(domain, library, library.eClass().getEStructuralFeature("books")!, books));
      return new CompoundCommand(commands, "Import books");
    },
  };
  return { importer, exporter };
}

/** The factory of a data type's own package, which reads and writes its values. */
function factoryOf(type: EDataType): EFactory {
  return type.ePackage!.eGet("eFactoryInstance") as EFactory;
}

function set(book: EObject, feature: EStructuralFeature, text: string, number: number): void {
  const type = feature.eType as EDataType;
  try {
    const value = factoryOf(type).createFromString(type, text);
    if (value === null || value === undefined) {
      throw new Error("no value");
    }
    book.eSet(feature, value);
  } catch {
    throw new Error(`Line ${number}: '${text}' isn't a ${feature.name}`);
  }
}

/** A line of CSV: fields with a comma or a quote are quoted, quotes doubled. */
export function line(fields: readonly string[]): string {
  return fields.map((field) => field.includes(",") || field.includes("\"") ? `"${field.replaceAll("\"", "\"\"")}"` : field)
    .join(",") + "\n";
}

/** The fields of a line of CSV, trimmed, as the desktop reads them. */
export function parseLine(text: string): string[] {
  const fields: string[] = [];
  let field = "";
  let quoted = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (quoted) {
      if (c === "\"" && text[i + 1] === "\"") {
        field += "\"";
        i++;
      } else if (c === "\"") {
        quoted = false;
      } else {
        field += c;
      }
    } else if (c === "\"") {
      quoted = true;
    } else if (c === ",") {
      fields.push(field.trim());
      field = "";
    } else {
      field += c;
    }
  }
  fields.push(field.trim());
  return fields;
}
