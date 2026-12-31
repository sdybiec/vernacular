/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/**
 * `<vn-table>`: objects as rows with their class's declared columns, following the WAI-ARIA grid
 * pattern: arrow keys move between cells, and Space selects a row. Enter, F2 or a double click edits a cell in place
 * with the value editor the form uses; Enter or Tab commits the edit as one undoable command, and Escape cancels it.
 * Choosing a header, or Enter or Space on one, which Up from the first row reaches, sorts by its column, and again
 * reverses the order; the document doesn't change. A row's label can be dragged onto the navigator to move, copy or link its object there.
 */

import type { DocumentChange } from "../document.ts";
import type { EClass, EObject } from "@emf-sapwood/core";

import { Column } from "../columns.ts";
import { objectCell, type SortKey } from "../sorting.ts";
import { el, moveIndex, VernacularElement } from "./base.ts";
import { CELL_STYLE, Cells, fit } from "./cells.ts";
import { endDrag, startDrag } from "./drag.ts";
import { LONG_LIST, RowWindow } from "./rows.ts";
import { msg } from "../texts.ts";

export class TableElement extends VernacularElement {
  #rows: readonly EObject[] = [];
  /** The rows in the order they are shown in. */
  #shown: readonly EObject[] = [];
  #caption = "";
  /** Where the focus's row was last shown, and its object, which stays the focus's when it is sorted elsewhere. */
  #row = 0;
  #current: EObject | null = null;
  /** Whether drawing waits for the rest of what {@link show} sets. */
  #holding = false;
  readonly #cells: Cells;
  readonly #window = new RowWindow(this);

