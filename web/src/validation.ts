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
 * in the validation annotation (notBlank, pattern, min and max, uniqueBy) and rules in code, and a
 * tracker that keeps an object's problems and rolls severities up to its containers.
 */

import {
  EAttribute,
  EClass,
  EDataType,
  EPackage,
  EReference,
  type EObject,
  type EStructuralFeature,
} from "@emf-sapwood/core";
import { Diagnostician, ValidatorRegistry, type Diagnostic } from "@emf-sapwood/validation";

import { annotation, items } from "./annotations.ts";
import { isEObject } from "./path.ts";
import { Presentation } from "./presentation.ts";

/** The source of validation annotations on features. */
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
  /** The rule's ID, or null for Sapwood's structural checks. */
  readonly rule: string | null;
}

/**
 * Checks a whole model at once, for what a rule about one object can't see, such as an existing checker that reads a
 * model from its root. Each problem is shown on the object it names. Prefer rules where they are enough.
 */
export type ModelCheck = (root: EObject) => readonly Problem[];

/** What a rule reports through. */
export interface Reporter {
  readonly object: EObject;
  report(severity: Severity, message: string, feature?: EStructuralFeature | null): void;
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
}

export const Rule = {
  of(id: string, category: string, description: string, check: (object: EObject, reporter: Reporter) => void): Rule {
    return { id, category, description, check };
  },
};

