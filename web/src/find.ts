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
 * Finding objects in a document or a subtree, as the desktop's Finder does: by text in labels and
 * values as shown, or by a condition, as decorators use. Applications add search providers in code.
 */

import { EEnum, type EAttribute, type EClass, type EFactory, type EObject } from "@emf-sapwood/core";

import { isFeatureMap } from "./feature-maps.ts";
import { Condition } from "./condition.ts";
import type { Presentation } from "./presentation.ts";
import { runAtOnce } from "./slices.ts";
import { msg } from "./texts.ts";

/** What to find: text, a condition, or a test in code. */
export class FindQuery {
  /** The text to find, trimmed and in lower case, or null for a condition. */
  readonly text: string | null;
  /** The condition's text, or null. */
  readonly conditionText: string | null;
  readonly #predicate: ((object: EObject) => boolean) | null;
  readonly #conditions = new Map<EClass, Condition | null>();

  private constructor(text: string | null, conditionText: string | null, predicate: ((object: EObject) => boolean) | null) {
    this.text = text;
    this.conditionText = conditionText;
    this.#predicate = predicate;
  }

  /** Finds objects whose label or a value as shown contains the text, ignoring case. */
  static text(text: string): FindQuery {
    if (text.trim() === "") {
      throw new Error(msg("find.nothing"));
    }
    return new FindQuery(text.trim().toLowerCase(), null, null);
  }

  /** Finds objects that meet a condition, such as `not lost` or `any books: overdue`. */
  static condition(condition: string): FindQuery {
    if (condition.trim() === "") {
      throw new Error(msg("find.noCondition"));
    }
    return new FindQuery(null, condition.trim(), null);
  }

  /** Finds objects a test in code accepts. */
  static matching(predicate: (object: EObject) => boolean): FindQuery {
    return new FindQuery(null, null, predicate);
  }

  get isCondition(): boolean {
    return this.text === null;
  }

  /** Whether some text contains this query's text, ignoring case. */
  matchesText(candidate: string | null | undefined): boolean {
    return this.text !== null && candidate !== null && candidate !== undefined && candidate.toLowerCase().includes(this.text);
  }

  /** Whether an object meets this query's condition. A condition that doesn't apply to its class is not met. */
  meetsCondition(object: EObject): boolean {
    if (this.#predicate !== null) {
      return this.#predicate(object);
    }
    if (this.conditionText === null) {
      return false;
    }
    const condition = this.#conditionFor(object.eClass());
    return condition !== null && condition.test(object);
  }

  /** Whether the condition applied to any class it was tried on, so finding nothing means nothing meets it. */
  get appliedToAny(): boolean {
    return this.conditionText === null || [...this.#conditions.values()].some((condition) => condition !== null);
  }

  /** Why the condition doesn't apply to a class it was tried on, or null. */
  whyNotApplied(): string | null {
    for (const eClass of this.#conditions.keys()) {
      try {
        Condition.parse(eClass, this.conditionText!);
      } catch (e) {
        return e instanceof Error ? e.message : String(e);
      }
    }
    return null;
  }

  #conditionFor(eClass: EClass): Condition | null {
    if (!this.#conditions.has(eClass)) {
      let condition: Condition | null;
      try {
        condition = Condition.parse(eClass, this.conditionText!);
      } catch {
        condition = null;
      }
      this.#conditions.set(eClass, condition);
    }
    return this.#conditions.get(eClass)!;
  }

  toString(): string {
    return this.text ?? this.conditionText ?? msg("find.aCondition");
  }
}

/** An object found, and where it matched: `Finder.LABEL`, `Finder.CONDITION` or a feature's name. */
export interface FindMatch {
  readonly object: EObject;
  readonly where: string;
}

/** What a search found. */
export class FindResult {
  readonly query: FindQuery;
  readonly scope: EObject;
  readonly matches: readonly FindMatch[];
  /** Why nothing could be found, such as a condition that applies to nothing here, or null. */
  readonly problem: string | null;

  constructor(query: FindQuery, scope: EObject, matches: readonly FindMatch[], problem: string | null = null) {
    this.query = query;
    this.scope = scope;
    this.matches = [...matches];
    this.problem = problem;
  }

  /** "3 matches for "austen"", as the desktop says it. */
  describe(): string {
    const count = this.matches.length;
    return count === 0 ? msg("find.noMatches", this.query) : count === 1 ? msg("find.oneMatch", this.query)
      : msg("find.severalMatches", count, this.query);
  }
}

