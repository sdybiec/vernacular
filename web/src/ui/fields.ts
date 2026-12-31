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
 * Fields as `<vn-form>` and `<vn-new-object>` show them: a page's sections as groups of fields, and a value editor per
 * field, chosen by the feature's type.
 */

import { EAttribute, EClass, EEnum, EReference } from "@emf-sapwood/core";

import { isYesOrNo } from "../known.ts";
import type { Field, FormPage, ObjectForm } from "../layouts.ts";
import type { Presentation } from "../presentation.ts";
import { attempt, el } from "./base.ts";
import { ChoiceSearch } from "../choice-search.ts";
import { CHOICE_STYLE, choiceField } from "./choice-field.ts";
import { chosen, edits, setChoices, settled, settledText } from "./update.ts";
import { editValues } from "./values.ts";
import { msg } from "../texts.ts";

export const FIELD_STYLE = `
fieldset { border: 1px solid var(--_border-soft); border-radius: 4px; margin: 0 0 8px; padding: 6px 10px 10px; }
legend { font-weight: 600; padding: 0 4px; }
fieldset.plain { border: 0; padding: 0; }
.fields { display: grid; gap: 6px 16px; }
.field { display: grid; grid-template-columns: minmax(8em, max-content) 1fr; align-items: center; gap: 2px 8px; }
.field label { color: var(--_label); }
.field input:not([type="checkbox"]), .field select { font: inherit; padding: 3px 6px; min-width: 0; width: 100%;
  border: 1px solid var(--_border-strong); border-radius: 3px; background: var(--_input); color: inherit; }
.field [aria-invalid="true"] { border-color: var(--_error); }
.field output { padding: 3px 0; }
.field .values { display: flex; gap: 6px; align-items: center; min-width: 0; }
.field .values output { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.message { grid-column: 2; font-size: 0.9em; }
.required::after { content: " *"; color: var(--_error); }
${CHOICE_STYLE}`;

export interface FieldOptions {
  /** A message shown below the editor, or null. */
  readonly message: string | null;
  readonly severity: string | null;
  /** Called after the user changes the value. */
  readonly changed: () => void;
}

/** The fields that had many choices: going through a large model for them again takes too long for each drawing. */
const searchedFields = new WeakSet<Field>();

/** A page's shown sections, each a group of its shown fields in its columns, inside a form element. */
export function pagePanel(
  form: ObjectForm,
  page: FormPage,
  attributes: Record<string, string | null>,
  row: (field: Field) => HTMLElement,
): HTMLFormElement {
  const panel = el("form", attributes);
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
      grid.append(row(field));
    }
    set.append(grid);
    panel.append(set);
  }
  return panel;
}

/** A field's label, editor and message. */
export function fieldRow(field: Field, id: string, presentation: Presentation, options: FieldOptions): HTMLElement {
  const messageId = `${id}-message`;
  const row = el("div", { class: "field" });
  const label = el("label", { for: id, class: field.required ? "required" : null }, field.label);
  if (field.description !== null) {
    label.title = field.description;
  }
  const shown = edits(fieldEditor(field, id, presentation, options.changed), field);
  // A many-valued field's state belongs to its values, not to the group around them and their Edit button.
  const editor = shown.classList.contains("values") ? shown.querySelector("output")!
    : shown.classList.contains("choice") ? shown.querySelector("input")! : shown;
  if (options.message !== null) {
    editor.setAttribute("aria-describedby", messageId);
    if (options.severity === "error") {
      editor.setAttribute("aria-invalid", "true");
    }
  }
  if (field.required && !(editor instanceof HTMLOutputElement)) {
    editor.setAttribute("aria-required", "true");
  }
  row.append(label, shown);
  if (options.message !== null) {
    row.append(el("div", { id: messageId, class: `message severity-${options.severity}` }, options.message));
  }
  return row;
}

/**
 * The editor for a field: read-only text, a check box, a list of choices or a field that finds one of many, a text field, or for a many-valued field
 * its values with an Edit button that opens the values dialog.
 */
