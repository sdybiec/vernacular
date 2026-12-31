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
 * The values dialog: edits a many-valued field's values as the desktop's FeatureValuesDialog does. On the left are
 * the values to choose from, filtered by what is typed above them, or a field to type a new value in; on the right,
 * the field's values in order.
 *
 * - A unique feature's chosen values are not offered again.
 * - A typed value is checked as it is typed, and the dialog says what is wrong with it.
 * - Add stops at the feature's upper bound, and OK waits until there are as many values as its lower bound.
 * - Double-clicking a choice adds it, and double-clicking a value removes it. Removing a typed value puts it back in
 *   the field, to correct it.
 *
 * For a feature map, the values are those of all its lists in their one order, and the choices those of every list. A
 * value that fits several lists is added to the one that the user picks, and shown with its list's name.
 *
 * OK sets the values as one undoable change.
 */

import { createFeatureMapEntry, isFeatureMapEntry, type EStructuralFeature } from "@emf-sapwood/core";
import { sameValue } from "../feature-maps.ts";
import type { Field } from "../layouts.ts";
import { el } from "./base.ts";
import { msg } from "../texts.ts";

export const VALUES_STYLE = `
dialog.values { min-width: 34em; }
dialog.values .columns { display: grid; grid-template-columns: 1fr auto 1fr; gap: 8px; align-items: start; }
dialog.values .column { display: grid; gap: 4px; }
dialog.values select[multiple] { min-height: 10em; width: 100%; font: inherit; }
dialog.values input { font: inherit; padding: 3px 6px; }
dialog.values .moves { display: grid; gap: 4px; align-self: center; }
dialog.values .problem { color: var(--_error); min-height: 1.2em; font-size: 0.9em; }
dialog.values .buttons, dialog.which-list .buttons { display: flex; justify-content: flex-end; gap: 6px; margin-top: 8px; }
`;

let nextId = 1;

/**
 * Opens the values dialog for a many-valued field in `host`, a shadow root or element. Resolves true if OK set new
 * values, false if the dialog was cancelled or left them as they were.
 */
