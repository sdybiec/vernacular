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
 * `<vn-tree-table>`: everything below an object as a tree with columns, following the WAI-ARIA tree grid pattern. Its
 * tree is the navigator's, with its groups, partitions, menu, dragging, and Cut, Copy and Paste; its cells are
 * `<vn-table>`'s, edited in the same way. Rows can be of different classes: a column shows each row's own feature of its
 * name, and is blank where a row has none. Choosing a header sorts the children of each node by it, as in `<vn-table>`.
 */

import type { EClass, EObject } from "@emf-sapwood/core";

import { Column } from "../columns.ts";
import type { DocumentChange } from "../document.ts";
import type { TreeNode } from "../navigator.ts";
import { nodeCell, type SortKey } from "../sorting.ts";
import { el } from "./base.ts";
import { CELL_STYLE, Cells, fit } from "./cells.ts";
import { LONG_LIST } from "./rows.ts";
import { arrangedLabel, NavigatorElement, type TreeRow } from "./navigator.ts";

export class TreeTableElement extends NavigatorElement {
  #object: EObject | null = null;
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
      columnsClass: () => element.#columnsClass(),
      choose: (object) => {
        if (!(this.selection.length === 1 && this.selection[0] === object)) {
          this.select([object]);
        }
        this.reveal(object);
      },
      status: (message) => this.status(message),
      render: () => {
        // The value may have moved its object to another partition, or among its siblings.
        if (this.selection.length === 1) {
          this.reveal(this.selection[0]);
        }
        this.render();
      },
      focusCell: () => this.focusRow(this.focusedKey),
    });
  }

  protected css(): string {
    return `${super.css()}${CELL_STYLE}
td:first-child > .tree { display: inline-flex; align-items: center; gap: 2px; vertical-align: middle; }
tr[data-drop="on"] { outline: none; }
tr[data-drop="on"] td { box-shadow: inset 0 2px 0 var(--_accent), inset 0 -2px 0 var(--_accent); }
tr[data-drop="before"] td { box-shadow: inset 0 2px 0 var(--_accent); }
tr[data-drop="after"] td { box-shadow: inset 0 -2px 0 var(--_accent); }
`;
  }

  /** The object whose contents are shown: the document's root, unless set. */
  get object(): EObject | null {
    return this.#object ?? this.model?.root ?? null;
  }

  set object(object: EObject | null) {
    this.#object = object;
    this.#cells.cancel();
    this.render();
  }

  /** What the tree-table is named after: its object's label. */
  get heading(): string {
    const object = this.object;
    return this.model === null || object === null ? "" : this.model.presentation.labelText(object);
  }

  /** Expands every node down to a level: 1 shows the nodes at the top, and 2 their children too. */
  expandToLevel(level: number): void {
    const navigator = this.model?.navigator;
    if (navigator === undefined) {
      return;
    }
    const expanded: TreeNode[] = [];
    let nodes = this.topNodes();
    for (let i = 1; i < level; i++) {
      expanded.push(...nodes);
      nodes = nodes.flatMap((node) => navigator.children(node));
    }
    this.expand(...expanded);
  }

  /** The object and column of the cell being edited, or null. */
  get editing(): { readonly object: EObject; readonly column: number } | null {
    return this.#cells.editing;
  }

  /** Starts editing an object's cell, if it can be edited. Returns whether it started; if not, the status line says why. */
  edit(object: EObject, column: number): boolean {
    return this.#cells.edit(object, column);
  }

  /** The columns each node's children are sorted by, as in `<vn-table>`. */
  get sortOrder(): readonly SortKey[] {
    return this.#cells.order.keys;
  }

  set sortOrder(keys: readonly SortKey[]) {
    this.#cells.order.keys = keys;
    this.render();
  }

  #columnsClass(): EClass | null {
    return this.model === null ? null : this.object?.eClass() ?? null;
  }

  protected arrange(nodes: readonly TreeNode[]): readonly TreeNode[] {
    const presentation = this.model!.presentation;
    return this.#cells.order.sort(nodes, this.#columns(), (column, node) => nodeCell(column, node, presentation));
  }

  #columns(): readonly Column[] {
    const object = this.object;
    return this.model === null || object === null ? [] : this.model.columns.treeColumnsOf(object.eClass());
  }

  protected tabs(): [] {
    return [];
  }

  protected topNodes(): readonly TreeNode[] {
    const object = this.object;
    return this.model === null || object === null ? [] : this.model.navigator.children({ kind: "object", object });
  }

  /** A cell being edited stops being when the model's files change, as its column may be gone, or its object is. */
  protected changed(change: DocumentChange): void {
    const editing = this.#cells.editing;
    if (editing !== null && (change === "settings" || editing.object.eResource() === null)) {
      this.#cells.cancel();
    }
    super.changed(change);
  }

  protected render(): void {
    super.render();
    if (this.#cells.editing !== null) {
      this.#cells.focusEditor();
    }
  }

  protected replace(...nodes: Node[]): void {
    this.#cells.whileDrawing(() => super.replace(...nodes));
  }

  protected drawTree(rows: readonly TreeRow[]): HTMLElement {
    const cells = this.#cells;
    const columns = this.#columns();
    cells.column = Math.min(cells.column, Math.max(0, columns.length - 1));
    // Groups and partitions show only their labels, in the label's column.
    const labelled = Math.max(0, columns.findIndex((column) => Column.isLabel(column)));
    const table = el("table", { role: "treegrid", "aria-label": this.heading });
    fit(table, columns);
    const body = el("tbody");
    const long = rows.length > LONG_LIST;
    if (long) {
      table.setAttribute("aria-rowcount", String(rows.length + 1));
    }
    this.window.fill(body, rows.length, (index) => {
      const row = rows[index];
      const { node } = row;
      const tr = el("tr", { role: "row", ...this.rowAttributes(row), "aria-rowindex": long ? index + 2 : null });
      this.wire(tr, row, index);
      columns.forEach((column, c) => {
        const focused = row.key === this.focusedKey && c === cells.column;
        const td = node.kind === "object" ? cells.cell(column, c, node.object, focused, c === 0)
          : el("td", { role: "gridcell", tabindex: focused && !cells.onHeader ? 0 : -1, "data-column": c },
            ...(c === labelled ? [arrangedLabel(node, this.model!.presentation)] : []));
        const editing = td.classList.contains("editing");
        if (c === 0) {
          td.style.paddingLeft = `${(row.level - 1) * 16 + 6}px`;
          if (!editing) {
            td.replaceChildren(el("span", { class: "tree" }, this.twisty(row), ...td.childNodes));
          }
        }
        if (editing) {
          tr.draggable = false; // so the mouse selects text in the editor
          for (const type of ["click", "dblclick", "contextmenu"]) {
            td.addEventListener(type, (event) => event.stopPropagation());
          }
        } else {
          td.addEventListener("click", () => {
            cells.column = c;
            cells.onHeader = false;
          });
          td.addEventListener("dblclick", (event) => {
            if (node.kind === "object" && !Column.isLabel(column)) {
              cells.edit(node.object, c);
              event.stopPropagation();
            }
          });
        }
        tr.append(td);
      });
      return tr;
    }, () => this.pinned(rows));
    const header = cells.header(columns, null);
    if (long) {
      header.querySelector("tr")!.setAttribute("aria-rowindex", "1");
    }
    table.append(header, body);
    return table;
  }

  protected focusRow(key: string | null): void {
    if (this.#cells.editing !== null) {
      this.#cells.focusEditor();
    } else if (this.#cells.onHeader) {
      this.#cells.focusHeader();
    } else if (key !== null) {
      this.root.querySelector<HTMLElement>(`[data-key="${CSS.escape(key)}"] > [data-column="${this.#cells.column}"]`)?.focus();
    }
  }

  protected key(event: KeyboardEvent, row: TreeRow, index: number): void {
    const cells = this.#cells;
    if (cells.editing !== null && event.composedPath()[0] instanceof Element
      && (event.composedPath()[0] as Element).closest("td.editing") !== null) {
      return; // the editor's own
    }
    const last = this.#columns().length - 1;
    const go = (column: number) => {
      event.preventDefault();
      cells.column = Math.min(Math.max(0, column), last);
      this.render();
      this.focusRow(row.key);
    };
    switch (event.key) {
      case "ArrowUp":
        if (index === 0) {
          cells.onHeader = true;
          go(cells.column);
          return;
        }
        break;
      case "ArrowRight":
        // On the tree's cell, a collapsed row expands first.
        if (cells.column > 0 || !row.expandable || this.isExpanded(row)) {
          go(cells.column + 1);
          return;
        }
        break;
      case "ArrowLeft":
        // On the tree's cell, a row collapses, or its parent gets the focus.
        if (cells.column > 0) {
          go(cells.column - 1);
          return;
        }
        break;
      case "Home":
      case "End":
        if (!event.ctrlKey) {
          go(event.key === "Home" ? 0 : last);
          return;
        }
        break;
      case "Enter":
      case "F2":
        if (row.node.kind === "object" && cells.edit(row.node.object, cells.column)) {
          event.preventDefault();
          return;
        }
        break;
    }
    super.key(event, row, index);
  }
}
