// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Conditions on objects, as the desktop's Condition: `overdue`, `no author`, `category = Fiction`, `not category = Fiction`,
// `any books: overdue`, `$showLost`, joined by `and` and `or`.
import { EEnum, EEnumLiteral, type EClass, type EObject } from "@emf-sapwood/core";
import { isEObject, ModelPath, reachedBy } from "./path.ts";
import { isPreferenceName, Preferences } from "./preferences.ts";

/** A condition on objects of one class. */
export class Condition {
  /** The class of the objects the condition is on. */
  readonly eClass: EClass;
  readonly source: string;
  /** The paths the condition reads, each starting at its class. */
  readonly paths: readonly ModelPath[];
  /** The preferences the condition reads, so what it decides is checked again when one changes. */
  readonly preferences: ReadonlySet<string>;
  readonly #test: (object: EObject) => boolean;

  private constructor(
    eClass: EClass,
    source: string,
    test: (object: EObject) => boolean,
    paths: readonly ModelPath[],
    preferences: Iterable<string> = [],
  ) {
    this.eClass = eClass;
    this.source = source;
    this.#test = test;
    this.paths = [...paths];
    this.preferences = new Set(preferences);
  }

  /**
   * Reads a condition on objects of a class. Without `preferences`, it can't read any, as a validation rule can't.
   * @throws Error with a message naming the problem
   */
  static parse(eClass: EClass, text: string, preferences = true): Condition {
    const source = text.trim();
    try {
      if (!source.startsWith("any ")) {
        const combined = combine(eClass, source, " or ", false, preferences)
          ?? combine(eClass, source, " and ", true, preferences);
        if (combined !== null) {
          return combined;
        }
      }
      if (source.startsWith("$") || source.startsWith("not $") || source.startsWith("no $")) {
        if (!preferences) {
          throw new Error("preferences can't be read here");
        }
        return preference(eClass, source);
      }
      if (source.startsWith("any ")) {
        const colon = source.indexOf(":");
        if (colon < 0) {
          throw new Error("'any' needs a path, ':' and a condition, as in 'any books: overdue'");
        }
        const path = ModelPath.parse(eClass, source.slice(4, colon).trim());
        const type = path.last.kind === "container" ? null : reachedBy(path.last);
        if (type === null) {
          throw new Error(`'${path}' must reach objects for 'any'`);
        }
        const inner = Condition.parse(type, source.slice(colon + 1), preferences);
        const paths = [path, ...inner.paths.map((each) => new ModelPath([...path.steps, ...each.steps]))];
        return new Condition(
          eClass,
          source,
          (object) => path.reach(object).some((value) => isEObject(value) && inner.test(value)),
          paths,
          inner.preferences,
        );
      }
      const equals = source.indexOf("=");
      if (equals < 0 && (source.startsWith("no ") || source.startsWith("not "))) {
        const path = ModelPath.parse(eClass, source.slice(source.indexOf(" ") + 1).trim());
        return new Condition(eClass, source, (object) => !holds(path.reach(object)), [path]);
      }
      if (equals >= 0) {
        const negated = source.startsWith("not ");
        const path = ModelPath.parse(eClass, source.slice(negated ? 4 : 0, equals).trim());
        const wanted = expected(path, source.slice(equals + 1).trim());
        return new Condition(eClass, source, (object) => path.reach(object).some((value) => value === wanted) !== negated, [path]);
      }
      if (source === "") {
        throw new Error("the condition is empty");
      }
      const path = ModelPath.parse(eClass, source);
      return new Condition(eClass, source, (object) => holds(path.reach(object)), [path]);
    } catch (e) {
      const message = (e as Error).message;
      if (message.startsWith("Condition '")) {
        throw e;
      }
      throw new Error(`Condition '${source}' for ${eClass.name}: ${message}`, { cause: e });
    }
  }

  /** Whether the condition holds for `object`. */
  test(object: EObject): boolean {
    return this.#test(object);
  }

  toString(): string {
    return this.source;
  }

  /** @internal */
  static make(
    eClass: EClass,
    source: string,
    test: (object: EObject) => boolean,
    paths: readonly ModelPath[],
    preferences: Iterable<string>,
  ): Condition {
    return new Condition(eClass, source, test, paths, preferences);
  }
}

/** Conditions joined by `or` or `and`, or null if the source has no such word. */
function combine(eClass: EClass, source: string, word: string, all: boolean, preferences: boolean): Condition | null {
  const parts = source.split(word);
  if (parts.length < 2) {
    return null;
  }
  const conditions = parts.map((part) => {
    if (part.trim() === "") {
      throw new Error(`'${word.trim()}' needs a condition on each side`);
    }
    return Condition.parse(eClass, part, preferences);
  });
  return Condition.make(
    eClass,
    source,
    all
      ? (object) => conditions.every((each) => each.test(object))
      : (object) => conditions.some((each) => each.test(object)),
    conditions.flatMap((each) => each.paths),
    conditions.flatMap((each) => [...each.preferences]),
  );
}

/** `$name` or `$name = value`, or either with `not` before it. */
function preference(eClass: EClass, source: string): Condition {
  const negated = !source.startsWith("$");
  const term = negated ? source.slice(source.indexOf("$")) : source;
  const equals = term.indexOf("=");
  const name = (equals < 0 ? term.slice(1) : term.slice(1, equals)).trim();
  if (!isPreferenceName(name)) {
    throw new Error(`'$${name}' is not a preference name`);
  }
  if (equals >= 0) {
    if (source.startsWith("no ")) {
      throw new Error("a comparison needs 'not' before it, rather than 'no'");
    }
    const wanted = term.slice(equals + 1).trim();
    return Condition.make(eClass, source, () => Preferences.default.getString(name) === wanted !== negated, [], [name]);
  }
  return Condition.make(eClass, source, () => isSet(Preferences.default.get(name)) !== negated, [], [name]);
}

/** Whether any value reached is true, or present. */
function holds(values: unknown[]): boolean {
  return values.some(isSet);
}

function expected(path: ModelPath, literal: string): unknown {
  const last = path.last;
  if (last.kind !== "feature") {
    throw new Error(`'${path}' reaches objects, which '=' cannot compare`);
  }
  const type = last.feature.eType;
  if (type instanceof EEnum) {
    const found = type.getEEnumLiteral(literal) ?? type.getEEnumLiteralByLiteral(literal);
    if (found === null) {
      const names = (type.eLiterals.toArray() as EEnumLiteral[]).map((each) => each.name).join(", ");
      throw new Error(`${type.name} has no value '${literal}'; its values are ${names}`);
    }
    return found;
  }
  if (type?.name === "EBoolean" || type?.name === "EBooleanObject" || type?.instanceClassName === "boolean") {
    if (literal !== "true" && literal !== "false") {
      throw new Error(`'${path}' is true or false, not '${literal}'`);
    }
    return literal === "true";
  }
  throw new Error(`'=' compares enumerations and booleans, and '${path}' is a ${type?.name}`);
}

/** Whether a value counts as set: true, text that is not blank, a number other than zero, or any other value. */
export function isSet(value: unknown): boolean {
  if (typeof value === "boolean") {
    return value;
  }
  if (typeof value === "string") {
    return value.trim() !== "";
  }
  if (typeof value === "number") {
    return value !== 0;
  }
  if (typeof value === "bigint") {
    return value !== 0n;
  }
  return value !== null && value !== undefined;
}