  constructor() {
    super();
    const element = this;
    this.#cells = new Cells({
      get model() {
        return element.model;
      },
      root: this.root,
      columns: () => this.#columns(),
      columnsClass: () => this.#rowType(),
      choose: (object) => {
        this.#current = object;
        if (!(this.selection.length === 1 && this.selection[0] === object)) {
          this.select([object]);
        }
      },
      status: (message) => this.status(message),
      render: () => this.render(),
      focusCell: () => this.#focusCell(),
    });
  }

  protected css(): string {
    return `${CELL_STYLE}
caption { text-align: left; font-weight: 600; padding: 4px 6px; }
`;
  }

  /** The objects shown, one per row, in their list's order; {@link shownRows} has them as sorted. */
  get rows(): readonly EObject[] {
    return this.#rows;
  }

  set rows(rows: readonly EObject[]) {
    this.#rows = [...rows];
    // Setting the same rows again, as vn-app does when the selection changes, keeps the edit.
    const editing = this.#cells.editing;
    if (editing !== null && !this.#rows.includes(editing.object)) {
      this.#cells.cancel();
    }
    this.render();
  }

  /** The objects shown, top to bottom. */
  get shownRows(): readonly EObject[] {
    return this.#shown;
  }

  /** The columns the rows are sorted by, most significant first: their ids and directions. None is the list's own order. */
  get sortOrder(): readonly SortKey[] {
    return this.#cells.order.keys;
  }

  set sortOrder(keys: readonly SortKey[]) {
    this.#cells.order.keys = keys;
    this.render();
  }

  /** Puts the rows in the order to show them in, and finds the focus's row again: its object's, or else the nearest. */
  #sort(): void {
    const model = this.model;
    this.#shown = model === null ? this.#rows
      : this.#cells.order.sort(this.#rows, this.#columns(), (column, row) => objectCell(column, row, model.presentation));
    const index = this.#current === null ? -1 : this.#shown.indexOf(this.#current);
    this.#focusOn(index >= 0 ? index : Math.min(this.#row, Math.max(0, this.#shown.length - 1)));
  }

  /** Makes a row the one that has the focus. */
  #focusOn(row: number): void {
    this.#row = row;
    this.#current = this.#shown[row] ?? null;
  }

  /** What the table is announced as, such as "Books". */
  get caption(): string {
    return this.#caption;
  }

  set caption(caption: string) {
    this.#caption = caption;
    this.render();
  }

  /** The model's files may give other columns: a cell being edited stops being, as its column may be gone. */
  protected changed(change: DocumentChange): void {
    if (change === "settings") {
      this.#cells.cancel();
    }
    super.changed(change);
  }

  /**
   * Shows other rows under another caption, with some selected, as setting {@link TableElement.rows | rows},
   * {@link TableElement.caption | caption} and {@link TableElement.selection | selection} does one after another,
   * but drawing once.
   */
  show(rows: readonly EObject[], caption: string, selection: readonly EObject[] = this.selection): void {
    this.#holding = true;
    try {
      this.rows = rows;
      this.caption = caption;
      this.selection = selection;
    } finally {
      this.#holding = false;
    }
    this.render();
    this.#showSelected();
  }

  protected selectionChanged(): void {
    super.selectionChanged();
    this.#showSelected();
  }

  /** Scrolls to the selected row, if one is. */
  #showSelected(): void {
    if (!this.#holding && this.selection.length === 1) {
      this.#window.show(this.#shown.indexOf(this.selection[0]));
    }
  }

  /** The class whose columns the table shows: the rows' common class, or the first row's. */
  #rowType(): EClass | null {
    const first = this.#rows[0];
    if (first === undefined) {
      return null;
    }
    const type = first.eClass();
    return this.#rows.every((row) => row.eClass() === type) ? type : (common(this.#rows) ?? type);
  }

  #columns(): readonly Column[] {
    const type = this.#rowType();
    return this.model === null || type === null ? [] : this.model.columns.columnsOf(type);
  }

  protected render(): void {
    if (this.#holding) {
      return;
    }
    const model = this.model;
    const type = this.#rowType();
    this.#sort();
    if (model === null || type === null) {
      this.replace(el("div", { class: "empty" }, this.#caption === "" ? msg("table.nothingToShow") : msg("table.no", this.#caption)));
      return;
    }
    const cells = this.#cells;
    const columns = this.#columns();
    cells.column = Math.min(cells.column, Math.max(0, columns.length - 1));
    const table = el("table", { role: "grid", "aria-label": this.#caption === "" ? model.presentation.pluralOf(type) : this.#caption });
    if (this.#caption !== "") {
      table.append(el("caption", {}, this.#caption));
    }
    fit(table, columns);
    table.append(cells.header(columns, type));
    const body = el("tbody");
    const shown = this.#shown;
    const long = shown.length > LONG_LIST;
    if (long) {
      table.setAttribute("aria-rowcount", String(shown.length + 1));
      table.querySelector("thead tr")!.setAttribute("aria-rowindex", "1");
    }
    this.#window.fill(body, shown.length, (r) => {
      const row = shown[r];
      const tr = el("tr", { role: "row", "aria-selected": String(this.selection.includes(row)), "data-row": r,
        "aria-rowindex": long ? r + 2 : null });
      columns.forEach((column, c) => {
        const td = cells.cell(column, c, row, r === this.#row && c === cells.column);
        tr.append(td);
        if (td.classList.contains("editing")) {
          return;
        }
        if (Column.isLabel(column)) {
          td.draggable = true;
          td.addEventListener("dragstart", (event) => startDrag(event, model, this.selection.includes(row) ? this.selection : [row]));
          td.addEventListener("dragend", () => endDrag());
        }
        td.addEventListener("click", () => {
          this.#focusOn(r);
          cells.column = c;
          cells.onHeader = false;
          this.select([row]);
        });
        td.addEventListener("dblclick", () => this.edit(r, c));
        td.addEventListener("keydown", (event) => this.#key(event, r, c, columns.length));
      });
      return tr;
    }, () => cells.editing === null ? [this.#row] : [this.#row, shown.indexOf(cells.editing.object)]);
    table.append(body);
    const hadFocus = this.root.activeElement !== null;
    cells.whileDrawing(() => {
      this.replace(table);
      this.#window.settle();
    });
    if (cells.editing !== null) {
      cells.focusEditor();
    } else if (hadFocus) {
      this.#focusCell();
    }
  }

  /** The cell being edited, as its row and column, or null. */
  get editing(): { row: number; column: number } | null {
    const editing = this.#cells.editing;
    return editing === null ? null : { row: this.#shown.indexOf(editing.object), column: editing.column };
  }

  /**
   * Starts editing a cell, by its row as shown and its column, if it can be edited. Returns whether it started; if not, the status line says why.
   */
  edit(row: number, column: number): boolean {
    const object = this.#shown[row];
    return object !== undefined && this.#cells.edit(object, column);
  }

  #focusCell(): void {
    if (this.#cells.onHeader) {
      this.#cells.focusHeader();
      return;
    }
    this.root.querySelector<HTMLElement>(`tr[data-row="${this.#row}"] td[data-column="${this.#cells.column}"]`)?.focus();
  }

  #key(event: KeyboardEvent, r: number, c: number, columns: number): void {
    const row = moveIndex(event.key, r, this.#shown.length);
    const column = moveIndex(event.key, c, columns, "ArrowLeft", "ArrowRight");
    if (event.key === "ArrowUp" && r === 0) {
      this.#cells.onHeader = true;
    } else if (event.key === "ArrowUp" || event.key === "ArrowDown") {
      this.#focusOn(row!);
    } else if (event.key === "ArrowLeft" || event.key === "ArrowRight") {
      this.#cells.column = column!;
    } else if (event.key === "Home" || event.key === "End") {
      if (event.ctrlKey) {
        this.#focusOn(row!);
      } else {
        this.#cells.column = column!;
      }
    } else if (event.key === "Enter" || event.key === "F2") {
      event.preventDefault();
      if (!this.edit(r, c)) {
        this.select([this.#shown[r]]);
        this.#focusCell();
      }
      return;
    } else if (event.key === " ") {
      event.preventDefault();
      this.select([this.#shown[r]]);
      this.#focusCell();
      return;
    } else {
      return;
    }
    event.preventDefault();
    this.render();
    this.#focusCell();
  }
}

/** The most specific class every row is an instance of, or null. */
function common(rows: readonly EObject[]): EClass | null {
  const first = rows[0].eClass();
  for (const candidate of [first, ...[...first.eAllSuperTypes].reverse()]) {
    if (rows.every((row) => candidate.isSuperTypeOf(row.eClass()))) {
      return candidate;
    }
  }
  return null;
}