export function editValues(host: ParentNode, field: Field): Promise<boolean> {
  const feature = field.feature;
  if (feature === null || !field.many) {
    throw new Error(`${field.label} is not many-valued`);
  }
  const id = `vn-values-${nextId++}`;
  const presentation = field.form.presentation;
  const lower = feature.lowerBound;
  const upper = feature.upperBound;
  const unique = feature.unique;
  const values = field.values;
  const original = [...values];
  const lists = field.mixed ? new Map([...field.listChoices].map(([list, each]) => [list, new Set(each)])) : null;
  const countOf = (list: EStructuralFeature, held: readonly unknown[]) =>
    held.filter((each) => isFeatureMapEntry(each) && each.eStructuralFeature === list).length;
  /** The lists of a feature map that can take a value beside those held. */
  const listsFor = (value: unknown, held: readonly unknown[]) => [...lists!.keys()].filter((list) =>
    lists!.get(list)!.has(value)
    && !(list.unique && held.some((each) => isFeatureMapEntry(each) && each.eStructuralFeature === list && each.value === value))
    && (list.upperBound < 0 || countOf(list, held) < list.upperBound));
  /** A value as the dialog lists it: with its list's name, if another list could hold it. */
  const textOfValue = (value: unknown) => {
    const text = field.textOf(value);
    return isFeatureMapEntry(value) && field.lists.filter((list) => list.eType?.isInstance(value.value) === true).length > 1
      ? `${text} (${presentation.nameOf(value.eStructuralFeature)})` : text;
  };
  const offered = field.choosesValues ? field.choices.filter((choice) => choice !== null) : null;

  return new Promise((resolve) => {
    const heading = el("h2", { id: `${id}-title` },
      msg("values.of", field.label, presentation.labelText(field.form.object)));

    // The left: choices with a filter, or a typed value.
    const filter = el("input", { id: `${id}-filter`, type: "search", placeholder: msg("values.typeToFilter"),
      "aria-label": msg("values.filterChoices") });
    const choiceList = el("select", { id: `${id}-choices`, multiple: "", "aria-label": msg("values.choices") });
    const typed = el("input", { id: `${id}-value`, type: field.isDay ? "date" : "text", "aria-describedby": `${id}-problem` });
    const problem = el("div", { id: `${id}-problem`, class: "problem", role: "status" });
    const left = offered !== null
      ? el("div", { class: "column" }, el("label", { for: `${id}-choices` }, msg("values.choicesLabel")), filter, choiceList)
      : el("div", { class: "column" }, el("label", { for: `${id}-value` }, msg("values.value")), typed, problem);

    // The right: the values, in order.
    const valueList = el("select", { id: `${id}-list`, multiple: "", "aria-label": field.label });
    const right = el("div", { class: "column" }, el("label", { for: `${id}-list` }, `${field.label}:`), valueList);

    const add = el("button", { type: "button" }, msg("values.add"));
    const remove = el("button", { type: "button" }, msg("values.remove"));
    const up = el("button", { type: "button" }, msg("values.up"));
    const down = el("button", { type: "button" }, msg("values.down"));
    const moves = el("div", { class: "moves" }, add, remove, up, down);

    const ok = el("button", { type: "button" }, msg("values.ok"));
    const cancel = el("button", { type: "button" }, msg("values.cancel"));
    const bounds = el("p", { id: `${id}-bounds`, class: "bounds" });
    const dialog = el("dialog", { class: "values", role: "dialog", "aria-labelledby": `${id}-title`,
      "aria-describedby": `${id}-bounds` },
      heading, el("div", { class: "columns" }, left, moves, right), bounds, el("div", { class: "buttons" }, ok, cancel));

    const full = () => upper > 0 && values.length >= upper;
    const shown = () => (offered ?? []).filter((choice) =>
      (lists !== null ? listsFor(choice, values).length > 0 : !(unique && values.includes(choice)))
      && field.textOf(choice).toLowerCase().includes(filter.value.trim().toLowerCase()));
    let showing: unknown[] = [];
    let parsed: { value: unknown } | null = null;

    const selected = (list: HTMLSelectElement) =>
      [...list.options].filter((option) => option.selected).map((option) => Number(option.value));

    const refreshChoices = () => {
      showing = shown();
      const keep = new Set(selected(choiceList).map((i) => showing[i]));
      choiceList.replaceChildren(...showing.map((choice, i) => {
        const option = el("option", { value: String(i) }, field.textOf(choice));
        option.selected = keep.has(choice);
        return option;
      }));
    };
    const refreshValues = (select: readonly number[] = selected(valueList)) => {
      valueList.replaceChildren(...values.map((value, i) => {
        const option = el("option", { value: String(i) }, textOfValue(value));
        option.selected = select.includes(i);
        return option;
      }));
    };
    const check = () => {
      parsed = null;
      problem.textContent = "";
      typed.removeAttribute("aria-invalid");
      const text = typed.value;
      if (text === "") {
        return;
      }
      try {
        const value = field.parseValue(text);
        if (unique && values.some((each) => each === value || (field.isDay && Number(each) === Number(value)))) {
          problem.textContent = msg("values.alreadyHas", field.label, field.textOf(value));
        } else {
          parsed = { value };
        }
      } catch (e) {
        problem.textContent = e instanceof Error ? e.message : String(e);
      }
      if (problem.textContent !== "") {
        typed.setAttribute("aria-invalid", "true");
      }
    };
    const update = () => {
      const chosen = selected(valueList);
      add.disabled = full() || (offered !== null ? selected(choiceList).length === 0 : parsed === null);
      remove.disabled = chosen.length === 0;
      up.disabled = chosen.length === 0 || chosen.includes(0);
      down.disabled = chosen.length === 0 || chosen.includes(values.length - 1);
      const short = [...(lists?.keys() ?? [])].filter((list) => countOf(list, values) < list.lowerBound);
      ok.disabled = values.length < lower || short.length > 0;
      bounds.textContent = [
        ...limitText(field.label, lower, upper),
        ...short.map((list) => list.lowerBound === 1 ? msg("values.needsOne", presentation.nameOf(list))
          : msg("values.needsSeveral", presentation.nameOf(list), list.lowerBound)),
      ].join(" ");
    };

    /** The entries that add chosen values to the feature map; none if the user picks no list for one. */
    const entriesFor = async (chosen: readonly unknown[]) => {
      const adding: unknown[] = [];
      // Several values that fit the same lists go in the same one: the user is asked once.
      const answers = new Map<string, EStructuralFeature>();
      for (const value of chosen) {
        const fitting = listsFor(value, [...values, ...adding]);
        if (fitting.length === 0) {
          continue;
        }
        const key = fitting.map((list) => list.name).join();
        const list = fitting.length === 1 ? fitting[0] : answers.get(key)
          ?? await askForList(dialog, field.textOf(value), fitting.map((each) => [each, presentation.nameOf(each) ?? ""]));
        if (list === null) {
          return [];
        }
        if (fitting.length > 1) {
          answers.set(key, list);
        }
        adding.push(createFeatureMapEntry(list, value));
      }
      return adding;
    };
    const doAdd = async () => {
      if (full()) {
        return;
      }
      if (offered !== null) {
        const chosen = selected(choiceList).map((i) => showing[i]);
        const picks = lists === null ? chosen : await entriesFor(chosen);
        const room = upper > 0 ? upper - values.length : picks.length;
        const start = values.length;
        values.push(...picks.slice(0, room));
        refreshChoices();
        refreshValues(values.map((_, i) => i).filter((i) => i >= start));
      } else if (parsed !== null) {
        values.push(parsed.value);
        typed.value = "";
        check();
        refreshValues([values.length - 1]);
        typed.focus();
      }
      update();
    };
    const doRemove = () => {
      const chosen = selected(valueList);
      if (chosen.length === 0) {
        return;
      }
      const removed = chosen.map((i) => values[i]);
      for (const i of [...chosen].sort((a, b) => b - a)) {
        values.splice(i, 1);
      }
      if (offered === null && removed.length === 1) {
        typed.value = field.typedText(removed[0]);
        check();
      } else {
        refreshChoices();
      }
      refreshValues([Math.min(chosen[0], values.length - 1)].filter((i) => i >= 0));
      update();
    };
    const move = (by: -1 | 1) => {
      const chosen = selected(valueList).sort((a, b) => by < 0 ? a - b : b - a);
      if (chosen.length === 0 || chosen.includes(by < 0 ? 0 : values.length - 1)) {
        return;
      }
      for (const i of chosen) {
        [values[i], values[i + by]] = [values[i + by], values[i]];
      }
      refreshValues(chosen.map((i) => i + by));
      update();
    };

    const finish = (changed: boolean) => {
      dialog.close();
      dialog.remove();
      resolve(changed);
    };

    filter.addEventListener("input", () => {
      refreshChoices();
      update();
    });
    choiceList.addEventListener("change", update);
    choiceList.addEventListener("dblclick", () => void doAdd());
    choiceList.addEventListener("keydown", (event) => {
      if (event.key === "Enter") {
        event.preventDefault();
        void doAdd();
      }
    });
    typed.addEventListener("input", () => {
      check();
      update();
    });
    typed.addEventListener("keydown", (event) => {
      if (event.key === "Enter") {
        event.preventDefault();
        void doAdd();
      }
    });
    valueList.addEventListener("change", update);
    valueList.addEventListener("dblclick", doRemove);
    valueList.addEventListener("keydown", (event) => {
      if (event.key === "Delete") {
        event.preventDefault();
        doRemove();
      }
    });
    add.addEventListener("click", () => void doAdd());
    remove.addEventListener("click", doRemove);
    up.addEventListener("click", () => move(-1));
    down.addEventListener("click", () => move(1));
    ok.addEventListener("click", () => {
      if (ok.disabled) {
        return;
      }
      const same = values.length === original.length && values.every((value, i) => sameValue(value, original[i]));
      if (!same) {
        field.setValues(values);
      }
      finish(!same);
    });
    cancel.addEventListener("click", () => finish(false));
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      finish(false);
    });

    refreshChoices();
    refreshValues([]);
    update();
    host.append(dialog);
    dialog.showModal();
    (offered !== null ? filter : typed).focus();
  });
}

