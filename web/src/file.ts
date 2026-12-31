// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The Vernacular model file, as the desktop's VernacularFiles, FileChecker and FileSettings: read with Sapwood against
// Vernacular's own metamodel, checked against the package it describes, and combined, later files winning. The same
// `.vernacular` file serves an application's desktop and browser apps.
import {
  EClass,
  EEnum,
  EEnumLiteral,
  EPackage,
  EReference,
  ResourceSet,
  type ENamedElement,
  type EObject,
  type EStructuralFeature,
} from "@emf-sapwood/core";
import { loadXmi } from "@emf-sapwood/xmi";
import { items } from "./annotations.ts";
import { Condition } from "./condition.ts";
import { Decorator, parseCorner } from "./decorators.ts";
import {
  ARROWS,
  DiagramDefinition,
  Diagrams,
  LINE_STYLES,
  NODE_SHAPES,
  Style,
  type DiagramBuilder,
  type EdgeBuilder,
  type NodeBuilder,
} from "./diagrams.ts";
import { groupTemplate, LabelTemplate } from "./label.ts";
import { VERNACULAR_ECORE } from "./metamodel.ts";
import { loadEcore } from "./metamodels.ts";
import { isMessage, isTextKey, registerModelTexts, textKeyOf } from "./model-texts.ts";
import { isPath, ModelPath } from "./path.ts";
import { isPreferenceName, Preferences, preference, type Preference, type PreferenceKind } from "./preferences.ts";
import { setValues, type SetValuesAction } from "./set-values.ts";
import { TreeFilter, TreeOrder } from "./tree.ts";
import type { ModelCheck } from "./validation.ts";
import { isChosen, isFeatureMap } from "./feature-maps.ts";
import { descendants, findClass, modelClasses } from "./packages.ts";
import { locale, pageLanguage } from "./texts.ts";

/** The extension of Vernacular model files. */
export const FILE_EXTENSION = "vernacular";

/** The namespace URI of Vernacular model files. */
export const FILE_NS_URI = "http://www.humanfactor.com/vernacular/file/1.0";

/** A mistake in a model file, or a warning about one. */
export interface FileProblem {
  /** The file, or null for a model made in code. */
  readonly uri: string | null;
  readonly severity: "error" | "warning";
  readonly message: string;
  /** The setting in the file the problem is about, such as a column or a class's entry; null if the file couldn't be read. */
  readonly object: EObject | null;
  /** The feature of `object` that is wrong, or null if none is alone. */
  readonly feature: EStructuralFeature | null;
}

/** Model files that can't be used: every mistake found, and any warnings. */
export class VernacularFileError extends Error {
  readonly problems: readonly FileProblem[];

  constructor(problems: readonly FileProblem[]) {
    super(problems.map(problemText).join("\n"));
    this.name = "VernacularFileError";
    this.problems = [...problems];
  }
}

/** A problem as one line: the file's name, then what is wrong. */
export function problemText(problem: FileProblem): string {
  const name = problem.uri === null ? "The Vernacular model" : problem.uri.slice(problem.uri.lastIndexOf("/") + 1);
  return `${name}${problem.severity === "warning" ? " (warning)" : ""}: ${problem.message}`;
}

/** A model file to read: its URI, its contents, and the translations of the `%key` texts it uses. */
export interface VernacularFileSource {
  /** Where it is, such as `https://example.com/app/library.vernacular`; images are found relative to it. */
  readonly uri: string;
  readonly contents: string | Uint8Array;
  /**
   * The `.properties` files beside it (`library.properties`, `library_de.properties` and so on), most specific locale
   * first, as their text. {@link translationsBeside} fetches them.
   */
  readonly translations?: readonly string[];
}

/** A model file already read, with where it came from and its translations. */
export interface VernacularFileModel {
  readonly model: EObject;
  readonly uri: string | null;
  readonly translations?: readonly string[];
}

let metamodel: Promise<EPackage> | null = null;

/** Vernacular's own metamodel, the package model files are instances of, read once and registered. */
export function vernacularPackage(): Promise<EPackage> {
  metamodel ??= loadEcore([{ uri: "vernacular.ecore", contents: VERNACULAR_ECORE }]).then(([ePackage]) => ePackage);
  return metamodel;
}

/**
 * Reads one model file.
 * @throws VernacularFileError if it can't be read, or isn't a Vernacular model file
 */
export async function readVernacularFile(source: VernacularFileSource): Promise<EObject> {
  const ePackage = await vernacularPackage();
  const set = new ResourceSet();
  set.packageRegistry.register(ePackage);
  const resource = set.createResource(source.uri);
  const fail = (message: string) => new VernacularFileError([{ uri: source.uri, severity: "error", message, object: null, feature: null }]);
  try {
    loadXmi(resource, source.contents);
  } catch (e) {
    throw fail(`cannot be read: ${(e as Error).message}`);
  }
  if (resource.errors.length > 0) {
    throw fail(`cannot be read: ${resource.errors.map((each) => each.message).join("; ")}`);
  }
  const root = resource.contents.size === 0 ? null : resource.contents.get(0);
  if (root === null || root.eClass() !== ePackage.getEClassifier("VernacularModel")) {
    throw fail("is not a Vernacular model file");
  }
  return root;
}

/**
 * Reads model files, checks them against `ePackage`, combines them (later files win) and registers the result, so
 * the presentation finds it through {@link FileSettings.of}.
 * @throws VernacularFileError naming every mistake in every file
 */
export async function loadVernacularFiles(ePackage: EPackage, ...sources: VernacularFileSource[]): Promise<FileSettings> {
  const models: VernacularFileModel[] = [];
  const problems: FileProblem[] = [];
  for (const source of sources) {
    try {
      models.push({ model: await readVernacularFile(source), uri: source.uri, translations: source.translations });
    } catch (e) {
      if (!(e instanceof VernacularFileError)) {
        throw e;
      }
      problems.push(...e.problems);
    }
  }
  if (problems.length > 0) {
    throw new VernacularFileError(problems);
  }
  return registerVernacularFiles(ePackage, models);
}

/** Checks models already read, combines and registers them. @throws VernacularFileError as {@link loadVernacularFiles} */
export function registerVernacularFiles(ePackage: EPackage, models: readonly VernacularFileModel[]): FileSettings {
  const settings = checkVernacularFiles(ePackage, models);
  settings.register();
  return settings;
}

/** Checks and combines models without registering them. @throws VernacularFileError as {@link loadVernacularFiles} */
export function checkVernacularFiles(ePackage: EPackage, models: readonly VernacularFileModel[]): FileSettings {
  return checkerOf(ePackage, models).result();
}

/**
 * Registers what is right in model files and leaves out what isn't, for showing a file while it is being edited. A
 * mistake costs only the smallest thing it is in, such as one column, decorator or field, or a condition, which then
 * doesn't apply; the class then uses what it would without that setting. An app should load its own files with
 * {@link loadVernacularFiles}, which refuses mistakes.
 *
 * @returns the registered settings, whose `problems` lists every mistake left out
 */
export function registerValidVernacularFiles(ePackage: EPackage, models: readonly VernacularFileModel[]): FileSettings {
  const settings = checkerOf(ePackage, models).validResult();
  settings.register();
  return settings;
}

/**
 * What is wrong in model files, the errors first, without registering them. Each problem names the object and feature it
 * is about, so an app that edits a file can show it there.
 */
export function vernacularFileProblems(ePackage: EPackage, models: readonly VernacularFileModel[]): FileProblem[] {
  return checkerOf(ePackage, models).problems();
}

/** What an open model file describes: the package, and the file's URI and translations. */
export interface DescribedFile extends Omit<VernacularFileModel, "model"> {
  readonly ePackage: EPackage;
}

/**
 * Checks a model file that is itself the open document, so an app that edits one shows each mistake on the setting it is
 * in: `rules.addModelCheck(vernacularFileCheck(() => ({ ePackage, uri: null })))`.
 *
 * @param describes what the file describes, since a file doesn't say where its model is; null checks nothing
 */
