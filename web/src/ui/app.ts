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
 * `<vn-app>`: an application shell. File (New, Open, Save, Save As, Import, Export), Edit (Undo, Redo, Cut, Copy,
 * Paste, Delete, Find, Preferences) and Diagram (Open Diagram, Arrange All, Close Diagram) menus following the WAI-ARIA
 * menu bar pattern, and
 * the navigator, a table, a form, and the problems, Find and a shared document's History as tabs below them, kept in
 * step by what is selected. Diagrams, tree-tables, and past versions of a shared document, open as tabs beside the table
 * and form. Preference values are kept in local storage, under the
 * `preferences-key` attribute's key or one for the page's path.
 */

import { EReference, type EObject } from "@emf-sapwood/core";
import { EDocumentException, type EDocumentCommit, type EDocumentEngines } from "@humanfactor/bindery-web";

import { onDayChange } from "../days.ts";
import { VernacularDocument, type Customizations, type DocumentChange } from "../document.ts";
import { commitTime } from "../history.ts";
import { LocalPreferenceStore, Preferences } from "../preferences.ts";
import { offlineIcon, type OfflineIcon } from "../offline.ts";
import { acceptedFiles, exportFileName } from "../transfer.ts";
import type { TreeNode } from "../navigator.ts";
import type { DiagramDefinition } from "../diagrams.ts";
import { el, isTextField, moveIndex, SELECT_EVENT, STATUS_EVENT, type SelectDetail } from "./base.ts";
import { ComparisonElement } from "./comparison.ts";
import { ConflictsElement } from "./conflicts.ts";
import { deleteSelection } from "./delete.ts";
import { pastedText } from "./system-clipboard.ts";
import { DiagramElement, OPEN_DIAGRAM_EVENT, type OpenDiagramDetail } from "./diagram.ts";
import { FindElement } from "./find.ts";
import { FormElement } from "./form.ts";
import { BRANCH_COMMIT_EVENT, COMPARE_COMMIT_EVENT, HistoryElement, OPEN_COMMIT_EVENT, type CommitDetail } from "./history.ts";
import { NavigatorElement, nodeKey } from "./navigator.ts";
import type { WizardReplacements } from "./new-object.ts";
import { PreferencesElement } from "./preferences.ts";
import { ProblemsElement } from "./problems.ts";
import { TableElement } from "./table.ts";
import { type Theme, THEME_STYLE } from "./theme.ts";
import { TreeTableElement } from "./tree-table.ts";
import { msg, Labels, useLanguage, onLanguageChange, type TextKey } from "../texts.ts";

export type AppCommand = "new" | "open" | "save" | "save-as" | "import" | "export" | "close" | "undo" | "redo" | "delete" | "find"
  | "cut" | "copy" | "paste" | "move-to"
  | "preferences" | "open-tree-table" | "close-tree-table" | "open-diagram" | "arrange-all" | "close-diagram"
  | "checkout" | "save-on" | "share" | "commit" | "update" | "sync" | "resolve" | "history"
  | "switch-branch" | "new-branch" | "merge-branch";

/** Sent before the shell runs a command; cancel it to run the command your own way. */
export const COMMAND_EVENT = "vn-command";

export interface CommandDetail {
  readonly command: AppCommand;
}

/** An engine that can open a file the user picked, as Bindery's XMI engine can. */
interface Picking {
  pick(handle: FileSystemFileHandle): string;
}

interface FilePickers {
  showOpenFilePicker?(options?: unknown): Promise<FileSystemFileHandle[]>;
  showSaveFilePicker?(options?: unknown): Promise<FileSystemFileHandle>;
}

/** A file handle that can be written, as the File System Access API's is. */
interface Writable {
  createWritable(): Promise<{ write(data: Blob): Promise<void>; close(): Promise<void> }>;
}

/** The tabs below the table and form. */
export type BottomTab = "problems" | "find" | "history";

/** The commands that act on the past version shown, when one is, and otherwise on the document. */
const VIEW_COMMANDS: ReadonlySet<AppCommand> = new Set<AppCommand>(["undo", "redo", "cut", "copy", "paste", "move-to", "delete", "find", "history",
  "open-tree-table", "close-tree-table", "open-diagram", "arrange-all", "close-diagram"]);

interface MenuItem {
  readonly command: AppCommand;
  readonly label: () => string;
  readonly enabled: () => boolean;
  readonly shortcut: string | null;
  /** Whether the item is listed; always, if not given. */
  readonly shown?: () => boolean;
  /** Bindery's icon for the item, drawn if the app says where Bindery's icons are ({@link setOfflineIcons}). */
  readonly icon?: OfflineIcon;
}

/** The bottom tabs in their order; History, last, is offered only for a document that keeps one. */
const BOTTOM_TABS: readonly BottomTab[] = ["problems", "find", "history"];

/** A past version's name: the document's, and its commit's time, or its comment if the server recorded none. */
function versionName(past: VernacularDocument): string {
  const commit = past.asOf!;
  return msg("app.asOf", past.displayName, commitTime(commit) || commit.comment || msg("app.aPastCommit"));
}

/** A shortcut with its keys named as the user's language does. */
function shortcutText(shortcut: string | null): string {
  return shortcut === null ? "" : shortcut === "Delete" ? msg("app.deleteKey")
    : shortcut.replace(/^Ctrl\+(.*)$/, (_, key: string) => msg("app.ctrlKey", key));
}

const STYLE = `${THEME_STYLE}
:host { color-scheme: light dark; }
:host([theme="light"]) { color-scheme: light; }
:host([theme="dark"]) { color-scheme: dark; }
:host([embedded]) { color-scheme: inherit; }
:host { display: grid; grid-template: "menu menu" auto "nav main" 1fr "nav problems" minmax(80px, 30%) "status status" auto / minmax(200px, 28%) 1fr;
  height: 100%; font: var(--_font); color: var(--_text); background: var(--_background); }
* { box-sizing: border-box; }
:focus-visible { outline: 2px solid var(--_focus); outline-offset: -2px; }
[role="menubar"] { grid-area: menu; display: flex; gap: 2px; padding: 2px 4px; border-bottom: 1px solid var(--_border);
  background: var(--_header); align-items: center; }
[role="menubar"] > div { position: relative; }
[role="menubar"] button { font: inherit; border: 0; background: none; padding: 3px 10px; border-radius: 3px; color: inherit; }
[role="menubar"] button[aria-expanded="true"] { background: var(--_selection); }
.title { margin-left: auto; padding: 0 8px; color: var(--_muted); }
[role="menu"] { position: absolute; left: 0; top: 100%; z-index: 10; min-width: 200px; padding: 4px 0; background: var(--_background);
  border: 1px solid var(--_border); box-shadow: 0 4px 12px rgb(0 0 0 / 15%); }
[role="menuitem"] { display: flex; justify-content: space-between; gap: 24px; padding: 4px 12px; cursor: default; }
[role="menuitem"][aria-disabled="true"] { color: var(--_muted); }
[role="menuitem"][hidden] { display: none; }
[role="menuitem"]:focus { background: var(--_selection); outline: none; }
[role="menuitem"] .lead { display: inline-flex; align-items: center; gap: 6px; }
[role="menuitem"] .lead img { width: 16px; height: 16px; }
dialog label { display: grid; gap: 4px; }
dialog input[type="text"], dialog input[type="date"], dialog input[type="password"] { font: inherit; min-width: 320px; }
.shortcut { color: var(--_muted); }
vn-navigator { grid-area: nav; border-right: 1px solid var(--_border); }
.main { grid-area: main; display: grid; grid-template-rows: auto minmax(0, 1fr); min-height: 0; }
.main > .tabs { display: flex; align-items: stretch; background: var(--_header); border-bottom: 1px solid var(--_border); }
.main > .tabs[hidden] { display: none; }
.main > .tabs [role="tablist"] { border-bottom: 0; flex: 1; overflow-x: auto; }
.main > .tabs .close { font: inherit; border: 0; background: none; padding: 0 10px; color: inherit; }
.views { display: grid; grid-template-rows: minmax(0, 1fr) minmax(0, 1fr); min-height: 0; }
.views[hidden], .diagram[hidden] { display: none; }
.diagram { min-height: 0; display: grid; }
.diagram > * { min-width: 0; min-height: 0; }
:host([embedded]) { grid-template-rows: 0 minmax(0, 1fr) minmax(80px, 30%) 0; }
:host([embedded]) > [role="menubar"], :host([embedded]) > .line { display: none; }
vn-table { border-bottom: 1px solid var(--_border); }
.bottom { grid-area: problems; display: grid; grid-template-rows: auto minmax(0, 1fr); min-height: 0; border-top: 1px solid var(--_border); }
[role="tablist"] { display: flex; gap: 2px; padding: 2px 4px 0; background: var(--_header); border-bottom: 1px solid var(--_border); }
[role="tab"] { font: inherit; border: 1px solid transparent; border-bottom: 0; background: none; padding: 2px 12px; border-radius: 4px 4px 0 0; color: inherit; }
[role="tab"][hidden] { display: none; }
[role="tab"][aria-selected="true"] { background: var(--_background); border-color: var(--_border); }
[role="tabpanel"] { min-height: 0; overflow: auto; }
[role="tabpanel"] > * { height: 100%; }
dialog { border: 1px solid var(--_border); padding: 12px 16px; min-width: 280px; font: inherit; color: inherit; background: var(--_background); }
dialog::backdrop { background: rgb(0 0 0 / 0.2); }
dialog h2 { font-size: 1.05em; margin: 0 0 8px; }
dialog ul { list-style: none; margin: 0; padding: 0; display: grid; gap: 4px; }
dialog ul button { font: inherit; width: 100%; text-align: left; padding: 4px 8px; }
dialog.preferences { width: min(640px, 90vw); }
dialog vn-preferences { max-height: 60vh; border: 1px solid var(--_border); }
dialog .buttons { display: flex; justify-content: flex-end; gap: 6px; margin-top: 10px; }
dialog ul.deletion { list-style: disc; display: block; margin: 4px 0; padding-left: 1.2em; max-height: 40vh; overflow: auto; }
[role="status"].line { grid-area: status; padding: 2px 8px; border-top: 1px solid var(--_border); min-height: 1.6em; color: var(--_muted); }
`;

