// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's validation in the browser: its declared rules, with the desktop's messages.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, type EEnum, ResourceSet, type EObject } from "@emf-sapwood/core";
import { Condition } from "../src/condition.ts";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { formatMessage, ModelRules, ProblemTracker, RuleRegistry, Rules, Validator } from "../src/validation.ts";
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

function library(): { root: EObject; book: (title: string | null) => EObject } {
  const resource = new ResourceSet().createResource("mem:/library.xmi");
  const root = create(eClass(ePackage, "Library"));
  root.eSet("name", "City Library");
  resource.contents.add(root);
  const book = (title: string | null) => {
    const object = create(eClass(ePackage, "Book"));
    if (title !== null) {
      object.eSet("title", title);
    }
    (root.eGet("books") as { add(o: EObject): void }).add(object);
    return object;
  };
  return { root, book };
}

test("messages format as Java's MessageFormat does", () => {
  assert.equal(formatMessage("{2} books are titled ''{1}''.", "Books", "Emma", 2), "2 books are titled 'Emma'.");
  assert.equal(formatMessage("'{0}' is {0}", "x"), "{0} is x");
  assert.equal(formatMessage("between {0} and {1}; it is {2}", 0, 10000, 2.71828), `between 0 and ${(10000).toLocaleString()}; it is ${(2.718).toLocaleString()}`);
});

test("Librarian's declared rules find what the desktop finds", async () => {
  const { root, book } = library();
  const emma = book("Emma");
  book("Emma");
  const untitled = book(null);
  emma.eSet("isbn", "123");
  emma.eSet("pages", 20000);

  const validator = Validator.fromAnnotations([ePackage]);
  const problems = await validator.validate(root);
  const messages = problems.map((p) => `${p.severity} ${p.rule}: ${p.message}`).sort();
  assert.deepEqual(messages, [
    "error library.Book.pages.range: Pages must be between 0 and 10,000; it is 20,000.",
    "error library.Book.title.notBlank: Title must not be blank.",
    "error library.Library.books.unique: 2 books are titled 'Emma'.",
    "warning library.Book.fictionHasAuthor: Choose who wrote Book, or file it under another category.",
    "warning library.Book.fictionHasAuthor: Choose who wrote Emma, or file it under another category.",
    "warning library.Book.fictionHasAuthor: Choose who wrote Emma, or file it under another category.",
    "warning library.Book.isbn.pattern: ISBN should be 13 digits.",
  ].map((m) => m.replace(/^(\w+) library\./, `$1 ${ePackage.nsPrefix}.`)).sort());
  assert.equal(problems.find((p) => p.rule?.endsWith("notBlank"))!.object, untitled);
});

test("the tracker keeps problems by object and rolls severities up", async () => {
  const { root, book } = library();
  const emma = book("Emma");
  emma.eSet("isbn", "123");
  emma.eSet("category", (ePackage.getEClassifier("Category") as EEnum).getEEnumLiteral("History"));
  const tracker = new ProblemTracker(Validator.fromAnnotations([ePackage]));
  let heard = 0;
  tracker.onChange(() => heard++);
  await tracker.validate(root);
  assert.equal(tracker.severityOf(emma), "warning");
  assert.equal(tracker.severityOf(root), "warning");
  assert.equal(tracker.problem(emma, eClass(ePackage, "Book").getEStructuralFeature("isbn")!)!.message,
    "ISBN should be 13 digits.");
  assert.equal(tracker.problemsOf(root).length, 0);

  book(null);
  await tracker.validate(root);
  assert.equal(tracker.severityOf(root), "error");
  assert.equal(tracker.severityOf(emma), "warning");
  assert.equal(tracker.count("error"), 1);
  emma.eSet("isbn", "9780141439587");
  await tracker.validate(root);
  assert.equal(tracker.severityOf(emma), null);
  assert.equal(heard, 3);
});

test("a class reads the rules its own features declare", () => {
  const writer = eClass(ePackage, "Writer");
  assert.deepEqual(ModelRules.read(writer).problems, []);
  assert.equal(ModelRules.read(writer).rules.length, 1);
});

test("a condition that rules read refuses preferences, however deep", () => {
  const book = eClass(ePackage, "Book");
  for (const text of ["$loud", "title and $loud", "not $loud", "any author.books: $loud"]) {
    assert.doesNotThrow(() => Condition.parse(book, text), text);
    assert.throws(() => Condition.parse(book, text, false), /preferences can't be read here/, text);
  }
});

test("a condition as a rule in code", () => {
  const { root, book } = library();
  const rule = Rules.holds("library.Book.known", Condition.parse(eClass(ePackage, "Book"), "author", false), null, "warning",
    "Who wrote {0}?");
  const validator = new Validator({ rules: new RuleRegistry().add(eClass(ePackage, "Book"), rule) });
  const emma = book("Emma");
  assert.deepEqual(validator.check(emma).map((problem) => [problem.severity, problem.feature, problem.message]),
    [["warning", null, "Who wrote Emma?"]]);
  const jane = create(eClass(ePackage, "Writer"));
  (root.eGet("writers") as { add(o: EObject): void }).add(jane);
  emma.eSet("author", jane);
  assert.deepEqual(validator.check(emma), []);
});
