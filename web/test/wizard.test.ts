// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The new-object form a wizard fills in, and initializers that prepare, check and relate new objects, as the
// desktop's InitializationForm, Initializer and CreationCommand.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler, type EList, type EObject } from "@emf-sapwood/core";
import { SetCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior } from "../src/behavior.ts";
import { VernacularDocument } from "../src/document.ts";
import { Initialization, type Initializer } from "../src/initialization.ts";
import { Layouts } from "../src/layouts.ts";
import { shop, type Shop } from "./shop.ts";

function items(store: EObject): EList<EObject> {
  return store.eGet("items") as EList<EObject>;
}

async function openShop(model: Shop, initialization: Initialization, behavior = Behavior.create()): Promise<VernacularDocument> {
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  behavior.install();
  const root = create(model.store);
  items(root).add(model.makeItem("Pen", 2));
  items(root).add(model.makeItem("Desk", 300));
  const layouts = Layouts.empty().wizard(model.item, "Item: name, price | Related: related");
  return VernacularDocument.create(engines, `mem:/shop-${Math.random()}.xmi`, root,
    { behavior, initialization, layouts });
}

/** Asks for a price above zero, and for a name when the store has one called "Strict". */
function pricing(model: Shop): Initializer {
  return {
    prepare: ({ object }) => object.eSet(model.f.price, 0),
    check: ({ object, parent }) => [
      ...((object.eGet(model.f.price) as number) > 0 ? [] : [{ feature: model.f.price, message: "Give a price." }]),
      ...(parent.eGet("name") === "Strict" && object.eGet(model.f.name) === null
        ? [{ feature: null, message: "Strict stores name their items." }] : []),
    ],
  };
}

test("a new object is prepared after its initial values, laid out on its wizard pages, and not yet in the model", async () => {
  const model = await shop();
  const behavior = Behavior.create().initial(model.f.name, () => "Untitled").initial(model.f.price, () => 5);
  const document = await openShop(model, Initialization.create().initializer(model.item, pricing(model)), behavior);
  const child = document.newChildren(document.root)[0];
  const form = document.newObject(document.root, child);
  assert.equal(form.object.eGet(model.f.name), "Untitled");
  assert.equal(form.object.eGet(model.f.price), 0, "the initializer runs after the initial values");
  assert.equal(form.object.eResource(), null);
  assert.equal(items(document.root).size, 2);
  assert.deepEqual(form.shownPages.map((page) => page.title), ["Item", "Related"]);
  const [pen, desk] = items(document.root).toArray();
  assert.deepEqual(form.form.field("related")!.choices, [null, pen, desk],
    "references offer what is in the parent's resource");
  assert.equal(document.isSaveNeeded, false, "nothing changed yet");
  await document.close("discard");
});

test("Finish waits for the initializer's problems, shown beside their field or on the last page", async () => {
  const model = await shop();
  const initialization = Initialization.create().initializer(model.item, pricing(model));
  const document = await openShop(model, initialization);
  document.set(document.root, model.store.getEStructuralFeature("name")!, "Strict");
  const form = document.newObject(document.root, document.newChildren(document.root)[0]);
  const [first, last] = form.shownPages;
  assert.equal(form.problemOn(first), "Give a price.");
  assert.equal(form.checkProblem(form.form.field("price")!), "Give a price.");
  assert.equal(form.problemOn(last), "Strict stores name their items.", "a problem for the form shows on the last page");
  assert.equal(form.complete, false);
  assert.throws(() => document.finish(form), /Give a price\./);

  form.form.field("price")!.setText("12");
  assert.equal(form.problemOn(first), null);
  assert.equal(form.problem, "Strict stores name their items.");
  form.form.field("name")!.setText("Lamp");
  assert.equal(form.complete, true);
  await document.close("discard");
});

test("Finish adds the object and its related changes in one undoable command; Cancel changes nothing", async () => {
  const model = await shop();
  const storeName = model.store.getEStructuralFeature("name")!;
  const initialization = Initialization.create().initializer(model.item, {
    relate: ({ object, parent, domain }) => {
      assert.equal(object.eContainer(), parent, "related changes are built once the object is in the model");
      return new SetCommand(domain, parent, storeName, `Has ${object.eGet(model.f.name)}`);
    },
  });
  const document = await openShop(model, initialization);
  const child = document.newChildren(document.root)[0];

  const cancelled = document.newObject(document.root, child);
  cancelled.form.field("name")!.setText("Never");
  assert.equal(items(document.root).size, 2);
  assert.equal(document.canUndo, false, "a form that isn't finished leaves nothing to undo");

  const form = document.newObject(document.root, child);
  form.form.field("name")!.setText("Lamp");
  const made = document.finish(form);
  assert.equal(items(document.root).get(2), made);
  assert.equal(document.root.eGet(storeName), "Has Lamp");
  assert.equal(document.undoLabel, "Undo New Item");
  document.undo();
  assert.equal(items(document.root).size, 2);
  assert.equal(document.root.eGet(storeName), null, "undo reverses the related change too");
  document.redo();
  assert.equal(items(document.root).get(2), made);
  assert.equal(document.root.eGet(storeName), "Has Lamp");
  await document.close("discard");
});

test("initializers are inherited, and New without a wizard still runs them", async () => {
  const model = await shop();
  const initialization = Initialization.create().initializer(model.item, pricing(model));
  assert.equal(initialization.initializerFor(model.gift), initialization.initializerFor(model.item));
  const own: Initializer = {};
  initialization.initializer(model.gift, own);
  assert.equal(initialization.initializerFor(model.gift), own);

  const document = await openShop(model, Initialization.create().initializer(model.item, pricing(model)));
  const gift = document.newChildren(document.root).find((child) => child.eClass === model.gift)!;
  assert.throws(() => document.addNew(document.root, gift), /Give a price\./);
  assert.equal(items(document.root).size, 2);
  assert.equal(document.canUndo, false);
  await document.close("discard");
});
