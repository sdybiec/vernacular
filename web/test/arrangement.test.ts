// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The navigator keeps long lists arranged, and places again only the values that a change touches. Whatever changes, what
// it shows must be what arranging the list afresh gives.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { before, beforeEach, test } from "node:test";
import { type EClass, type EList, type EObject, type EPackage, type EReference, ResourceSet } from "@emf-sapwood/core";
import { loadXmi } from "@emf-sapwood/xmi";
import { Navigator, type PartitionClassifier, Preferences, Presentation, TreeFilter, TreeOrder } from "../src/index.ts";
import { loadAthenaeum, PACKAGES, values } from "./athenaeum.ts";

const EXAMPLE = new URL("../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/", import.meta.url);
const text = (path: string) => readFileSync(new URL(path, EXAMPLE), "utf8");

let packages: EPackage[];
let root: EObject;
let Book: EClass;
let Writer: EClass;
let books: EReference;

before(async () => {
  let behavior;
  ({ packages, behavior } = await loadAthenaeum(PACKAGES.map((name) => text(`model/${name}.ecore`))));
  behavior.install();
  Book = packages[1].getEClassifier("Book") as EClass;
  Writer = packages[1].getEClassifier("Writer") as EClass;
  books = (packages[0].getEClassifier("Library") as EClass).getEStructuralFeature("books") as EReference;
});

beforeEach(() => {
  const set = new ResourceSet();
  packages.forEach((each) => set.packageRegistry.register(each));
  const resource = set.createResource("mem:/small.athenaeum");
  loadXmi(resource, text("data/small.athenaeum"));
  root = resource.contents.get(0);
});

/** Numbers that look random, and are the same each time. */
function numbers(seed: number): (below: number) => number {
  let state = seed;
  return (below) => {
    state = (state * 1103515245 + 12345) % 2147483648;
    return Math.floor(state / 2147483648 * below);
  };
}

/** The books' partitions and values as arranged from scratch, by nothing that is kept. */
function afresh(navigator: Navigator, classifier: PartitionClassifier): unknown[] {
  const { presentation } = navigator;
  const label = (object: EObject) => presentation.labelText(object);
  const shown = values(root, "books").filter((each) => navigator.isShown(each));
  const sorted = presentation.orderOf(books)!.sort(shown, label);
  return classifier.partitions(sorted, label).map((key) => [String(key), sorted.filter((each) => classifier.classify(each, label) === key)]);
}

function shownNow(navigator: Navigator): unknown[] {
  const tab = { title: "Books", references: [books] };
  return navigator.tabChildren(root, tab).map((node) => {
    assert.equal(node.kind, "partition");
    return node.kind === "partition" ? [node.label, [...node.values]] : [];
  });
}

const byYear = (paths?: readonly string[]): PartitionClassifier => ({
  ...(paths === undefined ? {} : { paths }),
  partitions: () => ["old", "new"],
  classify: (value) => (value.eGet("year") as number) < 1880 ? "old" : "new",
});

const cases: Record<string, (presentation: Presentation) => string | PartitionClassifier> = {
  "by title": (p) => (p.order(books, "title"), "firstLetter"),
  "by label, which shows the writer's label": (p) => (p.order(books, "label descending"), "firstLetter"),
  "by the writer's name": (p) => (p.order(books, "writer.lastName"), "firstLetter"),
  "by a label in code that doesn't say what it reads": (p) =>
    (p.label(Book, (book) => String((book.eGet("writer") as EObject | null)?.eGet("firstName"))).order(books, "label"), "firstLetter"),
  "by a label in code that says what it reads": (p) =>
    (p.label(Book, Object.assign((book: EObject) => `${(book.eGet("writer") as EObject | null)?.eGet("lastName")}`, { paths: ["writer.lastName"] }))
      .order(books, "label"), "firstLetter"),
  "by code, split by a classifier that says what it reads": (p) =>
    (p.order(books, TreeOrder.of(Book, (a, b) => (a.eGet("year") as number) - (b.eGet("year") as number), "year")), byYear(["year"])),
  "split by a classifier that doesn't say": (p) => (p.order(books, "title"), byYear()),
  "by a derived value": (p) => (p.label(Book, "{writer.workCount} {title}").order(books, "label"), "firstLetter"),
};

