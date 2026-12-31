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
 * `<vn-find>`: finds objects by text in their labels and values, or by a condition, in the document
 * or only in the selected object, as the desktop's Find dialog and view do. The matches are a WAI-ARIA
 * grid; choosing one selects its object, so the navigator reveals it. The search runs again as the
 * model changes.
 */

import type { EObject } from "@emf-sapwood/core";

import { FindQuery, type FindResult } from "../find.ts";
import type { DocumentChange, VernacularDocument } from "../document.ts";
import { runAtOnce, runInSlices } from "../slices.ts";
import { el, moveIndex, objectLabel, VernacularElement } from "./base.ts";
import { LONG_LIST, RowWindow } from "./rows.ts";
import { msg } from "../texts.ts";

/** What to find by: text in labels and values, or a condition. */
export type FindKind = "text" | "condition";

interface Search {
  readonly document: VernacularDocument;
  readonly query: FindQuery;
  readonly scope: EObject;
}

export class FindElement extends VernacularElement {
  readonly #input: HTMLInputElement;
  readonly #byText: HTMLInputElement;
  readonly #byCondition: HTMLInputElement;
  readonly #inSelection: HTMLInputElement;
  readonly #inSelectionLabel: HTMLElement;
  readonly #button: HTMLButtonElement;
  readonly #status: HTMLElement;
  readonly #results: HTMLElement;
  #search: Search | null = null;
  #message: string | null = null;
  #result: FindResult | null = null;
  #focused = 0;
  /** Counts the searches, so that one overtaken by another shows nothing. */
  #run = 0;
  /** Whether the search is to be over when {@link render} returns, as when the user asks for it. */
  #atOnce = false;
  readonly #window = new RowWindow(this);

