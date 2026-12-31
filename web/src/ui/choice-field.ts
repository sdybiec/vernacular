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
 * A field that finds one of many choices by what is typed, for values with too many for a drop-down list. It follows the
 * WAI-ARIA combobox pattern with a list below it:
 *
 * - Typing lists the choices that have the words typed. Down, or Ctrl+Space, lists every choice.
 * - Up and Down move through the list, Enter or a click picks a choice, and Escape closes the list.
 * - Leaving the field picks the choice whose label is the text, or none if it is empty and may be. Any other text goes,
 *   and the value's comes back, as it does for Escape without a list.
 */

import { ChoiceSearch, type FoundChoice } from "../choice-search.ts";
import { el } from "./base.ts";
import { settled, settledText } from "./update.ts";
import { msg } from "../texts.ts";

/** How many choices the list shows at most; it says how many more there are. */
const SHOWN = 100;

export const CHOICE_STYLE = `
.choice { display: block; min-width: 0; }
.choice input { width: 100%; }
.choices { position: fixed; inset: auto; margin: 0; padding: 0; border: 1px solid var(--_border-strong); overflow: hidden;
  background: var(--_background); color: var(--_text); box-shadow: 0 4px 12px rgb(0 0 0 / 15%); font: var(--_font); text-align: left; }
.choices:popover-open { display: flex; flex-direction: column; }
.choices ul { list-style: none; margin: 0; padding: 0; max-height: none; min-height: 0; overflow: auto; }
.choices li { padding: 3px 8px; cursor: default; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.choices .more { padding: 3px 8px; color: var(--_muted); }
.choices .more:empty { display: none; }
`;

export interface ChoiceFieldOptions {
  /** The input's id. */
  readonly id: string;
  /** Attributes of the input, such as its `aria-label`. */
  readonly attributes?: Record<string, string | null>;
  /** The label of the value, empty for none. */
  readonly text: string;
  /** What was typed before, when the field is made again while it is edited. */
  readonly typed?: string;
  /** The choices, with null among them if there may be none. */
  readonly choices: () => readonly unknown[];
  readonly textOf: (choice: unknown) => string;
  /** Called when the user picks a choice. */
  readonly pick: (choice: unknown) => void;
  /** Called with the text as it is typed. */
  readonly typing?: (text: string) => void;
  /** Called when the focus leaves, instead of picking what the text says. */
  readonly left?: () => void;
}

/** The field, and what its text stands for. */
export interface ChoiceField {
  readonly element: HTMLElement;
  readonly input: HTMLInputElement;
  /** The choice the text stands for if it was changed, or null if it wasn't, or stands for none. */
  typed(): { readonly value: unknown } | null;
}