export function vernacularFileCheck(describes: (model: EObject) => DescribedFile | null): ModelCheck {
  return (root) => {
    const described = root.eClass().ePackage?.nsURI === FILE_NS_URI && root.eClass().name === "VernacularModel"
      ? describes(root)
      : null;
    if (described === null) {
      return [];
    }
    const { ePackage, uri, translations } = described;
    return vernacularFileProblems(ePackage, [{ model: root, uri, translations }]).map((problem) => ({
      severity: problem.severity,
      message: problem.message.charAt(0).toUpperCase() + problem.message.slice(1),
      object: problem.object ?? root,
      feature: problem.feature,
      rule: "vernacular.file",
    }));
  };
}

function checkerOf(ePackage: EPackage, models: readonly VernacularFileModel[]): FileChecker {
  const checker = new FileChecker(ePackage);
  models.forEach((each) => checker.add(each));
  return checker;
}

/**
 * Calls `listener` with a package whenever its registered files change: loaded, replaced or removed. Open documents
 * and their elements show the change by themselves. Returns a function that stops it.
 */
export function onVernacularFilesChange(listener: (ePackage: EPackage) => void): () => void {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** A number that changes whenever any package's registered files do, for readers that keep what they made of them. */
export function vernacularFilesRevision(): number {
  return revision;
}

const listeners = new Set<(ePackage: EPackage) => void>();
let revision = 0;

function filesChanged(ePackage: EPackage): void {
  revision++;
  [...listeners].forEach((listener) => listener(ePackage));
}

/**
 * Fetches the translations beside a model file for a locale, that of the texts in use unless one is given: for `app/library.vernacular` and `de-CH`,
 * `library_de_CH.properties`, `library_de.properties` and `library.properties`, those that exist, in that order.
 */
export async function translationsBeside(
  uri: string,
  language: string = locale() ?? pageLanguage(),
  fetchText: (url: string) => Promise<string | null> = async (url) => {
    const response = await fetch(url);
    return response.ok ? response.text() : null;
  },
): Promise<string[]> {
  const base = uri.replace(/\.[^./]*$/, "");
  const parts = language.split(/[-_]/).filter((part) => part !== "");
  const suffixes: string[] = [];
  for (let n = Math.min(parts.length, 3); n > 0; n--) {
    suffixes.push("_" + parts.slice(0, n).map((part, i) => (i === 1 ? part.toUpperCase() : i === 0 ? part.toLowerCase() : part)).join("_"));
  }
  suffixes.push("");
  const found: string[] = [];
  for (const suffix of suffixes) {
    const text = await fetchText(`${base}${suffix}.properties`).catch(() => null);
    if (text !== null) {
      found.push(text);
    }
  }
  return found;
}

/** Reads a `.properties` file's keys and values, as Java's `Properties.load` does for the common cases. */
export function parseProperties(text: string): Map<string, string> {
  const properties = new Map<string, string>();
  const lines = text.replace(/\r\n?/g, "\n").split("\n");
  for (let i = 0; i < lines.length; i++) {
    let line = lines[i].replace(/^[ \t\f]+/, "");
    if (line === "" || line.startsWith("#") || line.startsWith("!")) {
      continue;
    }
    while (/(^|[^\\])(\\\\)*\\$/.test(line) && i + 1 < lines.length) {
      line = line.slice(0, -1) + lines[++i].replace(/^[ \t\f]+/, "");
    }
    const match = /^((?:\\.|[^:=\s\\])*)[ \t\f]*[:=]?[ \t\f]*(.*)$/s.exec(line)!;
    properties.set(unescape(match[1]), unescape(match[2]));
  }
  return properties;
}

function unescape(text: string): string {
  return text.replace(/\\(u[0-9a-fA-F]{4}|.)/g, (_, escape: string) => {
    if (escape.startsWith("u") && escape.length === 5) {
      return String.fromCharCode(parseInt(escape.slice(1), 16));
    }
    return { t: "\t", n: "\n", r: "\r", f: "\f" }[escape] ?? escape;
  });
}

const COLUMN_ALIGNMENTS = ["auto", "left", "center", "right"] as const;

/** How a column's cells are aligned; `auto` is left, but right for numbers. */
export type ColumnAlignment = (typeof COLUMN_ALIGNMENTS)[number];

/** A column in a table: the row's label, or a feature or path of the row, with its width in pixels, or 0. */
export type ColumnSettings =
  & ({ readonly kind: "label" } | { readonly kind: "feature"; readonly feature: string })
  & { readonly width: number; readonly alignment: ColumnAlignment };

/** A tab of the navigator under an object of a class, showing some of its containment references. */
export interface NavigatorTabSettings {
  readonly title: string | null;
  readonly references: readonly EReference[];
}

/** A field of a layout's section. */
export interface FieldSettings {
  /** A feature's name, or a path such as `author.bookCount`, shown read-only. */
  readonly feature: string;
  readonly widget: string | null;
  readonly label: string | null;
  readonly help: string | null;
  readonly condition: string | null;
  readonly enabledWhen: string | null;
}

/** A section of a layout's page. */
export interface SectionSettings {
  readonly title: string | null;
  readonly columns: number;
  readonly fields: readonly FieldSettings[];
  readonly condition: string | null;
}

/** A page of a layout: features one after another, or sections of fields. */
export interface PageSettings {
  readonly title: string | null;
  readonly features: readonly string[];
  readonly sections: readonly SectionSettings[];
  readonly condition: string | null;
}

/** Whether a many-valued containment reference's values are grouped under a node, and what the node says. */
export interface GroupingSettings {
  readonly grouped: boolean;
  readonly label: string | null;
}

/** How a many-valued containment reference's values are split into partitions in the navigator. */
export type PartitioningSettings =
  | { readonly kind: "none" }
  | { readonly kind: "fixed"; readonly size: number }
  | { readonly kind: "classified"; readonly classifier: string };

const registrations = new WeakMap<EPackage, FileSettings>();

/** What model files say about one package, combined and checked. */
export class FileSettings {
  readonly ePackage: EPackage;
  /** Warnings about the files that didn't stop them from being used. */
  readonly warnings: readonly FileProblem[];
  /**
   * Everything found wrong: the mistakes left out by {@link registerValidVernacularFiles}, then the warnings.
   * Settings registered any other way have no mistakes.
   */
  readonly problems: readonly FileProblem[];
  /** @internal */ readonly labels = new Map<EClass, string>();
  /** @internal */ readonly tooltips = new Map<EClass, string>();
  /** @internal */ readonly images = new Map<EClass, string>();
  /** @internal */ readonly decorators = new Map<EClass, Decorator[]>();
  /** @internal */ readonly hidden = new Map<EClass, boolean>();
  /** @internal */ readonly filters = new Map<EClass, TreeFilter[]>();
  /** @internal */ readonly actions = new Map<EClass, SetValuesAction[]>();
  /** @internal */ readonly orders = new Map<EStructuralFeature, string>();
  /** @internal */ readonly readOnlyWhen = new Map<EStructuralFeature, string>();
  /** @internal */ readonly privates = new Map<EStructuralFeature, boolean>();
  /** @internal */ readonly groupReferences = new Map<EClass, boolean>();
  /** @internal */ readonly hideEmptyGroups = new Map<EClass, boolean>();
  /** @internal */ readonly navigators = new Map<EClass, NavigatorTabSettings[]>();
  /** @internal */ readonly showRoots = new Map<EClass, boolean>();
  /** @internal */ readonly columns = new Map<EClass, ColumnSettings[]>();
  /** @internal */ readonly treeColumns = new Map<EClass, ColumnSettings[]>();
  /** @internal */ readonly wizards = new Map<EClass, PageSettings[]>();
  /** @internal */ readonly forms = new Map<EClass, PageSettings[]>();
  /** @internal */ readonly diagrams = new Map<EClass, DiagramDefinition[]>();
  /** @internal */ readonly groupings = new Map<EStructuralFeature, GroupingSettings>();
  /** @internal */ readonly partitionings = new Map<EStructuralFeature, PartitioningSettings>();
  /** @internal */ readonly groupImages = new Map<EStructuralFeature, string>();
  /** @internal */ readonly groupDecorators = new Map<EStructuralFeature, Decorator[]>();
  /** @internal */ readonly partitionImages = new Map<EStructuralFeature, string>();
  /** @internal */ readonly editors = new Map<EStructuralFeature, string>();
  /** @internal */ readonly names = new Map<ENamedElement, string>();
  /** @internal */ readonly plurals = new Map<EClass, string>();
  /** @internal */ readonly descriptions = new Map<ENamedElement, string>();
  /** @internal */ readonly preferences: Preference[] = [];
  /** The translations beside the files, the first to look in first. @internal */ readonly translations: Map<string, string>[] = [];

  /** @internal */
  constructor(ePackage: EPackage, problems: readonly FileProblem[]) {
    this.ePackage = ePackage;
    this.problems = [...problems];
    this.warnings = this.problems.filter((each) => each.severity === "warning");
  }

  /** The settings registered for the package an element belongs to, or null. */
  static of(element: ENamedElement): FileSettings | null {
    const ePackage = packageOf(element);
    return ePackage === null ? null : (registrations.get(ePackage) ?? null);
  }

  /** Forgets the settings registered for a package, and the preferences they declared. */
  static unregister(ePackage: EPackage): void {
    if (FileSettings.#remove(ePackage)) {
      filesChanged(ePackage);
    }
  }

  static #remove(ePackage: EPackage): boolean {
    const settings = registrations.get(ePackage);
    if (settings !== undefined) {
      settings.preferences.forEach((each) => Preferences.default.undeclare(each.name));
      if (settings.translations.length > 0) {
        registerModelTexts(ePackage, null);
      }
      registrations.delete(ePackage);
    }
    return settings !== undefined;
  }

  /** Registers these settings for their package, replacing any registered before, and declares their preferences. */
  register(): void {
    FileSettings.#remove(this.ePackage);
    registrations.set(this.ePackage, this);
    this.preferences.forEach((each) => Preferences.default.declare(each));
    if (this.translations.length > 0) {
      registerModelTexts(this.ePackage, (key) => textIn(this.translations, key));
    }
    filesChanged(this.ePackage);
  }

  label(eClass: EClass): string | null {
    return this.labels.get(eClass) ?? null;
  }

  tooltip(eClass: EClass): string | null {
    return this.tooltips.get(eClass) ?? null;
  }

  /** A class's icon, as a URL resolved against the file. */
  image(eClass: EClass): string | null {
    return this.images.get(eClass) ?? null;
  }

  /** The icon of a many-valued containment reference's group node, as a URL resolved against the file. */
  groupImage(feature: EStructuralFeature): string | null {
    return this.groupImages.get(feature) ?? null;
  }

  /** The icon of a many-valued containment reference's partitions, as a URL resolved against the file. */
  partitionImage(feature: EStructuralFeature): string | null {
    return this.partitionImages.get(feature) ?? null;
  }

  decoratorsOf(eClass: EClass): readonly Decorator[] {
    return this.decorators.get(eClass) ?? [];
  }

  /** The decorators of a reference's group node, in the order the files give them. */
  groupDecoratorsOf(feature: EStructuralFeature): readonly Decorator[] {
    return this.groupDecorators.get(feature) ?? [];
  }

  isHidden(eClass: EClass): boolean | null {
    return this.hidden.get(eClass) ?? null;
  }

  filtersOf(eClass: EClass): readonly TreeFilter[] {
    return this.filters.get(eClass) ?? [];
  }

  actionsOf(eClass: EClass): readonly SetValuesAction[] {
    return this.actions.get(eClass) ?? [];
  }

  order(feature: EStructuralFeature): string | null {
    return this.orders.get(feature) ?? null;
  }

  readOnlyWhenOf(feature: EStructuralFeature): string | null {
    return this.readOnlyWhen.get(feature) ?? null;
  }

  /** Whether a feature is private, or null if the files don't say. */
  isPrivate(feature: EStructuralFeature): boolean | null {
    return this.privates.get(feature) ?? null;
  }

  groupsReferences(eClass: EClass): boolean | null {
    return this.groupReferences.get(eClass) ?? null;
  }

  /** Whether a class leaves empty groups out of the tree, or null if the file doesn't say. */
  hidesEmptyGroups(eClass: EClass): boolean | null {
    return this.hideEmptyGroups.get(eClass) ?? null;
  }

  navigator(eClass: EClass): readonly NavigatorTabSettings[] {
    return this.navigators.get(eClass) ?? [];
  }

  /** Whether a class's navigator tabs show the object itself at the top, or null if the file doesn't say. */
  showsRoot(eClass: EClass): boolean | null {
    return this.showRoots.get(eClass) ?? null;
  }

  columnsOf(eClass: EClass): readonly ColumnSettings[] {
    return this.columns.get(eClass) ?? [];
  }

  treeColumnsOf(eClass: EClass): readonly ColumnSettings[] {
    return this.treeColumns.get(eClass) ?? [];
  }

  wizard(eClass: EClass): readonly PageSettings[] {
    return this.wizards.get(eClass) ?? [];
  }

  form(eClass: EClass): readonly PageSettings[] {
    return this.forms.get(eClass) ?? [];
  }

  /** The diagrams a class's objects can be opened as, declared on the class itself. */
  diagramsOf(eClass: EClass): readonly DiagramDefinition[] {
    return this.diagrams.get(eClass) ?? [];
  }

  grouping(feature: EStructuralFeature): GroupingSettings | null {
    return this.groupings.get(feature) ?? null;
  }

  partitioning(feature: EStructuralFeature): PartitioningSettings | null {
    return this.partitionings.get(feature) ?? null;
  }

  editor(feature: EStructuralFeature): string | null {
    return this.editors.get(feature) ?? null;
  }

  /** The name a file gives a class, feature or enumeration value. */
  name(element: ENamedElement): string | null {
    return this.names.get(element) ?? null;
  }

  plural(eClass: EClass): string | null {
    return this.plurals.get(eClass) ?? null;
  }

  description(element: ENamedElement): string | null {
    return this.descriptions.get(element) ?? null;
  }

  preferencesDeclared(): readonly Preference[] {
    return [...this.preferences];
  }
}

