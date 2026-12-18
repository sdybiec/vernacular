// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The preferences conditions and label templates read as `$name`. The browser has no preference pages yet: an app
// sets values in code, and a Vernacular model file declares their defaults.

/** The kinds of value a preference has, as the model file's `PreferenceKind`. */
export type PreferenceKind = "boolean" | "string" | "integer" | "choice";

/** A declared preference. */
export interface Preference {
  readonly name: string;
  readonly kind: PreferenceKind;
  /** The value until one is set: a boolean, a whole number, or text. */
  readonly defaultValue: string | boolean | number;
  readonly label: string;
  readonly category: string | null;
  readonly choices: readonly string[];
}

/**
 * A preference, as the desktop's `Preference`: without a default, false, 0, "" or the first choice; without a label,
 * its name made readable.
 * @throws Error if the name isn't an identifier, a choice has no choices, or the default isn't of its kind
 */
export function preference(
  name: string,
  kind: PreferenceKind,
  defaultValue: string | null = null,
  label: string | null = null,
  category: string | null = null,
  choices: readonly string[] = [],
): Preference {
  if (!isPreferenceName(name)) {
    throw new Error(`Preference name '${name}' must be an identifier`);
  }
  if (kind === "choice" && choices.length === 0) {
    throw new Error(`Preference '${name}' is a choice, so it needs choices`);
  }
  const text = defaultValue ?? { boolean: "false", integer: "0", string: "", choice: choices[0] }[kind];
  return {
    name,
    kind,
    defaultValue: parsePreference(name, kind, text, choices),
    label: label === null || label.trim() === "" ? humanize(name) : label,
    category,
    choices: [...choices],
  };
}

/**
 * A preference's value read from text: true or false, a whole number, one of the choices, or the text.
 * @throws Error if the text isn't a value of the kind
 */
export function parsePreference(name: string, kind: PreferenceKind, text: string | null, choices: readonly string[] = []): string | boolean | number {
  const value = (text ?? "").trim();
  switch (kind) {
    case "boolean":
      if (value !== "true" && value !== "false") {
        throw new Error(`Preference '${name}' is true or false, not '${text}'`);
      }
      return value === "true";
    case "integer":
      if (!/^[+-]?\d+$/.test(value) || !Number.isSafeInteger(Number(value))) {
        throw new Error(`Preference '${name}' is a whole number, not '${text}'`);
      }
      return Number(value);
    case "choice":
      if (!choices.includes(value)) {
        throw new Error(`Preference '${name}' is one of ${choices.join(", ")}, not '${text}'`);
      }
      return value;
    default:
      return text ?? "";
  }
}

/** A name made readable, as the desktop's: `dueDate` becomes `Due date`, `due_date` becomes `Due date`. */
export function humanize(name: string): string {
  let text = "";
  for (let i = 0; i < name.length; i++) {
    const c = name[i];
    const upper = (ch: string) => ch !== ch.toLowerCase() && ch === ch.toUpperCase();
    if (i === 0) {
      text += c.toUpperCase();
    } else if (upper(c) && !upper(name[i - 1])) {
      text += " " + c.toLowerCase();
    } else if (c === "_") {
      text += " ";
    } else {
      text += c;
    }
  }
  return text;
}

/** Whether `name` can name a preference: an identifier, as on the desktop. */
export function isPreferenceName(name: string | null | undefined): name is string {
  return typeof name === "string" && /^[\p{L}_$][\p{L}\p{N}_$]*$/u.test(name);
}

/** The values of preferences, with their defaults; listeners hear each change. */
export class Preferences {
  static #default = new Preferences();

  readonly #declared = new Map<string, Preference>();
  readonly #values = new Map<string, string | boolean | number | null>();
  readonly #listeners = new Set<(name: string) => void>();

  /** The preferences the app's conditions and labels read. */
  static get default(): Preferences {
    return Preferences.#default;
  }

  /** Replaces the default preferences: for tests. */
  static setDefault(preferences: Preferences): void {
    Preferences.#default = preferences;
  }

  declare(preference: Preference): void {
    this.#declared.set(preference.name, preference);
  }

  undeclare(name: string): void {
    this.#declared.delete(name);
  }

  /** The preference declared under `name`, if any. */
  declared(name: string): Preference | undefined {
    return this.#declared.get(name);
  }

  /** The value: the one set, else the declared default, else null. */
  get(name: string): string | boolean | number | null {
    return this.#values.has(name) ? this.#values.get(name)! : (this.#declared.get(name)?.defaultValue ?? null);
  }

  /** The value as text, or null. */
  getString(name: string): string | null {
    const value = this.get(name);
    return value === null ? null : String(value);
  }

  set(name: string, value: string | boolean | number | null): void {
    if (this.get(name) === value) {
      return;
    }
    this.#values.set(name, value);
    this.#listeners.forEach((listener) => listener(name));
  }

  /** Calls `listener` with a preference's name whenever its value changes; returns a function that stops it. */
  listen(listener: (name: string) => void): () => void {
    this.#listeners.add(listener);
    return () => this.#listeners.delete(listener);
  }
}
