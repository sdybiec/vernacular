// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Values nobody knows: an unsettable attribute that isn't set is no value, whatever its default, as on the desktop.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, type EAttribute, type EObject } from "@emf-sapwood/core";
import { Behavior } from "../src/behavior.ts";
import { cellText, Column } from "../src/columns.ts";
import { VernacularDocument } from "../src/document.ts";
import { Condition } from "../src/condition.ts";
import { canBeUnknown, knownValue } from "../src/known.ts";
import { LabelTemplate } from "../src/label.ts";
import { ModelPath } from "../src/path.ts";
import { objectCell, SortOrder } from "../src/sorting.ts";
import { RuleRegistry, Rules, Validator } from "../src/validation.ts";
import { people } from "./people.ts";

test("an unsettable attribute that isn't set has no value, whatever its default", async () => {
  const { person, ann, bob, document } = await people();
  const f = (name: string) => person.getEStructuralFeature(name)!;
  assert.deepEqual(["name", "born", "rank", "height", "alive", "member"].map((name) => canBeUnknown(f(name))),
    [false, true, true, false, true, false]);
  assert.equal(ann.eGet("rank"), 5, "the default, for code");
  assert.equal(knownValue(ann, f("rank")), null);
  assert.equal(knownValue(ann, f("height")), 0, "other attributes are as before");
  assert.equal(knownValue(bob, f("born")), 0, "set to 0 is known");
  assert.deepEqual(ModelPath.parse(person, "born").reach(ann), []);
  assert.deepEqual(ModelPath.parse(person, "born").reach(bob), [0]);

  const label = LabelTemplate.compile("{name}[, born {born}][, rank {rank}]", person);
  const text = (object: EObject) => label.render(object, (value) => document.presentation.text(value));
  assert.equal(text(ann), "Ann");
  assert.equal(text(bob), "Bob, born 0");
});

test("a table shows an unknown value empty, a check mark for yes, and a dash for neither yes nor no", async () => {
  const { person, ann, bob, document } = await people();
  const row = (object: EObject) => ["born", "rank", "height", "alive", "member"].map((name) =>
    cellText(Column.of(person.getEStructuralFeature(name)!), object, document.presentation));
  assert.deepEqual(row(ann), ["", "", "0", "\u2013", ""]);
  assert.deepEqual(row(bob), ["0", "", "0", "\u2713", "\u2713"]);
  bob.eSet("alive", false);
  assert.deepEqual(row(bob), ["0", "", "0", "", "\u2713"]);
  const tall = Column.computed(person, "tall", "Tall", (each) => (each.eGet("height") as number) > 0, "height");
  assert.equal(cellText(tall, ann, document.presentation), "", "a computed yes or no is shown so too");
  ann.eSet("height", 2);
  assert.equal(cellText(tall, ann, document.presentation), "\u2713");
});

test("unknown values sort first", async () => {
  const { person, ann, bob, document } = await people();
  const cy = create(person);
  cy.eSet("born", -40);
  const born = Column.of(person.getEStructuralFeature("born")!);
  const order = new SortOrder();
  order.sortBy(born.id);
  assert.deepEqual(order.sort([bob, cy, ann], [born], (column, row) => objectCell(column, row, document.presentation)), [ann, cy, bob]);
});

test("conditions and rules see an unknown value as missing", async () => {
  const { person, ann, bob } = await people();
  const f = (name: string) => person.getEStructuralFeature(name) as EAttribute;
  assert.equal(Condition.parse(person, "rank").test(ann), false);
  assert.equal(Condition.parse(person, "not rank").test(ann), true);
  assert.equal(Condition.parse(person, "alive = false").test(ann), false, "nobody knows");
  assert.equal(Condition.parse(person, "alive = true").test(bob), true);
  const rules = new RuleRegistry().add(person, Rules.inRange("rank", f("rank"), 6, 9)).add(person, Rules.notBlank("born", f("born")));
  const problems = (object: EObject) => new Validator({ rules }).check(object).map((each) => each.message);
  assert.deepEqual(problems(ann), ["Born must not be blank."]);
  bob.eSet("rank", 5);
  assert.deepEqual(problems(bob), ["Rank must be between 6 and 9; it is 5."]);
});

test("clearing a field unsets the value, typing 0 sets it to 0, and both are kept in the file", async () => {
  const { ann, bob, document, engines, uri } = await people();
  const field = (object: EObject, name: string) => document.form(object).field(name)!;
  assert.equal(field(ann, "born").text, "");
  assert.equal(field(ann, "born").value, null);
  assert.equal(field(ann, "born").setText("0"), null);
  assert.equal(ann.eIsSet("born"), true);
  assert.equal(field(ann, "born").text, "0");
  document.undo();
  assert.equal(ann.eIsSet("born"), false);
  assert.equal(field(bob, "born").setText(""), null);
  assert.equal(bob.eIsSet("born"), false);
  document.undo();
  assert.equal(bob.eIsSet("born"), true);
  assert.equal(field(bob, "born").text, "0");
  field(ann, "rank").setText("5");
  await document.save();
  const reopened = await VernacularDocument.open(engines, uri);
  const [first, second] = reopened.root.eGet("people") as Iterable<EObject>;
  assert.equal(first.eIsSet("born"), false);
  assert.equal(first.eIsSet("rank"), true, "set to its default is known");
  assert.equal(second.eIsSet("born"), true);
});

test("a new object's choices can ask what it will be created in", async () => {
  const { person, list, root, document } = await people((type) => {
    const behavior = Behavior.create().initial(type.getEStructuralFeature("name")!, () => "New");
    behavior.install();
    return { behavior };
  });
  const form = document.newObject(root, document.newChildren(root)[0]);
  assert.equal(form.object.eContainer(), null);
  assert.equal(Behavior.parentOf(form.object), root);
  assert.equal(Behavior.parentOf(create(person)), null);
  const [ann] = root.eGet(list) as Iterable<EObject>;
  assert.equal(Behavior.parentOf(ann), root, "what contains it, once it is there");
});
