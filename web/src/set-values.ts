// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Actions that set values, as the desktop's SetValues: `Mark as Lost: lost = true when not lost`, or a model file's
// action with a label, values and a condition.
import { EAttribute, EDataType, EEnum, type EClass } from "@emf-sapwood/core";
import { Condition } from "./condition.ts";

/** An action that sets attributes of the objects it runs on, when its condition holds for each. */
export interface SetValuesAction {
  readonly eClass: EClass;
  readonly id: string;
  readonly label: string;
  /** The values it sets, in order. */
  readonly assignments: ReadonlyMap<EAttribute, unknown>;
  /** When the action can run, or null if always. */
  readonly condition: Condition | null;
  /** The URL of the icon beside it in menus, or null for none. */
  readonly image?: string | null;
}

/** One action's text in parts; `condition` is null if there is none. */
export interface SetValuesParts {
  readonly label: string;
  readonly values: string;
  readonly condition: string | null;
}

/**
 * Splits one action's text into its label, values and condition, without checking them against a class.
 * @throws Error if there is no `:`
 */
export function splitSetValues(text: string): SetValuesParts {
  const colon = text.indexOf(":");
  if (colon < 0) {
    throw new Error("expected LABEL: FEATURE = VALUE, ... [when CONDITION]");
  }
  const label = text.slice(0, colon).trim();
  let rest = text.slice(colon + 1).trim();
  let condition: string | null = null;
  const when = rest.indexOf(" when ");
  if (when >= 0) {
    condition = rest.slice(when + " when ".length).trim();
    rest = rest.slice(0, when).trim();
  } else if (rest.startsWith("when ")) {
    condition = rest.slice("when ".length).trim();
    rest = "";
  }
  return { label, values: rest, condition };
}

/**
 * Makes one action from its parts.
 * @param values `FEATURE = VALUE` separated by commas
 * @param condition a condition, or null or blank for none
 * @throws Error if there is no label or value, a name is no single-valued changeable attribute, a value isn't one of
 *   its type, or the condition is wrong
 */
export function setValues(
  eClass: EClass,
  id: string | null,
  label: string | null,
  values: string | null,
  condition: string | null,
): SetValuesAction {
  if (label === null || label.trim() === "") {
    throw new Error("an action needs a label");
  }
  const assignments = parseAssignments(eClass, values ?? "");
  return {
    eClass,
    id: id === null || id.trim() === "" ? actionId(label) : id.trim(),
    label: label.trim(),
    assignments,
    condition: condition === null || condition.trim() === "" ? null : Condition.parse(eClass, condition.trim()),
  };
}

/**
 * Reads actions separated by `;`, as a presentation annotation gives them.
 * @throws Error if one is wrong; the message starts with it, as in `In 'Lose: lsot = true', ...`
 */
export function parseSetValuesList(eClass: EClass, spec: string): SetValuesAction[] {
  const actions: SetValuesAction[] = [];
  for (const raw of spec.split(";")) {
    const text = raw.trim();
    if (text !== "") {
      try {
        const parts = splitSetValues(text);
        actions.push(setValues(eClass, null, parts.label, parts.values, parts.condition));
      } catch (e) {
        throw new Error(`In '${text}', ${(e as Error).message}`, { cause: e });
      }
    }
  }
  return actions;
}

/** An id made from a label: `Mark as Lost` becomes `mark-as-lost`. */
export function actionId(label: string): string {
  const id = label
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}]+/gu, "-")
    .replace(/^-+|-+$/g, "");
  return id === "" ? "action" : id;
}

function parseAssignments(eClass: EClass, values: string): Map<EAttribute, unknown> {
  const assignments = new Map<EAttribute, unknown>();
  for (const raw of values.split(",")) {
    const assignment = raw.trim();
    if (assignment === "") {
      continue;
    }
    const equals = assignment.indexOf("=");
    if (equals < 0) {
      throw new Error(`expected FEATURE = VALUE, not '${assignment}'`);
    }
    const name = assignment.slice(0, equals).trim();
    const literal = assignment.slice(equals + 1).trim();
    const feature = eClass.getEStructuralFeature(name);
    if (!(feature instanceof EAttribute) || feature.many || !feature.changeable) {
      throw new Error(`${eClass.name} has no single, changeable attribute '${name}' to set`);
    }
    assignments.set(feature, value(feature, literal));
  }
  if (assignments.size === 0) {
    throw new Error("no values to set");
  }
  return assignments;
}

const PRIMITIVES = new Set(["boolean", "int", "long", "short", "byte", "char", "float", "double"]);

function value(attribute: EAttribute, literal: string): unknown {
  const type = attribute.eType;
  if (literal === "null") {
    if (PRIMITIVES.has(type?.instanceClassName ?? "")) {
      throw new Error(`${attribute.name} can't be null`);
    }
    return null;
  }
  if (type instanceof EEnum) {
    const found = type.getEEnumLiteral(literal) ?? type.getEEnumLiteralByLiteral(literal);
    if (found === null) {
      throw new Error(`${literal} is no literal of ${type.name}`);
    }
    return found;
  }
  if (!(type instanceof EDataType)) {
    throw new Error(`'${literal}' is no value of ${attribute.name}'s type`);
  }
  let converted: unknown;
  try {
    converted = type.createFromString(literal);
  } catch (e) {
    throw new Error(`'${literal}' is no value of ${attribute.name}'s type ${type.name}`, { cause: e });
  }
  if (typeof converted === "boolean" && literal !== "true" && literal !== "false") {
    throw new Error(`'${literal}' is no value of ${attribute.name}'s type ${type.name}`);
  }
  return converted;
}
