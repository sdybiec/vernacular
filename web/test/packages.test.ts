// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Cambium's library, as the desktop's SeveralPackagesTest and FeatureMapTest: a model of more than one package, nested
// and in files of their own, and books in a feature map seen as two lists.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { type EClass, type EPackage, type EReference, ResourceSet, type EObject } from "@emf-sapwood/core";
import { EditingDomain } from "@emf-sapwood/edit";
import { loadXmi } from "@emf-sapwood/xmi";
import {
  Behavior, copyAll, descendants, DiagramDefinition, Diagrams, FileSettings, findClass, inForms, Interaction,
  ModelPath, modelPackages, Navigator, planDrop, Presentation, shownOnForms, vernacularFileProblems, readVernacularFile,
  registerVernacularFiles,
} from "../src/index.ts";
import { loadEcore } from "../src/metamodels.ts";

const MODELS = new URL("../../tests/com.humanfactor.emf.vernacular.app.tests/model/cambium/", import.meta.url);
const NESTED = ["Library/2.1.5"];
const SEPARATE = ["Library/2.4.0", "Person/1.1.0"];
const BOTH = [NESTED, SEPARATE];

async function cambium(folders: readonly string[]) {
  const text = (path: string) => readFileSync(new URL(path, MODELS), "utf8");
  const [library] = await loadEcore(folders.map((folder) => {
    const path = `${folder}/${folder.split("/")[0].toLowerCase()}.ecore`;
    return { uri: new URL(path, MODELS).href, contents: text(path) };
  }));
  const libraryClass = library.getEClassifier("Library") as EClass;
  const reference = (name: string) => libraryClass.getEStructuralFeature(name) as EReference;
  const person = reference("patrons").eReferenceType!;
  const set = new ResourceSet();
  modelPackages(library).forEach((each) => set.packageRegistry.register(each));
  const resource = set.createResource("mem:/gutenberg.library");
  loadXmi(resource, text(`${folders[0]}/gutenberg.library`));
  assert.deepEqual([...resource.errors], []);
  const root = resource.contents.get(0);
  const values = (name: string) => [...root.eGet(name) as Iterable<EObject>];
  return { library, libraryClass, book: library.getEClassifier("Book") as EClass, person, people: person.ePackage!, reference,
    set, root, values };
}

async function file(ePackage: EPackage, settings: string) {
  const model = await readVernacularFile({ uri: "mem:/test.vernacular", contents:
    `<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
      xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
      packageURI="${ePackage.nsURI!.replace(/\/\d+(\.\d+)*$/, "")}">${settings}</vernacular:VernacularModel>` });
  return [{ model, uri: "mem:/test.vernacular" }];
}

for (const folders of BOTH) {
  const how = folders === NESTED ? "nested" : "in files of their own";

  test(`a model's packages are found, ${how}`, async () => {
    const m = await cambium(folders);
    assert.deepEqual(modelPackages(m.library), [m.library, m.people]);
    assert.ok(descendants(m.libraryClass).includes(m.person));
    assert.equal(ModelPath.parse(m.person, "^(Library).name").toString(), "^(Library).name");
  });

  test(`each package has its own model file, ${how}`, async () => {
    const m = await cambium(folders);
    registerVernacularFiles(m.library, await file(m.library,
      `<navigation name="Book"><filters name="No Pages" condition="category = Mystery"/></navigation>`));
    registerVernacularFiles(m.people, await file(m.people,
      `<language name="Person" label="{firstName} of {^(Library).name}"/>
       <navigation name="Person"><filters name="Members Only" condition="gender = male"/></navigation>`));
    const presentation = Presentation.fromAnnotations();
    assert.equal(presentation.labelText(m.values("patrons")[1]), "Ben of Project Gutenberg eBook Library");
    assert.deepEqual(presentation.packageFilters(m.library).map((each) => each.name), ["No Pages", "Members Only"]);
    FileSettings.unregister(m.library);
    FileSettings.unregister(m.people);
  });

  test(`a behavior takes effect in every package, ${how}`, async () => {
    const m = await cambium(folders);
    const memberId = m.person.getEStructuralFeature("memberId")!;
    const behavior = Behavior.create().initial(memberId, () => 7);
    behavior.install(m.library);
    assert.equal(Behavior.of(m.values("patrons")[0]), behavior);
    Behavior.uninstall(m.library);
    assert.equal(Behavior.of(m.person), null);
  });

  test(`a diagram names another package's class, ${how}`, async () => {
    const m = await cambium(folders);
    const problems = async (type: string) => vernacularFileProblems(m.library, await file(m.library,
      `<diagrams name="Library"><diagrams name="People"><nodes path="patrons" type="${type}"/></diagrams></diagrams>`))
      .map((each) => each.message);
    assert.deepEqual(await problems("Person"), []);
    assert.deepEqual(await problems(`${m.people.name}.Person`), []);
    assert.deepEqual(await problems("Persn"),
      [`Library's diagram 'People': ${m.library.name} has no class 'Persn'; did you mean 'Person'?`]);
    assert.equal(Diagrams.parse(m.libraryClass, "People: nodes patrons as Person")[0].nodes[0].objectClass, m.person);
    assert.equal(findClass(m.library, "Person"), m.person);
  });
}

