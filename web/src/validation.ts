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
 * Validation as the desktop's validation bundle does it: Sapwood's structural checks, rules declared
 * in the validation annotation (notBlank, pattern, min and max, uniqueBy, and conditions on a class) and
 * rules in code, and a tracker that keeps an object's problems and rolls severities up to its containers.
 */

import {
  BasicEObject,
  EAttribute,
  EClass,
  EcorePackage,
  EDataType,
  EPackage,
  EReference,
  type EModelElement,
  type EObject,
  type EStructuralFeature,
} from "@emf-sapwood/core";
import {
  Diagnostician, ECORE_DIAGNOSTIC_SOURCE, EObjectDiagnosticCode, ValidatorRegistry, type Diagnostic,
} from "@emf-sapwood/validation";
import { EDocumentKeyPolicies } from "@humanfactor/bindery-web";

import { knownValue } from "./known.ts";
import { items } from "./annotations.ts";
import { Condition } from "./condition.ts";
import { Fix } from "./fixes.ts";
import { KeyProblems, replacesStructuralCheck } from "./keys.ts";
import { isMessage, modelText } from "./model-texts.ts";
import { isEObject } from "./path.ts";
import { humanize } from "./preferences.ts";
import { Presentation } from "./presentation.ts";
import { Slices } from "./slices.ts";
import { locale, msg, type TextKey } from "./texts.ts";

/** The source of validation annotations, on features and classes. */
export const VALIDATION_SOURCE = "http://www.humanfactor.com/vernacular/validation";

export type Severity = "error" | "warning" | "info";

const RANK: Record<Severity | "ok", number> = { ok: 0, info: 1, warning: 2, error: 3 };

/** The worse of two severities, or null for none. */
export function worse(a: Severity | null, b: Severity | null): Severity | null {
  if (a === null) {
    return b;
  }
  return b === null || RANK[a] >= RANK[b] ? a : b;
}

/** A problem found on an object, about one of its features or the object as a whole. */
export interface Problem {
  readonly severity: Severity;
  readonly message: string;
  readonly object: EObject;
  readonly feature: EStructuralFeature | null;
  /** The rule's ID, or for a business key its list's (`library.Library.books.key`); null for Sapwood's structural checks. */
  readonly rule: string | null;
  /** Changes that would solve it, for the user to choose from (`VernacularDocument.fix`); none if absent. */
  readonly fixes?: readonly Fix[];
}

/**
 * Checks a whole model at once, for what a rule about one object can't see, such as an existing checker that reads a
 * model from its root. Each problem is shown on the object it names. Prefer rules where they are enough.
 */
export type ModelCheck = (root: EObject) => readonly Problem[];

/** What a rule reports through. */
export interface Reporter {
  readonly object: EObject;
  /** Reports a problem, with the quick fixes to offer for it, if any. */
  report(severity: Severity, message: string, feature?: EStructuralFeature | null, fixes?: readonly Fix[]): void;
  /** A feature's name as users see it, for messages. */
  label(feature: EStructuralFeature): string;
  /** An object's label as users see it, for messages. */
  objectLabel(object: EObject): string;
}

export interface Rule {
  readonly id: string;
  readonly category: string;
  readonly description: string;
  check(object: EObject, reporter: Reporter): void;
  /**
   * Whether the rule finds objects of a list that have the same values of these attributes, so a business key's problem
   * about the same objects isn't shown as well. It doesn't if absent.
   */
  checksKey?(reference: EReference, keys: readonly EAttribute[]): boolean;
}

export const Rule = {
  of(id: string, category: string, description: string, check: (object: EObject, reporter: Reporter) => void): Rule {
    return { id, category, description, check };
  },
};

/** An argument as MessageFormat writes it: a number for the user's locale, anything else as a string. */
function formatArgument(value: unknown): string {
  return typeof value === "number" || typeof value === "bigint"
    ? new Intl.NumberFormat(locale(), { maximumFractionDigits: 3 }).format(value)
    : String(value);
}

