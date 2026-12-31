// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The preferences conditions and label templates read as `$name`, as the desktop's: a Vernacular model file or code
// declares them, values live in a store, and `<vn-preferences>` shows them on pages. `useLocalStorage` keeps the
// values in the browser's local storage, so they stay between visits.
import { msg } from "./texts.ts";

/** The theme a user chose: `null` follows the system's setting. */
export type Theme = "light" | "dark" | null;

/** The name the chosen theme is kept under, which no preference can have. */
const THEME = "vn-theme";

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
 * A preference's value read from text: true or false, a whole number, one of the choices, or the text. The name is for
 * the error's message.
 * @throws Error if the text isn't a value of the kind
 */
export function parsePreference(name: string, kind: PreferenceKind, text: string | null, choices: readonly string[] = []): string | boolean | number {
  const value = (text ?? "").trim();
  switch (kind) {
    case "boolean":
      if (value !== "true" && value !== "false") {
        throw new Error(msg("preferences.isTrueOrFalse", name, text));
      }
      return value === "true";
    case "integer":
      if (!/^[+-]?\d+$/.test(value) || !Number.isSafeInteger(Number(value))) {
        throw new Error(msg("preferences.isWholeNumber", name, text));
      }
      return Number(value);
    case "choice":
      if (!choices.includes(value)) {
        throw new Error(msg("preferences.isOneOf", name, choices.join(", "), text));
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

/**
 * Where preference values are kept, as text, as the desktop's `Preferences.Store`. Only values that differ from
 * their defaults are put; putting null removes one.
 */
export interface PreferenceStore {
  get(name: string): string | null;
  put(name: string, value: string | null): void;
}

/** A store that keeps values in memory: the default, so values last until the page is left. */
export function memoryStore(): PreferenceStore {
  const values = new Map<string, string>();
  return {
    get: (name) => values.get(name) ?? null,
    put: (name, value) => {
      if (value === null) {
        values.delete(name);
      } else {
        values.set(name, value);
      }
    },
  };
}

/** The local-storage key an app's values are kept under when it names none: one per page path. */
export function defaultPreferencesKey(): string {
  return `vernacular.preferences:${globalThis.location?.pathname ?? "/"}`;
}

/**
 * A store that keeps an app's values in one local-storage entry, as JSON from names to text. When no value differs
 * from its default, the entry is removed.
 */
export class LocalPreferenceStore implements PreferenceStore {
  readonly key: string;
  readonly #storage: Storage;
  #values: Map<string, string>;

  constructor(key: string, storage: Storage) {
    this.key = key;
    this.#storage = storage;
    this.#values = this.#read();
  }

  get(name: string): string | null {
    return this.#values.get(name) ?? null;
  }

  put(name: string, value: string | null): void {
    if (value === null) {
      this.#values.delete(name);
    } else {
      this.#values.set(name, value);
    }
    try {
      if (this.#values.size === 0) {
        this.#storage.removeItem(this.key);
      } else {
        this.#storage.setItem(this.key, JSON.stringify(Object.fromEntries(this.#values)));
      }
    } catch (e) {
      console.warn(`Preferences could not be kept in local storage, so they last only until the page is left: ${message(e)}`);
    }
  }

  /** Reads the entry again, as after another tab changed it. */
  reload(): void {
    this.#values = this.#read();
  }

  #read(): Map<string, string> {
    let text: string | null;
    try {
      text = this.#storage.getItem(this.key);
    } catch (e) {
      console.warn(`Preferences could not be read from local storage: ${message(e)}`);
      return new Map();
    }
    if (text === null) {
      return new Map();
    }
    try {
      const parsed: unknown = JSON.parse(text);
      if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) {
        throw new Error("not an object");
      }
      return new Map(Object.entries(parsed).filter((entry): entry is [string, string] => typeof entry[1] === "string"));
    } catch (e) {
      console.warn(`Ignoring the preferences stored under '${this.key}': ${message(e)}`);
      return new Map();
    }
  }
}

/** How often any preference was declared or changed. */
let changes = 0;

/** The values of preferences, with their defaults; listeners hear each change. */
export class Preferences {
  static #default = new Preferences();

  /** @internal How often any preference has been declared or changed, so that what was worked out from one is known to be outdated. */
  static get changes(): number {
    return changes;
  }

  readonly #declared = new Map<string, Preference>();
  readonly #listeners = new Set<(name: string) => void>();
  readonly #themeListeners = new Set<() => void>();
  readonly #warned = new Set<string>();
  #store: PreferenceStore = memoryStore();
  #stopWatching: (() => void) | null = null;

  /** The preferences the app's conditions and labels read. */
  static get default(): Preferences {
    return Preferences.#default;
  }

  /** Replaces the default preferences: for tests. */
  static setDefault(preferences: Preferences): void {
    Preferences.#default = preferences;
    changes++;
  }

  /** Declares a preference, replacing one of the same name; listeners hear it if that changes its value. */
  declare(preference: Preference): void {
    const before = this.#declared.has(preference.name) ? this.get(preference.name) : null;
    this.#declared.set(preference.name, preference);
    changes++;
    if (before !== null && before !== this.get(preference.name)) {
      this.#fire(preference.name);
    }
  }

  undeclare(name: string): void {
    this.#declared.delete(name);
    changes++;
  }

  /** The preference declared under `name`, if any. */
  declared(name: string): Preference | undefined {
    return this.#declared.get(name);
  }

  /** The declared preferences, in the order they were first declared. */
  allDeclared(): readonly Preference[] {
    return [...this.#declared.values()];
  }

  /** Where values are kept. */
  get store(): PreferenceStore {
    return this.#store;
  }

  /** Keeps values in `store` from now on; listeners hear each preference whose value that changes. */
  setStore(store: PreferenceStore): void {
    this.#stopWatching?.();
    this.#stopWatching = null;
    this.#changing(() => {
      this.#store = store;
    });
  }

  /**
   * Keeps values in the browser's local storage, under `key`, or one for the page's path, and hears changes other
   * tabs make there. Returns the store, or null, with a console warning, if local storage can't be used, as when a
   * browser turns it off; values then last until the page is left.
   */
  useLocalStorage(options: { readonly key?: string; readonly storage?: Storage } = {}): LocalPreferenceStore | null {
    let storage: Storage;
    try {
      storage = options.storage ?? globalThis.localStorage;
      if (storage === undefined) {
        throw new Error("there is none");
      }
    } catch (e) {
      console.warn(`Preferences can't be kept in local storage: ${message(e)}`);
      return null;
    }
    const store = new LocalPreferenceStore(options.key ?? defaultPreferencesKey(), storage);
    this.setStore(store);
    if (typeof window !== "undefined" && storage === globalThis.localStorage) {
      const heard = (event: StorageEvent) => {
        if (event.key === store.key || event.key === null) {
          this.#changing(() => store.reload());
        }
      };
      window.addEventListener("storage", heard);
      this.#stopWatching = () => window.removeEventListener("storage", heard);
    }
    return store;
  }

  /** The value: the one set, else the declared default; null if no preference of that name is declared. */
  get(name: string): string | boolean | number | null {
    const preference = this.#declared.get(name);
    if (preference === undefined) {
      return null;
    }
    const text = this.#store.get(name);
    if (text !== null) {
      try {
        return parsePreference(name, preference.kind, text, preference.choices);
      } catch (e) {
        const warning = `${name}=${text}`;
        if (!this.#warned.has(warning)) {
          this.#warned.add(warning);
          console.warn(`Ignoring the value stored for a preference, so its default is used: ${message(e)}`);
        }
      }
    }
    return preference.defaultValue;
  }

  /** The value as text, or null. */
  getString(name: string): string | null {
    const value = this.get(name);
    return value === null ? null : String(value);
  }

  /** Whether the value is the declared default. */
  isDefault(name: string): boolean {
    return this.get(name) === (this.#declared.get(name)?.defaultValue ?? null);
  }

  /**
   * Sets a declared preference's value, given as its type or as text. A value equal to the default is kept as no
   * value, so the store holds only what changed.
   * @throws Error if no preference of that name is declared, or the value isn't of its kind
   */
  set(name: string, value: string | boolean | number): void {
    const preference = this.#declared.get(name);
    if (preference === undefined) {
      throw new Error(`There is no preference '${name}'`);
    }
    const typed = parsePreference(name, preference.kind, String(value), preference.choices);
    const before = this.get(name);
    this.#store.put(name, typed === preference.defaultValue ? null : String(typed));
    if (before !== typed) {
      this.#fire(name);
    }
  }

  /** Sets a preference back to its default. */
  reset(name: string): void {
    const preference = this.#declared.get(name);
    if (preference !== undefined) {
      this.set(name, preference.defaultValue);
    }
  }

  /** The theme the user chose, which `<vn-app>` shows itself in; null, until they choose, follows the system's setting. */
  get theme(): Theme {
    const theme = this.#store.get(THEME);
    return theme === "light" || theme === "dark" ? theme : null;
  }

  set theme(theme: Theme) {
    if (theme !== this.theme) {
      this.#store.put(THEME, theme);
      this.#themeListeners.forEach((listener) => listener());
    }
  }

  /** Calls `listener` whenever the theme chosen changes; returns a function that stops it. */
  listenTheme(listener: () => void): () => void {
    this.#themeListeners.add(listener);
    return () => this.#themeListeners.delete(listener);
  }

  /** Calls `listener` with a preference's name whenever its value changes; returns a function that stops it. */
  listen(listener: (name: string) => void): () => void {
    this.#listeners.add(listener);
    return () => this.#listeners.delete(listener);
  }

  /** Runs `change`, then tells listeners of every declared preference whose value it changed, and of the theme. */
  #changing(change: () => void): void {
    const before = new Map([...this.#declared.keys()].map((name) => [name, this.get(name)]));
    const theme = this.theme;
    change();
    if (theme !== this.theme) {
      this.#themeListeners.forEach((listener) => listener());
    }
    for (const [name, value] of before) {
      if (value !== this.get(name)) {
        this.#fire(name);
      }
    }
  }

  #fire(name: string): void {
    changes++;
    this.#listeners.forEach((listener) => listener(name));
  }
}

function message(e: unknown): string {
  return e instanceof Error ? e.message : String(e);
}
