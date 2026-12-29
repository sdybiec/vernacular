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
 * `<vn-navigator>`: the model as a tree, following the WAI-ARIA tree pattern, with the navigator's
 * tabs, labels, icons and decorators, and the selected objects' actions in a context menu. Objects are dragged to move
 * them, with Ctrl to copy them and Ctrl and Shift to link them; Cut, Copy and Paste work on the selected row.
 */

import type { EObject } from "@emf-sapwood/core";

import { nodeLabel, type GroupNode, type NavigatorTab, type PartitionNode, type TreeNode } from "../navigator.ts";
import type { Presentation } from "../presentation.ts";
import type { ObjectAction } from "../actions.ts";
import type { DocumentChange, NewChild } from "../document.ts";
import {
  attempt, decoratedIcon, el, isTextField, menuItemContent, moveIndex, objectLabel, plainIcon, styledText, VernacularElement,
} from "./base.ts";
import { ChoiceSearch } from "../choice-search.ts";
import { CHOICE_STYLE, choiceField } from "./choice-field.ts";
import { cutSelection, deleteSelection } from "./delete.ts";
import { mayHoldOthers, pastedText, putOnClipboard, readClipboard } from "./system-clipboard.ts";
import type { DropPlan } from "../drag-and-drop.ts";
import { some } from "../deletion.ts";
import { draggedObjects, endDrag, locationIn, operationOf, startDrag } from "./drag.ts";
import { GROUP_ICON, PARTITION_ICON } from "./icons.ts";
import { OPEN_DIAGRAM_EVENT, type OpenDiagramDetail } from "./diagram.ts";
import { LONG_LIST, RowWindow } from "./rows.ts";
import { NewObjectElement } from "./new-object.ts";

/** A row of the tree: a node, where it is, and whether it has children. */
export interface TreeRow {
  readonly node: TreeNode;
  readonly key: string;
  readonly level: number;
  readonly expandable: boolean;
  /** Its place among the rows with the same parent, from 1, and how many those are. */
  readonly position: number;
  readonly siblings: number;
}

const ids = new WeakMap<EObject, number>();
let nextId = 1;

function idOf(object: EObject): number {
  let id = ids.get(object);
  if (id === undefined) {
    ids.set(object, (id = nextId++));
  }
  return id;
}

/** A node's identity across renders: nodes are made afresh each time. */
export function nodeKey(node: TreeNode): string {
  switch (node.kind) {
    case "object":
      return `o${idOf(node.object)}`;
    case "group":
      return `g${idOf(node.owner)}.${node.reference.name}`;
    case "partition":
      return `p${idOf(node.owner)}.${node.reference.name}.${String(node.key)}`;
  }
}

/** A group's or partition's label, after its icon, or a folder or a stack of rows if it has none of its own. */
export function arrangedLabel(node: GroupNode | PartitionNode, presentation: Presentation): HTMLElement {
  if (node.kind === "group") {
    const text = styledText(presentation.groupSegments(node.owner, node.reference));
    const image = presentation.groupImageOf(node.reference) ?? GROUP_ICON;
    const decorations = presentation.groupDecorationsOf(node.owner, node.reference);
    return el("span", { class: "label" }, decorations.size === 0 ? plainIcon(image) : decoratedIcon(image, decorations), text);
  }
  const text = el("span", {}, nodeLabel(node, presentation));
  return el("span", { class: "label" }, plainIcon(presentation.partitionImageOf(node.reference) ?? PARTITION_ICON), text);
}

export class NavigatorElement extends VernacularElement {
  /** The wizard New opens; set its `replacements` to replace wizards or pages per class. */
  readonly wizard = new NewObjectElement();
  /** Draws the rows in view. */
  protected readonly window = new RowWindow(this);
  readonly #expanded = new Set<string>();
  /** The roots shown above their tabs' lists so far: each starts expanded, and stays as the user leaves it. */
  readonly #shownRoots = new WeakSet<EObject>();
  #focused: string | null = null;
  #selectedKey: string | null = null;
  /** The objects Move To… puts at the next row chosen, or null. */
  #moving: readonly EObject[] | null = null;
  /** The row that {@link reveal} asks to be scrolled to once it is drawn, or null. */
  #revealed: string | null = null;
  #tab = 0;
  #shownTab: NavigatorTab | null = null;
  #rows: TreeRow[] = [];
  #message = "";

