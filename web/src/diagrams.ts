// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Diagrams, as the desktop's com.humanfactor.emf.vernacular.edit.diagram: which objects a diagram shows as nodes,
// which references as edges, their styles and the layout, declared in code, the model file or a presentation
// annotation. A diagram's content is worked out from its root object; drawing it is vn-diagram's work.
import { EClass, EcorePackage, EReference, type EObject } from "@emf-sapwood/core";
import { presentationAnnotation } from "./annotations.ts";
import { Condition } from "./condition.ts";
import { FileSettings } from "./file.ts";
import { ModelPath, isEObject, reachedBy } from "./path.ts";
import { isComputed } from "./feature-maps.ts";
import { findClass } from "./packages.ts";

/** The shape of a node's box. */
export type NodeShape = "rectangle" | "rounded" | "ellipse";
/** How an edge's line is drawn. */
export type LineStyle = "solid" | "dashed" | "dotted";
/** The arrowhead at an edge's target. */
export type Arrow = "open" | "closed" | "diamond" | "none";
/** How a diagram places its nodes: by a layout algorithm, or by hand. */
export type DiagramLayout = "tree" | "spring" | "grid" | "radial" | "manual";

export const NODE_SHAPES: readonly NodeShape[] = ["rectangle", "rounded", "ellipse"];
export const LINE_STYLES: readonly LineStyle[] = ["solid", "dashed", "dotted"];
export const ARROWS: readonly Arrow[] = ["open", "closed", "diamond", "none"];
export const DIAGRAM_LAYOUTS: readonly DiagramLayout[] = ["tree", "spring", "grid", "radial", "manual"];

/** What a style sets; what it leaves out comes from the style below it. */
export interface StyleValues {
  readonly shape?: NodeShape | null;
  readonly width?: number | null;
  readonly height?: number | null;
  readonly foreground?: string | null;
  readonly background?: string | null;
  /** The foreground in the dark theme. */
  readonly darkForeground?: string | null;
  /** The background in the dark theme. */
  readonly darkBackground?: string | null;
  readonly lineStyle?: LineStyle | null;
  readonly lineWidth?: number | null;
  readonly arrow?: Arrow | null;
}

const COLOR = /^#[0-9a-fA-F]{6}$/;

/** How a node or an edge is drawn. Null values are unset, and come from the style below. */
export class Style {
  static readonly NONE = new Style({});
  /** What a node is drawn with when nothing sets it. */
  static readonly NODE = new Style({ shape: "rectangle" });
  /** What an edge is drawn with when nothing sets it. */
  static readonly EDGE = new Style({ lineStyle: "solid", lineWidth: 1, arrow: "open" });

  readonly shape: NodeShape | null;
  readonly width: number | null;
  readonly height: number | null;
  readonly foreground: string | null;
  readonly background: string | null;
  readonly darkForeground: string | null;
  readonly darkBackground: string | null;
  readonly lineStyle: LineStyle | null;
  readonly lineWidth: number | null;
  readonly arrow: Arrow | null;

  private constructor(values: StyleValues) {
    this.shape = values.shape ?? null;
    this.width = positive("width", values.width);
    this.height = positive("height", values.height);
    this.foreground = color("foreground", values.foreground);
    this.background = color("background", values.background);
    this.darkForeground = color("dark foreground", values.darkForeground);
    this.darkBackground = color("dark background", values.darkBackground);
    this.lineStyle = values.lineStyle ?? null;
    this.lineWidth = positive("line width", values.lineWidth);
    this.arrow = values.arrow ?? null;
  }

  /**
   * A style with these values.
   * @throws Error if a size isn't more than 0 or a color isn't written #rrggbb
   */
  static of(values: StyleValues = {}): Style {
    return new Style(values);
  }

  /** This style, with what it leaves unset taken from `below`. */
  over(below: Style | null): Style {
    if (below === null) {
      return this;
    }
    return new Style({
      shape: this.shape ?? below.shape,
      width: this.width ?? below.width,
      height: this.height ?? below.height,
      foreground: this.foreground ?? below.foreground,
      background: this.background ?? below.background,
      darkForeground: this.foreground !== null ? this.darkForeground : this.darkForeground ?? below.darkForeground,
      darkBackground: this.background !== null ? this.darkBackground : this.darkBackground ?? below.darkBackground,
      lineStyle: this.lineStyle ?? below.lineStyle,
      lineWidth: this.lineWidth ?? below.lineWidth,
      arrow: this.arrow ?? below.arrow,
    });
  }

