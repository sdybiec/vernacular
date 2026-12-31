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
 * Wizard and form layouts: the pages, sections and fields shown for an object, as the desktop's
 * Initialization and ObjectForm give them, and a headless form over one object.
 */

import {
  EAttribute,
  EClass,
  EDataType,
  EEnum,
  EEnumLiteral,
  EReference,
  isFeatureMapEntry,
  type EClassifier,
  type EObject,
  type EStructuralFeature,
} from "@emf-sapwood/core";
import type { EDocumentKeyPolicies } from "@humanfactor/bindery-web";

import { canBeUnknown, isYesOrNo, knownValue } from "./known.ts";
import { category, presentationAnnotation } from "./annotations.ts";
import { Behavior, isAssignable, setValue, storedIn } from "./behavior.ts";
import { Condition } from "./condition.ts";
import { isDay, storedDay } from "./days.ts";
import { FileSettings, fillsInPage, shownOnForms, whyNotOnForms, type PageSettings } from "./file.ts";
import { KeyChecks, type KeyProblem, type KeyTarget } from "./keys.ts";
import { isEObject, ModelPath, reachedBy } from "./path.ts";
import { Presentation } from "./presentation.ts";
import { isChosen, isComputed, isFeatureMap, isInFeatureMap, listsOf, sameValue, valueOf } from "./feature-maps.ts";
import { msg } from "./texts.ts";

export const WIZARD = "wizard";
export const FORM = "form";

/** Decides whether a page, section or field is shown, or a field can be edited. */
export type ObjectCondition = Condition | ((object: EObject) => boolean);

/** A field of a section: a feature to fill in, or a path whose value is shown read-only. */
export interface FieldLayout {
  readonly feature: EStructuralFeature | null;
  readonly path: ModelPath | null;
  readonly widget: string | null;
  readonly label: string | null;
  readonly help: string | null;
  readonly condition: ObjectCondition | null;
  readonly enabledWhen: ObjectCondition | null;
}

export interface Section {
  readonly title: string | null;
  readonly columns: number;
  readonly fields: readonly FieldLayout[];
  readonly condition: ObjectCondition | null;
}

export interface Page {
  readonly title: string;
  readonly sections: readonly Section[];
  readonly condition: ObjectCondition | null;
}

export const FieldLayout = {
  of(featureOrPath: EStructuralFeature | ModelPath, options: Partial<Omit<FieldLayout, "feature" | "path">> = {}): FieldLayout {
    const isPath = featureOrPath instanceof ModelPath;
    return {
      feature: isPath ? null : featureOrPath,
      path: isPath ? featureOrPath : null,
      widget: options.widget ?? null,
      label: options.label ?? null,
      help: options.help ?? null,
      condition: options.condition ?? null,
      enabledWhen: options.enabledWhen ?? null,
    };
  },
};

export const Section = {
  /** A section of fields: an untitled single column unless given otherwise. */
  of(
    fields: readonly (FieldLayout | EStructuralFeature)[],
    options: { title?: string | null; columns?: number; condition?: ObjectCondition | null } = {},
  ): Section {
    const columns = options.columns ?? 1;
    if (columns < 1) {
      throw new Error("A section needs at least one column");
    }
    return {
      title: options.title ?? null,
      columns,
      fields: fields.map((each) => (isLayout(each) ? each : FieldLayout.of(each))),
      condition: options.condition ?? null,
    };
  },
};

export const Page = {
  /** A page of one untitled section, or of the sections given. */
  of(
    title: string,
    content: readonly (Section | EStructuralFeature)[],
    condition: ObjectCondition | null = null,
  ): Page {
    const sections = content.every((each) => isSection(each))
      ? (content as Section[])
      : [Section.of(content as EStructuralFeature[])];
    return { title, sections, condition };
  },

  /** The features a page fills in, in order. */
  features(page: Page): EStructuralFeature[] {
    return page.sections.flatMap((section) => section.fields).flatMap((field) => (field.feature === null ? [] : [field.feature]));
  },
};

