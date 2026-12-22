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
 * `<vn-comparison>`: the dialog that lists what changed in a shared document between a commit and now, ported from the
 * desktop's ComparisonDialog: each object added, deleted or changed since, and for a changed object each feature's
 * value then and now. Choosing an object the model still has closes the dialog and gives it to be selected.
 */
import type { EObject } from "@emf-sapwood/core";
import type { ChangedObject } from "../history.ts";
import { BASE_STYLE, el } from "./base.ts";

const STYLE = `
:host { display: contents; }
dialog { border: 1px solid var(--vn-border, #d2d2d7); padding: 12px 16px; width: min(760px, 94vw); font: var(--vn-font, 14px/1.4 system-ui, sans-serif);
  color: var(--vn-text, #1d1d1f); background: var(--vn-background, #fff); }
dialog::backdrop { background: rgb(0 0 0 / 0.2); }
h2 { font-size: 1.05em; margin: 0 0 4px; }
p { margin: 0 0 8px; }
.list { max-height: 55vh; overflow: auto; border: 1px solid var(--vn-border, #d2d2d7); }
table { border-collapse: collapse; width: 100%; }
th, td { text-align: left; padding: 3px 8px; vertical-align: top; }
thead th { position: sticky; top: 0; background: var(--vn-header, #f5f5f7); border-bottom: 1px solid var(--vn-border, #d2d2d7); }
tbody.object { border-top: 1px solid var(--vn-border, #d2d2d7); }
tr.feature th { font-weight: normal; padding-left: 28px; color: var(--vn-muted, #6e6e73); }
td.none { color: var(--vn-muted, #6e6e73); }
.object button { border: 0; background: none; padding: 0; color: var(--vn-focus, #0b63ce); text-decoration: underline; text-align: left; }
.buttons { display: flex; justify-content: flex-end; gap: 6px; margin-top: 10px; }
button { font: inherit; }
`;

/** The `<vn-comparison>` element; vn-app opens one from the History panel's Compare with Now. */
export class ComparisonElement extends HTMLElement {
  readonly root: ShadowRoot;

  constructor() {
    super();
    this.root = this.attachShadow({ mode: "open" });
    this.root.append(el("style", {}, BASE_STYLE + STYLE));
  }

  /**
   * Lists the changes between `what`, such as "City as of Dec 22, 2026, 2:03 PM and now". Resolves to the object the
   * user chose, or null if they closed the dialog.
   */
  open(changes: readonly ChangedObject[], what: string): Promise<EObject | null> {
    return new Promise((resolve) => {
      const finish = (chosen: EObject | null) => {
        dialog.close();
        dialog.remove();
        resolve(chosen);
      };
      const close = el("button", { type: "button" }, "Close");
      const dialog = el("dialog", { "aria-labelledby": "vn-comparison-title", "aria-describedby": "vn-comparison-message" },
        el("h2", { id: "vn-comparison-title" }, "Changes since the commit"),
        el("p", { id: "vn-comparison-message" },
          changes.length === 0 ? `Nothing has changed between ${what}.` : `What changed between ${what}.`));
      if (changes.length > 0) {
        const table = el("table", { "aria-label": "Changes" },
          el("thead", {}, el("tr", {}, ...["Object", "Then", "Now"].map((name) => el("th", { scope: "col" }, name)))));
        for (const { now, label, change, features } of changes) {
          const name = now === null ? label : el("button", { type: "button", title: "Select it" }, label);
          if (now !== null && typeof name !== "string") {
            name.addEventListener("click", () => finish(now));
          }
          const body = el("tbody", { class: "object" }, el("tr", {},
            el("th", { scope: "row" }, name),
            el("td", { class: "none" }, change === "added" ? "(not yet added)" : ""),
            el("td", { class: "none" }, change === "deleted" ? "(deleted)" : "")));
          for (const feature of features) {
            body.append(el("tr", { class: "feature" },
              el("th", { scope: "row" }, feature.name), el("td", {}, feature.then), el("td", {}, feature.now)));
          }
          table.append(body);
        }
        dialog.append(el("div", { class: "list" }, table));
      }
      dialog.append(el("div", { class: "buttons" }, close));
      close.addEventListener("click", () => finish(null));
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish(null);
      });
      this.root.append(dialog);
      dialog.showModal();
      close.focus();
    });
  }
}
