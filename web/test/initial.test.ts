// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Initial values for new objects, conditional editing and value choices, written in code as on the desktop, and
// New Child, which makes an object with its initial values in one undoable command.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler, type EList, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior } from "../src/behavior.ts";
import { VernacularDocument } from "../src/document.ts";
import { shop, type Shop } from "./shop.ts";

function items(store: EObject): EList<EObject> {
  return store.eGet("items") as EList<EObject>;
}

async function openShop(model: Shop, behavior: Behavior): Promise<VernacularDocument> {
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  behavior.install();
  const root = create(model.store);
  items(root).add(model.makeItem("Pen", 2));
  items(root).add(model.makeItem("Desk", 300));
  return VernacularDocument.create(engines, `mem:/shop-${Math.random()}.xmi`, root, { behavior });
}

test("initial values are given to what a new object doesn't have yet, from it and its parent", async () => {
  const model = await shop();
  const { name, price } = model.f;
  const tags = model.item.getEStructuralFeature("tags")!;
  const parents: (EObject | null)[] = [];
  const behavior = Behavior.create()
    .initial(name, (_item, parent) => {
      parents.push(parent);
      return "Untitled";
    })
    .initial(price, () => null)
    .initial(tags, () => ["new"]);
  behavior.install();
  const store = create(model.store);
  const item = create(model.item);
  assert.deepEqual(behavior.initialize(item, store), [name, tags], "null gives no value");
  assert.equal(item.eGet(name), "Untitled");
  assert.deepEqual((item.eGet(tags) as EList<string>).toArray(), ["new"]);
  assert.deepEqual(parents, [store]);
  const named = model.makeItem("Lamp", 5);
  assert.deepEqual(behavior.initialize(named).map((feature) => feature.name), ["tags"], "a name it has is kept");

  assert.throws(() => Behavior.create().initial(model.f.itemCount, () => 1), /Store.itemCount can't be set/);
  const wrong = Behavior.create().initial(tags, () => "new");
  assert.throws(() => wrong.initialize(create(model.item)), /Item.tags is many-valued/);
});

test("a field can be edited only while every condition for it holds", async () => {
  const model = await shop();
  const behavior = Behavior.create()
    .editable(model.f.price, (item) => item.eGet("name") !== "Desk")
    .editable(model.f.price, (item) => (item.eGet("price") as number) < 1000);
  const document = await openShop(model, behavior);
  const [pen, desk] = items(document.root).toArray();
  assert.equal(document.form(pen).field("price")!.editable, true);
  assert.equal(document.form(desk).field("price")!.editable, false);
  assert.equal(document.form(desk).field("name")!.editable, true, "conditions belong to their feature");
  document.set(pen, model.f.price, 5000);
  assert.equal(document.form(pen).field("price")!.editable, false, "the second condition no longer holds");
  assert.equal(behavior.canEdit(pen, model.f.name), true);
  await document.close("discard");
});

test("choices narrow what a field offers, in the order they were added", async () => {
  const model = await shop();
  const related = model.item.getEStructuralFeature("related")!;
  const seen: unknown[][] = [];
  const behavior = Behavior.create()
    .choices(related, (item, offered) => offered.filter((each) => each !== item))
    .choices(related, (_item, offered) => {
      seen.push([...offered]);
      return offered;
    });
  const document = await openShop(model, behavior);
  const [pen, desk] = items(document.root).toArray();
  const field = document.form(pen).field(related)!;
  assert.deepEqual(field.choices, [null, desk], "not itself, and still none first");
  assert.deepEqual(seen, [[null, desk]], "the second sees what the first left");
  assert.deepEqual(Behavior.create().choices(related, () => null).getChoices(pen, related, [desk]), [],
    "null offers nothing");
  await document.close("discard");
});

test("New Child lists the classes a containment can take, and makes one with its initial values", async () => {
  const model = await shop();
  const behavior = Behavior.create().initial(model.f.name, () => "Untitled");
  const document = await openShop(model, behavior);
  const children = document.newChildren(document.root);
  assert.deepEqual(children.map((child) => [child.reference.name, child.label]), [["items", "Item"], ["items", "Gift"]]);
  assert.deepEqual(document.newChildren(items(document.root).get(0)), [], "an item contains nothing");

  const made = document.addNew(document.root, children[1]);
  assert.equal(made.eClass(), model.gift);
  assert.equal(made.eGet("name"), "Untitled");
  assert.equal(items(document.root).get(2), made);
  assert.equal(document.undoLabel, "Undo New Gift");
  document.undo();
  assert.equal(items(document.root).size, 2);
  document.redo();
  assert.equal(items(document.root).get(2), made);
  await document.close("discard");
});
