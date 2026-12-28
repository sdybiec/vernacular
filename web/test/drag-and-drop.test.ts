// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Drops, Copy, Cut and Paste in the browser core: Vernacular's own drop and paste, the drop, copy and paste policies
// and edit guards, each change one undoable command.
import assert from "node:assert/strict";
import { test } from "node:test";
import { SetCommand } from "@emf-sapwood/edit";
import { Interaction } from "../src/actions.ts";
import { copyAll } from "../src/clipboard.ts";
import { placeAt } from "../src/drag-and-drop.ts";
import { CopyPolicy, Drop, PastePolicy } from "../src/policies.ts";
import { shelves } from "./shelves.ts";

test("a drop's place is on the object, or before or after it in the top or bottom fifth of its row, as EMF's", () => {
  assert.equal(placeAt(0), "before");
  assert.equal(placeAt(0.2), "before");
  assert.equal(placeAt(0.21), "on");
  assert.equal(placeAt(0.79), "on");
  assert.equal(placeAt(0.8), "after");
});

test("a drop on an object moves the objects into the reference that can hold them, as one undoable change", async () => {
  const s = await shelves();
  const plan = s.document.planDrop(s.b, [s.dune]);
  assert.equal(plan.reason, null);
  assert.equal(plan.operation, "move");
  assert.equal(plan.place, "on");
  assert.equal(plan.label, `Move ${s.document.presentation.labelText(s.dune)}`);
  assert.deepEqual(s.document.drop(plan), [s.dune]);
  assert.deepEqual(s.titles(s.a), ["Dune Messiah"]);
  assert.deepEqual(s.titles(s.b), ["Emma", "Dune"]);
  assert.equal(s.dune.eGet("author"), s.herbert, "a moved object keeps its references");
  assert.equal(s.document.undoLabel, `Undo ${plan.label}`);
  s.document.undo();
  assert.deepEqual(s.titles(s.a), ["Dune", "Dune Messiah"]);
  assert.deepEqual(s.titles(s.b), ["Emma"]);
});

test("a drop near the top or bottom of a row puts the objects before or after it, in its ordered reference", async () => {
  const s = await shelves();
  const before = s.document.planDrop(s.messiah, [s.emma], { location: 0.1 });
  assert.equal(before.place, "before");
  s.document.drop(before);
  assert.deepEqual(s.titles(s.a), ["Dune", "Emma", "Dune Messiah"]);
  s.document.drop(s.document.planDrop(s.dune, [s.messiah], { location: 0.1 }));
  assert.deepEqual(s.titles(s.a), ["Dune Messiah", "Dune", "Emma"], "reordered within the reference");
  s.document.drop(s.document.planDrop(s.emma, [s.messiah], { location: 0.9 }));
  assert.deepEqual(s.titles(s.a), ["Dune", "Emma", "Dune Messiah"]);
  const onShelf = s.document.planDrop({ kind: "group", owner: s.b, reference: s.reference("Shelf", "books"), label: "Books" },
    [s.dune], { location: 0.1 });
  assert.equal(onShelf.place, "on", "a group node is always dropped on");
  assert.equal(onShelf.reason, null);
});

test("a drop is refused, saying why, where the objects can't go", async () => {
  const s = await shelves();
  // Only moves, so a move that can't be done isn't turned into a copy.
  const reason = (target: Parameters<typeof s.document.planDrop>[0], objects: Parameters<typeof s.document.planDrop>[1],
    options = {}) => s.document.planDrop(target, objects, { operations: ["move"], ...options }).reason;
  const label = (object: Parameters<typeof s.document.presentation.labelText>[0]) => s.document.presentation.labelText(object);
  assert.equal(reason(s.a, [s.dune]), "they are already there");
  assert.equal(reason(s.herbert, [s.dune]), `${label(s.herbert)} has no place for ${label(s.dune)}`);
  assert.equal(reason(s.dune, [s.library]), `${label(s.dune)} has no place for ${label(s.library)}`);
  s.document.drop(s.document.planDrop(s.a, [s.emma]));
  assert.equal(reason(s.a, [s.emma]), "they are already there");
  const extra = copyAll([s.emma])[0];
  (s.b.eGet("books") as { add(o: unknown): void }).add(extra);
  assert.equal(reason(s.a, [extra]), `${label(s.a)} has no place for ${label(extra)}`, "a shelf holds three books");
  assert.equal(reason(s.b, [s.dune], { operation: "copy" }), "they can't be copied");
  assert.equal(reason(s.dune, [s.dune], { operation: "link", operations: ["link"] }), null, "a book can refer to itself as its sequel");
  assert.equal(reason(s.herbert, [s.a], { operation: "link", operations: ["link"] }), `${label(s.herbert)} can't refer to ${label(s.a)}`);
});

