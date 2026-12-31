// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Placing a diagram's nodes, as the desktop's DiagramLayouter and DiagramPositions: top-level nodes moved by hand stay
// where they were moved, kept per user outside the model, and the rest are placed by the diagram's layout, which
// elkjs (the Eclipse Layout Kernel in JavaScript) computes. Nested nodes are stacked inside the node around them,
// as on the desktop, so only top-level nodes are laid out.
import type { EObject } from "@emf-sapwood/core";
import type { ElkNode, LayoutOptions } from "elkjs/lib/elk-api.js";
import type { DiagramContent, DiagramDefinition, DiagramLayout } from "./diagrams.ts";

/** The space around a diagram's nodes, as the desktop leaves. */
export const MARGIN = 20;
const GAP = 40;

export interface Point {
  readonly x: number;
  readonly y: number;
}

export interface Size {
  readonly width: number;
  readonly height: number;
}

/** What computes a layout: elkjs, in a worker or in-process, or anything that answers the same way. */
export interface LayoutEngine {
  layout(graph: ElkNode): Promise<ElkNode>;
}

export interface ElkEngineOptions {
  /**
   * Where elkjs's worker script (`elkjs/lib/elk-worker.min.js`) is served. The worker is started on the first layout,
   * so a page that never shows a diagram never fetches it. Without it, elkjs runs in-process, loaded on the first
   * layout.
   */
  readonly workerUrl?: string | URL;
}

/** elkjs as a layout engine, loaded when it first lays something out. */
export function elkEngine(options: ElkEngineOptions = {}): LayoutEngine {
  let elk: Promise<LayoutEngine> | null = null;
  const load = async (): Promise<LayoutEngine> => {
    if (options.workerUrl !== undefined) {
      const ELK = constructor(await import("elkjs/lib/elk-api.js"));
      return new ELK({ workerUrl: String(options.workerUrl) });
    }
    const ELK = constructor(await import("elkjs/lib/elk.bundled.js"));
    return new ELK();
  };
  return {
    layout(graph) {
      elk ??= load();
      return elk.then((engine) => engine.layout(graph));
    },
  };
}

type ElkConstructor = new (args?: { workerUrl?: string }) => LayoutEngine;

// elkjs is CommonJS: imported as a module, its constructor is the default export's default, or the default itself.
function constructor(module: unknown): ElkConstructor {
  const exported = (module as { default: unknown }).default as { default?: unknown };
  return (typeof exported.default === "function" ? exported.default : exported) as ElkConstructor;
}

let shared: LayoutEngine | null = null;

/** The engine diagrams use unless given another: elkjs in-process, or as {@link setDefaultLayoutEngine} says. */
export function defaultLayoutEngine(): LayoutEngine {
  shared ??= elkEngine();
  return shared;
}

/** Sets the engine diagrams use unless given another, such as `elkEngine({ workerUrl })` for a page's worker. */
export function setDefaultLayoutEngine(engine: LayoutEngine): void {
  shared = engine;
}

/** The options for ELK's counterpart of each Zest layout the desktop uses. */
export function elkOptions(layout: DiagramLayout): LayoutOptions {
  const common: LayoutOptions = {
    "elk.spacing.nodeNode": String(GAP),
    "elk.padding": `[top=${MARGIN},left=${MARGIN},bottom=${MARGIN},right=${MARGIN}]`,
    "elk.randomSeed": "1",
  };
  switch (layout) {
    case "tree":
      return { ...common, "elk.algorithm": "mrtree", "elk.direction": "DOWN" };
    case "spring":
      return { ...common, "elk.algorithm": "force" };
    case "radial":
      return { ...common, "elk.algorithm": "radial" };
    case "grid":
    case "manual":
      return { ...common, "elk.algorithm": "box" };
  }
}

/**
 * Places nodes of the given sizes by a layout, the links between them guiding it, with the top-left node at
 * {@link MARGIN} from the edges. Links to unknown nodes and from a node to itself are left out.
 */
