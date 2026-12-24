// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Paths back along references, `~item`, as the desktop's IncomingReferencesTest.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, ResourceSet, type EObject } from "@emf-sapwood/core";
import { EditingDomain, SetCommand } from "@emf-sapwood/edit";
import { Condition } from "../src/condition.ts";
import { ChangeBatches, Dependencies } from "../src/dependencies.ts";
import { LabelTemplate } from "../src/label.ts";
import { loadEcore } from "../src/metamodels.ts";
import { ModelPath, reachedBy } from "../src/path.ts";
import { eClass } from "./fixtures.ts";

const string = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString";
const reference = (name: string, type: string, more = "") =>
  `<eStructuralFeatures xsi:type="ecore:EReference" name="${name}" eType="#//${type}" ${more}/>`;
const many = (name: string, type: string) => reference(name, type, 'upperBound="-1" containment="true"');
const attribute = (name: string, type = string) =>
  `<eStructuralFeatures xsi:type="ecore:EAttribute" name="${name}" eType="${type}"/>`;
const type = (name: string, ...features: string[]) =>
  `<eClassifiers xsi:type="ecore:EClass" name="${name}">${features.join("")}</eClassifiers>`;

type List = { add(object: EObject): boolean; remove(object: EObject): boolean };

async function lending() {
  const [ePackage] = await loadEcore([{ uri: "mem:/lending.ecore", contents: `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="lending" nsURI="http://example.org/lending" nsPrefix="l">
  ${type("Library", many("books", "Book"), many("loans", "Loan"), many("holds", "Hold"), reference("best", "Book"))}
  ${type("Book", attribute("title"), reference("sequelTo", "Book"), many("notes", "Note"),
      reference("shelf", "Shelf", 'eOpposite="#//Shelf/books"'))}
  ${type("Loan", attribute("due"), attribute("overdue", string.replace("EString", "EBoolean")), reference("item", "Book"))}
  ${type("Hold", reference("book", "Book"), reference("wanted", "Book"))}
  ${type("Note", reference("wanted", "Book"))}
  ${type("Shelf", reference("books", "Book", 'upperBound="-1" eOpposite="#//Book/shelf"'))}
</ecore:EPackage>` }]);
  const set = new ResourceSet();
  const resource = set.createResource("mem:/city.xmi");
  const city = create(eClass(ePackage, "Library"));
  resource.contents.add(city);
  const bookClass = eClass(ePackage, "Book");
  const list = (owner: EObject, name: string) => owner.eGet(name) as List;
  const book = (title: string, into = true) => {
    const added = create(bookClass);
    added.eSet("title", title);
    if (into) {
      list(city, "books").add(added);
    }
    return added;
  };
  const loan = (of: EObject, due: string) => {
    const added = create(eClass(ePackage, "Loan"));
    added.eSet("item", of);
    added.eSet("due", due);
    list(city, "loans").add(added);
    return added;
  };
  const reach = (object: EObject, path: string) => ModelPath.parse(object.eClass(), path).reach(object);
  const dependencies = new Dependencies();
  const watch = (object: EObject, path: string) => {
    const fired = { count: 0 };
    dependencies.watch(object, [ModelPath.parse(object.eClass(), path)], () => fired.count++);
    return fired;
  };
  return { ePackage, set, resource, city, bookClass, list, book, loan, reach, watch, dependencies };
}

test("incoming steps are read", async () => {
  const { ePackage, bookClass } = await lending();
  const read = (path: string) => ModelPath.parse(bookClass, path);
  assert.equal(read(" ~ item . due ").toString(), "~item.due");
  assert.equal(read("~wanted(Hold)").toString(), "~wanted(Hold)");
  assert.equal(read("~sequelTo*.title").toString(), "~sequelTo*.title");
  assert.equal(read("~item.^.best").toString(), "~item.^.best");
  assert.equal(reachedBy(read("~item").last), eClass(ePackage, "Loan"));
});

test("mistakes in incoming steps say what is wrong, as the desktop does", async () => {
  const { bookClass } = await lending();
  const wrong: [string, string][] = [
    ["~", "'~' needs the name of a reference, as in '~item'"],
    ["~itm", "no reference 'itm' can refer to Book; what can is best, sequelTo, item, book, wanted"],
    ["~wanted", "more than one class refers to Book with 'wanted' (Hold, Note); name the one you mean, as in ~wanted(Hold)"],
    ["~wanted(Loan)", "no Loan has a reference 'wanted' to Book; what has is Hold, Note"],
    ["~wanted(Hold", "'~wanted(Hold' should be '~reference' or '~reference(Class)'"],
    ["~books(Library)", "Library.books contains the object, so use '^'"],
    ["~books(Shelf)", "Shelf.books has an opposite, so use 'shelf'"],
    ["~item*", "'~item*' repeats a step, but nothing refers to a Loan with 'item'"],
    ["~item.title", "Loan has no feature 'title'"],
  ];
  for (const [path, message] of wrong) {
    assert.throws(() => ModelPath.parse(bookClass, path), { message }, path);
  }
});