async function books() {
  const m = await cambium(NESTED);
  const presentation = Presentation.fromAnnotations().partition(m.reference("returnedBooks"), 50);
  const domain = new EditingDomain(m.set);
  const context = { domain, interaction: Interaction.fromAnnotations(), isReadOnly: false, guardRefusal: () => null,
    names: { labelText: (each: EObject) => presentation.labelText(each), nameOf: (each: Parameters<Presentation["nameOf"]>[0]) => presentation.nameOf(each),
      pluralOf: (each: EClass) => presentation.pluralOf(each) } };
  const sizes = () => `${m.values("borrowedBooks").length} borrowed, ${m.values("returnedBooks").length} returned`;
  return { ...m, presentation, domain, context, sizes };
}

test("each list of a feature map is grouped and partitioned", async () => {
  const m = await books();
  const navigator = new Navigator(m.presentation);
  const nodes = navigator.children({ kind: "object", object: m.root });
  assert.deepEqual(nodes.map((each) => each.kind === "group" ? each.label : each.kind),
    ["Writers", "Borrowed books", "Returned books", "Patrons"]);
  const partitions = navigator.children(nodes[2]);
  assert.deepEqual(partitions.map((each) => each.kind === "partition" ? each.label : each.kind),
    ["1\u201350", "51\u2013100", "101\u2013105"]);
});

test("a book dropped on the other list moves there", async () => {
  const m = await books();
  const book = m.values("returnedBooks")[70];
  const order = () => (["borrowedBooks", "returnedBooks"] as const).map((name) => [...m.values(name)]);
  const before = order();
  const plan = planDrop(m.context, { kind: "group", owner: m.root, reference: m.reference("borrowedBooks"), label: "Borrowed" }, [book]);
  assert.equal(plan.reason, null);
  m.domain.commandStack.execute(plan.command!);
  assert.equal(m.sizes(), "14 borrowed, 104 returned");
  assert.ok(m.values("borrowedBooks").includes(book));
  const after = order();
  m.domain.commandStack.undo();
  assert.equal(m.sizes(), "13 borrowed, 105 returned");
  assert.deepEqual(order(), before, "each book is where it was");
  m.domain.commandStack.redo();
  assert.deepEqual(order(), after);
});

test("copying a library copies its feature map's books, and leaves the original's where they are", async () => {
  const m = await books();
  const [copy] = copyAll([m.root]);
  assert.equal(m.sizes(), "13 borrowed, 105 returned");
  const copied = [...copy.eGet("returnedBooks") as Iterable<EObject>];
  assert.equal(copied.length, 105);
  assert.equal([...copy.eGet("borrowedBooks") as Iterable<EObject>].length, 13);
  assert.notEqual(copied[0], m.values("returnedBooks")[0]);
  assert.equal(copied[0].eGet("title"), m.values("returnedBooks")[0].eGet("title"));
  assert.equal((copied[0].eGet("author") as EObject).eContainer(), copy, "a copied book's author is the copied writer");
});

test("a feature map of contained books is never shown", async () => {
  const m = await books();
  const map = m.libraryClass.getEStructuralFeature("books")!;
  assert.equal(inForms(map), false);
  assert.equal(shownOnForms(map), false);
  assert.deepEqual(vernacularFileProblems(m.library, await file(m.library,
    `<forms name="Library"><form><features>books</features></form></forms>`)).map((each) => each.message),
    ["Library's form: 'books' cannot be shown on a form: a feature map can only if its lists refer to objects without"
      + " containing them, or hold enumeration values"]);
  assert.equal(DiagramDefinition.on(m.libraryClass, "Books").node("returnedBooks").build().nodes[0].creationReference(),
    m.reference("returnedBooks"));
});

test("the lists of a library go on tabs by what they are for", async () => {
  const m = await cambium(NESTED);
  registerVernacularFiles(m.library, await file(m.library, `<navigation name="Library">
    <tabs title="Catalog" references="borrowedBooks returnedBooks"/><tabs title="People" references="writers patrons"/>
    <features name="returnedBooks"><partitioning xsi:type="vernacular:FixedSizePartitions" size="50"/></features>
  </navigation>`));
  const navigator = new Navigator();
  const [catalog, people] = navigator.tabs(m.libraryClass);
  assert.deepEqual([catalog.title, people.title], ["Catalog", "People"]);
  const nodes = navigator.children({ kind: "object", object: m.root }, catalog.references);
  assert.equal(nodes.length, 2);
  assert.equal(navigator.children(nodes[1]).length, 3);
  FileSettings.unregister(m.library);
});
