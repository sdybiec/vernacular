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
 * `<vn-history>`: a shared document's commits, newest first, with each one's time, user and comment, as the desktop's
 * History view lists them: those of the object selected, or of the whole model when none is or Whole model is checked.
 * Open (or Enter, or a double click) asks to open the model as the commit left it, and Compare with Now asks what has
 * changed since; `<vn-app>` answers both. For a document with branches, the title names its branch, a column says which
 * commits merged another, and New Branch asks to start one at the commit. A document with no history has none to list.
 */
import type { EObject } from "@emf-sapwood/core";
import type { EDocumentCommit } from "@humanfactor/bindery-web";
import type { DocumentChange, VernacularDocument } from "../document.ts";
import { commitTime } from "../history.ts";
import { el, moveIndex, VernacularElement } from "./base.ts";
import { msg } from "../texts.ts";

/** Sent to ask for the model as a commit left it. */
export const OPEN_COMMIT_EVENT = "vn-open-commit";
/** Sent to ask what changed between a commit and now. */
export const COMPARE_COMMIT_EVENT = "vn-compare-commit";
/** Sent to ask for a new branch that starts at a commit. */
export const BRANCH_COMMIT_EVENT = "vn-branch-commit";

export interface CommitDetail {
  readonly commit: EDocumentCommit;
}

/** The changes to a document after which its commits may be others. */
const RELOADING: readonly DocumentChange[] = ["saved", "states", "incoming", "server"];

export class HistoryElement extends VernacularElement {
  readonly #wholeModel: HTMLInputElement;
  readonly #open: HTMLButtonElement;
  readonly #compare: HTMLButtonElement;
  readonly #branch: HTMLButtonElement;
  readonly #status: HTMLElement;
  readonly #list: HTMLElement;
  #active = true;
  #stale = true;
  #scheduled = false;
  /** Counts loads, so an answer that comes after a newer question is dropped. */
  #load = 0;
  #loaded: Promise<void> = Promise.resolve();
  #commits: readonly EDocumentCommit[] = [];
  /** The object whose commits are listed or being asked for, or null for the whole model. */
  #object: EObject | null = null;
  #chosen: string | null = null;

  constructor() {
    super();
    this.#wholeModel = el("input", { type: "checkbox", id: "vn-history-whole" });
    const { labels } = this;
    this.#open = labels.text(el("button", { type: "button" }), "history.open");
    this.#compare = labels.text(el("button", { type: "button" }), "history.compareWithNow");
    this.#branch = labels.text(el("button", { type: "button", hidden: true }), "history.newBranchFromThisCommit");
    this.#status = el("div", { role: "status", class: "summary", "aria-live": "polite" });
    this.#list = el("div");
    this.#wholeModel.addEventListener("change", () => this.reload());
    this.#open.addEventListener("click", () => this.#ask(OPEN_COMMIT_EVENT));
    this.#compare.addEventListener("click", () => this.#ask(COMPARE_COMMIT_EVENT));
    this.#branch.addEventListener("click", () => this.#ask(BRANCH_COMMIT_EVENT));
    this.root.append(
      labels.attribute(el("div", { class: "bar", role: "toolbar" }, this.#status, this.#open, this.#compare, this.#branch,
        el("span", {}, this.#wholeModel, labels.text(el("label", { for: "vn-history-whole" }), "history.wholeModel"))),
        "aria-label", "history.history"),
      this.#list);
  }

  protected css(): string {
    return `
.bar { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 8px; padding: 4px 8px;
  border-bottom: 1px solid var(--_border-soft); }
.bar button { font: inherit; }
.bar span { display: inline-flex; align-items: center; gap: 4px; }
.summary { flex: 1 1 200px; font-weight: 600; }
table { border-collapse: collapse; width: 100%; }
th, td { text-align: left; padding: 3px 8px; border-bottom: 1px solid var(--_border-soft); }
th { font-weight: 600; background: var(--_header); }
td.time { white-space: nowrap; }
tr { cursor: default; }
`;
  }

  /**
   * Whether the commits are asked for as the selection and the document change; true by default. `<vn-app>` turns it
   * off while the History tab is hidden, since each question goes to the server.
   */
  get active(): boolean {
    return this.#active;
  }

  set active(active: boolean) {
    this.#active = active;
    if (active && this.#stale) {
      this.reload();
    }
  }

  /** The commits listed, newest first. */
  get commits(): readonly EDocumentCommit[] {
    return this.#commits;
  }

  /** The commit chosen, or null. */
  get chosen(): EDocumentCommit | null {
    return this.#commits.find((each) => each.id === this.#chosen) ?? null;
  }

  /** Chooses a commit, as the user would. */
  choose(commit: EDocumentCommit | null): void {
    this.#chosen = commit?.id ?? null;
    this.render();
  }

  /** Asks for the commits again, once for the changes of one task. Resolves when they are listed. */
  reload(): Promise<void> {
    this.#stale = true;
    if (this.#active && !this.#scheduled) {
      this.#scheduled = true;
      this.#loaded = Promise.resolve().then(() => {
        this.#scheduled = false;
        return this.#askCommits();
      });
    }
    return this.#loaded;
  }

  async #askCommits(): Promise<void> {
    const load = ++this.#load;
    const model = this.model;
    this.#stale = false;
    this.#object = this.#wanted();
    if (model === null || !model.history) {
      this.#show([], model === null ? msg("history.noDocument") : model.keepsHistory
        ? msg("history.notShared", model.displayName)
        : msg("history.keepsNoHistory", model.displayName));
      return;
    }
    const of = this.#object === null ? model.displayName : model.presentation.labelText(this.#object);
    const title = model.branch === null ? msg("history.historyOf", of) : msg("history.historyOfOnBranch", of, model.branch);
    this.#status.textContent = `${title}\u2026`;
    let commits: readonly EDocumentCommit[] = [];
    let message = title;
    try {
      commits = await model.commits(this.#object ?? undefined);
      if (commits.length === 0) {
        message = msg("history.noCommitsYet", title);
      }
    } catch (e) {
      message = e instanceof Error ? e.message : String(e);
    }
    if (load === this.#load) {
      this.#show(commits, message);
    }
  }

