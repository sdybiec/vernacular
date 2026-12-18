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
 * pattern: arrow keys move between cells, Enter or Space selects a row.
 */

import type { EClass, EObject } from "@emf-sapwood/core";

import { cellText, columnHeader, Column } from "../columns.ts";
import { el, moveIndex, objectLabel, severityText, VernacularElement } from "./base.ts";

export class TableElement extends VernacularElement {
  #rows: readonly EObject[] = [];
  #caption = "";
  #row = 0;
  #column = 0;

  protected css(): string {
    return `
table { border-collapse: collapse; width: 100%; }
caption { text-align: left; font-weight: 600; padding: 4px 6px; }
th, td { text-align: left; padding: 3px 8px; border-bottom: 1px solid var(--vn-border, #e5e5ea); white-space: nowrap; }
th { font-weight: 600; background: var(--vn-header, #f5f5f7); position: sticky; top: 0; }
td.number { text-align: right; font-variant-numeric: tabular-nums; }
tr[aria-selected="true"] td { background: var(--vn-selection, #dbe9fb); }
`;
  }

  /** The objects shown, one per row. */
  get rows(): readonly EObject[] {
    return this.#rows;
  }

  set rows(rows: readonly EObject[]) {
    this.#rows = [...rows];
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
    const table = el("table", { role: "grid", "aria-label": this.#caption === "" ? model.presentation.pluralOf(type) : this.#caption });
    if (this.#caption !== "") {
      table.append(el("caption", {}, this.#caption));
    }
    const head = el("tr", { role: "row" });
    columns.forEach((column) => head.append(el("th", { role: "columnheader", scope: "col" }, columnHeader(column, type, model.presentation))));
    table.append(el("thead", {}, head));
    const body = el("tbody");
    this.#rows.forEach((row, r) => {
      const selected = this.selection.includes(row);
      const severity = model.problems.severityOf(row);
      const tr = el("tr", { role: "row", "aria-selected": String(selected), "data-row": r });
      columns.forEach((column, c) => {
        const focusable = r === this.#row && c === this.#column;
        const td = el("td", { role: "gridcell", tabindex: focusable ? 0 : -1, "data-column": c });
        if (Column.isLabel(column)) {
          td.append(objectLabel(model, row));
          if (severity !== null) {
            td.append(" ", el("span", { class: `severity-${severity}`, title: severityText(severity) }, severity === "error" ? "✖" : "⚠"));
          }
        } else {
          const text = cellText(column, row, model.presentation);
          td.textContent = text;
          if (text !== "" && /^-?[\d.,]+$/.test(text)) {
            td.classList.add("number");
          }
        }
        td.addEventListener("click", () => {
          this.#row = r;
          this.#column = c;
          this.select([row]);
        });
        td.addEventListener("keydown", (event) => this.#key(event, r, c, columns.length));
        tr.append(td);
      });
      body.append(tr);
    });
    table.append(body);
    const hadFocus = this.root.activeElement !== null;
    this.replace(table);
    if (hadFocus) {
      this.#focusCell();
    }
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
    } else if (event.key === "Enter" || event.key === " ") {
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
