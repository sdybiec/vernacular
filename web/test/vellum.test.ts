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
import { create, type EObject, type EPackage } from "@emf-sapwood/core";
import { AddCommand, RemoveCommand } from "@emf-sapwood/edit";
import { EDocumentException } from "@humanfactor/bindery-web";
import { Behavior } from "../src/behavior.ts";
import { type Customizations, type DocumentChange, VernacularDocument } from "../src/document.ts";
import { FileSettings, loadVernacularFiles } from "../src/file.ts";
import {
  ConflictChoices, conflictText, decorationsOf, KeyConflictChoices, setOfflineIcons, stateDecorations,
} from "../src/offline.ts";
import { company } from "./company.ts";
import { eClass, LIBRARIAN_FILE, librarianText, libraryPackage } from "./fixtures.ts";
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
    + "References to them will point to the one kept.");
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

test("objects that are all mine can only be kept, or given another key", async () => {
  const { bob } = await setUp();
  addBook(bob, "One", "1");
  addBook(bob, "Two", "1");
  await assert.rejects(bob.commit("Two books"), (e) => e instanceof EDocumentException && e.code === "EDOC-708");
  const choices = new KeyConflictChoices(bob, bob.keyConflicts());
  const [row] = choices.rows;
  assert.deepEqual([row.mine, row.theirs], ["One / Two", ""]);
  assert.deepEqual((["KEEP_ALL", "KEEP_MINE", "KEEP_THEIRS"] as const).map((each) => choices.canChoose(row, each)),
    [true, false, false]);
  assert.equal(choices.note(row), "All of them are yours. Keep them all, or cancel and give one of them another key.");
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
