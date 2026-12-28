// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

import assert from "node:assert/strict";
import { test } from "node:test";
import { Column } from "../src/columns.ts";
import { byFirstLetter } from "../src/presentation.ts";
import { SORT_DEPTH, SortOrder, type SortedCell } from "../src/sorting.ts";

type Row = Record<string, unknown>;

const column = (id: string): Column => ({ id, feature: null, path: null, computed: { header: id, value: () => null, paths: [] } });
const COLUMNS = ["a", "b", "c", "d", "e"].map(column);
const cell = (each: Column, row: Row): SortedCell => {
  const value = row[each.id] ?? null;
  return { value, text: value === null ? "" : String(value) };
};
const sorted = (order: SortOrder, rows: Row[], key: string) => order.sort(rows, COLUMNS, cell).map((row) => row[key]);

test("values sort by value, text as people read it, and empty cells come first", () => {
  const order = new SortOrder();
  const rows: Row[] = [10, 9, null, 100n].map((a) => ({ a }));
  assert.deepEqual(sorted(order, rows, "a"), [10, 9, null, 100n], "the list's own order");
  order.sortBy("a");
  assert.deepEqual(sorted(order, rows, "a"), [null, 9, 10, 100n]);
  order.sortBy("a");
  assert.deepEqual(sorted(order, rows, "a"), [100n, 10, 9, null]);
  assert.deepEqual(rows.map((row) => row.a), [10, 9, null, 100n], "the rows given stay as they were");
  const up = new SortOrder();
  up.sortBy("a");
  const days = ["2024-10-01", "2024-09-02"].map((a) => ({ a: new Date(a) }));
  assert.deepEqual(sorted(up, days, "a"), [days[1].a, days[0].a]);
  assert.deepEqual(sorted(up, [{ a: true }, { a: false }], "a"), [false, true]);
  assert.deepEqual(sorted(up, [{ a: "b" }, { a: "Émile" }, { a: "a" }, { a: "f" }], "a"), ["a", "b", "Émile", "f"]);
  // Values of different kinds, as under one column of a tree-table, compare as text.
  assert.deepEqual(sorted(up, [{ a: "b" }, { a: 7 }], "a"), [7, "b"]);
});

test("ties are broken by the columns sorted before, and then by the list", () => {
  const rows: Row[] = [{ a: 1, b: "y", c: 0 }, { a: 1, b: "x", c: 1 }, { a: 0, b: "y", c: 2 }, { a: 1, b: "x", c: 3 }];
  const order = new SortOrder();
  order.sortBy("b");
  assert.deepEqual(sorted(order, rows, "c"), [1, 3, 0, 2]);
  order.sortBy("a");
  assert.deepEqual(sorted(order, rows, "c"), [2, 1, 3, 0]);
  // Reversing one column leaves the others' directions.
  order.sortBy("a");
  assert.deepEqual(sorted(order, rows, "c"), [1, 3, 0, 2]);
  assert.deepEqual(order.keys, [{ column: "a", ascending: false }, { column: "b", ascending: true }]);
  // A column chosen again after another starts ascending, and is there once.
  order.sortBy("b");
  assert.deepEqual(order.keys, [{ column: "b", ascending: true }, { column: "a", ascending: false }]);
  for (const each of ["c", "d", "e"]) {
    order.sortBy(each);
  }
  assert.deepEqual(order.keys.map((key) => key.column), ["e", "d", "c", "b"]);
  assert.equal(order.keys.length, SORT_DEPTH);
});

test("a column that is no longer shown is passed over", () => {
  const order = new SortOrder();
  order.keys = [{ column: "gone", ascending: true }, { column: "a", ascending: false }];
  assert.deepEqual(sorted(order, [{ a: 1 }, { a: 2 }], "a"), [2, 1]);
});

test("a letter with an accent is filed under the one without", () => {
  const letters = byFirstLetter();
  const filed = (text: string) => letters.classify(null as never, () => text);
  assert.deepEqual(["Émile", "emma", " Ångström", "Йога", "Идиот", "1984", ""].map(filed), ["E", "E", "A", "Й", "И", "#", "#"]);
});
