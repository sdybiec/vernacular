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
import { EAttribute, EClass, EEnum, EReference, type EObject } from "@emf-sapwood/core";

import { cellText, columnHeader, Column } from "../columns.ts";
import type { Field } from "../layouts.ts";
import { el, moveIndex, objectLabel, severityText, VernacularElement } from "./base.ts";
import { endDrag, startDrag } from "./drag.ts";

let nextId = 1;

/** The cell being edited: where it is, its field, the text typed so far, and the error the last commit gave. */
interface Editing {
  readonly object: EObject;
  readonly row: number;
  readonly column: number;
  readonly field: Field;
  draft: string;
  error: string | null;
}

export class TableElement extends VernacularElement {
  #rows: readonly EObject[] = [];
  #caption = "";
  #row = 0;
  #column = 0;
  #editing: Editing | null = null;
  /** Whether the table is being drawn again, when an editor losing the focus as it is removed doesn't commit. */
  #rendering = false;
  readonly #id = `vn-table-${nextId++}`;

  protected css(): string {
    return `
table { border-collapse: collapse; width: 100%; }
caption { text-align: left; font-weight: 600; padding: 4px 6px; }
th, td { text-align: left; padding: 3px 8px; border-bottom: 1px solid var(--vn-border, #e5e5ea); white-space: nowrap; }
th { font-weight: 600; background: var(--vn-header, #f5f5f7); position: sticky; top: 0; }
td.number { text-align: right; font-variant-numeric: tabular-nums; }
tr[aria-selected="true"] td { background: var(--vn-selection, #dbe9fb); }
td.editing { padding: 0; }
td.editing input:not([type="checkbox"]), td.editing select { font: inherit; width: 100%; box-sizing: border-box; padding: 2px 6px;
  border: 1px solid var(--vn-accent, #0b63ce); border-radius: 0; background: var(--vn-input, #fff); color: inherit; }
td.editing [aria-invalid="true"] { border-color: var(--vn-error, #c4161c); }
td[aria-readonly="true"] { color: var(--vn-readonly, inherit); }
`;
  }

  /** The objects shown, one per row. */
  get rows(): readonly EObject[] {
    return this.#rows;
  }