function packageOf(element: ENamedElement): EPackage | null {
  if (element instanceof EPackage) {
    return element;
  }
  if (element instanceof EClass || element instanceof EEnum) {
    return element.ePackage;
  }
  if (element instanceof EEnumLiteral) {
    return element.eEnum?.ePackage ?? null;
  }
  const container = (element as EStructuralFeature).eContainingClass;
  if (container !== undefined && container !== null) {
    return container.ePackage;
  }
  const parent = element.eContainer();
  return parent instanceof EClass || parent instanceof EEnum ? parent.ePackage : null;
}

const VERSION = /^\d+(\.\d+)*$/;

/** A package's nsURI without its model version segment, as files name it. */
export function packageBase(ePackage: EPackage): string {
  const nsURI = ePackage.nsURI ?? "";
  return modelVersion(ePackage) === null ? nsURI : nsURI.slice(0, nsURI.lastIndexOf("/"));
}

/** A package's model version, the last segment of its nsURI, or null if it has none. */
export function modelVersion(ePackage: EPackage): string | null {
  const nsURI = ePackage.nsURI ?? "";
  const slash = nsURI.lastIndexOf("/");
  return slash > 0 && VERSION.test(nsURI.slice(slash + 1)) ? nsURI.slice(slash + 1) : null;
}

/** Compares dotted version numbers, such as 1.10.0 and 1.9.2. */
export function compareVersions(a: string, b: string): number {
  const left = a.split(".");
  const right = b.split(".");
  for (let i = 0; i < Math.max(left.length, right.length); i++) {
    const l = Number.parseInt(left[i] ?? "0", 10) || 0;
    const r = Number.parseInt(right[i] ?? "0", 10) || 0;
    if (l !== r) {
      return l < r ? -1 : 1;
    }
  }
  return 0;
}

/** A model file element's attribute, as text or null. */
function str(object: EObject, name: string): string | null {
  const value = object.eGet(name);
  return value === null || value === undefined ? null : String(value);
}

function list(object: EObject, name: string): EObject[] {
  return items(object.eGet(name)) as EObject[];
}

/** The name of an enumeration attribute's value, or null when it has none. */
function literal(object: EObject, name: string): string | null {
  const value = object.eGet(name) as EEnumLiteral | null | undefined;
  return value?.name ?? null;
}

function oneOf<T extends string>(values: readonly T[], name: string | null): T | null {
  return values.find((each) => each === name) ?? null;
}

function number(object: EObject, name: string): number | null {
  const value = object.eGet(name);
  return typeof value === "number" ? value : null;
}

function styleCondition(style: EObject): string {
  const condition = blankToNull(str(style, "condition"));
  if (condition === null) {
    throw new Error("a style has no condition");
  }
  return condition;
}

