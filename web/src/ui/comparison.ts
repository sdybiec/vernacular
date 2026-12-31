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
import { msg } from "../texts.ts";

const STYLE = `
:host { display: contents; }
dialog { border: 1px solid var(--_border); padding: 12px 16px; width: min(760px, 94vw); font: var(--_font);
  color: var(--_text); background: var(--_background); }
dialog::backdrop { background: rgb(0 0 0 / 0.2); }
h2 { font-size: 1.05em; margin: 0 0 4px; }
p { margin: 0 0 8px; }
.list { max-height: 55vh; overflow: auto; border: 1px solid var(--_border); }
table { border-collapse: collapse; width: 100%; }
th, td { text-align: left; padding: 3px 8px; vertical-align: top; }
thead th { position: sticky; top: 0; background: var(--_header); border-bottom: 1px solid var(--_border); }
tbody.object { border-top: 1px solid var(--_border); }
tr.feature th { font-weight: normal; padding-left: 28px; color: var(--_muted); }
td.none { color: var(--_muted); }
.object button { border: 0; background: none; padding: 0; color: var(--_focus); text-decoration: underline; text-align: left; }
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
      const close = el("button", { type: "button" }, msg("comparison.close"));
      const dialog = el("dialog", { "aria-labelledby": "vn-comparison-title", "aria-describedby": "vn-comparison-message" },
        el("h2", { id: "vn-comparison-title" }, msg("comparison.changesSinceTheCommit")),
        el("p", { id: "vn-comparison-message" },
          changes.length === 0 ? msg("comparison.nothingChanged", what) : msg("comparison.whatChanged", what)));
      if (changes.length > 0) {
        const table = el("table", { "aria-label": msg("comparison.changes") },
          el("thead", {}, el("tr", {}, ...[msg("comparison.object"), msg("comparison.then"), msg("comparison.now")]
            .map((name) => el("th", { scope: "col" }, name)))));
        for (const { now, label, change, features } of changes) {
          const name = now === null ? label : el("button", { type: "button", title: msg("comparison.selectIt") }, label);
          if (now !== null && typeof name !== "string") {
            name.addEventListener("click", () => finish(now));
          }
          const body = el("tbody", { class: "object" }, el("tr", {},
            el("th", { scope: "row" }, name),
            el("td", { class: "none" }, change === "added" ? msg("comparison.notYetAdded") : ""),
            el("td", { class: "none" }, change === "deleted" ? msg("comparison.deleted") : "")));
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