test("incoming steps reach what refers to an object", async () => {
  const { resource, book, loan, reach } = await lending();
  const emma = book("Emma");
  const persuasion = book("Persuasion");
  const first = loan(emma, "May");
  const second = loan(emma, "June");
  loan(persuasion, "July");
  assert.deepEqual(reach(emma, "~item"), [first, second]);
  assert.deepEqual(reach(emma, "~item.due"), ["May", "June"]);
  persuasion.eSet("sequelTo", emma);
  book("Sanditon").eSet("sequelTo", persuasion);
  assert.deepEqual(reach(emma, "~sequelTo*.title"), ["Emma", "Persuasion", "Sanditon"]);
  resource.contents.clear();
  assert.deepEqual(reach(emma, "~item"), [first, second], "in no resource set, those in its tree");
});

test("labels and conditions use incoming steps", async () => {
  const { bookClass, book, loan } = await lending();
  const emma = book("Emma");
  const persuasion = book("Persuasion");
  const label = LabelTemplate.compile("{title}[ ({~item#} loans)]", bookClass);
  const late = Condition.parse(bookClass, "any ~item: overdue");
  assert.equal(label.render(emma, String), "Emma (0 loans)");
  const one = loan(emma, "May");
  assert.equal(label.render(emma, String), "Emma (1 loans)");
  assert.equal(late.test(emma), false);
  one.eSet("overdue", true);
  assert.equal(late.test(emma), true);
  assert.equal(Condition.parse(bookClass, "~item").test(emma), true);
  assert.equal(Condition.parse(bookClass, "no ~item").test(persuasion), true);
});

test("only the object that is referred to is updated", async () => {
  const { set, city, list, book, loan, reach, watch, dependencies } = await lending();
  const batches = ChangeBatches.install(set);
  const emma = book("Emma");
  const persuasion = book("Persuasion");
  const ofEmma = watch(emma, "~item.due");
  const ofPersuasion = watch(persuasion, "~item.due");
  const one = loan(emma, "May");
  assert.deepEqual([ofEmma.count, ofPersuasion.count], [1, 0]);
  one.eSet("due", "June");
  assert.deepEqual([ofEmma.count, ofPersuasion.count], [2, 0]);
  const domain = new EditingDomain(set);
  domain.commandStack.execute(new SetCommand(domain, one, one.eClass().getEStructuralFeature("item")!, persuasion));
  assert.deepEqual([ofEmma.count, ofPersuasion.count], [3, 1]);
  one.eSet("due", "July");
  assert.deepEqual([ofEmma.count, ofPersuasion.count], [3, 2]);
  domain.commandStack.undo();
  assert.deepEqual([ofEmma.count, ofPersuasion.count], [4, 3]);
  batches.run(() => list(city, "loans").remove(one));
  assert.equal(ofEmma.count, 5);
  assert.deepEqual(reach(emma, "~item"), []);
  batches.run(() => list(city, "loans").add(one));
  batches.run(() => list(city, "books").remove(emma));
  batches.run(() => list(city, "books").add(emma));
  ofEmma.count = 0;
  one.eSet("due", "August");
  assert.equal(ofEmma.count, 1);
  dependencies.dispose();
  one.eSet("due", "September");
  assert.equal(ofEmma.count, 1);
  assert.equal(dependencies.isWatching, false);
});

test("a resource added later counts", async () => {
  const { ePackage, set, list, book, loan, reach, watch } = await lending();
  const batches = ChangeBatches.install(set);
  const emma = book("Emma");
  const fired = watch(emma, "~item");
  const elsewhere = create(eClass(ePackage, "Library"));
  const one = loan(emma, "May");
  fired.count = 0;
  batches.run(() => {
    list(elsewhere, "loans").add(one);
    set.createResource("mem:/branch.xmi").contents.add(elsewhere);
  });
  assert.deepEqual(reach(emma, "~item"), [one]);
  fired.count = 0;
  list(elsewhere, "loans").remove(one);
  assert.equal(fired.count, 1);
  assert.deepEqual(reach(emma, "~item"), []);
});

test("many books and loans cost no more than their number", async () => {
  const { set, book, loan, bookClass, dependencies } = await lending();
  ChangeBatches.install(set);
  const path = ModelPath.parse(bookClass, "~item.due");
  let fired = 0;
  const books: EObject[] = [];
  for (let i = 0; i < 2000; i++) {
    const each = book(`Book ${i}`);
    books.push(each);
    loan(each, "May");
    dependencies.watch(each, [path], () => fired++);
  }
  loan(books[17], "June");
  assert.equal(fired, 1);
  dependencies.dispose();
});