function isLayout(value: unknown): value is FieldLayout {
  return typeof value === "object" && value !== null && "enabledWhen" in value;
}

function isSection(value: unknown): value is Section {
  return typeof value === "object" && value !== null && "columns" in value && "fields" in value;
}

/** Whether a feature can be filled in on a new object's wizard page: changeable, stored and single-valued. */
export function fillsIn(feature: EStructuralFeature): boolean {
  return inForms(feature) && !feature.many;
}

/**
 * Whether a feature can be shown on an existing object's form: changeable and stored, and not a containment or
 * container; many-valued features are edited in a values dialog.
 */
export function inForms(feature: EStructuralFeature): boolean {
  const stored = (!feature.derived && !feature.transient && !feature.volatile) || isInFeatureMap(feature);
  return feature.changeable && stored && !isFeatureMap(feature)
    && !(feature instanceof EReference && (feature.containment || feature.container));
}

function holds(condition: ObjectCondition | null, object: EObject): boolean {
  return condition === null || (condition instanceof Condition ? condition.test(object) : condition(object));
}

/**
 * Where wizard and form pages come from: code first, then the model file, then the `wizard` and
 * `form` presentation annotations, each class taking its nearest supertype's layout. A form uses the
 * class's form layout, else its wizard layout, else pages by category, else one page of every
 * feature that can be filled in.
 */
export class Layouts {
  readonly #useAnnotations: boolean;
  readonly #presentation: Presentation;
  readonly #wizards = new Map<EClass, string | readonly Page[]>();
  readonly #forms = new Map<EClass, string | readonly Page[]>();
  #categoryPages = true;

  private constructor(useAnnotations: boolean, presentation: Presentation) {
    this.#useAnnotations = useAnnotations;
    this.#presentation = presentation;
  }

  /** Layouts from code, the model file and annotations; page titles name classes as the presentation does. */
  static fromAnnotations(presentation: Presentation = Presentation.fromAnnotations()): Layouts {
    return new Layouts(true, presentation);
  }

  /** Layouts from code only. */
  static empty(presentation: Presentation = Presentation.empty()): Layouts {
    return new Layouts(false, presentation);
  }

  /** Sets a class's wizard pages: a spec such as `Book: title, isbn | Details: pages`, or pages. */
  wizard(eClass: EClass, pages: string | readonly Page[]): this {
    if (typeof pages === "string") {
      this.parse(pages, eClass); // fail early
    }
    this.#wizards.set(eClass, typeof pages === "string" ? pages : [...pages]);
    return this;
  }

  /** Sets a class's form pages, used for existing objects in place of its wizard pages. */
  form(eClass: EClass, pages: string | readonly Page[]): this {
    if (typeof pages === "string") {
      this.parse(pages, eClass, "Form");
    }
    this.#forms.set(eClass, typeof pages === "string" ? pages : [...pages]);
    return this;
  }

  /** Whether features with a category get a page each when nothing else lays a class out. On by default. */
  categoryPages(on: boolean): this {
    this.#categoryPages = on;
    return this;
  }

  /** A class's wizard pages, its own or its nearest supertype's, or none. */
  wizardPages(eClass: EClass): Page[] {
    for (const owner of ownersOf(eClass)) {
      const pages = this.#own(owner, eClass, WIZARD);
      if (pages !== null) {
        return pages;
      }
    }
    return [];
  }

  /** The pages a new object is filled in on: its class's wizard pages, else pages by category. */
  newObjectPages(object: EObject): Page[] {
    const pages = this.wizardPages(object.eClass());
    return pages.length === 0 && this.#categoryPages ? this.byCategory(object.eClass()) : pages;
  }