function styleOf(entry: EObject): Style {
  return Style.of({
    foreground: str(entry, "foreground"),
    background: str(entry, "background"),
    darkForeground: str(entry, "darkForeground"),
    darkBackground: str(entry, "darkBackground"),
    lineWidth: number(entry, "lineWidth"),
    shape: entry.eIsSet("shape") ? oneOf(NODE_SHAPES, literal(entry, "shape")) : null,
    lineStyle: entry.eIsSet("lineStyle") ? oneOf(LINE_STYLES, literal(entry, "lineStyle")) : null,
  });
}

function blankToNull(text: string | null): string | null {
  return text === null || text.trim() === "" ? null : text;
}

function quote(name: string | null): string {
  return name === null ? "(no name)" : `'${name}'`;
}

/** "; did you mean 'x'?" for the closest name, if one is close enough. */
export function suggestion(name: string | null, candidates: Iterable<{ readonly name: string | null }>): string {
  if (name === null) {
    return "";
  }
  let best: string | null = null;
  let bestDistance = Number.MAX_SAFE_INTEGER;
  for (const candidate of candidates) {
    if (candidate.name === null) {
      continue;
    }
    const d = distance(name.toLowerCase(), candidate.name.toLowerCase());
    if (d < bestDistance) {
      best = candidate.name;
      bestDistance = d;
    }
  }
  return best !== null && bestDistance <= Math.max(2, Math.floor(name.length / 3)) ? `; did you mean '${best}'?` : "";
}

function distance(a: string, b: string): number {
  let previous = Array.from({ length: b.length + 1 }, (_, j) => j);
  let current = new Array<number>(b.length + 1);
  for (let i = 1; i <= a.length; i++) {
    current[0] = i;
    for (let j = 1; j <= b.length; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      current[j] = Math.min(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost);
    }
    [previous, current] = [current, previous];
  }
  return previous[b.length];
}

/** Where a model declares its validation rules. */
const VALIDATION_SOURCE = "http://www.humanfactor.com/vernacular/validation";

/** The text for a key in the first of these that has it. */
function textIn(translations: readonly Map<string, string>[], key: string): string | undefined {
  return translations.find((each) => each.has(key))?.get(key);
}

/** Checks model files against a package and combines them, collecting every mistake before giving up. */
class FileChecker {
  readonly #ePackage: EPackage;
  readonly #base: string;
  readonly #version: string | null;
  readonly #problems: FileProblem[] = [];
  readonly #warnings: FileProblem[] = [];
  readonly #settings: ((result: FileSettings) => void)[] = [];
  #file: string | null = null;
  #translations: Map<string, string>[] = [];
  readonly #allTranslations: Map<string, string>[] = [];
  /** The last model that was read from a file, until the model's own keys are checked. */
  #last: EObject | null = null;
  #at: EObject | null = null;
  #atFeature: string | null = null;

  constructor(ePackage: EPackage) {
    this.#ePackage = ePackage;
    this.#base = packageBase(ePackage);
    this.#version = modelVersion(ePackage);
  }