test("as EMF's command, a drop that can't go on an object goes beside it, and a move that can't be done copies", async () => {
  const s = await shelves();
  const onTheirShelf = s.document.planDrop(s.a, [s.dune]);
  assert.equal(onTheirShelf.operation, "copy", "the drag allows copying, so a move to where they are copies them");
  s.document.drop(onTheirShelf);
  assert.deepEqual(s.titles(s.a), ["Dune", "Dune Messiah", "Dune"]);
  s.document.undo();
  const besideMessiah = s.document.planDrop(s.messiah, [s.emma]);
  assert.equal(besideMessiah.operation, "move", "a book can't hold a book, so it goes beside it");
  assert.equal(besideMessiah.place, "before", "in the upper half of the row, before it");
  s.document.drop(besideMessiah);
  assert.deepEqual(s.titles(s.a), ["Dune", "Emma", "Dune Messiah"]);
  s.document.undo();
  assert.equal(s.document.planDrop(s.messiah, [s.emma], { location: 0.6 }).place, "after");
  const linkNearTop = s.document.planDrop(s.b, [s.dune], { operation: "link", location: 0.1 });
  assert.equal(linkNearTop.operation, "link", "a link can't go beside, so it is made on the object");
  assert.equal(linkNearTop.place, "on");
});

test("a copying drop adds copies: references to other copies go to them, and to outside objects without opposites stay", async () => {
  const s = await shelves();
  const plan = s.document.planDrop(s.b, [s.dune, s.messiah], { operation: "copy" });
  assert.equal(plan.reason, null);
  assert.match(plan.label, /^Copy 2 /);
  const [dune, messiah] = s.document.drop(plan);
  assert.deepEqual(s.titles(s.a), ["Dune", "Dune Messiah"], "the originals stay");
  assert.deepEqual(s.titles(s.b), ["Emma", "Dune", "Dune Messiah"]);
  assert.notEqual(dune, s.dune);
  assert.equal(dune.eGet("sequel"), messiah, "a reference to a copied object goes to its copy");
  assert.equal(dune.eGet("isbn"), "isbn-Dune");
  assert.equal(dune.eGet("author"), null, "an opposite reference to an object outside the copy isn't kept");
  s.document.undo();
  assert.deepEqual(s.titles(s.b), ["Emma"]);
  const alone = copyAll([s.dune])[0];
  assert.equal(alone.eGet("sequel"), s.messiah, "a reference without an opposite to an object outside the copy is kept");
  assert.deepEqual(copyAll([s.a, s.dune]).length, 1, "an object inside another copied object is copied with it");
});

test("a link drop adds the objects to a reference that can refer to them", async () => {
  const s = await shelves();
  const plan = s.document.planDrop(s.b, [s.dune], { operation: "link" });
  assert.equal(plan.operation, "link");
  assert.equal(plan.label, `Link ${s.document.presentation.labelText(s.dune)}`);
  s.document.drop(plan);
  assert.deepEqual(s.list(s.b, "favorites"), [s.dune]);
  assert.deepEqual(s.titles(s.a), ["Dune", "Dune Messiah"], "linking moves nothing");
});

test("Copy keeps copies, and Paste adds fresh copies of them as one undoable change", async () => {
  const s = await shelves();
  const label = (object: Parameters<typeof s.document.presentation.labelText>[0]) => s.document.presentation.labelText(object);
  assert.equal(s.document.planPaste(s.b).reason, "nothing has been copied");
  s.document.copy([s.dune]);
  assert.equal(s.document.clipboard.objects.length, 1);
  assert.equal(s.document.planPaste(s.herbert).reason, `${label(s.herbert)} has no place for ${label(s.dune)}`);
  const plan = s.document.planPaste(s.b);
  assert.equal(plan.reason, null);
  assert.equal(plan.label, `Paste ${label(s.dune)}`);
  const [first] = s.document.paste(s.b);
  const [second] = s.document.paste({ kind: "group", owner: s.b, reference: s.reference("Shelf", "books"), label: "Books" });
  assert.notEqual(first, second, "each paste adds fresh copies");
  assert.deepEqual(s.titles(s.b), ["Emma", "Dune", "Dune"]);
  assert.equal(s.document.planPaste(s.b).reason, `${label(s.b)} has no place for ${label(s.dune)}`, "the shelf is full");
  s.document.undo();
  s.document.undo();
  assert.deepEqual(s.titles(s.b), ["Emma"]);
});

test("Cut keeps copies and deletes the originals as one undoable change", async () => {
  const s = await shelves();
  const plan = s.document.planDeletion([s.messiah]);
  s.document.cut(plan);
  assert.deepEqual(s.titles(s.a), ["Dune"]);
  assert.equal(s.dune.eGet("sequel"), null, "safe deletion clears references to what was cut");
  assert.equal(s.document.undoLabel, `Undo Cut ${s.document.presentation.labelText(s.messiah)}`);
  s.document.paste(s.b);
  assert.deepEqual(s.titles(s.b), ["Emma", "Dune Messiah"]);
  s.document.undo();
  s.document.undo();
  assert.deepEqual(s.titles(s.a), ["Dune", "Dune Messiah"]);
  assert.equal(s.dune.eGet("sequel"), s.messiah);
});