/**
 * Formats a message as Java's MessageFormat does: `{0}` is an argument, `''` a quote, and text in
 * single quotes is taken as it is. Numbers are written for the user's locale, grouped and with at
 * most three decimals, as MessageFormat writes them.
 */
export function formatMessage(pattern: string, ...args: unknown[]): string {
  let out = "";
  for (let i = 0; i < pattern.length; i++) {
    const c = pattern[i];
    if (c === "'") {
      if (pattern[i + 1] === "'") {
        out += "'";
        i++;
        continue;
      }
      const end = pattern.indexOf("'", i + 1);
      out += end < 0 ? pattern.slice(i + 1) : pattern.slice(i + 1, end);
      i = end < 0 ? pattern.length : end;
    } else if (c === "{") {
      const end = pattern.indexOf("}", i);
      const index = end < 0 ? NaN : Number(pattern.slice(i + 1, end).trim());
      if (Number.isInteger(index)) {
        const value = args[index];
        out += value === undefined ? `{${index}}` : value === null ? "null" : formatArgument(value);
        i = end;
      } else {
        out += c;
      }
    } else {
      out += c;
    }
  }
  return out;
}

/** A rule's own message, or null if it has none, or it is a key with no usable text. Read only when it is shown, since the model's translations may be loaded after its rules are made. */
function ownMessage(on: EClass | EStructuralFeature, message: string | null): string | null {
  const eClass = on instanceof EClass ? on : on.eContainingClass;
  const text = message === null ? null : modelText(eClass?.ePackage ?? null, message);
  return text !== null && isMessage(text) ? text : null;
}

/** A rule's own message, if it has one, else the catalog's, which is read only now, since the language may have changed. */
function ruleMessage(on: EStructuralFeature, message: string | null, key: TextKey, ...args: unknown[]): string {
  const own = ownMessage(on, message);
  return own !== null ? formatMessage(own, ...args) : msg(key, ...args.map((arg) => arg === null ? "" : formatArgument(arg)));
}

function values(object: EObject, feature: EStructuralFeature): unknown[] {
  const value = knownValue(object, feature);
  if (feature.many) {
    return [...(value as Iterable<unknown>)];
  }
  return value === null || value === undefined ? [] : [value];
}

function requireSingle(feature: EStructuralFeature): void {
  if (feature.many) {
    throw new Error(`${feature.name} is many-valued`);
  }
}

/** A number written out in full, without grouping or an exponent. */
function plain(number: number): string {
  return Number.isInteger(number) ? BigInt(number).toString()
    : number.toLocaleString("en-US", { useGrouping: false, maximumFractionDigits: 20 });
}

/** Offers to set a single-valued attribute to the bound it crossed, when the attribute can hold the bound. */
function rangeFixes(object: EObject, attribute: EAttribute, bound: number, reporter: Reporter): Fix[] {
  const type = attribute.eType;
  if (attribute.many || !attribute.changeable || !(type instanceof EDataType)) {
    return [];
  }
  let value: unknown;
  try {
    value = type.createFromString(plain(bound));
  } catch {
    return [];
  }
  // An int's reading of 0.5, say, isn't the bound.
  return value === null || value === undefined || Number(value) !== bound ? []
    : [Fix.set(msg("validation.setTo", reporter.label(attribute), plain(bound)), object, attribute, value)];
}

