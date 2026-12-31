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
 * `<vn-preferences>`: the declared preferences on pages, as the desktop's preference pages: one for those without a
 * category, titled by {@link PreferencesElement.pageTitle}, then one for each category, in the order they were first
 * declared. A value is kept as soon as it is changed and is valid; Restore Defaults sets a page's values back.
 */

import { Preferences, parsePreference, type Preference, type Theme } from "../preferences.ts";
import { BASE_STYLE, el, moveIndex } from "./base.ts";
import { msg, onLanguageChange } from "../texts.ts";

const STYLE = `
:host { padding: 0; }
.pages { display: grid; grid-template-columns: auto 1fr; min-height: 100%; }
.pages.single { grid-template-columns: 1fr; }
[role="tablist"] { display: flex; flex-direction: column; gap: 2px; padding: 8px 4px; border-right: 1px solid var(--_border);
  background: var(--_header); }
[role="tab"] { font: inherit; text-align: left; border: 0; background: none; padding: 3px 12px; border-radius: 3px; color: inherit; }
[role="tabpanel"] { padding: 8px 12px; }
h2 { font-size: 1.05em; margin: 0 0 8px; }
.fields { display: grid; grid-template-columns: auto minmax(160px, 1fr); gap: 6px 10px; align-items: center; }
.check { grid-column: 1 / -1; display: flex; gap: 6px; align-items: center; }
input, select { font: inherit; }
.error { grid-column: 2; color: var(--_error); }
.error:empty { display: none; }
.buttons { display: flex; justify-content: flex-end; margin-top: 12px; }
`;

interface Page {
  readonly title: string;
  readonly category: string | null;
  readonly preferences: readonly Preference[];
}

export class PreferencesElement extends HTMLElement {
  readonly root: ShadowRoot;
  /** The preferences shown; the default ones unless set. */
  #preferences: Preferences = Preferences.default;
  /** The title of the page of preferences without a category. */
  #title: string | null = null;
  #themes = false;
  #page = 0;
  #stop: (() => void) | null = null;
  #stopLanguage: (() => void) | null = null;
  #theme: HTMLSelectElement | null = null;
  readonly #controls = new Map<string, HTMLInputElement | HTMLSelectElement>();

  constructor() {
    super();
    this.root = this.attachShadow({ mode: "open" });
    const style = document.createElement("style");
    style.textContent = BASE_STYLE + STYLE;
    this.root.append(style);
  }

  get preferences(): Preferences {
    return this.#preferences;
  }

  set preferences(preferences: Preferences) {
    this.#preferences = preferences;
    if (this.isConnected) {
      this.#listen();
      this.render();
    }
  }

  /** The title of the page of preferences without a category, such as the application's name; "General" unless set. */
  get pageTitle(): string {
    return this.#title ?? msg("preferences.general");
  }

  set pageTitle(title: string) {
    this.#title = title;
    this.render();
  }

  /** Whether the page of preferences without a category starts with the theme to show the app in; not unless set. */
  get themes(): boolean {
    return this.#themes;
  }

  set themes(themes: boolean) {
    this.#themes = themes;
    this.render();
  }

  connectedCallback(): void {
    this.#stopLanguage?.();
    this.#stopLanguage = onLanguageChange(() => this.render());
    this.#listen();
    this.render();
  }

  disconnectedCallback(): void {
    this.#stopLanguage?.();
    this.#stopLanguage = null;
    this.#stop?.();
    this.#stop = null;
  }

