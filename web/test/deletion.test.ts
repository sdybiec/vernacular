// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The same cases as the desktop's SafeDeleteTest: deletion rules, plans and the one undoable command.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler, ResourceSet, type EClass, type EObject, type EReference } from "@emf-sapwood/core";
import { EditingDomain } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { MODEL_SOURCE } from "../src/annotations.ts";
import { DeletionPlan, DeletionRules, deletionLabel, english, safeDeleteCommand } from "../src/deletion.ts";
import { VernacularDocument } from "../src/document.ts";
import { loadEcore } from "../src/metamodels.ts";
import { Navigator } from "../src/navigator.ts";
import { Presentation } from "../src/presentation.ts";

const STRING = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString";

const ECORE = (nsURI: string, onDelete: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shelf" nsURI="${nsURI}" nsPrefix="shelf">
  <eClassifiers xsi:type="ecore:EClass" name="Library">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="writers" upperBound="-1" eType="#//Writer" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="-1" eType="#//Book" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Writer">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Book">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="author" eType="#//Writer">${onDelete}</eStructuralFeatures>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Catalog">
    <eStructuralFeatures xsi:type="ecore:EReference" name="items" upperBound="-1" eType="#//Item" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Item">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="creator" eType="#//Item"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="sequel" eType="#//Item"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="related" upperBound="-1" eType="#//Item"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

async function shelf(onDelete = "") {
  const annotation = onDelete === "" ? ""
    : `<eAnnotations source="${MODEL_SOURCE}"><details key="onDelete" value="${onDelete}"/></eAnnotations>`;
  const [ePackage] = await loadEcore([{ uri: `mem:/delete${++models}.ecore`, contents: ECORE(`http://example.org/delete-${models}`, annotation) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const reference = (owner: string, name: string) => eClass(owner).getEStructuralFeature(name) as EReference;
  const named = (className: string, feature: string, value: string) => {
    const object = create(eClass(className));
    object.eSet(feature, value);
    return object;
  };
  const list = (owner: EObject, feature: string) => owner.eGet(feature) as { add(o: EObject): void; [Symbol.iterator](): Iterator<EObject> };
  const library = named("Library", "name", "City");
  const herbert = named("Writer", "name", "Frank Herbert");
  list(library, "writers").add(herbert);
  const dune = named("Book", "title", "Dune");
  const messiah = named("Book", "title", "Dune Messiah");
  list(library, "books").add(dune);
  list(library, "books").add(messiah);
  dune.eSet("author", herbert);
  messiah.eSet("author", herbert);
  const resources = new ResourceSet();
  resources.createResource(`mem:/delete${models}.xmi`).contents.add(library);
  const domain = new EditingDomain(resources);
  return {
    ePackage, eClass, reference, named, list, library, herbert, dune, messiah, resources, domain,
    author: reference("Book", "author"),
    books: () => [...list(library, "books")],
    writers: () => [...list(library, "writers")],
  };
}

const label = (object: EObject) => String(object.eGet(object.eClass().getEStructuralFeature("title") !== null ? "title" : "name"));
const name = (reference: EReference) => reference.name ?? "";

test("references to deleted objects are cleared by default, in one command that undoes", async () => {
  const s = await shelf();
  const rules = DeletionRules.clearAll();
  const plan = DeletionPlan.create([s.herbert], rules, s.resources);
  assert.ok(plan.isAllowed);
  assert.equal(plan.changesOthers, true);
  assert.deepEqual(plan.describe(label, name), ["Delete Frank Herbert.", "Clear the author of Dune (was Frank Herbert).",
    "Clear the author of Dune Messiah (was Frank Herbert)."]);
  assert.equal(plan.message(label), "Deleting Frank Herbert also changes other objects. This can be undone.");
  s.domain.execute(safeDeleteCommand(s.domain, plan));
  assert.deepEqual(s.writers(), []);
  assert.equal(s.dune.eGet("author"), null);
  assert.equal(s.messiah.eGet("author"), null);
  s.domain.commandStack.undo();
  assert.deepEqual(s.writers(), [s.herbert]);
  assert.equal(s.dune.eGet("author"), s.herbert);
  assert.equal(s.messiah.eGet("author"), s.herbert);
  s.domain.commandStack.redo();
  assert.equal(s.dune.eGet("author"), null);
});

test("cascades delete the referring objects", async () => {
  const s = await shelf();
  const plan = DeletionPlan.create([s.herbert], DeletionRules.clearAll().onDelete(s.author, "cascade"), s.resources);
  assert.deepEqual(plan.roots, [s.herbert, s.dune, s.messiah]);
  assert.deepEqual(plan.describe(label, name), ["Delete Frank Herbert.", "Also delete Dune, whose author is Frank Herbert.",
    "Also delete Dune Messiah, whose author is Frank Herbert."]);
  s.domain.execute(safeDeleteCommand(s.domain, plan));
  assert.deepEqual(s.books(), []);
  assert.deepEqual(s.writers(), []);
  s.domain.commandStack.undo();
  assert.deepEqual(s.books(), [s.dune, s.messiah], "restored in their places");
  assert.equal(s.dune.eGet("author"), s.herbert);
});

test("restrict refuses while the referring object stays", async () => {
  const s = await shelf();
  const rules = DeletionRules.clearAll().onDelete(s.author, "restrict");
  const plan = DeletionPlan.create([s.herbert], rules, s.resources);
  assert.equal(plan.isAllowed, false);
  assert.deepEqual(plan.vetoes, [{ object: s.dune, reference: s.author, target: s.herbert },
    { object: s.messiah, reference: s.author, target: s.herbert }]);
  assert.equal(plan.describe(label, name)[0], "Cannot delete Frank Herbert: the author of Dune refers to it.");
  assert.equal(plan.message(label), "Frank Herbert cannot be deleted while other objects refer to it:");
  assert.throws(() => safeDeleteCommand(s.domain, plan), /isn't allowed/);
  assert.ok(DeletionPlan.create([s.herbert, s.dune, s.messiah], rules, s.resources).isAllowed,
    "allowed once the books go too");
});

test("cascades clear restrictions on the objects they delete", async () => {
  const s = await shelf();
  const catalog = create(s.eClass("Catalog"));
  const item = (itemName: string) => {
    const made = s.named("Item", "name", itemName);
    s.list(catalog, "items").add(made);
    return made;
  };
  const creator = s.reference("Item", "creator");
  const sequel = s.reference("Item", "sequel");
  const rules = DeletionRules.clearAll().onDelete(creator, "cascade").onDelete(sequel, "restrict");
  const author = item("author");
  const first = item("first");
  const second = item("second");
  first.eSet(creator, author);
  second.eSet(creator, author);
  second.eSet(sequel, first);
  assert.ok(DeletionPlan.create([author], rules, null).isAllowed, "the restricting item goes in the same cascade");
  second.eSet(creator, null);
  assert.deepEqual(DeletionPlan.create([author], rules, null).vetoes, [{ object: second, reference: sequel, target: first }],
    "now the sequel stays, and refers to a cascaded item");
});

test("contents go too, and references into them from other resources are cleared", async () => {
  const s = await shelf();
  const other = s.named("Library", "name", "Other");
  const stranger = s.named("Book", "title", "Stranger");
  s.list(other, "books").add(stranger);
  stranger.eSet("author", s.herbert);
  s.resources.createResource("mem:/other.xmi").contents.add(other);
  const plan = DeletionPlan.create([s.herbert], DeletionRules.clearAll(), s.resources);
  assert.equal(plan.clearedReferences.length, 3);
  const libraryPlan = DeletionPlan.create([s.library], DeletionRules.clearAll(), s.resources);
  assert.deepEqual([...libraryPlan.deleted], [s.library, s.herbert, s.dune, s.messiah]);
  assert.deepEqual(libraryPlan.roots, [s.library]);
  assert.deepEqual(libraryPlan.clearedReferences, [{ object: stranger, reference: s.author, target: s.herbert }]);
  assert.throws(() => safeDeleteCommand(s.domain, libraryPlan), /root can't be deleted/);
});

test("many-valued references lose the deleted values, one command per list", async () => {
  const s = await shelf();
  const catalog = create(s.eClass("Catalog"));
  s.resources.createResource("mem:/catalog.xmi").contents.add(catalog);
  const item = (itemName: string) => {
    const made = s.named("Item", "name", itemName);
    s.list(catalog, "items").add(made);
    return made;
  };
  const dune = item("Dune");
  const messiah = item("Messiah");
  const children = item("Children");
  const star = item("Star");
  dune.eSet("sequel", messiah);
  for (const each of [messiah, children, star]) {
    s.list(dune, "related").add(each);
  }
  const plan = DeletionPlan.create([messiah, children], DeletionRules.clearAll(), s.resources);
  assert.deepEqual(plan.describe(label, name), ["Delete Messiah.", "Delete Children.", "Clear the sequel of Dune (was Messiah).",
    "Remove Messiah from the related of Dune.", "Remove Children from the related of Dune."]);
  s.domain.execute(safeDeleteCommand(s.domain, plan));
  assert.deepEqual([...s.list(dune, "related")], [star]);
  assert.equal(dune.eGet("sequel"), null);
  s.domain.commandStack.undo();
  assert.deepEqual([...s.list(dune, "related")], [messiah, children, star]);
  assert.equal(dune.eGet("sequel"), messiah);
  assert.deepEqual([...s.list(catalog, "items")], [dune, messiah, children, star]);
});

test("group and partition nodes stand for their values", async () => {
  const s = await shelf();
  const books = s.reference("Library", "books");
  const navigator = new Navigator(Presentation.fromAnnotations());
  void navigator;
  const group = { kind: "group", owner: s.library, reference: books, label: "Books" } as const;
  const partition = { kind: "partition", owner: s.library, reference: books, key: "D", label: "D", values: [s.dune] } as const;
  assert.deepEqual(DeletionPlan.expand([group, s.dune, { kind: "object", object: s.herbert }]), [s.dune, s.messiah, s.herbert]);
  assert.deepEqual(DeletionPlan.create([partition], DeletionRules.clearAll(), s.resources).selected, [s.dune]);
  assert.equal(DeletionPlan.create([], DeletionRules.clearAll(), s.resources).isAllowed, false, "nothing to delete");
});

test("onDelete annotations are read, and code wins", async () => {
  const s = await shelf("Cascade ");
  const annotated = DeletionRules.fromAnnotations();
  assert.equal(annotated.actionFor(s.author), "cascade");
  assert.equal(DeletionRules.clearAll().actionFor(s.author), "clear", "annotations not read");
  annotated.onDelete(s.author, "restrict");
  assert.equal(annotated.actionFor(s.author), "restrict", "code wins");
  const bad = await shelf("nullify");
  assert.throws(() => DeletionRules.fromAnnotations().actionFor(bad.author),
    { message: "onDelete of Book.author must be clear, cascade or restrict, not 'nullify'" });
  assert.throws(() => annotated.onDelete(s.reference("Library", "books"), "cascade"), /Containment references/);
  assert.equal(DeletionRules.fromAnnotations().actionFor((await shelf()).author), "clear");
});

test("a guard refuses changes to objects it says can't change, and says why", async () => {
  const s = await shelf();
  const plan = DeletionPlan.create([s.herbert], DeletionRules.clearAll(), s.resources,
    (object) => object === s.dune ? "locked by Ann" : null);
  assert.equal(plan.isAllowed, false);
  assert.deepEqual(plan.describe(label, name)[0], "Cannot delete Frank Herbert: Dune is locked by Ann.");
  assert.equal(plan.message(label), "Frank Herbert cannot be deleted now:");
});

test("undo labels name one object, or count the objects by their common class", async () => {
  const s = await shelf();
  const presentation = Presentation.fromAnnotations();
  const names = { labelText: label, nameOf: (c: EClass) => presentation.nameOf(c), pluralOf: (c: EClass) => presentation.pluralOf(c) };
  assert.equal(deletionLabel(DeletionPlan.create([s.herbert], DeletionRules.clearAll(), null), names), "Delete Frank Herbert");
  assert.equal(deletionLabel(DeletionPlan.create([s.dune, s.messiah], DeletionRules.clearAll(), null), names), "Delete 2 Books");
  assert.equal(deletionLabel(DeletionPlan.create([s.dune, s.herbert], DeletionRules.clearAll(), null), names), "Delete 2 Objects");
  assert.deepEqual(["Library", "Box", "Day", "Match", "Book"].map(english), ["Libraries", "Boxes", "Days", "Matches", "Books"]);
});

test("a document deletes as one undoable step, and refuses when read-only", async () => {
  const s = await shelf();
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const root = create(s.eClass("Library"));
  const writer = s.named("Writer", "name", "Ann");
  s.list(root, "writers").add(writer);
  const book = s.named("Book", "title", "Emma");
  book.eSet("author", writer);
  s.list(root, "books").add(book);
  const document = await VernacularDocument.create(engines, "mem:/shelf.xmi", root, {
    deletionRules: DeletionRules.clearAll(),
  });
  const plan = document.planDeletion([writer]);
  document.delete(plan);
  assert.equal(book.eGet("author"), null);
  assert.equal(document.undoLabel, "Undo Delete Writer Ann", "the writer's label");
  document.undo();
  assert.equal(book.eGet("author"), writer);
  await document.save();
  await document.close();
  const readOnly = await VernacularDocument.open(engines, "mem:/shelf.xmi", {}, { readOnly: true });
  const readOnlyWriter = [...(readOnly.root.eGet("writers") as Iterable<EObject>)][0];
  const refused = readOnly.planDeletion([readOnlyWriter]);
  assert.equal(refused.isAllowed, false);
  assert.match(refused.describe(label, name)[0], /is read-only\.$/);
});

test("an object in a list the model says can't change can't be deleted, but what it refers to can", async () => {
  const { library, herbert, dune, reference } = await shelf();
  dune.eSet("author", herbert);
  // As if its Ecore said so, once the list is filled.
  Object.defineProperty(reference("Library", "books"), "changeable", { value: false });
  const label = (object: EObject) => (object.eGet(object === dune ? "title" : "name") as string);

  const plan = DeletionPlan.create([dune], DeletionRules.clearAll(), null);
  assert.equal(plan.isAllowed, false);
  assert.equal(plan.describe(label, (r) => r.name!)[0], "Cannot delete Dune: it is a fixed part of the model.");

  assert.equal(DeletionPlan.create([herbert], DeletionRules.clearAll(), null).isAllowed, true);
  assert.equal(DeletionPlan.create([library], DeletionRules.clearAll(), null).isAllowed, true, "with all it holds");
});