/** Rules for common checks, with the desktop's default messages. */
export const Rules = {
  notBlank(id: string, attribute: EAttribute, severity: Severity = "error", message: string | null = null): Rule {
    requireSingle(attribute);
    return Rule.of(id, "Completeness", `Requires ${attribute.name} to have a value.`, (object, reporter) => {
      const value = knownValue(object, attribute);
      if (value === null || value === undefined || String(value).trim() === "") {
        reporter.report(severity, ruleMessage(attribute, message, "rules.notBlank", reporter.label(attribute)), attribute);
      }
    });
  },

  matches(id: string, attribute: EAttribute, regex: RegExp | string, severity: Severity = "error",
    message: string | null = null): Rule {
    const source = typeof regex === "string" ? regex : regex.source;
    const whole = new RegExp(`^(?:${source})$`, typeof regex === "string" ? "u" : regex.flags);
    return Rule.of(id, "Format", `Requires ${attribute.name} to match ${source}.`, (object, reporter) => {
      for (const value of values(object, attribute)) {
        if (!whole.test(String(value))) {
          reporter.report(severity, ruleMessage(attribute, message, "rules.pattern", reporter.label(attribute), value), attribute);
        }
      }
    });
  },

  inRange(id: string, attribute: EAttribute, min: number | null, max: number | null, severity: Severity = "error",
    message: string | null = null): Rule {
    if (min === null && max === null) {
      throw new Error("At least one bound is required");
    }
    if (min !== null && max !== null && min > max) {
      throw new Error(`min ${min} is greater than max ${max}`);
    }
    const text = min === null ? "rules.atMost" : max === null ? "rules.atLeast" : "rules.between";
    return Rule.of(id, "Range", `Requires ${attribute.name} to be within range.`, (object, reporter) => {
      for (const value of values(object, attribute)) {
        const number = typeof value === "bigint" ? Number(value) : typeof value === "number" ? value : Number(value);
        if (Number.isNaN(number)) {
          continue;
        }
        const bound = min !== null && number < min ? min : max !== null && number > max ? max : null;
        if (bound !== null) {
          reporter.report(severity, ruleMessage(attribute, message, text, reporter.label(attribute), value, min, max), attribute,
            rangeFixes(object, attribute, bound, reporter));
        }
      }
    });
  },

  uniqueBy(id: string, reference: EReference, key: EAttribute | ((element: EObject) => unknown),
    severity: Severity = "error", message: string | null = null): Rule {
    if (!reference.many) {
      throw new Error(`${reference.name} is not a many-valued reference`);
    }
    const keyOf = typeof key === "function"
      ? key
      : (element: EObject) => (element.eClass().eAllStructuralFeatures.includes(key) ? knownValue(element, key) : null);
    const rule = Rule.of(id, "Uniqueness", `Requires ${reference.name} to have unique keys.`, (object, reporter) => {
      const counts = new Map<unknown, number>();
      for (const value of values(object, reference)) {
        if (isEObject(value)) {
          const k = keyOf(value);
          if (k !== null && k !== undefined) {
            counts.set(k, (counts.get(k) ?? 0) + 1);
          }
        }
      }
      counts.forEach((count, k) => {
        if (count > 1) {
          reporter.report(severity, ruleMessage(reference, message, "rules.unique", reporter.label(reference), k, count), reference);
        }
      });
    });
    return { ...rule, checksKey: (list, keys) => list === reference && keys.length === 1 && keys[0] === key };
  },

  /**
   * Requires a condition to hold for an object. The message, whose `{0}` is the object's label, is required: a
   * condition doesn't say what to do about it. The problem is shown on `feature`, or on the object if it is null.
   */
  holds(id: string, condition: Condition, feature: EStructuralFeature | null, severity: Severity, message: string): Rule {
    return Rule.of(id, "Consistency", `Requires ${condition.source}.`, (object, reporter) => {
      if (!condition.test(object)) {
        reporter.report(severity, formatMessage(ownMessage(condition.eClass, message) ?? message, reporter.objectLabel(object)), feature);
      }
    });
  },
};

/** Rules for classes; an object is checked by its class's rules and its supertypes'. */
export class RuleRegistry {
  readonly #rules = new Map<EClass, Rule[]>();
  readonly #modelChecks: ModelCheck[] = [];

  add(eClass: EClass, ...rules: Rule[]): this {
    const own = this.#rules.get(eClass) ?? [];
    own.push(...rules);
    this.#rules.set(eClass, own);
    return this;
  }

  remove(eClass: EClass, id: string): boolean {
    const own = this.#rules.get(eClass);
    const index = own?.findIndex((rule) => rule.id === id) ?? -1;
    if (index < 0) {
      return false;
    }
    own!.splice(index, 1);
    return true;
  }

