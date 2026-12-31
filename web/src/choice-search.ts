/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

import { perLocale } from "./texts.ts";

/**
 * Finds a choice among many by what the user types, as the desktop's ChoiceSearch does, for values with too many
 * choices for a drop-down list. A choice is found if its label has every word typed, in any order and ignoring case and
 * accents. Those that start with the text come first, then those where each word typed starts a word, then the others,
 * each in alphabetical order.
 */

/** With more choices than this, a value is searched for rather than picked from a drop-down list. */
export const LONG_CHOICE = 200;

/** A choice, and the label it is shown with. */
export interface FoundChoice {
  readonly value: unknown;
  readonly label: string;
}

const collator = perLocale((locale) => new Intl.Collator(locale, { sensitivity: "accent" }));

/** The choices for one value, ready to be searched. */
export class ChoiceSearch {
  readonly #entries: { readonly choice: FoundChoice; readonly plain: string }[];

  /** @param choices the values to choose from; null, for none, isn't found, since emptying the field picks it */
  constructor(choices: readonly unknown[], label: (choice: unknown) => string) {
    this.#entries = choices.filter((value) => value !== null).map((value) => {
      const text = label(value);
      return { choice: { value, label: text }, plain: plain(text) };
    }).sort((a, b) => collator().compare(a.choice.label, b.choice.label));
  }

  /** Whether there are too many choices for a drop-down list. */
  static isLong(choices: readonly unknown[]): boolean {
    return choices.length > LONG_CHOICE;
  }

  /** The first choices for typed text, at most `limit`, and how many there are in all; empty text finds every choice. */
  find(text: string, limit: number): { readonly first: readonly FoundChoice[]; readonly total: number } {
    const typed = plain(text);
    const words = typed === "" ? [] : typed.split(/\s+/);
    const ranked: FoundChoice[][] = [[], [], []];
    let total = 0;
    for (const { choice, plain: label } of this.#entries) {
      if (words.every((word) => label.includes(word))) {
        total++;
        ranked[label.startsWith(typed) ? 0 : words.every((word) => startsWord(label, word)) ? 1 : 2].push(choice);
      }
    }
    return { first: ranked.flat().slice(0, limit), total };
  }

  /** The only choice whose label is the text, ignoring case and accents, or null if there is none or several. */
  exactly(text: string): FoundChoice | null {
    const typed = plain(text);
    const found = this.#entries.filter((entry) => entry.plain === typed);
    return found.length === 1 ? found[0].choice : null;
  }
}

function startsWord(label: string, word: string): boolean {
  for (let at = label.indexOf(word); at >= 0; at = label.indexOf(word, at + 1)) {
    if (at === 0 || !/[\p{L}\p{N}]/u.test(label[at - 1])) {
      return true;
    }
  }
  return false;
}

/** Text without accents, case, or spaces around it. */
function plain(text: string): string {
  return text.trim().normalize("NFD").replace(/\p{M}+/gu, "").toLowerCase();
}
