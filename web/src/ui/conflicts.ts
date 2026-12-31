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
 * Roll Back, as on the desktop for Vellum. `openKeys` is the desktop's KeyConflictDialog: the business keys that several
 * objects share, what differs between them, and whether to keep all of them, mine or theirs, or to combine them, with
 * whose value to take where they differ.
 */
import type { EObject } from "@emf-sapwood/core";
import { ConflictChoices, decideKeys, type KeyConflictChoices, type KeyConflictRow, type KeyValueRow } from "../offline.ts";
import type { KeyResolution, Resolution, VernacularDocument } from "../document.ts";
import { BASE_STYLE, el } from "./base.ts";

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
tr.note td { padding-left: 28px; font-size: 0.9em; color: var(--_muted); }
.deleted { color: var(--_error); }
.buttons { display: flex; gap: 6px; margin-top: 10px; }
.buttons .spacer { flex: 1; }
button, select { font: inherit; }
`;

const KEEP: readonly (readonly [KeyResolution, string])[] = [["KEEP_ALL", "All"], ["KEEP_MINE", "Mine"], ["KEEP_THEIRS", "Theirs"],
  ["COMBINE", "Combine"]];

/** A row below a duplicate: what differs, mine and theirs, and what to do about it. */
function differenceRow({ name, mine, theirs }: { name: string; mine: string; theirs: string }, choice: HTMLElement | string): HTMLElement {
  return el("tr", { class: "feature" }, el("th", { scope: "row" }, name), el("td"), el("td", {}, mine), el("td", {}, theirs),
    el("td", {}, choice));
}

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

  /**
   * Shows the business keys that objects of the document share, and keeps all of them, mine or theirs, or combines them,
   * as the user chooses; those not decided stay. Combining two objects can bring together two inside them that share a
   * key; those are asked about next. Resolves to true if any were decided, false if the user cancelled or there were none.
   */
  openKeys(model: VernacularDocument): Promise<boolean> {
    return decideKeys(model, (choices) => this.#askKeys(model, choices));
  }

  /** Lets the user fill in `choices`; false if they cancel. */
  #askKeys(model: VernacularDocument, choices: KeyConflictChoices): Promise<boolean> {
    return new Promise((resolve) => {
      const table = el("table", { "aria-label": "Objects with the same key" },
        el("thead", {}, el("tr", {}, ...["Key", "In", "Mine", "Theirs", "Keep"].map((each) => el("th", { scope: "col" }, each)))));
      const ok = el("button", { type: "button", disabled: true }, "Resolve");
      const enable = () => {
        ok.disabled = !choices.canResolve;
      };
      const selects = choices.rows.map((row, i) => {
        const select = el("select", { "aria-label": `Keep for ${row.key}`, "aria-describedby": `vn-key-note-${i}` },
          el("option", { value: "" }, "Undecided"),
          ...KEEP.map(([resolution, text]) =>
            el("option", { value: resolution, disabled: !choices.canChoose(row, resolution) }, text)));
        select.addEventListener("change", () => {
          choices.choose(row, select.value === "" ? null : select.value as KeyResolution);
          showDifferences();
          enable();
        });
        const note = el("tr", { class: "note" }, el("td", { id: `vn-key-note-${i}`, colspan: 5 }, choices.note(row)));
        const body = el("tbody", { class: "object" },
          el("tr", {}, el("th", { scope: "row" }, row.key), el("td", {}, row.in), el("td", {}, row.mine),
            el("td", {}, row.theirs), el("td", {}, select)), note);
        // While they are to be combined, only what the user has to choose, or would lose, is listed.
        const showDifferences = () => {
          body.querySelectorAll("tr.feature").forEach((each) => each.remove());
          note.before(...choices.choice(row) === "COMBINE"
            ? choices.values(row).map((value) => this.#valueRow(choices, row, value, enable))
            : row.features.map((feature) => differenceRow(feature, "")));
        };
        showDifferences();
        table.append(body);
        return select;
      });
      const cancel = el("button", { type: "button" }, "Cancel");
      const dialog = el("dialog", { "aria-labelledby": "vn-keys-title", "aria-describedby": "vn-keys-message" },
        el("h2", { id: "vn-keys-title" }, "Duplicate Keys"),
        el("p", { id: "vn-keys-message" }, `Some objects in ${model.displayName} have the same key. Choose which to keep, `
          + "or combine them, then commit again. Or cancel, and give one of them another key."),
        el("div", { class: "list" }, table),
        el("div", { class: "buttons" }, el("span", { class: "spacer" }), ok, cancel));
      const finish = (result: boolean) => {
        dialog.close();
        dialog.remove();
        resolve(result);
      };
      ok.addEventListener("click", () => finish(true));
      cancel.addEventListener("click", () => finish(false));
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish(false);
      });
      this.root.append(dialog);
      dialog.showModal();
      selects[0].focus();
    });
  }

  /** A value in which objects to combine differ, with whose to take. */
  #valueRow(choices: KeyConflictChoices, row: KeyConflictRow, value: KeyValueRow, changed: () => void): HTMLElement {
    if (value.readOnly) {
      return differenceRow(value, "Can't be changed");
    }
    const sources = choices.sources(row);
    const taken = choices.taken(value);
    const select = el("select", { "aria-label": `Take ${value.name} for ${row.key}` },
      el("option", { value: "" }, "Undecided"),
      ...sources.map((source, i) =>
        el("option", { value: String(i), disabled: !choices.canTake(value, source) }, choices.whose(row, source))));
    select.value = taken === null ? "" : String(sources.indexOf(taken));
    select.addEventListener("change", () => {
      choices.take(value, select.value === "" ? null : sources[Number(select.value)]);
      changed();
    });
    return differenceRow(value, select);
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
        `${model.mergingBranch === null ? "Changes another user committed conflict with yours" : `Changes on ${model.mergingBranch} conflict with those on ${model.branch}`} in ${model.displayName}. Choose what to keep for each, then commit${model.mergingBranch === null ? " again" : ""}.`);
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