  /** Adds a check of whole models, which runs after the rules. */
  addModelCheck(check: ModelCheck): this {
    this.#modelChecks.push(check);
    return this;
  }

  /** The checks of whole models, in the order they were added. */
  get modelChecks(): readonly ModelCheck[] {
    return this.#modelChecks;
  }

  /** A class's rules: its supertypes' first, then its own. */
  rulesFor(eClass: EClass): Rule[] {
    return [...eClass.eAllSuperTypes, eClass].flatMap((each) => this.#rules.get(each) ?? []);
  }
}

const KEYS = ["notBlank", "pattern", "min", "max", "uniqueBy", "severity", "message"];
/** The feature keys that declare a rule, which can have a severity and message of its own. */
const FEATURE_RULES = ["notBlank", "pattern", "min", "max", "uniqueBy"];
const CLASS_SETTINGS = ["message", "severity", "feature"];
const RULE_NAME = /^[\p{L}_][\p{L}\p{N}_]*$/u;
const SEVERITIES: Record<string, Severity> = { error: "error", warning: "warning", info: "info" };
const NUMERIC = /^(byte|short|int|long|float|double|java\.lang\.(Byte|Short|Integer|Long|Float|Double)|java\.math\.Big(Decimal|Integer))$/;

/** Reads the rules a model declares in its validation annotations. */
export const ModelRules = {
  /**
   * The rules of every class of the packages.
   * @throws Error listing every badly declared rule
   */
  registry(...packages: EPackage[]): RuleRegistry {
    const registry = new RuleRegistry();
    const problems: string[] = [];
    for (const ePackage of packages) {
      for (const classifier of ePackage.eClassifiers) {
        if (classifier instanceof EClass) {
          const result = ModelRules.read(classifier);
          problems.push(...result.problems);
          if (result.rules.length > 0) {
            registry.add(classifier, ...result.rules);
          }
        }
      }
    }
    if (problems.length > 0) {
      throw new Error(problems.join("\n"));
    }
    return registry;
  },

  /**
   * The rules a class's own features declare, then the class's own, and what is wrong with any declaration. A rule
   * with a mistake is left out.
   */
  read(eClass: EClass): { rules: Rule[]; problems: string[] } {
    const rules: Rule[] = [];
    const problems: string[] = [];
    for (const feature of eClass.eStructuralFeatures) {
      if (feature.getEAnnotation(VALIDATION_SOURCE) !== null) {
        readFeature(feature, new Details(`${eClass.name}.${feature.name}`, feature, problems), rules);
      }
    }
    if (eClass.getEAnnotation(VALIDATION_SOURCE) !== null) {
      readClass(eClass, new Details(eClass.name ?? "", eClass, problems), rules);
    }
    return { rules, problems };
  },
};

function ruleId(feature: EStructuralFeature, kind: string): string {
  const owner = feature.eContainingClass!;
  return `${owner.ePackage?.nsPrefix}.${owner.name}.${feature.name}.${kind}`;
}

function isNumber(text: string | null): boolean {
  return text === null || /^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/.test(text);
}

/** What stops one rule from being read. */
class Mistake extends Error {}

/** An annotation's details, in order, and where to report mistakes in them. */
class Details {
  readonly where: string;
  readonly problems: string[];
  readonly #values = new Map<string, string | null>();

  constructor(where: string, element: EModelElement, problems: string[]) {
    this.where = where;
    this.problems = problems;
    for (const entry of items(element.getEAnnotation(VALIDATION_SOURCE)!.eGet("details"))) {
      const value = (entry as EObject).eGet("value");
      this.#values.set(String((entry as EObject).eGet("key")), typeof value === "string" ? value : null);
    }
  }