export async function arrange<N>(
  sizes: ReadonlyMap<N, Size>,
  links: readonly (readonly [N, N])[],
  layout: DiagramLayout,
  engine: LayoutEngine = defaultLayoutEngine(),
): Promise<Map<N, Point>> {
  const result = new Map<N, Point>();
  if (sizes.size === 0) {
    return result;
  }
  const ids = new Map<N, string>();
  const nodes = [...sizes.keys()];
  nodes.forEach((node, i) => ids.set(node, `n${i}`));
  const seen = new Set<string>();
  const edges = links.flatMap(([source, target]) => {
    const from = ids.get(source);
    const to = ids.get(target);
    const key = `${from}>${to}`;
    if (from === undefined || to === undefined || from === to || seen.has(key)) {
      return [];
    }
    seen.add(key);
    return [{ id: `e${seen.size}`, sources: [from], targets: [to] }];
  });
  const graph: ElkNode = {
    id: "root",
    layoutOptions: elkOptions(layout),
    children: nodes.map((node) => ({ id: ids.get(node)!, width: sizes.get(node)!.width, height: sizes.get(node)!.height })),
    edges,
  };
  const laid = await engine.layout(graph);
  const placed = new Map((laid.children ?? []).map((child) => [child.id, child]));
  let minX = Infinity;
  let minY = Infinity;
  for (const child of placed.values()) {
    minX = Math.min(minX, child.x ?? 0);
    minY = Math.min(minY, child.y ?? 0);
  }
  for (const node of nodes) {
    const child = placed.get(ids.get(node)!);
    result.set(node, {
      x: Math.round((child?.x ?? 0) - minX) + MARGIN,
      y: Math.round((child?.y ?? 0) - minY) + MARGIN,
    });
  }
  return result;
}

/** Storage that keeps text by key, as the browser's local storage does. */
export interface TextStorage {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

/** The local-storage key a document's diagram positions are kept under. */
export function positionsKey(documentUri: string): string {
  return `vernacular.diagram:${documentUri}`;
}

/**
 * Where nodes of a document's diagrams were moved by hand, kept per user in local storage, as the desktop keeps them
 * in a layout file: by diagram name, the root object and the object, each by its place in its resource.
 */
export class DiagramPositions {
  readonly key: string;
  readonly #storage: TextStorage | null;
  readonly #positions = new Map<string, Point>();

  constructor(key: string, storage: TextStorage | null = localStorageOrNull()) {
    this.key = key;
    this.#storage = storage;
    this.#read();
  }

  /**
   * The positions of a document's diagrams, in local storage when the page has it.
   * @param branch the branch the document is on, which has positions of its own; the first takes over those the
   *     document had before it had branches, before Share. Null if it has none
   */
  static of(documentUri: string, storage: TextStorage | null = localStorageOrNull(), branch: string | null = null): DiagramPositions {
    const before = new DiagramPositions(positionsKey(documentUri), storage);
    if (branch === null) {
      return before;
    }
    const positions = new DiagramPositions(`${positionsKey(documentUri)}@${branch}`, storage);
    if (positions.#positions.size === 0 && before.#positions.size > 0) {
      before.#positions.forEach((point, key) => positions.#positions.set(key, point));
      positions.#write();
      before.#positions.clear();
      before.#write();
    }
    return positions;
  }

  get(diagram: DiagramDefinition, root: EObject, object: EObject): Point | null {
    const key = entryKey(diagram, root, object);
    return key === null ? null : this.#positions.get(key) ?? null;
  }

  put(diagram: DiagramDefinition, root: EObject, object: EObject, point: Point): void {
    const key = entryKey(diagram, root, object);
    if (key !== null) {
      this.#positions.set(key, { x: Math.round(point.x), y: Math.round(point.y) });
      this.#write();
    }
  }

  remove(diagram: DiagramDefinition, root: EObject, object: EObject): void {
    const key = entryKey(diagram, root, object);
    if (key !== null && this.#positions.delete(key)) {
      this.#write();
    }
  }

