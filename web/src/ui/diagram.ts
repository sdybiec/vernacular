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
 * storage, outside the model, and Arrange All places them again. The nodes are a listbox: selecting one selects its
 * object in the other elements.
 */

import type { EObject } from "@emf-sapwood/core";

import {
  DiagramPositions,
  MARGIN,
  placeTopLevel,
  type LayoutEngine,
  type Point,
  type Size,
} from "../diagram-layout.ts";
import type { DiagramContent, DiagramDefinition, DiagramNode, NodeShape, Style } from "../diagrams.ts";
import type { DocumentChange, VernacularDocument } from "../document.ts";
import { el, moveIndex, VernacularElement } from "./base.ts";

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

  protected css(): string {
    return `
:host { display: grid; grid-template-rows: auto minmax(0, 1fr) auto; overflow: hidden; }
[role="toolbar"] { display: flex; gap: 4px; padding: 3px 6px; border-bottom: 1px solid var(--vn-border, #d2d2d7);
  background: var(--vn-header, #f5f5f7); align-items: center; }
[role="toolbar"] button { font: inherit; padding: 1px 8px; }
.zoom { color: var(--vn-muted, #6e6e73); min-width: 3.5em; text-align: center; }
.canvas { overflow: auto; background: var(--vn-diagram-background, #fafafa); }
svg { display: block; font: ${FONT}; user-select: none; }
svg:focus { outline: none; }
.node { cursor: default; }
.node > .shape { stroke-width: 1; }
.node[aria-selected="true"] > .shape { stroke: var(--vn-focus, #0b63ce); stroke-width: 2; }
.node:focus-visible { outline: none; }
.node:focus-visible > .shape { stroke: var(--vn-focus, #0b63ce); stroke-width: 2; stroke-dasharray: 4 2; }
.top { cursor: move; }
.bold { font-weight: 600; }
.italic { font-style: italic; }
.qualifier { fill: var(--vn-qualifier, #6e6e73); }
.counter { fill: var(--vn-counter, #0b63ce); }
.decorations { fill: var(--vn-decorations, #8a6d00); }
[role="status"] { padding: 0 8px; color: var(--vn-muted, #6e6e73); min-height: 1.4em; }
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

  protected changed(change: DocumentChange): void {
    if (change === "model" || change === "preferences" || change === "problems") {
      super.changed(change);
    }
  }

  protected selectionChanged(): void {
    for (const node of this.root.querySelectorAll<SVGGElement>(".node")) {
      const object = this.#objectOf(node);
      node.setAttribute("aria-selected", String(object !== null && this.selection.includes(object)));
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
    const hasIcon = presentation.imageOf(node.object) !== null || presentation.decorationsOf(node.object).size > 0;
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
    this.#edges = svg("g", { class: "edges", "aria-hidden": "true" });
    this.#drawEdges(content);
    picture.append(this.#edges, nodes);
    picture.addEventListener("click", (event) => {
      if (event.target === picture) {
        this.select([]);
      }
    });
    if (content.nodes.length === 0) {
      picture.append(svg("text", { x: MARGIN, y: MARGIN + FONT_SIZE }, "Nothing to show"));
    }
    const canvas = el("div", { class: "canvas" }, picture);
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
    button("100%", "Actual size", () => this.zoom(0)).setAttribute("aria-label", "Actual size");
    const scroll = this.root.querySelector(".canvas");
    const [left, top] = scroll === null ? [0, 0] : [scroll.scrollLeft, scroll.scrollTop];
    this.replace(toolbar, canvas, el("div", { role: "status" }, this.#message));
    canvas.scrollLeft = left;
    canvas.scrollTop = top;
    const options = [...this.root.querySelectorAll<SVGGElement>(".node")];
    const focused = options.find((node) => this.#objectOf(node) === this.#focused) ?? options[0];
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
    const decorations = presentation.decorationsOf(object);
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
      this.#focused = object;
      this.#focus(group);
      if (!this.selection.includes(object) || this.selection.length !== 1) {
        this.select([object]);
      }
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

  #focus(group: SVGGElement): void {
    for (const each of this.root.querySelectorAll<SVGGElement>(".node")) {
      each.tabIndex = each === group ? 0 : -1;
    }
    group.focus();
  }

  #key(event: KeyboardEvent, group: SVGGElement): void {
    if (event.target !== group) {
      return;
    }
    const options = [...this.root.querySelectorAll<SVGGElement>(".node")];
    const index = options.indexOf(group);
    const to = moveIndex(event.key, index, options.length) ?? moveIndex(event.key, index, options.length, "ArrowLeft", "ArrowRight");
    if (to !== null) {
      event.preventDefault();
      event.stopPropagation();
      const next = options[to];
      const object = this.#objectOf(next);
      this.#focused = object;
      this.#focus(next);
      if (object !== null) {
        this.select([object]);
      }
    }
  }

  #objectOf(node: Element): EObject | null {
    return (node as unknown as { object?: EObject }).object ?? null;
  }

  /** Lets a top-level node be dragged; where it is dropped is kept. */
  #draggable(group: SVGGElement, object: EObject): void {
    group.addEventListener("pointerdown", (event) => {
      if (event.button !== 0) {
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

  #drawEdges(content: DiagramContent): void {
    const layer = this.#edges;
    if (layer === null) {
      return;
    }
    layer.replaceChildren();
    for (const edge of content.edges) {
      const from = this.#boxes.get(edge.source);
      const to = this.#boxes.get(edge.target);
      if (from === undefined || to === undefined) {
        continue;
      }
      layer.append(...this.#edge(from, to, edge.style()));
    }
  }

  #edge(from: Box, to: Box, style: Style): SVGElement[] {
    const color = style.foreground ?? FOREGROUND;
    const width = style.lineWidth ?? 1;
    const dash = style.lineStyle === "dashed" ? "6 4" : style.lineStyle === "dotted" ? "1 3" : null;
    const line = { stroke: color, "stroke-width": width, fill: "none", "stroke-dasharray": dash,
      "stroke-linecap": style.lineStyle === "dotted" ? "round" : null };
    if (from === to) {
      // A reference from a node to itself: a loop at its top-right corner.
      const x = from.x + from.width - 12;
      const y = from.y;
      return [svg("path", { ...line, d: `M ${x} ${y} C ${x} ${y - 24}, ${x + 36} ${y - 24}, ${x + 36} ${y + 12} L ${from.x + from.width} ${y + 12}` })];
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
    return parts;
  }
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