  /** Whether each color this style sets has a value for the dark theme. */
  isForDarkTheme(): boolean {
    return (this.foreground === null || this.darkForeground !== null) && (this.background === null || this.darkBackground !== null);
  }

  /** This style with some values changed. */
  with(values: StyleValues): Style {
    return new Style({ ...this.values(), ...values });
  }

  /** The values this style sets. */
  values(): StyleValues {
    const { shape, width, height, foreground, background, darkForeground, darkBackground, lineStyle, lineWidth, arrow } = this;
    return { shape, width, height, foreground, background, darkForeground, darkBackground, lineStyle, lineWidth, arrow };
  }
}

function positive(what: string, value: number | null | undefined): number | null {
  if (value === null || value === undefined) {
    return null;
  }
  if (!(value > 0)) {
    throw new Error(`the ${what} must be more than 0, not ${value}`);
  }
  return value;
}

function color(what: string, value: string | null | undefined): string | null {
  if (value === null || value === undefined || value.trim() === "") {
    return null;
  }
  const text = value.trim();
  if (!COLOR.test(text)) {
    throw new Error(`the ${what} '${value}' is not a color written #rrggbb`);
  }
  return text.toLowerCase();
}

/** A style used while a condition holds for the object. */
export interface ConditionalStyle {
  readonly condition: Condition;
  readonly style: Style;
}

/** Objects shown as nodes: those a path reaches, optionally only those of one class, and the nodes inside them. */
export class NodeDefinition {
  readonly path: ModelPath;
  readonly objectClass: EClass;
  /** Whether the palette has a tool to create these, or null to decide from the path. */
  readonly tool: boolean | null;
  /** The tool's name, or null for the class's. */
  readonly toolLabel: string | null;
  /** The URL of the tool's icon, or null for the class's. */
  readonly toolImage: string | null;
  readonly style: Style;
  readonly styles: readonly ConditionalStyle[];
  readonly nodes: readonly NodeDefinition[];

  constructor(
    path: ModelPath,
    objectClass: EClass,
    tool: boolean | null,
    toolLabel: string | null,
    toolImage: string | null,
    style: Style,
    styles: readonly ConditionalStyle[],
    nodes: readonly NodeDefinition[],
  ) {
    this.path = path;
    this.objectClass = objectClass;
    this.tool = tool;
    this.toolLabel = toolLabel;
    this.toolImage = toolImage;
    this.style = style;
    this.styles = [...styles];
    this.nodes = [...nodes];
  }

  /**
   * The class of the objects a path reaches.
   * @throws Error if it reaches values, not objects
   */
  static reached(path: ModelPath): EClass {
    const last = path.last;
    if (last.kind === "feature" && last.feature instanceof EReference && last.feature.eReferenceType !== null) {
      return last.feature.eReferenceType;
    }
    if (last.kind === "incoming") {
      return reachedBy(last)!;
    }
    if (last.kind === "container") {
      return last.type ?? (EcorePackage.getEClassifier("EObject") as EClass);
    }
    throw new Error(`'${path}' reaches values, not objects to show as nodes`);
  }

  /** Whether a value the path reaches is shown. */
  shows(value: unknown): value is EObject {
    return isEObject(value) && this.objectClass.isInstance(value);
  }

  /**
   * The containment reference a palette tool adds new objects to: there is one when the path is a single changeable
   * containment reference and the class can be made, unless the tool is turned off.
   */
  creationReference(): EReference | null {
    const steps = this.path.steps;
    const step = steps[0];
    if (this.tool === false || steps.length !== 1 || step.kind !== "feature" || step.repeated) {
      return null;
    }
    const reference = step.feature;
    if (!(reference instanceof EReference) || !reference.containment || !reference.changeable || isComputed(reference)
      || this.objectClass.abstract || this.objectClass.interface) {
      return null;
    }
    return reference;
  }

  /** How an object is drawn: the node's style, then each style whose condition holds, in order. */
  styleOf(object: EObject): Style {
    let result = this.style.over(Style.NODE);
    for (const conditional of this.styles) {
      if (conditional.condition.test(object)) {
        result = conditional.style.over(result);
      }
    }
    return result;
  }
}

