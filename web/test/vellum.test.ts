// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian kept on a Vellum server (docs/customization.md, Stage 27): two librarians' browsers on Vellum's real
// engine and an in-memory server. Commit, Update, Sync and resolving conflicts go through the Vernacular document,
// and other users' changes come in as one batch.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { create, type EList, type EObject, type EPackage } from "@emf-sapwood/core";
import { AddCommand, RemoveCommand } from "@emf-sapwood/edit";
import { EDocumentException } from "@humanfactor/bindery-web";
import { Behavior } from "../src/behavior.ts";
import { type Customizations, type DocumentChange, type KeyDifference, VernacularDocument } from "../src/document.ts";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import { loadEcore } from "../src/metamodels.ts";
import {
  ConflictChoices, conflictText, decideKeys, decorationsOf, KeyConflictChoices, setOfflineIcons, stateDecorations,
} from "../src/offline.ts";
import { company } from "./company.ts";
import { eClass, LIBRARIAN_FILE, librarianText, libraryPackage } from "./fixtures.ts";
import { Validator } from "../src/validation.ts";
import { announce, Browser, MemoryRealtimeServer, newServer, settle } from "./vellum-support.ts";

const SERVER = "models.example.com";
const URI = `vellum://${SERVER}/city/city`;

let ePackage: EPackage;
let reacted = 0;
let behavior: Behavior;

before(async () => {
  ePackage = await libraryPackage();
  await loadVernacularFiles(ePackage, {
    uri: LIBRARIAN_FILE,
    contents: librarianText("model/library.vernacular"),
    translations: [librarianText("model/library.properties")],
  });
  const title = eClass(ePackage, "Book").getEStructuralFeature("title")!;
  behavior = Behavior.create().react(title, () => {
    reacted++;
    return null;
  });
});

after(() => FileSettings.unregister(ePackage));

const books = (document: VernacularDocument): EObject[] => [...(document.root.eGet("books") as Iterable<EObject>)];
const title = (document: VernacularDocument, at = 0): unknown => books(document)[at].eGet("title");
const retitle = (document: VernacularDocument, text: string, at = 0): void =>
  document.set(books(document)[at], books(document)[at].eClass().getEStructuralFeature("title")!, text);

/** Ana shares a library with one book; Bob opens it from the server. */
async function setUp(customizations: Customizations = {}) {
  const backend = newServer();
  const realtime = new MemoryRealtimeServer();
  const servers = new Map([[SERVER, backend]]);
  const anaEngines = new Browser(servers, "ana").engines(ePackage.nsURI!, realtime);
  const bobEngines = new Browser(servers, "bob").engines(ePackage.nsURI!, realtime);
  const root = create(eClass(ePackage, "Library"));
  root.eSet("name", "City Library");
  const book = create(eClass(ePackage, "Book"));
  book.eSet("title", "Emma");
  (root.eGet("books") as { add(o: EObject): void }).add(book);
  const ana = await VernacularDocument.create(anaEngines, URI, root, { behavior, ...customizations });
  const bob = await VernacularDocument.open(bobEngines, URI, { behavior, ...customizations });
  await settle();
  const changes: DocumentChange[] = [];
  bob.onChange((change) => changes.push(change));
  return { backend, realtime, ana, bob, bobEngines, changes };
}

test("a document kept on a Vellum server offers Commit, Update and Sync, and a file doesn't", async () => {
  const { ana, bob } = await setUp();
  assert.equal(ana.isOffline, true);
  assert.equal(ana.isShared, true);
  assert.equal(bob.isOffline, true);
  assert.equal(title(bob), "Emma");
  assert.equal(bob.elementState(books(bob)[0]), "CLEAN");
});

test("Commit sends changes; another user's document is out of date until Update brings them in as one batch",
  async () => {
    const { backend, realtime, ana, bob, changes } = await setUp();
    retitle(ana, "Emma, a novel");
    assert.equal(ana.elementState(books(ana)[0]), "CHANGED");
    await ana.commit("Ana's title");
    assert.equal(ana.elementState(books(ana)[0]), "CLEAN");
    announce(realtime, backend, "city");
    await settle();
    assert.equal(bob.isOutOfDate, true);
    assert.deepEqual(changes, ["server"]);
    assert.equal(title(bob), "Emma", "nothing changes by itself");

    changes.length = 0;
    reacted = 0;
    await bob.update();
    assert.equal(title(bob), "Emma, a novel");
    assert.equal(bob.isOutOfDate, false);
    assert.equal(reacted, 0, "other users' changes set off no reactions");
    assert.equal(bob.isSaveNeeded, false);
    assert.equal(bob.canUndo, false);
    assert.equal(changes.filter((change) => change === "model").length, 1, "the model changed once");
    assert.ok(changes.indexOf("incoming") >= 0 && changes.indexOf("incoming") < changes.indexOf("model"));
    await bob.validate();
    assert.ok(changes.includes("problems"));
  });

