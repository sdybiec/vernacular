// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The navigator's order and filters, as the desktop's TreeOrder and TreeFilter.
import { EEnumLiteral, type EClass, type EObject } from "@emf-sapwood/core";
import { Condition } from "./condition.ts";
import { ModelPath } from "./path.ts";
import { perLocale } from "./texts.ts";

const collator = perLocale((locale) => new Intl.Collator(locale, { sensitivity: "accent" }));

/** An order for the values of a many-valued reference: `label`, or a path, either followed by `descending`. */
export class TreeOrder {
  /** The text it was read from, or null for an order in code. */
  readonly source: string | null;
  /** Whether values are ordered by their labels. */
  readonly byLabel: boolean;
  /** The paths, from a value, that the order reads. */
  readonly paths: readonly ModelPath[];
  readonly descending: boolean;
  readonly #compare: ((a: EObject, b: EObject) => number) | null;
  readonly #key: ((object: EObject) => unknown) | null;

  private constructor(
    source: string | null,
    byLabel: boolean,
    paths: readonly ModelPath[],
    compare: ((a: EObject, b: EObject) => number) | null,
    descending: boolean,
    key: ((object: EObject) => unknown) | null = null,
  ) {
    this.#key = key;
    this.source = source;
    this.byLabel = byLabel;
    this.paths = paths;
    this.#compare = compare;
    this.descending = descending;
  }

  /**
   * Reads an order for values of a class. Text is compared as people read it, ignoring case; missing values come
   * last.
   * @throws Error naming the problem
   */
  static parse(eClass: EClass, spec: string | null): TreeOrder {
    let text = (spec ?? "").trim();
    let descending = false;
    if (text.endsWith(" descending")) {
      descending = true;
      text = text.slice(0, -" descending".length).trim();
    } else if (text.endsWith(" ascending")) {
      text = text.slice(0, -" ascending".length).trim();
    }
    if (text === "") {
      throw new Error(`Order for ${eClass.name}: expected 'label' or a path, optionally followed by 'descending'`);
    }
    if (text === "label") {
      return new TreeOrder((spec ?? "").trim(), true, [], null, descending);
    }
    let path: ModelPath;
    try {
      path = ModelPath.parse(eClass, text);
    } catch (e) {
      throw new Error(`Order for ${eClass.name}: ${(e as Error).message}`, { cause: e });
    }
    const first = (object: EObject) => path.reach(object)[0] ?? null;
    return new TreeOrder((spec ?? "").trim(), false, [path], (a, b) => compareValues(first(a), first(b)), descending, first);
  }

  /** An order computed in code, reading `paths` from a value, such as `"due"`. */
  static of(eClass: EClass, compare: (a: EObject, b: EObject) => number, ...paths: string[]): TreeOrder {
    return new TreeOrder(null, false, paths.map((each) => ModelPath.parse(eClass, each)), compare, false);
  }

  /** A copy of `values` in this order; equal values keep their model order. */
  sort(values: readonly EObject[], label: (object: EObject) => string): EObject[] {
    const order = this.byLabel ? (a: EObject, b: EObject) => compareValues(label(a), label(b)) : this.#compare!;
    return [...values].sort(this.descending ? (a, b) => order(b, a) : order);
  }

  /** @internal Whether code compares the objects themselves, rather than what {@link keyOf} gives. */
  get comparesObjects(): boolean {
    return !this.byLabel && this.#key === null;
  }

  /** @internal What a value is ordered by, or null if code compares the objects. */
  keyOf(object: EObject, label: (object: EObject) => string): unknown {
    return this.byLabel ? label(object) : this.#key?.(object) ?? null;
  }

  /** @internal */
  compareKeys(a: unknown, b: unknown): number {
    return this.descending ? compareValues(b, a) : compareValues(a, b);
  }

  /** @internal */
  compareObjects(a: EObject, b: EObject): number {
    return this.descending ? this.#compare!(b, a) : this.#compare!(a, b);
  }

  toString(): string {
    return this.source ?? "code";
  }
}

/** Compares two values: missing last, text as people read it, enumeration values by their order. */
export function compareValues(a: unknown, b: unknown): number {
  if (a === null || a === undefined || b === null || b === undefined) {
    return a === null || a === undefined ? (b === null || b === undefined ? 0 : 1) : -1;
  }
  if (typeof a === "string" && typeof b === "string") {
    return collator().compare(a, b);
  }
  if (a instanceof EEnumLiteral && b instanceof EEnumLiteral) {
    return a.value - b.value;
  }
  if ((typeof a === "number" || typeof a === "bigint") && (typeof b === "number" || typeof b === "bigint")) {
    return a < b ? -1 : a > b ? 1 : 0;
  }
  if (typeof a === "boolean" && typeof b === "boolean") {
    return Number(a) - Number(b);
  }
  if (a instanceof Date && b instanceof Date) {
    return a.getTime() - b.getTime();
  }
  const compareTo = (a as { compareTo?: (other: unknown) => number }).compareTo;
  if (typeof compareTo === "function" && Object.getPrototypeOf(a) === Object.getPrototypeOf(b)) {
    return compareTo.call(a, b);
  }
  return collator().compare(String(a), String(b));
}

/** A filter the user turns on or off in the navigator, hiding the objects of a class its condition holds for. */
export class TreeFilter {
  readonly name: string;
  readonly eClass: EClass;
  readonly condition: (object: EObject) => boolean;
  /** The paths the condition reads, so the tree is filtered again when a value on one changes. */
  readonly paths: readonly ModelPath[];
  /** Whether the filter is on until the user turns it off. */
  readonly on: boolean;

  constructor(name: string, eClass: EClass, condition: (object: EObject) => boolean, paths: readonly ModelPath[], on: boolean) {
    if (name.trim() === "") {
      throw new Error("A filter needs a name");
    }
    this.name = name;
    this.eClass = eClass;
    this.condition = condition;
    this.paths = [...paths];
    this.on = on;
  }

  /**
   * A filter hiding objects of `eClass` that `condition` holds for.
   * @throws Error if the condition is wrong
   */
  static when(name: string, eClass: EClass, condition: string, on = false): TreeFilter {
    const parsed = Condition.parse(eClass, condition);
    return new TreeFilter(name, eClass, (object) => parsed.test(object), parsed.paths, on);
  }

  /**
   * Reads filters separated by `;`, each `NAME when CONDITION [on]`, as a presentation annotation gives them.
   * @throws Error if one is wrong; the message starts with it
   */
  static parseList(eClass: EClass, spec: string): TreeFilter[] {
    const filters: TreeFilter[] = [];
    for (const raw of spec.split(";")) {
      const entry = raw.trim();
      if (entry === "") {
        continue;
      }
      const when = entry.indexOf(" when ");
      if (when < 0) {
        throw new Error(`In '${entry}', expected NAME when CONDITION [on]`);
      }
      let condition = entry.slice(when + " when ".length).trim();
      const on = condition.endsWith(" on") || condition === "on";
      if (on) {
        condition = condition.slice(0, -2).trim();
      }
      try {
        filters.push(TreeFilter.when(entry.slice(0, when).trim(), eClass, condition, on));
      } catch (e) {
        throw new Error(`In '${entry}', ${(e as Error).message}`, { cause: e });
      }
    }
    return filters;
  }

  /** Whether the filter hides `object`. */
  hides(object: EObject): boolean {
    return this.eClass.isSuperTypeOf(object.eClass()) && this.condition(object);
  }
}