  set rows(rows: readonly EObject[]) {
    this.#rows = [...rows];
    // Setting the same rows again, as vn-app does when the selection changes, keeps the edit.
    if (this.#editing !== null && this.#rows[this.#editing.row] !== this.#editing.object) {
      this.#editing = null;
    }
    this.#row = Math.min(this.#row, Math.max(0, rows.length - 1));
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
      this.#editing = null;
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

  protected render(): void {
    const model = this.model;
    const type = this.#rowType();
    if (model === null || type === null) {
      this.replace(el("div", { class: "empty" }, this.#caption === "" ? "Nothing to show" : `No ${this.#caption}`));
      return;
    }
    const columns = model.columns.columnsOf(type);
    this.#column = Math.min(this.#column, Math.max(0, columns.length - 1));
    const table = el("table", { role: "grid", "aria-label": this.#caption === "" ? model.presentation.pluralOf(type) : this.#caption });
    if (this.#caption !== "") {
      table.append(el("caption", {}, this.#caption));
    }
    const head = el("tr", { role: "row" });
    columns.forEach((column) => {
      const th = el("th", { role: "columnheader", scope: "col" }, columnHeader(column, type, model.presentation));
      shape(th, column);
      head.append(th);
    });
    if (columns.every((column) => column.width !== undefined)) {
      // Filling the page would make the columns wider than they say.
      table.style.width = "auto";
    }
    table.append(el("thead", {}, head));
    const body = el("tbody");
    this.#rows.forEach((row, r) => {
      const selected = this.selection.includes(row);
      const severity = model.problems.severityOf(row);
      const tr = el("tr", { role: "row", "aria-selected": String(selected), "data-row": r });
      columns.forEach((column, c) => {
        const focusable = r === this.#row && c === this.#column;
        const td = el("td", { role: "gridcell", tabindex: focusable ? 0 : -1, "data-column": c });
        shape(td, column);
        const editing = this.#editing;
        if (editing !== null && editing.row === r && editing.column === c) {
          td.classList.add("editing");
          td.append(this.#editor(editing));
          tr.append(td);
          return;
        }
        const reason = Column.isLabel(column) ? null : this.#whyReadOnly(column, row);
        if (reason !== null) {
          td.setAttribute("aria-readonly", "true");
          if (reason !== "") {
            td.title = reason;
          }
        }
        if (Column.isLabel(column)) {
          td.draggable = true;
          td.addEventListener("dragstart", (event) => startDrag(event, model, this.selection.includes(row) ? this.selection : [row]));
          td.addEventListener("dragend", () => endDrag());
          td.append(objectLabel(model, row));
          if (severity !== null) {
            td.append(" ", el("span", { class: `severity-${severity}`, title: severityText(severity) }, severity === "error" ? "✖" : "⚠"));
          }
        } else {
          const text = cellText(column, row, model.presentation);
          td.textContent = text;
          if (column.alignment === undefined && text !== "" && /^-?[\d.,]+$/.test(text)) {
            td.classList.add("number");
          }
        }
        td.addEventListener("click", () => {
          this.#row = r;
          this.#column = c;
          this.select([row]);
        });
        td.addEventListener("dblclick", () => this.edit(r, c));
        td.addEventListener("keydown", (event) => this.#key(event, r, c, columns.length));
        tr.append(td);
      });
      body.append(tr);
    });
    table.append(body);
    const hadFocus = this.root.activeElement !== null;
    this.#rendering = true;
    try {
      this.replace(table);
    } finally {
      this.#rendering = false;
    }
    if (this.#editing !== null) {
      const editor = this.root.querySelector<HTMLElement>("td.editing input, td.editing select");
      editor?.focus();
      if (editor instanceof HTMLInputElement && editor.type === "text") {
        editor.setSelectionRange(editor.value.length, editor.value.length);
      }
    } else if (hadFocus) {
      this.#focusCell();
    }
  }

  /** The cell being edited, as its row and column, or null. */
  get editing(): { row: number; column: number } | null {
    return this.#editing === null ? null : { row: this.#editing.row, column: this.#editing.column };
  }

  /**
   * Starts editing a cell, if it can be edited. Returns whether it started; if not, the status line says why.
   */
  edit(row: number, column: number): boolean {
    const model = this.model;
    const type = this.#rowType();
    const object = this.#rows[row];
    if (model === null || type === null || object === undefined) {
      return false;
    }
    const columns = model.columns.columnsOf(type);
    const col = columns[column];
    if (col === undefined || Column.isLabel(col)) {
      return false;
    }
    const reason = this.#whyReadOnly(col, object);
    if (reason !== null) {
      if (reason !== "") {
        this.status(reason);
      }
      return false;
    }
    const field = model.cell(col, object)!;
    this.#row = row;
    this.#column = column;
    if (!(this.selection.length === 1 && this.selection[0] === object)) {
      this.select([object]);
    }
    this.#editing = { object, row, column, field, draft: textOf(field), error: null };
    this.render();
    return true;
  }

  /** Why a cell can't be edited, "" if it shows no single value to edit, or null if it can be edited. */
  #whyReadOnly(column: Column, row: EObject): string | null {
    const model = this.model!;
    const field = model.cell(column, row);
    if (field === null) {
      return "";
    }
    const label = field.label;
    const reason = field.readOnlyReason;
    if (reason !== null) {
      return `${label} can't be edited: ${reason}`;
    }
    if (field.feature!.many) {
      return `${label} has several values: edit them in the form`;
    }
    return null;
  }

  /** The value editor in an edited cell: a check box, a list of choices, or a text field. */
  #editor(editing: Editing): HTMLElement {
    const field = editing.field;
    const feature = field.feature!;
    const presentation = this.model!.presentation;
    const id = `${this.#id}-editor`;
    const label = field.label;
    const type = feature.eType;
    if (feature instanceof EAttribute && type !== null && /^(boolean|java\.lang\.Boolean)$/.test(type.instanceClassName ?? "")
      && field.widget !== "text") {
      const box = el("input", { id, type: "checkbox", "aria-label": label });
      box.checked = field.value === true;
      box.addEventListener("change", () => this.#commit(() => field.setValue(box.checked), null));
      box.addEventListener("keydown", (event) => this.#editorKey(event, () => field.setValue(box.checked)));
      return box;
    }
    if (type instanceof EEnum || (feature instanceof EReference && type instanceof EClass)) {
      const choices = field.choices;
      const select = el("select", { id, "aria-label": label });
      choices.forEach((choice, i) => {
        const text = choice === null ? "" : presentation.text(choice) ?? "";
        const option = el("option", { value: String(i) }, text);
        option.selected = choice === field.value || (choice === null && (field.value === null || field.value === undefined));
        select.append(option);
      });
      const apply = () => field.setValue(choices[Number(select.value)]);
      select.addEventListener("change", () => this.#commit(apply, null));
      select.addEventListener("keydown", (event) => this.#editorKey(event, apply));
      return select;
    }
    const input = el("input", {
      id,
      type: presentation.isPassword(feature) ? "password" : "text",
      autocomplete: presentation.isPassword(feature) ? "off" : null,
      "aria-label": label,
    });
    input.value = editing.draft;
    input.addEventListener("input", () => {
      editing.draft = input.value;
    });
    const apply = () => {
      if (input.value !== textOf(field)) {
        field.setText(input.value);
      }
    };
    input.addEventListener("keydown", (event) => this.#editorKey(event, apply));
    input.addEventListener("blur", () => {
      if (!this.#rendering && this.#editing === editing && editing.error === null) {
        this.#commit(apply, null);
      }
    });
    if (editing.error !== null) {
      const messageId = `${id}-message`;
      input.setAttribute("aria-invalid", "true");
      input.setAttribute("aria-describedby", messageId);
      input.title = editing.error;
      const wrapper = el("div", {}, input, el("div", { id: messageId, class: "message severity-error", hidden: "" }, editing.error));
      return wrapper;
    }
    return input;
  }

  #editorKey(event: KeyboardEvent, apply: () => void): void {
    if (event.key === "Escape") {
      event.preventDefault();
      event.stopPropagation();
      this.#stop();
    } else if (event.key === "Enter") {
      event.preventDefault();
      event.stopPropagation();
      this.#commit(apply, null);
    } else if (event.key === "Tab") {
      event.preventDefault();
      event.stopPropagation();
      this.#commit(apply, event.shiftKey ? -1 : 1);
    }
  }

  /**
   * Applies the edited value. An error keeps the cell editing with the error shown; otherwise editing stops and the
   * focus stays on the cell, or moves to the next or previous cell for Tab.
   */
  #commit(apply: () => void, move: -1 | 1 | null): void {
    const editing = this.#editing;
    if (editing === null) {
      return;
    }
    editing.field.clearError();
    apply();
    const error = editing.field.error;
    if (error !== null) {
      editing.error = error;
      this.status(`${editing.field.label}: ${error}`);
      this.render();
      return;
    }
    this.#editing = null;
    if (move !== null) {
      const columns = this.model === null || this.#rowType() === null ? 0 : this.model.columns.columnsOf(this.#rowType()!).length;
      this.#column = Math.min(Math.max(0, this.#column + move), Math.max(0, columns - 1));
    }
    this.render();
    this.#focusCell();
  }

  /** Stops editing without changing the value. */
  #stop(): void {
    this.#editing = null;
    this.render();
    this.#focusCell();
  }

  #focusCell(): void {
    this.root.querySelector<HTMLElement>(`tr[data-row="${this.#row}"] td[data-column="${this.#column}"]`)?.focus();
  }

  #key(event: KeyboardEvent, r: number, c: number, columns: number): void {
    const row = moveIndex(event.key, r, this.#rows.length);
    const column = moveIndex(event.key, c, columns, "ArrowLeft", "ArrowRight");
    if (event.key === "ArrowUp" || event.key === "ArrowDown") {
      this.#row = row!;
    } else if (event.key === "ArrowLeft" || event.key === "ArrowRight") {
      this.#column = column!;
    } else if (event.key === "Home" || event.key === "End") {
      if (event.ctrlKey) {
        this.#row = row!;
      } else {
        this.#column = column!;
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

/** Gives a header or cell its column's width and alignment, cutting off what doesn't fit. */
function shape(cell: HTMLElement, column: Column): void {
  if (column.alignment !== undefined) {
    cell.style.textAlign = column.alignment;
  }
  if (column.width !== undefined) {
    const width = `${column.width}px`;
    Object.assign(cell.style, { boxSizing: "border-box", width, minWidth: width, maxWidth: width, overflow: "hidden", textOverflow: "ellipsis" });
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

/** A field's value as text to edit: its text, but a password's own value. */
function textOf(field: Field): string {
  const feature = field.feature;
  if (feature !== null && field.form.presentation.isPassword(feature)) {
    return String(field.value ?? "");
  }
  return field.text;
}
