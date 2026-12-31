/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/** The translations of the texts in an Ecore model that are keys, such as the message `%isbn.pattern` of a rule. */

import type { EPackage } from "@emf-sapwood/core";

const registered = new WeakMap<EPackage, (key: string) => string | undefined>();

/**
 * Registers a package's translations, in place of those registered before; null for none. A package doesn't know where
 * its `.ecore` file was, so loading a Vernacular model file registers the properties files beside it, and an app without
 * one registers its own, as in `registerModelTexts(ePackage, (key) => properties.get(key))`.
 */
export function registerModelTexts(ePackage: EPackage, translations: ((key: string) => string | undefined) | null): void {
  if (translations === null) {
    registered.delete(ePackage);
  } else {
    registered.set(ePackage, translations);
  }
}

/** Whether a text is a key: `%` and the key's name, without spaces. @internal */
export function isTextKey(text: string | null): text is string {
  return text !== null && /^%[^\s%]+$/.test(text.trim());
}

/** The name of a key, without its `%`. @internal */
export function textKeyOf(text: string): string {
  return text.trim().slice(1);
}

/** A text as it is shown: the text itself, or for a key its translation, null if the package has none. @internal */
export function modelText(ePackage: EPackage | null, text: string): string | null {
  if (!isTextKey(text)) {
    return text;
  }
  return (ePackage === null ? undefined : registered.get(ePackage)?.(textKeyOf(text))) ?? null;
}

/** Whether each brace that opens outside quotes starts a numbered argument, and ends. @internal */
export function isMessage(text: string): boolean {
  for (let i = 0; i < text.length; i++) {
    if (text[i] === "'") {
      const end = text.indexOf("'", i + 1);
      if (end < 0) {
        return true;
      }
      i = end;
    } else if (text[i] === "{") {
      const end = text.indexOf("}", i);
      if (end < 0 || !/^\{\s*\d+\s*[,}]/.test(text.slice(i))) {
        return false;
      }
      i = end;
    }
  }
  return true;
}