  get keys(): string[] {
    return [...this.#values.keys()];
  }

  has(key: string): boolean {
    return this.#values.has(key);
  }

  get(key: string): string | null {
    return this.#values.get(key) ?? null;
  }

  trimmed(key: string): string | null {
    return this.get(key)?.trim() || null;
  }

  /** Reads one rule, reporting the mistake that stops it, if any. */
  read(rule: () => void): void {
    try {
      rule();
    } catch (e) {
      if (!(e instanceof Mistake)) {
        throw e;
      }
      const problem = this.where + e.message;
      if (!this.problems.includes(problem)) { // a severity or message that several rules share
        this.problems.push(problem);
      }
    }
  }

  /** The key of what one rule says of itself under any of its keys, else of what all of them share. */
  #keyOf(setting: string, rule: string[]): string {
    let own: string | null = null;
    for (const key of rule) {
      const candidate = `${key}.${setting}`;
      if (this.trimmed(candidate) === null) {
        continue;
      }
      if (own !== null && this.get(own) !== this.get(candidate)) {
        throw new Mistake(`: ${own} and ${candidate} are about one rule, and differ.`);
      }
      own = candidate;
    }
    return own ?? setting;
  }

  severity(...rule: string[]): Severity {
    const key = this.#keyOf("severity", rule);
    const text = this.trimmed(key);
    if (text === null) {
      return "error";
    }
    const known = SEVERITIES[text.toLowerCase()];
    if (known === undefined) {
      throw new Mistake(`: ${key} must be error, warning or info, not '${text}'.`);
    }
    return known;
  }

