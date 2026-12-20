// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Paths, conditions, labels, tree order and the dependency engine on Librarian's model, as the desktop's tests use it.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, EEnum, ResourceSet, type EObject } from "@emf-sapwood/core";
import { Condition } from "../src/condition.ts";
import { ChangeBatches, Dependencies } from "../src/dependencies.ts";
import { LabelTemplate } from "../src/label.ts";
import { ModelPath } from "../src/path.ts";
import { Preferences, preference } from "../src/preferences.ts";
import { TreeOrder } from "../src/tree.ts";
import { eClass, libraryPackage } from "./fixtures.ts";

async function library() {
  const ePackage = await libraryPackage();
  const set = new ResourceSet();
  const resource = set.createResource("mem:/library.xmi");
  const root = create(eClass(ePackage, "Library"));
  resource.contents.add(root);
  const writer = (name: string) => {
    const object = create(eClass(ePackage, "Writer"));
    object.eSet("name", name);
    (root.eGet("writers") as { add(o: EObject): void }).add(object);
    return object;
  };
  const book = (title: string, author: EObject | null = null) => {
    const object = create(eClass(ePackage, "Book"));
    object.eSet("title", title);
    object.eSet("author", author);
    (root.eGet("books") as { add(o: EObject): void }).add(object);
    return object;
  };
  const category = ePackage.getEClassifier("Category") as EEnum;
  return { ePackage, set, root, writer, book, category, bookClass: eClass(ePackage, "Book") };
}

const text = (value: unknown) => (value === null || value === undefined ? null : typeof value === "object" ? "obj" : String(value));

test("paths reach along features and up to containers", async () => {
  const { root, writer, book, bookClass } = await library();
  const austen = writer("Austen");
  const emma = book("Emma", austen);
  assert.deepEqual(ModelPath.parse(bookClass, "author.name").reach(emma), ["Austen"]);
  assert.deepEqual(ModelPath.parse(bookClass, "^").reach(emma), [root]);
  assert.throws(() => ModelPath.parse(bookClass, "autor"), /autor/);
});

test("conditions test values, references, enumerations and preferences", async () => {
  const { writer, book, bookClass, category } = await library();
  const orphan = book("Anonymous");
  const emma = book("Emma", writer("Austen"));
  emma.eSet("category", category.getEEnumLiteral("Fiction"));
  assert.equal(Condition.parse(bookClass, "no author").test(orphan), true);
  assert.equal(Condition.parse(bookClass, "no author").test(emma), false);
  assert.equal(Condition.parse(bookClass, "category = Fiction").test(emma), true);
  assert.equal(Condition.parse(bookClass, "author and category = Science").test(emma), false);
  Preferences.default.declare(preference("testFlag", "boolean", "false"));
  try {
    const flagged = Condition.parse(bookClass, "no author and $testFlag");
    assert.deepEqual([...flagged.preferences], ["testFlag"]);
    assert.equal(flagged.test(orphan), false);
    Preferences.default.set("testFlag", true);
    assert.equal(flagged.test(orphan), true);
  } finally {
    Preferences.default.reset("testFlag");
    Preferences.default.undeclare("testFlag");
  }
  assert.throws(() => Condition.parse(bookClass, "category = Poetry"), /Poetry/);
});

test("label templates render optional parts and styles", async () => {
  const { writer, book, bookClass } = await library();
  const template = LabelTemplate.compile("<bold>{title}</bold>[ <qualifier>by {author.name}</qualifier>]", bookClass);
  assert.equal(template.render(book("Anonymous"), text), "Anonymous");
  const emma = book("Emma", writer("Austen"));
  assert.equal(template.render(emma, text), "Emma by Austen");
  assert.deepEqual(template.renderStyled(emma, text), [
    { text: "Emma", bold: true },
    { text: " " },
    { text: "by Austen", color: "qualifier" },
  ].map((segment) => ({ bold: false, italic: false, ...segment })).map(clean));
});

function clean(segment: Record<string, unknown>) {
  return Object.fromEntries(Object.entries(segment).filter(([, value]) => value !== false && value !== undefined));
}

test("tree order sorts by a path, missing values last", async () => {
  const { book, bookClass } = await library();
  const values = [book("b"), book("A"), book("c")];
  values[1].eUnset("title");
  const sorted = TreeOrder.parse(bookClass, "title").sort(values, () => "");
  assert.deepEqual(sorted.map((each) => each.eGet("title")), ["b", "c", null]);
});

test("watches fire once per batch when anything along a path changes", async () => {
  const { set, writer, book, bookClass } = await library();
  const batches = ChangeBatches.install(set);
  const dependencies = new Dependencies();
  const austen = writer("Austen");
  const bronte = writer("Bronte");
  const emma = book("Emma", austen);
  let fired = 0;
  dependencies.watch(emma, [ModelPath.parse(bookClass, "author.name")], () => fired++);
  austen.eSet("name", "Jane Austen");
  assert.equal(fired, 1);
  emma.eSet("author", bronte);
  assert.equal(fired, 2);
  austen.eSet("name", "J. Austen");
  assert.equal(fired, 2, "the old author no longer matters");
  batches.run(() => {
    bronte.eSet("name", "Charlotte");
    bronte.eSet("name", "Charlotte Bronte");
  });
  assert.equal(fired, 3);
  dependencies.dispose();
  bronte.eSet("name", "C. Bronte");
  assert.equal(fired, 3);
});