  /** The pages: the one without a category if any preference has none, then one per category. */
  pages(): readonly Page[] {
    const declared = this.#preferences.allDeclared();
    const categories = [...new Set([...(this.#themes ? [null] : []), ...declared.map((each) => each.category)])];
    return categories
      .sort((a, b) => (a === null ? -1 : b === null ? 1 : 0))
      .map((category) => ({
        title: category ?? this.pageTitle,
        category,
        preferences: declared.filter((each) => each.category === category),
      }));
  }

  /** Shows the page at `index`, or with that title. */
  showPage(page: number | string): void {
    const pages = this.pages();
    const index = typeof page === "number" ? page : pages.findIndex((each) => each.title === page);
    if (index >= 0 && index < pages.length) {
      this.#page = index;
      this.render();
    }
  }

  /** Builds the pages again, as after preferences were declared. */
  render(): void {
    for (const child of [...this.root.childNodes].slice(1)) {
      child.remove();
    }
    this.#controls.clear();
    this.#theme = null;
    const pages = this.pages();
    if (pages.length === 0) {
      this.root.append(el("p", { class: "empty" }, msg("preferences.thereAreNoPreferences")));
      return;
    }
    this.#page = Math.min(this.#page, pages.length - 1);
    const page = pages[this.#page];
    const panel = el("div", { role: "tabpanel", id: "vn-preferences-page", "aria-labelledby": `vn-preferences-tab-${this.#page}` },
      el("h2", { id: "vn-preferences-heading" }, page.title), this.#fields(page));
    const restore = el("button", { type: "button" }, msg("preferences.restoreDefaults"));
    restore.addEventListener("click", () => {
      page.preferences.forEach((each) => this.#preferences.reset(each.name));
      if (this.#themes && page.category === null) {
        this.#preferences.theme = null;
      }
      this.render();
    });
    panel.append(el("div", { class: "buttons" }, restore));
    if (pages.length === 1) {
      panel.removeAttribute("role");
      panel.removeAttribute("aria-labelledby");
      this.root.append(el("div", { class: "pages single" }, panel));
      return;
    }
    const tablist = el("div", { role: "tablist", "aria-label": msg("preferences.preferencePages"), "aria-orientation": "vertical" });
    pages.forEach((each, i) => {
      const tab = el("button", {
        type: "button",
        role: "tab",
        id: `vn-preferences-tab-${i}`,
        "aria-controls": "vn-preferences-page",
        "aria-selected": String(i === this.#page),
        tabindex: i === this.#page ? 0 : -1,
      }, each.title);
      tab.addEventListener("click", () => this.showPage(i));
      tab.addEventListener("keydown", (event) => {
        const to = moveIndex(event.key, i, pages.length);
        if (to !== null) {
          event.preventDefault();
          this.showPage(to);
          this.root.getElementById(`vn-preferences-tab-${to}`)?.focus();
        }
      });
      tablist.append(tab);
    });
    this.root.append(el("div", { class: "pages" }, tablist, panel));
  }

  #fields(page: Page): HTMLElement {
    const fields = el("div", { class: "fields" });
    if (this.#themes && page.category === null) {
      const select = el("select", { id: "vn-preference-theme" });
      for (const [value, label] of [["", msg("preferences.system")], ["light", msg("preferences.light")], ["dark", msg("preferences.dark")]]) {
        select.append(el("option", { value }, label));
      }
      select.value = this.#preferences.theme ?? "";
      select.addEventListener("change", () => {
        this.#preferences.theme = select.value === "" ? null : select.value as Theme;
      });
      this.#theme = select;
      fields.append(el("label", { for: select.id }, msg("preferences.theme")), select);
    }
    page.preferences.forEach((preference, i) => {
      const id = `vn-preference-${i}`;
      const value = this.#preferences.get(preference.name);
      if (preference.kind === "boolean") {
        const check = el("input", { type: "checkbox", id });
        check.checked = value === true;
        check.addEventListener("change", () => this.#preferences.set(preference.name, check.checked));
        this.#controls.set(preference.name, check);
        fields.append(el("div", { class: "check" }, check, el("label", { for: id }, preference.label)));
        return;
      }
      const error = el("span", { class: "error", id: `${id}-error`, role: "alert" });
      let control: HTMLInputElement | HTMLSelectElement;
      if (preference.kind === "choice") {
        const select = el("select", { id });
        for (const choice of preference.choices) {
          select.append(el("option", { value: choice }, choice));
        }
        select.value = String(value);
        select.addEventListener("change", () => this.#preferences.set(preference.name, select.value));
        control = select;
      } else {
        const input = el("input", {
          type: "text",
          id,
          inputmode: preference.kind === "integer" ? "numeric" : null,
          "aria-describedby": error.id,
        });
        input.value = String(value);
        input.addEventListener("change", () => this.#take(preference, input, error));
        control = input;
      }
      this.#controls.set(preference.name, control);
      fields.append(el("label", { for: id }, `${preference.label}:`), control, error);
    });
    return fields;
  }

  /** Keeps what was typed if it is a value of the preference's kind; otherwise says why not and keeps the value. */
  #take(preference: Preference, input: HTMLInputElement, error: HTMLElement): void {
    try {
      parsePreference(preference.label, preference.kind, input.value, preference.choices);
    } catch (e) {
      input.setAttribute("aria-invalid", "true");
      error.textContent = e instanceof Error ? e.message : String(e);
      return;
    }
    input.removeAttribute("aria-invalid");
    error.textContent = "";
    this.#preferences.set(preference.name, input.value);
  }

  #listen(): void {
    this.#stop?.();
    const stops = [
      this.#preferences.listen((name) => this.#show(name)),
      this.#preferences.listenTheme(() => {
        if (this.#theme !== null) {
          this.#theme.value = this.#preferences.theme ?? "";
        }
      }),
    ];
    this.#stop = () => stops.forEach((stop) => stop());
  }

  /** Shows a value changed elsewhere, as by code or another tab, unless it is being typed. */
  #show(name: string): void {
    const control = this.#controls.get(name);
    if (control === undefined || control.getAttribute("aria-invalid") === "true") {
      return;
    }
    const value = this.#preferences.get(name);
    if (control instanceof HTMLInputElement && control.type === "checkbox") {
      control.checked = value === true;
    } else if (this.root.activeElement !== control || control instanceof HTMLSelectElement) {
      control.value = String(value);
    }
  }
}
