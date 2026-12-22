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
 * the navigator, a table, a form, and the problems and Find as tabs below them, kept in step by what is selected.
 * Diagrams open as tabs beside the table and form. Preference values are kept in local storage, under the
 * `preferences-key` attribute's key or one for the page's path.
 */

import { EReference, type EObject } from "@emf-sapwood/core";
import { EDocumentException, type EDocumentEngines } from "@humanfactor/bindery-web";

import { VernacularDocument, type Customizations, type DocumentChange } from "../document.ts";
import { LocalPreferenceStore, Preferences } from "../preferences.ts";
import { offlineIcon, type OfflineIcon } from "../offline.ts";
import { acceptedFiles, exportFileName } from "../transfer.ts";
import type { TreeNode } from "../navigator.ts";
import type { DiagramDefinition } from "../diagrams.ts";
import { el, moveIndex, SELECT_EVENT, STATUS_EVENT, type SelectDetail } from "./base.ts";
import { ConflictsElement } from "./conflicts.ts";
import { deleteSelection } from "./delete.ts";
import { DiagramElement, OPEN_DIAGRAM_EVENT, type OpenDiagramDetail } from "./diagram.ts";
import { FindElement } from "./find.ts";
import { FormElement } from "./form.ts";
import { NavigatorElement } from "./navigator.ts";
import type { WizardReplacements } from "./new-object.ts";
import { PreferencesElement } from "./preferences.ts";
import { ProblemsElement } from "./problems.ts";
import { TableElement } from "./table.ts";

export type AppCommand = "new" | "open" | "save" | "save-as" | "import" | "export" | "close" | "undo" | "redo" | "delete" | "find"
  | "cut" | "copy" | "paste"
  | "preferences" | "open-diagram" | "arrange-all" | "close-diagram"
  | "checkout" | "save-on" | "share" | "commit" | "update" | "sync" | "resolve";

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