  /** Forgets every position of one diagram of one object. */
  clear(diagram: DiagramDefinition, root: EObject): void {
    const prefix = entryPrefix(diagram, root);
    if (prefix === null) {
      return;
    }
    for (const key of [...this.#positions.keys()]) {
      if (key.startsWith(prefix)) {
        this.#positions.delete(key);
      }
    }
    this.#write();
  }

  isEmpty(diagram: DiagramDefinition, root: EObject): boolean {
    const prefix = entryPrefix(diagram, root);
    return prefix === null || ![...this.#positions.keys()].some((key) => key.startsWith(prefix));
  }

  #read(): void {
    const text = this.#storage?.getItem(this.key) ?? null;
    if (text === null) {
      return;
    }
    try {
      for (const [key, value] of Object.entries(JSON.parse(text) as Record<string, unknown>)) {
        if (Array.isArray(value) && value.length === 2 && value.every((n) => typeof n === "number" && Number.isFinite(n))) {
          this.#positions.set(key, { x: value[0], y: value[1] });
        }
      }
    } catch {
      console.warn(`Diagram positions under ${this.key} can't be read; they are ignored.`);
    }
  }

  #write(): void {
    if (this.#storage === null) {
      return;
    }
    try {
      if (this.#positions.size === 0) {
        this.#storage.removeItem(this.key);
      } else {
        const entries = [...this.#positions].sort(([a], [b]) => a.localeCompare(b)).map(([key, point]) => [key, [point.x, point.y]]);
        this.#storage.setItem(this.key, JSON.stringify(Object.fromEntries(entries)));
      }
    } catch (e) {
      console.warn(`Diagram positions can't be kept: ${e instanceof Error ? e.message : String(e)}`);
    }
  }
}

/** The page's local storage, or null where there is none or it is blocked. @internal */
export function localStorageOrNull(): TextStorage | null {
  try {
    return typeof localStorage === "undefined" ? null : localStorage;
  } catch {
    return null;
  }
}

// An object's place in its resource: its URI fragment.
function id(object: EObject): string | null {
  return object.eResource()?.getURIFragment(object) ?? null;
}

function entryPrefix(diagram: DiagramDefinition, root: EObject): string | null {
  const rootId = id(root);
  return rootId === null ? null : `${diagram.name}|${rootId}|`;
}

function entryKey(diagram: DiagramDefinition, root: EObject, object: EObject): string | null {
  const prefix = entryPrefix(diagram, root);
  const objectId = id(object);
  return prefix === null || objectId === null ? null : prefix + objectId;
}

/**
 * Places a diagram's top-level nodes, as the desktop's editor does: where they were moved by hand if they were, else
 * where they were last placed, and the rest by the diagram's layout, laid out over all of them, linked through the
 * top-level nodes their edges' ends are in.
 */
export async function placeTopLevel(
  content: DiagramContent,
  sizes: ReadonlyMap<EObject, Size>,
  positions: DiagramPositions,
  previous: ReadonlyMap<EObject, Point>,
  engine: LayoutEngine = defaultLayoutEngine(),
): Promise<Map<EObject, Point>> {
  const nodes = content.children(null).map((node) => node.object);
  const placed = new Map<EObject, Point>();
  let missing = false;
  for (const object of nodes) {
    const point = positions.get(content.diagram, content.root, object) ?? previous.get(object) ?? null;
    if (point !== null) {
      placed.set(object, point);
    } else {
      missing = true;
    }
  }
  if (missing) {
    const top = (object: EObject): EObject => {
      let node = content.node(object);
      while (node !== null && node.parent !== null) {
        node = content.node(node.parent);
      }
      return node?.object ?? object;
    };
    const arranged = await arrange(
      new Map(nodes.map((object) => [object, sizes.get(object) ?? { width: 100, height: 40 }])),
      content.edges.map((edge) => [top(edge.source), top(edge.target)] as const),
      content.diagram.layout,
      engine,
    );
    for (const [object, point] of arranged) {
      if (!placed.has(object)) {
        placed.set(object, point);
      }
    }
  }
  return placed;
}
