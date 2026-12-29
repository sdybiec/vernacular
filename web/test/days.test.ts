// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Days: how they are read, stored and shown, and computed values that change with the date.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { mock, test } from "node:test";
import { create, MemoryURIHandler, type EClass, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { ArrangedLists } from "../src/arrangement.ts";
import { Behavior, dayText, onDayChange, parseDay, storedDay, today, VernacularDocument, type DocumentChange } from "../src/index.ts";
import { loadAthenaeum, PACKAGES } from "./athenaeum.ts";

const EXAMPLE = new URL("../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/", import.meta.url);
const texts = () => PACKAGES.map((name) => readFileSync(new URL(`model/${name}.ecore`, EXAMPLE), "utf8"));

test("a day is stored as in 2026-03-14, and nothing else is read as one", () => {
  const day = parseDay("2026-03-14");
  assert.deepEqual([day.getFullYear(), day.getMonth(), day.getDate(), day.getHours()], [2026, 2, 14, 0]);
  assert.equal(storedDay(day), "2026-03-14");
  assert.equal(storedDay(parseDay("2028-02-29")), "2028-02-29");
  assert.equal(storedDay(parseDay("0042-01-02")), "0042-01-02");
  assert.match(dayText(day), /2026/);
  for (const wrong of ["", "2026-3-14", "2026-02-30", "2027-02-29", "2026-13-01", "2026-03-14T00:00", "soon"]) {
    assert.throws(() => parseDay(wrong), /is not a day/, wrong);
  }
});

test("the day's change is told once, within a minute of midnight", (t) => {
  t.after(() => mock.timers.reset());
  mock.timers.enable({ apis: ["Date", "setInterval"], now: new Date(2026, 11, 3, 23, 58, 30) });
  let told = 0;
  const stop = onDayChange(() => told++);
  mock.timers.tick(60_000);
  assert.equal(told, 0);
  mock.timers.tick(60_000);
  assert.equal(told, 1);
  mock.timers.tick(600_000);
  assert.equal(told, 1);
  stop();
  mock.timers.tick(86_400_000);
  assert.equal(told, 1);
});

test("a document's computed values are looked at again when the day changes, and it stays unchanged", async (t) => {
  t.after(() => mock.timers.reset());
  mock.timers.enable({ apis: ["Date"], now: new Date(2026, 11, 3, 12) });
  const { packages, behavior } = await loadAthenaeum(texts());
  t.after(() => Behavior.uninstall(packages[0]));
  behavior.install();
  const [athenaeum, , , circulation] = packages;
  const library = create(athenaeum.getEClassifier("Library") as EClass);
  library.eSet("name", "Town");
  const branch = create(circulation.getEClassifier("Branch") as EClass);
  (library.eGet("branches") as { add(each: EObject): void }).add(branch);
  const loans = Array.from({ length: 300 }, (_, i) => {
    const loan = create(circulation.getEClassifier("Loan") as EClass);
    loan.eSet("due", today(i % 2 === 0 ? 0 : 5));
    return loan;
  });
  (branch.eGet("loans") as { addAll(each: EObject[]): void }).addAll(loans);
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const document = await VernacularDocument.create(engines, "mem:/t.athenaeum", library, { behavior });
  const reference = branch.eClass().getEStructuralFeature("loans")!;
  const lists = new ArrangedLists();
  const late = () => lists.get(branch, reference as never, () => ({ presentation: document.presentation,
    isShown: (loan) => loan.eGet("overdue") === true, order: null, partitioning: { kind: "none" } as never }))!.values.length;
  assert.equal(late(), 0, "due today is not overdue");
  mock.timers.setTime(new Date(2026, 11, 4, 0, 0, 30).getTime());
  const changes: DocumentChange[] = [];
  document.onChange((change) => changes.push(change));
  document.recomputeDerivedFeatures();
  assert.equal(late(), 150);
  assert.ok(changes.includes("model"));
  assert.equal(document.isSaveNeeded, false);
});
