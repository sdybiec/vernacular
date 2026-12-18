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

import { EAttribute, EClass, EEnum, EReference, type EObject } from "@emf-sapwood/core";

import type { Field, FormPage, ObjectForm } from "../layouts.ts";
import { attempt, el, moveIndex, VernacularElement } from "./base.ts";

let nextId = 1;

export class FormElement extends VernacularElement {
  #form: ObjectForm | null = null;
  #object: EObject | null = null;
  #page = 0;
  readonly #id = `vn-form-${nextId++}`;

  protected css(): string {
    return `
:host { padding: 8px; }
h2 { font-size: 1.1em; margin: 0 0 8px; }
[role="tablist"] { display: flex; gap: 2px; border-bottom: 1px solid var(--vn-border, #d2d2d7); margin-bottom: 8px; }
[role="tab"] { border: 0; background: none; font: inherit; padding: 4px 10px; cursor: pointer; }
[role="tab"][aria-selected="true"] { border-bottom: 2px solid var(--vn-accent, #0b63ce); background: none; }
fieldset { border: 1px solid var(--vn-border, #e5e5ea); border-radius: 4px; margin: 0 0 8px; padding: 6px 10px 10px; }
legend { font-weight: 600; padding: 0 4px; }
fieldset.plain { border: 0; padding: 0; }
.fields { display: grid; gap: 6px 16px; }
.field { display: grid; grid-template-columns: minmax(8em, max-content) 1fr; align-items: center; gap: 2px 8px; }
.field label { color: var(--vn-label, #3a3a3c); }
.field input:not([type="checkbox"]), .field select { font: inherit; padding: 3px 6px; min-width: 0; width: 100%;
  border: 1px solid var(--vn-border, #c7c7cc); border-radius: 3px; background: var(--vn-input, #fff); color: inherit; }
.field [aria-invalid="true"] { border-color: var(--vn-error, #c4161c); }
.field output { padding: 3px 0; }
.message { grid-column: 2; font-size: 0.9em; }
.required::after { content: " *"; color: var(--vn-error, #c4161c); }
`;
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
      this.replace(el("div", { class: "empty" }, "Nothing selected"));
      return;
    }
    if (this.#form === null || this.#form.object !== object) {
      this.#form = model.form(object);
    }
    const form = this.#form;
    const pages = form.shownPages;
    if (pages.length === 0) {
      this.replace(el("div", { class: "empty" }, "Nothing to fill in"));
      return;
    }
    const focusedId = (this.root.activeElement as HTMLElement | null)?.id ?? null;
    this.#page = Math.min(this.#page, pages.length - 1);
    const nodes: Node[] = [el("h2", {}, model.presentation.labelText(object))];
    const panelId = `${this.#id}-panel`;
    if (pages.length > 1) {
      const tabs = el("div", { role: "tablist", "aria-label": "Pages" });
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
          const to = moveIndex(event.key, i, pages.length, "ArrowLeft", "ArrowRight");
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
    this.replace(...nodes);
    if (focusedId !== null && focusedId !== "") {
      this.root.getElementById(focusedId)?.focus();
    }
  }

  #show(page: number): void {
    this.#page = page;
    this.render();
  }

  #panel(page: FormPage, id: string, labelledBy: string | null): HTMLElement {
    const form = this.#form!;
    const panel = el("form", {
      id,
      role: labelledBy === null ? null : "tabpanel",
      "aria-labelledby": labelledBy,
      "aria-label": labelledBy === null ? page.title : null,
    });
    panel.addEventListener("submit", (event) => event.preventDefault());
    for (const section of page.sections) {
      if (!form.isShown(section)) {
        continue;
      }
      const fields = section.fields.filter((field) => field.shown);
      if (fields.length === 0) {
        continue;
      }
      const title = section.layout.title;
      const set = el("fieldset", { class: title === null ? "plain" : null });
      if (title !== null) {
        set.append(el("legend", {}, title));
      }
      const grid = el("div", {
        class: "fields",
        style: `grid-template-columns: repeat(${section.layout.columns}, minmax(0, 1fr))`,
      });
      for (const field of fields) {
        grid.append(this.#field(field));
      }
      set.append(grid);
      panel.append(set);
    }
    return panel;
  }

  #field(field: Field): HTMLElement {
    const model = this.model!;
    const form = this.#form!;
    const index = form.fields.indexOf(field);
    const id = `${this.#id}-field-${index}`;
    const messageId = `${id}-message`;
    const problem = field.feature === null ? null : model.problems.problem(form.object, field.feature);
    const message = field.error ?? problem?.message ?? null;
    const severity = field.error !== null ? "error" : problem?.severity ?? null;
    const row = el("div", { class: "field" });
    const label = el("label", { for: id, class: field.required ? "required" : null }, field.label);
    if (field.description !== null) {
      label.title = field.description;
    }
    const editor = this.#editor(field, id);
    if (message !== null) {
      editor.setAttribute("aria-describedby", messageId);
      if (severity === "error") {
        editor.setAttribute("aria-invalid", "true");
      }
    }
    if (field.required) {
      editor.setAttribute("aria-required", "true");
    }
    row.append(label, editor);
    if (message !== null) {
      row.append(el("div", { id: messageId, class: `message severity-${severity}` }, message));
    }
    return row;
  }

  /** The editor for a field: read-only text, a check box, a list of choices, or a text field. */
  #editor(field: Field, id: string): HTMLElement {
    const model = this.model!;
    const feature = field.feature;
    const report = () => this.render();
    if (feature === null || !field.editable) {
      return el("output", { id, "aria-readonly": "true" }, field.text);
    }
    const type = feature.eType;
    const widget = field.widget;
    if (feature instanceof EAttribute && type !== null && /^(boolean|java\.lang\.Boolean)$/.test(type.instanceClassName ?? "")
      && widget !== "text") {
      const box = el("input", { id, type: "checkbox" });
      box.checked = field.value === true;
      box.addEventListener("change", () => {
        field.setValue(box.checked);
        report();
      });
      return box;
    }
    if (type instanceof EEnum || (feature instanceof EReference && type instanceof EClass)) {
      const choices = field.choices;
      const select = el("select", { id });
      choices.forEach((choice, i) => {
        const text = choice === null ? "" : model.presentation.text(choice) ?? "";
        const option = el("option", { value: String(i) }, text);
        option.selected = choice === field.value || (choice === null && (field.value === null || field.value === undefined));
        select.append(option);
      });
      select.addEventListener("change", () => {
        field.setValue(choices[Number(select.value)]);
        report();
      });
      return select;
    }
    const input = el("input", {
      id,
      type: model.presentation.isPassword(feature) ? "password" : "text",
      autocomplete: model.presentation.isPassword(feature) ? "off" : null,
    });
    input.value = model.presentation.isPassword(feature) ? String(field.value ?? "") : field.text;
    input.addEventListener("change", () => {
      attempt(() => field.setText(input.value), () => undefined);
      report();
    });
    input.addEventListener("keydown", (event) => {
      if (event.key === "Escape") {
        input.value = field.text;
      }
    });
    return input;
  }
}
