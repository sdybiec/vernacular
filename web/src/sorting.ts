/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

// Sorting the rows of a table or tree-table by its columns, as the desktop's tables do: the last chosen column decides,
// and ties are broken by the columns chosen before it. It is the view's own, and changes nothing in the document.

import { EEnumLiteral, type EObject } from "@emf-sapwood/core";

import { cellText, cellValue, Column } from "./columns.ts";
import { nodeLabel, type TreeNode } from "./navigator.ts";
import type { Presentation } from "./presentation.ts";
import { compareValues } from "./tree.ts";
import { perLocale } from "./texts.ts";

/** How many columns sorting looks at, from the last chosen. */
export const SORT_DEPTH = 4;

/** One level of a sort order: a column's id, and its direction. */
export interface SortKey {
  readonly column: string;
  readonly ascending: boolean;
}

/** What rows are compared by under one column: the value, or null for an empty cell, and the text shown for it. */
export interface SortedCell {
  readonly value: unknown;
  readonly text: string;
}

const collator = perLocale((locale) => new Intl.Collator(locale));

/** The columns that rows are sorted by, most significant first; none for the list's own order. */
export class SortOrder {
  #keys: SortKey[] = [];

  get keys(): readonly SortKey[] {
    return this.#keys;
  }

  set keys(keys: readonly SortKey[]) {
    this.#keys = keys.slice(0, SORT_DEPTH);
  }

  /** Sorts by a column first, or reverses it if it already comes first, as choosing its header does. */
  sortBy(column: string): void {
    const [top] = this.#keys;
    this.keys = top?.column === column ? [{ column, ascending: !top.ascending }, ...this.#keys.slice(1)]
      : [{ column, ascending: true }, ...this.#keys.filter((key) => key.column !== column)];
  }

  /** A copy of `rows` in this order; equal rows keep theirs. Columns that aren't among `columns` are passed over. */
  sort<T>(rows: readonly T[], columns: readonly Column[], cell: (column: Column, row: T) => SortedCell): T[] {
    const keys = this.#keys.flatMap(({ column, ascending }) => {
      const found = columns.find((each) => each.id === column);
      return found === undefined ? [] : [{ column: found, sign: ascending ? 1 : -1 }];
    });
    if (keys.length === 0) {
      return [...rows];
    }
    // Each cell is read once, not at each comparison.
    return rows.map((row) => ({ row, cells: keys.map((key) => cell(key.column, row)) }))
      .sort((a, b) => {
        for (let i = 0; i < keys.length; i++) {
          const result = compareCells(a.cells[i], b.cells[i]);
          if (result !== 0) {
            return keys[i].sign * result;
          }
        }
        return 0;
      })
      .map(({ row }) => row);
  }
}

/** An object's cell under a column. */
export function objectCell(column: Column, object: EObject, presentation: Presentation): SortedCell {
  const text = cellText(column, object, presentation);
  if (Column.isLabel(column)) {
    return { value: text, text };
  }
  const value = cellValue(column, object);
  return { value: value === undefined || (Array.isArray(value) && value.length === 0) ? null : value, text };
}

/** A tree's node's cell under a column: a group or partition has only its label. */
export function nodeCell(column: Column, node: TreeNode, presentation: Presentation): SortedCell {
  if (node.kind === "object") {
    return objectCell(column, node.object, presentation);
  }
  const text = Column.isLabel(column) ? nodeLabel(node, presentation) : "";
  return { value: Column.isLabel(column) ? text : null, text };
}

/**
 * Compares two cells: empty ones first; numbers, dates, enumeration values and the like by value; and anything else by its
 * text, whose first and last spaces don't count, as they can't be seen.
 */
function compareCells(a: SortedCell, b: SortedCell): number {
  if (a.value === null || b.value === null) {
    return a.value === b.value ? 0 : a.value === null ? -1 : 1;
  }
  return haveOrder(a.value, b.value) ? compareValues(a.value, b.value) : collator().compare(a.text.trim(), b.text.trim());
}

function haveOrder(a: unknown, b: unknown): boolean {
  const number = (value: unknown) => typeof value === "number" || typeof value === "bigint";
  return (number(a) && number(b))
    || (typeof a === "boolean" && typeof b === "boolean")
    || (a instanceof Date && b instanceof Date)
    || (a instanceof EEnumLiteral && b instanceof EEnumLiteral)
    || (typeof a === "object" && typeof b === "object" && Object.getPrototypeOf(a) === Object.getPrototypeOf(b)
      && typeof (a as { compareTo?: unknown }).compareTo === "function");
}
