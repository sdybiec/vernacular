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
 * `<vn-diagram>`: one diagram of one object, drawn as SVG, as the desktop's diagram editor shows it. Nodes have the
 * document's labels, icons, decorators and tooltips and their declared styles; nested nodes are stacked in the node
 * around them; edges are lines between nodes, with the declared line style and arrowhead. Top-level nodes are placed
 * by the diagram's layout, computed by elkjs, and can be dragged; where they were dragged is kept per user in local
 * storage, outside the model, and Arrange All places them again. The nodes and lines are a listbox: selecting a node
 * selects its object in the other elements.
 *
 * Unless the document is read-only, the diagram is edited as the desktop's: its palette creates objects through the
 * new-object wizard and connects nodes with references; a selected line's ends can be dragged to other nodes; F2 or a
 * double-click renames a node in place; Delete removes the selected lines, or deletes the selected objects as the
 * navigator does; and each node, line and the canvas has a context menu. Every change is one command on the document's
 * stack, so Undo and Redo are the document's.
 */

import type { EObject } from "@emf-sapwood/core";
import type { Command } from "@emf-sapwood/edit";

import {
  DiagramPositions,
  MARGIN,
  placeTopLevel,
  type LayoutEngine,
  type Point,
  type Size,
} from "../diagram-layout.ts";
import {
  canCreateIn,
  connect,
  nameAttribute,
  nameText,
  paletteOf,
  reconnectSource,
  reconnectTarget,
  removeLines,
  rename,
  type ConnectionTool,
  type CreationTool,
  type Palette,
} from "../diagram-editing.ts";
import type { DiagramContent, DiagramDefinition, DiagramEdge, DiagramNode, NodeShape, Style } from "../diagrams.ts";
import type { DocumentChange, NewChild, VernacularDocument } from "../document.ts";
import { decorationsOf } from "../offline.ts";
import { attempt, el, menuItemContent, moveIndex, VernacularElement } from "./base.ts";
import { deleteSelection } from "./delete.ts";
import { NewObjectElement } from "./new-object.ts";

/** Sent when the user asks to open a diagram of an object, as the navigator's context menu does; it bubbles out. */
export const OPEN_DIAGRAM_EVENT = "vn-open-diagram";

export interface OpenDiagramDetail {
  readonly object: EObject;
  readonly diagram: DiagramDefinition;
}

const SVG = "http://www.w3.org/2000/svg";
const FONT_SIZE = 13;
const FONT = `${FONT_SIZE}px system-ui, sans-serif`;
const ROW = 20;
const ICON = 16;
const SPACING = 4;
const INDENT = 6;
const FOREGROUND = "#444444";
const BACKGROUND = "#ffffff";
const ZOOMS = [0.25, 0.5, 0.75, 1, 1.25, 1.5, 2];

/** A palette tool: one that creates objects, or one that connects nodes. */
export type DiagramTool = CreationTool | ConnectionTool;

/** What waits for the user: the end of a new line, where a line's end moves to, or where a node goes. */
type Pending =
  | { readonly kind: "connect"; readonly tool: ConnectionTool; readonly source: EObject }
  | { readonly kind: "reconnect"; readonly edge: DiagramEdge; readonly end: "source" | "target" }
  | { readonly kind: "place"; readonly object: EObject; readonly from: Point };

/** What a context menu is for. */
type MenuTarget =
  | { readonly kind: "node"; readonly object: EObject }
  | { readonly kind: "line"; readonly edge: DiagramEdge }
  | { readonly kind: "canvas" };

interface MenuEntry {
  readonly label: string;
  readonly image?: string | null;
  readonly reason: string | null;
  readonly run: () => void;
}

/** A node's box, in diagram coordinates, and how it is drawn. */
interface Box {
  x: number;
  y: number;
  readonly width: number;
  readonly height: number;
  readonly shape: NodeShape;
}

/** A node's size and its nested nodes' places in it. */
interface Measured {
  readonly size: Size;
  readonly padding: { readonly x: number; readonly y: number };
  readonly children: readonly { readonly node: DiagramNode; readonly offset: Point; readonly measured: Measured }[];
}

let measureContext: CanvasRenderingContext2D | null = null;

function textWidth(text: string, bold: boolean): number {
  measureContext ??= document.createElement("canvas").getContext("2d");
  if (measureContext === null) {
    return text.length * FONT_SIZE * 0.6;
  }
  measureContext.font = bold ? `600 ${FONT}` : FONT;
  return measureContext.measureText(text).width;
}

function svg<K extends keyof SVGElementTagNameMap>(
  tag: K,
  attributes: Record<string, string | number | null | undefined> = {},
  ...children: (Node | string)[]
): SVGElementTagNameMap[K] {
  const element = document.createElementNS(SVG, tag);
  for (const [name, value] of Object.entries(attributes)) {
    if (value !== null && value !== undefined) {
      element.setAttribute(name, String(value));
    }
  }
  element.append(...children);
  return element;
}

export class DiagramElement extends VernacularElement {
  #diagram: DiagramDefinition | null = null;
  #root: EObject | null = null;
  /** The engine that lays the diagram out; the default one if null. */
  layoutEngine: LayoutEngine | null = null;
  #positions: DiagramPositions | null = null;
  #positionsFor: string | null = null;
  /** Where top-level nodes were last placed. */
  #placed = new Map<EObject, Point>();
  #boxes = new Map<EObject, Box>();
  #content: DiagramContent | null = null;
  #focused: EObject | null = null;
  #zoom = 1;
  #generation = 0;
  #drawn: Promise<void> = Promise.resolve();
  #message = "";
  #edges: SVGGElement | null = null;
  /** The selected line's handles, above the nodes so the ends on their borders can be taken hold of. */
  #handles: SVGGElement | null = null;
  /** The wizard the palette's tools and New open; vn-app gives it the application's replacements. */
  readonly wizard = new NewObjectElement();
  #tool: DiagramTool | null = null;
  #pending: Pending | null = null;
  #lines: DiagramEdge[] = [];
  #focusedLine: DiagramEdge | null = null;
  #status: HTMLElement | null = null;
  #canvas: HTMLElement | null = null;
  #picture: SVGSVGElement | null = null;