  #show(commits: readonly EDocumentCommit[], message: string): void {
    this.#commits = commits;
    this.#status.textContent = message;
    this.render();
  }

  /** The object selected, if its own commits are wanted; the root stands for the whole model. */
  #wanted(): EObject | null {
    const model = this.model;
    const object = this.selection[0];
    return model === null || this.#wholeModel.checked || object === undefined || object === model.root
      || object.eResource() === null ? null : object;
  }

  get model(): VernacularDocument | null {
    return super.model;
  }

  set model(model: VernacularDocument | null) {
    super.model = model;
    this.#commits = [];
    this.#chosen = null;
    this.reload();
  }

  protected changed(change: DocumentChange): void {
    if (RELOADING.includes(change) || (change === "model" && this.#object !== null && this.#wanted() !== this.#object)) {
      this.reload();
    }
  }

  protected selectionChanged(): void {
    if (this.#wanted() !== this.#object) {
      this.reload();
    }
  }

  protected render(): void {
    const chosen = this.chosen;
    this.#open.disabled = chosen === null;
    this.#compare.disabled = chosen === null;
    this.#branch.disabled = chosen === null;
    const branches = this.model?.branch != null;
    this.#branch.hidden = !branches;
    if (this.#commits.length === 0) {
      this.#list.replaceChildren();
      return;
    }
    const focused = Math.max(0, this.#commits.findIndex((each) => each === chosen));
    const body = el("tbody");
    this.#commits.forEach((commit, i) => {
      const time = commitTime(commit);
      const row = el("tr", { role: "row", "aria-selected": String(commit === chosen), tabindex: i === focused ? 0 : -1 },
        el("td", { role: "gridcell", class: "time" }, time === "" ? "" : el("time", { datetime: commit.time.toISOString() }, time)),
        el("td", { role: "gridcell" }, commit.user),
        el("td", { role: "gridcell" }, commit.comment),
        ...branches ? [el("td", { role: "gridcell" }, (commit.mergedFrom?.length ?? 0) > 0 ? msg("history.merge") : "")] : []);
      // A row stays the same element when it is chosen, so a double click reaches it.
      row.addEventListener("click", () => this.#pick(i));
      row.addEventListener("mousedown", (event) => {
        if (event.detail > 1) {
          event.preventDefault(); // a double click opens the commit, rather than selecting a word
        }
      });
      row.addEventListener("dblclick", () => this.#ask(OPEN_COMMIT_EVENT));
      row.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, this.#commits.length);
        if (to !== null) {
          event.preventDefault();
          this.#pick(to);
        } else if (event.key === "Enter") {
          event.preventDefault();
          this.#pick(i);
          this.#ask(OPEN_COMMIT_EVENT);
        }
      });
      body.append(row);
    });
    this.#list.replaceChildren(el("table", { role: "grid", "aria-label": msg("history.commits") },
      el("thead", {}, el("tr", { role: "row" },
        ...[msg("history.time"), msg("history.user"), msg("history.comment"), ...branches ? [msg("history.merge")] : []]
          .map((name) => el("th", { role: "columnheader", scope: "col" }, name)))),
      body));
  }

  #pick(index: number): void {
    this.#chosen = this.#commits[index].id;
    this.#open.disabled = false;
    this.#compare.disabled = false;
    this.#branch.disabled = false;
    this.#list.querySelectorAll<HTMLElement>("tbody tr").forEach((row, i) => {
      row.setAttribute("aria-selected", String(i === index));
      row.tabIndex = i === index ? 0 : -1;
      if (i === index) {
        row.focus();
      }
    });
  }

  #ask(type: string): void {
    const commit = this.chosen;
    if (commit !== null) {
      this.dispatchEvent(new CustomEvent<CommitDetail>(type, { detail: { commit }, bubbles: true, composed: true }));
    }
  }
}