  add({ model, uri, translations = [] }: VernacularFileModel): void {
    this.#file = uri;
    this.#translations = translations.map(parseProperties);
    this.#allTranslations.unshift(...this.#translations); // a later file wins
    if (uri !== null) {
      this.#last = model;
    }
    const packageURI = str(model, "packageURI");
    if (packageURI !== this.#base) {
      this.#error(model, "packageURI", `describes package ${quote(packageURI)}, not ${quote(this.#base)}`);
      return;
    }
    this.#checkVersion(model);
    this.#classEntries(model, "language", (entry, eClass) => this.#addLanguage(entry, eClass));
    this.#classEntries(model, "icons", (entry, eClass) => this.#addIcons(entry, eClass));
    this.#classEntries(model, "navigation", (entry, eClass) => this.#addNavigation(entry, eClass));
    this.#classEntries(model, "forms", (entry, eClass) => this.#addForms(entry, eClass));
    this.#classEntries(model, "tables", (entry, eClass) => this.#addTables(entry, eClass));
    this.#classEntries(model, "diagrams", (entry, eClass) => {
      const diagrams = list(entry, "diagrams");
      if (diagrams.length > 0) {
        this.#checkDiagrams(diagrams, eClass);
      }
    });
    this.#classEntries(model, "actions", (entry, eClass) => {
      const actions = list(entry, "actions");
      if (actions.length > 0) {
        this.#checkActions(actions, eClass);
      }
    });
    this.#classEntries(model, "privacy", (entry, eClass) => {
      // Naming a feature here is enough to make it private.
      this.#featureEntries(entry, "privacy", eClass, (featureEntry, feature) =>
        this.#setting((result) => result.privates.set(feature, featureEntry.eGet("private") !== false)));
    });
    const enumNames = new Set<string>();
    for (const entry of list(model, "enums")) {
      const name = str(entry, "name");
      const classifier = name === null ? null : this.#ePackage.getEClassifier(name);
      if (!(classifier instanceof EEnum)) {
        const enums = (items(this.#ePackage.eClassifiers) as ENamedElement[]).filter((each) => each instanceof EEnum);
        this.#error(entry, "name", `there is no enumeration ${quote(name)} in ${this.#ePackage.name}${suggestion(name, enums)}`);
      } else if (enumNames.has(name!)) {
        this.#error(entry, "name", `enumeration ${name} has two entries`);
      } else {
        enumNames.add(name!);
        this.#addEnum(entry, classifier);
      }
    }
    const preferenceNames = new Set<string>();
    for (const entry of list(model, "preferences")) {
      this.#addPreference(entry, preferenceNames);
    }
  }

  result(): FileSettings {
    if (this.#problems.length > 0) {
      throw new VernacularFileError(this.problems());
    }
    return this.validResult();
  }

  /** What is right, with everything found wrong listed. */
  validResult(): FileSettings {
    const result = new FileSettings(this.#ePackage, this.problems());
    result.translations.push(...this.#allTranslations);
    this.#settings.forEach((put) => put(result));
    return result;
  }

  /** Keeps the sound entries of a list, unless none are. */
  #sound<T>(entries: T[], put: (result: FileSettings, sound: T[]) => void): void {
    if (entries.length > 0) {
      this.#setting((result) => put(result, entries));
    }
  }

  #setting(put: (result: FileSettings) => void): void {
    this.#settings.push(put);
  }

  /** Reports a mistake in a setting, about one of its features unless that is null. */
  #error(about: EObject, feature: string | null, message: string): void {
    this.#problems.push(this.#problem("error", about, feature, message));
  }

  #warning(about: EObject, feature: string | null, message: string): void {
    this.#warnings.push(this.#problem("warning", about, feature, message));
  }

  #problem(severity: FileProblem["severity"], object: EObject, feature: string | null, message: string): FileProblem {
    const named = feature === null ? null : object.eClass().getEStructuralFeature(feature);
    return { uri: this.#file, severity, message, object, feature: named ?? null };
  }

  /** Everything wrong, the errors first. */
  problems(): FileProblem[] {
    this.#checkMessages();
    return [...this.#problems, ...this.#warnings];
  }

  #classes(): EClass[] {
    return (items(this.#ePackage.eClassifiers) as unknown[]).filter((each): each is EClass => each instanceof EClass);
  }

  #checkVersion(model: EObject): void {
    const fileVersion = str(model, "modelVersion");
    if (this.#version === null || fileVersion === null || fileVersion.trim() === "") {
      return;
    }
    const order = compareVersions(fileVersion.trim(), this.#version);
    if (order < 0) {
      this.#warning(
        model,
        "modelVersion",
        `was checked against model version ${fileVersion.trim()}, but the model is at ${this.#version}; update it with ` +
          "ModelEvolution.updateFile, which renames what the model renamed",
      );
    } else if (order > 0) {
      this.#error(model, "modelVersion", `is for model version ${fileVersion.trim()}, newer than the model's ${this.#version}`);
    }
  }

  /** A name or description as shown: the text itself, or for `%key` the key's translation; a missing one is reported. */
  #text(about: EObject, feature: string, what: string, value: string | null): string | null {
    let text = blankToNull(value);
    if (text === null) {
      return null;
    }
    text = text.trim();
    if (!text.startsWith("%")) {
      return text;
    }
    const key = text.slice(1).trim();
    const fileName = this.#propertiesFile();
    if (key === "") {
      this.#error(about, feature, `${what}: '%' names no key`);
      return null;
    }
    if (this.#translations.length === 0) {
      this.#error(about, feature, `${what} uses ${text}, but there is no ${fileName} beside the file`);
      return null;
    }
    for (const properties of this.#translations) {
      const translated = properties.get(key);
      if (translated !== undefined) {
        return translated;
      }
    }
    this.#error(about, feature, `${what}: ${fileName} has no key ${quote(key)}`);
    return null;
  }

  /**
   * A label template: the text itself, or for `%key` the key's translation, since the words around the places and their
   * order differ between languages. A percent sign before a place, as in `%{done}`, makes no key.
   */
  #template(about: EObject, feature: string, what: string, value: string | null): string | null {
    const template = blankToNull(value);
    return isTextKey(template) && !template.includes("{") ? this.#text(about, feature, what, template) : template;
  }

  /** The name of the properties file translations are looked up in, for messages. */
  #propertiesFile(): string {
    return this.#file === null
      ? "a properties file"
      : `${this.#file.slice(this.#file.lastIndexOf("/") + 1).replace(/\.[^.]*$/, "")}.properties`;
  }

  /**
   * Warns of each message of the package's validation rules that is a key with no usable text beside any of the files. It
   * is no error, since the mistake may be in the package, and a rule without a text uses its default.
   */
  #checkMessages(): void {
    const model = this.#last;
    if (model === null) {
      return;
    }
    this.#last = null;
    for (const eClass of this.#classes()) {
      this.#checkMessagesOf(model, eClass, eClass.name ?? "");
      for (const feature of eClass.eStructuralFeatures) {
        this.#checkMessagesOf(model, feature, `${eClass.name}.${feature.name}`);
      }
    }
  }

  #checkMessagesOf(model: EObject, element: ENamedElement, where: string): void {
    const annotation = element.getEAnnotation(VALIDATION_SOURCE);
    if (annotation === null) {
      return;
    }
    for (const detail of items(annotation.eGet("details")) as EObject[]) {
      const name = String(detail.eGet("key"));
      const value = detail.eGet("value");
      if (!(name === "message" || name.endsWith(".message")) || typeof value !== "string" || !isTextKey(value)) {
        continue;
      }
      const what = `${where}${name === "message" ? "" : `.${name.slice(0, name.lastIndexOf("."))}`}'s message`;
      const key = textKeyOf(value);
      const text = textIn(this.#allTranslations, key);
      if (this.#allTranslations.length === 0) {
        this.#warning(model, null, `${what} uses %${key}, but there is no ${this.#propertiesFile()} beside the file`);
      } else if (text === undefined) {
        this.#warning(model, null, `${what}: ${this.#propertiesFile()} has no key ${quote(key)}`);
      } else if (!isMessage(text)) {
        this.#warning(model, null,
          `${what}: %${key} ${quote(text)} has a '{' that no number follows; its arguments are {0} and so on`);
      }
    }
  }

  #names(element: ENamedElement, what: string, entry: EObject): void {
    const name = this.#text(entry, "displayName", `${what}'s name`, str(entry, "displayName"));
    if (name !== null) {
      this.#setting((result) => result.names.set(element, name));
    }
    const help = this.#text(entry, "description", `${what}'s description`, str(entry, "description"));
    if (help !== null) {
      this.#setting((result) => result.descriptions.set(element, help));
    }
  }

  /** An image path resolved against the file; the browser can't check it is there. */
  #image(about: EObject, feature: string, where: string, path: string): string | null {
    try {
      return this.#file === null ? new URL(path.trim()).href : new URL(path.trim(), this.#file).href;
    } catch {
      // A relative path against a file URI with no scheme the URL parser knows: kept as it is.
      if (!/^[a-z][a-z0-9+.-]*:/i.test(path.trim())) {
        const base = this.#file === null ? "" : this.#file.slice(0, this.#file.lastIndexOf("/") + 1);
        return base + path.trim();
      }
      this.#error(about, feature, `${where}: ${quote(path)} is not a path or URI`);
      return null;
    }
  }

  #addEnum(entry: EObject, eEnum: EEnum): void {
    const literalNames = new Set<string>();
    for (const literalEntry of list(entry, "literals")) {
      const name = str(literalEntry, "name");
      const literal = name === null ? null : eEnum.getEEnumLiteral(name);
      if (literal === null) {
        this.#error(literalEntry, "name", `${eEnum.name} has no value ${quote(name)}${suggestion(name, items(eEnum.eLiterals) as EEnumLiteral[])}`);
      } else if (literalNames.has(name!)) {
        this.#error(literalEntry, "name", `${eEnum.name}.${name} has two entries`);
      } else {
        literalNames.add(name!);
        this.#names(literal, `${eEnum.name}.${name}`, literalEntry);
      }
    }
  }

  #addPreference(entry: EObject, names: Set<string>): void {
    const name = str(entry, "name");
    if (!isPreferenceName(name)) {
      this.#error(entry, "name", `preference ${quote(name)}: a preference's name must be an identifier`);
      return;
    }
    if (names.has(name)) {
      this.#error(entry, "name", `preference ${name} has two entries`);
      return;
    }
    names.add(name);
    const kind = (entry.eGet("type") as EEnumLiteral | null)?.name as PreferenceKind | undefined;
    try {
      const declared = preference(
        name,
        kind ?? "boolean",
        blankToNull(str(entry, "defaultValue")),
        this.#text(entry, "label", `preference ${name} label`, str(entry, "label")),
        blankToNull(str(entry, "category")),
        items(entry.eGet("choices")) as string[],
      );
      this.#setting((result) => result.preferences.push(declared));
    } catch (e) {
      this.#error(entry, null, (e as Error).message);
    }
  }

  /** Checks each entry of a context against the class it names; a class has at most one entry in a context. */
  #classEntries(model: EObject, context: string, add: (entry: EObject, eClass: EClass) => void): void {
    const names = new Set<string>();
    for (const entry of list(model, context)) {
      const name = str(entry, "name");
      const classifier = name === null ? null : this.#ePackage.getEClassifier(name);
      if (!(classifier instanceof EClass)) {
        this.#error(entry, "name", `there is no class ${quote(name)} in ${this.#ePackage.name}${suggestion(name, this.#classes())}`);
      } else if (names.has(name!)) {
        this.#error(entry, "name", `class ${name} has two ${context} entries`);
      } else {
        names.add(name!);
        add(entry, classifier);
      }
    }
  }

  /** Checks each feature entry of a class's entry in a context against the feature it names. */
  #featureEntries(
    classEntry: EObject,
    context: string,
    eClass: EClass,
    add: (entry: EObject, feature: EStructuralFeature) => void,
  ): void {
    const names = new Set<string>();
    for (const entry of list(classEntry, "features")) {
      const name = str(entry, "name");
      const feature = name === null ? null : eClass.getEStructuralFeature(name);
      if (feature === null) {
        this.#error(entry, "name", `${eClass.name} has no feature ${quote(name)}${suggestion(name, eClass.eAllStructuralFeatures)}`);
      } else if (feature.eContainingClass !== eClass) {
        const owner = feature.eContainingClass?.name;
        this.#error(entry, "name", `${eClass.name}.${name} is declared by ${owner}: set it in ${owner}'s entry`);
      } else if (names.has(name!)) {
        this.#error(entry, "name", `${eClass.name}.${name} has two ${context} entries`);
      } else {
        names.add(name!);
        add(entry, feature);
      }
    }
  }

  #addLanguage(entry: EObject, eClass: EClass): void {
    const className = eClass.name!;
    this.#names(eClass, className, entry);
    const plural = this.#text(entry, "pluralName", `${className}'s plural name`, str(entry, "pluralName"));
    if (plural !== null) {
      this.#setting((result) => result.plurals.set(eClass, plural));
    }
    for (const [key, what, map] of [
      ["label", "label", "labels"],
      ["tooltip", "tooltip", "tooltips"],
    ] as const) {
      const template = this.#template(entry, key, `${className}'s ${what}`, str(entry, key));
      if (template !== null) {
        try {
          LabelTemplate.compile(template, eClass);
          this.#setting((result) => result[map].set(eClass, template));
        } catch (e) {
          this.#error(entry, key, `${className}'s ${what}: ${(e as Error).message}`);
        }
      }
    }
    this.#featureEntries(entry, "language", eClass, (featureEntry, feature) =>
      this.#names(feature, `${className}.${feature.name}`, featureEntry)
    );
  }

  #addIcons(entry: EObject, eClass: EClass): void {
    const image = blankToNull(str(entry, "image"));
    if (image !== null) {
      const url = this.#image(entry, "image", `${eClass.name}'s image`, image);
      if (url !== null) {
        this.#setting((result) => result.images.set(eClass, url));
      }
    }
    const decorators = list(entry, "decorators");
    if (decorators.length > 0) {
      this.#checkDecorators(decorators, eClass, eClass.name!, (result, sound) => result.decorators.set(eClass, sound));
    }
    this.#featureEntries(entry, "icons", eClass, (featureEntry, feature) => this.#addFeatureIcons(featureEntry, feature));
  }

  #addFeatureIcons(entry: EObject, feature: EStructuralFeature): void {
    const name = `${feature.eContainingClass!.name}.${feature.name}`;
    if (!(feature instanceof EReference) || !feature.containment || !feature.many) {
      this.#error(entry, "name", `${name}: only many-valued containment references have groups and partitions to give an icon`);
      return;
    }
    const group = this.#optionalImage(entry, "image", `${name}'s group image`);
    if (group !== null) {
      this.#setting((result) => result.groupImages.set(feature, group));
    }
    const partition = this.#optionalImage(entry, "partitionImage", `${name}'s partition image`);
    if (partition !== null) {
      this.#setting((result) => result.partitionImages.set(feature, partition));
    }
    const decorators = list(entry, "decorators");
    if (decorators.length > 0) {
      this.#checkDecorators(decorators, feature.eContainingClass!, `${name}'s group`,
        (result, sound) => result.groupDecorators.set(feature, sound));
    }
  }

  /** Resolves an entry's image as #image does, or null if it has none. */
  #optionalImage(entry: EObject, feature: string, where: string): string | null {
    const path = blankToNull(str(entry, feature));
    return path === null ? null : this.#image(entry, feature, where, path);
  }

  #addNavigation(entry: EObject, eClass: EClass): void {
    const className = eClass.name!;
    const hidden = entry.eGet("hidden");
    if (typeof hidden === "boolean") {
      this.#setting((result) => result.hidden.set(eClass, hidden));
    }
    const filters = list(entry, "filters");
    if (filters.length > 0) {
      const checked: TreeFilter[] = [];
      for (const filter of filters) {
        const where = `${className}'s filter ${quote(str(filter, "name"))}`;
        const name = this.#text(filter, "name", `${where}'s name`, str(filter, "name"));
        if (name === null) {
          this.#error(filter, "name", `${className}'s filter has no name`);
          continue;
        }
        try {
          checked.push(TreeFilter.when(name, eClass, str(filter, "condition") ?? "", filter.eGet("on") === true));
        } catch (e) {
          this.#error(filter, "condition", `${where}: ${(e as Error).message}`);
        }
      }
      this.#sound(checked, (result, sound) => result.filters.set(eClass, sound));
    }
    const groupReferences = entry.eGet("groupReferences");
    if (typeof groupReferences === "boolean") {
      this.#setting((result) => result.groupReferences.set(eClass, groupReferences));
    }
    const hideEmptyGroups = entry.eGet("hideEmptyGroups");
    if (typeof hideEmptyGroups === "boolean") {
      this.#setting((result) => result.hideEmptyGroups.set(eClass, hideEmptyGroups));
    }
    const showRoot = entry.eGet("showRoot");
    if (typeof showRoot === "boolean") {
      this.#setting((result) => result.showRoots.set(eClass, showRoot));
    }
    const tabs = list(entry, "tabs");
    if (tabs.length > 0) {
      this.#checkNavigator(tabs, eClass);
    }
    this.#featureEntries(entry, "navigation", eClass, (featureEntry, feature) => this.#addArrangement(featureEntry, feature));
  }

  #addForms(entry: EObject, eClass: EClass): void {
    for (const [key, kind, map] of [
      ["wizard", "wizard", "wizards"],
      ["form", "form", "forms"],
    ] as const) {
      const pages = list(entry, key);
      if (pages.length > 0) {
        this.#checkPages(pages, eClass, kind, (result, checked) => result[map].set(eClass, checked));
      }
    }
    this.#featureEntries(entry, "forms", eClass, (featureEntry, feature) => this.#addEditing(featureEntry, feature));
  }

  #addTables(entry: EObject, eClass: EClass): void {
    const columns = list(entry, "columns");
    if (columns.length > 0) {
      this.#checkColumns(columns, eClass, [eClass], "columns", (result, checked) => result.columns.set(eClass, checked));
    }
    const treeColumns = list(entry, "treeColumns");
    if (treeColumns.length > 0) {
      this.#checkColumns(treeColumns, eClass, descendants(eClass), "tree columns", (result, checked) =>
        result.treeColumns.set(eClass, checked)
      );
    }
  }

  #checkActions(actions: EObject[], eClass: EClass): void {
    const className = eClass.name!;
    const checked: SetValuesAction[] = [];
    for (const action of actions) {
      const where = `${className}'s action ${quote(str(action, "label"))}`;
      const actionLabel = this.#text(action, "label", `${where}'s label`, str(action, "label"));
      if (actionLabel === null) {
        this.#error(action, "label", `${className}'s action has no label`);
        continue;
      }
      try {
        checked.push({
          ...setValues(eClass, str(action, "id"), actionLabel, str(action, "values"), str(action, "condition")),
          image: this.#optionalImage(action, "image", `${where}'s image`),
        });
      } catch (e) {
        this.#error(action, null, `${where}: ${(e as Error).message}`);
      }
    }
    this.#sound(checked, (result, sound) => result.actions.set(eClass, sound));
  }

  #checkDiagrams(entries: EObject[], eClass: EClass): void {
    const checked: DiagramDefinition[] = [];
    const names = new Set<string>();
    for (const entry of entries) {
      const where = `${eClass.name}'s diagram ${quote(str(entry, "name"))}`;
      const name = this.#text(entry, "name", `${where}'s name`, str(entry, "name"));
      if (name === null) {
        if (blankToNull(str(entry, "name")) === null) {
          this.#error(entry, "name", `${eClass.name}'s diagram has no name`);
        }
        continue;
      }
      if (names.has(name)) {
        this.#error(entry, "name", `${where} is declared twice`);
        continue;
      }
      names.add(name);
      this.#reading(entry, null);
      try {
        const builder: DiagramBuilder = DiagramDefinition.on(eClass, name)
          .layout(Diagrams.layout(literal(entry, "layout") ?? "tree"));
        for (const node of list(entry, "nodes")) {
          this.#reading(node, "path");
          builder.node(str(node, "path") ?? "", (configure) => this.#node(configure, node));
        }
        for (const edge of list(entry, "edges")) {
          this.#reading(edge, "source");
          const source = this.#diagramClass(str(edge, "source"));
          this.#reading(edge, "reference");
          builder.edge(source, str(edge, "reference") ?? "", (configure) => this.#edge(configure, edge));
        }
        this.#reading(entry, null);
        checked.push(builder.build());
      } catch (e) {
        this.#error(this.#at!, this.#atFeature, `${where}: ${(e as Error).message}`);
      }
    }
    this.#sound(checked, (result, sound) => result.diagrams.set(eClass, sound));
  }

  /** Notes the setting being read into a diagram, which a mistake thrown there is about. */
  #reading(object: EObject, feature: string | null): void {
    this.#at = object;
    this.#atFeature = feature;
  }

  #node(node: NodeBuilder, entry: EObject): void {
    if (blankToNull(str(entry, "type")) !== null) {
      this.#reading(entry, "type");
      node.type(this.#diagramClass(str(entry, "type")));
    }
    const tool = entry.eGet("tool");
    if (typeof tool === "boolean") {
      node.tool(tool);
    }
    node.toolLabel(this.#text(entry, "toolLabel", `the name of the tool for ${quote(str(entry, "path"))}`, str(entry, "toolLabel")));
    node.toolImage(this.#optionalImage(entry, "toolImage", `the image of the tool for ${quote(str(entry, "path"))}`));
    this.#reading(entry, null);
    node.style(Style.of({
      shape: oneOf(NODE_SHAPES, literal(entry, "shape")) ?? "rectangle",
      width: number(entry, "width"),
      height: number(entry, "height"),
      foreground: str(entry, "foreground"),
      background: str(entry, "background"),
      darkForeground: str(entry, "darkForeground"),
      darkBackground: str(entry, "darkBackground"),
    }));
    for (const style of list(entry, "styles")) {
      this.#reading(style, null);
      const look = styleOf(style);
      this.#reading(style, "condition");
      node.when(styleCondition(style), look);
    }
    for (const nested of list(entry, "nodes")) {
      this.#reading(nested, "path");
      node.node(str(nested, "path") ?? "", (configure) => this.#node(configure, nested));
    }
  }

  #edge(edge: EdgeBuilder, entry: EObject): void {
    const tool = entry.eGet("tool");
    if (typeof tool === "boolean") {
      edge.tool(tool);
    }
    edge.toolLabel(this.#text(entry, "toolLabel", `the name of the tool for ${quote(str(entry, "reference"))}`, str(entry, "toolLabel")));
    edge.toolImage(this.#optionalImage(entry, "toolImage", `the image of the tool for ${quote(str(entry, "reference"))}`));
    this.#reading(entry, null);
    edge.style(Style.of({
      lineStyle: oneOf(LINE_STYLES, literal(entry, "lineStyle")) ?? "solid",
      lineWidth: number(entry, "lineWidth"),
      arrow: oneOf(ARROWS, literal(entry, "arrow")) ?? "open",
      foreground: str(entry, "foreground"),
      darkForeground: str(entry, "darkForeground"),
    }));
    for (const style of list(entry, "styles")) {
      this.#reading(style, null);
      const look = styleOf(style);
      this.#reading(style, "condition");
      edge.when(styleCondition(style), look);
    }
  }

  /** A class a diagram names, in the described package or another of its model. */
  #diagramClass(name: string | null): EClass {
    if (name === null || name.trim() === "") {
      throw new Error("an edge names no class");
    }
    const eClass = findClass(this.#ePackage, name.trim());
    if (eClass === null) {
      throw new Error(`${this.#ePackage.name} has no class ${quote(name.trim())}${suggestion(name.trim(), modelClasses(this.#ePackage))}`);
    }
    return eClass;
  }

  #checkDecorators(entries: EObject[], eClass: EClass, about: string,
    set: (result: FileSettings, sound: Decorator[]) => void): void {
    const checked: Decorator[] = [];
    for (const entry of entries) {
      const conditionText = str(entry, "condition");
      const where = `${about}'s decorator ${quote(conditionText)}`;
      let condition: Condition | null = null;
      try {
        condition = Condition.parse(eClass, conditionText ?? "");
      } catch (e) {
        this.#error(entry, "condition", `${where}: ${(e as Error).message}`);
      }
      let image: string | null = null;
      const path = blankToNull(str(entry, "image"));
      if (path === null) {
        this.#error(entry, "image", `${where} has no image`);
      } else {
        image = this.#image(entry, "image", `${where}'s image`, path);
      }
      if (condition === null || image === null) {
        continue;
      }
      const corner = parseCorner((entry.eGet("corner") as EEnumLiteral | null)?.name ?? "topRight");
      checked.push(Decorator.when(condition, image, corner, Number(entry.eGet("priority") ?? 0)));
    }
    this.#sound(checked, set);
  }

  #checkNavigator(tabs: EObject[], eClass: EClass): void {
    const checked: NavigatorTabSettings[] = [];
    tabs.forEach((tab, i) => {
      const names = items(tab.eGet("references")) as string[];
      if (names.length === 0) {
        this.#error(tab, "references", `${eClass.name}'s navigator tab ${i + 1} shows no references`);
      }
      const title = this.#text(tab, "title", `${eClass.name}'s navigator tab ${i + 1}'s title`, str(tab, "title"));
      const references: EReference[] = [];
      for (const name of names) {
        const feature = eClass.getEStructuralFeature(name);
        if (!(feature instanceof EReference) || !feature.containment) {
          this.#error(
            tab,
            "references",
            `${eClass.name}'s navigator: ${quote(name)} is not a containment reference${suggestion(name, eClass.eAllContainments)}`,
          );
        } else {
          references.push(feature);
        }
      }
      if (references.length > 0) {
        checked.push({ title, references });
      }
    });
    this.#sound(checked, (result, sound) => result.navigators.set(eClass, sound));
  }

  #checkColumns(
    columns: EObject[],
    eClass: EClass,
    rowClasses: EClass[],
    what: string,
    put: (result: FileSettings, checked: ColumnSettings[]) => void,
  ): void {
    const checked: ColumnSettings[] = [];
    for (const column of columns) {
      const width = number(column, "width") ?? 0;
      if (width < 0) {
        this.#error(column, "width", `${eClass.name}'s ${what}: a width can't be negative: ${width}`);
      }
      const look = { width: Math.max(0, width), alignment: oneOf(COLUMN_ALIGNMENTS, literal(column, "alignment")) ?? "auto" };
      if (column.eClass().name === "LabelColumn") {
        checked.push({ kind: "label", ...look });
        continue;
      }
      const name = str(column, "feature");
      if (name !== null && isPath(name)) {
        const problem = pathProblem(rowClasses, name);
        if (problem !== null) {
          this.#error(column, "feature", `${eClass.name}'s ${what}: in '${name}', ${problem}`);
        } else {
          checked.push({ kind: "feature", feature: name, ...look });
        }
        continue;
      }
      if (name === null || rowClasses.every((each) => each.getEStructuralFeature(name) === null)) {
        const candidates = rowClasses.flatMap((each) => each.eAllStructuralFeatures);
        const owner = rowClasses.length === 1 && rowClasses[0] === eClass
          ? `${eClass.name} has no feature `
          : `nothing below ${eClass.name} has a feature `;
        this.#error(column, "feature", `${eClass.name}'s ${what}: ${owner}${quote(name)}${suggestion(name, candidates)}`);
      } else {
        checked.push({ kind: "feature", feature: name, ...look });
      }
    }
    this.#sound(checked, put);
  }

  #checkPages(
    pages: EObject[],
    eClass: EClass,
    kind: string,
    keep: (result: FileSettings, checked: PageSettings[]) => void,
  ): void {
    const checked: PageSettings[] = pages.map((page, i) => {
      const where = `${eClass.name}'s ${kind} page ${i + 1}`;
      const features = items(page.eGet("features")) as string[];
      const sections = list(page, "sections");
      if (features.length === 0 && sections.length === 0) {
        this.#error(page, "features", `${where} has no features or sections`);
      }
      return {
        title: this.#text(page, "title", `${where}'s title`, str(page, "title")),
        features: features.filter((name) => this.#pageFeature(page, "features", eClass, name, kind)),
        condition: this.#pageCondition(page, "condition", where, eClass, str(page, "condition")),
        sections: sections.map((section, j): SectionSettings => {
          const inSection = `${where}'s section ${j + 1}`;
          const fields = list(section, "fields");
          const columns = Number(section.eGet("columns") ?? 1);
          if (fields.length === 0) {
            this.#error(section, "fields", `${inSection} has no fields`);
          }
          if (columns < 1) {
            this.#error(section, "columns", `${inSection} needs at least one column`);
          }
          return {
            title: this.#text(section, "title", `${inSection}'s title`, str(section, "title")),
            columns: Math.max(1, columns),
            condition: this.#pageCondition(section, "condition", inSection, eClass, str(section, "condition")),
            fields: fields.flatMap((field) => this.#pageField(field, inSection, eClass, kind) ?? []),
          };
        }).filter((section) => section.fields.length > 0),
      };
    }).filter((page) => page.features.length > 0 || page.sections.length > 0);
    this.#sound(checked, keep);
  }

  /** A section's field without what is wrong about it, or null if there is nothing for it to show. */
  #pageField(field: EObject, inSection: string, eClass: EClass, kind: string): FieldSettings | null {
    const name = blankToNull(str(field, "feature"))?.trim() ?? null;
    if (name === null) {
      this.#error(field, "feature", `${inSection} has a field with no feature`);
      return null;
    }
    let ok = true;
    if (eClass.getEStructuralFeature(name) === null && isPath(name)) {
      try {
        ModelPath.parse(eClass, name);
      } catch (e) {
        this.#error(field, "feature", `${eClass.name}'s ${kind}: ${(e as Error).message}`);
        ok = false;
      }
    } else {
      ok = this.#pageFeature(field, "feature", eClass, name, kind);
    }
    const inField = `${inSection}'s field ${quote(name)}`;
    const condition = this.#pageCondition(field, "condition", inField, eClass, str(field, "condition"));
    const enabledWhen = this.#pageCondition(field, "enabledWhen", `${inField}'s enabledWhen`, eClass, str(field, "enabledWhen"));
    const widget = blankToNull(str(field, "widget"));
    const settings: FieldSettings = {
      feature: name,
      widget: this.#editorName(field, "widget", `${inField}'s widget`, widget) ? widget?.trim() ?? null : null,
      label: this.#text(field, "label", `${inField}'s label`, str(field, "label")),
      help: this.#text(field, "help", `${inField}'s help`, str(field, "help")),
      condition,
      enabledWhen,
    };
    return ok ? settings : null;
  }

  /** Checks a feature named on a wizard or form page; reports it and returns false if it can't be filled in. */
  #pageFeature(about: EObject, setting: string, eClass: EClass, name: string, kind: string): boolean {
    const feature = eClass.getEStructuralFeature(name);
    if (feature === null) {
      this.#error(about, setting, `${eClass.name}'s ${kind}: no feature named ${quote(name)}${suggestion(name, eClass.eAllStructuralFeatures)}`);
      return false;
    }
    if (kind === "form" ? !shownOnForms(feature) : !fillsInPage(feature)) {
      this.#error(about, setting, kind === "form"
        ? `${eClass.name}'s form: ${quote(name)} cannot be shown on a form: ${whyNotOnForms(feature)}`
        : `${eClass.name}'s ${kind}: ${quote(name)} cannot be filled in: only changeable, single-valued attributes and references can`);
      return false;
    }
    return true;
  }

  /** A page's, section's or field's condition, or null if it has none or it is wrong. */
  #pageCondition(
    about: EObject,
    feature: string,
    where: string,
    eClass: EClass,
    condition: string | null,
  ): string | null {
    if (blankToNull(condition) === null) {
      return null;
    }
    try {
      Condition.parse(eClass, condition!);
      return condition;
    } catch (e) {
      this.#error(about, feature, `${where}'s condition ${quote(condition)}: ${(e as Error).message}`);
      return null;
    }
  }

  /** Checks a value editor's name: a `file:` name must list file name patterns. Others are looked up when used. */
  #editorName(about: EObject, feature: string, where: string, name: string | null): boolean {
    if (name === null) {
      return true;
    }
    try {
      filePatterns(name);
      return true;
    } catch (e) {
      this.#error(about, feature, `${where}: ${(e as Error).message}`);
      return false;
    }
  }

  /** How a reference's values are arranged in the navigator. */
  #addArrangement(entry: EObject, feature: EStructuralFeature): void {
    const name = `${feature.eContainingClass!.name}.${feature.name}`;
    const groupable = feature instanceof EReference && feature.containment && feature.many;
    const grouping = entry.eGet("grouping") as EObject | null;
    const partitioning = entry.eGet("partitioning") as EObject | null;
    if (grouping !== null || partitioning !== null) {
      if (!groupable) {
        this.#error(entry, grouping !== null ? "grouping" : "partitioning", `${name}: only many-valued containment references can be grouped or partitioned`);
      } else {
        if (grouping !== null) {
          let label = this.#template(grouping, "label", `${name}'s group label`, str(grouping, "label"));
          try {
            groupTemplate(label, feature.eContainingClass!);
          } catch (e) {
            this.#error(grouping, "label", `${name}'s group label: ${(e as Error).message}`);
            label = null;
          }
          const checked = { grouped: grouping.eGet("grouped") === true, label };
          this.#setting((result) => result.groupings.set(feature, checked));
        }
        if (partitioning !== null) {
          const kind = partitioning.eClass().name;
          if (kind === "FixedSizePartitions") {
            const size = Number(partitioning.eGet("size") ?? 0);
            if (size < 1) {
              this.#error(partitioning, "size", `${name}: partitions must hold at least 1 value, not ${size}`);
            } else {
              this.#setting((result) => result.partitionings.set(feature, { kind: "fixed", size }));
            }
          } else if (kind === "ClassifiedPartitions") {
            const classifier = blankToNull(str(partitioning, "classifier"));
            if (classifier === null) {
              this.#error(partitioning, "classifier", `${name}: partitioning by classifier names no classifier`);
            } else {
              this.#setting((result) => result.partitionings.set(feature, { kind: "classified", classifier: classifier.trim() }));
            }
          } else {
            this.#setting((result) => result.partitionings.set(feature, { kind: "none" }));
          }
        }
      }
    }
    const order = blankToNull(str(entry, "order"));
    if (order !== null) {
      const where = `${name}'s order`;
      if (!(feature instanceof EReference) || !feature.many || feature.eReferenceType === null) {
        this.#error(entry, "order", `${where}: only a many-valued reference's values can be ordered`);
      } else {
        try {
          TreeOrder.parse(feature.eReferenceType, order);
          this.#setting((result) => result.orders.set(feature, order.trim()));
        } catch (e) {
          this.#error(entry, "order", `${where}: ${(e as Error).message}`);
        }
      }
    }
  }

  /** How a feature is edited. */
  #addEditing(entry: EObject, feature: EStructuralFeature): void {
    const name = `${feature.eContainingClass!.name}.${feature.name}`;
    const editor = blankToNull(str(entry, "editor"));
    if (editor !== null && this.#editorName(entry, "editor", `${name}'s editor`, editor)) {
      this.#setting((result) => result.editors.set(feature, editor.trim()));
    }
    const readOnlyWhen = blankToNull(str(entry, "readOnlyWhen"));
    if (readOnlyWhen !== null) {
      try {
        Condition.parse(feature.eContainingClass!, readOnlyWhen);
        this.#setting((result) => result.readOnlyWhen.set(feature, readOnlyWhen.trim()));
      } catch (e) {
        this.#error(entry, "readOnlyWhen", `${name}'s readOnlyWhen: ${(e as Error).message}`);
      }
    }
  }
}