/** A reference shown as lines from each node of a class to the nodes it refers to. */
export class EdgeDefinition {
  readonly source: EClass;
  readonly reference: EReference;
  /** Whether the palette has a tool to connect nodes, or null to decide from the reference. */
  readonly tool: boolean | null;
  /** The tool's name, or null for the reference's. */
  readonly toolLabel: string | null;
  /** The URL of the tool's icon, or null for none. */
  readonly toolImage: string | null;
  readonly style: Style;
  readonly styles: readonly ConditionalStyle[];

  constructor(source: EClass, reference: EReference, tool: boolean | null, toolLabel: string | null,
    toolImage: string | null, style: Style,
    styles: readonly ConditionalStyle[]) {
    const owner = reference.eContainingClass;
    if (owner === null || (owner !== source && !owner.isSuperTypeOf(source))) {
      throw new Error(`${source.name} has no reference '${reference.name}'`);
    }
    this.source = source;
    this.reference = reference;
    this.tool = tool;
    this.toolLabel = toolLabel;
    this.toolImage = toolImage;
    this.style = style;
    this.styles = [...styles];
  }

  /** The class the lines end at. */
  get target(): EClass {
    return this.reference.eReferenceType!;
  }

  /** Whether the palette has a tool to connect nodes with this reference. */
  canConnect(): boolean {
    const reference = this.reference;
    return this.tool !== false && reference.changeable && !isComputed(reference) && !reference.containment
      && !reference.container;
  }

  /** How a line from an object is drawn: the edge's style, then each style whose condition holds, in order. */
  styleOf(sourceObject: EObject): Style {
    let result = this.style.over(Style.EDGE);
    for (const conditional of this.styles) {
      if (conditional.condition.test(sourceObject)) {
        result = conditional.style.over(result);
      }
    }
    return result;
  }
}

function sameOrSuper(a: EClass, b: EClass): boolean {
  return a === b || a.isSuperTypeOf(b);
}

/** A diagram that objects of a class can be opened as. */
export class DiagramDefinition {
  readonly name: string;
  readonly rootClass: EClass;
  readonly layout: DiagramLayout;
  readonly nodes: readonly NodeDefinition[];
  readonly edges: readonly EdgeDefinition[];

  constructor(name: string, rootClass: EClass, layout: DiagramLayout | null, nodes: readonly NodeDefinition[],
    edges: readonly EdgeDefinition[]) {
    if (name.trim() === "") {
      throw new Error("a diagram needs a name");
    }
    this.name = name.trim();
    this.rootClass = rootClass;
    this.layout = layout ?? "tree";
    this.nodes = [...nodes];
    this.edges = [...edges];
  }

  /** Starts a diagram of objects of a class. */
  static on(rootClass: EClass, name: string): DiagramBuilder {
    return new DiagramBuilder(rootClass, name);
  }

  /**
   * What the diagram shows of an object as the model is now.
   * @throws Error if the object isn't of the diagram's class
   */
  content(root: EObject): DiagramContent {
    if (!this.rootClass.isInstance(root)) {
      throw new Error(`'${this.name}' is a diagram of ${this.rootClass.name}, not of ${root.eClass().name}`);
    }
    return DiagramContent.of(this, root);
  }

  /** Every node definition, nested ones after the one around them. */
  allNodes(): NodeDefinition[] {
    const all: NodeDefinition[] = [];
    const collect = (nodes: readonly NodeDefinition[]): void => {
      for (const node of nodes) {
        all.push(node);
        collect(node.nodes);
      }
    };
    collect(this.nodes);
    return all;
  }

  /**
   * Whether the diagram can be shown on a dark canvas: every color its nodes and edges declare, conditional ones
   * included, has a value for the dark theme. One that can't keeps its light canvas in the dark theme.
   */
  isForDarkTheme(): boolean {
    return [...this.allNodes(), ...this.edges].every((each) =>
      each.style.isForDarkTheme() && each.styles.every((conditional) => conditional.style.isForDarkTheme()));
  }

  /** The nodes the palette can create. */
  creationTools(): NodeDefinition[] {
    return this.allNodes().filter((node) => node.creationReference() !== null);
  }

  /** The edges the palette can connect. */
  connectionTools(): EdgeDefinition[] {
    return this.edges.filter((edge) => edge.canConnect());
  }