  /** The pages an existing object is shown on. */
  formPages(object: EObject): Page[] {
    const eClass = object.eClass();
    for (const owner of ownersOf(eClass)) {
      const pages = this.#own(owner, eClass, FORM) ?? this.#own(owner, eClass, WIZARD);
      if (pages !== null) {
        return pages;
      }
    }
    const pages = this.#categoryPages ? this.byCategory(eClass, true) : [];
    if (pages.length > 0) {
      return pages;
    }
    const features = eClass.eAllStructuralFeatures.filter(inForms);
    return features.length === 0 ? [] : [Page.of(this.#presentation.nameOf(eClass), features)];
  }

  /**
   * A page of the features with no category, then a page per category, or none if no feature has one. The features
   * are those a new object's wizard fills in, or for a form (`forForm`) those {@link inForms} shows.
   */
  byCategory(eClass: EClass, forForm = false): Page[] {
    const byCategory = new Map<string, EStructuralFeature[]>();
    const uncategorized: EStructuralFeature[] = [];
    for (const feature of eClass.eAllStructuralFeatures) {
      if (!(forForm ? inForms(feature) : fillsIn(feature))) {
        continue;
      }
      const name = category(feature);
      if (name === null) {
        uncategorized.push(feature);
      } else {
        let features = byCategory.get(name);
        if (features === undefined) {
          byCategory.set(name, (features = []));
        }
        features.push(feature);
      }
    }
    if (byCategory.size === 0) {
      return [];
    }
    const pages: Page[] = [];
    if (uncategorized.length > 0) {
      pages.push(Page.of(this.#presentation.nameOf(eClass), uncategorized));
    }
    byCategory.forEach((features, name) => pages.push(Page.of(name, features)));
    return pages;
  }

  /**
   * Reads a spec such as `Book: title, isbn | Details: pages, author`. A page without a title is
   * named after the class.
   * @throws Error naming what is wrong
   */
  parse(spec: string, eClass: EClass, kind: "Wizard" | "Form" = "Wizard"): Page[] {
    const parts = spec.split("|");
    return parts.map((raw, i) => {
      let part = raw.trim();
      let title = this.#presentation.nameOf(eClass);
      const colon = part.indexOf(":");
      if (colon >= 0) {
        title = part.slice(0, colon).trim();
        part = part.slice(colon + 1);
      } else if (parts.length > 1) {
        title = msg("layouts.pageOf", title, i + 1, parts.length);
      }
      const features = part.split(",").filter((name) => name.trim() !== "")
        .map((name) => feature(spec, eClass, name.trim(), kind));
      if (features.length === 0) {
        throw problem(kind, spec, eClass, `page ${i + 1} has no features`);
      }
      return Page.of(title, features);
    });
  }

  #own(owner: EClass, eClass: EClass, kind: typeof WIZARD | typeof FORM): Page[] | null {
    const given = (kind === WIZARD ? this.#wizards : this.#forms).get(owner);
    if (given !== undefined && typeof given !== "string") {
      return [...given];
    }
    let spec = given ?? null;
    if (spec === null && this.#useAnnotations) {
      const settings = FileSettings.of(owner);
      const filePages = settings === null ? [] : kind === WIZARD ? settings.wizard(owner) : settings.form(owner);
      if (filePages.length > 0) {
        return this.#fromFile(filePages, eClass);
      }
      spec = presentationAnnotation(owner, kind);
    }
    return spec === null ? null : this.parse(spec, eClass, kind === WIZARD ? "Wizard" : "Form");
  }

  #fromFile(filePages: readonly PageSettings[], eClass: EClass): Page[] {
    return filePages.map((filePage, i) => {
      let title = blankToNull(filePage.title);
      if (title === null) {
        title = this.#presentation.nameOf(eClass);
        if (filePages.length > 1) {
          title = msg("layouts.pageOf", title, i + 1, filePages.length);
        }
      }
      const sections: Section[] = [];
      if (filePage.features.length > 0) {
        sections.push(Section.of(filePage.features.map((name) => eClass.getEStructuralFeature(name)!)));
      }
      for (const fileSection of filePage.sections) {
        const fields = fileSection.fields.map((fileField) => {
          const name = fileField.feature.trim();
          const named = eClass.getEStructuralFeature(name);
          return FieldLayout.of(named ?? ModelPath.parse(eClass, name), {
            widget: blankToNull(fileField.widget),
            label: blankToNull(fileField.label),
            help: blankToNull(fileField.help),
            condition: condition(eClass, fileField.condition),
            enabledWhen: condition(eClass, fileField.enabledWhen),
          });
        });
        sections.push(Section.of(fields, {
          title: blankToNull(fileSection.title),
          columns: fileSection.columns,
          condition: condition(eClass, fileSection.condition),
        }));
      }
      return { title, sections, condition: condition(eClass, filePage.condition) };
    });
  }
}

/** A class, then its supertypes from the nearest. */
function ownersOf(eClass: EClass): EClass[] {
  return [eClass, ...[...eClass.eAllSuperTypes].reverse()];
}

function feature(spec: string, eClass: EClass, name: string, kind: string): EStructuralFeature {
  const found = eClass.getEStructuralFeature(name);
  if (found === null) {
    throw problem(kind, spec, eClass, `no feature named '${name}'`);
  }
  if (kind === "Form" ? !shownOnForms(found) : !fillsInPage(found)) {
    throw problem(kind, spec, eClass, kind === "Form"
      ? `'${name}' cannot be shown on a form: ${whyNotOnForms(found)}`
      : `'${name}' cannot be filled in: only changeable, single-valued attributes and references can`);
  }
  return found;
}

function problem(kind: string, spec: string, eClass: EClass, what: string): Error {
  return new Error(`${kind} "${spec}" for ${eClass.name}: ${what}`);
}

function condition(eClass: EClass, text: string | null): Condition | null {
  return text === null || text.trim() === "" ? null : Condition.parse(eClass, text);
}

function blankToNull(text: string | null): string | null {
  return text === null || text.trim() === "" ? null : text.trim();
}

// The form.

/** Changes a feature's value; throws an Error whose message says why it can't. */
export type Setter = (object: EObject, feature: EStructuralFeature, value: unknown) => void;

export interface ObjectFormOptions {
  readonly presentation?: Presentation;
  /** How a value is set; by default `eSet`, or `eUnset` for null. Documents pass one that runs a command. */
  readonly set?: Setter;
  /** Whether a feature can be changed at all, such as when the document is read-only. */
  readonly changeable?: (feature: EStructuralFeature) => boolean;
  /**
   * Why an `EditGuard` says the object can't be changed now, as a phrase that completes "it is …", such as
   * "locked by Bo"; or null.
   */
  readonly guard?: (object: EObject) => string | null;
  /**
   * Where a reference's choices are looked for when the object isn't in a resource yet, such as a new object's
   * parent; by default the object's own resource.
   */
  readonly scope?: EObject | null;
  /** The business keys the form checks as they are filled in; none if absent. */
  readonly keyPolicies?: EDocumentKeyPolicies;
  /** For a new object, the list it will be added to, whose keys it is checked against. */
  readonly keyTarget?: KeyTarget;
}

export interface FormSection {
  readonly layout: Section;
  readonly fields: readonly Field[];
}

export interface FormPage {
  readonly layout: Page;
  readonly title: string;
  readonly sections: readonly FormSection[];
}

/**
 * One object laid out on pages, as the desktop's ObjectForm shows it: which pages, sections and
 * fields are shown, each field's label, value and text, whether it can be edited, and setting it.
 */
export class ObjectForm {
  readonly object: EObject;
  readonly pages: readonly FormPage[];
  readonly presentation: Presentation;
  /** Where references' choices are looked for when the object is in no resource. */
  readonly scope: EObject | null;
  readonly #set: Setter;
  readonly #changeable: (feature: EStructuralFeature) => boolean;
  readonly #guard: (object: EObject) => string | null;
  readonly #keys: KeyChecks | null;

  constructor(object: EObject, pages: readonly Page[], options: ObjectFormOptions = {}) {
    this.object = object;
    this.presentation = options.presentation ?? Presentation.fromAnnotations();
    this.scope = options.scope ?? null;
    this.#set = options.set ?? setValue;
    this.#changeable = options.changeable ?? (() => true);
    this.#guard = options.guard ?? (() => null);
    this.#keys = options.keyPolicies === undefined ? null
      : new KeyChecks(options.keyPolicies, object, this.presentation,
        (key, value) => new Field(this, FieldLayout.of(key), []).textOf(value), options.keyTarget);
    this.pages = pages.map((page) => ({
      layout: page,
      title: page.title,
      sections: page.sections.map((section) => ({
        layout: section,
        fields: section.fields.map((field) => new Field(this, field, [page.condition, section.condition])),
      })),
    }));
  }

  /** The form an object's layouts give it. */
  static of(object: EObject, layouts: Layouts, options: ObjectFormOptions = {}): ObjectForm {
    return new ObjectForm(object, layouts.formPages(object), options);
  }

  get fields(): Field[] {
    return this.pages.flatMap((page) => page.sections.flatMap((section) => section.fields));
  }

  field(feature: EStructuralFeature | string): Field | null {
    return this.fields.find((each) =>
      each.feature !== null && (typeof feature === "string" ? each.feature.name === feature : each.feature === feature)
    ) ?? null;
  }

  get shownPages(): FormPage[] {
    return this.pages.filter((page) => this.isShown(page));
  }

  isShown(pageOrSection: FormPage | FormSection): boolean {
    return holds(pageOrSection.layout.condition, this.object);
  }

  /**
   * The business key a shown field is part of and that another object in a list with this one has too, or null; one that
   * its policy rejects comes first. An existing object's key that is compared across the document is left to validation.
   */
  keyProblem(field: Field): KeyProblem | null {
    const feature = field.feature;
    if (this.#keys === null || feature === null || !field.shown) {
      return null;
    }
    const held = [feature, ...storedIn(this.object, feature)];
    const problems = this.#keys.find((policy) => policy.keys.some((key) => held.includes(key)));
    return problems.find((problem) => problem.rejected) ?? problems[0] ?? null;
  }

  /** @internal */
  holds(condition: ObjectCondition | null): boolean {
    return holds(condition, this.object);
  }

  /** @internal */
  set(feature: EStructuralFeature, value: unknown): void {
    this.#set(this.object, feature, value);
  }

  /** @internal */
  /** Why a guard says the object can't be changed now, as a phrase that completes "it is …"; or null. */
  get guardRefusal(): string | null {
    return this.#guard(this.object);
  }

  changeable(feature: EStructuralFeature): boolean {
    return this.#changeable(feature);
  }
}

export class Field {
  readonly form: ObjectForm;
  readonly layout: FieldLayout;
  readonly #shownWhen: readonly (ObjectCondition | null)[];
  #error: string | null = null;

  /** @internal */
  constructor(form: ObjectForm, layout: FieldLayout, shownWhen: readonly (ObjectCondition | null)[]) {
    this.form = form;
    this.layout = layout;
    this.#shownWhen = shownWhen;
  }

  get feature(): EStructuralFeature | null {
    return this.layout.feature;
  }

  get path(): ModelPath | null {
    return this.layout.path;
  }

  /** The layout's label, else the feature's name, else the path's names. */
  get label(): string {
    if (this.layout.label !== null) {
      return this.layout.label;
    }
    if (this.feature !== null) {
      return this.form.presentation.nameOf(this.feature);
    }
    return this.path!.steps.map((step) =>
      step.kind === "feature"
        ? this.form.presentation.nameOf(step.feature)
        : step.kind === "incoming"
        ? this.form.presentation.nameOf(reachedBy(step)!)
        : String(step)
    ).join(" ");
  }

  get description(): string | null {
    return this.layout.help ?? (this.feature === null ? null : this.form.presentation.descriptionOf(this.feature));
  }

  /** Whether the field needs a value; one that can't be changed never does. */
  get required(): boolean {
    return (this.lowerBound > 0 || this.lists.some((list) => list.lowerBound > 0)) && (this.feature?.changeable ?? false);
  }

  /** How many values the field needs: its feature's, or for a derived one that can be set, what it is stored in. */
  get lowerBound(): number {
    return this.feature === null ? 0
      : Math.max(...storedIn(this.form.object, this.feature).map((feature) => feature.lowerBound));
  }

  get shown(): boolean {
    return this.#shownWhen.every((each) => this.form.holds(each)) && this.form.holds(this.layout.condition);
  }

  get editable(): boolean {
    return this.readOnlyReason === null;
  }

  /**
   * Why the field can't be edited now, as a phrase that completes "{label} can't be edited: ", or null if it can.
   */
  get readOnlyReason(): string | null {
    const feature = this.feature;
    const object = this.form.object;
    if (feature === null) {
      return msg("layouts.itShowsAPath");
    }
    if (isComputed(feature) && !isAssignable(object, feature)) {
      return msg("layouts.itIsComputed");
    }
    if (!feature.changeable) {
      return msg("layouts.itCantBeChanged");
    }
    if (!this.form.changeable(feature)) {
      return msg("layouts.theDocumentIsReadOnly");
    }
    const guarded = this.form.guardRefusal;
    if (guarded !== null) {
      return msg("layouts.itIs", guarded);
    }
    if (this.form.presentation.isReadOnly(object, feature)) {
      return msg("layouts.itIsReadOnly");
    }
    if (this.mixed) {
      const fixed = this.lists.find((list) => !list.changeable || !this.form.changeable(list)
        || this.form.presentation.isReadOnly(object, list) || !(Behavior.of(object)?.canEdit(object, list) ?? true));
      if (fixed !== undefined) {
        return msg("layouts.itsCantBeChanged", this.form.presentation.nameOf(fixed));
      }
      if (!isChosen(object.eClass(), feature)) {
        return msg("layouts.itHoldsValuesThatArentChosen");
      }
    }
    if (!this.form.holds(this.layout.enabledWhen) || !(Behavior.of(object)?.canEdit(object, feature) ?? true)) {
      return msg("layouts.theApplicationDoesntAllowItNow");
    }
    return null;
  }

  /** The widget the layout names, or null to let the view choose. */
  get widget(): string | null {
    return this.layout.widget;
  }

  /**
   * Whether the field shows a feature map: several lists in their one order. Its {@link values} are the map's entries,
   * each a value and the list that it is in.
   */
  get mixed(): boolean {
    return this.feature !== null && isFeatureMap(this.feature);
  }

  /** The lists that a mixed field shows in one; empty for any other field. */
  get lists(): EStructuralFeature[] {
    return this.mixed ? listsOf(this.form.object.eClass(), this.feature!) : [];
  }

  /** The values to choose from for each of a mixed field's lists, narrowed by the object's behavior. */
  get listChoices(): Map<EStructuralFeature, unknown[]> {
    return new Map(this.lists.map((list) => [list, this.#choicesOf(list, [])]));
  }

  /** Whether the field shows a many-valued feature, edited as a list in a values dialog. */
  get many(): boolean {
    return this.feature?.many ?? false;
  }

  /** A many-valued field's values, in order; a single-valued field's value, if set, as the only one. */
  get values(): unknown[] {
    const value = this.value;
    if (this.many) {
      return [...(value as Iterable<unknown>)];
    }
    return value === null || value === undefined ? [] : [value];
  }

  /**
   * Whether a many-valued field's values are picked from {@link choices} (enumeration values or objects), rather
   * than typed one by one.
   */
  get choosesValues(): boolean {
    const feature = this.feature;
    return feature !== null && (this.mixed || feature.eType instanceof EEnum || (feature instanceof EReference && !feature.containment));
  }

  get value(): unknown {
    if (this.feature === null) {
      const reached = this.path!.reach(this.form.object);
      return reached.length === 0 ? null : reached[0];
    }
    return knownValue(this.form.object, this.feature);
  }

  /** Whether the value can be neither yes nor no, or no number: the model lets nobody know it. */
  get canBeUnknown(): boolean {
    const feature = this.feature;
    return canBeUnknown(feature)
      || (isYesOrNo(feature) && !this.required && feature!.eType?.instanceClassName === "java.lang.Boolean");
  }

  /**
   * The value as shown: objects by label, enumeration values by name, passwords masked; a many-valued field's
   * values each so, separated by commas.
   */
  get text(): string {
    if (this.many) {
      return this.values.map((value) => this.textOf(value)).join(", ");
    }
    return this.textOf(this.value);
  }

  /** How one value of the field's feature is shown, as {@link text} shows it. */
  textOf(shown: unknown): string {
    const value = valueOf(shown);
    if (value === null || value === undefined) {
      return "";
    }
    const feature = isFeatureMapEntry(shown) ? shown.eStructuralFeature
      : this.lists.find((list) => list.eType instanceof EEnum && [...list.eType.eLiterals].includes(value as EEnumLiteral)) ?? this.feature;
    if (feature instanceof EAttribute) {
      if (this.form.presentation.isPassword(feature)) {
        return value === "" ? "" : "\u2022".repeat(8);
      }
      const type = feature.eAttributeType;
      if (type instanceof EEnum) {
        return this.form.presentation.enumerator(type, value) ?? String(value);
      }
    }
    return this.form.presentation.text(value, feature?.eType) ?? "";
  }

  /** One value of the field's attribute as {@link setText} and {@link parseValue} read it: a day as in 2026-03-14, a password as it is. */
  typedText(value: unknown): string {
    if (value === null || value === undefined) {
      return "";
    }
    if (value instanceof Date && this.isDay) {
      return storedDay(value);
    }
    return this.feature !== null && this.form.presentation.isPassword(this.feature) ? String(value) : this.textOf(value);
  }

  /** Whether the values are days, which a date field edits. */
  get isDay(): boolean {
    return isDay(this.feature?.eType);
  }

  /** Sets the value. A refusal is kept as the field's error rather than thrown. */
  setValue(value: unknown): void {
    const feature = this.feature;
    if (feature === null) {
      throw new Error(`${this.label} shows a path and cannot be set`);
    }
    this.#error = null;
    try {
      this.form.set(feature, value);
    } catch (e) {
      this.#error = e instanceof Error ? e.message : String(e);
    }
  }

  /**
   * Sets a many-valued field's values, in order, as one undoable change; nothing changes if they are the values it
   * has. A refusal is kept as the field's error, as {@link setValue} keeps it.
   */
  setValues(values: readonly unknown[]): void {
    if (!this.many) {
      throw new Error(`${this.label} has one value: set it with setValue`);
    }
    const current = this.values;
    if (current.length === values.length && current.every((value, i) => sameValue(value, values[i]))) {
      this.#error = null;
      return;
    }
    this.setValue([...values]);
  }

  /**
   * Reads text typed for one value of a many-valued attribute, as {@link setText} reads it for a single value.
   * @throws Error naming the field if the text is not a value of its type
   */
  parseValue(text: string): unknown {
    const feature = this.feature;
    if (!(feature instanceof EAttribute)) {
      throw new Error(`${this.label} is not typed as text`);
    }
    return parseText(feature.eAttributeType, text, this.label, this.form.presentation);
  }

  /** Sets an attribute from text; empty text unsets it. Returns the error, or null. */
  setText(text: string | null): string | null {
    const feature = this.feature;
    if (!(feature instanceof EAttribute)) {
      throw new Error(`${this.label} is not typed as text`);
    }
    if (text === null || text === "") {
      this.setValue(null);
      return this.#error;
    }
    let value: unknown;
    try {
      value = parseText(feature.eAttributeType, text, this.label, this.form.presentation);
    } catch (e) {
      this.#error = e instanceof Error ? e.message : String(e);
      return this.#error;
    }
    this.setValue(value);
    return this.#error;
  }

  get error(): string | null {
    return this.#error;
  }

  clearError(): void {
    this.#error = null;
  }

  /** Whether a required field has no value, or blank text; for a many-valued field, fewer than its lower bound. */
  get missing(): boolean {
    if (!this.required) {
      return false;
    }
    if (this.many) {
      const values = this.values;
      return values.length < this.lowerBound || this.lists.some((list) =>
        values.filter((each) => isFeatureMapEntry(each) && each.eStructuralFeature === list).length < list.lowerBound);
    }
    const value = this.value;
    return value === null || value === undefined || (typeof value === "string" && value.trim() === "");
  }

  /**
   * The values an enumeration or reference field can take, with null first when it isn't required (never for a
   * many-valued field, whose values are chosen one by one), narrowed by the object's behavior; for a mixed field, those
   * of all its lists.
   */
  get choices(): unknown[] {
    if (this.mixed) {
      return [...new Set([...this.listChoices.values()].flat())];
    }
    return this.#choicesOf(this.feature, this.required || this.many ? [] : [null]);
  }

  #choicesOf(feature: EStructuralFeature | null, choices: unknown[]): unknown[] {
    const type = feature?.eType ?? null;
    if (type instanceof EEnum) {
      choices.push(...type.eLiterals);
    } else if (feature instanceof EReference && type instanceof EClass) {
      const resource = this.form.object.eResource() ?? this.form.scope?.eResource() ?? null;
      if (resource !== null) {
        for (const root of resource.contents) {
          collect(root, type, choices);
        }
      }
    }
    const behavior = Behavior.of(this.form.object);
    return feature === null || behavior === null ? choices : behavior.getChoices(this.form.object, feature, choices);
  }
}

function collect(object: EObject, type: EClass, into: unknown[]): void {
  if (type.isSuperTypeOf(object.eClass())) {
    into.push(object);
  }
  for (const reference of object.eClass().eAllContainments) {
    const value = object.eGet(reference);
    for (const child of reference.many ? [...(value as Iterable<unknown>)] : [value]) {
      if (isEObject(child)) {
        collect(child, type, into);
      }
    }
  }
}

/**
 * Reads text typed for a value of a data type: an enumeration's literal by its name as shown, else by name or
 * literal; any other data type through its factory.
 * @throws Error naming `label` if the text is not a value of the type
 */
export function parseText(type: EClassifier | null, text: string, label: string, presentation: Presentation): unknown {
  if (type instanceof EEnum) {
    const wanted = text.trim();
    const literal = [...type.eLiterals].find((each: EEnumLiteral) => presentation.nameOf(each) === wanted)
      ?? type.getEEnumLiteral(wanted) ?? type.getEEnumLiteralByLiteral(wanted);
    if (literal === null || literal === undefined) {
      const literals = [...type.eLiterals].map((each: EEnumLiteral) => presentation.nameOf(each)).join(", ");
      throw new Error(msg("layouts.notOneOf", label, text, literals));
    }
    return literal;
  }
  if (type instanceof EDataType) {
    let value: unknown;
    try {
      value = type.createFromString(text.trim());
    } catch {
      value = undefined;
    }
    if (value === undefined || (typeof value === "number" && Number.isNaN(value))) {
      throw new Error(msg("layouts.notValid", label, text, presentation.nameOf(type)));
    }
    return typeof value === "string" ? text : value;
  }
  return text;
}
