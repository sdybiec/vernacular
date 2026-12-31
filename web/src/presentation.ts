// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// How a model is shown, as the desktop's Presentation, DisplayNames and PresentationAdapterFactory: names, labels,
// tooltips, icons and decorations, hidden classes and filters, order, groups and partitions, and read-only features.
// What code sets comes first, then the Vernacular model files registered for the package, then the presentation
// annotations; a class without a setting of its own takes its nearest supertype's.
import {
  EAttribute,
  EClass,
  EEnum,
  EEnumLiteral,
  EPackage,
  EReference,
  EStructuralFeature,
  type EModelElement,
  type ENamedElement,
  type EObject,
  type EClassifier,
} from "@emf-sapwood/core";
import { knownValue } from "./known.ts";
import { items, presentationAnnotation } from "./annotations.ts";
import { Condition } from "./condition.ts";
import { dayText, isDay } from "./days.ts";
import { Decorator, type Corner, type Decoration } from "./decorators.ts";
import { FileSettings, vernacularFilesRevision, type PartitioningSettings } from "./file.ts";
import { groupTemplate, isGroupTemplate, LabelTemplate, PASSWORD_MASK, type LabelSegment } from "./label.ts";
import { humanize } from "./preferences.ts";
import { TreeFilter, TreeOrder } from "./tree.ts";
import { modelClasses } from "./packages.ts";
import { perLocale } from "./texts.ts";

/** The registered classifier that splits values by the first letter of their labels. */
export const FIRST_LETTER = "firstLetter";

/** Splits a reference's values into partitions, such as by first letter. */
export interface PartitionClassifier {
  /** The partitions to show, in order; none shows the values as they are. */
  partitions(values: readonly EObject[], label: (object: EObject) => string): unknown[];
  /** The partition a value goes in; a value in none is shown after the partitions. */
  classify(value: EObject, label: (object: EObject) => string): unknown;
  /**
   * The paths from a value that this reads besides its label. A long list is split again only when a label or one of
   * these changes; without them, it is split again each time it is shown.
   */
  readonly paths?: readonly string[];
  /** A partition's text. */
  text?(partition: unknown): string;
}

/** The text of a value with no letter to go by. */
export const OTHER = "#";

/**
 * A classifier by the first letter of each value's label, once there are more than `threshold` values. A letter with an
 * accent goes under the one without, unless the user's language has them as two letters.
 */
export function byFirstLetter(threshold = 0): PartitionClassifier {
  if (threshold < 0) {
    throw new Error(`Threshold must not be negative: ${threshold}`);
  }
  // The letters found so far, and what compares them: another language may file a letter elsewhere.
  const filing = perLocale((locale) => ({ letters: new Map<number, string>(), base: new Intl.Collator(locale, { sensitivity: "base" }) }));
  const filedAs = (character: string) => {
    const letter = character.toUpperCase();
    const plain = String.fromCodePoint(letter.normalize("NFD").codePointAt(0)!);
    return filing().base.compare(letter, plain) === 0 ? plain : letter;
  };
  const initial = (text: string) => {
    const { letters } = filing();
    const first = text.trimStart().codePointAt(0) ?? 0;
    let letter = letters.get(first);
    if (letter === undefined) {
      const character = String.fromCodePoint(first);
      letters.set(first, (letter = /\p{L}/u.test(character) ? filedAs(character) : OTHER));
    }
    return letter;
  };
  return {
    paths: [],
    partitions(values, label) {
      if (values.length <= threshold) {
        return [];
      }
      const letters = new Set<string>();
      let other = false;
      for (const value of values) {
        const letter = initial(label(value));
        if (letter === OTHER) {
          other = true;
        } else {
          letters.add(letter);
        }
      }
      const sorted = [...letters].sort((a, b) => a.localeCompare(b));
      return other ? [...sorted, OTHER] : sorted;
    },
    classify: (value, label) => initial(label(value)),
  };
}

/** How a list is split into partitions. */
export type Partitioning =
  | { readonly kind: "none" }
  | { readonly kind: "fixed"; readonly size: number }
  | { readonly kind: "classified"; readonly id: string; readonly classifier: PartitionClassifier };

export const NO_PARTITIONS: Partitioning = { kind: "none" };

/** How a many-valued containment reference's values are shown under their owner. */
export interface Grouping {
  /** The group node's label, or null for no group node. */
  readonly label: string | null;
  readonly partitioning: Partitioning;
}

