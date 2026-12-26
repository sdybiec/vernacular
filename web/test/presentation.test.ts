// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's presentation and navigator in the browser, from its own model file, as the desktop shows them.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, EEnum, EReference, ResourceSet, type EObject } from "@emf-sapwood/core";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { Navigator, nodeLabel, type TreeNode } from "../src/navigator.ts";
import { Presentation } from "../src/presentation.ts";
import { Preferences } from "../src/preferences.ts";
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

function library() {
  const resource = new ResourceSet().createResource("mem:/library.xmi");
  const root = create(eClass(ePackage, "Library"));
  root.eSet("name", "City Library");
  resource.contents.add(root);
  const add = (feature: string, object: EObject) => (root.eGet(feature) as { add(o: EObject): void }).add(object);
  const writer = (name: string) => {
    const object = create(eClass(ePackage, "Writer"));
    object.eSet("name", name);
    add("writers", object);
    return object;
  };
  const book = (title: string, author: EObject | null = null) => {
    const object = create(eClass(ePackage, "Book"));
    object.eSet("title", title);
    object.eSet("author", author);
    add("books", object);
    return object;
  };
  return { root, writer, book };
}

const labels = (nodes: TreeNode[], presentation: Presentation) => nodes.map((node) => nodeLabel(node, presentation));

test("names come from the file and its translations, else the identifier humanized", () => {
  const presentation = Presentation.fromAnnotations();
  const book = eClass(ePackage, "Book");
  assert.equal(presentation.nameOf(book.getEStructuralFeature("isbn")!), "ISBN");
  assert.equal(presentation.nameOf(book.getEStructuralFeature("title")!), "Title");
  assert.equal(presentation.nameOf(eClass(ePackage, "Library")), "Library");
  const category = ePackage.getEClassifier("Category") as EEnum;
  assert.equal(presentation.enumerator(category, category.getEEnumLiteral("Science")), "Science and nature");
  assert.equal(presentation.groupLabel(eClass(ePackage, "Library").getEStructuralFeature("books") as EReference), "Books");
  presentation.name(book, "Volume");
  assert.equal(presentation.nameOf(book), "Volume");
});

test("labels and tooltips follow the file's templates, styled", () => {
  const presentation = Presentation.fromAnnotations();
  const { writer, book } = library();
  const emma = book("Emma", writer("Austen"));
  emma.eSet("isbn", "978-0141439587");
  assert.equal(presentation.labelText(emma), "Emma by Austen");
  assert.deepEqual(presentation.labelSegments(emma)[0], { text: "Emma", bold: true });
  assert.equal(presentation.tooltipText(emma), "Emma by Austen, ISBN 978-0141439587 (Fiction)");
  assert.equal(presentation.labelText(book("Anonymous")), "Anonymous");
});

test("without a template, a label is the class's name and the name attribute", () => {
  const presentation = Presentation.empty();
  const { writer } = library();
  assert.equal(presentation.labelText(writer("Austen")), "Writer Austen");
});

test("decorations follow their conditions and preferences", () => {
  const presentation = Presentation.fromAnnotations();
  const { writer, book } = library();
  const orphan = book("Anonymous");
  const [decoration] = [...presentation.decorationsOf(orphan).values()];
  assert.equal(decoration.image, new URL("icons/no-author.svg", LIBRARIAN_FILE).href);
  assert.equal(presentation.decorationsOf(book("Emma", writer("Austen"))).size, 0);
  Preferences.default.set("flagUnattributed", false);
  try {
    assert.equal(presentation.decorationsOf(orphan).size, 0);
  } finally {
    Preferences.default.set("flagUnattributed", true);
  }
});

test("the navigator has the file's tabs, groups the library's references and partitions books by letter", () => {
  const presentation = Presentation.fromAnnotations();
  const navigator = new Navigator(presentation);
  const { root, writer, book } = library();
  const austen = writer("Austen");
  book("Persuasion", austen);
  book("emma", austen);
  book("Anonymous");
  book("1984");
  const tabs = navigator.tabs(root.eClass());
  assert.deepEqual(tabs.map((tab) => tab.title), ["People", "Holdings"]);
  const [holdings] = navigator.children({ kind: "object", object: root }, tabs[1].references);
  assert.equal(holdings.kind, "group");
  assert.equal(nodeLabel(holdings, presentation), "Books");
  const partitions = navigator.children(holdings);
  assert.deepEqual(labels(partitions, presentation), ["A", "E", "P", "#"]);
  assert.deepEqual(labels(navigator.children(partitions[1]), presentation), ["emma by Austen"]);
  const anonymous = (navigator.children(partitions[0])[0] as { object: EObject }).object;
  assert.deepEqual(navigator.parent(anonymous), partitions[0]);
});

test("an empty group can be left out until it shows something", () => {
  const presentation = Presentation.fromAnnotations().hideEmptyGroups(eClass(ePackage, "Library"), true);
  const navigator = new Navigator(presentation);
  const { root, writer, book } = library();
  const node = { kind: "object", object: root } as const;
  const [, holdings] = navigator.tabs(root.eClass());
  assert.equal(navigator.hasChildren(node), false);
  assert.deepEqual(navigator.children(node), []);
  assert.deepEqual(navigator.tabChildren(root, holdings), []);
  book("Anonymous");
  assert.deepEqual(labels(navigator.children(node), presentation), ["Books"]);
  navigator.setFilterOn("Hide Books Without an Author", true);
  assert.equal(navigator.hasChildren(node), false, "its objects are all filtered out");
  book("Emma", writer("Austen"));
  assert.deepEqual(labels(navigator.children(node), presentation), ["Writers", "Books"]);
  assert.equal(Presentation.fromAnnotations().isHidingEmptyGroups(root.eClass()), false, "off by default");
});

