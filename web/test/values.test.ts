// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Many-valued features on forms: which forms show them, and how a field reads, checks and sets their values, as the
// desktop's InitializationForm does.
import assert from "node:assert/strict";
import { test } from "node:test";
import { fillsIn, inForms, Layouts, ObjectForm, Page } from "../src/layouts.ts";
import { club } from "./club.ts";

test("forms show many-valued features that can be changed; wizards fill in single values only", async () => {
  const { eClass, team } = await club();
  const feature = (name: string) => eClass("Team").getEStructuralFeature(name)!;
  assert.equal(inForms(feature("members")), true);
  assert.equal(inForms(feature("days")), true);
  assert.equal(inForms(feature("size")), false, "computed");
  assert.equal(inForms(eClass("Club").getEStructuralFeature("people")!), false, "a containment");
  assert.equal(fillsIn(feature("members")), false);
  const layouts = Layouts.empty();
  assert.deepEqual(layouts.formPages(team).flatMap((page) => Page.features(page).map((f) => f.name)),
    ["name", "members", "days", "scores"]);
  assert.deepEqual(layouts.newObjectPages(team).flatMap((page) => Page.features(page).map((f) => f.name)), []);
  assert.deepEqual(Page.features(layouts.parse("members, name", eClass("Team"), "Form")[0]).map((f) => f.name),
    ["members", "name"]);
  assert.throws(() => layouts.parse("members", eClass("Team"), "Wizard"),
    { message: "Wizard \"members\" for Team: 'members' cannot be filled in: only changeable, single-valued attributes and references can" });
  assert.throws(() => layouts.parse("people", eClass("Club"), "Form"),
    { message: "Form \"people\" for Club: 'people' cannot be shown on a form: only attributes and non-containment references can" });
});

test("a form can name a computed feature, which is shown but not edited, and a wizard can't", async () => {
  const { eClass, team, document } = await club();
  const size = eClass("Team").getEStructuralFeature("size")!;
  const layouts = Layouts.empty();
  assert.deepEqual(Page.features(layouts.parse("name, size", eClass("Team"), "Form")[0]).map((f) => f.name), ["name", "size"]);
  assert.throws(() => layouts.parse("size", eClass("Team"), "Wizard"), /cannot be filled in/);
  document.layouts.form(eClass("Team"), "name, size");
  const field = document.form(team).field("size")!;
  assert.equal(field.shown, true);
  assert.equal(field.editable, false);
  assert.equal(field.required, false);
  assert.equal(field.feature, size);
});

test("a many-valued field shows its values, offers choices without an empty one, and is missing below its lower bound", async () => {
  const { team, ann, bob, cy, document } = await club();
  const form = document.form(team);
  const members = form.field("members")!;
  assert.equal(members.many, true);
  assert.equal(members.choosesValues, true);
  assert.deepEqual(members.values, [ann]);
  assert.equal(members.text, "Person Ann");
  assert.deepEqual(members.choices, [ann, bob, cy], "no empty choice for a many-valued field");
  assert.equal(members.missing, false);
  const days = form.field("days")!;
  assert.equal(days.choosesValues, true);
  assert.deepEqual(days.choices.map((day) => days.textOf(day)), ["MONDAY", "FRIDAY"]);
  const scores = form.field("scores")!;
  assert.equal(scores.choosesValues, false);
  assert.equal(scores.parseValue("7"), 7);
  assert.throws(() => scores.parseValue("seven"), /Scores/);
  assert.equal(form.field("name")!.many, false);
  assert.deepEqual(form.field("name")!.values, ["Reds"]);
  members.setValues([]);
  assert.equal(members.missing, true, "fewer members than the lower bound");
});

test("setting values is one undoable change, and setting the same values changes nothing", async () => {
  const { team, ann, bob, cy, document } = await club();
  const members = document.form(team).field("members")!;
  members.setValues([cy, ann, bob]);
  assert.equal(members.error, null);
  assert.equal(members.text, "Person Cy, Person Ann, Person Bob");
  assert.equal(document.canUndo, true);
  document.undo();
  assert.deepEqual(members.values, [ann]);
  assert.equal(document.canUndo, false, "the values were set by one command");
  members.setValues([ann]);
  assert.equal(document.canUndo, false, "the same values set nothing");
  const scores = document.form(team).field("scores")!;
  scores.setValues([3, 3, 1]);
  assert.equal(scores.text, "3, 3, 1", "a non-unique feature keeps repeated values");
  assert.throws(() => document.form(team).field("name")!.setValues(["x"]), /has one value/);
});

test("a read-only document's many-valued field can't be edited", async () => {
  const { team } = await club();
  const readOnly = new ObjectForm(team, Layouts.empty().formPages(team), { changeable: () => false });
  assert.equal(readOnly.field("members")!.readOnlyReason, "the document is read-only");
});
