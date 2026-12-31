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
 * The cells that tables and tree-tables share: an object's label or value under a column, and editing one in place with
 * the value editor the form uses. Enter or Tab commits the edit as one undoable command, and Escape cancels it.
 */

import { EAttribute, EClass, EEnum, EReference, type EObject } from "@emf-sapwood/core";

import { cellText, cellValue, columnHeader, Column, UNKNOWN, YES } from "../columns.ts";
import type { VernacularDocument } from "../document.ts";
import { isYesOrNo } from "../known.ts";
import type { Field } from "../layouts.ts";
import { SortOrder } from "../sorting.ts";
import { ChoiceSearch } from "../choice-search.ts";
import { el, moveIndex, objectLabel, severityText } from "./base.ts";
import { CHOICE_STYLE, choiceField } from "./choice-field.ts";
import { checkBox } from "./fields.ts";
import { msg } from "../texts.ts";

let nextId = 1;

/** The CSS of cells, for an element that shows them in a table. */
export const CELL_STYLE = `
table { border-collapse: collapse; width: 100%; }
th, td { text-align: left; padding: 3px 8px; border-bottom: 1px solid var(--_border-soft); white-space: nowrap; }
th { font-weight: 600; background: var(--_header); position: sticky; top: 0; cursor: pointer; user-select: none; }
th[aria-sort]::after { margin-left: 6px; font-size: 0.75em; }
th[aria-sort="ascending"]::after { content: "▲"; content: "▲" / ""; }
th[aria-sort="descending"]::after { content: "▼"; content: "▼" / ""; }
tr.space td { padding: 0; border: 0; }
td.number { text-align: right; font-variant-numeric: tabular-nums; }
tr[aria-selected="true"] td { background: var(--_selection); }
td.editing { padding: 0; }
td.editing input:not([type="checkbox"]), td.editing select { font: inherit; width: 100%; box-sizing: border-box; padding: 2px 6px;
  border: 1px solid var(--_accent); border-radius: 0; background: var(--_input); color: inherit; }
td.editing [aria-invalid="true"] { border-color: var(--_error); }
td[aria-readonly="true"] { color: var(--vn-readonly, inherit); }
${CHOICE_STYLE}`;

/** What cells need of the element that shows them. */
export interface CellHost {
  readonly model: VernacularDocument | null;
  readonly root: ShadowRoot;
  /** The columns shown now, left to right. */
  columns(): readonly Column[];
  /** The class whose columns are shown, for which the sort order is kept; null if there is none. */
  columnsClass(): EClass | null;
  /** Makes an object's row the current one, and selects the object if it isn't all that is selected. */
  choose(object: EObject): void;
  /** Shows a message in the status line. */
  status(message: string): void;
  render(): void;
  /** Moves the focus to the current row's cell in the current {@link Cells.column}, or its header for {@link Cells.onHeader}. */
  focusCell(): void;
}

/** The cell being edited: its object and column, its field, the text typed so far, and the error the last commit gave. */
interface Editing {
  readonly object: EObject;
  readonly column: number;
  readonly field: Field;
  draft: string;
  error: string | null;
  /** Sets the field to what its text field holds; none for a check box or a choice, which set it at once. */
  apply?: () => void;
}

/** The cells of one element. */
export class Cells {
  /** The column that has the focus. */
  column = 0;
  /** Whether the focus is on the column's header rather than on a row. */
  onHeader = false;
  readonly #host: CellHost;
  #editing: Editing | null = null;
  /** Each class's order, as an element can show one list after another. */
  readonly #orders = new Map<EClass, SortOrder>();
  /** Whether the element is being drawn again, when an editor losing the focus as it is removed doesn't commit. */
  #drawing = false;
  readonly #id = `vn-cells-${nextId++}`;

  constructor(host: CellHost) {
    this.#host = host;
  }

  /** The object and column of the cell being edited, or null. */
  get editing(): { readonly object: EObject; readonly column: number } | null {
    return this.#editing;
  }

  /** The order of the rows shown now. */
  get order(): SortOrder {
    const type = this.#host.columnsClass();
    if (type === null) {
      return new SortOrder();
    }
    let order = this.#orders.get(type);
    if (order === undefined) {
      this.#orders.set(type, (order = new SortOrder()));
    }
    return order;
  }

  /** Sorts by a column, or reverses it, once what is being typed is committed; not if that is refused. */
  sortBy(c: number): void {
    const column = this.#host.columns()[c];
    if (column === undefined) {
      return;
    }
    if (this.#editing?.apply !== undefined) {
      this.#commit(this.#editing.apply, null);
      if (this.#editing !== null) {
        return;
      }
    }
    this.#editing = null;
    this.column = c;
    this.onHeader = true;
    this.order.sortBy(column.id);
    this.#host.render();
    this.#host.focusCell();
  }