/** Makes a field that finds a choice. */
export function choiceField(options: ChoiceFieldOptions): ChoiceField {
  const listId = `${options.id}-choices`;
  const input = el("input", { id: options.id, type: "text", role: "combobox", autocomplete: "off", spellcheck: "false",
    "aria-autocomplete": "list", "aria-expanded": "false", "aria-haspopup": "listbox", "aria-controls": listId, ...options.attributes });
  const list = el("ul", { id: listId, role: "listbox", "aria-label": msg("choiceField.choices") });
  const more = el("div", { class: "more", role: "status" });
  const popup = el("div", { class: "choices", popover: "manual" }, list, more);
  const element = el("span", { class: "choice" }, input, popup);
  input.value = options.text;
  settled(input);
  input.value = options.typed ?? options.text;
  /** The value's label, which the text goes back to; it changes when the form is drawn again. */
  const shown = () => settledText(input);

  let search: ChoiceSearch | null = null;
  let found: readonly FoundChoice[] = [];
  let active = -1;
  let isOpen = false;

  const searching = () => search ??= new ChoiceSearch(options.choices(), options.textOf);
  const activate = (index: number) => {
    active = index;
    [...list.children].forEach((item, i) => item.setAttribute("aria-selected", String(i === index)));
    if (index < 0) {
      input.removeAttribute("aria-activedescendant");
    } else {
      input.setAttribute("aria-activedescendant", list.children[index].id);
      list.children[index].scrollIntoView({ block: "nearest" });
    }
  };
  /** Keeps the list beside the field while it is open, as the form may be scrolled. */
  const follow = () => {
    if (isOpen && input.isConnected) {
      place();
      requestAnimationFrame(follow);
    }
  };
  const place = () => {
    const box = input.getBoundingClientRect();
    const below = window.innerHeight - box.bottom - 8;
    const above = box.top - 8;
    const up = below < 160 && above > below;
    Object.assign(popup.style, {
      left: `${box.left}px`,
      minWidth: `${box.width}px`,
      maxWidth: `${Math.max(box.width, window.innerWidth - box.left - 8)}px`,
      maxHeight: `${Math.min(280, up ? above : below)}px`,
      top: up ? "auto" : `${box.bottom}px`,
      bottom: up ? `${window.innerHeight - box.top}px` : "auto",
    });
  };
  const close = () => {
    if (isOpen) {
      isOpen = false;
      popup.hidePopover();
      input.setAttribute("aria-expanded", "false");
      activate(-1);
    }
  };
  const open = (text: string) => {
    const { first, total } = searching().find(text, SHOWN);
    found = first;
    list.replaceChildren(...first.map((choice, i) => {
      const item = el("li", { id: `${listId}-${i}`, role: "option", "aria-selected": "false" }, choice.label);
      item.addEventListener("click", () => pick(choice.value));
      return item;
    }));
    more.textContent = total === 0 ? msg("choiceField.noMatches") : total > first.length ? msg("choiceField.more", total - first.length) : "";
    if (!isOpen) {
      isOpen = true;
      popup.showPopover();
      input.setAttribute("aria-expanded", "true");
      requestAnimationFrame(follow);
    }
    place();
    activate(first.length > 0 && text.trim() !== "" ? 0 : -1);
  };
  const reset = () => {
    close();
    search = null;
    input.value = shown();
    options.typing?.(input.value);
  };
  const pick = (value: unknown) => {
    input.value = value === null ? "" : options.textOf(value);
    settled(input);
    reset();
    options.pick(value);
  };
  const typed = () => {
    if (input.value === shown()) {
      return null;
    }
    if (input.value.trim() === "") {
      return options.choices().includes(null) ? { value: null } : null;
    }
    return searching().exactly(input.value);
  };
  /** Picks what the text stands for, or puts the value's back. */
  const settle = () => {
    const choice = typed();
    if (choice === null) {
      reset();
    } else {
      pick(choice.value);
    }
  };

  // The list keeps the focus in the field.
  popup.addEventListener("mousedown", (event) => event.preventDefault());
  input.addEventListener("focus", () => {
    if (options.typed !== undefined && input.value !== shown()) {
      open(input.value); // made again while the user was typing
    }
  });
  input.addEventListener("input", () => {
    options.typing?.(input.value);
    open(input.value);
  });
  input.addEventListener("keydown", (event) => {
    const handled = () => {
      event.preventDefault();
      event.stopImmediatePropagation();
    };
    if (event.key === "ArrowDown" || event.key === "ArrowUp") {
      handled();
      if (!isOpen) {
        open(input.value === shown() ? "" : input.value);
        const at = found.findIndex((choice) => choice.label === shown());
        activate(at >= 0 ? at : found.length > 0 ? 0 : -1);
      } else if (found.length > 0) {
        activate(event.key === "ArrowDown" ? (active + 1) % found.length : active <= 0 ? found.length - 1 : active - 1);
      }
    } else if (event.key === " " && event.ctrlKey) {
      handled();
      open("");
    } else if (event.key === "Enter") {
      if (isOpen && active >= 0) {
        handled();
        pick(found[active].value);
      } else if (options.left === undefined) {
        settle();
      }
    } else if (event.key === "Escape" && (isOpen || (options.left === undefined && input.value !== shown()))) {
      handled();
      if (isOpen) {
        close();
      } else {
        reset();
      }
    }
  });
  input.addEventListener("blur", () => {
    close();
    if (options.left !== undefined) {
      options.left();
    } else {
      settle();
    }
    search = null;
  });
  return { element, input, typed };
}