  constructor() {
    super();
    this.kept.add(this.wizard);
    this.root.append(this.wizard);
    this.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && (this.#tool !== null || this.#pending !== null)) {
        event.preventDefault();
        event.stopPropagation();
        this.chooseTool(null);
      }
    });
  }

  protected css(): string {
    return `
:host { display: grid; grid-template-rows: auto minmax(0, 1fr) auto; overflow: hidden; }
[role="toolbar"] { display: flex; gap: 4px; padding: 3px 6px; border-bottom: 1px solid var(--_border);
  background: var(--_header); align-items: center; }
[role="toolbar"] button { font: inherit; padding: 1px 8px; }
.zoom { color: var(--_muted); min-width: 3.5em; text-align: center; }
.body { display: flex; min-height: 0; }
.palette { flex: none; width: 160px; overflow: auto; padding: 4px; display: flex; flex-direction: column; gap: 2px;
  align-items: stretch; border-bottom: 0; border-right: 1px solid var(--_border); background: var(--_header); }
.palette [role="group"] { display: flex; flex-direction: column; gap: 2px; }
.palette .heading { font-size: 0.85em; color: var(--_muted); margin: 8px 4px 2px; }
.palette button { font: inherit; text-align: left; width: 100%; padding: 3px 8px; border: 1px solid transparent;
  border-radius: 4px; background: none; }
.palette button[aria-pressed="true"] { background: var(--_selection); border-color: var(--_focus); }
.canvas { flex: 1; position: relative; overflow: auto; color-scheme: light; color: var(--_text); background: var(--_diagram-background); }
.canvas.using svg, .canvas.using .node, .canvas.using .top { cursor: crosshair; }
.node.source > .shape { stroke: var(--_focus); stroke-width: 2; stroke-dasharray: 2 2; }
.edge { cursor: pointer; }
.edge > .hit { pointer-events: stroke; }
.edge[aria-selected="true"] > :not(.hit):not(.handle) { stroke: var(--_focus); }
.edge:focus, .edge:focus-visible { outline: none; }
.edge:focus-visible > .hit { stroke: var(--_focus); stroke-opacity: 0.25; }
.handle { fill: #ffffff; stroke: var(--_focus); stroke-width: 1.5; cursor: crosshair; }
.rubber { stroke: var(--_focus); stroke-dasharray: 4 3; pointer-events: none; }
.rename { position: absolute; z-index: 2; font: inherit; padding: 1px 4px; box-sizing: border-box; }
[role="menu"] { position: fixed; z-index: 10; background: var(--_background); border: 1px solid var(--_border);
  box-shadow: 0 4px 12px rgb(0 0 0 / 15%); padding: 4px 0; min-width: 160px; }
[role="menuitem"] { padding: 4px 12px; cursor: default; }
[role="menuitem"][aria-disabled="true"] { color: var(--_muted); }
[role="menuitem"]:focus { background: var(--_selection); outline: none; }
[role="separator"] { border-top: 1px solid var(--_border); margin: 4px 0; }
svg { display: block; font: ${FONT}; user-select: none; }
svg:focus:not(:focus-visible) { outline: none; }
.node { cursor: default; }
.node > .shape { stroke-width: 1; }
.node[aria-selected="true"] > .shape { stroke: var(--_focus); stroke-width: 2; }
.node:focus, .node:focus-visible { outline: none; }
.node:focus-visible > .shape { stroke: var(--_focus); stroke-width: 2; stroke-dasharray: 4 2; }
.top { cursor: move; }
.bold { font-weight: 600; }
.italic { font-style: italic; }
.qualifier { fill: var(--_qualifier); }
.counter { fill: var(--_counter); }
.decorations { fill: var(--_decorations); }
[role="status"] { padding: 0 8px; color: var(--_muted); min-height: 1.4em; }
`;
  }

  /** The diagram shown. */
  get diagram(): DiagramDefinition | null {
    return this.#diagram;
  }

  set diagram(diagram: DiagramDefinition | null) {
    this.#diagram = diagram;
    this.#placed.clear();
    this.render();
  }

  /** The object the diagram is of. */
  get object(): EObject | null {
    return this.#root;
  }

  set object(root: EObject | null) {
    this.#root = root;
    this.#placed.clear();
    this.render();
  }

  /** Where nodes moved by hand are kept; the document's, in local storage, if not set. */
  get positions(): DiagramPositions | null {
    const model = this.model;
    if (this.#positions !== null && this.#positionsFor === null) {
      return this.#positions;
    }
    if (model === null) {
      return null;
    }
    if (this.#positionsFor !== model.uri) {
      this.#positions = DiagramPositions.of(model.uri);
      this.#positionsFor = model.uri;
    }
    return this.#positions;
  }

  set positions(positions: DiagramPositions | null) {
    this.#positions = positions;
    this.#positionsFor = null;
    this.render();
  }

  /** What the diagram shows now, or null. */
  get content(): DiagramContent | null {
    return this.#content;
  }

  /** Where a top-level node is, or null. */
  placeOf(object: EObject): Point | null {
    return this.#placed.get(object) ?? null;
  }

  /** Resolves once what the last change asked for is drawn, its layout included. */
  whenDrawn(): Promise<void> {
    return this.#drawn;
  }

  /** The diagram's name and the label of the object it is of, as its tab shows them. */
  get heading(): string {
    const model = this.model;
    const diagram = this.#diagram;
    if (diagram === null) {
      return "";
    }
    const label = model === null || this.#root === null ? "" : model.presentation.labelText(this.#root);
    return label.trim() === "" ? diagram.name : `${diagram.name} (${label})`;
  }

  /** Forgets every position moved by hand, and lays the diagram out again. */
  arrangeAll(): Promise<void> {
    if (this.#diagram !== null && this.#root !== null) {
      this.positions?.clear(this.#diagram, this.#root);
    }
    this.#placed.clear();
    this.render();
    return this.#drawn;
  }

  /** Makes the diagram bigger or smaller, by steps, or back to its actual size for 0. */
  zoom(step: -1 | 0 | 1): void {
    const index = ZOOMS.indexOf(this.#zoom);
    this.#zoom = step === 0 ? 1 : ZOOMS[Math.max(0, Math.min(ZOOMS.length - 1, index + step))];
    this.render();
  }

  /** The palette's tools, or null when the diagram can't be edited: there are none, or the document is read-only. */
  get palette(): Palette | null {
    const model = this.model;
    const diagram = this.#diagram;
    if (model === null || diagram === null || model.isReadOnly) {
      return null;
    }
    const palette = paletteOf(diagram, model.presentation);
    return palette.objects.length + palette.lines.length === 0 ? null : palette;
  }

  /** The palette tool in use, or null for Select. */
  get tool(): DiagramTool | null {
    return this.#tool;
  }

  /** Chooses a palette tool, or Select for null; a line half drawn is dropped. */
  chooseTool(tool: DiagramTool | null): void {
    const pending = this.#pending;
    this.#tool = tool;
    this.#pending = null;
    if (pending?.kind === "place") {
      this.moveNode(pending.object, pending.from);
    }
    this.#showTools();
    this.#say(this.#guidance());
  }

  /** The lines selected. */
  get selectedLines(): readonly DiagramEdge[] {
    return this.#lines;
  }

  /** Selects lines, and no objects. */
  selectLines(edges: readonly DiagramEdge[]): void {
    this.#lines = [...edges];
    if (this.selection.length > 0) {
      this.select([]);
    }
    this.#redrawEdges();
  }

  /**
   * Removes the selected lines, or else deletes the selected objects as the navigator does, asking first when other
   * objects change too. Resolves true if anything changed.
   */
  async deleteSelected(): Promise<boolean> {
    const model = this.model;
    if (model === null || model.isReadOnly) {
      return false;
    }
    if (this.#lines.length > 0) {
      const command = removeLines(model.document.editingDomain, this.#lines);
      if (command === null) {
        this.#say(this.#lines.length === 1 ? "The line can't be removed." : "The lines can't be removed.");
        return false;
      }
      const removed = this.#run(command);
      if (removed) {
        this.#lines = [];
      }
      return removed;
    }
    const deleted = await deleteSelection(this.root, model, this.selection);
    if (deleted) {
      this.select([]);
    }
    return deleted;
  }

  /** Edits a node's name in place, as F2 does: Enter keeps it, Escape leaves it as it was. */
  startRename(object: EObject): void {
    const model = this.model;
    const box = this.#boxes.get(object);
    const canvas = this.#canvas;
    if (model === null || box === undefined || canvas === null) {
      return;
    }
    const presentation = model.presentation;
    const label = presentation.labelText(object);
    if (model.isReadOnly) {
      this.#say(`${model.displayName} is read-only.`);
      return;
    }
    if (nameAttribute(presentation, object) === null) {
      this.#say(`${label} has no name to edit here.`);
      return;
    }
    this.chooseTool(null);
    canvas.querySelector(".rename")?.remove();
    const zoom = this.#zoom;
    const input = el("input", {
      class: "rename",
      type: "text",
      "aria-label": `Rename ${label}`,
      style: `left: ${box.x * zoom}px; top: ${(box.y + box.height / 2) * zoom - 12}px; height: 24px; `
        + `width: ${Math.max(box.width * zoom, 160)}px`,
    });
    input.value = nameText(presentation, object);
    let done = false;
    const finish = (keep: boolean, leaving: boolean) => {
      if (done) {
        return;
      }
      let command: Command | null = null;
      if (keep) {
        try {
          command = rename(model.document.editingDomain, presentation, object, input.value);
        } catch (e) {
          this.#say(e instanceof Error ? e.message : String(e));
          if (!leaving) {
            input.setAttribute("aria-invalid", "true");
            return;
          }
        }
      }
      done = true;
      input.remove();
      if (command !== null) {
        this.#run(command);
      }
      if (!leaving) {
        this.#focused = object;
        void Promise.resolve().then(() => this.whenDrawn()).then(() => this.#focusNode(object));
      }
    };
    input.addEventListener("keydown", (event) => {
      event.stopPropagation();
      if (event.key === "Enter") {
        event.preventDefault();
        finish(true, false);
      } else if (event.key === "Escape") {
        event.preventDefault();
        this.#say("");
        finish(false, false);
      }
    });
    input.addEventListener("blur", () => finish(true, true));
    canvas.append(input);
    input.focus();
    input.select();
  }

  /** Shows the diagram as the model's files declare it now, or as it was if they no longer do. */
  #followFiles(): void {
    const shown = this.#diagram;
    const now = shown === null || this.#root === null ? null
      : this.model?.diagrams.diagram(this.#root.eClass(), shown.name) ?? null;
    if (now !== null && now !== shown) {
      if (now.layout !== shown!.layout) {
        this.#placed.clear();
      }
      this.#diagram = now;
    }
  }

  protected changed(change: DocumentChange): void {
    if (change === "model" || change === "preferences" || change === "problems" || change === "states" || change === "server"
      || change === "settings") {
      if (change === "settings") {
        this.#followFiles();
      }
      super.changed(change);
    }
  }

  protected selectionChanged(): void {
    for (const node of this.root.querySelectorAll<SVGGElement>(".node")) {
      const object = this.#objectOf(node);
      node.setAttribute("aria-selected", String(object !== null && this.selection.includes(object)));
    }
    if (this.selection.length > 0 && this.#lines.length > 0) {
      this.#lines = [];
      this.#redrawEdges();
    }
  }

  protected render(): void {
    const model = this.model;
    const diagram = this.#diagram;
    const root = this.#root;
    const generation = ++this.#generation;
    if (model === null || diagram === null || root === null) {
      this.#content = null;
      this.replace(el("div", { class: "empty" }, "No diagram"));
      return;
    }
    if (root.eResource() === null) {
      this.#content = null;
      this.replace(el("div", { class: "empty" }, "The object this diagram shows was removed."));
      return;
    }
    const content = diagram.content(root);
    this.#content = content;
    const measured = new Map<DiagramNode, Measured>();
    for (const node of content.children(null)) {
      measured.set(node, this.#measure(model, content, node));
    }
    const sizes = new Map([...measured].map(([node, each]) => [node.object, each.size]));
    const positions = this.positions;
    const tops = content.children(null).map((node) => node.object);
    for (const object of [...this.#placed.keys()]) {
      if (!tops.includes(object)) {
        this.#placed.delete(object);
      }
    }
    const complete = tops.every((object) =>
      this.#placed.has(object) || (positions?.get(diagram, root, object) ?? null) !== null);
    const draw = (placed: Map<EObject, Point>) => {
      if (generation !== this.#generation) {
        return;
      }
      this.#placed = placed;
      this.#draw(model, content, measured);
    };
    if (complete) {
      const placed = new Map(tops.map((object) =>
        [object, positions?.get(diagram, root, object) ?? this.#placed.get(object)!] as const));
      draw(placed);
      this.#drawn = Promise.resolve();
      return;
    }
    const store = positions ?? new DiagramPositions("", null);
    this.#drawn = placeTopLevel(content, sizes, store, this.#placed, this.layoutEngine ?? undefined).then(draw, (e: unknown) => {
      if (generation === this.#generation) {
        this.#message = `The diagram can't be laid out: ${e instanceof Error ? e.message : String(e)}`;
        draw(new Map(tops.map((object, i) => [object, { x: MARGIN, y: MARGIN + i * (ROW + 2 * MARGIN) }])));
      }
    });
    if (this.root.querySelector("svg") === null) {
      this.replace(el("div", { class: "empty", role: "status" }, "Laying out…"));
    }
  }

  /** A node's size: its label, and its nested nodes stacked below it, unless its style fixes the size. */
  #measure(model: VernacularDocument, content: DiagramContent, node: DiagramNode): Measured {
    const style = node.style();
    const presentation = model.presentation;
    const padding = style.shape === "ellipse" ? { x: 20, y: 12 } : { x: 10, y: 6 };
    const hasIcon = presentation.imageOf(node.object) !== null || decorationsOf(model, node.object).size > 0;
    let labelWidth = hasIcon ? ICON + SPACING : 0;
    for (const segment of presentation.labelSegments(node.object)) {
      labelWidth += textWidth(segment.text, segment.bold === true);
    }
    let width = Math.max(labelWidth, 24);
    let height = ROW;
    const children: { node: DiagramNode; offset: Point; measured: Measured }[] = [];
    const nested = content.children(node.object);
    if (nested.length > 0) {
      height += SPACING + 2;
      for (const child of nested) {
        const measured = this.#measure(model, content, child);
        children.push({ node: child, offset: { x: padding.x + INDENT, y: padding.y + height }, measured });
        height += measured.size.height + SPACING;
        width = Math.max(width, INDENT + measured.size.width);
      }
      height -= SPACING;
    }
    return {
      size: {
        width: style.width ?? Math.ceil(width + 2 * padding.x),
        height: style.height ?? Math.ceil(height + 2 * padding.y),
      },
      padding,
      children,
    };
  }

  #draw(model: VernacularDocument, content: DiagramContent, measured: Map<DiagramNode, Measured>): void {
    const hadFocus = this.root.activeElement !== null;
    this.#boxes = new Map();
    const nodes = svg("g", { class: "nodes" });
    let right = 0;
    let bottom = 0;
    for (const node of content.children(null)) {
      const point = this.#placed.get(node.object)!;
      const each = measured.get(node)!;
      nodes.append(this.#node(model, content, node, each, point, true));
      right = Math.max(right, point.x + each.size.width);
      bottom = Math.max(bottom, point.y + each.size.height);
    }
    const width = Math.max(right + MARGIN, 200);
    const height = Math.max(bottom + MARGIN, 120);
    const label = this.heading;
    const picture = svg("svg", {
      role: "listbox",
      "aria-label": label,
      "aria-multiselectable": "false",
      width: Math.ceil(width * this.#zoom),
      height: Math.ceil(height * this.#zoom),
      viewBox: `0 0 ${Math.ceil(width)} ${Math.ceil(height)}`,
    });
    this.#picture = picture;
    this.#edges = svg("g", { class: "edges" });
    this.#handles = svg("g", { class: "handles" });
    this.#lines = this.#lines.flatMap((line) => content.edges.filter((edge) => sameEdge(edge, line)));
    this.#drawEdges(content);
    picture.append(this.#edges, nodes, this.#handles);
    picture.addEventListener("click", (event) => {
      if (event.target === picture && !this.#use(null, this.#pointOf(event))) {
        this.#lines = [];
        this.#redrawEdges();
        this.select([]);
      }
    });
    picture.addEventListener("contextmenu", (event) => {
      if (event.target === picture) {
        event.preventDefault();
        this.#menu(event.clientX, event.clientY, { kind: "canvas" }, this.#pointOf(event));
      }
    });
    if (content.nodes.length === 0) {
      picture.append(svg("text", { x: MARGIN, y: MARGIN + FONT_SIZE, "aria-hidden": "true" }, "Nothing to show"));
      // Without a node to take the focus, the drawing does: a tool makes the first one there.
      picture.setAttribute("tabindex", "0");
      picture.addEventListener("keydown", (event) => {
        if (event.target !== picture) {
          return;
        }
        if ((event.key === "Enter" || event.key === " ") && this.#use(null, { x: MARGIN, y: MARGIN })) {
          event.preventDefault();
        } else if (event.key === "ContextMenu" || (event.key === "F10" && event.shiftKey)) {
          event.preventDefault();
          const box = picture.getBoundingClientRect();
          this.#menu(box.left + MARGIN, box.top + 2 * MARGIN, { kind: "canvas" }, { x: MARGIN, y: MARGIN });
        }
      });
    }
    const canvas = el("div", { class: "canvas" }, picture);
    this.#canvas = canvas;
    const palette = this.palette;
    if (palette === null) {
      this.#tool = null;
      if (this.#pending?.kind !== "place") {
        this.#pending = null; // where nodes are is the user's own, even in a document that can't be changed
      }
    }
    const toolbar = el("div", { role: "toolbar", "aria-label": "Diagram" });
    const button = (text: string, title: string, run: () => void) => {
      const each = el("button", { type: "button", title }, text);
      each.addEventListener("click", run);
      toolbar.append(each);
      return each;
    };
    button("Arrange All", "Forget where nodes were moved, and lay the diagram out again", () => void this.arrangeAll());
    button("−", "Zoom out", () => this.zoom(-1)).setAttribute("aria-label", "Zoom out");
    toolbar.append(el("span", { class: "zoom", "aria-live": "polite" }, `${Math.round(this.#zoom * 100)}%`));
    button("+", "Zoom in", () => this.zoom(1)).setAttribute("aria-label", "Zoom in");
    button("Actual Size", "Zoom to 100%", () => this.zoom(0));
    const scroll = this.root.querySelector(".canvas");
    const [left, top] = scroll === null ? [0, 0] : [scroll.scrollLeft, scroll.scrollTop];
    this.#status = el("div", { role: "status" }, this.#message);
    const body = el("div", { class: "body" });
    if (palette !== null) {
      body.append(this.#paletteElement(palette));
    }
    body.append(canvas);
    this.replace(toolbar, body, this.#status);
    this.#showTools();
    canvas.scrollLeft = left;
    canvas.scrollTop = top;
    const options = this.#options();
    const line = this.#focusedLine;
    const focused = options.find((option) => line !== null && this.#edgeOf(option) !== null && sameEdge(this.#edgeOf(option)!, line))
      ?? options.find((node) => this.#objectOf(node) === this.#focused) ?? options[0];
    if (focused !== undefined) {
      focused.tabIndex = 0;
      if (hadFocus) {
        focused.focus();
      }
    }
  }

  #node(
    model: VernacularDocument,
    content: DiagramContent,
    node: DiagramNode,
    measured: Measured,
    point: Point,
    top: boolean,
  ): SVGGElement {
    const presentation = model.presentation;
    const object = node.object;
    const style = node.style();
    const { width, height } = measured.size;
    const shape = style.shape ?? "rectangle";
    this.#boxes.set(object, { x: point.x, y: point.y, width, height, shape });
    const outgoing = content.edges.filter((edge) => edge.source === object)
      .map((edge) => `${presentation.nameOf(edge.definition.reference)}: ${presentation.labelText(edge.target)}`);
    const group = svg("g", {
      class: top ? "node top" : "node",
      role: "option",
      "aria-label": presentation.labelText(object),
      "aria-selected": String(this.selection.includes(object)),
      "aria-description": outgoing.length === 0 ? null : outgoing.join("; "),
      tabindex: -1,
      transform: `translate(${point.x} ${point.y})`,
    });
    (group as unknown as { object: EObject }).object = object;
    const foreground = style.foreground ?? FOREGROUND;
    const background = style.background ?? BACKGROUND;
    const paint = { fill: background, stroke: foreground, class: "shape" };
    group.append(shape === "ellipse"
      ? svg("ellipse", { ...paint, cx: width / 2, cy: height / 2, rx: width / 2 - 0.5, ry: height / 2 - 0.5 })
      : svg("rect", { ...paint, x: 0.5, y: 0.5, width: width - 1, height: height - 1, rx: shape === "rounded" ? 8 : 0 }));
    const tooltip = presentation.tooltipText(object);
    if (tooltip !== null) {
      group.append(svg("title", {}, tooltip));
    }
    const { x: padX, y: padY } = measured.padding;
    let x = padX;
    const image = presentation.imageOf(object);
    const decorations = decorationsOf(model, object);
    if (image !== null || decorations.size > 0) {
      const y = padY + (ROW - ICON) / 2;
      if (image !== null) {
        group.append(svg("image", { href: image, x, y, width: ICON, height: ICON }));
      }
      for (const [corner, decoration] of decorations) {
        const dx = corner === "topLeft" || corner === "bottomLeft" ? -1 : ICON - 7;
        const dy = corner === "topLeft" || corner === "topRight" ? -1 : ICON - 7;
        group.append(svg("image", { href: decoration.image, x: x + dx, y: y + dy, width: 8, height: 8 }));
      }
      x += ICON + SPACING;
    }
    const text = svg("text", { x, y: padY + ROW / 2, "dominant-baseline": "central", fill: foreground });
    for (const segment of presentation.labelSegments(object)) {
      const classes = [segment.bold ? "bold" : "", segment.italic ? "italic" : "", segment.color ?? ""]
        .filter((each) => each !== "").join(" ");
      text.append(classes === "" ? segment.text : svg("tspan", { class: classes }, segment.text));
    }
    group.append(text);
    if (measured.children.length > 0) {
      const lineY = padY + ROW + SPACING / 2 + 1;
      group.append(svg("line", { x1: 0, x2: width, y1: lineY, y2: lineY, stroke: foreground, "stroke-opacity": 0.4 }));
    }
    for (const child of measured.children) {
      group.append(this.#node(model, content, child.node, child.measured,
        { x: child.offset.x, y: child.offset.y }, false));
    }
    // Nested nodes' boxes, kept in diagram coordinates.
    for (const child of measured.children) {
      this.#offset(child.node.object, content, point.x, point.y);
    }
    group.addEventListener("click", (event) => {
      event.stopPropagation();
      if (this.#use(object, this.#pointOf(event))) {
        return;
      }
      this.#focused = object;
      this.#focusedLine = null;
      this.#focus(group);
      if (this.#lines.length > 0) {
        this.#lines = [];
        this.#redrawEdges();
      }
      if (!this.selection.includes(object) || this.selection.length !== 1) {
        this.select([object]);
      }
    });
    group.addEventListener("dblclick", (event) => {
      event.stopPropagation();
      if (this.#tool === null && this.#pending === null) {
        this.startRename(object);
      }
    });
    group.addEventListener("contextmenu", (event) => {
      event.preventDefault();
      event.stopPropagation();
      this.#focused = object;
      this.#focus(group);
      if (!this.selection.includes(object)) {
        this.select([object]);
      }
      this.#menu(event.clientX, event.clientY, { kind: "node", object }, this.#pointOf(event));
    });
    group.addEventListener("keydown", (event) => this.#key(event, group));
    if (top) {
      this.#draggable(group, object);
    }
    return group;
  }

  /** Moves a nested node's box, and those inside it, by the place of the node around it. */
  #offset(object: EObject, content: DiagramContent, dx: number, dy: number): void {
    const box = this.#boxes.get(object);
    if (box === undefined) {
      return;
    }
    box.x += dx;
    box.y += dy;
    for (const child of content.children(object)) {
      this.#offset(child.object, content, dx, dy);
    }
  }

  /** The listbox's options: the nodes, then the lines. */
  #options(): SVGGElement[] {
    return [...this.root.querySelectorAll<SVGGElement>(".node"), ...this.root.querySelectorAll<SVGGElement>(".edge")];
  }

  #focus(option: SVGGElement): void {
    for (const each of this.#options()) {
      each.tabIndex = each === option ? 0 : -1;
    }
    option.focus();
  }

  #focusNode(object: EObject): void {
    const node = [...this.root.querySelectorAll<SVGGElement>(".node")].find((each) => this.#objectOf(each) === object);
    if (node !== undefined) {
      this.#focus(node);
    }
  }

  #key(event: KeyboardEvent, option: SVGGElement): void {
    if (event.target !== option) {
      return;
    }
    const object = this.#objectOf(option);
    const edge = this.#edgeOf(option);
    const consume = () => {
      event.preventDefault();
      event.stopPropagation();
    };
    const pending = this.#pending;
    if (pending?.kind === "place") {
      const step = event.shiftKey ? 1 : 10;
      const by = { ArrowLeft: [-step, 0], ArrowRight: [step, 0], ArrowUp: [0, -step], ArrowDown: [0, step] }[event.key];
      const at = this.#placed.get(pending.object);
      if (by !== undefined && at !== undefined) {
        consume();
        this.moveNode(pending.object, { x: Math.max(0, at.x + by[0]), y: Math.max(0, at.y + by[1]) });
        return;
      }
      if (event.key === "Enter" || event.key === " ") {
        consume();
        this.#placeAt(null);
        return;
      }
    }
    if ((event.key === "Enter" || event.key === " ") && object !== null && (this.#tool !== null || this.#pending !== null)) {
      consume();
      const box = this.#boxes.get(object);
      this.#use(object, box === undefined ? { x: MARGIN, y: MARGIN } : { x: box.x + box.width + MARGIN, y: box.y });
      return;
    }
    if (event.key === "F2" && object !== null) {
      consume();
      this.startRename(object);
      return;
    }
    if (event.key === "Delete" || event.key === "Backspace") {
      consume();
      void this.deleteSelected();
      return;
    }
    if (event.key === "ContextMenu" || (event.key === "F10" && event.shiftKey)) {
      consume();
      const box = option.getBoundingClientRect();
      const at = this.#boxes.get(object!) ?? { x: MARGIN, y: MARGIN };
      this.#menu(box.left + 16, box.bottom, object !== null ? { kind: "node", object } : { kind: "line", edge: edge! },
        { x: at.x, y: at.y });
      return;
    }
    const options = this.#options();
    const index = options.indexOf(option);
    const to = moveIndex(event.key, index, options.length) ?? moveIndex(event.key, index, options.length, "ArrowLeft", "ArrowRight");
    if (to !== null) {
      consume();
      const next = options[to];
      const nextObject = this.#objectOf(next);
      const nextEdge = this.#edgeOf(next);
      if (nextObject !== null) {
        this.#focused = nextObject;
        this.#focusedLine = null;
        this.#focus(next);
        if (this.#lines.length > 0) {
          this.#lines = [];
          this.#redrawEdges();
        }
        this.select([nextObject]);
      } else if (nextEdge !== null) {
        this.#focusedLine = nextEdge;
        this.selectLines([nextEdge]);
      }
    }
  }

  #objectOf(node: Element): EObject | null {
    return (node as unknown as { object?: EObject }).object ?? null;
  }

  #edgeOf(option: Element): DiagramEdge | null {
    return (option as unknown as { edge?: DiagramEdge }).edge ?? null;
  }

  /** Where a pointer event is, in diagram coordinates. */
  #pointOf(event: MouseEvent): Point {
    const picture = this.#picture;
    if (picture === null) {
      return { x: MARGIN, y: MARGIN };
    }
    const rect = picture.getBoundingClientRect();
    return {
      x: Math.max(0, Math.round((event.clientX - rect.left) / this.#zoom)),
      y: Math.max(0, Math.round((event.clientY - rect.top) / this.#zoom)),
    };
  }

  /** The innermost node at a point, or null. */
  #nodeAt(point: Point): EObject | null {
    let found: EObject | null = null;
    let area = Infinity;
    for (const [object, box] of this.#boxes) {
      if (point.x >= box.x && point.x <= box.x + box.width && point.y >= box.y && point.y <= box.y + box.height
        && box.width * box.height < area) {
        found = object;
        area = box.width * box.height;
      }
    }
    return found;
  }

  #say(message: string): void {
    this.#message = message;
    if (this.#status !== null) {
      this.#status.textContent = message;
    }
  }

  /** Runs a command on the document, showing why if it is refused. */
  #run(command: Command): boolean {
    const model = this.model;
    if (model === null) {
      command.dispose();
      return false;
    }
    return attempt(() => model.execute(command), (message) => this.#say(message));
  }

  /** What the palette tool in use, or the line half drawn, asks the user to do next. */
  #guidance(): string {
    const model = this.model;
    if (model === null) {
      return "";
    }
    const presentation = model.presentation;
    const pending = this.#pending;
    if (pending?.kind === "connect") {
      return `Choose the ${presentation.nameOf(pending.tool.edge.target)} to connect ${presentation.labelText(pending.source)} to. Escape cancels.`;
    }
    if (pending?.kind === "reconnect") {
      const definition = pending.edge.definition;
      const eClass = pending.end === "source" ? definition.source : definition.target;
      return `Choose the ${presentation.nameOf(eClass)} the line's ${pending.end === "source" ? "start" : "end"} moves to. Escape cancels.`;
    }
    if (pending?.kind === "place") {
      return `Click where ${presentation.labelText(pending.object)} goes, or move it with the arrow keys and press Enter. Escape puts it back.`;
    }
    const tool = this.#tool;
    if (tool === null) {
      return "";
    }
    if ("edge" in tool) {
      return `Choose the ${presentation.nameOf(tool.edge.source)} the line starts at. Escape cancels.`;
    }
    const top = this.#diagram?.nodes.includes(tool.node) ?? false;
    const owner = tool.node.creationReference()!.eContainingClass!;
    return top
      ? `Click where the new ${presentation.nameOf(tool.node.objectClass)} goes, or press Enter in the diagram. Escape cancels.`
      : `Choose the ${presentation.nameOf(owner)} to make the ${presentation.nameOf(tool.node.objectClass)} in. Escape cancels.`;
  }

  /**
   * Uses the palette tool, or finishes the line half drawn, at a node or (for null) the canvas. False when there is
   * nothing to use, so a click selects as usual.
   */
  #use(object: EObject | null, point: Point): boolean {
    const model = this.model;
    const content = this.#content;
    const diagram = this.#diagram;
    const root = this.#root;
    if (model === null || content === null || diagram === null || root === null) {
      return false;
    }
    const presentation = model.presentation;
    const domain = model.document.editingDomain;
    const pending = this.#pending;
    if (pending?.kind === "place") {
      this.#placeAt(point);
      return true;
    }
    if (pending !== null) {
      if (object === null) {
        this.#say(this.#guidance());
        return true;
      }
      if (pending.kind === "connect") {
        const command = connect(domain, pending.tool.edge, pending.source, object);
        if (command === null) {
          this.#say(pending.tool.edge.target.isInstance(object)
            ? `${presentation.labelText(pending.source)} is already connected to ${presentation.labelText(object)}.`
            : `A ${pending.tool.label} line can't end at ${presentation.labelText(object)}. ${this.#guidance()}`);
          return true;
        }
        this.chooseTool(null);
        this.#run(command);
        return true;
      }
      const edge = pending.edge;
      const command = pending.end === "source" ? reconnectSource(domain, edge, object) : reconnectTarget(domain, edge, object);
      if (command === null) {
        this.#say(`The line can't be moved to ${presentation.labelText(object)}. ${this.#guidance()}`);
        return true;
      }
      this.chooseTool(null);
      this.#lines = [];
      this.#run(command);
      return true;
    }
    const tool = this.#tool;
    if (tool === null) {
      return false;
    }
    if ("edge" in tool) {
      if (object === null || !tool.edge.source.isInstance(object)) {
        this.#say(object === null
          ? this.#guidance()
          : `A ${tool.label} line can't start at ${presentation.labelText(object)}. ${this.#guidance()}`);
        return true;
      }
      this.#pending = { kind: "connect", tool, source: object };
      this.#showTools();
      this.#say(this.#guidance());
      return true;
    }
    const node = tool.node;
    const at = object === null ? null : content.nodes.find((each) => each.object === object) ?? null;
    const reference = node.creationReference()!;
    const childFor = (owner: EObject): NewChild =>
      model.newChildren(owner).find((child) => child.reference === reference && child.eClass === node.objectClass)
        ?? { reference, eClass: node.objectClass, label: tool.label };
    if (at !== null && at.definition.nodes.includes(node) && canCreateIn(node, at.object)) {
      this.chooseTool(null);
      this.#create(at.object, childFor(at.object), null);
      return true;
    }
    if (diagram.nodes.includes(node) && canCreateIn(node, root)) {
      this.chooseTool(null);
      this.#create(root, childFor(root), point);
      return true;
    }
    this.#say(this.#guidance());
    return true;
  }

  /** Makes an object through the wizard, then selects it; a new top-level node is put at the point given. */
  #create(owner: EObject, child: NewChild, point: Point | null): void {
    const model = this.model;
    if (model === null) {
      return;
    }
    this.wizard.model = model;
    this.wizard.create(owner, child).then((made) => {
      if (made === null) {
        return;
      }
      if (point !== null && owner === this.#root) {
        this.#place(made, point);
      }
      this.#focused = made;
      this.#focusedLine = null;
      this.select([made]);
      void this.whenDrawn().then(() => this.#focusNode(made));
    }, (e: unknown) => this.#say(e instanceof Error ? e.message : String(e)));
  }

  /** Puts a new top-level node at a point, without laying the others out again. */
  #place(object: EObject, point: Point): void {
    const diagram = this.#diagram;
    const root = this.#root;
    if (diagram === null || root === null) {
      return;
    }
    this.positions?.put(diagram, root, object, point);
    this.#placed.set(object, point);
    this.render();
  }

  /** Waits for where a top-level node goes, as dragging it there does: a click, or the arrow keys and Enter. */
  #startPlacing(object: EObject): void {
    const from = this.#placed.get(object);
    if (from === undefined) {
      return;
    }
    this.chooseTool(null);
    this.#pending = { kind: "place", object, from };
    this.#showTools();
    this.#say(this.#guidance());
    this.#focusNode(object);
  }

  /** Ends placing a node: at a point, or for null where the arrow keys put it. */
  #placeAt(point: Point | null): void {
    const pending = this.#pending;
    if (pending?.kind !== "place") {
      return;
    }
    this.#pending = null;
    this.#showTools();
    this.#say("");
    if (point !== null) {
      this.moveNode(pending.object, point);
    }
    this.#focusNode(pending.object);
  }

  /** Waits for the node a line's end moves to, as dragging the end there does. */
  #startReconnect(edge: DiagramEdge, end: "source" | "target"): void {
    this.#tool = null;
    this.#pending = { kind: "reconnect", edge, end };
    this.#lines = [edge];
    this.#redrawEdges();
    this.#showTools();
    this.#say(this.#guidance());
  }

  /** Shows which tool is in use, and the node a line being drawn starts at. */
  #showTools(): void {
    const tool = this.#tool;
    for (const button of this.root.querySelectorAll<HTMLButtonElement>(".palette button")) {
      const each = (button as unknown as { tool: DiagramTool | null }).tool;
      const pressed = each === null ? tool === null : tool !== null && sameTool(each, tool);
      button.setAttribute("aria-pressed", String(pressed));
      button.tabIndex = pressed ? 0 : -1;
    }
    this.#canvas?.classList.toggle("using", tool !== null || this.#pending !== null);
    const source = this.#pending?.kind === "connect" ? this.#pending.source : null;
    for (const node of this.root.querySelectorAll<SVGGElement>(".node")) {
      node.classList.toggle("source", source !== null && this.#objectOf(node) === source);
    }
  }

  /** The palette: Select, then the Objects tools and the Lines tools; arrow keys move between them. */
  #paletteElement(palette: Palette): HTMLElement {
    const element = el("div", { class: "palette", role: "toolbar", "aria-label": "Palette", "aria-orientation": "vertical" });
    const icons = [...palette.objects, ...palette.lines].some((tool) => tool.image !== null);
    const button = (label: string, title: string, tool: DiagramTool | null) => {
      const each = el("button", { type: "button", title, "aria-pressed": "false" },
        ...menuItemContent(label, tool?.image ?? null, null, icons));
      (each as unknown as { tool: DiagramTool | null }).tool = tool;
      each.addEventListener("click", () => {
        const current = this.#tool;
        this.chooseTool(tool !== null && current !== null && sameTool(tool, current) ? null : tool);
      });
      return each;
    };
    element.append(button("Select", "Select, move and edit what the diagram shows", null));
    const group = (name: string, tools: readonly DiagramTool[]) => {
      if (tools.length > 0) {
        element.append(el("div", { role: "group", "aria-label": name },
          el("div", { class: "heading", "aria-hidden": "true" }, name),
          ...tools.map((tool) => button(tool.label, tool.description, tool))));
      }
    };
    group("Objects", palette.objects);
    group("Lines", palette.lines);
    element.addEventListener("keydown", (event) => {
      const buttons = [...element.querySelectorAll<HTMLButtonElement>("button")];
      const index = buttons.indexOf(event.target as HTMLButtonElement);
      const to = index < 0 ? null : moveIndex(event.key, index, buttons.length);
      if (to !== null) {
        event.preventDefault();
        for (const each of buttons) {
          each.tabIndex = each === buttons[to] ? 0 : -1;
        }
        buttons[to].focus();
      }
    });
    return element;
  }

  /**
   * A context menu: for a node, New for what can be made in it, the selected objects' actions, Rename and Delete; for a
   * line, Move Start, Move End and Remove Line; for the canvas, New for the diagram's object. Each ends with Arrange
   * All and zoom.
   */
  #menu(x: number, y: number, target: MenuTarget, point: Point): void {
    const model = this.model;
    const root = this.#root;
    if (model === null || root === null) {
      return;
    }
    const presentation = model.presentation;
    const readOnly = model.isReadOnly ? `${model.displayName} is read-only.` : null;
    const say = (message: string) => this.#say(message);
    const entries: (MenuEntry | null)[] = [];
    if (target.kind === "line") {
      if (!this.#lines.some((line) => sameEdge(line, target.edge))) {
        this.selectLines([target.edge]);
      }
      const fixed = target.edge.definition.canConnect() ? null : "This line can't be changed here.";
      entries.push(
        { label: "Move Start…", reason: readOnly ?? fixed, run: () => this.#startReconnect(target.edge, "source") },
        { label: "Move End…", reason: readOnly ?? fixed, run: () => this.#startReconnect(target.edge, "target") },
        { label: this.#lines.length > 1 ? "Remove Lines" : "Remove Line", reason: readOnly ?? fixed,
          run: () => void this.deleteSelected() },
      );
    } else {
      const owner = target.kind === "node" ? target.object : root;
      for (const child of model.newChildren(owner)) {
        entries.push({
          label: `New ${child.label}`,
          image: presentation.classImage(child.eClass),
          reason: readOnly,
          run: () => this.#create(owner, child, target.kind === "canvas" ? point : null),
        });
      }
    }
    if (target.kind === "node") {
      const objects = this.selection.includes(target.object) ? this.selection : [target.object];
      for (const action of model.actionsFor(objects)) {
        entries.push({
          label: action.label,
          image: action.image,
          reason: action.needsArguments ? "Run it from the navigator, which asks for its arguments." : action.whyDisabled(objects),
          run: () => void attempt(() => model.run(action, objects), say),
        });
      }
      entries.push(
        {
          label: "Rename",
          reason: readOnly ?? (nameAttribute(presentation, target.object) === null
            ? `${presentation.labelText(target.object)} has no name to edit here.`
            : null),
          run: () => this.startRename(target.object),
        },
        ...(this.#placed.has(target.object)
          ? [{ label: "Move Node…", reason: null, run: () => this.#startPlacing(target.object) }] : []),
        { label: "Delete", reason: readOnly, run: () => void this.deleteSelected() },
      );
    }
    entries.push(
      null,
      { label: "Arrange All", reason: null, run: () => void this.arrangeAll() },
      { label: "Zoom In", reason: null, run: () => this.zoom(1) },
      { label: "Zoom Out", reason: null, run: () => this.zoom(-1) },
      { label: "Actual Size", reason: null, run: () => this.zoom(0) },
    );
    if (entries[0] === null) {
      entries.shift();
    }
    this.root.querySelector('[role="menu"]')?.remove();
    const opener = this.root.activeElement as HTMLElement | SVGElement | null;
    const menu = el("div", { role: "menu", "aria-label": "Diagram actions", style: `left: ${x}px; top: ${y}px` });
    let open = true;
    const close = (refocus: boolean) => {
      if (!open) {
        return;
      }
      open = false;
      menu.remove();
      if (refocus && opener !== null && opener.isConnected) {
        opener.focus();
      }
    };
    const items: HTMLElement[] = [];
    const icons = entries.some((entry) => entry?.image);
    for (const entry of entries) {
      if (entry === null) {
        menu.append(el("div", { role: "separator" }));
        continue;
      }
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
        event.stopPropagation();
        const to = moveIndex(event.key, items.indexOf(item), items.length);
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
      items.push(item);
      menu.append(item);
    }
    menu.addEventListener("focusout", (event) => {
      if (!menu.contains(event.relatedTarget as Node | null)) {
        close(false);
      }
    });
    this.root.append(menu);
    items[0]?.focus();
  }

  /** Lets a top-level node be dragged; where it is dropped is kept. */
  #draggable(group: SVGGElement, object: EObject): void {
    group.addEventListener("pointerdown", (event) => {
      if (event.button !== 0 || this.#tool !== null || this.#pending !== null) {
        return;
      }
      const start = this.#placed.get(object);
      const content = this.#content;
      if (start === undefined || content === null) {
        return;
      }
      const scale = this.#zoom;
      const from = { x: event.clientX, y: event.clientY };
      let moved = false;
      let current = start;
      const move = (each: PointerEvent) => {
        const dx = (each.clientX - from.x) / scale;
        const dy = (each.clientY - from.y) / scale;
        if (!moved && Math.hypot(dx, dy) < 3) {
          return;
        }
        if (!moved) {
          group.setPointerCapture(event.pointerId);
        }
        moved = true;
        const next = { x: Math.max(0, Math.round(start.x + dx)), y: Math.max(0, Math.round(start.y + dy)) };
        this.#offset(object, content, next.x - current.x, next.y - current.y);
        current = next;
        this.#placed.set(object, next);
        group.setAttribute("transform", `translate(${next.x} ${next.y})`);
        this.#drawEdges(content);
      };
      const up = () => {
        group.removeEventListener("pointermove", move);
        group.removeEventListener("pointerup", up);
        group.removeEventListener("pointercancel", up);
        if (moved) {
          this.moveNode(object, current);
        }
      };
      group.addEventListener("pointermove", move);
      group.addEventListener("pointerup", up);
      group.addEventListener("pointercancel", up);
    });
  }

  /** Puts a top-level node at a point, and keeps it there, as dragging it does. */
  moveNode(object: EObject, point: Point): void {
    const diagram = this.#diagram;
    const root = this.#root;
    if (diagram === null || root === null || !this.#placed.has(object)) {
      return;
    }
    this.#placed.set(object, point);
    this.positions?.put(diagram, root, object, point);
    this.render();
  }

  #redrawEdges(): void {
    if (this.#content !== null) {
      this.#drawEdges(this.#content);
    }
  }

  /** Draws the lines, each an option of the listbox; a selected line has handles to drag its ends by. */
  #drawEdges(content: DiagramContent): void {
    const layer = this.#edges;
    const model = this.model;
    if (layer === null || model === null) {
      return;
    }
    const hadFocus = this.root.activeElement?.classList.contains("edge") ?? false;
    layer.replaceChildren();
    this.#handles?.replaceChildren();
    const presentation = model.presentation;
    const editable = !model.isReadOnly;
    const options: SVGGElement[] = [];
    for (const edge of content.edges) {
      const from = this.#boxes.get(edge.source);
      const to = this.#boxes.get(edge.target);
      if (from === undefined || to === undefined) {
        continue;
      }
      const { parts, start, end } = this.#edge(from, to, edge.style());
      const selected = this.#lines.some((line) => sameEdge(line, edge));
      const group = svg("g", {
        class: "edge",
        role: "option",
        "aria-label": `${presentation.nameOf(edge.definition.reference)}: ${presentation.labelText(edge.source)} to ${presentation.labelText(edge.target)}`,
        "aria-selected": String(selected),
        tabindex: -1,
      });
      (group as unknown as { edge: DiagramEdge }).edge = edge;
      const hit = parts[0].cloneNode() as SVGElement;
      hit.setAttribute("class", "hit");
      hit.setAttribute("stroke", "transparent");
      hit.setAttribute("stroke-width", "10");
      hit.removeAttribute("stroke-dasharray");
      group.append(hit, ...parts);
      if (selected && this.#lines.length === 1 && editable && edge.definition.canConnect()) {
        for (const [point, which, fixed] of [[start, "source", end], [end, "target", start]] as const) {
          const handle = svg("circle", { class: "handle", cx: point.x, cy: point.y, r: 4, "data-end": which });
          (handle as unknown as { edge: DiagramEdge }).edge = edge;
          handle.addEventListener("pointerdown", (event) => this.#dragEnd(event, handle, edge, which, fixed));
          this.#handles?.append(handle);
        }
      }
      group.addEventListener("click", (event) => {
        event.stopPropagation();
        if (this.#tool !== null || this.#pending !== null) {
          this.#say(this.#guidance());
          return;
        }
        this.#focusedLine = edge;
        if (event.ctrlKey || event.metaKey) {
          const others = this.#lines.filter((line) => !sameEdge(line, edge));
          this.selectLines(others.length === this.#lines.length ? [...others, edge] : others);
        } else {
          this.selectLines([edge]);
        }
        this.#focusLine(edge);
      });
      group.addEventListener("contextmenu", (event) => {
        event.preventDefault();
        event.stopPropagation();
        this.#focusedLine = edge;
        this.#menu(event.clientX, event.clientY, { kind: "line", edge }, this.#pointOf(event));
      });
      group.addEventListener("keydown", (event) => this.#key(event, group));
      options.push(group);
      layer.append(group);
    }
    const focused = this.#focusedLine;
    if (hadFocus && focused !== null) {
      this.#focusLine(focused);
    }
  }

  #focusLine(edge: DiagramEdge): void {
    const option = [...this.root.querySelectorAll<SVGGElement>(".edge")].find((each) => {
      const other = this.#edgeOf(each);
      return other !== null && sameEdge(other, edge);
    });
    if (option !== undefined) {
      this.#focus(option);
    }
  }

  /** Drags a selected line's end to another node, which moves that end there. */
  #dragEnd(event: PointerEvent, handle: SVGCircleElement, edge: DiagramEdge, end: "source" | "target", fixed: Point): void {
    const model = this.model;
    const layer = this.#handles;
    if (event.button !== 0 || model === null || layer === null) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    handle.setPointerCapture(event.pointerId);
    const rubber = svg("line", { class: "rubber", x1: fixed.x, y1: fixed.y, x2: fixed.x, y2: fixed.y });
    layer.append(rubber);
    const move = (each: PointerEvent) => {
      const point = this.#pointOf(each);
      rubber.setAttribute("x2", String(point.x));
      rubber.setAttribute("y2", String(point.y));
    };
    const stop = (each: PointerEvent, drop: boolean) => {
      handle.removeEventListener("pointermove", move);
      handle.removeEventListener("pointerup", up);
      handle.removeEventListener("pointercancel", cancel);
      rubber.remove();
      const target = drop ? this.#nodeAt(this.#pointOf(each)) : null;
      if (target === null || target === (end === "source" ? edge.source : edge.target)) {
        return;
      }
      const domain = model.document.editingDomain;
      const command = end === "source" ? reconnectSource(domain, edge, target) : reconnectTarget(domain, edge, target);
      if (command === null) {
        this.#say(`The line can't be moved to ${model.presentation.labelText(target)}.`);
        return;
      }
      this.#lines = [];
      this.#run(command);
    };
    const up = (each: PointerEvent) => stop(each, true);
    const cancel = (each: PointerEvent) => stop(each, false);
    handle.addEventListener("pointermove", move);
    handle.addEventListener("pointerup", up);
    handle.addEventListener("pointercancel", cancel);
  }

  #edge(from: Box, to: Box, style: Style): { parts: SVGElement[]; start: Point; end: Point } {
    const color = style.foreground ?? FOREGROUND;
    const width = style.lineWidth ?? 1;
    const dash = style.lineStyle === "dashed" ? "6 4" : style.lineStyle === "dotted" ? "1 3" : null;
    const line = { stroke: color, "stroke-width": width, fill: "none", "stroke-dasharray": dash,
      "stroke-linecap": style.lineStyle === "dotted" ? "round" : null };
    if (from === to) {
      // A reference from a node to itself: a loop at its top-right corner.
      const x = from.x + from.width - 12;
      const y = from.y;
      return {
        parts: [svg("path", { ...line, d: `M ${x} ${y} C ${x} ${y - 24}, ${x + 36} ${y - 24}, ${x + 36} ${y + 12} L ${from.x + from.width} ${y + 12}` })],
        start: { x, y },
        end: { x: from.x + from.width, y: y + 12 },
      };
    }
    const a = center(from);
    const b = center(to);
    const start = boundary(from, b);
    const end = boundary(to, a);
    const parts: SVGElement[] = [svg("line", { ...line, x1: start.x, y1: start.y, x2: end.x, y2: end.y })];
    const angle = Math.atan2(end.y - start.y, end.x - start.x);
    const at = (length: number, turn: number) => ({
      x: end.x - length * Math.cos(angle + turn),
      y: end.y - length * Math.sin(angle + turn),
    });
    const points = (list: Point[]) => list.map((p) => `${p.x},${p.y}`).join(" ");
    const head = { stroke: color, "stroke-width": width };
    switch (style.arrow ?? "open") {
      case "open":
        parts.push(svg("polyline", { ...head, fill: "none", points: points([at(10, 0.45), end, at(10, -0.45)]) }));
        break;
      case "closed":
        parts.push(svg("polygon", { ...head, fill: color, points: points([at(10, 0.4), end, at(10, -0.4)]) }));
        break;
      case "diamond": {
        const back = at(16, 0);
        parts.push(svg("polygon", { ...head, fill: BACKGROUND, points: points([end, at(8, 0.5), back, at(8, -0.5)]) }));
        break;
      }
      case "none":
        break;
    }
    return { parts, start, end };
  }
}

/** Whether two lines are the same: the same reference from the same object to the same object. */
function sameEdge(a: DiagramEdge, b: DiagramEdge): boolean {
  return a.source === b.source && a.target === b.target && a.definition === b.definition;
}

function sameTool(a: DiagramTool, b: DiagramTool): boolean {
  return "node" in a ? "node" in b && a.node === b.node : "edge" in b && a.edge === b.edge;
}

function center(box: Box): Point {
  return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

/** Where a line from a box's center toward a point leaves the box's shape. */
function boundary(box: Box, toward: Point): Point {
  const c = center(box);
  const dx = toward.x - c.x;
  const dy = toward.y - c.y;
  if (dx === 0 && dy === 0) {
    return c;
  }
  const rx = box.width / 2;
  const ry = box.height / 2;
  if (box.shape === "ellipse") {
    const t = 1 / Math.sqrt((dx * dx) / (rx * rx) + (dy * dy) / (ry * ry));
    return { x: c.x + dx * t, y: c.y + dy * t };
  }
  const t = Math.min(dx === 0 ? Infinity : rx / Math.abs(dx), dy === 0 ? Infinity : ry / Math.abs(dy));
  return { x: c.x + dx * t, y: c.y + dy * t };
}