  constructor() {
    super();
    this.kept.add(this.wizard);
    this.root.append(this.wizard);
    this.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && this.#moving !== null && !event.defaultPrevented) {
        event.preventDefault();
        this.cancelMove();
      }
    });
  }

  protected css(): string {
    return `
[role="tablist"] { display: flex; gap: 2px; border-bottom: 1px solid var(--_border); }
[role="tab"] { border: 0; background: none; font: inherit; padding: 4px 10px; cursor: pointer; }
[role="tab"][aria-selected="true"] { border-bottom: 2px solid var(--_accent); background: none; }
[role="tree"] { list-style: none; margin: 0; padding: 2px 0; }
[role="treeitem"] { display: flex; align-items: center; gap: 2px; padding: 1px 6px; cursor: default; white-space: nowrap; }
.twisty { display: inline-block; width: 14px; text-align: center; color: var(--_muted); flex: none; }
[role="menu"] { position: fixed; z-index: 10; background: var(--_background); border: 1px solid var(--_border);
  box-shadow: 0 4px 12px rgb(0 0 0 / 15%); padding: 4px 0; min-width: 160px; }
[role="menuitem"] { padding: 4px 12px; cursor: default; }
[role="menuitem"][aria-disabled="true"] { color: var(--_muted); }
[role="menuitem"]:focus { background: var(--_selection); outline: none; }
[role="status"] { color: var(--_error); padding: 2px 6px; }
[data-key][data-drop="on"] { outline: 2px solid var(--_accent); outline-offset: -2px; }
[data-key][data-drop="before"] { box-shadow: inset 0 2px 0 var(--_accent); }
[data-key][data-drop="after"] { box-shadow: inset 0 -2px 0 var(--_accent); }
[data-key][data-drop="refused"] { cursor: no-drop; }
dialog { border: 1px solid var(--_border); padding: 12px 16px; min-width: 280px; }
dialog h2 { font-size: 1.05em; margin: 0 0 8px; }
dialog label { display: block; margin: 6px 0 2px; }
dialog input, dialog select { width: 100%; box-sizing: border-box; font: inherit; }
dialog [role="alert"] { color: var(--_error); min-height: 1.2em; margin: 6px 0; }
dialog .buttons { display: flex; justify-content: flex-end; gap: 6px; margin-top: 8px; }
dialog ul.deletion { margin: 4px 0; padding-left: 1.2em; max-height: 40vh; overflow: auto; }
${CHOICE_STYLE}`;
  }

  /** The objects at the top of the tree: the document's root, unless set. */
  #roots(): EObject[] {
    const model = this.model;
    return model === null ? [] : [model.root];
  }

  /** The tabs above the tree; none are shown for fewer than two. */
  protected tabs(): NavigatorTab[] {
    const model = this.model;
    const roots = this.#roots();
    return model === null || roots.length !== 1 ? [] : model.navigator.tabs(roots[0].eClass());
  }

  /** The nodes at the top, for a tree of something other than the document; null for the document's. */
  protected topNodes(): readonly TreeNode[] | null {
    return null;
  }

  /** Puts nodes with the same parent in the order to show them in: the model's, unless overridden. */
  protected arrange(nodes: readonly TreeNode[]): readonly TreeNode[] {
    return nodes;
  }

  /** Expands nodes, so their children show. */
  expand(...nodes: readonly TreeNode[]): void {
    nodes.forEach((node) => this.#expanded.add(nodeKey(node)));
    this.render();
  }

  collapse(node: TreeNode): void {
    this.#expanded.delete(nodeKey(node));
    this.render();
  }

  /** The nodes shown, top to bottom, as the tree has them expanded. */
  get visibleNodes(): TreeNode[] {
    return this.#rows.map((row) => row.node);
  }

  #computeRows(): TreeRow[] {
    const model = this.model;
    if (model === null) {
      return [];
    }
    const navigator = model.navigator;
    const tabs = this.tabs();
    const tab = tabs.length > 1 ? tabs[Math.min(this.#tab, tabs.length - 1)] : null;
    const rows: TreeRow[] = [];
    const each = (nodes: readonly TreeNode[], level: number) =>
      nodes.forEach((node, i) => visit(node, level, i + 1, nodes.length));
    const visit = (node: TreeNode, level: number, position: number, siblings: number) => {
      const key = nodeKey(node);
      let expandable: boolean | null = null;
      // Most rows of a long tree are never drawn, so what only drawn rows show is worked out then.
      const row = { node, key, level, position, siblings, get expandable() {
        return expandable ??= navigator.hasChildren(node);
      } };
      rows.push(row);
      if (this.#expanded.has(key) && row.expandable) {
        each(this.arrange(navigator.children(node)), level + 1);
      }
    };
    const top = this.topNodes();
    if (top !== null) {
      each(this.arrange(top), 1);
      return rows;
    }
    const roots = navigator.roots(this.#roots());
    for (const [i, root] of roots.entries()) {
      if (tab?.showsRoot === true && root.kind === "object") {
        const key = nodeKey(root);
        if (!this.#shownRoots.has(root.object)) {
          this.#shownRoots.add(root.object);
          this.#expanded.add(key);
        }
        const children = navigator.tabChildren(root.object, tab);
        rows.push({ node: root, key, level: 1, expandable: children.length > 0, position: i + 1, siblings: roots.length });
        if (this.#expanded.has(key)) {
          each(children, 2);
        }
      } else if (tab !== null && root.kind === "object") {
        // Under tabs, the root's children for the chosen tab show at the top.
        each(navigator.tabChildren(root.object, tab), 1);
      } else {
        visit(root, 1, i + 1, roots.length);
      }
    }
    return rows;
  }

  protected render(): void {
    const model = this.model;
    if (model === null) {
      this.replace(el("div", { class: "empty" }, "No document"));
      return;
    }
    this.#rows = this.#computeRows();
    const nodes: Node[] = [];
    const tabs = this.tabs();
    this.#shownTab = tabs[this.#tab] ?? null;
    if (tabs.length > 1) {
      const list = el("div", { role: "tablist", "aria-label": "Navigator" });
      tabs.forEach((tab, i) => {
        const button = el("button", {
          role: "tab",
          type: "button",
          "aria-selected": String(i === this.#tab),
          tabindex: i === this.#tab ? 0 : -1,
        }, tab.title);
        button.addEventListener("click", () => {
          this.#tab = i;
          this.render();
        });
        button.addEventListener("keydown", (event) => {
          const to = moveIndex(event.key, i, tabs.length, "ArrowLeft", "ArrowRight");
          if (to !== null) {
            event.preventDefault();
            this.#tab = to;
            this.render();
            (this.root.querySelectorAll('[role="tab"]')[to] as HTMLElement | undefined)?.focus();
          }
        });
        list.append(button);
      });
      nodes.push(list);
    }
    if (!this.#rows.some((row) => row.key === this.#focused)) {
      this.#focused = this.#rows[0]?.key ?? null;
    }
    nodes.push(this.drawTree(this.#rows));
    nodes.push(el("div", { role: "status" }, this.#message));
    const hadFocus = this.root.activeElement !== null;
    this.replace(...nodes);
    this.window.settle();
    if (this.#revealed !== null) {
      this.window.show(this.#rows.findIndex((row) => row.key === this.#revealed));
      this.#revealed = null;
    }
    if (hadFocus) {
      this.focusRow(this.#focused);
    }
  }

  /** Draws the rows; each row's element has its key as `data-key`, and is given to {@link wire}. */
  protected drawTree(rows: readonly TreeRow[]): HTMLElement {
    const model = this.model!;
    const tree = el("ul", { role: "tree", "aria-label": model.displayName });
    this.window.fill(tree, rows.length, (index) => {
      const row = rows[index];
      const item = el("li", {
        role: "treeitem",
        ...this.rowAttributes(row),
        tabindex: row.key === this.#focused ? 0 : -1,
        style: `padding-left: ${(row.level - 1) * 16 + 6}px`,
      });
      item.append(this.twisty(row),
        row.node.kind === "object" ? objectLabel(model, row.node.object) : arrangedLabel(row.node, model.presentation));
      this.wire(item, row, index);
      return item;
    }, () => this.pinned(rows));
    return tree;
  }

  /** The rows that are drawn even when they are out of view: the one with the focus. */
  protected pinned(rows: readonly TreeRow[]): number[] {
    return [rows.findIndex((row) => row.key === this.#focused)];
  }

  /** The attributes of a row's element that say where it is in the tree and whether it is selected and expanded. */
  protected rowAttributes(row: TreeRow): Record<string, string | number | null> {
    return {
      "aria-level": row.level,
      "aria-selected": String(row.key === this.#selectedKey),
      "aria-expanded": row.expandable ? String(this.isExpanded(row)) : null,
      ...(this.#rows.length > LONG_LIST ? { "aria-posinset": row.position, "aria-setsize": row.siblings } : {}),
      "data-key": row.key,
    };
  }

  /** What expands and collapses a row by the mouse, or the space for it. */
  protected twisty(row: TreeRow): HTMLElement {
    const twisty = el("span", { class: "twisty", "aria-hidden": "true" }, row.expandable ? (this.isExpanded(row) ? "▾" : "▸") : "");
    twisty.addEventListener("click", (event) => {
      event.stopPropagation();
      this.#toggle(row);
    });
    twisty.addEventListener("dblclick", (event) => event.stopPropagation());
    return twisty;
  }

  /** Makes a row's element choose and expand the row, handle its keys, open its menu, and take part in dragging. */
  protected wire(item: HTMLElement, row: TreeRow, index: number): void {
    // While Move To… waits for a place, choosing a row chooses it; the arrow keys and the twisties work as always.
    item.addEventListener("click", (event) => {
      if (this.#moving !== null && !(event.composedPath()[0] as Element).classList.contains("twisty")) {
        event.stopImmediatePropagation();
        this.#choosePlace(row, event.clientX, event.clientY);
      }
    }, true);
    item.addEventListener("keydown", (event) => {
      if (this.#moving !== null && (event.key === "Enter" || event.key === " ")) {
        event.preventDefault();
        event.stopImmediatePropagation();
        const box = item.getBoundingClientRect();
        this.#choosePlace(row, box.left + 16, box.bottom);
      }
    }, true);
    item.addEventListener("click", () => this.#choose(row));
    item.addEventListener("dblclick", () => row.expandable && this.#toggle(row));
    item.addEventListener("keydown", (event) => this.key(event, row, index));
    // Ctrl+V: the browser gives what is on the clipboard with the event, without asking the user.
    item.addEventListener("paste", (event) => {
      if (isTextField(event.composedPath()[0])) {
        return;
      }
      event.preventDefault();
      if (this.#selectedKey !== row.key) {
        this.#choose(row);
      }
      void this.paste(pastedText(event));
    });
    item.addEventListener("contextmenu", (event) => {
      event.preventDefault();
      this.#choose(row);
      this.#menu(event.clientX, event.clientY, row.node);
    });
    this.#dragAndDrop(item, row);
  }

  /** The key of the row that has the focus, or null for an empty tree. */
  protected get focusedKey(): string | null {
    return this.#focused;
  }

  protected isExpanded(row: TreeRow): boolean {
    return this.#expanded.has(row.key);
  }

  /** The model's files may give other tabs: keeps showing the one shown, by its title or what it shows. */
  protected changed(change: DocumentChange): void {
    if (change === "settings" && this.#shownTab !== null) {
      const shown = this.#shownTab;
      const tabs = this.tabs();
      const titled = tabs.findIndex((tab) => tab.title === shown.title);
      const same = titled >= 0 ? titled : tabs.findIndex((tab) => tab.references.some((each) => shown.references.includes(each)));
      this.#tab = Math.max(0, same);
    }
    super.changed(change);
  }

  protected selectionChanged(): void {
    const selected = this.selection;
    if (selected.length === 1) {
      const key = nodeKey({ kind: "object", object: selected[0] });
      if (key !== this.#selectedKey) {
        this.#selectedKey = key;
        this.reveal(selected[0]);
      }
    }
    this.render();
  }

  /** Expands everything above an object, and chooses the tab that shows it, so it is visible. */
  protected reveal(object: EObject): void {
    const model = this.model;
    if (model === null) {
      return;
    }
    const navigator = model.navigator;
    let current: EObject = object;
    for (let parent = navigator.parent(current); parent !== null; parent = navigator.parent(current)) {
      this.#expanded.add(nodeKey(parent));
      if (parent.kind === "partition") {
        const label = model.presentation.grouping(parent.owner.eClass(), parent.reference)?.label ?? null;
        if (label !== null) {
          this.#expanded.add(nodeKey({ kind: "group", owner: parent.owner, reference: parent.reference, label }));
        }
      }
      const owner = parent.kind === "object" ? parent.object : parent.owner;
      if (owner === model.root) {
        this.#expanded.add(nodeKey({ kind: "object", object: owner }));
        const reference = current.eContainmentFeature();
        const tab = this.tabs().findIndex((each) => each.references.some((r) => r === reference));
        if (tab >= 0) {
          this.#tab = tab;
        }
      }
      current = owner;
    }
    this.#focused = this.#revealed = nodeKey({ kind: "object", object });
  }

  /** The row last chosen, or null. */
  get selectedNode(): TreeNode | null {
    return this.#rows.find((row) => row.key === this.#selectedKey)?.node ?? null;
  }

  /** Puts copies of the selected objects on the document's clipboard, and as XMI on the system clipboard. */
  copySelection(): void {
    const node = this.selectedNode;
    const model = this.model;
    if (model === null || node === null) {
      return;
    }
    model.copy(node.kind === "object" ? this.selection : [node]);
    putOnClipboard(model.clipboard.text);
    this.status(`Copied ${model.clipboard.objects.length === 1 ? model.presentation.labelText(model.clipboard.objects[0])
      : `${model.clipboard.objects.length} objects`}.`);
  }

  /** Cuts the selected objects, after asking when other objects change too. */
  cutSelection(): Promise<boolean> {
    const node = this.selectedNode;
    const model = this.model;
    if (model === null || node === null || model.isReadOnly) {
      return Promise.resolve(false);
    }
    return cutSelection(this.root, model, node.kind === "object" ? this.selection : [node]).then((cut) => {
      if (cut) {
        this.select([]);
      }
      this.focusRow(this.#focused);
      return cut;
    });
  }

  /**
   * Why Paste can't paste into the selected row now, or null if it can, or if only reading the system clipboard, which
   * another tab may have copied to, can tell.
   */
  get pasteRefusal(): string | null {
    const node = this.#pasteTarget;
    const model = this.model;
    if (model === null || node === null) {
      return "nothing is selected";
    }
    return mayHoldOthers(model.clipboard.text) ? model.pasteTargetRefusal(node) : model.planPaste(node).reason;
  }

  /**
   * Pastes copies into the selected row and selects them: the objects in `text`, or on the system clipboard when it is
   * left out, or else the document's own copies. Says why in the status line if it can't, and how many references to
   * objects that weren't copied were left out.
   */
  async paste(text?: string | null): Promise<void> {
    const model = this.model;
    if (model === null || this.#pasteTarget === null) {
      return;
    }
    let refused = false;
    if (text === undefined) {
      ({ text, refused } = await readClipboard());
    }
    // Reading may have asked the user first, so what is selected is looked at only now.
    const node = this.#pasteTarget;
    if (this.model !== model || node === null) {
      return;
    }
    const reason = (text === null ? null : model.receive(text))
      ?? (refused && model.clipboard.isEmpty && model.pasteTargetRefusal(node) === null
        ? "the browser doesn't let this page read the clipboard; press Ctrl+V instead" : model.planPaste(node).reason);
    if (reason !== null) {
      this.status(`Can't paste: ${reason}.`);
      return;
    }
    attempt(() => {
      const pasted = model.paste(node);
      const leftOut = model.clipboard.leftOut;
      this.status(leftOut === 0 ? "" : leftOut === 1 ? "Pasted. 1 reference to an object that wasn't copied was left out."
        : `Pasted. ${leftOut} references to objects that weren't copied were left out.`);
      if (pasted.length > 0) {
        this.reveal(pasted[0]);
        this.#selectedKey = nodeKey({ kind: "object", object: pasted[0] });
        this.select(pasted.slice(0, 1));
      }
    }, (message) => this.status(message));
  }

  /** Where Paste goes: the selected row, or the document's root when the tree has no rows, as in a new document. */
  get #pasteTarget(): TreeNode | null {
    const model = this.model;
    return this.selectedNode ?? (model !== null && this.#rows.length === 0 ? { kind: "object", object: model.root } : null);
  }

  /** Lets a row's objects be dragged, and objects be dropped on it. */
  #dragAndDrop(item: HTMLElement, row: TreeRow): void {
    const model = this.model;
    if (model === null) {
      return;
    }
    const node = row.node;
    if (node.kind === "object") {
      item.draggable = true;
      item.addEventListener("dragstart", (event) => {
        const objects = this.selection.includes(node.object) ? this.selection : [node.object];
        startDrag(event, model, objects);
      });
      item.addEventListener("dragend", () => {
        endDrag();
        this.#clearDrop();
      });
    }
    let said: string | null = null;
    const plan = (event: DragEvent) => {
      const objects = draggedObjects(model);
      return objects === null ? null : model.planDrop(node, objects, { location: locationIn(event, item), operation: operationOf(event) });
    };
    item.addEventListener("dragover", (event) => {
      const decided = plan(event);
      if (decided === null) {
        return;
      }
      event.preventDefault();
      this.#clearDrop(item);
      if (decided.operation === null) {
        item.dataset.drop = "refused";
        if (event.dataTransfer !== null) {
          event.dataTransfer.dropEffect = "none";
        }
        const message = `Can't drop here: ${decided.reason ?? "it isn't allowed"}.`;
        if (message !== said) {
          said = message;
          this.status(message);
        }
        return;
      }
      item.dataset.drop = decided.place;
      if (event.dataTransfer !== null) {
        event.dataTransfer.dropEffect = decided.operation;
      }
      if (said !== null) {
        said = null;
        this.status("");
      }
    });
    item.addEventListener("dragleave", (event) => {
      if (!item.contains(event.relatedTarget as Node | null)) {
        delete item.dataset.drop;
      }
    });
    item.addEventListener("drop", (event) => {
      const decided = plan(event);
      if (decided === null) {
        return;
      }
      event.preventDefault();
      this.#clearDrop();
      endDrag();
      if (decided.operation === null) {
        this.status(`Can't drop here: ${decided.reason ?? "it isn't allowed"}.`);
        return;
      }
      this.#drop(decided, row);
    });
  }

  /** Carries out an allowed drop on a row, and shows what was dropped. */
  #drop(decided: DropPlan, row: TreeRow): void {
    attempt(() => {
      const dropped = this.model!.drop(decided);
      if (decided.operation !== "link" && dropped.length > 0) {
        this.reveal(dropped[0]);
        this.#selectedKey = nodeKey({ kind: "object", object: dropped[0] });
        this.select(dropped.slice(0, 1));
      } else {
        this.#focused = row.key;
      }
      this.status("");
      // Keys go to the tree once it has rendered again, so Undo is a key away.
      queueMicrotask(() => this.focusRow(this.#focused));
    }, (message) => this.status(message));
  }

  /** Whether Move To… is waiting for the row where the objects go. */
  get isMoving(): boolean {
    return this.#moving !== null;
  }

  /**
   * Move To…: does what dragging the selected objects does, without dragging. The next row chosen, with Enter or a click,
   * offers what can be done with them there: moving, copying or linking them, on, before or after it. Escape cancels.
   * Returns whether it started.
   */
  startMove(): boolean {
    const model = this.model;
    const objects = this.selection;
    if (model === null || model.isReadOnly || objects.length === 0) {
      return false;
    }
    this.#moving = objects;
    this.status(`Choose where to put ${some(objects, model.presentation)}: press Enter on a row, or click it. Escape cancels.`);
    this.focusRow(this.#focused);
    return true;
  }

  /** Forgets the objects Move To… was given. */
  cancelMove(): void {
    if (this.#moving !== null) {
      this.#moving = null;
      this.status("");
    }
  }

  /** Offers what can be done at a row with the objects Move To… was given, or says why nothing can. */
  #choosePlace(row: TreeRow, x: number, y: number): void {
    const model = this.model;
    const objects = this.#moving;
    if (model === null || objects === null) {
      return;
    }
    this.#focused = row.key;
    this.render();
    this.focusRow(row.key);
    if (objects.some((object) => object.eResource() === null)) {
      this.cancelMove(); // deleted meanwhile
      return;
    }
    const choices = model.dropChoices(row.node, objects);
    if (choices.length === 0) {
      this.status(`Can't drop here: ${model.planDrop(row.node, objects).reason ?? "it isn't allowed"}.`);
      return;
    }
    this.#showMenu(x, y, [
      ...choices.map(({ label, plan }) => ({
        label,
        reason: null,
        run: () => {
          this.#moving = null;
          this.#drop(plan, row);
        },
      })),
      { label: "Cancel", reason: null, run: () => this.cancelMove() },
    ]);
  }

  /** Takes the drop indicators off every row but `except`. */
  #clearDrop(except: Element | null = null): void {
    for (const each of this.root.querySelectorAll<HTMLElement>("[data-drop]")) {
      if (each !== except) {
        delete each.dataset.drop;
      }
    }
  }

  #choose(row: TreeRow): void {
    this.#selectedKey = row.key;
    this.#focused = row.key;
    this.#message = "";
    const objects = row.node.kind === "object" ? [row.node.object] : [];
    this.select(objects, row.node);
    this.focusRow(row.key);
  }

  #toggle(row: TreeRow): void {
    if (this.#expanded.has(row.key)) {
      this.#expanded.delete(row.key);
    } else {
      this.#expanded.add(row.key);
    }
    this.#focused = row.key;
    this.render();
    this.focusRow(row.key);
  }

  /** Moves the focus to a row. */
  protected focusRow(key: string | null): void {
    if (key === null) {
      return;
    }
    const item = this.root.querySelector<HTMLElement>(`[data-key="${CSS.escape(key)}"]`);
    item?.focus();
  }

  /** Handles a key pressed on a row. */
  protected key(event: KeyboardEvent, row: TreeRow, index: number): void {
    const rows = this.#rows;
    const to = moveIndex(event.key, index, rows.length);
    if (to !== null) {
      event.preventDefault();
      this.#focused = rows[to].key;
      this.render();
      this.focusRow(this.#focused);
      return;
    }
    switch (event.key) {
      case "ArrowRight":
        event.preventDefault();
        if (row.expandable && !this.#expanded.has(row.key)) {
          this.#toggle(row);
        } else if (row.expandable && rows[index + 1] !== undefined) {
          this.#focused = rows[index + 1].key;
          this.render();
          this.focusRow(this.#focused);
        }
        break;
      case "ArrowLeft": {
        event.preventDefault();
        if (row.expandable && this.#expanded.has(row.key)) {
          this.#toggle(row);
        } else {
          for (let i = index - 1; i >= 0; i--) {
            if (rows[i].level < row.level) {
              this.#focused = rows[i].key;
              this.render();
              this.focusRow(this.#focused);
              break;
            }
          }
        }
        break;
      }
      case "Enter":
      case " ":
        event.preventDefault();
        this.#choose(row);
        break;
      case "Delete":
        event.preventDefault();
        this.#choose(row);
        this.#delete(row.node);
        break;
      case "c":
      case "x":
        if ((event.ctrlKey || event.metaKey) && !event.altKey && !event.shiftKey) {
          event.preventDefault();
          if (this.#selectedKey !== row.key) {
            this.#choose(row);
          }
          if (event.key === "c") {
            this.copySelection();
          } else {
            void this.cutSelection();
          }
        }
        break;
      case "ContextMenu":
      case "F10":
        if (event.key === "ContextMenu" || event.shiftKey) {
          event.preventDefault();
          this.#choose(row);
          const box = (event.target as HTMLElement).getBoundingClientRect();
          this.#menu(box.left + 16, box.bottom, row.node);
        }
        break;
    }
  }

  /**
   * Shows a menu for a row: New for what can be made in it, then the selected objects' actions. A group or partition
   * offers New for its reference, in the object that holds it.
   */
  #menu(x: number, y: number, node: TreeNode): void {
    const model = this.model;
    if (model === null) {
      return;
    }
    const objects = node.kind === "object" ? this.selection : [];
    const parent = node.kind === "object" ? (objects.length === 1 ? objects[0] : null) : node.owner;
    const actions = objects.length === 0 ? [] : model.actionsFor(objects);
    const children = parent === null ? [] : model.newChildren(parent)
      .filter((child) => node.kind === "object" ? this.#offers(node.object, child) : child.reference === node.reference);
    const diagrams = node.kind === "object" && objects.length === 1 ? model.diagrams.diagramsOf(objects[0].eClass()) : [];
    this.#showMenu(x, y, [
      ...children.map((child) => ({
        label: `New ${child.label}`,
        image: model.presentation.classImage(child.eClass),
        reason: null,
        run: () => this.#create(parent!, child),
      })),
      ...actions.map((action) => ({
        label: action.label,
        image: action.image,
        reason: action.whyDisabled(objects),
        run: () => {
          if (action.needsArguments) {
            this.#ask(action, objects);
            return;
          }
          attempt(() => model.run(action, objects), (message) => {
            this.#message = message;
            this.render();
          });
        },
      })),
      ...diagrams.map((diagram) => ({
        label: `Open Diagram: ${diagram.name}`,
        reason: null,
        run: () => this.dispatchEvent(new CustomEvent<OpenDiagramDetail>(OPEN_DIAGRAM_EVENT, {
          detail: { object: objects[0], diagram },
          bubbles: true,
          composed: true,
        })),
      })),
      {
        label: "Cut",
        reason: model.isReadOnly ? "The document is read-only." : null,
        run: () => void this.cutSelection(),
      },
      {
        label: "Copy",
        reason: null,
        run: () => this.copySelection(),
      },
      {
        label: "Paste",
        reason: sentence(this.pasteRefusal),
        run: () => void this.paste(),
      },
      ...(node.kind !== "object" ? [] : [this.#moving !== null
        ? { label: "Cancel Move", reason: null, run: () => this.cancelMove() }
        : { label: "Move To…", reason: model.isReadOnly ? "The document is read-only." : null, run: () => void this.startMove() }]),
      {
        label: "Delete",
        reason: model.isReadOnly ? "The document is read-only." : null,
        run: () => this.#delete(node),
      },
    ]);
  }

  /** Shows a menu at a point of the page, with the focus on its first item. */
  #showMenu(x: number, y: number, entries: readonly { label: string; image?: string | null; reason: string | null; run: () => void }[]): void {
    this.root.querySelector('[role="menu"]')?.remove();
    const menu = el("div", { role: "menu", "aria-label": "Actions", style: `left: ${x}px; top: ${y}px` });
    let open = true;
    const close = (refocus: boolean) => {
      // Removing the menu takes focus from it, and its focusout handler closes it again: close only once.
      if (!open) {
        return;
      }
      open = false;
      menu.remove();
      if (refocus) {
        this.focusRow(this.#focused);
      }
    };
    const icons = entries.some((entry) => entry.image);
    const items = entries.map((entry) => {
      const reason = entry.reason;
      const item = el("div", {
        role: "menuitem",
        tabindex: -1,
        "aria-disabled": reason !== null ? "true" : null,
        title: reason,
      }, ...menuItemContent(entry.label, entry.image ?? null, reason, icons));
      const run = () => {
        if (reason !== null) {
          return;
        }
        close(true);
        entry.run();
      };
      item.addEventListener("click", run);
      item.addEventListener("keydown", (event) => {
        const index = items.indexOf(item);
        const to = moveIndex(event.key, index, items.length);
        if (to !== null) {
          event.preventDefault();
          items[to].focus();
        } else if (event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          run();
        } else if (event.key === "Escape" || event.key === "Tab") {
          event.preventDefault();
          close(true);
        }
      });
      return item;
    });
    menu.append(...items);
    menu.addEventListener("focusout", (event) => {
      if (!menu.contains(event.relatedTarget as Node | null)) {
        close(false);
      }
    });
    this.root.append(menu);
    items[0].focus();
  }

  /** Asks for an operation's arguments in a dialog, then runs it; Cancel runs nothing. */
  /**
   * Deletes the selected objects, or a group's or partition's values, after asking when other objects change too.
   */
  #delete(node: TreeNode): void {
    const model = this.model;
    if (model === null || model.isReadOnly) {
      return;
    }
    const selection = node.kind === "object" ? this.selection : [node];
    deleteSelection(this.root, model, selection).then((deleted) => {
      if (deleted) {
        this.select([]);
      }
      this.focusRow(this.#focused);
    }, (e: unknown) => {
      this.#message = e instanceof Error ? e.message : String(e);
      this.render();
    });
  }

  /** Whether an object offers a new child here: a root above its tab's lists offers only what the tab shows. */
  #offers(parent: EObject, child: NewChild): boolean {
    const tab = this.#shownTab;
    return parent !== this.model?.root || tab?.showsRoot !== true || tab.references.includes(child.reference);
  }

  /** Makes a new object through the wizard, or at once when it needs none, then selects it. */
  #create(parent: EObject, child: NewChild): void {
    this.wizard.model = this.model;
    this.wizard.create(parent, child).then((made) => {
      if (made !== null) {
        this.select([made]);
      }
      this.focusRow(this.#focused);
    }, (e: unknown) => {
      this.#message = e instanceof Error ? e.message : String(e);
      this.render();
    });
  }

  #ask(action: ObjectAction, objects: readonly EObject[]): void {
    const model = this.model;
    if (model === null) {
      return;
    }
    const args = model.argumentsFor(action, objects[0]);
    const problem = el("div", { role: "alert" });
    const fields: HTMLElement[] = [];
    const inputs: (HTMLInputElement | HTMLSelectElement)[] = [];
    args.arguments.forEach((argument, index) => {
      const id = `argument-${index}`;
      const label = el("label", { for: id }, argument.required ? `${argument.label} *` : argument.label);
      let input: HTMLInputElement | HTMLSelectElement;
      if (argument.isText) {
        input = el("input", { id, type: argument.isDay ? "date" : "text", value: argument.typedText, title: argument.description,
          "aria-required": argument.required ? "true" : null });
        input.addEventListener("change", () => {
          argument.setText((input as HTMLInputElement).value);
          input.setAttribute("aria-invalid", argument.error === null ? "false" : "true");
        });
      } else {
        const choices = argument.choices;
        if (ChoiceSearch.isLong(choices)) {
          const choice = choiceField({
            id,
            attributes: { title: argument.description, "aria-required": argument.required ? "true" : null },
            text: argument.textOf(argument.value),
            choices: () => choices,
            textOf: (each) => argument.textOf(each),
            pick: (each) => argument.setValue(each),
          });
          inputs.push(choice.input);
          fields.push(label, choice.element);
          return;
        }
        if (argument.value == null && !choices.includes(null)) {
          choices.unshift(null); // or the list would show its first choice, which nobody has made
        }
        input = el("select", { id, title: argument.description, "aria-required": argument.required ? "true" : null },
          ...choices.map((choice, at) => el("option", { value: at, selected: choice === argument.value },
            argument.textOf(choice))));
        input.addEventListener("change", () => argument.setValue(choices[Number(input.value)]));
      }
      inputs.push(input);
      fields.push(label, input);
    });
    const ok = el("button", { type: "submit" }, "OK");
    const cancel = el("button", { type: "button" }, "Cancel");
    const form = el("form", { method: "dialog" }, el("h2", {}, action.label), ...fields, problem,
      el("div", { class: "buttons" }, ok, cancel));
    const dialog = el("dialog", { "aria-label": action.label }, form);
    const done = () => {
      dialog.close();
      dialog.remove();
      this.kept.delete(dialog);
      this.focusRow(this.#focused);
    };
    cancel.addEventListener("click", done);
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      done();
    });
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      // A text field changed without leaving it hasn't been read yet.
      args.arguments.forEach((argument, index) => {
        if (argument.isText) {
          argument.setText((inputs[index] as HTMLInputElement).value);
        }
      });
      const reason = args.problem;
      if (reason !== null) {
        problem.textContent = reason;
        return;
      }
      if (attempt(() => model.run(action, objects, args.values), (message) => {
        problem.textContent = message;
      })) {
        done();
      }
    });
    this.kept.add(dialog);
    this.root.append(dialog);
    dialog.showModal();
    inputs[0]?.focus();
  }
}

/** A reason as a sentence for a disabled menu item's tooltip, or null. */
function sentence(reason: string | null): string | null {
  return reason === null ? null : `${reason[0].toUpperCase()}${reason.slice(1)}.`;
}
