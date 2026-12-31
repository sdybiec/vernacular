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
 * `<vn-problems>`: the model's problems, errors first, as a WAI-ARIA grid. Choosing one selects its
 * object, so the navigator reveals it and the form shows it. A problem's context menu offers its quick fixes.
 */

import type { Problem, Severity } from "../validation.ts";
import { attempt, el, moveIndex, objectLabel, severityText, VernacularElement } from "./base.ts";
import { MENU_STYLE, showMenu, type MenuEntry } from "./menu.ts";
import { LONG_LIST, RowWindow } from "./rows.ts";
import { msg } from "../texts.ts";

const ORDER: Record<Severity, number> = { error: 0, warning: 1, info: 2 };

export class ProblemsElement extends VernacularElement {
  #focused = 0;
  readonly #window = new RowWindow(this);

  protected css(): string {
    return `
table { border-collapse: collapse; width: 100%; }
.summary { font-weight: 600; padding: 4px 6px; }
th, td { text-align: left; padding: 3px 8px; border-bottom: 1px solid var(--_border-soft); }
th { font-weight: 600; background: var(--_header); }
tr { cursor: default; }
table[aria-rowcount] td { white-space: nowrap; }
tr.space td { padding: 0; border: 0; }
.empty:focus { outline: none; }
${MENU_STYLE}`;
  }

  /** The problems shown, errors first. */
  get problems(): Problem[] {
    const model = this.model;
    if (model === null) {
      return [];
    }
    return [...model.problems.problems].sort((a, b) => ORDER[a.severity] - ORDER[b.severity]);
  }

  protected render(): void {
    const model = this.model;
    if (model === null) {
      this.replace(el("div", { class: "empty" }, msg("problems.noDocument")));
      return;
    }
    const problems = this.problems;
    // Showing the list again, as after a fix, keeps the focus in it.
    const focused = this.root.activeElement !== null;
    const counts = (["error", "warning", "info"] as const)
      .map((severity) => [severity, model.problems.count(severity)] as const)
      .filter(([, count]) => count > 0)
      .map(([severity, count]) => countText(severity, count));
    const summary = counts.length === 0 ? msg("problems.noProblems") : counts.join(", ");
    if (problems.length === 0) {
      const none = el("div", { class: "empty", role: "status", tabindex: -1 }, summary);
      this.replace(none);
      if (focused) {
        none.focus();
      }
      return;
    }
    this.#focused = Math.min(this.#focused, problems.length - 1);
    const long = problems.length > LONG_LIST;
    const table = el("table", { role: "grid", "aria-label": msg("problems.problems"), "aria-rowcount": long ? problems.length + 1 : null },
      el("thead", {}, el("tr", { role: "row", "aria-rowindex": long ? 1 : null },
        el("th", { role: "columnheader", scope: "col" }, msg("problems.severity")),
        el("th", { role: "columnheader", scope: "col" }, msg("problems.problem")),
        el("th", { role: "columnheader", scope: "col" }, msg("problems.object")))));
    const body = el("tbody");
    this.#window.fill(body, problems.length, (i) => {
      const problem = problems[i];
      const row = el("tr", { role: "row", "aria-selected": String(this.selection.includes(problem.object)),
        "aria-rowindex": long ? i + 2 : null },
        el("td", { role: "gridcell", class: `severity-${problem.severity}` }, severityText(problem.severity)),
        el("td", { role: "gridcell", tabindex: i === this.#focused ? 0 : -1, "data-index": i,
          "aria-haspopup": problem.fixes?.length ? "menu" : null }, problem.message),
        el("td", { role: "gridcell" }, objectLabel(model, problem.object)));
      row.addEventListener("click", () => this.#choose(i, problem));
      row.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, problems.length);
        if (to !== null) {
          event.preventDefault();
          this.#focused = to;
          this.render();
          this.#focus();
        } else if (event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          this.#choose(i, problem);
        } else if (event.key === "ContextMenu" || (event.key === "F10" && event.shiftKey)) {
          event.preventDefault();
          const box = (event.target as HTMLElement).getBoundingClientRect();
          this.#menu(box.left + 16, box.bottom, i, problem);
        }
      });
      row.addEventListener("contextmenu", (event) => {
        event.preventDefault();
        this.#menu(event.clientX, event.clientY, i, problem);
      });
      return row;
    }, () => [this.#focused]);
    table.append(body);
    this.replace(el("div", { class: "summary", role: "status" }, summary), table);
    this.#window.settle();
    if (focused) {
      this.#focus();
    }
  }

  /** Puts the focus on the current problem, or on the text that says there are none. */
  #focus(): void {
    this.root.querySelector<HTMLElement>(`[data-index="${this.#focused}"], .empty`)?.focus();
  }

  /** Chooses a problem and offers its fixes, or says that it has none. */
  #menu(x: number, y: number, index: number, problem: Problem): void {
    this.#choose(index, problem);
    const model = this.model;
    if (model === null) {
      return;
    }
    const fixes = problem.fixes ?? [];
    const entries: MenuEntry[] = fixes.map((fix) => ({
      label: fix.label,
      reason: model.isReadOnly ? msg("problems.theDocumentIsReadOnly") : null,
      run: () => void attempt(() => model.fix(problem, fix), (message) => this.status(message)),
    }));
    showMenu(this.root, msg("problems.quickFixes"), x, y,
      entries.length > 0 ? entries : [{ label: msg("problems.noQuickFixesAvailable"), reason: "", run: () => {} }], () => this.#focus());
  }

  #choose(index: number, problem: Problem): void {
    this.#focused = index;
    this.select([problem.object]);
  }
}

/** "1 error" or "3 warnings". */
function countText(severity: Severity, count: number): string {
  switch (severity) {
    case "error":
      return count === 1 ? msg("problems.oneError") : msg("problems.errors", count);
    case "warning":
      return count === 1 ? msg("problems.oneWarning") : msg("problems.warnings", count);
    case "info":
      return count === 1 ? msg("problems.oneInfo") : msg("problems.infos", count);
  }
}