test("a conflicting Update leaves the model as it was until the conflict is resolved, one object at a time",
  async () => {
    const { ana, bob, changes } = await setUp();
    retitle(ana, "Ana's Emma");
    await ana.commit("Ana's title");
    retitle(bob, "Bob's Emma");
    await bob.save();
    changes.length = 0;
    await assert.rejects(bob.update(), (e: unknown) => e instanceof EDocumentException && e.code === "EDOC-702");
    assert.equal(title(bob), "Bob's Emma");
    assert.equal(bob.conflictCount, 1);
    const [conflict] = await bob.conflicts();
    assert.equal(conflict.element, books(bob)[0]);
    assert.equal(conflict.deleted, false);
    assert.equal(bob.elementState(books(bob)[0]), "CONFLICT");
    assert.ok(changes.includes("states"));

    changes.length = 0;
    await bob.resolve(new Map([[conflict.element, "KEEP_THEIRS" as const]]));
    assert.equal(title(bob), "Ana's Emma");
    assert.equal(bob.conflictCount, 0);
    assert.deepEqual(await bob.conflicts(), []);
    assert.equal(changes.filter((change) => change === "model").length, 1);
    assert.ok(changes.includes("incoming"));
  });

test("keeping mine for every conflict, then Sync sends it", async () => {
  const { ana, bob } = await setUp();
  retitle(ana, "Ana's Emma");
  await ana.commit("Ana's title");
  retitle(bob, "Bob's Emma");
  await assert.rejects(bob.sync("Bob's title"), (e: unknown) => e instanceof EDocumentException && e.code === "EDOC-702");
  await bob.resolve("KEEP_MINE");
  assert.equal(title(bob), "Bob's Emma");
  await bob.sync("Bob's title");
  await ana.update();
  assert.equal(title(ana), "Bob's Emma");
});

test("Checkout replaces the local copy with the server's, once the user agrees", async () => {
  const { ana, bob, bobEngines } = await setUp();
  retitle(ana, "Ana's Emma");
  await ana.commit("Ana's title");
  retitle(bob, "Bob's draft");
  await bob.close("save");
  await assert.rejects(VernacularDocument.checkout(bobEngines, URI, { behavior }),
    (e: unknown) => e instanceof EDocumentException && e.code === "EDOC-103");
  const fresh = await VernacularDocument.checkout(bobEngines, URI, { behavior }, { confirm: async () => true });
  assert.equal(title(fresh), "Ana's Emma");
  assert.equal(fresh.isSaveNeeded, false);
  assert.equal(fresh.elementState(books(fresh)[0]), "CLEAN");
});