export class AppElement extends HTMLElement {
  readonly root: ShadowRoot;
  /** The engines documents open through. */
  engines: EDocumentEngines | null = null;
  /** What documents are customized with. */
  customizations: Customizations = {};
  /** Makes a new document's root, for New. */
  newRoot: (() => EObject) | null = null;
  /**
   * Whether File offers Checkout…, for an app that registers an engine keeping documents on a server, such as
   * `@humanfactor/vernacular-web/vellum`'s. Share, Commit, Update, Sync and Resolve Conflicts… show for a document kept
   * on a server whether or not this is set.
   */
  offline = false;
  /**
   * The start of the address Checkout… and Save On Server… offer, such as `vellum://models.example.com/`, for an app
   * that knows its server.
   */
  serverAddress = "";
  /**
   * The theme the page fixes with the `theme` attribute: `light` or `dark`. When null, it is the one the user chose in
   * the preferences, which until then is the system's setting. The other elements, on a page without `<vn-app>`, follow
   * the page's `color-scheme`.
   */
  get theme(): Theme {
    const theme = this.getAttribute("theme");
    return theme === "light" || theme === "dark" ? theme : null;
  }

  set theme(theme: Theme) {
    if (theme === null) {
      this.removeAttribute("theme");
    } else {
      this.setAttribute("theme", theme);
    }
  }

  /** The dialog that settles an Update's conflicts. */
  readonly conflictsView = new ConflictsElement();
  /** The dialog that lists what changed since a commit. */
  readonly comparisonView = new ComparisonElement();
  readonly navigator = new NavigatorElement();
  /** The wizards and pages the application replaces, for New in the navigator, tree-tables and diagrams. */
  get wizards(): WizardReplacements {
    return this.navigator.wizard.replacements;
  }

  set wizards(replacements: WizardReplacements) {
    this.navigator.wizard.replacements = replacements;
    for (const view of [...this.diagrams, ...this.treeTables]) {
      view.wizard.replacements = replacements;
    }
  }

  readonly table = new TableElement();
  readonly formView = new FormElement();
  readonly problems = new ProblemsElement();
  readonly findView = new FindElement();
  /** The commits of a document kept on a server, in the History tab. */
  readonly historyView = new HistoryElement();
  /** The texts that stay while the element lives, which follow the language. */
  readonly #labels = new Labels();
  #stopLanguage: (() => void) | null = null;
  readonly #tabs: HTMLButtonElement[] = [];
  /** The tabs beside the table and form: the table and form first, then each open diagram, tree-table and past version. */
  readonly #mainTabs: HTMLElement;
  readonly #mainTablist: HTMLElement;
  readonly #closeTab: HTMLButtonElement;
  readonly #viewsPanel: HTMLElement;
  readonly #main: HTMLElement;
  #opened: { readonly view: DiagramElement | TreeTableElement | AppElement; readonly tab: HTMLButtonElement; readonly panel: HTMLElement }[] = [];
  /** The diagram, tree-table or past version shown, or null for the table and form. */
  #shown: DiagramElement | TreeTableElement | AppElement | null = null;
  /** The past versions being opened, by commit, so asking twice opens one. */
  readonly #opening = new Map<string, Promise<AppElement | null>>();
  readonly #panels: HTMLElement[] = [];
  readonly #menubar: HTMLElement;
  readonly #title: HTMLElement;
  readonly #status: HTMLElement;
  #model: VernacularDocument | null = null;
  #bottomTab: BottomTab = "problems";
  #stopDays: (() => void) | null = null;
  #stopTheme: (() => void) | null = null;
  /** The style that shows the theme the user chose. */
  readonly #chosenTheme = document.createElement("style");
  #stop: (() => void) | null = null;
  #openMenu: HTMLElement | null = null;
  /** The group or partition whose values the table shows, or null if it shows a selected object's. */
  #rowsNode: Exclude<TreeNode, { kind: "object" }> | null = null;

