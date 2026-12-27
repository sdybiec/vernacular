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
 * A row's label can be dragged onto the navigator to move, copy or link its object there.
 */

import type { DocumentChange } from "../document.ts";
import type { EClass, EObject } from "@emf-sapwood/core";

import { Column } from "../columns.ts";
import { el, moveIndex, VernacularElement } from "./base.ts";
import { CELL_STYLE, Cells, fit } from "./cells.ts";
import { endDrag, startDrag } from "./drag.ts";

export class TableElement extends VernacularElement {
  #rows: readonly EObject[] = [];
  #caption = "";
  #row = 0;
  readonly #cells: Cells;

  constructor() {
    super();
    const element = this;
    this.#cells = new Cells({
      get model() {
        return element.model;
      },
      root: this.root,
      columns: () => this.#columns(),
      choose: (object) => {
        this.#row = this.#rows.indexOf(object);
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

  /** The objects shown, one per row. */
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
    this.#row = editing !== null && this.#rows.includes(editing.object) ? this.#rows.indexOf(editing.object)
      : Math.min(this.#row, Math.max(0, rows.length - 1));
    this.render();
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
    const model = this.model;
    const type = this.#rowType();
    if (model === null || type === null) {
      this.replace(el("div", { class: "empty" }, this.#caption === "" ? "Nothing to show" : `No ${this.#caption}`));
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
    this.#rows.forEach((row, r) => {
      const tr = el("tr", { role: "row", "aria-selected": String(this.selection.includes(row)), "data-row": r });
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
          this.#row = r;
          cells.column = c;
          this.select([row]);
        });
        td.addEventListener("dblclick", () => this.edit(r, c));
        td.addEventListener("keydown", (event) => this.#key(event, r, c, columns.length));
      });
      body.append(tr);
    });
    table.append(body);
    const hadFocus = this.root.activeElement !== null;
    cells.whileDrawing(() => this.replace(table));
    if (cells.editing !== null) {
      cells.focusEditor();
    } else if (hadFocus) {
      this.#focusCell();
    }
  }

  /** The cell being edited, as its row and column, or null. */
  get editing(): { row: number; column: number } | null {
    const editing = this.#cells.editing;
    return editing === null ? null : { row: this.#rows.indexOf(editing.object), column: editing.column };
  }

  /**
   * Starts editing a cell, if it can be edited. Returns whether it started; if not, the status line says why.
   */
  edit(row: number, column: number): boolean {
    const object = this.#rows[row];
    return object !== undefined && this.#cells.edit(object, column);
  }

  #focusCell(): void {
    this.root.querySelector<HTMLElement>(`tr[data-row="${this.#row}"] td[data-column="${this.#cells.column}"]`)?.focus();
  }

  #key(event: KeyboardEvent, r: number, c: number, columns: number): void {
    const row = moveIndex(event.key, r, this.#rows.length);
    const column = moveIndex(event.key, c, columns, "ArrowLeft", "ArrowRight");
    if (event.key === "ArrowUp" || event.key === "ArrowDown") {
      this.#row = row!;
    } else if (event.key === "ArrowLeft" || event.key === "ArrowRight") {
      this.#cells.column = column!;
    } else if (event.key === "Home" || event.key === "End") {
      if (event.ctrlKey) {
        this.#row = row!;
      } else {
        this.#cells.column = column!;
      }
    } else if (event.key === "Enter" || event.key === "F2") {
      event.preventDefault();
      if (!this.edit(r, c)) {
        this.select([this.#rows[r]]);
        this.#focusCell();
      }
      return;
    } else if (event.key === " ") {
      event.preventDefault();
      this.select([this.#rows[r]]);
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