/** How many values a field takes, in a sentence; none if it takes any number. */
function limitText(label: string, lower: number, upper: number): string[] {
  if (lower > 0 && upper > 0) {
    return [msg("values.takesBetween", label, lower, upper)];
  }
  if (lower > 0) {
    return [lower === 1 ? msg("values.takesAtLeastOne", label) : msg("values.takesAtLeast", label, lower)];
  }
  return upper <= 0 ? [] : [upper === 1 ? msg("values.takesAtMostOne", label) : msg("values.takesAtMost", label, upper)];
}

/** Asks which of several lists a value goes in; resolves null if the user cancels. */
function askForList(
  host: ParentNode,
  value: string,
  lists: readonly (readonly [EStructuralFeature, string])[],
): Promise<EStructuralFeature | null> {
  const id = `vn-values-${nextId++}`;
  return new Promise((resolve) => {
    const dialog = el("dialog", { class: "which-list", role: "dialog", "aria-labelledby": `${id}-title` },
      el("p", { id: `${id}-title` }, msg("values.whichList", value)));
    const finish = (list: EStructuralFeature | null) => {
      dialog.close();
      dialog.remove();
      resolve(list);
    };
    const button = (text: string, list: EStructuralFeature | null) => {
      const made = el("button", { type: "button" }, text);
      made.addEventListener("click", () => finish(list));
      return made;
    };
    dialog.append(el("div", { class: "buttons" }, ...lists.map(([list, name]) => button(name, list)), button(msg("values.cancel"), null)));
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      event.stopPropagation(); // the values dialog around it stays open
      finish(null);
    });
    host.append(dialog);
    dialog.showModal();
  });
}