test("a group's label can say what its owner holds, and its icon be decorated while a condition on the owner holds", () => {
  const books = eClass(ePackage, "Library").getEStructuralFeature("books") as EReference;
  const presentation = Presentation.fromAnnotations().group(books, "Books[ <counter>({books#})</counter>]")
    .decorateGroup(books, "any books: no author", "alert.svg", "bottomRight");
  const navigator = new Navigator(presentation);
  const { root, writer, book } = library();
  const group = () => navigator.children({ kind: "object", object: root })[1];
  assert.equal(nodeLabel(group(), presentation), "Books (0)", "none is a number to show too");
  assert.equal(presentation.groupDecorationsOf(root, books).size, 0);
  const emma = book("Emma");
  assert.equal(nodeLabel(group(), presentation), "Books (1)");
  assert.deepEqual(presentation.groupSegments(root, books).map(({ text, color }) => [text, color]),
    [["Books ", undefined], ["(1)", "counter"]]);
  assert.equal(presentation.groupDecorationsOf(root, books).get("bottomRight")!.image, "alert.svg");
  assert.deepEqual(navigator.parent(emma)!.kind, "partition");
  emma.eSet("author", writer("Austen"));
  assert.equal(presentation.groupDecorationsOf(root, books).size, 0);

  assert.equal(presentation.groupName(root.eClass(), books), "Books", "where there is no object to ask");
  assert.throws(() => presentation.group(books, "Books ({boks#})"), /boks/);
  presentation.group(books, "Books [all]");
  assert.equal(nodeLabel(group(), presentation), "Books [all]", "a name without braces is no template");
});

test("a filter that is on hides what it matches, and books are ordered by title", () => {
  const presentation = Presentation.fromAnnotations().partition(
    eClass(ePackage, "Library").getEStructuralFeature("books") as EReference,
    "none",
  );
  const navigator = new Navigator(presentation);
  const { root, writer, book } = library();
  const austen = writer("Austen");
  book("Persuasion", austen);
  book("Anonymous");
  book("Emma", austen);
  const books = () =>
    labels(navigator.children(navigator.children({ kind: "object", object: root })[1]), presentation);
  assert.deepEqual(books(), ["Anonymous", "Emma by Austen", "Persuasion by Austen"]);
  navigator.setFilterOn("Hide Books Without an Author", true);
  assert.deepEqual(books(), ["Emma by Austen", "Persuasion by Austen"]);
  assert.deepEqual(presentation.packageFilters(ePackage).map((each) => each.name), ["Hide Books Without an Author"]);
});

test("hidden classes are left out", () => {
  const presentation = Presentation.fromAnnotations().hide(eClass(ePackage, "Writer"));
  const navigator = new Navigator(presentation);
  const { root, writer } = library();
  writer("Austen");
  const [writers] = navigator.children({ kind: "object", object: root });
  assert.deepEqual(navigator.children(writers), []);
});

test("read-only conditions and partitioning errors", () => {
  const presentation = Presentation.fromAnnotations();
  const book = eClass(ePackage, "Book");
  const pages = book.getEStructuralFeature("pages")!;
  presentation.readOnlyWhen(pages, "no author");
  const { book: make } = library();
  assert.equal(presentation.isReadOnly(make("Anonymous"), pages), true);
  assert.throws(() => presentation.parsePartitioning("classifier:nope"), /No partition classifier 'nope'/);
  assert.throws(() => presentation.parsePartitioning("lots"), /none, size:N or classifier:ID/);
});

test("columns come from the file, else the defaults, with headers and cell texts", async () => {
  const { TableColumns, columnHeader, cellText, defaultColumns, parseColumns } = await import("../src/columns.ts");
  const presentation = Presentation.fromAnnotations();
  const columns = TableColumns.fromAnnotations();
  const book = eClass(ePackage, "Book");
  const bookColumns = columns.columnsOf(book);
  assert.deepEqual(bookColumns.map((each) => each.id), ["label", "isbn", "pages", "category", "author"]);
  assert.deepEqual(bookColumns.map((each) => columnHeader(each, book, presentation)), ["Book", "ISBN", "Pages", "Category", "Author"]);
  const { writer, book: make } = library();
  const emma = make("Emma", writer("Austen"));
  const category = ePackage.getEClassifier("Category") as EEnum;
  emma.eSet("category", category.getEEnumLiteral("Science"));
  assert.deepEqual(bookColumns.map((each) => cellText(each, emma, presentation)), ["Emma by Austen", "", "0", "Science and nature", "Austen"]);
  const writerClass = eClass(ePackage, "Writer");
  assert.deepEqual(defaultColumns(writerClass).map((each) => each.id), ["label", "name"]);
  const [, path] = parseColumns(book, "label, author.name");
  assert.equal(columnHeader(path, book, presentation), "Author Name");
  assert.equal(cellText(path, emma, presentation), "Austen");
  assert.equal(path.width, undefined);
  assert.throws(() => parseColumns(book, "titel"), /Book has no feature 'titel' for a column/);
});
