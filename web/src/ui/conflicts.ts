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
 * `<vn-conflicts>`: the dialog that settles an Update's conflicts, ported from the desktop's ConflictDialog. Each object
 * in conflict is listed with the features both users changed, mine and theirs side by side, and what to keep, mine or
 * theirs; an object another user deleted can only keep theirs. Keep All Mine and Keep All Theirs choose for every
 * object, Resolve brings the server's versions in as chosen, and Cancel leaves the conflicts for later. There is no
 * Roll Back, as on the desktop for Vellum.
 */
import type { EObject } from "@emf-sapwood/core";
import { ConflictChoices } from "../offline.ts";
import type { Resolution, VernacularDocument } from "../document.ts";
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
.deleted { color: var(--vn-error, #c4161c); }
.buttons { display: flex; gap: 6px; margin-top: 10px; }
.buttons .spacer { flex: 1; }
button, select { font: inherit; }
`;

/** The `<vn-conflicts>` element; vn-app opens one when an Update or Sync conflicts, and from Resolve Conflicts…. */
export class ConflictsElement extends HTMLElement {
  readonly root: ShadowRoot;

  constructor() {
    super();
    this.root = this.attachShadow({ mode: "open" });
    this.root.append(el("style", {}, BASE_STYLE + STYLE));
  }

  /**
   * Shows the document's conflicts and resolves them as the user chooses. Resolves to true if they were resolved, false
   * if the user cancelled or there was nothing to resolve.
   */
  async open(model: VernacularDocument): Promise<boolean> {
    const conflicts = await model.conflicts();
    if (conflicts.length === 0) {
      return false;
    }
    const choices = new ConflictChoices(model, conflicts);
    const chosen = await this.#ask(model, choices);
    if (chosen === null) {
      return false;
    }
    await model.resolve(chosen);
    return true;
  }

  #ask(model: VernacularDocument, choices: ConflictChoices): Promise<ReadonlyMap<EObject, Resolution> | null> {
    return new Promise((resolve) => {
      const selects: { element: EObject; select: HTMLSelectElement }[] = [];
      const show = () => {
        for (const { element, select } of selects) {
          select.value = choices.choice(element) ?? "KEEP_MINE";
        }
      };
      const table = el("table", { "aria-label": "Changes in conflict" },
        el("thead", {}, el("tr", {},
          el("th", { scope: "col" }, "Object"),
          el("th", { scope: "col" }, "Mine"),
          el("th", { scope: "col" }, "Theirs"),
          el("th", { scope: "col" }, "Keep"))));
      choices.rows.forEach((row, i) => {
        const select = el("select", { "aria-label": `Keep for ${row.label}`, disabled: row.deleted },
          el("option", { value: "KEEP_MINE" }, "Mine"),
          el("option", { value: "KEEP_THEIRS" }, "Theirs"));
        select.addEventListener("change", () => {
          try {
            choices.choose(row.element, select.value as Resolution);
          } catch (e) {
            message.textContent = e instanceof Error ? e.message : String(e);
          }
          show();
        });
        selects.push({ element: row.element, select });
        const body = el("tbody", { class: "object" },
          el("tr", {},
            el("th", { scope: "row", id: `vn-conflict-${i}` }, row.label),
            el("td"),
            el("td", {}, row.deleted ? el("span", { class: "deleted" }, "(deleted)") : ""),
            el("td", {}, select)));
        for (const feature of row.features) {
          body.append(el("tr", { class: "feature" },
            el("th", { scope: "row" }, feature.name),
            el("td", {}, feature.mine),
            el("td", {}, feature.theirs),
            el("td")));
        }
        table.append(body);
      });
      const message = el("p", { id: "vn-conflicts-message" },
        `Changes another user committed conflict with yours in ${model.displayName}. Choose what to keep for each, then commit again.`);
      const allMine = el("button", { type: "button" }, "Keep All Mine");
      const allTheirs = el("button", { type: "button" }, "Keep All Theirs");
      const ok = el("button", { type: "button" }, "Resolve");
      const cancel = el("button", { type: "button" }, "Cancel");
      const dialog = el("dialog", { "aria-labelledby": "vn-conflicts-title", "aria-describedby": "vn-conflicts-message" },
        el("h2", { id: "vn-conflicts-title" }, "Conflicts"),
        message,
        el("div", { class: "list" }, table),
        el("div", { class: "buttons" }, allMine, allTheirs, el("span", { class: "spacer" }), ok, cancel));
      const finish = (result: ReadonlyMap<EObject, Resolution> | null) => {
        dialog.close();
        dialog.remove();
        resolve(result);
      };
      allMine.addEventListener("click", () => {
        choices.chooseAll("KEEP_MINE");
        show();
      });
      allTheirs.addEventListener("click", () => {
        choices.chooseAll("KEEP_THEIRS");
        show();
      });
      ok.addEventListener("click", () => finish(choices.choices()));
      cancel.addEventListener("click", () => finish(null));
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish(null);
      });
      show();
      this.root.append(dialog);
      dialog.showModal();
      (selects.find((each) => !each.select.disabled)?.select ?? ok).focus();
    });
  }
}