test("a file has no offline actions", async () => {
  const { bobEngines } = await setUp();
  const root = create(eClass(ePackage, "Library"));
  const file = await VernacularDocument.create(bobEngines, "mem:/Local.library", root);
  assert.equal(file.isOffline, false);
  assert.equal(file.isShared, false);
  assert.equal(file.isOutOfDate, false);
  assert.equal(file.conflictCount, 0);
  assert.equal(file.elementState(root), null);
  assert.deepEqual(await file.conflicts(), []);
  assert.throws(() => file.commit("x"), /Commit needs a document kept on a server; Local isn't/);
  await assert.rejects(VernacularDocument.checkout(bobEngines, "mem:/Local.library"), /can't be checked out/);
});

test("a conflict lists the values both users changed, and the dialog's choices keep mine unless asked", async () => {
  const { ana, bob } = await setUp();
  retitle(ana, "Ana's Emma");
  await ana.commit("Ana's title");
  retitle(bob, "Bob's Emma");
  await bob.save();
  await assert.rejects(bob.update());
  const [conflict] = await bob.conflicts();
  assert.equal(conflict.features.length, 1);
  assert.equal(conflict.features[0].feature.name, "title");
  assert.equal(conflict.features[0].mine, "Bob's Emma");
  assert.equal(conflict.features[0].theirs, "Ana's Emma");

  const choices = new ConflictChoices(bob, await bob.conflicts());
  assert.equal(choices.rows.length, 1);
  const [row] = choices.rows;
  assert.equal(row.label, bob.presentation.labelText(books(bob)[0]));
  assert.deepEqual(row.features.map(({ name, mine, theirs }) => [name, mine, theirs]),
    [[bob.presentation.nameOf(conflict.features[0].feature), "Bob's Emma", "Ana's Emma"]]);
  assert.equal(choices.choice(row.element), "KEEP_MINE");
  choices.chooseAll("KEEP_THEIRS");
  assert.equal(choices.choice(row.element), "KEEP_THEIRS");
  choices.choose(row.element, "KEEP_MINE");
  await bob.resolve(choices.choices());
  assert.equal(title(bob), "Bob's Emma");
  assert.equal(bob.conflictCount, 0);
});

test("an object another user deleted can only keep theirs in the dialog's choices", async () => {
  const { ana, bob } = await setUp();
  ana.document.commandStack.execute(new RemoveCommand(ana.document.editingDomain, ana.root,
    ana.root.eClass().getEStructuralFeature("books")!, [books(ana)[0]]));
  await ana.commit("Ana deletes Emma");
  retitle(bob, "Bob's Emma");
  await bob.save();
  await assert.rejects(bob.update());
  const choices = new ConflictChoices(bob, await bob.conflicts());
  const [row] = choices.rows;
  assert.equal(row.deleted, true);
  assert.deepEqual(row.features, []);
  assert.equal(choices.choice(row.element), "KEEP_THEIRS");
  assert.throws(() => choices.choose(row.element, "KEEP_MINE"), /only theirs can be kept/);
  choices.chooseAll("KEEP_MINE");
  assert.equal(choices.choice(row.element), "KEEP_THEIRS");
});

/** Adds a book with an ISBN. */
function addBook(document: VernacularDocument, name: string, isbn: string): EObject {
  const book = create(eClass(ePackage, "Book"));
  book.eSet("title", name);
  book.eSet("isbn", isbn);
  document.document.commandStack.execute(new AddCommand(document.document.editingDomain, document.root,
    document.root.eClass().getEStructuralFeature("books")!, [book]));
  return book;
}

/** Ana commits a book, and Bob one with the same ISBN, written differently, which Update finds. */
async function sameIsbn(customizations: Customizations = {}) {
  const users = await setUp(customizations);
  const { ana, bob } = users;
  addBook(ana, "Persuasion", "978-X");
  await ana.commit("Ana's book");
  const mine = addBook(bob, "Persuasion (Bob's)", " 978-x");
  await bob.save();
  assert.equal(bob.needsResolving, false, "nothing has looked yet");
  await assert.rejects(bob.update(), (e) => e instanceof EDocumentException && e.code === "EDOC-702");
  return { ...users, mine };
}

test("objects that share a business key after an Update are listed, and nothing is chosen for the user", async () => {
  const { bob, mine } = await sameIsbn();
  assert.equal(bob.conflictCount, 0);
  assert.equal(bob.needsResolving, true);
  assert.deepEqual(books(bob).map((each) => each.eGet("title")).sort(), ["Emma", "Persuasion", "Persuasion (Bob's)"]);
  const [conflict] = bob.keyConflicts();
  const theirs = books(bob).find((each) => each.eGet("title") === "Persuasion")!;
  assert.deepEqual([conflict.owner, conflict.reference.name, conflict.mine, conflict.theirs, conflict.rejected],
    [bob.root, "books", [mine], [theirs], false]);

  const choices = new KeyConflictChoices(bob, bob.keyConflicts());
  const [row] = choices.rows;
  const { presentation } = bob;
  assert.equal(row.in, `City Library, ${presentation.nameOf(conflict.reference)}`);
  assert.deepEqual([row.mine, row.theirs], [presentation.labelText(mine), presentation.labelText(theirs)]);
  assert.deepEqual(row.features.map((each) => [each.feature.name, each.mine, each.theirs]),
    [["title", "Persuasion (Bob's)", "Persuasion"], ["isbn", " 978-x", "978-X"]]);
  assert.equal(choices.choice(row), null);
  assert.equal(choices.choices().size, 0);
  assert.equal(choices.note(row), "Keeping Mine or Theirs deletes the others with everything in them. "
    + "References to them will point to the one kept. Combining makes one of them: theirs gets what only yours has, and "
    + "yours is deleted. Where they differ, you choose whose value to take.");
  await assert.rejects(bob.commit("Bob's book"), (e) => e instanceof EDocumentException && e.code === "EDOC-708");

  choices.choose(row, "KEEP_THEIRS");
  bob.resolveKeys(choices.choices());
  assert.deepEqual(books(bob).map((each) => each.eGet("title")), ["Emma", "Persuasion"]);
  assert.equal(bob.needsResolving, false);
  bob.undo();
  assert.equal(books(bob).length, 3, "one undoable command");
  assert.equal(bob.needsResolving, true);
  bob.set(mine, mine.eClass().getEStructuralFeature("isbn")!, "979-X");
  assert.equal(bob.needsResolving, false, "another key settles it too");
  await bob.commit("Bob's book has a key of its own");
});

test("all of the objects can be kept, unless the application's key settings reject them", async () => {
  const { bob } = await sameIsbn();
  const keepAll = new KeyConflictChoices(bob, bob.keyConflicts());
  keepAll.choose(keepAll.rows[0], "KEEP_ALL");
  bob.resolveKeys(keepAll.choices());
  await bob.commit("Two copies");

  const bookList = eClass(ePackage, "Library").getEStructuralFeature("books")!;
  const strict = await sameIsbn({ keySettings: (reference) => reference === bookList ? { onDuplicate: "reject" } : null });
  const choices = new KeyConflictChoices(strict.bob, strict.bob.keyConflicts());
  const [row] = choices.rows;
  assert.equal(row.conflict.rejected, true);
  assert.equal(choices.canChoose(row, "KEEP_ALL"), false);
  assert.throws(() => choices.choose(row, "KEEP_ALL"), /isn't possible/);
  assert.match(choices.note(row), /^They can't be committed with the same key\. Keeping Mine or Theirs/);
});

test("objects that are all mine can be kept or combined, or given another key", async () => {
  const { bob } = await setUp();
  addBook(bob, "One", "1");
  addBook(bob, "Two", "1");
  await assert.rejects(bob.commit("Two books"), (e) => e instanceof EDocumentException && e.code === "EDOC-708");
  const choices = new KeyConflictChoices(bob, bob.keyConflicts());
  const [row] = choices.rows;
  assert.deepEqual([row.mine, row.theirs], ["One / Two", ""]);
  assert.deepEqual((["KEEP_ALL", "KEEP_MINE", "KEEP_THEIRS", "COMBINE"] as const).map((each) => choices.canChoose(row, each)),
    [true, false, false, true]);
  assert.equal(choices.note(row), "All of them are yours. Combining makes one of them: the first gets what only the others "
    + "have, and the others are deleted. Where they differ, you choose whose value to take.");
  choices.choose(row, "COMBINE");
  const [title] = choices.values(row);
  assert.deepEqual([title.name, title.mine, title.theirs], ["Title", "One / Two", ""]);
  assert.deepEqual(choices.sources(row).map((each) => choices.whose(row, each)), ["Mine 1", "Mine 2"]);
  choices.take(title, row.conflict.mine[1]);
  bob.resolveKeys(choices.choices(), choices.takenValues());
  assert.deepEqual(books(bob).map((each) => each.eGet("title")), ["Emma", "Two"]);
});

test("combining gives theirs what only mine has, and asks whose value to take where they differ", async () => {
  const { ana, bob, mine } = await sameIsbn();
  const book = mine.eClass();
  bob.set(mine, book.getEStructuralFeature("pages")!, 249);
  const choices = new KeyConflictChoices(bob, bob.keyConflicts());
  const [row] = choices.rows;
  const theirs = row.conflict.theirs[0];
  assert.equal(choices.canResolve, false, "nothing is chosen");
  assert.ok(row.features.some((each) => each.feature.name === "pages"));
  assert.deepEqual(choices.values(row).map((each) => [each.name, each.mine, each.theirs, each.readOnly]),
    [["Title", "Persuasion (Bob's)", "Persuasion", false]], "neither the pages only mine has nor the key is asked about");
  choices.choose(row, "COMBINE");
  assert.equal(choices.isIncomplete(row), true);
  assert.equal(choices.canResolve, false);
  assert.throws(() => bob.resolveKeys(choices.choices(), choices.takenValues()), RangeError);
  assert.equal(books(bob).length, 3, "nothing changed");
  const [title] = choices.values(row);
  assert.throws(() => choices.take(title, bob.root), /no Title to take/);
  choices.take(title, mine);
  assert.equal(choices.taken(title), mine);
  assert.equal(choices.canResolve, true);

  bob.resolveKeys(choices.choices(), choices.takenValues());
  assert.deepEqual(books(bob).map((each) => each.eGet("title")), ["Emma", "Persuasion (Bob's)"]);
  assert.equal(books(bob)[1], theirs, "theirs is kept");
  assert.deepEqual([theirs.eGet("pages"), theirs.eGet("isbn")], [249, "978-X"]);
  bob.undo();
  assert.equal(books(bob).length, 3, "one undoable command");
  bob.redo();
  await bob.commit("One Persuasion");
  await ana.update();
  assert.equal(books(ana).length, 2);
  assert.deepEqual([books(ana)[1].eGet("title"), books(ana)[1].eGet("pages")], ["Persuasion (Bob's)", 249]);
});

test("a map's entries are taken by key, and what can't be changed is only shown", async () => {
  const { bob } = await sameIsbn();
  const [conflict] = bob.keyConflicts();
  const text = 'xsi:type="ecore:EAttribute" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"';
  const [notes] = await loadEcore([{ uri: "mem:/notes.ecore", contents: `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="notes" nsURI="http://test/notes" nsPrefix="notes">
  <eClassifiers xsi:type="ecore:EClass" name="Note">
    <eStructuralFeatures xsi:type="ecore:EReference" name="details" upperBound="-1" eType="#//Detail" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Detail" instanceClassName="java.util.Map$Entry">
    <eStructuralFeatures name="key" ${text}/>
    <eStructuralFeatures name="value" ${text}/>
  </eClassifiers>
</ecore:EPackage>` }]);
  const feature = eClass(notes, "Note").getEStructuralFeature("details")!;
  const note = (color: string) => {
    const made = create(eClass(notes, "Note"));
    const entry = create(eClass(notes, "Detail"));
    entry.eSet("key", "color");
    entry.eSet("value", color);
    (made.eGet(feature) as EList<EObject>).add(entry);
    return made;
  };
  const [mine, theirs] = [note("red"), note("blue")];
  const difference = (key: string, readOnly: boolean): KeyDifference =>
    ({ feature, key, elements: [theirs, mine], readOnly, isAbout: () => false });
  const choices = new KeyConflictChoices(bob, [{ ...conflict, mine: [mine], theirs: [theirs] }],
    () => [difference("color", false), difference("size", true)]);
  const [row] = choices.rows;
  choices.choose(row, "COMBINE");
  const [color, size] = choices.values(row);
  assert.deepEqual([color.name, color.mine, color.theirs], ["Details color", "red", "blue"]);
  assert.deepEqual([size.mine, size.readOnly, choices.canTake(size, mine)], ["(none)", true, false]);
  choices.take(color, mine);
  assert.equal(choices.isIncomplete(row), false, "what can't be changed isn't waited for");
});

test("combining asks next about the duplicates it brings together", async () => {
  const m = await company({ departments: { key: "name", "key.onDuplicate": "conflict" },
    employees: { "key.onDuplicate": "conflict" } });
  const uri = `vellum://${SERVER}/staff/staff`;
  const engines = new Browser(new Map([[SERVER, newServer()]]), "ana").engines(m.ePackage.nsURI!);
  const ana = await VernacularDocument.create(engines, uri, m.company());
  for (const department of [m.department("Sales", m.employee("Ann", "Lee")), m.department("Sales", m.employee("Ann", "Lee")),
    m.department("IT"), m.department("IT")]) {
    ana.document.commandStack.execute(new AddCommand(ana.document.editingDomain, ana.root,
      m.reference("Company", "departments"), [department]));
  }
  await assert.rejects(ana.commit("Departments"), (e) => e instanceof EDocumentException && e.code === "EDOC-708");
  const asked: string[][] = [];
  assert.equal(await decideKeys(ana, async (choices) => {
    asked.push(choices.rows.map((each) => each.key));
    choices.choose(choices.rows[0], "COMBINE");
    return true;
  }), true);
  assert.deepEqual(asked, [["Sales", "IT"], ["Ann, Lee"]], "IT, left undecided, isn't asked about again");
  const departments = m.list(ana.root, "departments");
  assert.deepEqual([departments.size, m.list(departments.get(0), "employees").size], [3, 1]);
  assert.equal(await decideKeys(ana, async () => false), false, "cancelled");
});

test("a list with eKeys whose policy only warns is merged without asking", async () => {
  const m = await company();
  const server = newServer();
  const servers = new Map([[SERVER, server]]);
  const uri = `vellum://${SERVER}/staff/staff`;
  const sales = (document: VernacularDocument) => m.list(document.root, "departments").get(0);
  const hire = async (document: VernacularDocument) => {
    document.document.commandStack.execute(new AddCommand(document.document.editingDomain, sales(document),
      m.reference("Department", "employees"), [m.employee("Ann", "Lee")]));
    await document.save();
  };
  const nsURI = m.ePackage.nsURI!;
  const ana = await VernacularDocument.create(new Browser(servers, "ana").engines(nsURI), uri, m.company(m.department("Sales")));
  // The server knows the metamodel, so Vellum's own merge would ask about the list's eKeys.
  server.govern("staff", m.schema());
  const bob = await VernacularDocument.open(new Browser(servers, "bob").engines(nsURI), uri);
  await hire(ana);
  await ana.commit("Ana's Ann");
  await hire(bob);
  await bob.update();
  assert.equal(m.list(sales(bob), "employees").size, 2);
  assert.equal(bob.needsResolving, false);
  await bob.validate();
  assert.deepEqual(bob.problems.problems.map((each) => each.severity), ["warning"]);
  await bob.commit("Bob's Ann");
});

test("values in a conflict read as the desktop shows them", async () => {
  const { bob } = await setUp();
  const book = books(bob)[0];
  const titleFeature = book.eClass().getEStructuralFeature("title")!;
  const author = book.eClass().getEStructuralFeature("author")!;
  assert.equal(conflictText(bob, titleFeature, null), "(none)");
  assert.equal(conflictText(bob, titleFeature, ""), "(none)");
  assert.equal(conflictText(bob, titleFeature, []), "(none)");
  assert.equal(conflictText(bob, titleFeature, "Emma"), "Emma");
  assert.equal(conflictText(bob, author, undefined), "(new object)");
  assert.equal(conflictText(bob, author, book), bob.presentation.labelText(book));
  assert.equal(conflictText(bob, author, [book, undefined]), `${bob.presentation.labelText(book)}, (new object)`);
});

test("new, changed, conflicting and out-of-date objects carry Bindery's overlays once the app says where its icons are",
  async () => {
    const { backend, realtime, ana, bob } = await setUp();
    retitle(ana, "Ana's Emma");
    assert.deepEqual([...stateDecorations(ana, books(ana)[0])], [], "no icons, no overlays");
    setOfflineIcons("/icons");
    try {
      assert.deepEqual([...stateDecorations(ana, books(ana)[0])],
        [["topLeft", { image: "/icons/ovr_changed.svg", corner: "topLeft", priority: 150 }]]);
      await ana.commit("Ana's title");
      assert.deepEqual([...stateDecorations(ana, books(ana)[0])], []);
      announce(realtime, backend, "city");
      await settle();
      assert.deepEqual([...decorationsOf(bob, bob.root)].map(([corner, { image }]) => [corner, image]),
        [["topRight", "/icons/ovr_out_of_date.svg"]]);
      retitle(bob, "Bob's Emma");
      await bob.save();
      await assert.rejects(bob.update());
      assert.equal(stateDecorations(bob, books(bob)[0]).get("topRight")?.image, "/icons/ovr_conflict.svg");
    } finally {
      setOfflineIcons(null);
    }
  });

test("branches: each has its own changes, a switch shows other objects, and a merge comes in to be committed", async () => {
  const { bob, changes } = await setUp({ validator: Validator.fromAnnotations([ePackage]) });
  const pasted = books(bob)[0];
  const austen = create(eClass(ePackage, "Writer"));
  austen.eSet("name", "Austen");
  bob.document.commandStack.execute(new AddCommand(bob.document.editingDomain, bob.root, bob.root.eClass().getEStructuralFeature("writers")!, [austen]));
  bob.set(pasted, pasted.eClass().getEStructuralFeature("author")!, austen);
  await bob.commit("An author");
  bob.copy([pasted]);
  assert.equal(bob.branch, "trunk");
  assert.equal(await bob.isCommitNeeded(), false);
  retitle(bob, "Emma on trunk");
  assert.equal(await bob.isCommitNeeded(), true);

  assert.equal(await bob.createBranch("draft"), "draft");
  assert.equal(bob.branch, "trunk");
  await assert.rejects(bob.createBranch("draft"), (e: unknown) => e instanceof EDocumentException && e.code === "EDOC-107");
  changes.length = 0;
  const before = bob.root;
  await bob.switchBranch("draft");
  assert.equal(bob.branch, "draft");
  assert.notEqual(bob.root, before);
  assert.equal(changes.filter((each) => each === "root").length, 1);
  assert.ok(changes.lastIndexOf("saved") > changes.indexOf("root"), "the root is told of before it is said to be saved");
  assert.equal(title(bob), "Emma", "trunk's changes stay there");
  assert.equal(await bob.isCommitNeeded(), false);

  // The document follows the branch's own command stack: changes are heard, validated, undone and reacted to.
  changes.length = 0;
  reacted = 0;
  retitle(bob, "");
  await bob.validate();
  assert.ok(changes.includes("model") && changes.includes("problems"));
  assert.ok(reacted > 0);
  assert.equal(bob.problems.severityOf(books(bob)[0]), "error");
  bob.undo();
  assert.equal(title(bob), "Emma");
  // What was copied on trunk doesn't bring trunk's objects along.
  assert.equal(bob.clipboard.objects.length, 1);
  assert.equal(bob.clipboard.objects[0].eGet("author"), null);
  assert.equal(bob.clipboard.leftOut, 1, "its author, counted as when it goes to another document");

  const second = create(eClass(ePackage, "Book"));
  second.eSet("title", "Persuasion");
  bob.document.commandStack.execute(new AddCommand(bob.document.editingDomain, bob.root, bob.root.eClass().getEStructuralFeature("books")!, [second]));
  await bob.commit("Another book");

  await bob.switchBranch("trunk");
  assert.deepEqual(books(bob).map((each) => each.eGet("title")), ["Emma on trunk"], "with the changes left there");
  changes.length = 0;
  reacted = 0;
  await bob.mergeBranch("draft");
  assert.deepEqual(books(bob).map((each) => each.eGet("title")), ["Emma on trunk", "Persuasion"]);
  assert.equal(reacted, 0);
  assert.equal(changes.filter((each) => each === "model").length, 1);
  assert.equal(changes.includes("root"), false);
  assert.ok(changes.indexOf("incoming") >= 0 && changes.indexOf("incoming") < changes.indexOf("model"));
  assert.equal(await bob.isCommitNeeded(), true);
  await bob.commit("Merge draft");
  assert.equal((await bob.commits())[0].mergedFrom?.length, 1);
  await bob.close();
  assert.equal(bob.branch, null);
});

test("a merge's conflicts are with the other branch, until they are resolved or an Update begins", async () => {
  const { bob } = await setUp();
  await bob.createBranch("draft");
  await bob.switchBranch("draft");
  retitle(bob, "Draft");
  await bob.commit("Draft");
  await bob.switchBranch("trunk");
  retitle(bob, "Trunk");
  await assert.rejects(bob.mergeBranch("draft"), (e: unknown) => e instanceof EDocumentException && e.code === "EDOC-702");
  assert.equal(bob.mergingBranch, "draft");
  const [conflict] = await bob.conflicts();
  assert.deepEqual(conflict.features.map(({ mine, theirs }) => [mine, theirs]), [["Trunk", "Draft"]]);
  await bob.resolve("KEEP_THEIRS");
  assert.equal(title(bob), "Draft");
  assert.equal(bob.mergingBranch, null);
});

test("Save As another project shows that project's objects", async () => {
  const { bob, changes } = await setUp();
  const before = bob.root;
  await bob.saveAs(`vellum://${SERVER}/annex/annex`);
  assert.notEqual(bob.root, before);
  assert.ok(changes.includes("root"));
  changes.length = 0;
  retitle(bob, "Emma in the annex");
  assert.ok(changes.includes("model"));
});

test("a file and a past version have no branches", async () => {
  const { bob } = await setUp();
  const past = await bob.openPast((await bob.commits())[0]);
  assert.equal(past.branch, null);
  assert.throws(() => past.createBranch("draft"), /has none/);
  assert.equal(await past.isCommitNeeded(), false);
  await past.close("discard");
});