test("drop, copy and paste policies decide for their class and its subclasses", async () => {
  const s = await shelves((eClass) => {
    const isbn = eClass("Book").getEStructuralFeature("isbn")!;
    const title = eClass("Book").getEStructuralFeature("title")!;
    const interaction = Interaction.empty()
      .drop(eClass("Writer"), (request) => request.objects.every((object) => object.eClass() === eClass("Book"))
        ? Drop.link(new SetCommand(request.domain, request.objects[0], eClass("Book").getEStructuralFeature("author")!, request.target))
        : null)
      .drop(eClass("Shelf"), (request) => request.target.eGet("name") === "B" ? Drop.refuse("shelf B is closed") : null)
      .copy(eClass("Book"), CopyPolicy.clearing(isbn).thenSettingUp((original, copy) => copy.eSet(title, `${String(original.eGet(title))} (copy)`)))
      .paste(eClass("Shelf"), PastePolicy.allowWhen((request) => request.objects.length > 1 ? "one at a time" : null)
        .then((domain, owner, pasted) => new SetCommand(domain, pasted[0], isbn, `on ${String(owner.eGet("name"))}`)));
    return { interaction };
  });
  const austen = s.austen;
  const byAusten = s.document.planDrop(austen, [s.dune]);
  assert.equal(byAusten.operation, "link");
  s.document.drop(byAusten);
  assert.equal(s.dune.eGet("author"), austen, "the policy's command ran");
  assert.equal(s.document.planDrop(s.b, [s.dune]).reason, "shelf B is closed");
  assert.equal(s.document.planDrop(s.a, [s.emma]).reason, null, "the policy left shelf A to Vernacular's own drop");
  s.document.copy([s.dune, s.messiah]);
  assert.equal(s.document.planPaste(s.b).reason, "one at a time");
  s.document.copy([s.messiah]);
  assert.equal(s.document.clipboard.objects[0].eGet("title"), "Dune Messiah (copy)");
  const [pasted] = s.document.paste(s.b);
  assert.equal(pasted.eGet("title"), "Dune Messiah (copy) (copy)", "each copy is set up by the copy policy");
  assert.equal(pasted.eGet("isbn"), "on B", "the paste policy's change ran after the copies were in");
  s.document.undo();
  assert.deepEqual(s.titles(s.b), ["Emma"], "the paste and its policy's change are undone together");
});

test("an edit guard makes its objects read-only and refuses changes to them", async () => {
  const s = await shelves();
  const label = (object: Parameters<typeof s.document.presentation.labelText>[0]) => s.document.presentation.labelText(object);
  const guard = (object: unknown) => object === s.b ? "locked by Bo" : null;
  s.document.addGuard(guard);
  assert.equal(s.document.refusal(s.b), "locked by Bo");
  assert.equal(s.document.planDrop(s.b, [s.dune]).reason, `${label(s.b)} is locked by Bo`);
  assert.equal(s.document.planDrop(s.a, [s.emma]).reason, `${label(s.b)} is locked by Bo`, "moving out changes the shelf");
  assert.equal(s.document.planDrop(s.a, [s.emma], { operation: "copy" }).reason, null, "copying out doesn't");
  s.document.copy([s.dune]);
  assert.equal(s.document.planPaste(s.b).reason, `${label(s.b)} is locked by Bo`);
  assert.equal(s.document.form(s.b).field(s.eClass("Shelf").getEStructuralFeature("name")!)?.readOnlyReason, "it is locked by Bo");
  assert.throws(() => s.document.set(s.b, s.eClass("Shelf").getEStructuralFeature("name")!, "C"), /is locked by Bo/);
  assert.equal(s.document.planDeletion([s.emma]).isAllowed, false, "deleting from the shelf changes it");
  s.document.removeGuard(guard);
  assert.equal(s.document.planDrop(s.b, [s.dune]).reason, null);
});

test("without dragging, an object offers moving, copying and linking on, before and after it, those that aren't refused", async () => {
  const s = await shelves();
  const labels = (target: Parameters<typeof s.document.dropChoices>[0], ...objects: Parameters<typeof s.document.dropChoices>[1]) =>
    s.document.dropChoices(target, objects).map((choice) => choice.label);
  const messiah = s.document.presentation.labelText(s.messiah);
  assert.deepEqual(labels(s.messiah, s.emma),
    [`Move Before ${messiah}`, `Move After ${messiah}`, `Copy Before ${messiah}`, `Copy After ${messiah}`, "Link Here"]);
  const group = { kind: "group", owner: s.b, reference: s.reference("Shelf", "books"), label: "Books" } as const;
  assert.deepEqual(labels(group, s.dune), ["Move Here", "Copy Here"]);
  const [first] = s.document.dropChoices(s.messiah, [s.emma]);
  assert.deepEqual(s.document.drop(first.plan), [s.emma]);
  assert.deepEqual(s.titles(s.a), ["Dune", "Emma", "Dune Messiah"]);
});