export function fieldEditor(field: Field, id: string, presentation: Presentation, changed: () => void): HTMLElement {
  const feature = field.feature;
  if (feature === null || !field.editable) {
    return el("output", { id }, field.text);
  }
  if (field.many) {
    return valuesEditor(field, id, changed);
  }
  const type = feature.eType;
  const widget = field.widget;
  if (isYesOrNo(feature) && widget !== "text") {
    return checkBox(field, { id }, changed);
  }
  if (type instanceof EEnum || (feature instanceof EReference && type instanceof EClass)) {
    const choices = searchedFields.has(field) ? null : field.choices;
    if (choices === null || ChoiceSearch.isLong(choices)) {
      searchedFields.add(field);
      return choiceField({
        id,
        text: field.text,
        choices: () => field.choices,
        textOf: (choice) => presentation.text(choice) ?? "",
        pick: (choice) => {
          field.setValue(choice);
          changed();
        },
      }).element;
    }
    const select = el("select", { id });
    if (field.value == null && !choices.includes(null)) {
      choices.unshift(null); // or the list would show its first choice, which nobody has made
    }
    choices.forEach((choice, i) => {
      const text = choice === null ? "" : presentation.text(choice) ?? "";
      const option = el("option", { value: String(i) }, text);
      option.selected = choice === field.value || (choice === null && (field.value === null || field.value === undefined));
      select.append(option);
    });
    setChoices(select, choices);
    select.addEventListener("change", () => {
      field.setValue(chosen(select));
      changed();
    });
    return select;
  }
  const input = el("input", {
    id,
    type: presentation.isPassword(feature) ? "password" : field.isDay ? "date" : "text",
    autocomplete: presentation.isPassword(feature) ? "off" : null,
  });
  const text = () => field.typedText(field.value);
  input.value = text();
  settled(input);
  const set = () => {
    settled(input);
    attempt(() => field.setText(input.value), () => undefined);
    changed();
  };
  if (field.isDay) {
    whenDayGiven(input, set);
  } else {
    input.addEventListener("change", set);
  }
  input.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      input.value = text();
    }
  });
  return input;
}

/** The check box for a yes or no; if it can be unknown, it goes from unknown, neither on nor off, to yes, to no and back. */
export function checkBox(field: Field, attributes: Record<string, string>, changed: () => void): HTMLInputElement {
  const box = el("input", { ...attributes, type: "checkbox" });
  const show = () => {
    box.checked = field.value === true;
    box.indeterminate = field.canBeUnknown && (field.value ?? null) === null;
  };
  show();
  box.addEventListener("change", () => {
    const value = field.value ?? null;
    field.setValue(!field.canBeUnknown ? box.checked : value === null ? true : value === true ? false : null);
    show();
    changed();
  });
  return box;
}

/**
 * Calls `set` when the user picks a day in a date field's calendar, or has typed one and leaves the field or presses Enter.
 * The browser tells of a change at each digit that makes a day, such as the year 2 on the way to 2026. A day that is only
 * partly typed is forgotten.
 */
function whenDayGiven(input: HTMLInputElement, set: () => void): void {
  let typing = false;
  const done = () => {
    typing = false;
    if (input.validity.badInput) {
      input.value = settledText(input);
    } else if (input.value !== settledText(input)) {
      set();
    }
  };
  input.addEventListener("keydown", (event) => {
    if (event.key === "Enter") {
      done();
    } else {
      typing = true;
    }
  });
  input.addEventListener("change", () => {
    if (!typing) {
      done();
    }
  });
  input.addEventListener("blur", done);
}

/** A many-valued field: its values as text, and Edit…, which opens the values dialog. */
function valuesEditor(field: Field, id: string, changed: () => void): HTMLElement {
  // The row's label names the values; the button says what it edits.
  const text = el("output", { id, "aria-live": "polite" }, field.text);
  const edit = el("button", { id: `${id}-edit`, type: "button", "aria-label": msg("fields.editOne", field.label),
    title: field.required ? msg("fields.required") : null }, msg("fields.edit"));
  edit.addEventListener("click", () => {
    void editValues(edit.getRootNode() as ParentNode, field).then((set) => {
      if (set || field.error !== null) {
        changed();
      } else {
        edit.focus();
      }
    });
  });
  return el("div", { class: "values" }, text, edit);
}
