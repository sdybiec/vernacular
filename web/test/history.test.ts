// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's history on a Vellum server (docs/customization.md, Stage 30): its commits, a past version opened
// read-only, and what changed since, on Vellum's real engine and an in-memory server.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, type EObject, type EPackage } from "@emf-sapwood/core";
import { RemoveCommand } from "@emf-sapwood/edit";
import { VernacularDocument } from "../src/document.ts";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { type ChangedObject, commitTime } from "../src/history.ts";
import { eClass, LIBRARIAN_FILE, librarianText, libraryPackage } from "./fixtures.ts";
import { Browser, newServer } from "./vellum-support.ts";

const URI = "vellum://models.example.com/city/city";
let ePackage: EPackage;

before(async () => {
  ePackage = await libraryPackage();
  await loadVernacularFiles(ePackage, {
    uri: LIBRARIAN_FILE,
    contents: librarianText("model/library.vernacular"),
    translations: [librarianText("model/library.properties")],
  });
});

after(() => FileSettings.unregister(ePackage));

const listOf = (object: EObject, feature: string) => object.eGet(feature) as Iterable<EObject> & { add(o: EObject): void };
const books = (document: VernacularDocument): EObject[] => [...listOf(document.root, "books")];
const feature = (object: EObject, name: string) => object.eClass().getEStructuralFeature(name)!;
const made = (name: string, values: Record<string, unknown>): EObject => {
  const object = create(eClass(ePackage, name));
  Object.entries(values).forEach(([key, value]) => object.eSet(key, value));
  return object;
};

/** A library shared with two authors and two books, then committed twice: a new title, then a new author and a deletion. */
async function setUp() {
  const engines = new Browser(new Map([["models.example.com", newServer()]]), "ana").engines(ePackage.nsURI!);
  const root = made("Library", { name: "City Library" });
  const austen = made("Writer", { name: "Austen" });
  const darwin = made("Writer", { name: "Darwin" });
  [austen, darwin].forEach((each) => listOf(root, "writers").add(each));
  listOf(root, "books").add(made("Book", { title: "Emma", author: austen }));
  listOf(root, "books").add(made("Book", { title: "Persuasion", author: austen }));
  const document = await VernacularDocument.create(engines, URI, root);
  const [emma, persuasion] = books(document);
  document.set(emma, feature(emma, "title"), "Emma, a novel");
  await document.commit("A longer title");
  const [, darwinNow] = [...listOf(document.root, "writers")];
  document.set(emma, feature(emma, "author"), darwinNow);
  document.execute(new RemoveCommand(document.document.editingDomain, document.root, feature(document.root, "books") as never,
    [persuasion]));
  await document.commit("Darwin's Emma");
  return { engines, document, emma };
}

const summary = (rows: readonly ChangedObject[]) => rows.map((row) =>
  [row.label, row.change, ...row.features.map((each) => `${each.name}: ${each.then} > ${each.now}`)]);

test("commits are listed newest first with their comments, and an object's are those that changed it", async () => {
  const { document, emma } = await setUp();
  assert.equal(document.keepsHistory, true);
  const commits = await document.commits();
  assert.deepEqual(commits.slice(0, 2).map((each) => [each.comment, each.user]),
    [["Darwin's Emma", "ana"], ["A longer title", "ana"]]);
  assert.equal(commits.length, 3);
  assert.equal((await document.commits(emma)).length, 3);
  const austen = [...listOf(document.root, "writers")][0];
  assert.ok((await document.commits(austen)).every((each) => each.comment !== "A longer title"));
});

test("a file keeps no history", async () => {
  const { engines } = await setUp();
  const file = await VernacularDocument.create(engines, "mem:/City.library", made("Library", { name: "City" }));
  assert.equal(file.keepsHistory, false);
  assert.deepEqual(await file.commits(), []);
  await assert.rejects(file.openPast({ id: "1", time: new Date(), user: "", comment: "" }), /City has no history/);
});

test("a past version opens read-only beside the document, and its history stops at its commit", async () => {
  const { document, emma } = await setUp();
  const [, second, first] = await document.commits();
  const past = await document.openPast(first);
  assert.equal(past.isReadOnly, true);
  assert.equal(past.asOf, first);
  assert.equal(past.present, document);
  assert.equal(document.asOf, null);
  assert.equal(document.present, document);
  assert.deepEqual(books(past).map((each) => each.eGet("title")), ["Emma", "Persuasion"]);
  assert.equal(past.presentation, document.presentation);
  assert.throws(() => past.set(books(past)[0], feature(books(past)[0], "title"), "X"), /read-only/);
  assert.equal((await past.commits()).length, 1);
  assert.equal(document.counterpart(emma, past), books(past)[0]);
  assert.equal(past.counterpart(books(past)[1], document), null, "deleted since");

  // A version opened from a past one is a version of the same document.
  const other = await past.openPast(second);
  assert.equal(other.present, document);
  assert.equal(books(other)[0].eGet("title"), "Emma, a novel");
  await other.close();
  await past.close();
  assert.equal(document.document.isOpen, true);
  assert.equal(books(document)[0].eGet("title"), "Emma, a novel");
});

test("Compare lists what was changed, added and deleted since, uncommitted changes included", async () => {
  const { document } = await setUp();
  const [latest, second, first] = await document.commits();
  assert.deepEqual(summary(await document.compareWithNow(latest)), []);
  const since = summary(await document.compareWithNow(second));
  assert.deepEqual(since, [
    ["Emma, a novel by Darwin", "changed", "Author: Austen > Darwin"],
    ["Persuasion by Austen", "deleted"],
  ]);
  document.execute(document.newObject(document.root, document.newChildren(document.root).find((each) => each.eClass.name === "Writer")!)
    .command());
  const writer = [...listOf(document.root, "writers")][2];
  const all = await document.compareWithNow(first);
  assert.ok(all.some((row) => row.now === writer && row.change === "added" && row.then === null));
  const emma = all.find((row) => row.change === "changed")!;
  assert.deepEqual(emma.features.map((each) => each.name), ["Title", "Author"]);
  assert.equal(emma.now, books(document)[0]);
  // From a past version, Compare still compares with now.
  const past = await document.openPast(second);
  assert.equal((await past.compareWithNow(first)).length, all.length);
  await past.close();
});

test("a commit whose time the server didn't record shows none", () => {
  const commit = { id: "1", user: "ana", comment: "" };
  assert.equal(commitTime({ ...commit, time: new Date(0) }), "");
  assert.match(commitTime({ ...commit, time: new Date(2026, 11, 22, 14, 3) }), /2026/);
});