  message(...rule: string[]): string | null {
    const key = this.#keyOf("message", rule);
    const text = this.trimmed(key) === null ? null : this.get(key);
    if (text !== null && !isMessage(text)) {
      throw new Mistake(`: ${key} '${text}' has a '{' that no number follows; its arguments are {0} and so on.`);
    }
    return text;
  }
}

function readClass(eClass: EClass, details: Details, rules: Rule[]): void {
  for (const key of details.keys) {
    const dot = key.indexOf(".");
    if (dot < 0) {
      details.read(() => rules.push(conditionRule(eClass, key, details)));
      continue;
    }
    const name = key.slice(0, dot);
    const setting = key.slice(dot + 1);
    if (!CLASS_SETTINGS.includes(setting)) {
      details.problems.push(`${details.where}.${name}: unknown setting '${setting}'. A rule's settings: ${
        CLASS_SETTINGS.join(", ")}.`);
    } else if (!details.has(name)) {
      details.problems.push(`${details.where}.${name}: there is no rule '${name}' for ${key}.`);
    }
  }
}

function conditionRule(eClass: EClass, name: string, details: Details): Rule {
  if (CLASS_SETTINGS.includes(name)) {
    throw new Mistake(`: '${name}' on a class needs its rule's name first, as in 'known.${name}'.`);
  }
  if (!RULE_NAME.test(name)) {
    throw new Mistake(`: '${name}' can't be a rule's name; use letters, digits and '_'.`);
  }
  let condition: Condition;
  try {
    condition = Condition.parse(eClass, details.get(name) ?? "", false);
  } catch (e) {
    throw new Mistake(`.${name}: ${(e as Error).message}.`);
  }
  const on = details.trimmed(`${name}.feature`);
  const feature = on === null ? null : eClass.getEStructuralFeature(on);
  if (on !== null && feature === null) {
    throw new Mistake(`.${name}: ${eClass.name} has no feature '${on}' to show the problem on.`);
  }
  if (details.trimmed(`${name}.message`) === null) {
    throw new Mistake(`.${name}: needs ${name}.message, to say what to do about it.`);
  }
  return Rules.holds(`${eClass.ePackage?.nsPrefix}.${eClass.name}.${name}`, condition, feature, details.severity(name),
    details.message(name)!);
}

function readFeature(feature: EStructuralFeature, details: Details, rules: Rule[]): void {
  for (const key of details.keys) {
    const dot = key.indexOf(".");
    const rule = dot < 0 ? key : key.slice(0, dot);
    const setting = dot < 0 ? null : key.slice(dot + 1);
    if (setting === null ? !KEYS.includes(key)
      : !FEATURE_RULES.includes(rule) || (setting !== "severity" && setting !== "message")) {
      details.problems.push(`${details.where}: unknown validation key '${key}'. Known keys: ${[...KEYS].sort().join(", ")}.`);
    } else if (setting !== null && !details.has(rule)) {
      details.problems.push(`${details.where}: there is no ${rule} for ${key}.`);
    }
  }
  const notBlank = details.trimmed("notBlank");
  if (notBlank !== null) {
    details.read(() => {
      if (!/^(true|false)$/i.test(notBlank)) {
        throw new Mistake(`: notBlank must be true or false, not '${notBlank}'.`);
      }
      if (notBlank.toLowerCase() === "true") {
        if (!(feature instanceof EAttribute) || feature.many) {
          throw new Mistake(": notBlank applies only to single-valued attributes.");
        }
        rules.push(Rules.notBlank(ruleId(feature, "notBlank"), feature, details.severity("notBlank"),
          details.message("notBlank")));
      }
    });
  }
  const pattern = details.get("pattern");
  if (pattern !== null) {
    details.read(() => {
      if (!(feature instanceof EAttribute)) {
        throw new Mistake(": pattern applies only to attributes.");
      }
      const severity = details.severity("pattern");
      const message = details.message("pattern");
      try {
        rules.push(Rules.matches(ruleId(feature, "pattern"), feature, pattern, severity, message));
      } catch (e) {
        throw new Mistake(`: pattern is not a valid regular expression: ${(e as Error).message}.`);
      }
    });
  }
  const min = details.trimmed("min");
  const max = details.trimmed("max");
  if (min !== null || max !== null) {
    details.read(() => {
      const type = feature instanceof EAttribute ? feature.eAttributeType : null;
      if (!(type instanceof EDataType) || !NUMERIC.test(type.instanceClassName ?? "")) {
        throw new Mistake(": min and max apply only to numeric attributes.");
      }
      if (!isNumber(min) || !isNumber(max)) {
        throw new Mistake(": min and max must be numbers.");
      }
      if (min !== null && max !== null && Number(min) > Number(max)) {
        throw new Mistake(`: min ${min} is greater than max ${max}.`);
      }
      rules.push(Rules.inRange(ruleId(feature, "range"), feature as EAttribute, min === null ? null : Number(min),
        max === null ? null : Number(max), details.severity("min", "max"), details.message("min", "max")));
    });
  }
  const uniqueBy = details.trimmed("uniqueBy");
  if (uniqueBy !== null) {
    details.read(() => {
      if (!(feature instanceof EReference) || !feature.many) {
        throw new Mistake(": uniqueBy applies only to many-valued references.");
      }
      const target = feature.eReferenceType;
      const key = target === null ? null : target.getEStructuralFeature(uniqueBy);
      if (!(key instanceof EAttribute) || key.many) {
        throw new Mistake(`: uniqueBy must name a single-valued attribute of ${
          target === null ? "the referenced class" : target.name
        }, not '${uniqueBy}'.`);
      }
      rules.push(Rules.uniqueBy(ruleId(feature, "unique"), feature, key, details.severity("uniqueBy"),
        details.message("uniqueBy")));
    });
  }
}

export interface ValidatorOptions {
  readonly rules?: RuleRegistry;
  readonly presentation?: Presentation;
  /** Whether Sapwood's structural checks run: multiplicities, proxies, opposites, IDs and keys. On by default. */
  readonly structural?: boolean;
  /**
   * What business keys objects have, checked with the structural checks and in place of Sapwood's own check of `eKeys`; by
   * default as the model says. A document with `keySettings` uses its own.
   */
  readonly keyPolicies?: EDocumentKeyPolicies;
}

/** Checks an object and everything it contains. */
export class Validator {
  readonly rules: RuleRegistry;
  readonly presentation: Presentation;
  readonly keyPolicies: EDocumentKeyPolicies;
  readonly #structural: boolean;