  toString(): string {
    return this.name;
  }
}

/** Builds a {@link DiagramDefinition}. */
export class DiagramBuilder {
  readonly #rootClass: EClass;
  readonly #name: string;
  #layout: DiagramLayout = "tree";
  readonly #nodes: NodeDefinition[] = [];
  readonly #edges: EdgeDefinition[] = [];

  /** @internal */
  constructor(rootClass: EClass, name: string) {
    this.#rootClass = rootClass;
    this.#name = name;
  }

  layout(value: DiagramLayout): this {
    this.#layout = value;
    return this;
  }

  /**
   * Shows the objects a path from the root reaches.
   * @throws Error if the path is wrong or reaches values
   */
  node(path: string, configure: (node: NodeBuilder) => void = () => {}): this {
    this.#nodes.push(NodeBuilder.build(this.#rootClass, path, configure));
    return this;
  }

  /**
   * Shows a reference of a class as lines.
   * @throws Error if the class has no such reference
   */
  edge(source: EClass, reference: string, configure: (edge: EdgeBuilder) => void = () => {}): this {
    const edge = new EdgeBuilder(source, reference);
    configure(edge);
    this.#edges.push(edge.build());
    return this;
  }

  /**
   * The diagram.
   * @throws Error if it has no nodes, or an edge starts or ends at a class no node shows
   */
  build(): DiagramDefinition {
    const diagram = new DiagramDefinition(this.#name, this.#rootClass, this.#layout, this.#nodes, this.#edges);
    if (this.#nodes.length === 0) {
      throw new Error(`the diagram '${diagram.name}' has no nodes`);
    }
    const shown = diagram.allNodes().map((node) => node.objectClass);
    const related = (eClass: EClass): boolean =>
      shown.some((node) => sameOrSuper(node, eClass) || sameOrSuper(eClass, node));
    for (const edge of this.#edges) {
      const what = `${edge.source.name}.${edge.reference.name}`;
      if (!related(edge.source)) {
        throw new Error(`${what} starts at ${edge.source.name}, which no node of the diagram '${diagram.name}' shows`);
      }
      if (!related(edge.target)) {
        throw new Error(`${what} ends at ${edge.target.name}, which no node of the diagram '${diagram.name}' shows`);
      }
    }
    return diagram;
  }
}

/** Builds a {@link NodeDefinition}. */
export class NodeBuilder {
  readonly #from: EClass;
  readonly #path: ModelPath;
  #type: EClass | null = null;
  #tool: boolean | null = null;
  #toolLabel: string | null = null;
  #toolImage: string | null = null;
  #style: Style = Style.NONE;
  readonly #conditions: { condition: string; style: Style }[] = [];
  readonly #nodes: NodeDefinition[] = [];

  private constructor(from: EClass, path: string) {
    this.#from = from;
    if (path.trim() === "") {
      throw new Error("a node has no path");
    }
    this.#path = ModelPath.parse(from, path.trim());
    NodeDefinition.reached(this.#path);
  }

  /** @internal */
  static build(from: EClass, path: string, configure: (node: NodeBuilder) => void): NodeDefinition {
    const node = new NodeBuilder(from, path);
    configure(node);
    return node.#build();
  }

  /**
   * Shows only objects of this class, or a subclass.
   * @throws Error if the path can't reach objects of the class
   */
  type(value: EClass | null): this {
    const reached = NodeDefinition.reached(this.#path);
    if (value !== null && !sameOrSuper(reached, value)) {
      throw new Error(`'${this.#path}' reaches ${reached.name}, and ${value.name} is not one`);
    }
    this.#type = value;
    return this;
  }

  tool(value: boolean): this {
    this.#tool = value;
    return this;
  }

  /** The name of the palette's tool, or null for the usual one. */
  toolLabel(value: string | null): this {
    this.#toolLabel = value;
    return this;
  }

  /** The URL of the icon of the palette's tool, or null for the usual one. */
  toolImage(value: string | null): this {
    this.#toolImage = value;
    return this;
  }

  style(value: Style): this {
    this.#style = value;
    return this;
  }

  /** Uses a style while a condition on the object holds; checked when the node is built. */
  when(condition: string, value: Style): this {
    this.#conditions.push({ condition, style: value });
    return this;
  }

  /** Shows, inside each node, the objects a path from it reaches. */
  node(nestedPath: string, configure: (node: NodeBuilder) => void = () => {}): this {
    this.#nodes.push(NodeBuilder.build(this.#objectClass(), nestedPath, configure));
    return this;
  }

  #objectClass(): EClass {
    return this.#type ?? NodeDefinition.reached(this.#path);
  }

  #build(): NodeDefinition {
    const objectClass = this.#objectClass();
    const styles = this.#conditions.map(({ condition, style }) => ({
      condition: Condition.parse(objectClass, condition),
      style,
    }));
    return new NodeDefinition(this.#path, objectClass, this.#tool, this.#toolLabel, this.#toolImage, this.#style,
      styles, this.#nodes);
  }

  toString(): string {
    return `${this.#from.name}: ${this.#path}`;
  }
}

