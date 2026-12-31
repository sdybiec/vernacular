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
 * The texts that Vernacular shows, in the user's language: menus, dialogs, buttons and messages. A model's own names
 * are translated beside its model file ({@link translationsBeside}).
 */

import { ENGLISH } from "./texts/en.ts";

/** A text's key, such as `app.save`: the part of Vernacular that shows it, and what it says. */
export type TextKey = keyof typeof ENGLISH;

/** A language's texts by key. Places for what is filled in are `{0}`, `{1}` and so on; a text left out is in English. */
export type Texts = Readonly<Partial<Record<TextKey, string>>>;

/** What a language's module exports, or the texts themselves. */
export type TextsLoader = () => Promise<Texts | { readonly default: Texts }>;

/** The texts registered, by language in lower case, German's to begin with; later ones go before earlier ones, key by key. */
const registered = new Map<string, (Texts | TextsLoader)[]>([["de", [() => import("./texts/de.ts")]]]);
const listeners = new Set<() => void>();
let current: Readonly<Record<TextKey, string>> = ENGLISH;
/** What was asked for last, or null if nothing was. */
let wanted: string | null = null;
let used = "en";
/** Counts the requests, so that a slow one overtaken by another changes nothing. */
let request = 0;

/** A text in the language in use, with its places filled in. */
export function msg(key: TextKey, ...values: readonly unknown[]): string {
  const text = current[key];
  return values.length === 0 ? text
    : text.replace(/\{(\d+)\}/g, (place, index: string) => Number(index) < values.length ? String(values[Number(index)]) : place);
}

/**
 * Adds a language, or replaces some of a language's texts, English's included, for an application that says things its
 * own way. A function is called only when the language is used, so it can import a module of texts.
 *
 * ```ts
 * registerTexts("fr", () => import("./vernacular_fr.ts"));
 * registerTexts("en", { "app.commit": "Publish…" });
 * ```
 */
export function registerTexts(language: string, texts: Texts | TextsLoader): void {
  const key = language.toLowerCase();
  registered.set(key, [...registered.get(key) ?? [], texts]);
  if (key === "en" || (wanted !== null && languagesOf(wanted).includes(key))) {
    void useLanguage(wanted ?? "en");
  }
}

/** The languages that have texts, English first. */
export function languages(): string[] {
  return ["en", ...[...registered.keys()].filter((language) => language !== "en")];
}

/**
 * Shows Vernacular's texts in a language, such as `de` or `de-CH`: the page's, unless one is given. Texts that the
 * language lacks are in English, and so are all of them if there is no such language. Dates, numbers and sorting follow
 * it too. Resolves to the language used, once its texts are loaded and shown. The elements call this for the page's
 * language; an application that waits for it before it shows anything never shows English first.
 */
export async function useLanguage(locale: string = pageLanguage()): Promise<string> {
  const mine = ++request;
  wanted = locale;
  const texts: Partial<Record<TextKey, string>> = { ...ENGLISH };
  let found = "en";
  for (const language of ["en", ...languagesOf(locale).filter((each) => each !== "en")]) {
    for (const each of registered.get(language) ?? []) {
      try {
        const loaded = typeof each === "function" ? await each() : each;
        Object.assign(texts, "default" in loaded ? loaded.default : loaded);
        found = language;
      } catch (e) {
        console.warn(`The texts for ${language} can't be loaded: ${e instanceof Error ? e.message : String(e)}`);
      }
    }
  }
  if (mine !== request) {
    return used;
  }
  current = texts as Record<TextKey, string>;
  used = found;
  if (typeof document !== "undefined" && document.documentElement.lang === "") {
    // Screen readers need to know the page's language.
    document.documentElement.lang = found;
  }
  [...listeners].forEach((listener) => listener());
  return found;
}

/** The language of the texts in use, such as `de`. */
export function language(): string {
  return used;
}

/**
 * The locale for dates, numbers, sorting and a model's names: the browser's own setting if it is for the language asked
 * for, since it also has the country, else that language. Undefined, the system's, if no language was asked for.
 */
export function locale(): string | undefined {
  if (wanted === null) {
    return undefined;
  }
  const primary = languagesOf(wanted)[0];
  const own = typeof navigator === "undefined" || wanted.includes("-") ? undefined
    : navigator.languages.find((each) => languagesOf(each)[0] === primary);
  return own ?? wanted;
}

/** Calls `listener` whenever texts in another language, or other texts, are in use. Returns a function that stops it. */
export function onLanguageChange(listener: () => void): () => void {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** The language a page asks for: `lang` on `<vn-app>`, else the page's `lang`, else the browser's setting. */
export function pageLanguage(): string {
  const page = typeof document === "undefined" ? ""
    : document.querySelector("vn-app")?.getAttribute("lang") || document.documentElement.lang;
  return page || (typeof navigator === "undefined" ? "" : navigator.language) || "en";
}

/** The languages whose texts serve a locale, the plainest first: `de` and `de-ch` for `de-CH`. */
function languagesOf(locale: string): string[] {
  const parts = locale.toLowerCase().split(/[-_]/).filter((part) => part !== "");
  return parts.map((_, i) => parts.slice(0, i + 1).join("-"));
}

/** Makes something from the locale, such as a collator, and makes it again only when the locale is another. */
export function perLocale<T>(make: (locale: string | undefined) => T): () => T {
  let made: { readonly wanted: string | null; readonly value: T } | null = null;
  return () => {
    // Looked at for each of thousands of values being sorted, so without working out the locale.
    if (made === null || made.wanted !== wanted) {
      made = { wanted, value: make(locale()) };
    }
    return made.value;
  };
}

/** The texts of parts that stay while an element lives, which are set again when the language changes. */
export class Labels {
  readonly #shows: (() => void)[] = [];

  /** Gives a node a text, and returns the node. */
  text<T extends Node>(node: T, key: TextKey): T {
    return this.#add(node, () => {
      node.textContent = msg(key);
    });
  }

  /** Gives an element's attribute a text, and returns the element. */
  attribute<T extends Element>(element: T, name: string, key: TextKey): T {
    return this.#add(element, () => element.setAttribute(name, msg(key)));
  }

  /** Sets every text again. */
  show(): void {
    this.#shows.forEach((show) => show());
  }

  #add<T>(node: T, show: () => void): T {
    this.#shows.push(show);
    show();
    return node;
  }
}
