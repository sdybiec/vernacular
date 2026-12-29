// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Quick fixes: what rules offer, as the desktop's FixTest checks, and a document applying them.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, MemoryURIHandler, ResourceSet, type EAttribute, type EObject, type EReference } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument } from "../src/document.ts";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { Fix } from "../src/fixes.ts";
import { Rule, RuleRegistry, Rules, Validator, type Problem } from "../src/validation.ts";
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

const feature = (type: string, name: string) => eClass(ePackage, type).getEStructuralFeature(name)!;
const list = (owner: EObject, name: string) => owner.eGet(name) as Iterable<EObject> & { add(o: EObject): void };

function make(type: string, values: Record<string, unknown>): EObject {
  const object = create(eClass(ePackage, type));
  for (const [name, value] of Object.entries(values)) {
    object.eSet(name, value);
  }
  return object;
}

/** A library of Emma, by Austen, with 20,000 pages, checked by the rules given for books. */
async function library(...rules: Rule[]): Promise<{ document: VernacularDocument; emma: EObject; austen: EObject; engines: EDocumentEngines }> {
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const root = make("Library", { name: "City Library" });
  const austen = make("Writer", { name: "Austen" });
  list(root, "writers").add(austen);
  const emma = make("Book", { title: "Emma", author: austen, pages: 20000 });
  list(root, "books").add(emma);
  const validator = new Validator({ rules: new RuleRegistry().add(eClass(ePackage, "Book"), ...rules) });
  const document = await VernacularDocument.create(engines, "mem:/City.library", root, { validator });
  await document.validate();
  return { document, emma, austen, engines };
}

/** The one problem that a rule finds, and the one fix that it offers. */
function only(document: VernacularDocument): [Problem, Fix] {
  const problems = document.problems.problems.filter((each) => each.rule !== null);
  assert.equal(problems.length, 1);
  assert.equal(problems[0].fixes?.length, 1);
  return [problems[0], problems[0].fixes![0]];
}

test("inRange offers the bound that was crossed", async () => {
  const { document, emma } = await library(Rules.inRange("pages", feature("Book", "pages") as EAttribute, 1, 900));
  let [problem, fix] = only(document);
  assert.equal(fix.label, "Set Pages to 900");
  document.fix(problem, fix);
  assert.equal(emma.eGet("pages"), 900);
  document.set(emma, feature("Book", "pages"), -5);
  await document.validate();
  [problem, fix] = only(document);
  assert.equal(fix.label, "Set Pages to 1");
  document.fix(problem, fix);
  assert.equal(emma.eGet("pages"), 1);
});

test("inRange offers nothing when the attribute can't hold the bound", async () => {
  const { document, emma } = await library(Rules.inRange("pages", feature("Book", "pages") as EAttribute, 0.5, 900));
  document.set(emma, feature("Book", "pages"), 0);
  await document.validate();
  assert.deepEqual(document.problems.problems.find((each) => each.rule === "pages")?.fixes, []);
});

test("a fix is one undoable command, labelled as the fix is", async () => {
  const tidy = Rule.of("tidy", "Tidiness", "Long books are abridged.", (book, reporter) => {
    if (book.eGet("pages") === 20000) {
      reporter.report("warning", "Abridge it.", feature("Book", "pages"), [Fix.of("Abridge", (changes) => {
        const sequel = make("Book", { title: "Emma, continued" });
        changes.set(book, feature("Book", "pages"), 900);
        changes.unset(book, feature("Book", "author"));
        changes.add(book.eContainer()!, feature("Library", "books"), sequel);
        changes.set(sequel, feature("Book", "pages"), 800);
      })]);
    }
  });
  const { document, emma, austen } = await library(tidy);
  document.fix(...only(document));
  assert.deepEqual([...list(document.root, "books")].map((book) => [book.eGet("title"), book.eGet("pages"), book.eGet("author")]),
    [["Emma", 900, null], ["Emma, continued", 800, null]]);
  assert.equal(document.undoLabel, "Undo Abridge");
  document.undo();
  assert.deepEqual([...list(document.root, "books")], [emma]);
  assert.equal(emma.eGet("pages"), 20000);
  assert.equal(emma.eGet("author"), austen);
  document.redo();
  assert.equal([...list(document.root, "books")].length, 2);
});

test("a fix can delete an object, and the references to it", async () => {
  const strike = Rule.of("strike", "Tidiness", "", (book, reporter) => {
    const writer = book.eGet("author") as EObject | null;
    if (writer !== null) {
      reporter.report("error", "Unknown writer.", feature("Book", "author") as EReference, [Fix.delete("Delete the Writer", writer)]);
    }
  });
  const { document, emma, austen } = await library(strike);
  document.fix(...only(document));
  assert.equal(emma.eGet("author"), null);
  assert.deepEqual([...list(document.root, "writers")], []);
  document.undo();
  assert.equal(emma.eGet("author"), austen);
  assert.deepEqual([...list(document.root, "writers")], [austen]);
});

test("a fix that can't be applied changes nothing and says why", async () => {
  const { document, emma } = await library(Rules.inRange("pages", feature("Book", "pages") as EAttribute, 1, 900));
  const [problem, fix] = only(document);
  const guard = (object: EObject) => object === emma ? "lent out" : null;
  document.addGuard(guard);
  assert.throws(() => document.fix(problem, fix), /Emma.* is lent out\./);
  document.removeGuard(guard);
  assert.throws(() => document.fix(problem, Fix.of("Nothing", () => {})), /"Nothing" can't be applied/);
  assert.equal(document.canUndo, false);

  document.delete(document.planDeletion([emma]));
  assert.throws(() => document.fix(problem, fix), /can't be applied/);
  assert.equal(emma.eGet("pages"), 20000);
});

test("a rule's report without fixes offers none", async () => {
  const resource = new ResourceSet().createResource("mem:/one.xmi");
  const book = make("Book", { pages: 3 });
  resource.contents.add(book);
  const plain = Rule.of("plain", "", "", (_, reporter) => reporter.report("info", "Plain."));
  assert.deepEqual(new Validator({ rules: new RuleRegistry().add(eClass(ePackage, "Book"), plain) }).check(book).map((each) => each.fixes), [[]]);
});