/** Builds an {@link EdgeDefinition}. */
export class EdgeBuilder {
  readonly #source: EClass;
  readonly #reference: EReference;
  #tool: boolean | null = null;
  #toolLabel: string | null = null;
  #toolImage: string | null = null;
  #style: Style = Style.NONE;
  readonly #styles: ConditionalStyle[] = [];

  /** @internal */
  constructor(source: EClass, reference: string) {
    this.#source = source;
    if (reference.trim() === "") {
      throw new Error(`an edge of ${source.name} names no reference`);
    }
    const feature = source.getEStructuralFeature(reference.trim());
    if (!(feature instanceof EReference)) {
      throw new Error(`${source.name} has no reference '${reference}'`);
    }
    this.#reference = feature;
  }

  tool(value: boolean): this {
    this.#tool = value;
    return this;
  }

  /** The name of the palette's tool, or null for the usual one. */
  toolLabel(value: string | null): this {
    this.#toolLabel = value;
    return this;
  }

  /** The URL of the icon of the palette's tool, or null for the usual one. */
  toolImage(value: string | null): this {
    this.#toolImage = value;
    return this;
  }

  style(value: Style): this {
    this.#style = value;
    return this;
  }

  /**
   * Uses a style while a condition on the source object holds.
   * @throws Error if the condition is wrong
   */
  when(condition: string, value: Style): this {
    this.#styles.push({ condition: Condition.parse(this.#source, condition), style: value });
    return this;
  }

  /** @internal */
  build(): EdgeDefinition {
    return new EdgeDefinition(this.#source, this.#reference, this.#tool, this.#toolLabel, this.#toolImage, this.#style,
      this.#styles);
  }
}

/** An object shown as a node, with what declared it and the node it is inside, or null at the top. */
export class DiagramNode {
  readonly object: EObject;
  readonly definition: NodeDefinition;
  readonly parent: EObject | null;

  constructor(object: EObject, definition: NodeDefinition, parent: EObject | null) {
    this.object = object;
    this.definition = definition;
    this.parent = parent;
  }

  style(): Style {
    return this.definition.styleOf(this.object);
  }
}

/** A line from one node to another, for a reference. */
export class DiagramEdge {
  readonly source: EObject;
  readonly target: EObject;
  readonly definition: EdgeDefinition;

  constructor(source: EObject, target: EObject, definition: EdgeDefinition) {
    this.source = source;
    this.target = target;
    this.definition = definition;
  }

  style(): Style {
    return this.definition.styleOf(this.source);
  }
}

/**
 * What a diagram shows of its root object: each object once, by the first node definition that reaches it, and a
 * line for each reference between objects shown, once per target.
 */
export class DiagramContent {
  readonly diagram: DiagramDefinition;
  readonly root: EObject;
  readonly nodes: readonly DiagramNode[];
  readonly edges: readonly DiagramEdge[];

  private constructor(diagram: DiagramDefinition, root: EObject, nodes: DiagramNode[], edges: DiagramEdge[]) {
    this.diagram = diagram;
    this.root = root;
    this.nodes = nodes;
    this.edges = edges;
  }

