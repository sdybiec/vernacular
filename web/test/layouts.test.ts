// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's wizard and form layouts in the browser, as the desktop's Initialization and ObjectForm give them.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, ResourceSet, type EObject } from "@emf-sapwood/core";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { Layouts, ObjectForm, Page } from "../src/layouts.ts";
import { Presentation } from "../src/presentation.ts";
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

function books(): { book: EObject; austen: EObject } {
  const resource = new ResourceSet().createResource("mem:/library.xmi");
  const root = create(eClass(ePackage, "Library"));
  resource.contents.add(root);
  const austen = create(eClass(ePackage, "Writer"));
  austen.eSet("name", "Austen");
  (root.eGet("writers") as { add(o: EObject): void }).add(austen);
  const book = create(eClass(ePackage, "Book"));
  book.eSet("title", "Emma");
  (root.eGet("books") as { add(o: EObject): void }).add(book);
  return { book, austen };
}

test("wizard pages come from the model file, with sections and path fields", () => {
  const layouts = Layouts.fromAnnotations();
  const pages = layouts.wizardPages(eClass(ePackage, "Book"));
  assert.deepEqual(pages.map((page) => page.title), ["Book", "Details"]);
  assert.deepEqual(Page.features(pages[0]).map((f) => f.name), ["title", "isbn"]);
  const [catalog, author] = pages[1].sections;
  assert.equal(catalog.title, "Catalog");
  assert.equal(catalog.columns, 2);
  assert.deepEqual(catalog.fields.map((f) => f.feature?.name), ["pages", "category"]);
  assert.equal(author.fields[1].path?.toString(), "author.bookCount");
  assert.equal(author.fields[1].label, "Books by them");
});

test("a form uses the wizard layout when a class has no form of its own", () => {
  const { book } = books();
  const form = ObjectForm.of(book, Layouts.fromAnnotations());
  assert.deepEqual(form.pages.map((page) => page.title), ["Book", "Details"]);
  assert.deepEqual(form.fields.map((field) => field.label), ["Title", "ISBN", "Pages", "Category", "Author", "Books by them"]);
});

test("fields show values, hide by condition and set values from text", () => {
  const { book, austen } = books();
  const form = ObjectForm.of(book, Layouts.fromAnnotations());
  const count = form.fields.find((field) => field.label === "Books by them")!;
  assert.equal(count.shown, false);
  assert.equal(count.editable, false);
  assert.equal(form.field("title")!.text, "Emma");
  assert.equal(form.field("category")!.text, "Fiction");

  form.field("author")!.setValue(austen);
  assert.equal(count.shown, true);
  assert.equal(form.field("author")!.text, "Austen");

  assert.equal(form.field("pages")!.setText("412"), null);
  assert.equal(book.eGet("pages"), 412);
  assert.match(form.field("pages")!.setText("many")!, /^Pages: 'many' is not a valid/);
  assert.equal(book.eGet("pages"), 412);

  assert.equal(form.field("category")!.setText("Science and nature"), null);
  assert.equal(form.field("category")!.text, "Science and nature");
  assert.equal(form.field("isbn")!.setText(""), null);
  assert.equal(book.eIsSet("isbn"), false);
});

test("a refused change is the field's error", () => {
  const { book } = books();
  const form = ObjectForm.of(book, Layouts.fromAnnotations(), {
    set: () => {
      throw new Error("Title can't be changed.");
    },
  });
  form.field("title")!.setText("Persuasion");
  assert.equal(form.field("title")!.error, "Title can't be changed.");
  assert.equal(book.eGet("title"), "Emma");
});

test("choices for references and enumerations", () => {
  const { book, austen } = books();
  const form = ObjectForm.of(book, Layouts.fromAnnotations());
  assert.deepEqual(form.field("author")!.choices, [null, austen]);
  const category = form.field("category")!;
  assert.equal(category.required, false);
  assert.deepEqual(category.choices.map((each) => form.presentation.text(each)),
    [null, "Fiction", "Biography", "Science and nature", "History"]);
});

test("code overrides the file; specs are checked; defaults lay out every feature", () => {
  const book = eClass(ePackage, "Book");
  const layouts = Layouts.fromAnnotations().form(book, "Short: title");
  assert.deepEqual(layouts.formPages(create(book)).map((page) => page.title), ["Short"]);
  assert.deepEqual(layouts.wizardPages(book).map((page) => page.title), ["Book", "Details"]);
  assert.throws(() => layouts.wizard(book, "Book: nope"), {
    message: `Wizard "Book: nope" for Book: no feature named 'nope'`,
  });
  assert.throws(() => layouts.form(book, "title | "), { message: `Form "title | " for Book: page 2 has no features` });
  assert.deepEqual(Layouts.empty(Presentation.empty()).wizard(book, "title | isbn").wizardPages(book)
    .map((page) => page.title), ["Book (1 of 2)", "Book (2 of 2)"]);

  const plain = Layouts.empty(Presentation.empty()).formPages(create(eClass(ePackage, "Writer")));
  assert.equal(plain.length, 1);
  assert.equal(plain[0].title, "Writer");
  assert.ok(Page.features(plain[0]).some((f) => f.name === "name"));
});