/** An argument as MessageFormat writes it: a number for the user's locale, anything else as a string. */
function formatArgument(value: unknown): string {
  return typeof value === "number" || typeof value === "bigint"
    ? new Intl.NumberFormat(undefined, { maximumFractionDigits: 3 }).format(value)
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

function values(object: EObject, feature: EStructuralFeature): unknown[] {
  const value = object.eGet(feature);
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

/** Rules for common checks, with the desktop's default messages. */
export const Rules = {
  notBlank(id: string, attribute: EAttribute, severity: Severity = "error", message: string | null = null): Rule {
    requireSingle(attribute);
    const pattern = message ?? "{0} must not be blank.";
    return Rule.of(id, "Completeness", `Requires ${attribute.name} to have a value.`, (object, reporter) => {
      const value = object.eGet(attribute);
      if (value === null || value === undefined || String(value).trim() === "") {
        reporter.report(severity, formatMessage(pattern, reporter.label(attribute)), attribute);
      }
    });
  },

  matches(id: string, attribute: EAttribute, regex: RegExp | string, severity: Severity = "error",
    message: string | null = null): Rule {
    const source = typeof regex === "string" ? regex : regex.source;
    const whole = new RegExp(`^(?:${source})$`, typeof regex === "string" ? "u" : regex.flags);
    const pattern = message ?? "{0} ''{1}'' is not in the expected format.";
    return Rule.of(id, "Format", `Requires ${attribute.name} to match ${source}.`, (object, reporter) => {
      for (const value of values(object, attribute)) {
        if (!whole.test(String(value))) {
          reporter.report(severity, formatMessage(pattern, reporter.label(attribute), value), attribute);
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
    const pattern = message ?? (min === null
      ? "{0} must be at most {3}; it is {1}."
      : max === null
      ? "{0} must be at least {2}; it is {1}."
      : "{0} must be between {2} and {3}; it is {1}.");
    return Rule.of(id, "Range", `Requires ${attribute.name} to be within range.`, (object, reporter) => {
      for (const value of values(object, attribute)) {
        const number = typeof value === "bigint" ? Number(value) : typeof value === "number" ? value : Number(value);
        if (Number.isNaN(number)) {
          continue;
        }
        if ((min !== null && number < min) || (max !== null && number > max)) {
          reporter.report(severity, formatMessage(pattern, reporter.label(attribute), value, min, max), attribute);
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
      : (element: EObject) => (element.eClass().eAllStructuralFeatures.includes(key) ? element.eGet(key) : null);
    const pattern = message ?? "{0}: ''{1}'' is used {2} times; it must be unique.";
    return Rule.of(id, "Uniqueness", `Requires ${reference.name} to have unique keys.`, (object, reporter) => {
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
          reporter.report(severity, formatMessage(pattern, reporter.label(reference), k, count), reference);
        }
      });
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

  /** The rules a class's own features declare, and what is wrong with any declaration. */
  read(eClass: EClass): { rules: Rule[]; problems: string[] } {
    const rules: Rule[] = [];
    const problems: string[] = [];
    for (const feature of eClass.eStructuralFeatures) {
      const found = feature.getEAnnotation(VALIDATION_SOURCE);
      if (found !== null) {
        const keys = items(found.eGet("details")).map((entry) => String((entry as EObject).eGet("key")));
        readFeature(feature, (key) => annotation(feature, VALIDATION_SOURCE, key), keys, rules, problems);
      }
    }
    return { rules, problems };
  },
};

function ruleId(feature: EStructuralFeature, kind: string): string {
  const owner = feature.eContainingClass!;
  return `${owner.ePackage?.nsPrefix}.${owner.name}.${feature.name}.${kind}`;
}

function trimmed(text: string | null): string | null {
  return text === null || text.trim() === "" ? null : text.trim();
}

function isNumber(text: string | null): boolean {
  return text === null || /^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/.test(text);
}

function readFeature(feature: EStructuralFeature, get: (key: string) => string | null, keys: string[], rules: Rule[],
  problems: string[]): void {
  const where = `${feature.eContainingClass?.name}.${feature.name}`;
  for (const key of keys) {
    if (!KEYS.includes(key)) {
      problems.push(`${where}: unknown validation key '${key}'. Known keys: ${[...KEYS].sort().join(", ")}.`);
    }
  }
  let severity: Severity = "error";
  const severityText = trimmed(get("severity"));
  if (severityText !== null) {
    const known = SEVERITIES[severityText.toLowerCase()];
    if (known === undefined) {
      problems.push(`${where}: severity must be error, warning or info, not '${severityText}'.`);
      return;
    }
    severity = known;
  }
  const message = get("message");
  const notBlank = trimmed(get("notBlank"));
  if (notBlank !== null) {
    if (!/^(true|false)$/i.test(notBlank)) {
      problems.push(`${where}: notBlank must be true or false, not '${notBlank}'.`);
    } else if (notBlank.toLowerCase() === "true") {
      if (!(feature instanceof EAttribute) || feature.many) {
        problems.push(`${where}: notBlank applies only to single-valued attributes.`);
      } else {
        rules.push(Rules.notBlank(ruleId(feature, "notBlank"), feature, severity, message));
      }
    }
  }
  const pattern = get("pattern");
  if (pattern !== null) {
    if (!(feature instanceof EAttribute)) {
      problems.push(`${where}: pattern applies only to attributes.`);
    } else {
      try {
        rules.push(Rules.matches(ruleId(feature, "pattern"), feature, pattern, severity, message));
      } catch (e) {
        problems.push(`${where}: pattern is not a valid regular expression: ${(e as Error).message}.`);
      }
    }
  }
  const min = trimmed(get("min"));
  const max = trimmed(get("max"));
  if (min !== null || max !== null) {
    const type = feature instanceof EAttribute ? feature.eAttributeType : null;
    if (!(type instanceof EDataType) || !NUMERIC.test(type.instanceClassName ?? "")) {
      problems.push(`${where}: min and max apply only to numeric attributes.`);
    } else if (!isNumber(min) || !isNumber(max)) {
      problems.push(`${where}: min and max must be numbers.`);
    } else if (min !== null && max !== null && Number(min) > Number(max)) {
      problems.push(`${where}: min ${min} is greater than max ${max}.`);
    } else {
      rules.push(Rules.inRange(ruleId(feature, "range"), feature as EAttribute,
        min === null ? null : Number(min), max === null ? null : Number(max), severity, message));
    }
  }
  const uniqueBy = trimmed(get("uniqueBy"));
  if (uniqueBy !== null) {
    if (!(feature instanceof EReference) || !feature.many) {
      problems.push(`${where}: uniqueBy applies only to many-valued references.`);
    } else {
      const target = feature.eReferenceType;
      const key = target === null ? null : target.getEStructuralFeature(uniqueBy);
      if (!(key instanceof EAttribute) || key.many) {
        problems.push(`${where}: uniqueBy must name a single-valued attribute of ${
          target === null ? "the referenced class" : target.name
        }, not '${uniqueBy}'.`);
      } else {
        rules.push(Rules.uniqueBy(ruleId(feature, "unique"), feature, key, severity, message));
      }
    }
  }
}

export interface ValidatorOptions {
  readonly rules?: RuleRegistry;
  readonly presentation?: Presentation;
  /** Whether Sapwood's structural checks run: multiplicities, proxies, opposites, IDs and keys. On by default. */
  readonly structural?: boolean;
}

/** Checks an object and everything it contains. */
export class Validator {
  readonly rules: RuleRegistry;
  readonly presentation: Presentation;
  readonly #structural: boolean;

  constructor(options: ValidatorOptions = {}) {
    this.rules = options.rules ?? new RuleRegistry();
    this.presentation = options.presentation ?? Presentation.fromAnnotations();
    this.#structural = options.structural ?? true;
  }

  /** A validator with the rules the packages declare in annotations. */
  static fromAnnotations(packages: EPackage[], options: Omit<ValidatorOptions, "rules"> = {}): Validator {
    return new Validator({ ...options, rules: ModelRules.registry(...packages) });
  }

  /** The problems of an object and every object it contains. */
  async validate(root: EObject): Promise<Problem[]> {
    const problems: Problem[] = [];
    if (this.#structural) {
      const diagnostic = await new Diagnostician(new ValidatorRegistry()).validate(root);
      collectDiagnostics(diagnostic, problems);
    }
    for (const object of [root, ...root.eAllContents()]) {
      problems.push(...this.check(object));
    }
    for (const check of this.rules.modelChecks) {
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
        report: (severity, message, feature = null) =>
          problems.push({ severity, message, object, feature: feature ?? null, rule: rule.id }),
        label: (feature) => this.presentation.nameOf(feature),
        objectLabel: (other) => this.presentation.labelText(other),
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
}

function collectDiagnostics(diagnostic: Diagnostic, into: Problem[]): void {
  for (const child of diagnostic.children) {
    const [object, feature] = child.data;
    if (child.severity !== "ok" && child.severity !== "cancel" && isEObject(object)) {
      into.push({
        severity: child.severity,
        message: child.message,
        object,
        feature: feature instanceof EAttribute || feature instanceof EReference ? feature : null,
        rule: null,
      });
    }
    collectDiagnostics(child, into);
  }
}

/**
 * The problems of a model, kept by object, with each object's severity rolled up from what it
 * contains, as the navigator shows it. Validate again after a change; listeners hear each result.
 */
export class ProblemTracker {
  readonly validator: Validator;
  #problems: Problem[] = [];
  #byObject = new Map<EObject, Problem[]>();
  #rolledUp = new Map<EObject, Severity>();
  readonly #listeners = new Set<(tracker: ProblemTracker) => void>();

  constructor(validator: Validator) {
    this.validator = validator;
  }

  /** Validates the roots and everything they contain, replacing what was found before. */
  async validate(...roots: EObject[]): Promise<readonly Problem[]> {
    const found: Problem[] = [];
    for (const root of roots) {
      found.push(...await this.validator.validate(root));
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