/** A label computed in code, with the paths it depends on. */
export interface ComputedText {
  readonly paths?: readonly string[];
  (object: EObject): string | null;
}

/** An image computed in code. */
export interface ComputedImage {
  (object: EObject): string | null;
}

const UNGROUPED = Symbol("ungrouped");
const DEFAULT_LABEL = Symbol("default");

/** A model's presentation. */
export class Presentation {
  readonly #useAnnotations: boolean;
  readonly #names = new Map<ENamedElement, string>();
  readonly #plurals = new Map<EClass, string>();
  readonly #descriptions = new Map<ENamedElement, string>();
  readonly #labels = new Map<EClass, string | ComputedText>();
  readonly #tooltips = new Map<EClass, string | ComputedText>();
  readonly #compiledLabels = new Map<EClass, LabelTemplate | ComputedText | null>();
  readonly #compiledTooltips = new Map<EClass, LabelTemplate | ComputedText | null>();
  #revision = vernacularFilesRevision();
  #changes = 0;
  /** Where the classes of the objects labelled inside other labels are noted, or null. */
  #nested: Set<EClass> | null = null;
  readonly #images = new Map<EClass, string | ComputedImage>();
  readonly #decorators = new Map<EClass, Decorator[]>();
  readonly #orders = new Map<EReference, TreeOrder>();
  readonly #hidden = new Map<EClass, boolean>();
  readonly #readOnly = new Map<EStructuralFeature, Condition>();
  readonly #filters = new Map<EClass, TreeFilter[]>();
  readonly #groupLabels = new Map<EReference, string | typeof UNGROUPED | typeof DEFAULT_LABEL>();
  readonly #partitionings = new Map<EReference, Partitioning>();
  readonly #groupImages = new Map<EReference, string>();
  readonly #groupDecorators = new Map<EReference, Decorator[]>();
  readonly #partitionImages = new Map<EReference, string>();
  readonly #groupingReferences = new Map<EClass, boolean>();
  readonly #hidingEmptyGroups = new Map<EClass, boolean>();
  readonly #classifiers = new Map<string, PartitionClassifier>([[FIRST_LETTER, byFirstLetter(0)]]);
  readonly #rendering = new Set<EObject>();

  /** A presentation that reads the model files and annotations as well as what code sets. */
  static fromAnnotations(): Presentation {
    return new Presentation(true);
  }

  /** A presentation of only what code sets. */
  static empty(): Presentation {
    return new Presentation(false);
  }

  private constructor(useAnnotations: boolean) {
    this.#useAnnotations = useAnnotations;
  }

  // Names.