  constructor(options: ValidatorOptions = {}) {
    this.rules = options.rules ?? new RuleRegistry();
    this.presentation = options.presentation ?? Presentation.fromAnnotations();
    this.keyPolicies = options.keyPolicies ?? new EDocumentKeyPolicies();
    this.#structural = options.structural ?? true;
  }

  /** A validator with the rules the packages declare in annotations. */
  static fromAnnotations(packages: EPackage[], options: Omit<ValidatorOptions, "rules"> = {}): Validator {
    return new Validator({ ...options, rules: ModelRules.registry(...packages) });
  }

  /**
   * The problems of an object and every object it contains. A large model is checked a slice at a time, so that a page
   * stays usable meanwhile.
   *
   * @param keyPolicies the business keys to check, if not the validator's own
   * @param isOutdated whether the problems are no longer wanted, as the model has changed; what was found by then is returned
   */
  async validate(root: EObject, keyPolicies: EDocumentKeyPolicies = this.keyPolicies, isOutdated = () => false): Promise<Problem[]> {
    const problems: Problem[] = [];
    const slices = new Slices();
    /** Waits for the next slice when this one is over; returns whether to go on. */
    const goOn = async () => {
      if (slices.isOver) {
        await slices.next();
        return !isOutdated();
      }
      return true;
    };
    const objects = [root, ...root.eAllContents()];
    if (this.#structural) {
      const diagnostician = new Diagnostician(new ValidatorRegistry());
      for (let i = 0; i < objects.length; i += AT_ONCE) {
        collectDiagnostics(await diagnostician.validate(new Part(objects.slice(i, i + AT_ONCE))), keyPolicies, problems);
        if (!await goOn()) {
          return problems;
        }
      }
      problems.push(...new KeyProblems(keyPolicies, this.presentation, (eClass) => this.rules.rulesFor(eClass),
        (object) => this.#objectLabel(object)).find(root));
    }
    for (const object of objects) {
      if (!await goOn()) {
        return problems;
      }
      problems.push(...this.check(object));
    }
    for (const check of this.rules.modelChecks) {
      if (!await goOn()) {
        return problems;
      }
      problems.push(...check(root));
    }
    return problems;
  }

  /** The problems the rules find on one object, without structural checks. */
  check(object: EObject): Problem[] {
    const problems: Problem[] = [];
    for (const rule of this.rules.rulesFor(object.eClass())) {
      const reporter: Reporter = {
        object,
        report: (severity, message, feature = null, fixes = []) =>
          problems.push({ severity, message, object, feature: feature ?? null, rule: rule.id, fixes }),
        label: (feature) => this.presentation.nameOf(feature),
        objectLabel: (other) => this.#objectLabel(other),
      };
      try {
        rule.check(object, reporter);
      } catch (e) {
        problems.push({
          severity: "error",
          message: `${rule.id} failed: ${e instanceof Error ? e.message : String(e)}`,
          object,
          feature: null,
          rule: rule.id,
        });
      }
    }
    return problems;
  }

  /** An object's label, or its class's name if that is blank, as in the desktop's messages. */
  #objectLabel(object: EObject): string {
    const label = this.presentation.labelText(object);
    return label.trim() === "" ? this.presentation.explicitName(object.eClass()) ?? humanize(object.eClass().name ?? "") : label;
  }
}

/** How many objects Sapwood checks at once. */
const AT_ONCE = 50;

/**
 * An object that passes for one containing some others, for Sapwood's check, which goes through an object and all its
 * contents: this way it does so a part at a time. It has no features of its own, so nothing is wrong with it.
 */
class Part extends BasicEObject {
  readonly #objects: readonly EObject[];

  constructor(objects: readonly EObject[]) {
    super(EcorePackage.getEClassifier("EObject") as EClass);
    this.#objects = objects;
  }

