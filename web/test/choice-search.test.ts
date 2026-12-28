// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Finding a choice by what is typed, as the desktop's ChoiceSearchTest checks there, and work done in slices.
import assert from "node:assert/strict";
import { test } from "node:test";
import { ChoiceSearch } from "../src/index.ts";
import { runAtOnce, runInSlices, Slices } from "../src/slices.ts";

const search = new ChoiceSearch(["Émile Zola", "Jane Austen", null, "Austen Chamberlain", "Zoë Heller", "Mary-Jane Holmes", "Jan Hus", "Trojan"],
  (each) => String(each));
const find = (text: string, limit = 100) => search.find(text, limit).first.map((each) => each.label);

test("choices are found by every word typed, ignoring case and accents, best first", () => {
  assert.deepEqual(find("jan"), ["Jan Hus", "Jane Austen", "Mary-Jane Holmes", "Trojan"]);
  assert.deepEqual(find("austen JANE"), ["Jane Austen"]);
  assert.deepEqual(find("emile"), ["Émile Zola"]);
  assert.deepEqual(find("nobody"), []);
  assert.deepEqual(search.find("", 2), { first: search.find("", 100).first.slice(0, 2), total: 7 });
});

test("text names a choice only if it is the label of exactly one", () => {
  assert.equal(search.exactly(" zoe heller ")?.value, "Zoë Heller");
  assert.equal(search.exactly("jan"), null);
  assert.equal(new ChoiceSearch([1, 2], () => "same").exactly("same"), null);
});

test("long lists are searched, short ones picked from", () => {
  assert.equal(ChoiceSearch.isLong(Array(200)), false);
  assert.equal(ChoiceSearch.isLong(Array(201)), true);
});

function* steps(count: number, milliseconds = 0): Generator<void, number> {
  for (let i = 0; i < count; i++) {
    const until = performance.now() + milliseconds;
    while (performance.now() < until);
    yield;
  }
  return count;
}

test("short work is done at once, and long work lets others run", async () => {
  assert.equal(runAtOnce(steps(5)), 5);
  let done = 0;
  runInSlices(steps(1), (count) => { done = count; }, () => false);
  assert.equal(done, 1);
  let others = 0;
  const timer = setInterval(() => others++, 1);
  await new Promise<void>((resolve) => runInSlices(steps(60, 1), (count) => { done = count; resolve(); }, () => false));
  clearInterval(timer);
  assert.equal(done, 60);
  assert.ok(others > 0);
});

test("outdated work stops", async () => {
  let done = false;
  runInSlices(steps(20, 1), () => { done = true; }, () => true);
  await new Promise((resolve) => setTimeout(resolve, 60));
  assert.equal(done, false);
  const slices = new Slices();
  await slices.next();
  assert.equal(slices.isOver, false);
});