  /** @internal */
  static of(diagram: DiagramDefinition, root: EObject): DiagramContent {
    const shown = new Map<EObject, DiagramNode>();
    const add = (definitions: readonly NodeDefinition[], from: EObject, parent: EObject | null): void => {
      for (const definition of definitions) {
        for (const value of definition.path.reach(from)) {
          if (definition.shows(value) && !shown.has(value)) {
            shown.set(value, new DiagramNode(value, definition, parent));
            add(definition.nodes, value, value);
          }
        }
      }
    };
    add(diagram.nodes, root, null);
    const edges: DiagramEdge[] = [];
    for (const node of shown.values()) {
      for (const edge of diagram.edges) {
        if (!edge.source.isInstance(node.object)) {
          continue;
        }
        const value = node.object.eGet(edge.reference);
        const targets = edge.reference.many ? [...(value as Iterable<unknown>)] : value === null ? [] : [value];
        const seen = new Set<EObject>();
        for (const target of targets) {
          if (isEObject(target) && shown.has(target) && !seen.has(target)) {
            seen.add(target);
            edges.push(new DiagramEdge(node.object, target, edge));
          }
        }
      }
    }
    return new DiagramContent(diagram, root, [...shown.values()], edges);
  }

  /** The node showing an object, or null. */
  node(object: EObject): DiagramNode | null {
    return this.nodes.find((node) => node.object === object) ?? null;
  }

  /** The nodes directly inside a node's object, or at the top for null. */
  children(parent: EObject | null): DiagramNode[] {
    return this.nodes.filter((node) => node.parent === parent);
  }
}

/** The presentation annotation key diagrams are declared under. */
export const DIAGRAM_KEY = "diagram";

/**
 * The diagrams objects can be opened as: declared in code, then in the model file and the class's presentation
 * annotation (`diagram`), as the desktop's Diagrams. A class has its own diagrams and its supertypes'; one of its own
 * hides a supertype's of the same name.
 */
export class Diagrams {
  readonly #useAnnotations: boolean;
  readonly #declared = new Map<EClass, DiagramDefinition[]>();

  private constructor(useAnnotations: boolean) {
    this.#useAnnotations = useAnnotations;
  }

  /** Diagrams from code, the model file and annotations. */
  static fromAnnotations(): Diagrams {
    return new Diagrams(true);
  }

  /** Diagrams from code only. */
  static none(): Diagrams {
    return new Diagrams(false);
  }

  /** Declares a diagram, in place of one of the same class and name declared in code before. */
  add(diagram: DiagramDefinition): this {
    const list = this.#declared.get(diagram.rootClass) ?? [];
    this.#declared.set(diagram.rootClass, [...list.filter((each) => each.name !== diagram.name), diagram]);
    return this;
  }

  /**
   * The diagrams an object of a class can be opened as: its class's own, then its supertypes', each name once.
   * @throws Error if an annotation is wrong
   */
  diagramsOf(eClass: EClass): DiagramDefinition[] {
    const found = new Map<string, DiagramDefinition>();
    for (const owner of [eClass, ...eClass.eAllSuperTypes]) {
      for (const diagram of this.#own(owner)) {
        if (!found.has(diagram.name)) {
          found.set(diagram.name, diagram);
        }
      }
    }
    return [...found.values()];
  }

  /** A class's diagram by name, or null. */
  diagram(eClass: EClass, name: string): DiagramDefinition | null {
    return this.diagramsOf(eClass).find((diagram) => diagram.name === name) ?? null;
  }

  #own(owner: EClass): DiagramDefinition[] {
    const own = [...this.#declared.get(owner) ?? []];
    if (this.#useAnnotations) {
      own.push(...FileSettings.of(owner)?.diagramsOf(owner) ?? []);
      const value = presentationAnnotation(owner, DIAGRAM_KEY);
      if (value !== null && value.trim() !== "") {
        own.push(...Diagrams.parse(owner, value));
      }
    }
    return own;
  }

  /**
   * Reads diagrams written one a line, as a presentation annotation gives them:
   * `Writers and books: nodes writers, books { reviews as Review }; edges Book.author; layout spring`.
   * @throws Error naming the class and the line
   */
  static parse(rootClass: EClass, value: string): DiagramDefinition[] {
    const diagrams: DiagramDefinition[] = [];
    for (const raw of value.split(/\r\n|\r|\n/)) {
      const line = raw.trim();
      if (line === "") {
        continue;
      }
      try {
        diagrams.push(parseLine(rootClass, line));
      } catch (e) {
        throw new Error(`${rootClass.name}'s diagram '${line}': ${(e as Error).message}`, { cause: e });
      }
    }
    return diagrams;
  }

