// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A Librarian document through Bindery's XMI engine: forms and actions change it by commands, which undo,
// and its problems follow every change.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, MemoryURIHandler, URI, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Column } from "../src/columns.ts";
import { VernacularDocument } from "../src/document.ts";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { Validator } from "../src/validation.ts";
import { eClass, LIBRARIAN_FILE, librarianText, libraryPackage } from "./fixtures.ts";

let ePackage: Awaited<ReturnType<typeof libraryPackage>>;

before(async () => {
  ePackage = await libraryPackage();
  await loadVernacularFiles(ePackage, {
    uri: LIBRARIAN_FILE,
    contents: librarianText("model/library.vernacular"),
    translations: [librarianText("model/library.properties")],
  });
});

after(() => FileSettings.unregister(ePackage));

async function librarian(): Promise<{ document: VernacularDocument; memory: MemoryURIHandler; engines: EDocumentEngines }> {
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const root = create(eClass(ePackage, "Library"));
  root.eSet("name", "City Library");
  const book = create(eClass(ePackage, "Book"));
  book.eSet("title", "Emma");
  (root.eGet("books") as { add(o: EObject): void }).add(book);
  const document = await VernacularDocument.create(engines, "mem:/City.library", root, {
    validator: Validator.fromAnnotations([ePackage]),
  });
  return { document, memory, engines };
}

function firstBook(document: VernacularDocument): EObject {
  return [...(document.root.eGet("books") as Iterable<EObject>)][0];
}

test("a form changes the model by commands that undo", async () => {
  const { document } = await librarian();
  const book = firstBook(document);
  assert.equal(document.isSaveNeeded, false);
  const form = document.form(book);
  assert.equal(form.field("pages")!.setText("320"), null);
  assert.equal(book.eGet("pages"), 320);
  assert.equal(document.isSaveNeeded, true);
  assert.equal(document.canUndo, true);
  document.undo();
  assert.equal(book.eGet("pages"), 0);
  assert.equal(document.isSaveNeeded, false);
  document.redo();
  assert.equal(book.eGet("pages"), 320);
});

test("the file's action runs under its label and undoes", async () => {
  const { document } = await librarian();
  const book = firstBook(document);
  const actions = document.actionsFor([book]);
  assert.deepEqual(actions.map((a) => a.label), ["File Under Science"]);
  document.run(actions[0], [book]);
  assert.equal(document.presentation.text(book.eGet("category")), "Science and nature");
  assert.equal(document.undoLabel, "Undo File Under Science");
  assert.throws(() => document.run(actions[0], [book]), { message: "Only when category = Fiction" });
  document.undo();
  assert.equal(document.presentation.text(book.eGet("category")), "Fiction");
});

test("problems follow changes", async () => {
  const { document } = await librarian();
  const book = firstBook(document);
  assert.equal(document.problems.problemsOf(book)[0].message, "Choose who wrote Emma, or file it under another category.");
  document.run(document.actionsFor([book])[0], [book]);
  await document.save();
  await document.validate();
  assert.equal(document.problems.severityOf(document.root), null);
  const heard: string[] = [];
  document.onChange((change) => heard.push(change));
  document.set(book, book.eClass().getEStructuralFeature("isbn")!, "123");
  await document.validate();
  assert.equal(document.problems.severityOf(document.root), "warning");
  assert.ok(heard.includes("model") && heard.includes("problems") && heard.includes("dirty"));
  document.undo();
  await document.validate();
  assert.equal(document.problems.severityOf(document.root), null);
});

test("save writes through Bindery and a read-only document refuses changes", async () => {
  const { document, memory, engines } = await librarian();
  const book = firstBook(document);
  document.set(book, book.eClass().getEStructuralFeature("title")!, "Persuasion");
  await document.save();
  assert.equal(document.isSaveNeeded, false);
  const saved = new TextDecoder().decode((await memory.read(URI.createURI("mem:/City.library"))).contents);
  assert.match(saved, /title="Persuasion"/);
  await document.close();

  const readOnly = await VernacularDocument.open(engines, "mem:/City.library", {}, { readOnly: true });
  const reopened = firstBook(readOnly);
  assert.equal(reopened.eGet("title"), "Persuasion");
  assert.throws(() => readOnly.set(reopened, reopened.eClass().getEStructuralFeature("title")!, "Emma"),
    { message: "City is read-only." });
  assert.equal(readOnly.form(reopened).field("title")!.editable, false);
});

test("a table cell edits its column's feature by a command that undoes, or says why it can't", async () => {
  const { document, engines } = await librarian();
  const book = firstBook(document);
  const type = book.eClass();
  const feature = (name: string) => type.getEStructuralFeature(name)!;
  const pages = document.cell(Column.of(feature("pages")), book)!;
  assert.equal(pages.form.object, book);
  assert.equal(pages.editable, true);
  assert.equal(pages.readOnlyReason, null);
  assert.equal(pages.setText("320"), null);
  assert.equal(book.eGet("pages"), 320);
  document.undo();
  assert.equal(book.eIsSet(feature("pages")), false);
  // A conversion's error is kept, and nothing changes.
  assert.match(pages.setText("many")!, /.+/);
  assert.equal(book.eIsSet(feature("pages")), false);
  // The label and computed columns have no field to edit.
  assert.equal(document.cell(Column.label(), book), null);
  assert.equal(document.cell(Column.computed(type, "twice", "Twice", () => 2), book), null);
  // A read-only document says so.
  await document.save();
  await document.close();
  const readOnly = await VernacularDocument.open(engines, "mem:/City.library", {}, { readOnly: true });
  const cell = readOnly.cell(Column.of(feature("title")), firstBook(readOnly))!;
  assert.equal(cell.editable, false);
  assert.equal(cell.readOnlyReason, "the document is read-only");
});
