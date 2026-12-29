// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A feature map named on a form: its lists' values in their one order, as the desktop's MixedListFormTest checks.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { Behavior, fillsInPage, Layouts, Page, readVernacularFile, vernacularFileProblems } from "../src/index.ts";
import { READING, reading } from "./reading.ts";

const model = () => reading(readFileSync(new URL(READING, import.meta.url), "utf8"));

test("a form shows a mixed list only if it names it", async () => {
  const m = await model();
  const layouts = Layouts.empty();
  assert.deepEqual(layouts.formPages(m.list).flatMap((page) => Page.features(page).map((f) => f.name)),
    ["title", "books", "recordings", "extras"]);
  const contents = `<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
      xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0" packageURI="${m.ePackage.nsURI}">
    <forms name="ReadingList"><form><features>items</features></form></forms></vernacular:VernacularModel>`;
  const uri = "mem:/reading.vernacular";
  assert.deepEqual(vernacularFileProblems(m.ePackage, [{ model: await readVernacularFile({ uri, contents }), uri }]), []);
  assert.equal(fillsInPage(m.feature("items")), false, "a wizard fills in single values");
  assert.throws(() => layouts.parse("stock", m.eClass("Shelf"), "Form"),
    { message: "Form \"stock\" for Shelf: 'stock' cannot be shown on a form: a feature map can only if its lists refer to"
      + " objects without containing them, or hold enumeration values" });
});

test("it shows all the values in their one order, and offers those of every list", async () => {
  const m = await model();
  const items = m.document.form(m.list).field("items")!;
  assert.equal(items.mixed, true);
  assert.equal(items.many, true);
  assert.equal(items.choosesValues, true);
  assert.equal(items.readOnlyReason, null);
  assert.equal(items.text, "Book Emma, Recording Aida, Book Persuasion");
  assert.deepEqual(items.lists.map((each) => each.name), ["books", "recordings", "extras"]);
  assert.deepEqual(items.choices, [m.emma, m.persuasion, m.ulysses, m.aida, m.tosca], "each once");
  assert.deepEqual(items.listChoices.get(m.feature("recordings")), [m.aida, m.tosca]);
  assert.equal(m.document.form(m.list).field("title")!.mixed, false);
});

test("setting the order is one undoable change", async () => {
  const m = await model();
  const items = m.document.form(m.list).field("items")!;
  items.setValues([m.entry("recordings", m.tosca), m.entry("books", m.persuasion), m.entry("recordings", m.aida),
    m.entry("extras", m.emma)]);
  assert.equal(items.error, null);
  const set = ["recordings Tosca", "books Persuasion", "recordings Aida", "extras Emma"];
  assert.deepEqual(m.contents(), set);
  assert.deepEqual([...m.list.eGet("recordings") as Iterable<unknown>], [m.tosca, m.aida]);
  assert.equal(m.list.eGet("extras"), m.emma);
  m.document.undo();
  assert.deepEqual(m.contents(), ["books Emma", "recordings Aida", "books Persuasion"]);
  assert.equal(m.document.canUndo, false, "one command");
  m.document.redo();
  assert.deepEqual(m.contents(), set);
  m.document.undo();
  items.setValues([m.entry("books", m.emma), m.entry("recordings", m.aida), m.entry("books", m.persuasion)]);
  assert.equal(m.document.canUndo, false, "the same values set nothing");
});

test("it needs what each of its lists needs", async () => {
  const m = await model();
  const items = m.document.form(m.list).field("items")!;
  assert.equal(items.required, true, "a list needs a book");
  assert.equal(items.missing, false);
  items.setValues([m.entry("recordings", m.aida)]);
  assert.equal(items.missing, true);
});

test("behavior narrows each list, and one that can't be changed keeps the order", async () => {
  const m = await model();
  let open = true;
  Behavior.create().choices(m.feature("books"), () => [m.emma]).editable(m.feature("recordings"), () => open)
    .install(m.ePackage);
  const items = m.document.form(m.list).field("items")!;
  assert.deepEqual(items.listChoices.get(m.feature("books")), [m.emma]);
  assert.equal(items.listChoices.get(m.feature("extras"))!.length, 3);
  assert.equal(items.editable, true);
  open = false;
  assert.equal(items.readOnlyReason, "its Recordings can't be changed");
  Behavior.uninstall(m.ePackage);
});