/** Why a column's path applies to none of the row classes, or null if it applies to one and ends with a feature. */
function pathProblem(rowClasses: EClass[], text: string): string | null {
  let first: string | null = null;
  for (const rowClass of rowClasses) {
    try {
      const path = ModelPath.parse(rowClass, text);
      return path.last.kind === "feature" && !path.last.repeated ? null : "a column's path must end with a feature";
    } catch (e) {
      first ??= (e as Error).message;
    }
  }
  return first;
}

/**
 * The file name patterns of a `file:` value editor name, such as `file:*.csv;*.txt`, or null for any other name.
 * @throws Error if a `file:` name lists none
 */
export function filePatterns(name: string): string[] | null {
  const stripped = name.trim();
  if (!stripped.startsWith("file:")) {
    return null;
  }
  const patterns = stripped.slice("file:".length).split(";").map((each) => each.trim()).filter((each) => each !== "");
  if (patterns.length === 0) {
    throw new Error(`'${stripped}' lists no file name patterns, as in file:*.csv;*.txt`);
  }
  return patterns;
}

/** Whether a page may name a feature for a new object's wizard. */
export function fillsInPage(feature: EStructuralFeature): boolean {
  return shownOnForms(feature) && feature.changeable && !feature.many;
}

/**
 * Whether a form page may name a feature: not a containment or container. One that can't be changed, such as a computed
 * one, is only shown; a changeable derived one is edited if the behavior has a function to set it. A feature map can be
 * named if all that it keeps is chosen: objects it refers to, or enumeration values.
 */
export function shownOnForms(feature: EStructuralFeature): boolean {
  if (isFeatureMap(feature)) {
    return isChosen(feature.eContainingClass!, feature);
  }
  return !(feature instanceof EReference && (feature.containment || feature.container));
}

/** Which features a form page may name, for one that it may not. */
export function whyNotOnForms(feature: EStructuralFeature): string {
  return isFeatureMap(feature)
    ? "a feature map can only if its lists refer to objects without containing them, or hold enumeration values"
    : "only attributes and non-containment references can";
}