for (const [name, configure] of Object.entries(cases)) {
  test(`a long list stays arranged ${name}`, () => {
    const presentation = Presentation.empty().label(Book, "{title}[ by {writer}]").label(Writer, "{lastName}[, {firstName}]")
      .filter(TreeFilter.when("Old", Book, "referenceOnly"));
    const classifier = configure(presentation);
    if (typeof classifier !== "string") {
      presentation.classifier("own", classifier);
    }
    presentation.partition(books, `classifier:${typeof classifier === "string" ? classifier : "own"}`);
    const used = typeof classifier === "string" ? (presentation.grouping(root.eClass(), books)!.partitioning as { classifier: PartitionClassifier }).classifier : classifier;
    const navigator = new Navigator(presentation);
    const random = numbers(name.length);
    const removed: EObject[] = [];
    const list = root.eGet(books) as EList<EObject>;
    const pick = (of: string) => { const all = values(root, of); return all[random(all.length)]; };
    const word = () => ["Zebra", "apple", "The Émigré", "42", "Moon", "the end"][random(6)] + random(9);
    const changes: (() => void)[] = [
      () => pick("books").eSet("title", word()),
      () => pick("books").eSet("writer", pick("writers")),
      () => pick("books").eUnset("writer"),
      () => pick("books").eSet("year", 1800 + random(200)),
      () => pick("books").eSet("referenceOnly", random(2) === 0),
      () => pick("writers").eSet("lastName", word()),
      () => pick("writers").eSet("firstName", word()),
      () => { const book = pick("books"); removed.push(book); list.remove(book); },
      () => { const book = removed.pop(); if (book !== undefined) { book.eSet("title", word()); list.add(book); } },
      () => list.move(random(list.size), random(list.size)),
      () => navigator.setFilterOn("Old", random(2) === 0),
      () => presentation.label(Writer, random(2) === 0 ? "{firstName}" : "{lastName}[, {firstName}]"),
    ];
    assert.deepEqual(shownNow(navigator), afresh(navigator, used));
    for (let i = 0; i < 250; i++) {
      for (let n = random(3); n >= 0; n--) {
        changes[random(changes.length)]();
      }
      const expected = afresh(navigator, used);
      const actual = shownNow(navigator);
      assert.ok(same(actual, expected), `after ${i + 1} rounds of changes`);
    }
  });
}

/** Whether two lists of partitions have the same objects, compared by identity. */
function same(a: unknown[], b: unknown[]): boolean {
  return a.length === b.length && a.every((each, i) => {
    const [[keyA, valuesA], [keyB, valuesB]] = [each, b[i]] as [string, EObject[]][];
    return keyA === keyB && valuesA.length === valuesB.length && valuesA.every((value, j) => value === valuesB[j]);
  });
}

test("a long list is arranged again when a preference its labels show changes", () => {
  const preferences = Preferences.default;
  preferences.declare({ name: "prefix", type: "string", defaultValue: "a", label: "Prefix" } as never);
  const presentation = Presentation.empty().label(Book, "{$prefix} {title}").order(books, "label").partition(books, "classifier:firstLetter");
  const navigator = new Navigator(presentation);
  const letters = () => navigator.tabChildren(root, { title: "", references: [books] }).map((node) => node.kind === "partition" && node.label);
  try {
    assert.deepEqual(letters(), ["A"]);
    preferences.set("prefix", "b");
    assert.deepEqual(letters(), ["B"]);
  } finally {
    preferences.undeclare("prefix");
  }
});