  /** Moves the focus to the current column's header. */
  focusHeader(): void {
    this.#host.root.querySelector<HTMLElement>(`th[data-column="${this.column}"]`)?.focus();
  }

  /** Forgets the edit, without drawing anything. */
  cancel(): void {
    this.#editing = null;
  }

  /** Runs what replaces the element's content, during which an editor that is removed commits nothing. */
  whileDrawing(draw: () => void): void {
    this.#drawing = true;
    try {
      draw();
    } finally {
      this.#drawing = false;
    }
  }

  /** Moves the focus into the editor, with the cursor after the text. */
  focusEditor(): void {
    const editor = this.#host.root.querySelector<HTMLElement>("td.editing input, td.editing select");
    editor?.focus();
    if (editor instanceof HTMLInputElement && editor.type === "text") {
      editor.setSelectionRange(editor.value.length, editor.value.length);
    }
  }

  /** The header row of `columns`; `rowType` is null in a tree-table, whose first column holds the tree. */
  header(columns: readonly Column[], rowType: EClass | null): HTMLElement {
    const head = el("tr", { role: "row" });
    const [top] = this.order.keys;
    columns.forEach((column, c) => {
      const th = el("th", {
        role: "columnheader",
        scope: "col",
        "data-column": c,
        tabindex: this.onHeader && c === this.column ? 0 : -1,
        "aria-sort": top?.column === column.id ? (top.ascending ? "ascending" : "descending") : null,
      }, columnHeader(column, rowType, this.#host.model!.presentation));
      th.addEventListener("mousedown", (event) => {
        if (this.#editing !== null) {
          event.preventDefault(); // the editor keeps the focus until the click, which commits it
        }
      });
      th.addEventListener("click", () => this.sortBy(c));
      th.addEventListener("keydown", (event) => this.#headerKey(event, c, columns.length));
      shape(th, column, rowType === null && c === 0);
      head.append(th);
    });
    return el("thead", {}, head);
  }

  /** On a header, Enter or Space sorts, Left, Right, Home and End move between headers, and Down goes back to the rows. */
  #headerKey(event: KeyboardEvent, c: number, count: number): void {
    const to = moveIndex(event.key, c, count, "ArrowLeft", "ArrowRight");
    if (event.key === "Enter" || event.key === " ") {
      this.sortBy(c);
    } else if (event.key === "ArrowDown") {
      this.onHeader = false;
      this.#host.render();
      this.#host.focusCell();
    } else if (to !== null) {
      this.column = to;
      this.#host.render();
      this.#host.focusCell();
    } else {
      return;
    }
    event.preventDefault();
  }

  /** An object's cell under a column, showing its editor while it is edited. A tree's cell stays left-aligned. */
  cell(column: Column, c: number, object: EObject, focused: boolean, tree = false): HTMLElement {
    const model = this.#host.model!;
    const td = el("td", { role: "gridcell", tabindex: focused && !this.onHeader ? 0 : -1, "data-column": c });
    shape(td, column, tree);
    const editing = this.#editing;
    if (editing !== null && editing.object === object && editing.column === c) {
      td.classList.add("editing");
      td.removeAttribute("tabindex"); // the editor has the focus, not the cell around it
      td.append(this.#editor(editing));
      return td;
    }
    if (Column.isLabel(column)) {
      td.append(objectLabel(model, object));
      const severity = model.problems.severityOf(object);
      if (severity !== null) {
        td.append(" ", el("span", { class: `severity-${severity}`, title: severityText(severity) }, severity === "error" ? "✖" : "⚠"));
      }
      return td;
    }
    const reason = this.#whyReadOnly(column, object);
    if (reason !== null) {
      td.setAttribute("aria-readonly", "true");
      if (reason !== "") {
        td.title = reason;
      }
    }
    const text = cellText(column, object, model.presentation);
    const spoken = spokenMark(cellValue(column, object), text);
    if (spoken === null) {
      td.textContent = text;
    } else {
      td.append(el("span", { role: "img", "aria-label": spoken }, text));
    }
    if (!tree && column.alignment === undefined && text !== "" && /^-?[\d.,]+$/.test(text)) {
      td.classList.add("number");
    }
    return td;
  }

  /** Starts editing a cell, if it can be edited. Returns whether it started; if not, the status line says why. */
  edit(object: EObject, c: number): boolean {
    const model = this.#host.model;
    const column = this.#host.columns()[c];
    if (model === null || column === undefined || Column.isLabel(column)) {
      return false;
    }
    const reason = this.#whyReadOnly(column, object);
    if (reason !== null) {
      if (reason !== "") {
        this.#host.status(reason);
      }
      return false;
    }
    const field = model.cell(column, object)!;
    this.column = c;
    this.onHeader = false;
    this.#host.choose(object);
    this.#editing = { object, column: c, field, draft: field.typedText(field.value), error: null };
    this.#host.render();
    return true;
  }

  /** Why a cell can't be edited, "" if it shows no single value to edit, or null if it can be edited. */
  #whyReadOnly(column: Column, row: EObject): string | null {
    const model = this.#host.model!;
    const field = model.cell(column, row);
    if (field === null) {
      return "";
    }
    const label = field.label;
    const reason = field.readOnlyReason;
    if (reason !== null) {
      return msg("cells.cantBeEdited", label, reason);
    }
    if (field.feature!.many) {
      return msg("cells.hasSeveralValues", label);
    }
    return null;
  }

  /** The value editor in an edited cell: a check box, a list of choices or a field that finds one of many, or a text field. */
  #editor(editing: Editing): HTMLElement {
    const field = editing.field;
    const feature = field.feature!;
    const presentation = this.#host.model!.presentation;
    const id = `${this.#id}-editor`;
    const label = field.label;
    const type = feature.eType;
    if (isYesOrNo(feature) && field.widget !== "text") {
      const box = checkBox(field, { id, "aria-label": label }, () => this.#commit(() => undefined, null));
      box.addEventListener("keydown", (event) => this.#editorKey(event, () => undefined));
      return box;
    }
    if (type instanceof EEnum || (feature instanceof EReference && type instanceof EClass)) {
      const choices = field.choices;
      if (ChoiceSearch.isLong(choices)) {
        const commit = () => {
          if (!this.#drawing && this.#editing === editing && editing.error === null) {
            this.#commit(apply, null);
          }
        };
        const choice = choiceField({
          id,
          attributes: { "aria-label": label },
          text: field.text,
          typed: editing.draft,
          choices: () => field.choices,
          textOf: (each) => presentation.text(each) ?? "",
          pick: (each) => this.#commit(() => field.setValue(each), null),
          typing: (text) => {
            editing.draft = text;
          },
          left: commit,
        });
        const apply = () => {
          const typed = choice.typed();
          if (typed !== null) {
            field.setValue(typed.value);
          }
        };
        editing.apply = apply;
        choice.input.addEventListener("keydown", (event) => this.#editorKey(event, apply));
        return choice.element;
      }
      const select = el("select", { id, "aria-label": label });
      if (field.value == null && !choices.includes(null)) {
        choices.unshift(null); // or the list would show its first choice, which nobody has made
      }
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
      type: presentation.isPassword(feature) ? "password" : field.isDay ? "date" : "text",
      autocomplete: presentation.isPassword(feature) ? "off" : null,
      "aria-label": label,
    });
    input.value = editing.draft;
    input.addEventListener("input", () => {
      editing.draft = input.value;
    });
    const apply = () => {
      if (!input.validity.badInput && input.value !== field.typedText(field.value)) {
        field.setText(input.value);
      }
    };
    editing.apply = apply;
    input.addEventListener("keydown", (event) => this.#editorKey(event, apply));
    input.addEventListener("blur", () => {
      if (!this.#drawing && this.#editing === editing && editing.error === null) {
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
      this.#host.status(`${editing.field.label}: ${error}`);
      this.#host.render();
      return;
    }
    if (move !== null) {
      this.column = Math.min(Math.max(0, this.column + move), Math.max(0, this.#host.columns().length - 1));
    }
    this.#stop();
  }

  /** Stops editing, and moves the focus from the editor to the cell. */
  #stop(): void {
    this.#editing = null;
    this.#host.render();
    this.#host.focusCell();
  }
}

/** Makes a table as wide as its columns say, if they all do: filling the page would make them wider. */
export function fit(table: HTMLElement, columns: readonly Column[]): void {
  if (columns.every((column) => column.width !== undefined)) {
    table.style.width = "auto";
  }
}

/** What assistive technology is told for a cell that shows a check mark, nothing or a dash for yes, no or unknown; null for others. */
function spokenMark(value: unknown, text: string): string | null {
  if (typeof value === "boolean" && text === (value ? YES : "")) {
    return value ? msg("cells.yes") : msg("cells.no");
  }
  return text === UNKNOWN && (value === null || value === undefined) ? msg("cells.unknown") : null;
}

/** Whether a column's cells show a check mark or nothing: its feature is one yes or no. */
function showsMark(column: Column): boolean {
  return column.computed === null && isYesOrNo(column.feature) && (column.path?.isSingleBeforeLast ?? true);
}

/** Gives a header or cell its column's width and alignment (but a tree's cell only its width), cutting off what doesn't fit. */
function shape(cell: HTMLElement, column: Column, tree: boolean): void {
  const alignment = column.alignment ?? (showsMark(column) ? "center" : undefined);
  if (alignment !== undefined && !tree) {
    cell.style.textAlign = alignment;
  }
  if (column.width !== undefined) {
    const width = `${column.width}px`;
    Object.assign(cell.style, { boxSizing: "border-box", width, minWidth: width, maxWidth: width, overflow: "hidden", textOverflow: "ellipsis" });
  }
}