  /**
   * A layout by name, in any case.
   * @throws Error if there is none of that name
   */
  static layout(name: string): DiagramLayout {
    const wanted = name.trim().toLowerCase();
    const layout = DIAGRAM_LAYOUTS.find((each) => each === wanted);
    if (layout === undefined) {
      throw new Error(`'${name}' is not a layout: tree, spring, grid, radial or manual`);
    }
    return layout;
  }
}

/** A class a diagram names, in its root class's package or another of its model. */
export function diagramClass(rootClass: EClass, name: string): EClass {
  const ePackage = rootClass.ePackage;
  const eClass = ePackage === null ? null : findClass(ePackage, name);
  if (eClass === null) {
    throw new Error(`${ePackage?.name} has no class '${name}'`);
  }
  return eClass;
}

function parseLine(rootClass: EClass, line: string): DiagramDefinition {
  const colon = line.indexOf(":");
  if (colon <= 0) {
    throw new Error("write the diagram's name, ':' and its nodes, as in 'Writers and books: nodes writers, books'");
  }
  const builder = DiagramDefinition.on(rootClass, line.slice(0, colon));
  for (const clause of split(line.slice(colon + 1), ";")) {
    const text = clause.trim();
    if (text === "") {
      continue;
    }
    const space = text.indexOf(" ");
    const keyword = space < 0 ? text : text.slice(0, space);
    const rest = space < 0 ? "" : text.slice(space + 1).trim();
    switch (keyword) {
      case "nodes":
        for (const node of nodes(rest)) {
          builder.node(node.path, (configure) => applyNode(node, configure, rootClass));
        }
        break;
      case "edges":
        for (const edge of split(rest, ",")) {
          const name = edge.trim();
          const dot = name.lastIndexOf(".");
          if (dot <= 0) {
            throw new Error(`write an edge as Class.reference, not '${name}'`);
          }
          builder.edge(diagramClass(rootClass, name.slice(0, dot).trim()), name.slice(dot + 1).trim());
        }
        break;
      case "layout":
        builder.layout(Diagrams.layout(rest));
        break;
      default:
        throw new Error(`'${keyword}' is not nodes, edges or layout`);
    }
  }
  return builder.build();
}

interface NodeSpec {
  readonly path: string;
  readonly type: string | null;
  readonly nested: readonly NodeSpec[];
}

function applyNode(spec: NodeSpec, node: NodeBuilder, rootClass: EClass): void {
  if (spec.type !== null) {
    node.type(diagramClass(rootClass, spec.type));
  }
  for (const child of spec.nested) {
    node.node(child.path, (configure) => applyNode(child, configure, rootClass));
  }
}

function nodes(text: string): NodeSpec[] {
  const at = { index: 0 };
  const found = nodesFrom(text, at);
  if (at.index < text.length) {
    throw new Error("'}' without '{' in the nodes");
  }
  return found;
}

function nodesFrom(text: string, at: { index: number }): NodeSpec[] {
  const found: NodeSpec[] = [];
  let item = "";
  let nested: NodeSpec[] = [];
  while (at.index < text.length) {
    const c = text[at.index];
    if (c === "{") {
      at.index++;
      nested = nodesFrom(text, at);
      if (at.index >= text.length || text[at.index] !== "}") {
        throw new Error("'{' without '}' in the nodes");
      }
      at.index++;
    } else if (c === "}") {
      break;
    } else if (c === ",") {
      found.push(node(item, nested));
      item = "";
      nested = [];
      at.index++;
    } else {
      item += c;
      at.index++;
    }
  }
  if (item.trim() !== "" || nested.length > 0) {
    found.push(node(item, nested));
  }
  return found;
}

function node(item: string, nested: NodeSpec[]): NodeSpec {
  const text = item.trim();
  if (text === "") {
    throw new Error("a node has no path");
  }
  const as = text.indexOf(" as ");
  return as < 0
    ? { path: text, type: null, nested }
    : { path: text.slice(0, as).trim(), type: text.slice(as + 4).trim(), nested };
}

function split(text: string, separator: string): string[] {
  const parts: string[] = [];
  let depth = 0;
  let start = 0;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (c === "{") {
      depth++;
    } else if (c === "}") {
      depth--;
    } else if (c === separator && depth === 0) {
      parts.push(text.slice(start, i));
      start = i + 1;
    }
  }
  parts.push(text.slice(start));
  return parts;
}
