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
 * `<vn-form>`: the selected object laid out as its form layout says: pages as tabs, sections as
 * groups of fields, and a value editor per field, chosen by the feature's type. A change is a command
 * on the document, so it can be undone.
 */

import type { DocumentChange } from "../document.ts";
import type { EObject } from "@emf-sapwood/core";

import type { Field, FormPage, ObjectForm } from "../layouts.ts";
import { el, moveIndex, VernacularElement } from "./base.ts";
import { FIELD_STYLE, fieldRow, pagePanel } from "./fields.ts";
import { VALUES_STYLE } from "./values.ts";
import { msg } from "../texts.ts";

let nextId = 1;

export class FormElement extends VernacularElement {
  #form: ObjectForm | null = null;
  #object: EObject | null = null;
  #page = 0;
  /** The page to show again in a form made afresh, by its title. */
  #pageTitle: string | null = null;
  readonly #id = `vn-form-${nextId++}`;

  protected css(): string {
    return `
:host { padding: 8px; }
h2 { font-size: 1.1em; margin: 0 0 8px; }
[role="tablist"] { display: flex; gap: 2px; border-bottom: 1px solid var(--_border); margin-bottom: 8px; }
[role="tab"] { border: 0; background: none; font: inherit; padding: 4px 10px; cursor: pointer; }
[role="tab"][aria-selected="true"] { border-bottom: 2px solid var(--_accent); background: none; }
${FIELD_STYLE}
${VALUES_STYLE}`;
  }

  /** The object shown: the selection's only object, unless set. */
  get object(): EObject | null {
    return this.#object;
  }

  set object(object: EObject | null) {
    if (object === this.#object) {
      return;
    }
    this.#object = object;
    this.#page = 0;
    this.#form = null;
    this.render();
  }

  /** The model's files may lay the form out differently: makes it afresh, showing the same page. */
  protected changed(change: DocumentChange): void {
    if (change === "settings" && this.#form !== null) {
      this.#pageTitle ??= this.#form.shownPages[this.#page]?.title ?? null;
      this.#form = null;
    }
    super.changed(change);
  }

  protected selectionChanged(): void {
    this.object = this.selection.length === 1 ? this.selection[0] : null;
  }

  /** The form model behind the element, for tests and hosts. */
  get form(): ObjectForm | null {
    return this.#form;
  }

  protected render(): void {
    const model = this.model;
    const object = this.#object;
    if (model === null || object === null || object.eResource() === null) {
      this.#form = null;
      this.replace(el("div", { class: "empty" }, msg("form.nothingSelected")));
      return;
    }
    if (this.#form === null || this.#form.object !== object) {
      this.#form = model.form(object);
    }
    const form = this.#form;
    const pages = form.shownPages;
    if (pages.length === 0) {
      this.replace(el("div", { class: "empty" }, msg("form.nothingToFillIn")));
      return;
    }
    const focusedId = (this.root.activeElement as HTMLElement | null)?.id ?? null;
    if (this.#pageTitle !== null) {
      const same = pages.findIndex((page) => page.title === this.#pageTitle);
      this.#page = same >= 0 ? same : this.#page;
      this.#pageTitle = null;
    }
    this.#page = Math.min(this.#page, pages.length - 1);
    const nodes: ChildNode[] = [el("h2", {}, model.presentation.labelText(object))];
    const panelId = `${this.#id}-panel`;
    if (pages.length > 1) {
      const tabs = el("div", { role: "tablist", "aria-label": msg("form.pages") });
      pages.forEach((page, i) => {
        const tab = el("button", {
          role: "tab",
          type: "button",
          id: `${this.#id}-tab-${i}`,
          "aria-selected": String(i === this.#page),
          "aria-controls": panelId,
          tabindex: i === this.#page ? 0 : -1,
        }, page.title);
        tab.addEventListener("click", () => this.#show(i));
        tab.addEventListener("keydown", (event) => {
          const to = moveIndex(event.key, i, this.#form?.shownPages.length ?? 0, "ArrowLeft", "ArrowRight");
          if (to !== null) {
            event.preventDefault();
            this.#show(to);
            this.root.getElementById(`${this.#id}-tab-${to}`)?.focus();
          }
        });
        tabs.append(tab);
      });
      nodes.push(tabs);
    }
    nodes.push(this.#panel(pages[this.#page], panelId, pages.length > 1 ? `${this.#id}-tab-${this.#page}` : null));
    this.update(...nodes);
    if (focusedId !== null && focusedId !== "" && this.root.activeElement?.id !== focusedId) {
      this.root.getElementById(focusedId)?.focus();
    }
  }

  #show(page: number): void {
    this.#page = page;
    this.render();
  }

  #panel(page: FormPage, id: string, labelledBy: string | null): HTMLElement {
    return pagePanel(this.#form!, page, {
      id,
      role: labelledBy === null ? null : "tabpanel",
      "aria-labelledby": labelledBy,
      "aria-label": labelledBy === null ? page.title : null,
    }, (field) => this.#field(field));
  }


  #field(field: Field): HTMLElement {
    const model = this.model!;
    const form = this.#form!;
    const problem = field.feature === null ? null
      : [field.feature, ...field.lists].map((each) => model.problems.problem(form.object, each))
        .find((each) => each !== null) ?? null;
    const key = field.error === null && problem === null ? form.keyProblem(field) : null;
    return fieldRow(field, `${this.#id}-field-${form.fields.indexOf(field)}`, model.presentation, {
      message: field.error ?? problem?.message ?? key?.message ?? null,
      severity: field.error !== null ? "error" : problem?.severity ?? (key === null ? null : key.rejected ? "error" : "warning"),
      changed: () => this.render(),
    });
  }
}
