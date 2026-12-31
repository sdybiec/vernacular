// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A made-up language, for finding texts that aren't translated: English with an accent on every letter that can have
// one, and about a third longer, as other languages often are.

const PLAIN = "ACDEGHIJKLNORSTUWYZacdeghijklnorstuwyz";
const ACCENTED = "ÀÇĎÉĜĤÎĴĶĻÑÓŔŠŤÛŴÝŽàçďéĝĥîĵķļñóŕšťûŵýž";

/** The made-up language's tag: English to the browser, which knows no other name for it, so dates stay readable. */
export const MADE_UP = "en-x-made";

/** Puts accents on a text, but not on its places, such as {0}. */
export function accented(text: string): string {
  return text.split(/(\{\d+\})/).map((part, i) => i % 2 === 1 ? part
    : part.replace(/[A-Za-z]/g, (letter) => ACCENTED[PLAIN.indexOf(letter)] ?? letter)).join("");
}

/** An English text in the made-up language. */
export function madeUp(text: string): string {
  return accented(text) + " " + "·".repeat(Math.max(1, Math.ceil(text.length / 3)));
}

/** Whether a text is, or has a part, in the made-up language. */
export function isMadeUp(text: string): boolean {
  return [...text].some((letter) => ACCENTED.includes(letter) || letter === "·");
}

/** Vernacular's texts as a page shows them, given in English. */
export interface Say {
  (text: string, ...values: readonly string[]): string;
  /** Matches what starts with a model's name and the start of a text. */
  starting(name: string, start: string): RegExp;
}

function say(translate: (text: string) => string, translatePart: (text: string) => string): Say {
  return Object.assign(
    (text: string, ...values: readonly string[]) => translate(text).replace(/\{(\d+)\}/g, (_, index: string) => values[Number(index)]),
    { starting: (name: string, start: string) => new RegExp("^" + (name + translatePart(start)).replace(/[.*+?^${}()|[\]\\]/g, "\\$&")) },
  );
}

export const ENGLISH_SAY = say((text) => text, (text) => text);
export const MADE_UP_SAY = say(madeUp, accented);