  override eAllContents(): IterableIterator<EObject> {
    return this.#objects.values();
  }
}

function collectDiagnostics(diagnostic: Diagnostic, keyPolicies: EDocumentKeyPolicies, into: Problem[]): void {
  for (const child of diagnostic.children) {
    const [object, feature] = child.data;
    const replaced = child.source === ECORE_DIAGNOSTIC_SOURCE && child.code === EObjectDiagnosticCode.KEY_NOT_UNIQUE
      && feature instanceof EReference && replacesStructuralCheck(keyPolicies, feature);
    if (child.severity !== "ok" && child.severity !== "cancel" && isEObject(object) && !replaced) {
      into.push({
        severity: child.severity,
        message: child.message,
        object,
        feature: feature instanceof EAttribute || feature instanceof EReference ? feature : null,
        rule: null,
      });
    }
    collectDiagnostics(child, keyPolicies, into);
  }
}

/**
 * The problems of a model, kept by object, with each object's severity rolled up from what it
 * contains, as the navigator shows it. Validate again after a change, as a document does after each command:
 * that checks the whole model, so a rule that reads other objects is never out of date. Listeners hear each result.
 */
export class ProblemTracker {
  readonly validator: Validator;
  /** The business keys it checks. */
  readonly keyPolicies: EDocumentKeyPolicies;
  #problems: Problem[] = [];
  #byObject = new Map<EObject, Problem[]>();
  #rolledUp = new Map<EObject, Severity>();
  readonly #listeners = new Set<(tracker: ProblemTracker) => void>();

  constructor(validator: Validator, keyPolicies: EDocumentKeyPolicies = validator.keyPolicies) {
    this.validator = validator;
    this.keyPolicies = keyPolicies;
  }

  /** Validates the roots and everything they contain, replacing what was found before. */
  validate(...roots: EObject[]): Promise<readonly Problem[]> {
    return this.validateUnless(() => false, ...roots);
  }

  /** As {@link validate}, but gives up, keeping what was found before, once `isOutdated` says that the model has changed. */
  async validateUnless(isOutdated: () => boolean, ...roots: EObject[]): Promise<readonly Problem[]> {
    const found: Problem[] = [];
    for (const root of roots) {
      found.push(...await this.validator.validate(root, this.keyPolicies, isOutdated));
      if (isOutdated()) {
        return this.#problems;
      }
    }
    this.#set(found);
    return this.#problems;
  }

  get problems(): readonly Problem[] {
    return this.#problems;
  }

  /** An object's own problems. */
  problemsOf(object: EObject): readonly Problem[] {
    return this.#byObject.get(object) ?? [];
  }

  /** The worst problem about one feature of an object, or null. */
  problem(object: EObject, feature: EStructuralFeature): Problem | null {
    let worst: Problem | null = null;
    for (const problem of this.problemsOf(object)) {
      if (problem.feature === feature && (worst === null || RANK[problem.severity] > RANK[worst.severity])) {
        worst = problem;
      }
    }
    return worst;
  }

  /** The worst severity of an object's problems and those of everything it contains, or null. */
  severityOf(object: EObject): Severity | null {
    return this.#rolledUp.get(object) ?? null;
  }

  count(severity: Severity): number {
    return this.#problems.filter((problem) => problem.severity === severity).length;
  }

  /** Listens for each new result; returns a function that stops listening. */
  onChange(listener: (tracker: ProblemTracker) => void): () => void {
    this.#listeners.add(listener);
    return () => this.#listeners.delete(listener);
  }

  clear(): void {
    this.#set([]);
  }

  #set(problems: Problem[]): void {
    this.#problems = problems;
    this.#byObject = new Map();
    this.#rolledUp = new Map();
    for (const problem of problems) {
      const own = this.#byObject.get(problem.object) ?? [];
      own.push(problem);
      this.#byObject.set(problem.object, own);
      for (let object: EObject | null = problem.object; object !== null; object = object.eContainer()) {
        this.#rolledUp.set(object, worse(this.#rolledUp.get(object) ?? null, problem.severity)!);
      }
    }
    for (const listener of this.#listeners) {
      listener(this);
    }
  }
}