  constructor() {
    super();
    this.root = this.attachShadow({ mode: "open" });
    const style = document.createElement("style");
    style.textContent = STYLE;
    this.root.append(this.#chosenTheme);
    const labels = this.#labels;
    this.#menubar = labels.attribute(el("div", { role: "menubar" }), "aria-label", "app.application");
    this.#title = el("span", { class: "title" });
    this.#status = el("div", { role: "status", class: "line", "aria-live": "polite" });
    this.#mainTablist = labels.attribute(el("div", { role: "tablist" }), "aria-label", "app.views");
    this.#closeTab = labels.attribute(el("button", { type: "button", class: "close" }, "×"), "title", "app.closeTheTab");
    this.#closeTab.addEventListener("click", () => this.#closeView(this.#shown));
    this.#mainTabs = el("div", { class: "tabs", hidden: true }, this.#mainTablist, this.#closeTab);
    this.#viewsPanel = el("div", { class: "views", role: "tabpanel", id: "vn-panel-views", "aria-labelledby": "vn-tab-views" },
      this.table, this.formView);
    this.#main = el("div", { class: "main" }, this.#mainTabs, this.#viewsPanel);
    const viewsTab = labels.text(
      el("button", { type: "button", role: "tab", id: "vn-tab-views", "aria-controls": "vn-panel-views" }), "app.tableAndForm");
    viewsTab.addEventListener("click", () => this.#showMain(null));
    viewsTab.addEventListener("keydown", (event) => this.#mainTabKey(event, 0));
    this.#mainTablist.append(viewsTab);
    this.root.append(style, this.#menubar, this.navigator, this.#main, this.#buildTabs(), this.#status, this.conflictsView,
      this.comparisonView);
    this.#buildMenus();
    this.#showMain(null);
    this.root.addEventListener(SELECT_EVENT, (event) => this.#selected(event as CustomEvent<SelectDetail>));
    this.root.addEventListener(STATUS_EVENT, (event) => {
      if (!this.embedded) {
        this.say((event as CustomEvent<string>).detail);
      }
    });
    // A past version's own History panel asks the application it is shown in.
    this.root.addEventListener(OPEN_COMMIT_EVENT, (event) => {
      if (!this.embedded) {
        void this.#attempt(() => this.openVersion((event as CustomEvent<CommitDetail>).detail.commit));
      }
    });
    this.root.addEventListener(COMPARE_COMMIT_EVENT, (event) => {
      if (!this.embedded) {
        void this.#attempt(() => this.compareWithNow((event as CustomEvent<CommitDetail>).detail.commit));
      }
    });
    this.root.addEventListener(BRANCH_COMMIT_EVENT, (event) => {
      if (!this.embedded) {
        void this.#attempt(() => this.#newBranch((event as CustomEvent<CommitDetail>).detail.commit));
      }
    });
    this.root.addEventListener(OPEN_DIAGRAM_EVENT, (event) => {
      if (this.embedded) {
        event.stopPropagation();
      }
      const { object, diagram } = (event as CustomEvent<OpenDiagramDetail>).detail;
      this.openDiagram(object, diagram);
    });
    this.addEventListener("keydown", (event) => this.#shortcut(event));
    // Ctrl+V outside the trees, which handle their own, and text fields.
    this.addEventListener("paste", (event) => {
      if (!this.embedded && !event.defaultPrevented && !isTextField(event.composedPath()[0]) && this.#model !== null) {
        event.preventDefault();
        void this.#tree.paste(pastedText(event));
      }
    });
  }

  /** Whether this shows a past version in another `<vn-app>`'s tab, whose menus and status line it uses. */
  get embedded(): boolean {
    return this.hasAttribute("embedded");
  }

  static readonly observedAttributes = ["lang"];

  /** `lang` fixes the language of the page's Vernacular elements: see {@link useLanguage}. */
  attributeChangedCallback(_name: string, before: string | null, lang: string | null): void {
    if (lang !== before && !this.embedded) {
      void useLanguage(lang || undefined);
    }
  }

  connectedCallback(): void {
    this.#stopLanguage?.();
    this.#stopLanguage = onLanguageChange(() => this.#showLanguage());
    this.#showLanguage();
    this.#stopDays?.();
    this.#stopDays = onDayChange(() => this.#model?.recomputeDerivedFeatures());
    if (this.embedded) {
      return;
    }
    const key = this.getAttribute("preferences-key") ?? undefined;
    const store = Preferences.default.store;
    if (!(store instanceof LocalPreferenceStore) || (key !== undefined && store.key !== key)) {
      Preferences.default.useLocalStorage({ key });
    }
    this.#stopTheme?.();
    this.#stopTheme = Preferences.default.listenTheme(() => this.#showTheme());
    this.#showTheme();
  }

  disconnectedCallback(): void {
    this.#stopLanguage?.();
    this.#stopLanguage = null;
    this.#stopDays?.();
    this.#stopDays = null;
    this.#stopTheme?.();
    this.#stopTheme = null;
  }

  /** Shows the texts that stay in the language in use, and tabs' names, which the elements in them show themselves. */
  #showLanguage(): void {
    this.#labels.show();
    this.#showMain(this.#shown);
    this.#refresh();
  }

  /** Shows the theme the user chose; the `theme` attribute, if the page sets it, goes before it. */
  #showTheme(): void {
    const theme = Preferences.default.theme;
    this.#chosenTheme.textContent = theme === null ? "" : `:host(:not([theme])) { color-scheme: ${theme}; }`;
  }

  /** The document shown. */
  get model(): VernacularDocument | null {
    return this.#model;
  }

  set model(model: VernacularDocument | null) {
    this.#stop?.();
    this.#stop = null;
    for (const each of [...this.#opened]) {
      this.#closeView(each.view);
    }
    this.#model = model;
    for (const view of this.#views()) {
      view.model = model;
    }
    this.table.rows = [];
    this.table.caption = "";
    if (model !== null) {
      this.#stop = model.onChange((change) => this.#changed(change));
    }
    this.#refresh();
  }

  /** What the views have selected. */
  select(objects: readonly EObject[]): void {
    for (const view of this.#views()) {
      view.selection = objects;
    }
    this.#rowsFor(objects);
  }

  /** Shows the Problems, Find or History tab below the table and form. */
  showTab(tab: BottomTab): void {
    const index = BOTTOM_TABS.indexOf(tab);
    this.#bottomTab = tab;
    this.historyView.active = tab === "history";
    this.#tabs.forEach((each, i) => {
      each.setAttribute("aria-selected", String(i === index));
      each.tabIndex = i === index ? 0 : -1;
      this.#panels[i].hidden = i !== index;
    });
  }

  #views() {
    return [this.navigator, this.table, this.formView, this.problems, this.findView, this.historyView, ...this.diagrams,
      ...this.treeTables];
  }

  /** The diagrams open, in their tabs' order. */
  get diagrams(): readonly DiagramElement[] {
    return this.#opened.map((each) => each.view).filter((view) => view instanceof DiagramElement);
  }

  /** The tree-tables open, in their tabs' order. */
  get treeTables(): readonly TreeTableElement[] {
    return this.#opened.map((each) => each.view).filter((view) => view instanceof TreeTableElement);
  }

  /** The past versions open, in their tabs' order, each an application of its own on the version's document. */
  get versions(): readonly AppElement[] {
    return this.#opened.map((each) => each.view).filter((view) => view instanceof AppElement);
  }

  /** The past version shown, or null. */
  get shownVersion(): AppElement | null {
    return this.#shown instanceof AppElement ? this.#shown : null;
  }

  /** The diagram shown, or null when something else is. */
  get shownDiagram(): DiagramElement | null {
    return this.#shown instanceof DiagramElement ? this.#shown : null;
  }

  /** Opens a diagram of an object in a tab beside the table and form, or shows its tab if it is open already. */
  openDiagram(object: EObject, diagram: DiagramDefinition): DiagramElement {
    const open = this.diagrams.find((each) => each.object === object && each.diagram === diagram);
    if (open !== undefined) {
      this.#showMain(open);
      return open;
    }
    const view = new DiagramElement();
    view.wizard.replacements = this.wizards;
    view.model = this.#model;
    view.diagram = diagram;
    view.object = object;
    view.selection = this.navigator.selection;
    this.#addTab(view, view.heading);
    return view;
  }

  /** The tree-table shown, or null when something else is. */
  get shownTreeTable(): TreeTableElement | null {
    return this.#shown instanceof TreeTableElement ? this.#shown : null;
  }

  /**
   * Opens a tree-table of everything below an object, or of the whole document, in a tab beside the table and form, with
   * two levels expanded; or shows its tab if it is open already. Its tab closes when the object is deleted.
   */
  openTreeTable(object: EObject | null = this.#model?.root ?? null): TreeTableElement {
    if (this.#model === null || object === null) {
      throw new Error("No document is open");
    }
    const open = this.treeTables.find((each) => each.object === object);
    if (open !== undefined) {
      this.#showMain(open);
      return open;
    }
    const view = new TreeTableElement();
    view.wizard.replacements = this.wizards;
    view.model = this.#model;
    view.object = object;
    view.expandToLevel(2);
    view.selection = this.navigator.selection;
    this.#addTab(view, view.heading);
    return view;
  }

  /** Closes a tree-table's tab, the one shown if none is given. */
  closeTreeTable(view: TreeTableElement | null = this.shownTreeTable): void {
    this.#closeView(view);
  }

  /**
   * Opens the model as a commit left it in a read-only tab beside the table and form, or shows its tab if it is open
   * already. Closing the tab closes the version. Null if the document was closed meanwhile.
   */
  openVersion(commit: EDocumentCommit): Promise<AppElement | null> {
    const open = this.versions.find((each) => each.model?.asOf?.id === commit.id);
    if (open !== undefined) {
      this.#showMain(open);
      return Promise.resolve(open);
    }
    let opening = this.#opening.get(commit.id);
    if (opening === undefined) {
      opening = this.#openVersion(commit).finally(() => this.#opening.delete(commit.id));
      this.#opening.set(commit.id, opening);
    }
    return opening;
  }

