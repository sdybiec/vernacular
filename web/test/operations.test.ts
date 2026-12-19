// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Operations written in code, run as object actions with their arguments asked for, and reactions that follow the
// document's commands in the same undo step, as on the desktop.
import assert from "node:assert/strict";
import { test } from "node:test";
import {
  BasicEObject,
  create,
  EEnum,
  EEnumLiteral,
  MemoryURIHandler,
  setInstanceConstructor,
  type EList,
  type EObject,
  type EOperation,
} from "@emf-sapwood/core";
import { SetCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { ObjectAction } from "../src/actions.ts";
import { Behavior } from "../src/behavior.ts";
import { VernacularDocument } from "../src/document.ts";
import { canAskFor, OperationArguments, OperationCommand } from "../src/operations.ts";
import { MAX_REACTION_ROUNDS } from "../src/reactions.ts";
import { shop, type Shop } from "./shop.ts";

function operation(model: Shop, name: string): EOperation {
  return model.store.eOperations.toArray().find((each) => each.name === name)!;
}

function items(store: EObject): EList<EObject> {
  return store.eGet("items") as EList<EObject>;
}

/** addItem(name, price) adds an item and returns it; clear() removes every item. */
function shopBehavior(model: Shop): Behavior {
  return Behavior.create()
    .operation(operation(model, "addItem"), (store, [name, price]) => {
      // Added first, then named: reactions see only changes to objects in the model, as on the desktop.
      const item = create(model.item);
      items(store).add(item);
      item.eSet("name", name);
      item.eSet("price", (price as number | null) ?? 0);
      return item;
    })
    .operation(operation(model, "clear"), (store) => items(store).clear())
    .operation(operation(model, "addAll"), () => null);
}

async function openShop(model: Shop, behavior: Behavior): Promise<VernacularDocument> {
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  behavior.install();
  const root = create(model.store);
  items(root).add(model.makeItem("Pen", 2));
  return VernacularDocument.create(engines, `mem:/shop-${Math.random()}.xmi`, root, { behavior });
}

test("an installed operation runs through eInvoke, and a class with generated code keeps its own", async () => {
  const model = await shop();
  const behavior = shopBehavior(model);
  assert.deepEqual(behavior.install(), []);
  const store = create(model.store);
  const added = store.eInvoke(operation(model, "addItem"), ["Desk", 300]) as EObject;
  assert.equal(added.eGet("name"), "Desk");
  assert.equal(items(store).size, 1);
  assert.throws(() => behavior.invoke(store, operation(model, "label")), /No function implements Store.label\(\)/);

  const other = await shop();
  class GeneratedStore extends BasicEObject {}
  setInstanceConstructor(other.store, GeneratedStore);
  try {
    assert.deepEqual(shopBehavior(other).install(), [
      "Store.addItem() is implemented by Store's generated code, so its function has no effect",
      "Store.clear() is implemented by Store's generated code, so its function has no effect",
      "Store.addAll() is implemented by Store's generated code, so its function has no effect",
    ]);
  } finally {
    setInstanceConstructor(other.store, null);
  }
});

test("each operation whose parameters can be asked for is an object action", async () => {
  const model = await shop();
  const behavior = shopBehavior(model);
  assert.equal(canAskFor(operation(model, "addAll")), false, "a many-valued parameter can't be asked for");
  assert.equal(canAskFor(operation(model, "label")), true);
  const actions = behavior.getActions();
  assert.deepEqual(actions.map((action) => [action.id, action.label, action.selection, action.needsArguments]), [
    ["operation:Store.addItem", "Add item", "one", true],
    ["operation:Store.clear", "Clear", "any", false],
  ]);
  const store = create(model.store);
  assert.ok(actions[0].appliesTo([store]));
  assert.equal(actions[0].appliesTo([store, create(model.store)]), false, "one with parameters takes one object");
  assert.throws(() => actions[0].createCommand(null as never, [store]), /needs arguments/);
});

test("arguments are read from text and choices, and say what is missing", async () => {
  const model = await shop();
  const store = create(model.store);
  const add = new OperationArguments(store, operation(model, "addItem"));
  const [name, price] = add.arguments;
  assert.deepEqual([name.label, name.required, name.isText], ["Name", true, true]);
  assert.deepEqual([price.required, price.value], [true, 0], "an int is primitive, so it starts at 0");
  assert.equal(add.problem, "Name is required.");
  assert.match(price.setText("many") ?? "", /'many' is not a valid/);
  assert.equal(add.problem, price.error, "a value that can't be read comes first");
  price.setText("12");
  name.setText("Lamp");
  assert.equal(add.problem, null);
  assert.deepEqual(add.values, ["Lamp", 12]);

  items(store).add(model.makeItem("Pen", 2));
  const label = new OperationArguments(store, operation(model, "label"));
  const [size, favorite] = label.arguments;
  assert.equal(size.isText, false);
  const size0 = model.ePackage.getEClassifier("Size") as EEnum;
  assert.deepEqual(size.choices, [null, ...size0.eLiterals.toArray()], "not required, so it can be left empty");
  assert.equal(size.textOf(size.choices[2] as EEnumLiteral), "LARGE");
  assert.deepEqual(favorite.choices.map((choice) => favorite.textOf(choice)), ["", "Item Pen"]);
  assert.throws(() => new OperationArguments(store, operation(model, "addAll")), /can't be asked for/);
});

test("running an operation's action is one undoable command, under its name", async () => {
  const model = await shop();
  const behavior = shopBehavior(model);
  const document = await openShop(model, behavior);
  const offered = document.actionsFor([document.root]).map((action) => action.label);
  assert.ok(offered.includes("Add item") && offered.includes("Clear"), offered.join(", "));

  const clear = document.actionsFor([document.root]).find((action) => action.label === "Clear")!;
  document.run(clear, [document.root]);
  assert.equal(items(document.root).size, 0);
  assert.equal(document.undoLabel, "Undo Clear");
  document.undo();
  assert.equal(items(document.root).size, 1);

  const add = document.actionsFor([document.root]).find((action) => action.label === "Add item")!;
  assert.throws(() => document.run(add, [document.root]), /needs arguments/);
  const args = document.argumentsFor(add, document.root);
  args.arguments[0].setText("Lamp");
  document.run(add, [document.root], args.values);
  assert.deepEqual(items(document.root).toArray().map((item) => item.eGet("name")), ["Pen", "Lamp"]);
  assert.equal(document.undoLabel, "Undo Add item");
  document.undo();
  assert.equal(items(document.root).size, 1);
  document.redo();
  assert.equal(items(document.root).size, 2);
  await document.close("discard");
});

test("an operation command returns what the operation returned", async () => {
  const model = await shop();
  shopBehavior(model).install();
  const store = create(model.store);
  const command = new OperationCommand(store, operation(model, "addItem"), ["Desk", 300]);
  assert.ok(command.canExecute());
  command.execute();
  assert.equal((command.operationResult as EObject).eGet("name"), "Desk");
  assert.deepEqual(command.result, [command.operationResult]);
  command.undo();
  assert.equal(items(store).size, 0, "an object in no resource is recorded too");
});

test("an action in code keeps its id, and the operation's action isn't added again", async () => {
  const model = await shop();
  const behavior = shopBehavior(model);
  const document = await openShop(model, behavior);
  const ids = document.actionsFor([document.root]).map((action) => action.id);
  assert.equal(ids.filter((id) => id === "operation:Store.clear").length, 1);
  await document.close("discard");
  assert.ok(ObjectAction.forOperation(operation(model, "clear")).operation === operation(model, "clear"));
});

test("reactions run after a command, in its undo step, and not for changes made elsewhere", async () => {
  const model = await shop();
  const name = model.f.name;
  const trim = (domain: Parameters<Parameters<Behavior["react"]>[1]>[0], item: EObject) => {
    const value = item.eGet(name);
    return typeof value === "string" && value !== value.trim() ? new SetCommand(domain, item, name, value.trim()) : null;
  };
  let seen = 0;
  const behavior = shopBehavior(model)
    .react(name, (domain, item, change) => {
      seen++;
      assert.equal(change.feature, name);
      return trim(domain, item);
    });
  const document = await openShop(model, behavior);
  const pen = items(document.root).get(0);
  document.set(pen, name, "  Fountain pen ");
  assert.equal(pen.eGet(name), "Fountain pen");
  assert.equal(seen, 1, "a reaction runs once per object in a cascade, so the trim doesn't set it off again");
  document.undo();
  assert.equal(pen.eGet(name), "Pen", "one undo takes back the change and its reaction");
  document.redo();
  assert.equal(pen.eGet(name), "Fountain pen");

  pen.eSet(name, " Incoming ");
  assert.equal(pen.eGet(name), " Incoming ", "a change made outside the document's commands sets off nothing");

  const add = document.actionsFor([document.root]).find((action) => action.label === "Add item")!;
  document.run(add, [document.root], ["  Lamp", 5]);
  assert.equal(items(document.root).get(1).eGet(name), "Lamp", "an operation's changes set off reactions too");
  await document.close("discard");
});

test("a cycle of reactions stops: each runs once per object", async () => {
  const model = await shop();
  const { name, price } = model.f;
  let rounds = 0;
  const behavior = Behavior.create()
    .react(name, (domain, item) => {
      rounds++;
      return new SetCommand(domain, item, price, (item.eGet(price) as number) + 1);
    })
    .react(price, (domain, item) => new SetCommand(domain, item, name, `${item.eGet(name)}!`));
  const document = await openShop(model, behavior);
  const pen = items(document.root).get(0);
  document.set(pen, name, "Ink");
  assert.equal(rounds, 1);
  assert.deepEqual([pen.eGet(name), pen.eGet(price)], ["Ink!", 3]);
  document.undo();
  assert.deepEqual([pen.eGet(name), pen.eGet(price)], ["Pen", 2]);
  assert.ok(MAX_REACTION_ROUNDS >= 16);
  await document.close("discard");
});