const STYLE = `
:host { display: grid; grid-template: "menu menu" auto "nav main" 1fr "nav problems" minmax(80px, 30%) "status status" auto / minmax(200px, 28%) 1fr;
  height: 100%; font: var(--vn-font, 14px/1.4 system-ui, sans-serif); color: var(--vn-text, #1d1d1f); background: var(--vn-background, #fff); }
* { box-sizing: border-box; }
:focus-visible { outline: 2px solid var(--vn-focus, #0b63ce); outline-offset: -2px; }
[role="menubar"] { grid-area: menu; display: flex; gap: 2px; padding: 2px 4px; border-bottom: 1px solid var(--vn-border, #d2d2d7);
  background: var(--vn-header, #f5f5f7); align-items: center; }
[role="menubar"] > div { position: relative; }
[role="menubar"] button { font: inherit; border: 0; background: none; padding: 3px 10px; border-radius: 3px; color: inherit; }
[role="menubar"] button[aria-expanded="true"] { background: var(--vn-selection, #dbe9fb); }
.title { margin-left: auto; padding: 0 8px; color: var(--vn-muted, #6e6e73); }
[role="menu"] { position: absolute; left: 0; top: 100%; z-index: 10; min-width: 200px; padding: 4px 0; background: var(--vn-background, #fff);
  border: 1px solid var(--vn-border, #d2d2d7); box-shadow: 0 4px 12px rgb(0 0 0 / 15%); }
[role="menuitem"] { display: flex; justify-content: space-between; gap: 24px; padding: 4px 12px; cursor: default; }
[role="menuitem"][aria-disabled="true"] { color: var(--vn-muted, #6e6e73); }
[role="menuitem"][hidden] { display: none; }
[role="menuitem"]:focus { background: var(--vn-selection, #dbe9fb); outline: none; }
[role="menuitem"] .lead { display: inline-flex; align-items: center; gap: 6px; }
[role="menuitem"] .lead img { width: 16px; height: 16px; }
dialog label { display: grid; gap: 4px; }
dialog input[type="text"], dialog input[type="password"] { font: inherit; min-width: 320px; }
.shortcut { color: var(--vn-muted, #6e6e73); }
vn-navigator { grid-area: nav; border-right: 1px solid var(--vn-border, #d2d2d7); }
.main { grid-area: main; display: grid; grid-template-rows: auto minmax(0, 1fr); min-height: 0; }
.main > .tabs { display: flex; align-items: stretch; background: var(--vn-header, #f5f5f7); border-bottom: 1px solid var(--vn-border, #d2d2d7); }
.main > .tabs[hidden] { display: none; }
.main > .tabs [role="tablist"] { border-bottom: 0; flex: 1; overflow-x: auto; }
.main > .tabs .close { font: inherit; border: 0; background: none; padding: 0 10px; color: inherit; }
.views { display: grid; grid-template-rows: minmax(0, 1fr) minmax(0, 1fr); min-height: 0; }
.views[hidden], .diagram[hidden] { display: none; }
.diagram { min-height: 0; display: grid; }
vn-table { border-bottom: 1px solid var(--vn-border, #d2d2d7); }
.bottom { grid-area: problems; display: grid; grid-template-rows: auto minmax(0, 1fr); min-height: 0; border-top: 1px solid var(--vn-border, #d2d2d7); }
[role="tablist"] { display: flex; gap: 2px; padding: 2px 4px 0; background: var(--vn-header, #f5f5f7); border-bottom: 1px solid var(--vn-border, #d2d2d7); }
[role="tab"] { font: inherit; border: 1px solid transparent; border-bottom: 0; background: none; padding: 2px 12px; border-radius: 4px 4px 0 0; color: inherit; }
[role="tab"][aria-selected="true"] { background: var(--vn-background, #fff); border-color: var(--vn-border, #d2d2d7); }
[role="tabpanel"] { min-height: 0; overflow: auto; }
[role="tabpanel"] > * { height: 100%; }
dialog { border: 1px solid var(--vn-border, #d2d2d7); padding: 12px 16px; min-width: 280px; font: inherit; color: inherit; background: var(--vn-background, #fff); }
dialog::backdrop { background: rgb(0 0 0 / 0.2); }
dialog h2 { font-size: 1.05em; margin: 0 0 8px; }
dialog ul { list-style: none; margin: 0; padding: 0; display: grid; gap: 4px; }
dialog ul button { font: inherit; width: 100%; text-align: left; padding: 4px 8px; }
dialog.preferences { width: min(640px, 90vw); }
dialog vn-preferences { max-height: 60vh; border: 1px solid var(--vn-border, #d2d2d7); }
dialog .buttons { display: flex; justify-content: flex-end; gap: 6px; margin-top: 10px; }
dialog ul.deletion { list-style: disc; display: block; margin: 4px 0; padding-left: 1.2em; max-height: 40vh; overflow: auto; }
[role="status"].line { grid-area: status; padding: 2px 8px; border-top: 1px solid var(--vn-border, #d2d2d7); min-height: 1.6em; color: var(--vn-muted, #6e6e73); }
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
  /** The dialog that settles an Update's conflicts. */
  readonly conflictsView = new ConflictsElement();
  readonly navigator = new NavigatorElement();
  /** The wizards and pages the application replaces, for New in the navigator and the diagrams. */
  get wizards(): WizardReplacements {
    return this.navigator.wizard.replacements;
  }

  set wizards(replacements: WizardReplacements) {
    this.navigator.wizard.replacements = replacements;
    for (const { view } of this.#diagrams) {
      view.wizard.replacements = replacements;
    }
  }

  readonly table = new TableElement();
  readonly formView = new FormElement();
  readonly problems = new ProblemsElement();
  readonly findView = new FindElement();
  readonly #tabs: HTMLButtonElement[] = [];
  /** The tabs beside the table and form: the table and form first, then each open diagram. */
  readonly #mainTabs: HTMLElement;
  readonly #mainTablist: HTMLElement;
  readonly #closeDiagram: HTMLButtonElement;
  readonly #viewsPanel: HTMLElement;
  readonly #main: HTMLElement;
  #diagrams: { readonly view: DiagramElement; readonly tab: HTMLButtonElement; readonly panel: HTMLElement }[] = [];
  /** The diagram shown, or null for the table and form. */
  #shownDiagram: DiagramElement | null = null;
  readonly #panels: HTMLElement[] = [];
  readonly #menubar: HTMLElement;
  readonly #title: HTMLElement;
  readonly #status: HTMLElement;
  #model: VernacularDocument | null = null;
  #stop: (() => void) | null = null;
  #openMenu: HTMLElement | null = null;

  constructor() {
    super();
    this.root = this.attachShadow({ mode: "open" });
    const style = document.createElement("style");
    style.textContent = STYLE;
    this.#menubar = el("div", { role: "menubar", "aria-label": "Application" });
    this.#title = el("span", { class: "title" });
    this.#status = el("div", { role: "status", class: "line", "aria-live": "polite" });
    this.#mainTablist = el("div", { role: "tablist", "aria-label": "Views" });
    this.#closeDiagram = el("button", { type: "button", class: "close", title: "Close the diagram" }, "×");
    this.#closeDiagram.addEventListener("click", () => this.closeDiagram());
    this.#mainTabs = el("div", { class: "tabs", hidden: true }, this.#mainTablist, this.#closeDiagram);
    this.#viewsPanel = el("div", { class: "views", role: "tabpanel", id: "vn-panel-views", "aria-labelledby": "vn-tab-views" },
      this.table, this.formView);
    this.#main = el("div", { class: "main" }, this.#mainTabs, this.#viewsPanel);
    const viewsTab = el("button", { type: "button", role: "tab", id: "vn-tab-views", "aria-controls": "vn-panel-views" },
      "Table and form");
    viewsTab.addEventListener("click", () => this.#showMain(null));
    viewsTab.addEventListener("keydown", (event) => this.#mainTabKey(event, 0));
    this.#mainTablist.append(viewsTab);
    this.root.append(style, this.#menubar, this.navigator, this.#main, this.#buildTabs(), this.#status, this.conflictsView);
    this.#buildMenus();
    this.#showMain(null);
    this.root.addEventListener(SELECT_EVENT, (event) => this.#selected(event as CustomEvent<SelectDetail>));
    this.root.addEventListener(STATUS_EVENT, (event) => this.say((event as CustomEvent<string>).detail));
    this.root.addEventListener(OPEN_DIAGRAM_EVENT, (event) => {
      const { object, diagram } = (event as CustomEvent<OpenDiagramDetail>).detail;
      this.openDiagram(object, diagram);
    });
    this.addEventListener("keydown", (event) => this.#shortcut(event));
  }

  connectedCallback(): void {
    const key = this.getAttribute("preferences-key") ?? undefined;
    const store = Preferences.default.store;
    if (!(store instanceof LocalPreferenceStore) || (key !== undefined && store.key !== key)) {
      Preferences.default.useLocalStorage({ key });
    }
  }

  /** The document shown. */
  get model(): VernacularDocument | null {
    return this.#model;
  }

  set model(model: VernacularDocument | null) {
    this.#stop?.();
    this.#stop = null;
    for (const each of [...this.#diagrams]) {
      this.closeDiagram(each.view);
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

  /** Shows the Problems or the Find tab below the table and form. */
  showTab(tab: "problems" | "find"): void {
    const index = tab === "problems" ? 0 : 1;
    this.#tabs.forEach((each, i) => {
      each.setAttribute("aria-selected", String(i === index));
      each.tabIndex = i === index ? 0 : -1;
      this.#panels[i].hidden = i !== index;
    });
  }

  #views() {
    return [this.navigator, this.table, this.formView, this.problems, this.findView, ...this.#diagrams.map((each) => each.view)];
  }

  /** The diagrams open, in their tabs' order. */
  get diagrams(): readonly DiagramElement[] {
    return this.#diagrams.map((each) => each.view);
  }

  /** The diagram shown, or null when the table and form are. */
  get shownDiagram(): DiagramElement | null {
    return this.#shownDiagram;
  }

  /** Opens a diagram of an object in a tab beside the table and form, or shows its tab if it is open already. */
  openDiagram(object: EObject, diagram: DiagramDefinition): DiagramElement {
    const open = this.#diagrams.find((each) => each.view.object === object && each.view.diagram === diagram);
    if (open !== undefined) {
      this.#showMain(open.view);
      return open.view;
    }
    const view = new DiagramElement();
    view.wizard.replacements = this.wizards;
    view.model = this.#model;
    view.diagram = diagram;
    view.object = object;
    view.selection = this.navigator.selection;
    const id = `vn-diagram-${++this.#diagramCount}`;
    const tab = el("button", { type: "button", role: "tab", id: `${id}-tab`, "aria-controls": `${id}-panel` }, view.heading);
    const panel = el("div", { class: "diagram", role: "tabpanel", id: `${id}-panel`, "aria-labelledby": `${id}-tab` }, view);
    tab.addEventListener("click", () => this.#showMain(view));
    tab.addEventListener("keydown", (event) => {
      if (event.key === "Delete") {
        event.preventDefault();
        this.closeDiagram(view);
        return;
      }
      this.#mainTabKey(event, this.#diagrams.findIndex((each) => each.view === view) + 1);
    });
    this.#diagrams.push({ view, tab, panel });
    this.#mainTablist.append(tab);
    this.#main.append(panel);
    this.#showMain(view);
    this.#refresh();
    return view;
  }

  #diagramCount = 0;

  /** Closes a diagram's tab, the one shown if none is given; where its nodes were moved stays kept. */
  closeDiagram(view: DiagramElement | null = this.#shownDiagram): void {
    const index = this.#diagrams.findIndex((each) => each.view === view);
    if (index < 0) {
      return;
    }
    const [closed] = this.#diagrams.splice(index, 1);
    closed.tab.remove();
    closed.panel.remove();
    closed.view.model = null;
    if (this.#shownDiagram === closed.view) {
      this.#showMain(this.#diagrams[index - 1]?.view ?? this.#diagrams[index]?.view ?? null);
    }
    this.#refresh();
  }

  #showMain(view: DiagramElement | null): void {
    this.#shownDiagram = view;
    this.#mainTabs.hidden = this.#diagrams.length === 0;
    this.#closeDiagram.hidden = view === null;
    if (view !== null) {
      this.#closeDiagram.setAttribute("aria-label", `Close ${view.heading}`);
    }
    const tabs = [...this.#mainTablist.children] as HTMLElement[];
    tabs.forEach((tab, i) => {
      const shown = i === 0 ? view === null : this.#diagrams[i - 1].view === view;
      tab.setAttribute("aria-selected", String(shown));
      tab.tabIndex = shown ? 0 : -1;
    });
    this.#viewsPanel.hidden = view !== null;
    for (const each of this.#diagrams) {
      each.panel.hidden = each.view !== view;
    }
    this.#refresh();
  }

  #mainTabKey(event: KeyboardEvent, index: number): void {
    const count = this.#diagrams.length + 1;
    const to = moveIndex(event.key, index, count, "ArrowLeft", "ArrowRight");
    if (to !== null) {
      event.preventDefault();
      this.#showMain(to === 0 ? null : this.#diagrams[to - 1].view);
      (this.#mainTablist.children[to] as HTMLElement).focus();
    }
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

  #buildTabs(): HTMLElement {
    const tablist = el("div", { role: "tablist", "aria-label": "Below" });
    const bottom = el("div", { class: "bottom" }, tablist);
    const named: ["problems" | "find", string, HTMLElement][] = [["problems", "Problems", this.problems], ["find", "Find", this.findView]];
    named.forEach(([id, title, view], i) => {
      const tab = el("button", { type: "button", role: "tab", id: `vn-tab-${id}`, "aria-controls": `vn-panel-${id}` }, title);
      const panel = el("div", { role: "tabpanel", id: `vn-panel-${id}`, "aria-labelledby": `vn-tab-${id}` }, view);
      tab.addEventListener("click", () => this.showTab(id));
      tab.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, named.length, "ArrowLeft", "ArrowRight");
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
    try {
      await this.#run(command);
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
    this.say(`Opened ${model.displayName}`);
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
          if (await this.navigator.cutSelection()) {
            for (const view of this.#views()) {
              view.selection = [];
            }
          }
        }
        return;
      case "copy":
        this.navigator.copySelection();
        return;
      case "paste":
        this.navigator.paste();
        return;
      case "delete":
        if (model !== null && !model.isReadOnly && (this.#shownDiagram?.selectedLines.length ?? 0) > 0) {
          await this.#shownDiagram!.deleteSelected();
          return;
        }
        if (model !== null && this.#canDelete()) {
          if (await deleteSelection(this.root, model, this.navigator.selection)) {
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
      case "preferences":
        await this.#showPreferences();
        return;
      case "open-diagram": {
        const target = this.#diagramTarget();
        if (target !== null) {
          const label = model!.presentation.labelText(target.object);
          const diagram = await this.#choose("Open Diagram", target.diagrams, `Open a diagram of ${label}`);
          if (diagram !== null) {
            this.openDiagram(target.object, diagram);
          }
        }
        return;
      }
      case "arrange-all":
        await this.#shownDiagram?.arrangeAll();
        return;
      case "close-diagram":
        this.closeDiagram();
        return;
      case "save":
        if (model !== null) {
          await model.save();
          this.say(`Saved ${model.displayName}`);
        }
        return;
      case "checkout": {
        const uri = await this.#askText("Checkout", "The model's address on the server", "vellum://server/project/model",
          this.serverAddress);
        if (uri !== null && uri.trim() !== "") {
          const checkedOut = await VernacularDocument.checkout(this.#engines(), uri.trim(), this.customizations);
          await this.#replace(checkedOut);
          this.say(`Checked out ${checkedOut.displayName}`);
        }
        return;
      }
      case "save-on": {
        const uri = model === null ? null
          : await this.#askText("Save On Server", "The new model's address on the server", "vellum://server/project/model",
            this.serverAddress);
        if (model !== null && uri !== null && uri.trim() !== "") {
          const saved = await VernacularDocument.saveOn(this.#engines(), model, uri.trim(), this.customizations);
          await this.#replace(saved);
          this.say(`Saved ${model.displayName} on the server as ${saved.displayName}`);
        }
        return;
      }
      case "share":
        if (model !== null) {
          await model.share();
          this.say(`Shared ${model.displayName}`);
          this.#refresh();
        }
        return;
      case "commit": {
        const message = model === null ? null : await this.#askText("Commit", "Message", "");
        if (model !== null && message !== null) {
          await model.commit(message);
          this.say(`Committed ${model.displayName}`);
          this.#refresh();
        }
        return;
      }
      case "update":
        if (model !== null) {
          await this.#bringIn(model, () => model.update(), `Updated ${model.displayName}`);
        }
        return;
      case "sync": {
        const message = model === null ? null : await this.#askText("Sync", "Message", "");
        if (model !== null && message !== null) {
          await this.#bringIn(model, () => model.sync(message), `Synced ${model.displayName}`);
        }
        return;
      }
      case "resolve":
        if (model !== null) {
          await this.#resolve(model);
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
          this.say(`Saved ${model.displayName}`);
          this.#refresh();
        }
        return;
      }
    }
  }

  /** Runs Update or Sync; if changes conflict, says so and opens the conflict dialog. */
  async #bringIn(model: VernacularDocument, run: () => Promise<void>, done: string): Promise<void> {
    try {
      await run();
    } catch (e) {
      if (e instanceof EDocumentException && e.code === "EDOC-702") {
        this.say(`Changes another user committed conflict with yours in ${model.displayName}`);
        await this.#resolve(model);
        return;
      }
      throw e;
    }
    this.say(done);
    this.#refresh();
  }

  /** Opens the conflict dialog and resolves as the user chooses, or leaves the conflicts for later. */
  async #resolve(model: VernacularDocument): Promise<void> {
    if (await this.conflictsView.open(model)) {
      this.say(`Resolved the conflicts in ${model.displayName}; commit to send your changes`);
    } else if (model.conflictCount > 0) {
      this.say(`The conflicts in ${model.displayName} are left for later: Resolve Conflicts… settles them`);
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
      const ok = el("button", { type: "submit" }, "Sign In");
      const cancel = el("button", { type: "button" }, "Cancel");
      const form = el("form", { method: "dialog" }, el("label", {}, "User", user), el("label", {}, "Password", password),
        el("div", { class: "buttons" }, ok, cancel));
      const dialog = el("dialog", { "aria-labelledby": "vn-sign-in-title" },
        el("h2", { id: "vn-sign-in-title" }, `Sign in to ${server}`), form);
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

  /** Asks for a line of text; null if the user cancels. */
  #askText(title: string, label: string, placeholder: string, initial = ""): Promise<string | null> {
    return new Promise((resolve) => {
      const input = el("input", { type: "text", placeholder });
      input.value = initial;
      const ok = el("button", { type: "submit" }, title);
      const cancel = el("button", { type: "button" }, "Cancel");
      const form = el("form", { method: "dialog" }, el("label", {}, label, input), el("div", { class: "buttons" }, ok, cancel));
      const dialog = el("dialog", { "aria-labelledby": "vn-ask-title" }, el("h2", { id: "vn-ask-title" }, title), form);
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
    const importer = await this.#choose("Import", model.importers);
    if (importer === null) {
      return;
    }
    const file = await this.#pickFile(acceptedFiles(importer.extensions));
    if (file === null) {
      return;
    }
    await model.importFrom(importer, file);
    this.say(`Imported ${file.name}`);
  }

  /** Asks which exporter to use, if there are several, then saves what it writes or downloads it. */
  async #export(model: VernacularDocument): Promise<void> {
    const exporter = await this.#choose("Export", model.exporters);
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
      this.say(`Exported ${handle.name ?? name}`);
    } else {
      const link = el("a", { href: URL.createObjectURL(contents), download: name, hidden: true });
      this.root.append(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(link.href), 60_000);
      this.say(`Exported ${name}`);
    }
  }

  /** Shows the preference pages in a dialog until it is closed; values are kept as they are changed. */
  #showPreferences(): Promise<void> {
    return new Promise((resolve) => {
      const pages = new PreferencesElement();
      pages.pageTitle = "General";
      const close = el("button", { type: "button" }, "Close");
      const dialog = el("dialog", { class: "preferences", "aria-labelledby": "vn-preferences-title" },
        el("h2", { id: "vn-preferences-title" }, "Preferences"), pages, el("div", { class: "buttons" }, close));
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
  #choose<T extends { readonly name: string }>(title: string, choices: readonly T[], prompt = `${title} as`): Promise<T | null> {
    if (choices.length <= 1) {
      return Promise.resolve(choices[0] ?? null);
    }
    return new Promise((resolve) => {
      const heading = el("h2", { id: "vn-choose-title" }, prompt);
      const list = el("ul");
      const cancel = el("button", { type: "button" }, "Cancel");
      const dialog = el("dialog", { "aria-labelledby": "vn-choose-title" }, heading, list, el("div", { class: "buttons" }, cancel));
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
      throw new Error("This browser can't pick files");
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
    if (change === "model") {
      // A diagram whose object was deleted closes; the others' tabs show their objects' labels as they are now.
      for (const each of [...this.#diagrams]) {
        if (each.view.object?.eResource() == null) {
          this.closeDiagram(each.view);
        } else {
          each.tab.textContent = each.view.heading;
        }
      }
    }
    if (change === "server" && this.#model?.isOutOfDate) {
      this.say(`A newer version of ${this.#model.displayName} is on the server: Update or Sync brings it in`);
    }
    if (change === "model" || change === "preferences") {
      // Rows may have gone or come; show the selection's reference again.
      this.#rowsFor(this.table.rows.length > 0 ? this.table.selection : []);
    }
    this.#refresh();
  }

  #selected(event: CustomEvent<SelectDetail>): void {
    const source = event.composedPath()[0];
    const { objects, node } = event.detail;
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

  /** Shows in the table the values of the reference that holds the selected object. */
  #rowsFor(objects: readonly EObject[]): void {
    const model = this.#model;
    const object = objects[0];
    const owner = object?.eContainer() ?? null;
    const reference = object?.eContainmentFeature() ?? null;
    if (model === null || owner === null || !(reference instanceof EReference) || !reference.many) {
      if (objects.length === 0) {
        this.table.rows = [];
        this.table.caption = "";
      }
      return;
    }
    this.table.rows = model.navigator.shownValues(owner, reference);
    this.table.caption = model.presentation.nameOf(reference);
    this.table.selection = objects;
  }

  #rowsForNode(node: Exclude<TreeNode, { kind: "object" }>): void {
    const model = this.#model!;
    this.table.rows = node.kind === "partition" ? node.values : model.navigator.shownValues(node.owner, node.reference);
    this.table.caption = node.label;
  }

  #refresh(): void {
    const model = this.#model;
    this.#title.textContent = model === null ? ""
      : `${model.isSaveNeeded ? "*" : ""}${model.displayName}${model.isOutOfDate ? " (out of date)" : ""}`;
    for (const [item, entry] of this.#items) {
      item.hidden = !(entry.shown?.() ?? true);
      item.setAttribute("aria-disabled", String(!entry.enabled()));
      item.querySelector(".text")!.textContent = entry.label();
    }
  }

  readonly #items = new Map<HTMLElement, MenuItem>();

  #buildMenus(): void {
    const has = () => this.#model !== null;
    const offline = () => this.#model?.isOffline ?? false;
    const shared = () => this.#model?.isShared ?? false;
    const offlineShown = () => this.offline || offline();
    const menus: [string, MenuItem[]][] = [
      ["File", [
        { command: "new", label: () => "New…", enabled: () => this.newRoot !== null, shortcut: null },
        { command: "open", label: () => "Open…", enabled: () => true, shortcut: null },
        { command: "save", label: () => "Save", enabled: () => has() && this.#model!.isSaveNeeded, shortcut: "Ctrl+S" },
        { command: "save-as", label: () => "Save As…", enabled: has, shortcut: null },
        { command: "import", label: () => "Import…", enabled: () => has() && !this.#model!.isReadOnly, shortcut: null,
          shown: () => (this.#model?.importers.length ?? 0) > 0 },
        { command: "export", label: () => "Export…", enabled: has, shortcut: null,
          shown: () => (this.#model?.exporters.length ?? 0) > 0 },
        { command: "checkout", label: () => "Checkout…", enabled: () => true, shortcut: null, shown: () => this.offline,
          icon: "checkout" },
        { command: "save-on", label: () => "Save On Server…", enabled: () => has() && !offline(), shortcut: null,
          shown: () => this.offline && !offline(), icon: "share" },
        { command: "share", label: () => "Share", enabled: () => offline() && !this.#model!.isShared, shortcut: null,
          shown: offlineShown, icon: "share" },
        { command: "commit", label: () => "Commit…", enabled: () => shared() && !this.#model!.isReadOnly, shortcut: null,
          shown: offlineShown, icon: "commit" },
        { command: "update", label: () => "Update", enabled: shared, shortcut: null, shown: offlineShown, icon: "update" },
        { command: "sync", label: () => "Sync…", enabled: () => shared() && !this.#model!.isReadOnly, shortcut: null,
          shown: offlineShown, icon: "sync" },
        { command: "resolve", label: () => "Resolve Conflicts…", enabled: () => (this.#model?.conflictCount ?? 0) > 0,
          shortcut: null, shown: offlineShown },
        { command: "close", label: () => "Close", enabled: has, shortcut: null },
      ]],
      ["Edit", [
        { command: "undo", label: () => this.#model?.undoLabel ?? "Undo", enabled: () => this.#model?.canUndo ?? false, shortcut: "Ctrl+Z" },
        { command: "redo", label: () => this.#model?.redoLabel ?? "Redo", enabled: () => this.#model?.canRedo ?? false, shortcut: "Ctrl+Y" },
        { command: "cut", label: () => "Cut", enabled: () => this.#canDelete() && this.navigator.selectedNode !== null,
          shortcut: "Ctrl+X" },
        { command: "copy", label: () => "Copy", enabled: () => this.navigator.selectedNode !== null, shortcut: "Ctrl+C" },
        { command: "paste", label: () => "Paste", enabled: () => this.#model !== null && this.navigator.pasteRefusal === null,
          shortcut: "Ctrl+V" },
        { command: "delete", label: () => "Delete", enabled: () => this.#canDelete(), shortcut: "Delete" },
        { command: "find", label: () => "Find…", enabled: has, shortcut: "Ctrl+F" },
        { command: "preferences", label: () => "Preferences…", enabled: () => true, shortcut: null,
          shown: () => Preferences.default.allDeclared().length > 0 },
      ]],
      ["Diagram", [
        { command: "open-diagram", label: () => "Open Diagram…", enabled: () => this.#diagramTarget() !== null, shortcut: null },
        { command: "arrange-all", label: () => "Arrange All", enabled: () => this.#shownDiagram !== null, shortcut: null },
        { command: "close-diagram", label: () => "Close Diagram", enabled: () => this.#shownDiagram !== null, shortcut: null },
      ]],
    ];
    const buttons: HTMLButtonElement[] = [];
    menus.forEach(([title, entries], m) => {
      const id = `vn-menu-${title.toLowerCase()}`;
      const button = el("button", {
        type: "button",
        role: "menuitem",
        "aria-haspopup": "menu",
        "aria-expanded": "false",
        "aria-controls": id,
        tabindex: m === 0 ? 0 : -1,
      }, title);
      const menu = el("div", { role: "menu", id, "aria-label": title, hidden: true });
      const items = entries.map((entry) => {
        const icon = entry.icon === undefined ? null : offlineIcon(entry.icon);
        const item = el("div", { role: "menuitem", tabindex: -1 },
          el("span", { class: "lead" }, ...(icon === null ? [] : [el("img", { src: icon, alt: "" })]),
            el("span", { class: "text" }, entry.label())),
          el("span", { class: "shortcut", "aria-hidden": "true" }, entry.shortcut ?? ""));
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

  /** Whether Edit > Delete can delete: objects are selected in the navigator of a document that can change. */
  #canDelete(): boolean {
    return this.#model !== null && !this.#model.isReadOnly
      && (this.navigator.selection.length > 0 || (this.#shownDiagram?.selectedLines.length ?? 0) > 0);
  }

  #shortcut(event: KeyboardEvent): void {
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
      : !event.shiftKey && key === "v" ? "paste"
      : null;
    if (command === null) {
      return;
    }
    // Text fields and other elements keep their own Cut, Copy and Paste; the navigator handles its own.
    const target = event.composedPath()[0];
    if ((command === "cut" || command === "copy" || command === "paste")
      && (target instanceof HTMLInputElement || target instanceof HTMLTextAreaElement || target instanceof HTMLSelectElement
        || (target instanceof HTMLElement && target.isContentEditable) || window.getSelection()?.isCollapsed === false)) {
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