  async #openVersion(commit: EDocumentCommit): Promise<AppElement | null> {
    const model = this.#model;
    if (model === null) {
      return null;
    }
    const past = await model.openPast(commit);
    if (this.#model !== model) {
      await past.close("discard");
      return null;
    }
    const view = new AppElement();
    view.toggleAttribute("embedded", true);
    view.model = past;
    const heading = versionName(past);
    this.#addTab(view, heading);
    this.say(msg("app.openedReadOnly", heading));
    return view;
  }

  /** Lists what changed between a commit and the document now, and selects the object the user chooses. */
  async compareWithNow(commit: EDocumentCommit): Promise<void> {
    const model = this.#model;
    if (model === null) {
      return;
    }
    const changes = await model.compareWithNow(commit);
    const time = commitTime(commit);
    const chosen = await this.comparisonView.open(changes,
      msg("app.asOfAndNow", model.displayName, time || commit.comment || msg("app.theCommit")));
    if (chosen !== null && this.#model === model) {
      this.#showMain(null);
      this.select([chosen]);
    }
  }

  #addTab(view: DiagramElement | TreeTableElement | AppElement, heading: string): void {
    const id = `vn-view-${++this.#viewCount}`;
    const tab = el("button", { type: "button", role: "tab", id: `${id}-tab`, "aria-controls": `${id}-panel` }, heading);
    const panel = el("div", { class: "diagram", role: "tabpanel", id: `${id}-panel`, "aria-labelledby": `${id}-tab` }, view);
    tab.addEventListener("click", () => this.#showMain(view));
    tab.addEventListener("keydown", (event) => {
      if (event.key === "Delete") {
        event.preventDefault();
        event.stopPropagation();
        this.#closeView(view);
        return;
      }
      this.#mainTabKey(event, this.#opened.findIndex((each) => each.view === view) + 1);
    });
    this.#opened.push({ view, tab, panel });
    this.#mainTablist.append(tab);
    this.#main.append(panel);
    this.#showMain(view);
    this.#refresh();
  }

  #viewCount = 0;

  /** Closes a diagram's tab, the one shown if none is given; where its nodes were moved stays kept. */
  closeDiagram(view: DiagramElement | null = this.shownDiagram): void {
    this.#closeView(view);
  }

  /** Closes a past version's tab, the one shown if none is given, and the version with it. */
  closeVersion(view: AppElement | null = this.shownVersion): void {
    this.#closeView(view);
  }

  #closeView(view: DiagramElement | TreeTableElement | AppElement | null): void {
    const index = this.#opened.findIndex((each) => each.view === view);
    if (index < 0) {
      return;
    }
    const [closed] = this.#opened.splice(index, 1);
    closed.tab.remove();
    closed.panel.remove();
    const past = closed.view instanceof AppElement ? closed.view.model : null;
    closed.view.model = null;
    past?.close("discard").catch((e: unknown) => this.say(e instanceof Error ? e.message : String(e)));
    if (this.#shown === closed.view) {
      this.#showMain(this.#opened[index - 1]?.view ?? this.#opened[index]?.view ?? null);
    }
    this.#refresh();
  }

  #showMain(view: DiagramElement | TreeTableElement | AppElement | null): void {
    this.#shown = view;
    this.#mainTabs.hidden = this.#opened.length === 0;
    this.#closeTab.hidden = view === null;
    if (view !== null) {
      this.#closeTab.setAttribute("aria-label",
        msg("app.closeOne", view instanceof AppElement ? versionName(view.model!) : view.heading));
    }
    const tabs = [...this.#mainTablist.children] as HTMLElement[];
    tabs.forEach((tab, i) => {
      const shown = i === 0 ? view === null : this.#opened[i - 1].view === view;
      tab.setAttribute("aria-selected", String(shown));
      tab.tabIndex = shown ? 0 : -1;
    });
    this.#viewsPanel.hidden = view !== null;
    for (const each of this.#opened) {
      each.panel.hidden = each.view !== view;
    }
    this.#refresh();
  }

  #mainTabKey(event: KeyboardEvent, index: number): void {
    const count = this.#opened.length + 1;
    const to = moveIndex(event.key, index, count, "ArrowLeft", "ArrowRight");
    if (to !== null) {
      event.preventDefault();
      this.#showMain(to === 0 ? null : this.#opened[to - 1].view);
      (this.#mainTablist.children[to] as HTMLElement).focus();
    }
  }

  /** The tree a row was last chosen in. */
  #chosenIn: NavigatorElement = this.navigator;

  /**
   * The tree that Edit's commands act in: the tree-table shown, if a row was last chosen in it and what is selected is
   * still in it, else the navigator.
   */
  get #tree(): NavigatorElement {
    const chosenIn = this.#chosenIn;
    return chosenIn === this.shownTreeTable && chosenIn.selectedNode !== null ? chosenIn : this.navigator;
  }

  /** The object Open Diagram opens a diagram of: the one selected if it has any, else the document's root. */
  #diagramTarget(): { object: EObject; diagrams: readonly DiagramDefinition[] } | null {
    const model = this.#model;
    if (model === null) {
      return null;
    }
    const selected = this.navigator.selection.length === 1 ? this.navigator.selection[0] : null;
    for (const object of selected === null ? [model.root] : [selected, model.root]) {
      const diagrams = model.diagrams.diagramsOf(object.eClass());
      if (diagrams.length > 0) {
        return { object, diagrams };
      }
    }
    return null;
  }

  /** The object Open Tree-Table shows what is below: the one selected if anything is, else the document's root. */
  #treeTableTarget(): EObject | null {
    const model = this.#model;
    const selected = this.navigator.selection.length === 1 ? this.navigator.selection[0] : null;
    return model === null ? null
      : selected !== null && model.navigator.children({ kind: "object", object: selected }).length > 0 ? selected : model.root;
  }

  #buildTabs(): HTMLElement {
    const tablist = this.#labels.attribute(el("div", { role: "tablist" }), "aria-label", "app.below");
    const bottom = el("div", { class: "bottom" }, tablist);
    const named: [BottomTab, TextKey, HTMLElement][] = [["problems", "app.problems", this.problems],
      ["find", "app.find", this.findView], ["history", "app.history", this.historyView]];
    named.forEach(([id, title, view], i) => {
      const tab = this.#labels.text(
        el("button", { type: "button", role: "tab", id: `vn-tab-${id}`, "aria-controls": `vn-panel-${id}` }), title);
      const panel = el("div", { role: "tabpanel", id: `vn-panel-${id}`, "aria-labelledby": `vn-tab-${id}` }, view);
      tab.addEventListener("click", () => this.showTab(id));
      tab.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, this.#model?.keepsHistory ? named.length : named.length - 1, "ArrowLeft", "ArrowRight");
        if (to !== null) {
          event.preventDefault();
          this.showTab(named[to][0]);
          this.#tabs[to].focus();
        }
      });
      this.#tabs.push(tab);
      this.#panels.push(panel);
      tablist.append(tab);
      bottom.append(panel);
    });
    this.showTab("problems");
    return bottom;
  }

  /** Shows a message in the status line, where screen readers hear it. */
  say(message: string): void {
    if (this.embedded) {
      this.dispatchEvent(new CustomEvent<string>(STATUS_EVENT, { detail: message, bubbles: true, composed: true }));
      return;
    }
    this.#status.textContent = message;
  }

  /** Runs a command, unless a listener cancels the `vn-command` event to run it its own way. */
  async run(command: AppCommand): Promise<void> {
    const proceed = this.dispatchEvent(new CustomEvent<CommandDetail>(COMMAND_EVENT, {
      detail: { command },
      bubbles: true,
      composed: true,
      cancelable: true,
    }));
    if (!proceed) {
      return;
    }
    await this.#attempt(() => VIEW_COMMANDS.has(command) && this.shownVersion !== null
      ? this.shownVersion.#run(command)
      : this.#run(command));
  }

  /** Runs what the user asked for, and says why in the status line if it fails. */
  async #attempt(run: () => Promise<unknown>): Promise<void> {
    try {
      await run();
    } catch (e) {
      if (e instanceof DOMException && e.name === "AbortError") {
        return; // the user closed a file picker
      }
      this.say(e instanceof Error ? e.message : String(e));
    }
  }

  /** Opens a document and shows it, closing the one shown. */
  async open(uri: string): Promise<VernacularDocument> {
    const model = await VernacularDocument.open(this.#engines(), uri, this.customizations);
    await this.#replace(model);
    return model;
  }

  /** Stores a new document at `uri` and shows it. */
  async create(uri: string, root: EObject): Promise<VernacularDocument> {
    const model = await VernacularDocument.create(this.#engines(), uri, root, this.customizations);
    await this.#replace(model);
    return model;
  }

  async #replace(model: VernacularDocument): Promise<void> {
    const old = this.#model;
    this.model = model;
    if (old !== null) {
      await old.close("discard");
    }
    this.say(msg("app.opened", model.displayName));
  }

  #engines(): EDocumentEngines {
    if (this.engines === null) {
      throw new Error("No document engines");
    }
    return this.engines;
  }

  async #run(command: AppCommand): Promise<void> {
    const model = this.#model;
    switch (command) {
      case "undo":
        model?.undo();
        return;
      case "redo":
        model?.redo();
        return;
      case "cut":
        if (model !== null && this.#canDelete()) {
          if (await this.#tree.cutSelection()) {
            for (const view of this.#views()) {
              view.selection = [];
            }
          }
        }
        return;
      case "copy":
        this.#tree.copySelection();
        return;
      case "paste":
        await this.#tree.paste();
        return;
      case "move-to":
        this.#tree.startMove();
        return;
      case "delete":
        if (model !== null && !model.isReadOnly && (this.shownDiagram?.selectedLines.length ?? 0) > 0) {
          await this.shownDiagram!.deleteSelected();
          return;
        }
        if (model !== null && this.#canDelete()) {
          if (await deleteSelection(this.root, model, this.#tree.selection)) {
            for (const view of this.#views()) {
              view.selection = [];
            }
          }
        }
        return;
      case "import":
        if (model !== null) {
          await this.#import(model);
        }
        return;
      case "export":
        if (model !== null) {
          await this.#export(model);
        }
        return;
      case "find":
        if (model !== null) {
          this.showTab("find");
          this.findView.focusInput();
        }
        return;
      case "history":
        if (model?.keepsHistory) {
          this.showTab("history");
          this.#tabs[BOTTOM_TABS.indexOf("history")].focus();
        }
        return;
      case "preferences":
        await this.#showPreferences();
        return;
      case "open-tree-table":
        this.openTreeTable(this.#treeTableTarget());
        return;
      case "close-tree-table":
        this.closeTreeTable();
        return;
      case "open-diagram": {
        const target = this.#diagramTarget();
        if (target !== null) {
          const label = model!.presentation.labelText(target.object);
          const diagram = await this.#choose(msg("app.openDiagram"), target.diagrams, msg("app.openADiagramOf", label));
          if (diagram !== null) {
            this.openDiagram(target.object, diagram);
          }
        }
        return;
      }
      case "arrange-all":
        await this.shownDiagram?.arrangeAll();
        return;
      case "close-diagram":
        this.closeDiagram();
        return;
      case "save":
        if (model !== null) {
          await model.save();
          this.say(msg("app.saved", model.displayName));
        }
        return;
      case "checkout": {
        const uri = await this.#askText(msg("app.checkout"), msg("app.modelAddress"), "vellum://server/project/model",
          this.serverAddress);
        if (uri !== null && uri.trim() !== "") {
          const checkedOut = await VernacularDocument.checkout(this.#engines(), uri.trim(), this.customizations);
          await this.#replace(checkedOut);
          this.say(msg("app.checkedOut", checkedOut.displayName));
        }
        return;
      }
      case "save-on": {
        const uri = model === null ? null
          : await this.#askText(msg("app.saveOnServer"), msg("app.newModelAddress"), "vellum://server/project/model",
            this.serverAddress);
        if (model !== null && uri !== null && uri.trim() !== "") {
          const saved = await VernacularDocument.saveOn(this.#engines(), model, uri.trim(), this.customizations);
          await this.#replace(saved);
          this.say(msg("app.savedOnTheServerAs", model.displayName, saved.displayName));
        }
        return;
      }
      case "share":
        if (model !== null) {
          await model.share();
          this.say(msg("app.shared", model.displayName));
          this.#refresh();
        }
        return;
      case "commit": {
        const message = model === null ? null : await this.#askText(msg("app.commit"), msg("app.message"), "");
        if (model !== null && message !== null) {
          try {
            await model.commit(message);
          } catch (e) {
            if (e instanceof EDocumentException && e.code === "EDOC-708") {
              this.say(msg("app.nothingCommitted", model.displayName));
              await this.#resolve(model);
              return;
            }
            throw e;
          }
          this.say(msg("app.committed", model.displayName));
          this.#refresh();
        }
        return;
      }
      case "update":
        if (model !== null) {
          await this.#bringIn(model, () => model.update(), msg("app.updated", model.displayName));
        }
        return;
      case "sync": {
        const message = model === null ? null : await this.#askText(msg("app.sync"), msg("app.message"), "");
        if (model !== null && message !== null) {
          await this.#bringIn(model, () => model.sync(message), msg("app.synced", model.displayName));
        }
        return;
      }
      case "resolve":
        if (model !== null) {
          await this.#resolve(model);
        }
        return;
      case "switch-branch":
        if (model !== null) {
          const branch = await this.#chooseBranch(model, msg("app.switchBranch"),
            msg("app.switchFromTo", model.displayName, model.branch), await this.#changesStay(model));
          if (branch !== null) {
            await this.#switchTo(model, branch);
          }
        }
        return;
      case "new-branch":
        await this.#newBranch();
        return;
      case "merge-branch":
        if (model !== null) {
          const branch = await this.#chooseBranch(model, msg("app.mergeBranch"), msg("app.mergeIntoOn", model.displayName, model.branch));
          if (branch !== null) {
            await this.#bringIn(model, () => model.mergeBranch(branch),
              msg("app.mergedBranch", branch, model.branch));
          }
        }
        return;
      case "close":
        if (model !== null) {
          this.model = null;
          await model.close("discard");
        }
        return;
      case "open": {
        const handle = await this.#pickers().showOpenFilePicker!();
        await this.open(this.#picking().pick(handle[0]));
        return;
      }
      case "new": {
        if (this.newRoot === null) {
          throw new Error("This application has no New");
        }
        const handle = await this.#pickers().showSaveFilePicker!();
        await this.create(this.#picking().pick(handle), this.newRoot());
        return;
      }
      case "save-as": {
        if (model !== null) {
          const handle = await this.#pickers().showSaveFilePicker!();
          await model.saveAs(this.#picking().pick(handle));
          this.say(msg("app.saved", model.displayName));
          this.#refresh();
        }
        return;
      }
    }
  }

  /** Runs Update, Sync or a merge; if changes conflict, or objects now share a business key, says so and asks what to keep. */
  async #bringIn(model: VernacularDocument, run: () => Promise<void>, done: string): Promise<void> {
    try {
      await run();
    } catch (e) {
      if (e instanceof EDocumentException && (e.code === "EDOC-702" || e.code === "EDOC-708")) {
        this.say(model.mergingBranch !== null ? msg("app.branchesConflict", model.mergingBranch, model.branch, model.displayName)
          : model.conflictCount > 0 ? msg("app.theirChangesConflict", model.displayName)
          : msg("app.sameKey", model.displayName));
        await this.#resolve(model);
        return;
      }
      throw e;
    }
    this.say(done);
    this.#refresh();
  }

  /**
   * Opens the conflict dialog, then the one for objects that share a business key, and resolves as the user chooses, or
   * leaves them for later.
   */
  async #resolve(model: VernacularDocument): Promise<void> {
    let resolved = model.conflictCount > 0 && await this.conflictsView.open(model);
    if (model.conflictCount === 0) {
      resolved = await this.conflictsView.openKeys(model) || resolved;
    }
    if (model.conflictCount > 0) {
      this.say(msg("app.conflictsLeft", model.displayName));
    } else if (model.keyConflicts().length > 0) {
      this.say(msg("app.stillSameKey", model.displayName));
    } else if (resolved) {
      this.say(msg("app.resolvedConflicts", model.displayName));
    }
    this.#refresh();
  }

  /**
   * Asks the user to sign in to a server, for an engine that needs it, such as `VellumServers`' `signIn`; null if they
   * cancel.
   */
  signIn(server: string): Promise<{ user: string; password: string } | null> {
    return new Promise((resolve) => {
      const user = el("input", { type: "text", autocomplete: "username" });
      const password = el("input", { type: "password", autocomplete: "current-password" });
      const ok = el("button", { type: "submit" }, msg("app.signIn"));
      const cancel = el("button", { type: "button" }, msg("app.cancel"));
      const form = el("form", { method: "dialog" }, el("label", {}, msg("app.user"), user), el("label", {}, msg("app.password"), password),
        el("div", { class: "buttons" }, ok, cancel));
      const dialog = el("dialog", { "aria-labelledby": "vn-sign-in-title" },
        el("h2", { id: "vn-sign-in-title" }, msg("app.signInTo", server)), form);
      const finish = (value: { user: string; password: string } | null) => {
        dialog.close();
        dialog.remove();
        resolve(value);
      };
      form.addEventListener("submit", (event) => {
        event.preventDefault();
        finish({ user: user.value, password: password.value });
      });
      cancel.addEventListener("click", () => finish(null));
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish(null);
      });
      this.root.append(dialog);
      dialog.showModal();
      user.focus();
    });
  }

  /** The branch the user picks among those the document isn't on; null if there is none, which it says, or they cancel. */
  async #chooseBranch(model: VernacularDocument, title: string, prompt: string, note = ""): Promise<string | null> {
    const others = (await model.branches?.getBranches() ?? []).filter((each) => each !== model.branch);
    if (others.length === 0) {
      this.say(msg("app.noOtherBranch", model.displayName));
      return null;
    }
    return (await this.#pick(title, others.map((name) => ({ name })), prompt, note))?.name ?? null;
  }

  /** What to tell the user of changes to commit when they are about to leave the branch. */
  async #changesStay(model: VernacularDocument): Promise<string> {
    return await model.isCommitNeeded() ? msg("app.changesStay", model.branch) : "";
  }

  /** Asks for a name, makes a branch of the document's or at a past commit, and moves the document to it. */
  async #newBranch(from?: EDocumentCommit): Promise<void> {
    const model = this.#model;
    if (model === null) {
      return;
    }
    const prompt = from === undefined ? msg("app.nameOfNewBranch", model.branch)
      : msg("app.nameOfNewBranchAsOf", model.branch, commitTime(from) || from.comment || msg("app.theCommit"));
    const name = (await this.#askText(msg("app.newBranch"), prompt, "", "",
      await this.#changesStay(model)))?.trim() ?? "";
    if (name === "") {
      return;
    }
    if (/[\s/?#&=]/.test(name)) {
      throw new Error(msg("app.branchName"));
    }
    await this.#switchTo(model, await model.createBranch(name, from));
  }

  async #switchTo(model: VernacularDocument, branch: string): Promise<void> {
    await model.switchBranch(branch);
    this.say(msg("app.isOn", model.displayName, branch));
    this.#refresh();
  }

  /** Asks for a line of text; null if the user cancels. */
  #askText(title: string, label: string, placeholder: string, initial = "", note = ""): Promise<string | null> {
    return new Promise((resolve) => {
      const input = el("input", { type: "text", placeholder });
      input.value = initial;
      const ok = el("button", { type: "submit" }, title);
      const cancel = el("button", { type: "button" }, msg("app.cancel"));
      const form = el("form", { method: "dialog" }, el("label", {}, label, input),
        ...note === "" ? [] : [el("p", { id: "vn-ask-note" }, note)], el("div", { class: "buttons" }, ok, cancel));
      const dialog = el("dialog", { "aria-labelledby": "vn-ask-title", ...note === "" ? {} : { "aria-describedby": "vn-ask-note" } },
        el("h2", { id: "vn-ask-title" }, title), form);
      const finish = (value: string | null) => {
        dialog.close();
        dialog.remove();
        resolve(value);
      };
      form.addEventListener("submit", (event) => {
        event.preventDefault();
        finish(input.value);
      });
      cancel.addEventListener("click", () => finish(null));
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish(null);
      });
      this.root.append(dialog);
      dialog.showModal();
      input.focus();
    });
  }

  /** Asks which importer to use, if there are several, then for a file, and imports it as one undoable command. */
  async #import(model: VernacularDocument): Promise<void> {
    const importer = await this.#choose(msg("app.import"), model.importers, msg("app.importAs"));
    if (importer === null) {
      return;
    }
    const file = await this.#pickFile(acceptedFiles(importer.extensions));
    if (file === null) {
      return;
    }
    await model.importFrom(importer, file);
    this.say(msg("app.imported", file.name));
  }

  /** Asks which exporter to use, if there are several, then saves what it writes or downloads it. */
  async #export(model: VernacularDocument): Promise<void> {
    const exporter = await this.#choose(msg("app.export"), model.exporters, msg("app.exportAs"));
    if (exporter === null) {
      return;
    }
    const contents = await model.exportWith(exporter);
    const name = exportFileName(model, exporter);
    const pickers = window as unknown as FilePickers;
    if (pickers.showSaveFilePicker !== undefined) {
      const extension = exporter.extensions?.[0];
      const handle = await pickers.showSaveFilePicker({
        suggestedName: name,
        ...(extension === undefined ? {} : {
          types: [{ description: exporter.name, accept: { [contents.type.split(";")[0] || "application/octet-stream"]: [`.${extension}`] } }],
        }),
      }) as unknown as Writable & { name?: string };
      const writable = await handle.createWritable();
      await writable.write(contents);
      await writable.close();
      this.say(msg("app.exported", handle.name ?? name));
    } else {
      const link = el("a", { href: URL.createObjectURL(contents), download: name, hidden: true });
      this.root.append(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(link.href), 60_000);
      this.say(msg("app.exported", name));
    }
  }

  /** Shows the preference pages in a dialog until it is closed; values are kept as they are changed. */
  #showPreferences(): Promise<void> {
    return new Promise((resolve) => {
      const pages = new PreferencesElement();
      pages.pageTitle = msg("app.general");
      pages.themes = this.theme === null;
      const close = el("button", { type: "button" }, msg("app.closeMenu"));
      const dialog = el("dialog", { class: "preferences", "aria-labelledby": "vn-preferences-title" },
        el("h2", { id: "vn-preferences-title" }, msg("app.preferences")), pages, el("div", { class: "buttons" }, close));
      const finish = () => {
        dialog.close();
        dialog.remove();
        resolve();
      };
      close.addEventListener("click", finish);
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish();
      });
      this.root.append(dialog);
      dialog.showModal();
    });
  }

  /** The only choice, or the one the user picks in a dialog; null if there is none or they cancel. */
  #choose<T extends { readonly name: string }>(title: string, choices: readonly T[], prompt: string): Promise<T | null> {
    return choices.length <= 1 ? Promise.resolve(choices[0] ?? null) : this.#pick(title, choices, prompt);
  }

  /** The choice the user picks in a dialog, even if there is only one; null if they cancel. */
  #pick<T extends { readonly name: string }>(title: string, choices: readonly T[], prompt: string, note = ""): Promise<T | null> {
    return new Promise((resolve) => {
      const heading = el("h2", { id: "vn-choose-title" }, prompt);
      const list = el("ul");
      const cancel = el("button", { type: "button" }, msg("app.cancel"));
      const dialog = el("dialog", { "aria-labelledby": "vn-choose-title", ...note === "" ? {} : { "aria-describedby": "vn-choose-note" } },
        heading, ...note === "" ? [] : [el("p", { id: "vn-choose-note" }, note)], list, el("div", { class: "buttons" }, cancel));
      const finish = (chosen: T | null) => {
        dialog.close();
        dialog.remove();
        resolve(chosen);
      };
      for (const choice of choices) {
        const button = el("button", { type: "button" }, choice.name);
        button.addEventListener("click", () => finish(choice));
        list.append(el("li", {}, button));
      }
      cancel.addEventListener("click", () => finish(null));
      dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        finish(null);
      });
      this.root.append(dialog);
      dialog.showModal();
      list.querySelector("button")?.focus();
    });
  }

  /** A file the user picks, of the types `accept` names, or null if they cancel. */
  #pickFile(accept: string): Promise<File | null> {
    return new Promise((resolve) => {
      const input = el("input", { type: "file", accept, hidden: true });
      const done = (file: File | null) => {
        input.remove();
        resolve(file);
      };
      input.addEventListener("change", () => done(input.files?.[0] ?? null));
      input.addEventListener("cancel", () => done(null));
      this.root.append(input);
      input.click();
    });
  }

  #pickers(): FilePickers {
    const pickers = window as unknown as FilePickers;
    if (pickers.showOpenFilePicker === undefined || pickers.showSaveFilePicker === undefined) {
      throw new Error(msg("app.cantPickFiles"));
    }
    return pickers;
  }

  #picking(): Picking {
    const engine = this.#engines().engineFor("picked:/file") as unknown as Partial<Picking>;
    if (typeof engine.pick !== "function") {
      throw new Error("No engine opens picked files");
    }
    return engine as Picking;
  }

  #changed(change: DocumentChange): void {
    if (change === "root") {
      this.model = this.#model; // its objects are others now, so what was open or selected isn't there any more
      return;
    }
    if (change === "model") {
      // A diagram or tree-table whose object was deleted closes; the others' tabs show their objects' labels as they are now.
      for (const { view, tab } of [...this.#opened]) {
        if (view instanceof AppElement) {
          continue;
        }
        if (view.object?.eResource() == null) {
          this.#closeView(view);
        } else {
          tab.textContent = view.heading;
        }
      }
    }
    if (change === "server" && this.#model?.isOutOfDate) {
      this.say(msg("app.newerVersion", this.#model.displayName));
    }
    // A settings change leaves the rows as they are when none is selected: the table shows its new columns by itself.
    if (change === "model" || change === "preferences" || (change === "settings" && this.table.selection.length > 0)) {
      // Rows may have gone or come: show the group's again, or the selection's reference.
      this.#rowsAgain();
    }
    this.#refresh();
  }

  #selected(event: CustomEvent<SelectDetail>): void {
    if (this.embedded) {
      event.stopPropagation(); // a past version's objects mean nothing to the document's own views
    }
    const source = event.composedPath()[0];
    const { objects, node } = event.detail;
    if (node !== undefined && source instanceof NavigatorElement) {
      this.#chosenIn = source;
    }
    for (const view of this.#views()) {
      if (view !== source && !view.shadowRoot!.contains(source as Node)) {
        view.selection = objects;
      }
    }
    if (node !== undefined && node.kind !== "object") {
      this.#rowsForNode(node);
    } else if (!this.table.shadowRoot!.contains(source as Node) && source !== this.table) {
      this.#rowsFor(objects);
    }
  }

  /**
   * Shows the table's group or partition as it is now, with the selected rows still in it. If it has gone, or the selected
   * object has left it, as a book does whose new title starts with another letter, shows the reference that holds the object.
   */
  #rowsAgain(): void {
    const model = this.#model;
    const node = this.#rowsNode;
    const selection = this.table.selection;
    if (model !== null && node !== null && node.owner.eResource() !== null) {
      const key = nodeKey(node);
      const now = node.kind === "group" ? node : model.navigator.children({ ...node, kind: "group" }).find((each) => nodeKey(each) === key);
      if (now !== undefined && now.kind !== "object") {
        const values = new Set(selection.length === 0 ? [] : this.#valuesOf(now));
        const kept = selection.filter((each) => values.has(each));
        if (kept.length > 0 || selection.length === 0) {
          this.#rowsForNode(now, kept);
          return;
        }
      }
    }
    this.#rowsFor(this.table.rows.length > 0 ? selection : []);
  }

  /** Shows in the table the values of the reference that holds the selected object. */
  #rowsFor(objects: readonly EObject[]): void {
    this.#rowsNode = null;
    const model = this.#model;
    const object = objects[0];
    const owner = object?.eContainer() ?? null;
    const reference = object?.eContainmentFeature() ?? null;
    if (model === null || owner === null || !(reference instanceof EReference) || !reference.many) {
      if (objects.length === 0) {
        this.table.show([], "");
      }
      return;
    }
    this.table.show(model.navigator.shownValues(owner, reference), model.presentation.nameOf(reference), objects);
  }

  #rowsForNode(node: Exclude<TreeNode, { kind: "object" }>, selection: readonly EObject[] = []): void {
    this.#rowsNode = node;
    this.table.show(this.#valuesOf(node), node.label, selection);
  }

  #valuesOf(node: Exclude<TreeNode, { kind: "object" }>): readonly EObject[] {
    return node.kind === "partition" ? node.values : this.#model!.navigator.shownValues(node.owner, node.reference);
  }

  #refresh(): void {
    const model = this.#model;
    const title = model === null ? ""
      : `${model.isSaveNeeded ? "*" : ""}${model.displayName}${model.branch === null ? "" : ` [${model.branch}]`}`;
    this.#title.textContent = model?.isOutOfDate ? msg("app.outOfDate", title) : title;
    const keepsHistory = model?.keepsHistory ?? false;
    this.#tabs[BOTTOM_TABS.indexOf("history")].hidden = !keepsHistory;
    if (!keepsHistory && this.#bottomTab === "history") {
      this.showTab("problems");
    }
    const version = this.shownVersion;
    for (const [item, own] of this.#items) {
      const entry = version !== null && VIEW_COMMANDS.has(own.command) ? version.#entry(own.command) : own;
      item.hidden = !(entry.shown?.() ?? true);
      item.setAttribute("aria-disabled", String(!entry.enabled()));
      item.querySelector(".text")!.textContent = entry.label();
      item.querySelector(".shortcut")!.textContent = shortcutText(entry.shortcut);
    }
  }

  #entry(command: AppCommand): MenuItem {
    return [...this.#items.values()].find((each) => each.command === command)!;
  }

  readonly #items = new Map<HTMLElement, MenuItem>();

  #buildMenus(): void {
    const has = () => this.#model !== null;
    const offline = () => this.#model?.isOffline ?? false;
    const shared = () => this.#model?.isShared ?? false;
    const branched = () => this.#model?.branch != null;
    const hasBranches = () => this.#model?.branches !== undefined && has();
    const offlineShown = () => this.offline || offline();
    const menus: [string, TextKey, MenuItem[]][] = [
      ["file", "app.file", [
        { command: "new", label: () => msg("app.newMenu"), enabled: () => this.newRoot !== null, shortcut: null },
        { command: "open", label: () => msg("app.openMenu"), enabled: () => true, shortcut: null },
        { command: "save", label: () => msg("app.save"), enabled: () => has() && this.#model!.isSaveNeeded, shortcut: "Ctrl+S" },
        { command: "save-as", label: () => msg("app.saveAsMenu"), enabled: has, shortcut: null },
        { command: "import", label: () => msg("app.importMenu"), enabled: () => has() && !this.#model!.isReadOnly, shortcut: null,
          shown: () => (this.#model?.importers.length ?? 0) > 0 },
        { command: "export", label: () => msg("app.exportMenu"), enabled: has, shortcut: null,
          shown: () => (this.#model?.exporters.length ?? 0) > 0 },
        { command: "checkout", label: () => msg("app.checkoutMenu"), enabled: () => true, shortcut: null, shown: () => this.offline,
          icon: "checkout" },
        { command: "save-on", label: () => msg("app.saveOnServerMenu"), enabled: () => has() && !offline(), shortcut: null,
          shown: () => this.offline && !offline(), icon: "share" },
        { command: "share", label: () => msg("app.share"), enabled: () => offline() && !this.#model!.isShared, shortcut: null,
          shown: offlineShown, icon: "share" },
        { command: "commit", label: () => msg("app.commitMenu"), enabled: () => shared() && !this.#model!.isReadOnly, shortcut: null,
          shown: offlineShown, icon: "commit" },
        { command: "update", label: () => msg("app.update"), enabled: shared, shortcut: null, shown: offlineShown, icon: "update" },
        { command: "sync", label: () => msg("app.syncMenu"), enabled: () => shared() && !this.#model!.isReadOnly, shortcut: null,
          shown: offlineShown, icon: "sync" },
        { command: "resolve", label: () => msg("app.resolveConflictsMenu"), enabled: () => this.#model?.needsResolving ?? false,
          shortcut: null, shown: offlineShown },
        { command: "history", label: () => msg("app.history"), enabled: () => this.#model?.keepsHistory ?? false, shortcut: null,
          shown: offlineShown },
        { command: "switch-branch", label: () => msg("app.switchBranchMenu"), enabled: branched, shortcut: null, shown: hasBranches },
        { command: "new-branch", label: () => msg("app.newBranchMenu"), enabled: branched, shortcut: null, shown: hasBranches },
        { command: "merge-branch", label: () => msg("app.mergeBranchMenu"), enabled: () => branched() && !this.#model!.isReadOnly,
          shortcut: null, shown: hasBranches },
        { command: "close", label: () => msg("app.closeMenu"), enabled: has, shortcut: null },
      ]],
      ["edit", "app.edit", [
        { command: "undo", label: () => this.#model?.undoLabel ?? msg("app.undo"), enabled: () => this.#model?.canUndo ?? false, shortcut: "Ctrl+Z" },
        { command: "redo", label: () => this.#model?.redoLabel ?? msg("app.redo"), enabled: () => this.#model?.canRedo ?? false, shortcut: "Ctrl+Y" },
        { command: "cut", label: () => msg("app.cut"), enabled: () => this.#canDelete() && this.#tree.selectedNode !== null,
          shortcut: "Ctrl+X" },
        { command: "copy", label: () => msg("app.copy"), enabled: () => this.#tree.selectedNode !== null, shortcut: "Ctrl+C" },
        { command: "paste", label: () => msg("app.paste"), enabled: () => this.#model !== null && this.#tree.pasteRefusal === null,
          shortcut: "Ctrl+V" },
        { command: "move-to", label: () => msg("app.moveToMenu"), shortcut: null,
          enabled: () => this.#model !== null && !this.#model.isReadOnly && this.#tree.selection.length > 0 },
        { command: "delete", label: () => msg("app.delete"), enabled: () => this.#canDelete(), shortcut: "Delete" },
        { command: "find", label: () => msg("app.findMenu"), enabled: has, shortcut: "Ctrl+F" },
        { command: "preferences", label: () => msg("app.preferencesMenu"), enabled: () => true, shortcut: null,
          shown: () => this.theme === null || Preferences.default.allDeclared().length > 0 },
      ]],
      ["view", "app.view", [
        { command: "open-tree-table", enabled: has, shortcut: null, label: () => {
          const target = this.#treeTableTarget();
          return target === null ? msg("app.openTreeTable") : msg("app.openTreeTableOf", this.#model!.presentation.labelText(target));
        } },
        { command: "close-tree-table", label: () => msg("app.closeTreeTable"), enabled: () => this.shownTreeTable !== null, shortcut: null },
      ]],
      ["diagram", "app.diagram", [
        { command: "open-diagram", label: () => msg("app.openDiagramMenu"), enabled: () => this.#diagramTarget() !== null, shortcut: null },
        { command: "arrange-all", label: () => msg("app.arrangeAll"), enabled: () => this.shownDiagram !== null, shortcut: null },
        { command: "close-diagram", label: () => msg("app.closeDiagram"), enabled: () => this.shownDiagram !== null, shortcut: null },
      ]],
    ];
    const buttons: HTMLButtonElement[] = [];
    menus.forEach(([name, title, entries], m) => {
      const id = `vn-menu-${name}`;
      const button = this.#labels.text(el("button", {
        type: "button",
        role: "menuitem",
        "aria-haspopup": "menu",
        "aria-expanded": "false",
        "aria-controls": id,
        tabindex: m === 0 ? 0 : -1,
      }), title);
      const menu = this.#labels.attribute(el("div", { role: "menu", id, hidden: true }), "aria-label", title);
      const items = entries.map((entry) => {
        const icon = entry.icon === undefined ? null : offlineIcon(entry.icon);
        const item = el("div", { role: "menuitem", tabindex: -1 },
          el("span", { class: "lead" }, ...(icon === null ? [] : [el("img", { src: icon, alt: "" })]),
            el("span", { class: "text" }, entry.label())),
          el("span", { class: "shortcut", "aria-hidden": "true" }, shortcutText(entry.shortcut)));
        if (entry.shortcut !== null) {
          item.setAttribute("aria-keyshortcuts", entry.shortcut.replace("Ctrl", "Control"));
        }
        this.#items.set(item, entry);
        const activate = () => {
          if (item.getAttribute("aria-disabled") === "true") {
            return;
          }
          this.#closeMenu(true);
          void this.run(entry.command);
        };
        item.addEventListener("click", activate);
        item.addEventListener("keydown", (event) => {
          const listed = items.filter((each) => !each.hidden);
          const to = moveIndex(event.key, listed.indexOf(item), listed.length);
          if (to !== null) {
            event.preventDefault();
            listed[to].focus();
          } else if (event.key === "Enter" || event.key === " ") {
            event.preventDefault();
            activate();
          } else if (event.key === "Escape") {
            event.preventDefault();
            this.#closeMenu(true);
          } else if (event.key === "ArrowLeft" || event.key === "ArrowRight") {
            event.preventDefault();
            const next = (m + (event.key === "ArrowRight" ? 1 : buttons.length - 1)) % buttons.length;
            this.#closeMenu(false);
            this.#showMenu(buttons[next], true);
          }
        });
        return item;
      });
      menu.append(...items);
      button.addEventListener("click", () => {
        if (button.getAttribute("aria-expanded") === "true") {
          this.#closeMenu(true);
        } else {
          this.#showMenu(button, true);
        }
      });
      button.addEventListener("keydown", (event) => {
        if (event.key === "ArrowDown" || event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          this.#showMenu(button, true);
        } else if (event.key === "ArrowLeft" || event.key === "ArrowRight") {
          event.preventDefault();
          const next = buttons[(m + (event.key === "ArrowRight" ? 1 : buttons.length - 1)) % buttons.length];
          button.tabIndex = -1;
          next.tabIndex = 0;
          next.focus();
        }
      });
      buttons.push(button);
      this.#menubar.append(el("div", {}, button, menu));
    });
    this.#menubar.append(this.#title);
    this.#menubar.addEventListener("focusout", (event) => {
      if (!this.#menubar.contains(event.relatedTarget as Node | null)) {
        this.#closeMenu(false);
      }
    });
  }

  #showMenu(button: HTMLElement, focus: boolean): void {
    this.#closeMenu(false);
    this.#refresh();
    const menu = this.root.getElementById(button.getAttribute("aria-controls")!)!;
    menu.hidden = false;
    button.setAttribute("aria-expanded", "true");
    this.#openMenu = button;
    if (focus) {
      menu.querySelector<HTMLElement>('[role="menuitem"]:not([hidden])')?.focus();
    }
  }

  #closeMenu(refocus: boolean): void {
    const button = this.#openMenu;
    if (button === null) {
      return;
    }
    this.#openMenu = null;
    button.setAttribute("aria-expanded", "false");
    this.root.getElementById(button.getAttribute("aria-controls")!)!.hidden = true;
    if (refocus) {
      button.focus();
    }
  }

  /** Whether Edit > Delete can delete: objects are selected in the tree of a document that can change. */
  #canDelete(): boolean {
    return this.#model !== null && !this.#model.isReadOnly
      && (this.#tree.selection.length > 0 || (this.shownDiagram?.selectedLines.length ?? 0) > 0);
  }

  #shortcut(event: KeyboardEvent): void {
    if (this.embedded) {
      return; // the application it is shown in runs them on the version shown
    }
    if (!(event.ctrlKey || event.metaKey) || event.altKey || event.defaultPrevented) {
      return;
    }
    const key = event.key.toLowerCase();
    const command: AppCommand | null = key === "s" ? (event.shiftKey ? "save-as" : "save")
      : key === "z" ? (event.shiftKey ? "redo" : "undo")
      : key === "y" ? "redo"
      : key === "o" ? "open"
      : key === "f" ? "find"
      : !event.shiftKey && key === "x" ? "cut"
      : !event.shiftKey && key === "c" ? "copy"
      : null;
    if (command === null) {
      return;
    }
    // Text fields and other elements keep their own Cut and Copy; the navigator handles its own.
    const target = event.composedPath()[0];
    if ((command === "cut" || command === "copy") && (isTextField(target) || window.getSelection()?.isCollapsed === false)) {
      return;
    }
    // Text fields keep their own undo while they are being edited.
    if ((command === "undo" || command === "redo") && target instanceof HTMLInputElement && target.type !== "checkbox") {
      return;
    }
    event.preventDefault();
    void this.run(command);
  }
}
