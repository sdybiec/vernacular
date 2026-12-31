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
 * Vernacular's user interface for the browser: standard custom elements, defined when this module
 * is imported. `<vn-app>` is a whole application; the others can be placed on any page.
 */

import { AppElement } from "./app.ts";
import { ComparisonElement } from "./comparison.ts";
import { ConflictsElement } from "./conflicts.ts";
import { DiagramElement } from "./diagram.ts";
import { FindElement } from "./find.ts";
import { FormElement } from "./form.ts";
import { HistoryElement } from "./history.ts";
import { NavigatorElement } from "./navigator.ts";
import { NewObjectElement } from "./new-object.ts";
import { PreferencesElement } from "./preferences.ts";
import { ProblemsElement } from "./problems.ts";
import { TableElement } from "./table.ts";
import { TreeTableElement } from "./tree-table.ts";
import { useLanguage } from "../texts.ts";

export * from "./app.ts";
export * from "./base.ts";
export * from "./comparison.ts";
export * from "./conflicts.ts";
export * from "./delete.ts";
export * from "./diagram.ts";
export * from "./find.ts";
export * from "./form.ts";
export * from "./history.ts";
export * from "./navigator.ts";
export * from "./new-object.ts";
export * from "./preferences.ts";
export * from "./problems.ts";
export * from "./table.ts";
export * from "./theme.ts";
export * from "./tree-table.ts";
export * from "./values.ts";

/** The elements, by tag name. */
export const ELEMENTS = {
  "vn-navigator": NavigatorElement,
  "vn-table": TableElement,
  "vn-tree-table": TreeTableElement,
  "vn-form": FormElement,
  "vn-new-object": NewObjectElement,
  "vn-problems": ProblemsElement,
  "vn-find": FindElement,
  "vn-preferences": PreferencesElement,
  "vn-diagram": DiagramElement,
  "vn-conflicts": ConflictsElement,
  "vn-history": HistoryElement,
  "vn-comparison": ComparisonElement,
  "vn-app": AppElement,
} as const;

for (const [name, element] of Object.entries(ELEMENTS)) {
  if (customElements.get(name) === undefined) {
    customElements.define(name, element);
  }
}

// In the page's language as soon as its texts are loaded; an application can wait for that before it shows anything.
void useLanguage();

declare global {
  interface HTMLElementTagNameMap {
    "vn-navigator": NavigatorElement;
    "vn-table": TableElement;
    "vn-tree-table": TreeTableElement;
    "vn-form": FormElement;
    "vn-new-object": NewObjectElement;
    "vn-problems": ProblemsElement;
    "vn-find": FindElement;
    "vn-preferences": PreferencesElement;
    "vn-diagram": DiagramElement;
    "vn-conflicts": ConflictsElement;
    "vn-history": HistoryElement;
    "vn-comparison": ComparisonElement;
    "vn-app": AppElement;
  }
}