  constructor() {
    super();
    this.#input = el("input", { type: "search", id: "vn-find-text", autocomplete: "off" });
    this.#byText = el("input", { type: "radio", name: "kind", value: "text", id: "vn-find-by-text", checked: true });
    this.#byCondition = el("input", { type: "radio", name: "kind", value: "condition", id: "vn-find-by-condition" });
    this.#inSelection = el("input", { type: "checkbox", id: "vn-find-in-selection" });
    const { labels } = this;
    this.#inSelectionLabel = el("label", { for: "vn-find-in-selection" });
    this.#button = labels.text(el("button", { type: "submit" }), "find.find");
    const form = labels.attribute(el("form", { role: "search" },
      labels.text(el("label", { for: "vn-find-text" }), "find.findLabel"), this.#input, this.#button,
      labels.attribute(el("div", { class: "options", role: "radiogroup" },
        el("span", {}, this.#byText, labels.text(el("label", { for: "vn-find-by-text" }), "find.textInLabelsAndValues")),
        el("span", {}, this.#byCondition, labels.text(el("label", { for: "vn-find-by-condition" }), "find.byCondition"))),
        "aria-label", "find.findBy"),
      el("div", { class: "options" }, el("span", {}, this.#inSelection, this.#inSelectionLabel))), "aria-label", "find.find");
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      this.#find();
    });
    this.#status = el("div", { role: "status", class: "summary", "aria-live": "polite" });
    this.#results = el("div", { class: "results" });
    this.root.append(form, this.#status, this.#results);
  }

  protected css(): string {
    return `
form { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 8px; padding: 6px 8px;
  border-bottom: 1px solid var(--_border-soft); }
form input[type="search"] { font: inherit; flex: 1 1 200px; min-width: 120px; padding: 2px 6px; }
form button { font: inherit; }
.options { display: flex; flex-wrap: wrap; gap: 4px 12px; flex-basis: 100%; }
.options span { display: inline-flex; align-items: center; gap: 4px; min-height: 24px; }
.options input { width: 16px; height: 16px; margin: 4px; }
.options input:disabled + label { color: var(--_muted); }
.summary { padding: 4px 8px; font-weight: 600; }
.summary:empty { display: none; }
table { border-collapse: collapse; width: 100%; }
th, td { text-align: left; padding: 3px 8px; border-bottom: 1px solid var(--_border-soft); }
th { font-weight: 600; background: var(--_header); }
tr { cursor: default; }
table[aria-rowcount] td { white-space: nowrap; }
tr.space td { padding: 0; border: 0; }
`;
  }

  /** What the last search found, or null. */
  get result(): FindResult | null {
    return this.#result;
  }

  /** Moves focus to the text to find, selecting it, as Edit > Find does. */
  focusInput(): void {
    this.#input.focus();
    this.#input.select();
  }

  /**
   * Finds objects, as the form does: by text or by a condition, in the whole document or only in the
   * selected object. The search runs again whenever the model changes.
   */
  find(text: string, kind: FindKind = "text", inSelection = false): FindResult | null {
    this.#input.value = text;
    this.#byText.checked = kind === "text";
    this.#byCondition.checked = kind === "condition";
    this.#inSelection.checked = inSelection && this.selection.length > 0;
    return this.#find();
  }

  /** Forgets the search and its matches. */
  clear(): void {
    this.#search = null;
    this.#result = null;
    this.#message = null;
    this.render();
  }

  #find(): FindResult | null {
    const model = this.model;
    if (model === null) {
      return null;
    }
    let query: FindQuery;
    try {
      query = this.#byCondition.checked ? FindQuery.condition(this.#input.value) : FindQuery.text(this.#input.value);
    } catch (e) {
      this.#search = null;
      this.#result = null;
      this.#message = e instanceof Error ? e.message : String(e);
      this.render();
      return null;
    }
    const scope = this.#inSelection.checked && this.selection.length > 0 ? this.selection[0] : model.root;
    this.#search = { document: model, query, scope };
    this.#message = null;
    this.#focused = 0;
    this.#atOnce = true;
    try {
      this.render();
    } finally {
      this.#atOnce = false;
    }
    return this.#result;
  }

  protected selectionChanged(): void {
    this.#showScope();
    this.#markSelected();
  }

  /** Searches again when the model changes, a slice at a time, so that typing isn't held up; anything else only draws again. */
  protected changed(change: DocumentChange): void {
    if (this.#result !== null && (change === "problems" || change === "dirty" || change === "saved" || change === "states")) {
      this.#show(this.#result);
    } else {
      super.changed(change);
    }
  }

  protected render(): void {
    this.#run++;
    const model = this.model;
    this.#showScope();
    const usable = model !== null;
    for (const control of [this.#input, this.#byText, this.#byCondition, this.#button]) {
      control.disabled = !usable;
    }
    const search = this.#search;
    if (model === null || search === null || search.document !== model) {
      this.#search = model === null || search?.document !== model ? null : search;
      this.#result = null;
      this.#status.textContent = model === null ? msg("find.noDocument") : this.#message ?? "";
      this.#results.replaceChildren();
      return;
    }
    if (search.scope !== model.root && !within(search.scope, model.root)) {
      this.#result = null;
      this.#status.textContent = msg("find.scopeGone");
      this.#results.replaceChildren();
      return;
    }
    const work = model.finder.search(search.scope, search.query, model.presentation);
    if (this.#atOnce) {
      this.#show(runAtOnce(work));
    } else {
      const run = this.#run;
      runInSlices(work, (result) => this.#show(result), () => run !== this.#run);
    }
  }

  /** Shows what a search found. */
  #show(result: FindResult): void {
    const model = this.model!;
    const { scope } = result;
    this.#result = result;
    this.#status.textContent = result.problem
      ?? (scope === model.root ? result.describe() : msg("find.resultIn", result.describe(), model.presentation.labelText(scope)));
    const matches = result.matches;
    if (matches.length === 0) {
      this.#results.replaceChildren();
      return;
    }
    this.#focused = Math.min(this.#focused, matches.length - 1);
    const long = matches.length > LONG_LIST;
    const table = el("table", { role: "grid", "aria-label": msg("find.matches"), "aria-rowcount": long ? matches.length + 1 : null },
      el("thead", {}, el("tr", { role: "row", "aria-rowindex": long ? 1 : null },
        el("th", { role: "columnheader", scope: "col" }, msg("find.object")),
        el("th", { role: "columnheader", scope: "col" }, msg("find.matched")),
        el("th", { role: "columnheader", scope: "col" }, msg("find.in")))));
    const body = el("tbody");
    this.#window.fill(body, matches.length, (i) => {
      const match = matches[i];
      const container = match.object.eContainer();
      const object = el("td", { role: "gridcell", tabindex: i === this.#focused ? 0 : -1, "data-index": i },
        objectLabel(model, match.object));
      const row = el("tr", { role: "row", "aria-selected": String(this.selection.includes(match.object)),
        "aria-rowindex": long ? i + 2 : null },
        object,
        el("td", { role: "gridcell" }, match.where),
        el("td", { role: "gridcell" }, container === null ? "" : objectLabel(model, container)));
      row.addEventListener("click", () => this.#choose(i, match.object));
      row.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, matches.length);
        if (to !== null) {
          event.preventDefault();
          this.#focused = to;
          this.#show(result);
          this.#results.querySelector<HTMLElement>(`[data-index="${to}"]`)?.focus();
        } else if (event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          this.#choose(i, match.object);
        }
      });
      return row;
    }, () => [this.#focused]);
    table.append(body);
    this.#results.replaceChildren(table);
    this.#window.settle();
  }

  #choose(index: number, object: EObject): void {
    this.#focused = index;
    this.select([object]);
  }

  /** Names the selected object in the "Only in" choice, which needs a selection. */
  #showScope(): void {
    const model = this.model;
    const selected = model === null ? undefined : this.selection[0];
    this.#inSelection.disabled = selected === undefined;
    if (selected === undefined) {
      this.#inSelection.checked = false;
    }
    this.#inSelectionLabel.textContent = selected === undefined || model === null
      ? msg("find.onlyInTheSelectedObject")
      : msg("find.onlyIn", model.presentation.labelText(selected));
  }

  #markSelected(): void {
    const result = this.#result;
    if (result === null) {
      return;
    }
    this.#results.querySelectorAll<HTMLElement>("[data-index]").forEach((cell) => {
      const match = result.matches[Number(cell.dataset.index)];
      cell.closest("tr")!.setAttribute("aria-selected", String(this.selection.includes(match?.object)));
    });
  }
}

function within(object: EObject, root: EObject): boolean {
  for (let at: EObject | null = object.eContainer(); at !== null; at = at.eContainer()) {
    if (at === root) {
      return true;
    }
  }
  return false;
}