  /** Sets the name shown for a class, feature or enumeration value; null removes it. */
  name(element: ENamedElement, name: string | null): this {
    this.#changes++;
    put(this.#names, element, name);
    return this;
  }

  plural(eClass: EClass, plural: string | null): this {
    this.#changes++;
    put(this.#plurals, eClass, plural);
    return this;
  }

  description(element: ENamedElement, description: string | null): this {
    this.#changes++;
    put(this.#descriptions, element, description);
    return this;
  }

  /** The name shown for a class, feature, enumeration value or data type. */
  nameOf(element: ENamedElement): string {
    return (
      this.explicitName(element) ??
        (element instanceof EEnumLiteral ? String(element.literal ?? element.name) : humanize(String(element.name)))
    );
  }

  /** A class's plural name: its own, else its singular name. */
  pluralOf(eClass: EClass): string {
    return this.#explicitPlural(eClass) ?? this.nameOf(eClass);
  }

  /** What describes a class, feature or enumeration value, or null. */
  descriptionOf(element: ENamedElement): string | null {
    return this.#descriptions.get(element) ?? this.#file(element, (s) => s.description(element));
  }

  /** The name code or a model file gives an element, or null. */
  explicitName(element: ENamedElement): string | null {
    return this.#names.get(element) ?? this.#file(element, (s) => s.name(element));
  }

  /** An enumeration value's name, given as Sapwood keeps it. */
  enumerator(eEnum: EEnum | null, value: unknown): string | null {
    const literal = value instanceof EEnumLiteral
      ? value
      : eEnum !== null && value !== null && value !== undefined
      ? eEnum.getEEnumLiteral(String((value as { name?: unknown }).name ?? value))
      : null;
    return literal === null ? null : this.nameOf(literal);
  }

  /** A group node's default label: the reference's own name, else the plural given its type, else its name. */
  groupLabel(reference: EReference): string {
    const type = reference.eReferenceType;
    return this.explicitName(reference) ?? (type === null ? null : this.#explicitPlural(type)) ?? this.nameOf(reference);
  }

  #explicitPlural(eClass: EClass): string | null {
    return this.#plurals.get(eClass) ?? this.#file(eClass, (s) => s.plural(eClass));
  }

  // Labels and tooltips.

  /** Sets a class's label: a template such as `{title}[ by {author}]`, or a function. */
  label(eClass: EClass, label: string | ComputedText): this {
    this.#changes++;
    if (typeof label === "string") {
      LabelTemplate.compile(label, eClass);
    }
    this.#labels.set(eClass, label);
    this.#compiledLabels.clear();
    return this;
  }

  tooltip(eClass: EClass, tooltip: string | ComputedText): this {
    this.#changes++;
    if (typeof tooltip === "string") {
      LabelTemplate.compile(tooltip, eClass);
    }
    this.#tooltips.set(eClass, tooltip);
    this.#compiledTooltips.clear();
    return this;
  }

  /** A class's label template or function, its own or its nearest supertype's, or null. */
  labelOf(eClass: EClass): LabelTemplate | ComputedText | null {
    this.#followFiles();
    return cached(this.#compiledLabels, eClass, () => this.#find(eClass, (c) => this.#ownLabel(c)));
  }

  tooltipOf(eClass: EClass): LabelTemplate | ComputedText | null {
    this.#followFiles();
    return cached(this.#compiledTooltips, eClass, () => this.#find(eClass, (c) => this.#ownTooltip(c)));
  }

  /** The paths a class's label depends on, for watching. */
  labelPaths(eClass: EClass): readonly string[] {
    const label = this.labelOf(eClass);
    return label instanceof LabelTemplate ? label.paths.map(String) : (label?.paths ?? []);
  }

  /**
   * The text shown for a value: an object by its label, an enumeration value by its name, a list joined. With its data
   * type, a day (a `java.time.LocalDate`) is written as the user's language writes one.
   */
  text(value: unknown, type: EClassifier | null = null): string | null {
    if (value === null || value === undefined) {
      return null;
    }
    // Before objects: Sapwood's enumeration literals are objects too.
    if (value instanceof EEnumLiteral) {
      return this.nameOf(value);
    }
    if (isEObject(value)) {
      return this.labelText(value);
    }
    if (typeof value === "object" && Symbol.iterator in value && typeof value !== "string") {
      return [...(value as Iterable<unknown>)].map((each) => this.text(each, type) ?? "").join(", ");
    }
    if (value instanceof Date) {
      return isDay(type) ? dayText(value) : value.toISOString();
    }
    return String(value);
  }

  /** @internal How often this has been changed in code, so that what was worked out from it is known to be outdated. */
  get changes(): number {
    return this.#changes;
  }

  /** @internal Works out a label, adding to `nested` the classes of the objects whose own labels are part of it. */
  collectingLabels(nested: Set<EClass>, label: () => string): string {
    this.#nested = nested;
    try {
      return label();
    } finally {
      this.#nested = null;
    }
  }

  /** An object's label as plain text. */
  labelText(object: EObject): string {
    return this.labelSegments(object).map((segment) => segment.text).join("");
  }

  /** An object's label, styled as its template says. */
  labelSegments(object: EObject): LabelSegment[] {
    if (this.#rendering.size > 0) {
      this.#nested?.add(object.eClass());
    }
    const label = this.labelOf(object.eClass());
    if (label !== null && !this.#rendering.has(object)) {
      // A label that reaches itself through references uses the plain text the second time.
      this.#rendering.add(object);
      try {
        if (label instanceof LabelTemplate) {
          return label.renderStyled(object, (value, type) => this.text(value, type), this.#labelFeatures());
        }
        const text = label(object);
        return text === null ? [] : [{ text }];
      } finally {
        this.#rendering.delete(object);
      }
    }
    return [{ text: this.#defaultLabel(object) }];
  }

  /** An object's tooltip, or null. */
  tooltipText(object: EObject): string | null {
    const tooltip = this.tooltipOf(object.eClass());
    if (tooltip === null) {
      return null;
    }
    const text = tooltip instanceof LabelTemplate
      ? tooltip.render(object, (value, type) => this.text(value, type), this.#labelFeatures())
      : tooltip(object);
    return text === null || text.trim() === "" ? null : text;
  }

  /** Whether a feature holds a password: its editor, in a model file or an annotation, is `password`. */
  isPassword(feature: EStructuralFeature): boolean {
    return this.editorName(feature) === "password";
  }

  /** The value editor a model file or annotation names for a feature, or null. */
  editorName(feature: EStructuralFeature): string | null {
    return this.#file(feature, (s) => s.editor(feature)) ?? this.#annotation(feature, "editor")?.trim() ?? null;
  }

  #labelFeatures() {
    return {
      isPassword: (feature: EStructuralFeature) => this.isPassword(feature),
      enumText: (eEnum: EEnum, value: unknown) => this.enumerator(eEnum, value),
    };
  }

  /** EMF's reflective label: the class's name, and the `name` attribute's or first text attribute's value. */
  #defaultLabel(object: EObject): string {
    const eClass = object.eClass();
    const feature = this.defaultLabelFeature(eClass);
    const value = feature === null ? null : knownValue(object, feature);
    const text = value === null || value === undefined || value === ""
      ? ""
      : this.isPassword(feature!) ? PASSWORD_MASK : (this.text(value, feature!.eType) ?? "");
    return text === "" ? this.nameOf(eClass) : `${this.nameOf(eClass)} ${text}`;
  }

  /** @internal The attribute whose value the reflective label shows, or null. */
  defaultLabelFeature(eClass: EClass): EAttribute | null {
    const attributes = eClass.eAllStructuralFeatures.filter(
      (each): each is EAttribute => each instanceof EAttribute && !each.many,
    );
    return attributes.find((each) => each.name?.toLowerCase() === "name") ??
      attributes.find((each) => each.eAttributeType?.name === "EString") ?? null;
  }

  #ownLabel(eClass: EClass): string | ComputedText | null {
    return this.#labels.get(eClass) ?? this.#file(eClass, (s) => s.label(eClass)) ?? this.#annotation(eClass, "label");
  }

  #ownTooltip(eClass: EClass): string | ComputedText | null {
    return this.#tooltips.get(eClass) ?? this.#file(eClass, (s) => s.tooltip(eClass)) ??
      this.#annotation(eClass, "tooltip");
  }

  #find(eClass: EClass, own: (c: EClass) => string | ComputedText | null): LabelTemplate | ComputedText | null {
    let found = own(eClass);
    const superTypes = eClass.eAllSuperTypes;
    for (let i = superTypes.length - 1; found === null && i >= 0; i--) {
      found = own(superTypes[i]);
    }
    return typeof found === "string" ? LabelTemplate.compile(found, eClass) : found;
  }

  // Icons and decorations.

  /** Sets a class's icon: a URL, or a function of the object. */
  image(eClass: EClass, image: string | ComputedImage): this {
    this.#changes++;
    this.#images.set(eClass, image);
    return this;
  }

  /** Decorates a class's icon in a corner while a condition holds. */
  decorate(eClass: EClass, condition: string | Decorator, image?: string, corner?: Corner, priority = 0): this {
    this.#changes++;
    const decorator = condition instanceof Decorator
      ? condition
      : Decorator.when(Condition.parse(eClass, condition), image ?? "", corner, priority);
    const list = this.#decorators.get(eClass) ?? [];
    list.push(decorator);
    this.#decorators.set(eClass, list);
    return this;
  }

  /** An object's icon URL, or null. */
  imageOf(object: EObject): string | null {
    const found = this.#image(object.eClass());
    return typeof found === "function" ? found(object) : found;
  }

  /** A class's icon, or that of its nearest supertype that has one. */
  #image(eClass: EClass): string | ComputedImage | null {
    let found = this.#ownImage(eClass);
    const superTypes = eClass.eAllSuperTypes;
    for (let i = superTypes.length - 1; found === null && i >= 0; i--) {
      found = this.#ownImage(superTypes[i]);
    }
    return found;
  }

  /** A class's icon URL when every object of the class has the same one, or null. */
  classImage(eClass: EClass): string | null {
    const image = this.#image(eClass);
    return typeof image === "string" ? image : null;
  }

  /** Sets the icon of a many-valued containment reference's group node: a URL. */
  groupImage(reference: EReference, image: string): this {
    this.#changes++;
    checkGroupable(reference);
    this.#groupImages.set(reference, image);
    return this;
  }

  /** Sets the icon of the partitions a many-valued containment reference's values are split into: a URL. */
  partitionImage(reference: EReference, image: string): this {
    this.#changes++;
    checkGroupable(reference);
    this.#partitionImages.set(reference, image);
    return this;
  }

  /**
   * Draws an image in a corner of a many-valued containment reference's group node while a condition on the object
   * that has the reference holds, such as `any books: overdue`.
   */
  decorateGroup(reference: EReference, condition: string, image: string, corner: Corner = "topRight", priority = 0): this {
    this.#changes++;
    checkGroupable(reference);
    const decorator = Decorator.when(Condition.parse(reference.eContainingClass!, condition), image, corner, priority);
    this.#groupDecorators.set(reference, [...(this.#groupDecorators.get(reference) ?? []), decorator]);
    return this;
  }

  /** The decorators of a reference's group node, from code, files and annotations. */
  groupDecoratorsOf(reference: EReference): Decorator[] {
    const eClass = reference.eContainingClass!;
    const own = [...(this.#groupDecorators.get(reference) ?? []),
      ...(this.#file(reference, (s) => s.groupDecoratorsOf(reference)) ?? [])];
    const annotation = this.#annotation(reference, "decorators");
    if (annotation !== null) {
      own.push(...Decorator.parseList(eClass, annotation, (path) => resolve(eClass, path)));
    }
    return own;
  }

  /** The decorations drawn on a group node's icon under an object, as {@link decorationsOf} chooses them. */
  groupDecorationsOf(owner: EObject, reference: EReference): Map<Corner, Decoration> {
    return decorations(this.groupDecoratorsOf(reference), owner);
  }

  /** The icon URL of a reference's group node, from code or a file, or null. */
  groupImageOf(reference: EReference): string | null {
    return this.#groupImages.get(reference) ?? this.#file(reference, (s) => s.groupImage(reference));
  }

  /** The icon URL of a reference's partitions, from code or a file, or null. */
  partitionImageOf(reference: EReference): string | null {
    return this.#partitionImages.get(reference) ?? this.#file(reference, (s) => s.partitionImage(reference));
  }

  /** A class's decorators, its own first, then its supertypes', nearest first. */
  decoratorsOf(eClass: EClass): Decorator[] {
    const all = [...this.#ownDecorators(eClass)];
    const superTypes = eClass.eAllSuperTypes;
    for (let i = superTypes.length - 1; i >= 0; i--) {
      all.push(...this.#ownDecorators(superTypes[i]));
    }
    return all;
  }

  /** The decorations drawn on an object's icon: in each corner, the one with the highest priority that applies. */
  decorationsOf(object: EObject): Map<Corner, Decoration> {
    return decorations(this.decoratorsOf(object.eClass()), object);
  }

  #ownImage(eClass: EClass): string | ComputedImage | null {
    return this.#images.get(eClass) ?? this.#file(eClass, (s) => s.image(eClass)) ??
      mapNull(this.#annotation(eClass, "image"), (path) => resolve(eClass, path));
  }

  #ownDecorators(eClass: EClass): Decorator[] {
    const own = [...(this.#decorators.get(eClass) ?? []), ...(this.#file(eClass, (s) => s.decoratorsOf(eClass)) ?? [])];
    const annotation = this.#annotation(eClass, "decorators");
    if (annotation !== null) {
      own.push(...Decorator.parseList(eClass, annotation, (path) => resolve(eClass, path)));
    }
    return own;
  }

  // The tree: order, hidden classes, filters, groups and partitions.

  /** Orders a reference's values in the tree, by `label` or a path, then `descending` if wanted. */
  order(reference: EReference, order: string | TreeOrder): this {
    this.#changes++;
    this.#orders.set(reference, typeof order === "string" ? TreeOrder.parse(reference.eReferenceType!, order) : order);
    return this;
  }

  orderOf(reference: EReference): TreeOrder | null {
    const own = this.#orders.get(reference);
    if (own !== undefined) {
      return own;
    }
    const text = this.#file(reference, (s) => s.order(reference)) ?? this.#annotation(reference, "order");
    return text === null || reference.eReferenceType === null ? null : TreeOrder.parse(reference.eReferenceType, text);
  }

  hide(eClass: EClass, hide = true): this {
    this.#changes++;
    this.#hidden.set(eClass, hide);
    return this;
  }

  /** Whether objects of a class, or of one of its supertypes, are left out of the tree. */
  isHidden(eClass: EClass): boolean {
    return [eClass, ...eClass.eAllSuperTypes].some((each) => this.#ownHidden(each));
  }

  #ownHidden(eClass: EClass): boolean {
    return this.#hidden.get(eClass) ?? this.#file(eClass, (s) => s.isHidden(eClass)) ??
      this.#annotation(eClass, "hidden")?.trim().toLowerCase() === "true";
  }

  filter(filter: TreeFilter): this {
    this.#changes++;
    const list = this.#filters.get(filter.eClass) ?? [];
    list.push(filter);
    this.#filters.set(filter.eClass, list);
    return this;
  }

  /** The filters that apply to a class: its own, then its supertypes'. */
  filtersOf(eClass: EClass): TreeFilter[] {
    return [eClass, ...eClass.eAllSuperTypes].flatMap((each) => this.#ownFilters(each));
  }

  /** Every filter of a package and the others of its model, once by name, for a tree's filter menu. */
  packageFilters(ePackage: EPackage): TreeFilter[] {
    const byName = new Map<string, TreeFilter>();
    for (const list of this.#filters.values()) {
      list.forEach((each) => byName.has(each.name) || byName.set(each.name, each));
    }
    for (const eClass of modelClasses(ePackage)) {
      this.#ownFilters(eClass).forEach((each) => byName.has(each.name) || byName.set(each.name, each));
    }
    return [...byName.values()];
  }

  #ownFilters(eClass: EClass): TreeFilter[] {
    const own = [...(this.#filters.get(eClass) ?? []), ...(this.#file(eClass, (s) => s.filtersOf(eClass)) ?? [])];
    const annotation = this.#annotation(eClass, "filters");
    if (annotation !== null) {
      own.push(...TreeFilter.parseList(eClass, annotation));
    }
    return own;
  }

  /**
   * Shows a reference's values under a group node. A label with a brace in it is a template on the object that has the
   * reference, such as `Books ({books#})`; a null one uses the default.
   */
  group(reference: EReference, label: string | null = null): this {
    this.#changes++;
    checkGroupable(reference);
    groupTemplate(label, reference.eContainingClass!);
    this.#groupLabels.set(reference, label ?? DEFAULT_LABEL);
    return this;
  }

  ungroup(reference: EReference): this {
    this.#changes++;
    checkGroupable(reference);
    this.#groupLabels.set(reference, UNGROUPED);
    return this;
  }

  /** Whether an object of a class shows each many-valued containment under a group node. */
  groupReferences(eClass: EClass, group: boolean): this {
    this.#changes++;
    this.#groupingReferences.set(eClass, group);
    return this;
  }

  /** Whether an object of a class leaves group nodes out of the tree while they have nothing to show. */
  hideEmptyGroups(eClass: EClass, hide: boolean): this {
    this.#changes++;
    this.#hidingEmptyGroups.set(eClass, hide);
    return this;
  }

  /** Splits a reference's values: `none`, a size, `size:N` or `classifier:ID`. */
  partition(reference: EReference, partitioning: Partitioning | number | string): this {
    this.#changes++;
    checkGroupable(reference);
    this.#partitionings.set(
      reference,
      typeof partitioning === "number"
        ? { kind: "fixed", size: positive(partitioning) }
        : typeof partitioning === "string"
        ? this.parsePartitioning(partitioning)
        : partitioning,
    );
    return this;
  }

  /** Registers a partition classifier under an ID, for files and annotations to name. */
  classifier(id: string, classifier: PartitionClassifier): this {
    this.#changes++;
    this.#classifiers.set(id, classifier);
    return this;
  }

  parsePartitioning(text: string): Partitioning {
    const value = text.trim();
    if (value === "none") {
      return NO_PARTITIONS;
    }
    if (value.startsWith("classifier:")) {
      const id = value.slice("classifier:".length).trim();
      const classifier = this.#classifiers.get(id);
      if (classifier === undefined) {
        throw new Error(`No partition classifier '${id}' is registered`);
      }
      return { kind: "classified", id, classifier };
    }
    const size = /^\d+$/.test(value) ? value : /^size:\s*\d+$/.test(value) ? value.slice(5).trim() : null;
    if (size !== null) {
      return { kind: "fixed", size: positive(Number(size)) };
    }
    throw new Error(`Partitioning must be none, size:N or classifier:ID, not '${text}'`);
  }

  /** How a reference's values are shown under an object of a class, or null if as usual. */
  grouping(eClass: EClass, reference: EReference): Grouping | null {
    return this.groupings(eClass).get(reference) ?? null;
  }

  /** A group node's label under an object, styled as its template says; empty if the reference isn't grouped. */
  groupSegments(owner: EObject, reference: EReference): LabelSegment[] {
    const label = this.grouping(owner.eClass(), reference)?.label ?? null;
    const template = groupTemplate(label, reference.eContainingClass!);
    return template !== null
      ? template.renderStyled(owner, (value, type) => this.text(value, type), this.#labelFeatures())
      : label === null ? [] : [{ text: label }];
  }

  /**
   * What to call a reference's group node where there is no room for what its label says of one object: its label, or
   * for a template the reference's default; null if it isn't grouped.
   */
  groupName(eClass: EClass, reference: EReference): string | null {
    const label = this.grouping(eClass, reference)?.label ?? null;
    return label !== null && isGroupTemplate(label) ? this.groupLabel(reference) : label;
  }

  /** The references arranged other than as usual under an object of a class, in feature order. */
  groupings(eClass: EClass): Map<EReference, Grouping> {
    const result = new Map<EReference, Grouping>();
    const groupByDefault = this.isGroupingReferences(eClass);
    for (const reference of eClass.eAllContainments) {
      if (!isGroupable(reference)) {
        continue;
      }
      let label: string | symbol | null = this.#groupLabels.get(reference) ?? null;
      if (label === null) {
        const file = this.#file(reference, (s) => s.grouping(reference));
        if (file !== null) {
          label = !file.grouped ? UNGROUPED : file.label?.trim() ? file.label : DEFAULT_LABEL;
        }
      }
      if (label === null) {
        const group = this.#annotation(reference, "group");
        label = group === null
          ? null
          : group.toLowerCase() === "false"
          ? UNGROUPED
          : group.toLowerCase() === "true"
          ? DEFAULT_LABEL
          : group;
      }
      if (label === DEFAULT_LABEL || (label === null && groupByDefault)) {
        label = this.groupLabel(reference);
      }
      let partitioning = this.#partitionings.get(reference) ?? null;
      if (partitioning === null) {
        partitioning = mapNull(this.#file(reference, (s) => s.partitioning(reference)), (p) => this.#fromFile(p));
      }
      if (partitioning === null) {
        const text = this.#annotation(reference, "partition");
        partitioning = text === null ? NO_PARTITIONS : this.parsePartitioning(text);
      }
      const grouping: Grouping = { label: typeof label === "string" ? label : null, partitioning };
      if (grouping.label !== null || partitioning.kind !== "none") {
        result.set(reference, grouping);
      }
    }
    return result;
  }

  /**
   * Whether an object of a class shows its many-valued containments under group nodes: as set for it or its nearest
   * supertype, else when it has more than one containment and one of them is many-valued.
   */
  isGroupingReferences(eClass: EClass): boolean {
    const own = nearest(eClass, (each) => this.#ownGroupingReferences(each));
    if (own !== null) {
      return own;
    }
    const containments = eClass.eAllContainments;
    return containments.length > 1 && containments.some((each) => each.many);
  }

  /**
   * Whether an object of a class leaves group nodes out of the tree while they have nothing to show: as set for it or
   * its nearest supertype, else not.
   */
  isHidingEmptyGroups(eClass: EClass): boolean {
    return nearest(eClass, (each) => {
      const value = this.#annotation(each, "hideEmptyGroups");
      return this.#hidingEmptyGroups.get(each) ?? this.#file(each, (s) => s.hidesEmptyGroups(each)) ??
        (value === null ? null : value.trim().toLowerCase() === "true");
    }) ?? false;
  }

  #ownGroupingReferences(eClass: EClass): boolean | null {
    const value = this.#annotation(eClass, "groupReferences");
    return this.#groupingReferences.get(eClass) ?? this.#file(eClass, (s) => s.groupsReferences(eClass)) ??
      (value === null ? null : value.trim().toLowerCase() === "true");
  }

  #fromFile(partitioning: PartitioningSettings): Partitioning {
    return partitioning.kind === "fixed"
      ? { kind: "fixed", size: partitioning.size }
      : partitioning.kind === "classified"
      ? this.parsePartitioning(`classifier:${partitioning.classifier}`)
      : NO_PARTITIONS;
  }

  // Privacy.

  /**
   * Whether a feature's values are about someone, and stay out of what leaves the application for another purpose. Of
   * a containment reference, everything in the objects it holds is private too.
   */
  isPrivate(feature: EStructuralFeature): boolean {
    return this.#file(feature, (s) => s.isPrivate(feature)) ??
      this.#annotation(feature, "private")?.trim().toLowerCase() === "true";
  }

  // Editing.

  /** Makes a feature read-only while a condition holds of the object. */
  readOnlyWhen(feature: EStructuralFeature, condition: string): this {
    this.#changes++;
    this.#readOnly.set(feature, Condition.parse(feature.eContainingClass!, condition));
    return this;
  }

  readOnlyCondition(feature: EStructuralFeature): Condition | null {
    const own = this.#readOnly.get(feature);
    if (own !== undefined) {
      return own;
    }
    const text = this.#file(feature, (s) => s.readOnlyWhenOf(feature)) ?? this.#annotation(feature, "readOnlyWhen");
    return text === null ? null : Condition.parse(feature.eContainingClass!, text);
  }

  isReadOnly(object: EObject, feature: EStructuralFeature): boolean {
    return this.readOnlyCondition(feature)?.test(object) ?? false;
  }

  /** Forgets what was compiled from files that have been loaded again or removed since. */
  #followFiles(): void {
    if (this.#revision !== vernacularFilesRevision()) {
      this.#revision = vernacularFilesRevision();
      this.#compiledLabels.clear();
      this.#compiledTooltips.clear();
    }
  }

  #file<T>(element: ENamedElement, setting: (settings: FileSettings) => T | null): T | null {
    if (!this.#useAnnotations) {
      return null;
    }
    const settings = FileSettings.of(element);
    return settings === null ? null : setting(settings);
  }

  #annotation(element: EModelElement, key: string): string | null {
    if (!this.#useAnnotations) {
      return null;
    }
    const value = presentationAnnotation(element, key);
    return value === null || value.trim() === "" ? null : value;
  }
}

/** What a class or its nearest supertype that says something says. */
function nearest(eClass: EClass, setting: (eClass: EClass) => boolean | null): boolean | null {
  let own = setting(eClass);
  const superTypes = eClass.eAllSuperTypes;
  for (let i = superTypes.length - 1; own === null && i >= 0; i--) {
    own = setting(superTypes[i]);
  }
  return own;
}

function isEObject(value: unknown): value is EObject {
  return typeof value === "object" && value !== null && typeof (value as EObject).eClass === "function";
}

function put<K>(map: Map<K, string>, key: K, text: string | null): void {
  if (text === null || text.trim() === "") {
    map.delete(key);
  } else {
    map.set(key, text.trim());
  }
}

function cached<K, V>(map: Map<K, V>, key: K, compute: () => V): V {
  if (!map.has(key)) {
    map.set(key, compute());
  }
  return map.get(key)!;
}

function mapNull<T, R>(value: T | null, map: (value: T) => R): R | null {
  return value === null ? null : map(value);
}

/** In each corner, the decoration with the highest priority of those that apply to an object. */
function decorations(decorators: readonly Decorator[], object: EObject): Map<Corner, Decoration> {
  const chosen = new Map<Corner, Decoration>();
  for (const decorator of decorators) {
    const decoration = decorator.apply(object);
    const current = decoration === null ? undefined : chosen.get(decoration.corner);
    if (decoration !== null && (current === undefined || decoration.priority > current.priority)) {
      chosen.set(decoration.corner, decoration);
    }
  }
  return chosen;
}

function isGroupable(reference: EReference): boolean {
  return reference.containment && reference.many;
}

function checkGroupable(reference: EReference): void {
  if (!isGroupable(reference)) {
    throw new Error(`Only many-valued containment references can be grouped or partitioned: ${reference.name}`);
  }
}

function positive(size: number): number {
  if (!Number.isInteger(size) || size < 1) {
    throw new Error(`Partitions must hold at least 1 value, not ${size}`);
  }
  return size;
}

/** An annotation's image path, resolved against the model's own file. */
function resolve(eClass: EClass, path: string): string {
  const base = eClass.eResource()?.uri;
  try {
    return base ? new URL(path.trim(), String(base)).href : path.trim();
  } catch {
    return path.trim();
  }
}