/** Finds more objects for a query, such as text in an attached file. Its matches follow the finder's own. */
export type SearchProvider = (scope: EObject, query: FindQuery) => readonly FindMatch[];

/** Searches a document or a subtree. A document has one, as `VernacularDocument.finder`. */
export class Finder {
  /** Where a match in an object's label matched. */
  static get LABEL(): string {
    return msg("find.label");
  }
  /** Where a match of a condition matched. */
  static get CONDITION(): string {
    return msg("find.condition");
  }

  readonly #providers: SearchProvider[] = [];

  addProvider(provider: SearchProvider): this {
    this.#providers.push(provider);
    return this;
  }

  removeProvider(provider: SearchProvider): this {
    const index = this.#providers.indexOf(provider);
    if (index >= 0) {
      this.#providers.splice(index, 1);
    }
    return this;
  }

  get providers(): readonly SearchProvider[] {
    return [...this.#providers];
  }

  /** Searches the scope and everything in it, in tree order, then asks the providers. */
  find(scope: EObject, query: FindQuery, presentation: Presentation): FindResult {
    return runAtOnce(this.search(scope, query, presentation));
  }

  /** As {@link find}, but yielding now and then, so that a search through a large document can be done in slices. */
  *search(scope: EObject, query: FindQuery, presentation: Presentation): Generator<void, FindResult> {
    const found = new Map<EObject, FindMatch>();
    const attributes = new Map<EClass, EAttribute[]>();
    let searched = 0;
    for (const object of [scope, ...scope.eAllContents()]) {
      if (++searched % 100 === 0) {
        yield;
      }
      const match = query.isCondition ? condition(object, query) : text(object, query, presentation, attributes);
      if (match !== null) {
        found.set(object, match);
      }
    }
    for (const provider of [...this.#providers]) {
      for (const match of provider(scope, query)) {
        if (!found.has(match.object)) {
          found.set(match.object, match);
        }
      }
    }
    let problem: string | null = null;
    if (found.size === 0 && !query.appliedToAny) {
      const why = query.whyNotApplied();
      problem = why === null ? msg("find.appliesToNothing", query.conditionText)
          : msg("find.appliesToNothingBecause", query.conditionText, why);
    }
    return new FindResult(query, scope, [...found.values()], problem);
  }
}

function condition(object: EObject, query: FindQuery): FindMatch | null {
  return query.meetsCondition(object) ? { object, where: Finder.CONDITION } : null;
}

/** The attributes of a class that text is looked for in: a password's text is never matched, so a search can't reveal it. */
function searched(eClass: EClass, presentation: Presentation): EAttribute[] {
  return eClass.eAllAttributes.filter((each) => !isFeatureMap(each) && !presentation.isPassword(each));
}

/** @param attributes those {@link searched} of each class so far */
function text(object: EObject, query: FindQuery, presentation: Presentation, attributes: Map<EClass, EAttribute[]>): FindMatch | null {
  if (query.matchesText(presentation.labelText(object))) {
    return { object, where: Finder.LABEL };
  }
  const eClass = object.eClass();
  if (!attributes.has(eClass)) {
    attributes.set(eClass, searched(eClass, presentation));
  }
  for (const attribute of attributes.get(eClass)!) {
    if (!attribute.derived && !object.eIsSet(attribute)) {
      continue;
    }
    let value: unknown;
    try {
      value = object.eGet(attribute);
    } catch {
      continue;
    }
    const values = attribute.many && value !== null && value !== undefined && typeof value === "object"
      && Symbol.iterator in value ? [...(value as Iterable<unknown>)] : [value];
    for (const each of values) {
      if (query.matchesText(valueText(attribute, each, presentation))) {
        return { object, where: presentation.nameOf(attribute) };
      }
    }
  }
  return null;
}

/** A value as shown: an enumeration value by its display name, anything else as its type writes it. */
function valueText(attribute: EAttribute, value: unknown, presentation: Presentation): string | null {
  if (value === null || value === undefined || value === "") {
    return null;
  }
  const type = attribute.eAttributeType;
  if (type instanceof EEnum) {
    return presentation.enumerator(type, value);
  }
  try {
    const factory = (type?.ePackage?.eGet("eFactoryInstance") as EFactory | null | undefined) ?? null;
    return factory !== null && type !== null ? factory.convertToString(type, value) ?? String(value) : String(value);
  } catch {
    return String(value);
  }
}
