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
 * object, so the navigator reveals it and the form shows it.
 */

import type { Problem, Severity } from "../validation.ts";
import { el, moveIndex, objectLabel, severityText, VernacularElement } from "./base.ts";
import { LONG_LIST, RowWindow } from "./rows.ts";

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
`;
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
      this.replace(el("div", { class: "empty" }, "No document"));
      return;
    }
    const problems = this.problems;
    const counts = (["error", "warning", "info"] as const)
      .map((severity) => [severity, model.problems.count(severity)] as const)
      .filter(([, count]) => count > 0)
      .map(([severity, count]) => `${count} ${severityText(severity).toLowerCase()}${count === 1 ? "" : "s"}`);
    const summary = counts.length === 0 ? "No problems" : counts.join(", ");
    if (problems.length === 0) {
      this.replace(el("div", { class: "empty", role: "status" }, summary));
      return;
    }
    this.#focused = Math.min(this.#focused, problems.length - 1);
    const long = problems.length > LONG_LIST;
    const table = el("table", { role: "grid", "aria-label": "Problems", "aria-rowcount": long ? problems.length + 1 : null },
      el("thead", {}, el("tr", { role: "row", "aria-rowindex": long ? 1 : null },
        el("th", { role: "columnheader", scope: "col" }, "Severity"),
        el("th", { role: "columnheader", scope: "col" }, "Problem"),
        el("th", { role: "columnheader", scope: "col" }, "Object"))));
    const body = el("tbody");
    this.#window.fill(body, problems.length, (i) => {
      const problem = problems[i];
      const row = el("tr", { role: "row", "aria-selected": String(this.selection.includes(problem.object)),
        "aria-rowindex": long ? i + 2 : null },
        el("td", { role: "gridcell", class: `severity-${problem.severity}` }, severityText(problem.severity)),
        el("td", { role: "gridcell", tabindex: i === this.#focused ? 0 : -1, "data-index": i }, problem.message),
        el("td", { role: "gridcell" }, objectLabel(model, problem.object)));
      row.addEventListener("click", () => this.#choose(i, problem));
      row.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, problems.length);
        if (to !== null) {
          event.preventDefault();
          this.#focused = to;
          this.render();
          this.root.querySelector<HTMLElement>(`[data-index="${to}"]`)?.focus();
        } else if (event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          this.#choose(i, problem);
        }
      });
      return row;
    }, () => [this.#focused]);
    table.append(body);
    this.replace(el("div", { class: "summary", role: "status" }, summary), table);
    this.#window.settle();
  }

  #choose(index: number, problem: Problem): void {
    this.#focused = index;
    this.select([problem.object]);
  }
}
