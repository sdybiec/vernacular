// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Vernacular's headless core for the browser.
export * from "./annotations.ts";
export * from "./behavior.ts";
export { dayText, isDay, onDayChange, parseDay, storedDay, today } from "./days.ts";
export * from "./operations.ts";
export * from "./reactions.ts";
export * from "./columns.ts";
export * from "./condition.ts";
export * from "./decorators.ts";
export * from "./choice-search.ts";
export * from "./clipboard.ts";
export * from "./clipboard-text.ts";
export * from "./deletion.ts";
export * from "./drag-and-drop.ts";
export * from "./dependencies.ts";
export * from "./diagram-layout.ts";
export * from "./diagram-editing.ts";
export * from "./diagrams.ts";
export * from "./feature-maps.ts";
export * from "./file.ts";
export * from "./find.ts";
export { Fix, type ModelChanges } from "./fixes.ts";
export * from "./known.ts";
export * from "./label.ts";
export * from "./metamodels.ts";
export * from "./navigator.ts";
export { modelText, registerModelTexts } from "./model-texts.ts";
export * from "./packages.ts";
export { IncomingReferences } from "./incoming.ts";
export * from "./path.ts";
export * from "./policies.ts";
export * from "./preferences.ts";
export * from "./presentation.ts";
export * from "./set-values.ts";
export * from "./transfer.ts";
export * from "./tree.ts";
export * from "./sorting.ts";
export {
  type Texts, type TextKey, type TextsLoader, language, languages, locale, msg, onLanguageChange, pageLanguage, registerTexts, useLanguage,
} from "./texts.ts";
export { ENGLISH } from "./texts/en.ts";
export * from "./layouts.ts";
export * from "./initialization.ts";
export * from "./validation.ts";
export { KeyChecks, type KeyProblem, type KeyTarget } from "./keys.ts";
export * from "./actions.ts";
export * from "./document.ts";
export * from "./offline.ts";
export * from "./history.ts";
