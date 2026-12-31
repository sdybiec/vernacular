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
 * `<vn-new-object>`: the wizard that asks for a new object's values before it is added, as the desktop's: its class's
 * wizard pages (else pages by category) with Back and Next, fields shown and enabled as their conditions say, and
 * Finish once every shown page is complete and the class's initializer finds no problem. Finish adds the object in
 * one undoable command; Cancel leaves the model as it was. A page, or the whole wizard, can be replaced per class.
 */

import type { EClass, EObject } from "@emf-sapwood/core";

import type { NewChild } from "../document.ts";
import type { NewObjectForm } from "../initialization.ts";
import type { Field, FormPage } from "../layouts.ts";
import { el, VernacularElement } from "./base.ts";
import { FIELD_STYLE, fieldRow, pagePanel } from "./fields.ts";
import { updateNodes } from "./update.ts";
import { VALUES_STYLE } from "./values.ts";
import { msg } from "../texts.ts";

/** A page written by the application, in place of a page of fields or of the whole wizard. */
export interface ReplacementPage {
  /** What the page shows. Input and change events from it refresh the wizard's buttons. */
  readonly element: HTMLElement;
  /** Whether the user has given what the page needs; true if absent. */
  complete?(): boolean;
}

/** Makes a replacement on the form, which it fills in; the class's initializer still checks it and adds the object. */
export type ReplacementFactory = (form: NewObjectForm) => ReplacementPage;

/**
 * Wizards and pages replaced per class, as the desktop's `WizardReplacements`, used for subclasses too unless they
 * have their own.
 */
export class WizardReplacements {
  readonly #wizards = new Map<EClass, ReplacementFactory>();
  readonly #pages = new Map<EClass, Map<string, ReplacementFactory>>();

  /** Replaces a class's whole wizard. It opens even for a class without pages. */
  wizard(eClass: EClass, factory: ReplacementFactory): this {
    this.#wizards.set(eClass, factory);
    return this;
  }

  /** Replaces one of a class's pages, named by its title; it is skipped while the page's condition doesn't hold. */
  page(eClass: EClass, title: string, factory: ReplacementFactory): this {
    let pages = this.#pages.get(eClass);
    if (pages === undefined) {
      pages = new Map();
      this.#pages.set(eClass, pages);
    }
    pages.set(title, factory);
    return this;
  }

  wizardFor(eClass: EClass): ReplacementFactory | null {
    for (const owner of ownersOf(eClass)) {
      const factory = this.#wizards.get(owner);
      if (factory !== undefined) {
        return factory;
      }
    }
    return null;
  }

  pageFor(eClass: EClass, title: string): ReplacementFactory | null {
    for (const owner of ownersOf(eClass)) {
      const factory = this.#pages.get(owner)?.get(title);
      if (factory !== undefined) {
        return factory;
      }
    }
    return null;
  }

  /** Whether a new object needs a wizard: its class's is replaced, or its form has pages to show. */
  needsWizard(form: NewObjectForm): boolean {
    return this.wizardFor(form.object.eClass()) !== null || form.shownPages.length > 0;
  }
}

function ownersOf(eClass: EClass): EClass[] {
  return [eClass, ...[...eClass.eAllSuperTypes].reverse()];
}

let nextId = 1;

interface Frame {
  readonly dialog: HTMLDialogElement;
  readonly heading: HTMLElement;
  readonly pageTitle: HTMLElement;
  readonly body: HTMLElement;
  readonly status: HTMLElement;
  readonly back: HTMLButtonElement;
  readonly next: HTMLButtonElement;
  readonly finish: HTMLButtonElement;
}

export class NewObjectElement extends VernacularElement {
  /** The wizards and pages the application replaces. */
  replacements = new WizardReplacements();
  #form: NewObjectForm | null = null;
  #page = 0;
  #message: string | null = null;
  #touched = new Set<FormPage>();
  /** Whether a pointer is down on the buttons, and whether a change waits for it to be drawn. */
  #pressing = false;
  #waiting = false;
  #replaced = new Map<string, ReplacementPage>();
  #whole: ReplacementPage | null = null;
  #frame: Frame | null = null;
  /** The page shown, when the wizard made it rather than the application. */
  #panel: HTMLElement | null = null;
  #done: ((object: EObject | null) => void) | null = null;
  readonly #id = `vn-new-object-${nextId++}`;

  protected css(): string {
    return `
:host { display: contents; }
dialog { border: 1px solid var(--_border-strong); border-radius: 6px; padding: 0; min-width: 28em; max-width: 90vw;
  color: inherit; background: var(--_background); }
dialog::backdrop { background: rgb(0 0 0 / 0.2); }
header { padding: 10px 14px 4px; }
h2 { font-size: 1.1em; margin: 0; }
h3 { font-size: 1em; font-weight: 600; margin: 4px 0 0; color: var(--_label); }
.body { padding: 8px 14px; }
.status { min-height: 1.4em; padding: 0 14px; font-size: 0.9em; }
footer { display: flex; justify-content: flex-end; gap: 6px; padding: 8px 14px 12px; }
footer button { font: inherit; padding: 3px 12px; }
${FIELD_STYLE}
${VALUES_STYLE}`;
  }

  /** The form being filled in, or null when the wizard isn't open. */
  get form(): NewObjectForm | null {
    return this.#form;
  }

  /**
   * Makes a new object of a kind the document's New offers: through the wizard when its class has pages or a
   * replacement, else at once. Resolves with the object once it is added, or null on Cancel; rejects when it can't be
   * added.
   */
  create(parent: EObject, child: NewChild): Promise<EObject | null> {
    const model = this.model;
    if (model === null) {
      return Promise.reject(new Error("The wizard has no document"));
    }
    this.#done?.(null);
    const form = model.newObject(parent, child);
    if (!this.replacements.needsWizard(form)) {
      try {
        return Promise.resolve(model.finish(form));
      } catch (e) {
        return Promise.reject(e);
      }
    }
    this.#form = form;
    this.#page = 0;
    this.#message = null;
    this.#touched = new Set();
    this.#replaced = new Map();
    const whole = this.replacements.wizardFor(child.eClass);
    this.#whole = whole === null ? null : whole(form);
    return new Promise((resolve) => {
      this.#done = resolve;
      this.render();
      const dialog = this.#frame!.dialog;
      if (!dialog.open) {
        dialog.showModal();
      }
      this.#focusFirst();
    });
  }

  /** Closes the wizard as Cancel does, leaving the model as it was. */
  cancel(): void {
    this.#close(null);
  }

  protected render(): void {
    const form = this.#form;
    if (form === null) {
      this.#frame = null;
      this.replace();
      return;
    }
    const model = this.model!;
    const frame = this.#frame ?? this.#makeFrame();
    const focusedId = (this.root.activeElement as HTMLElement | null)?.id ?? null;
    const pages = this.#whole === null ? form.shownPages : [];
    this.#page = Math.max(0, Math.min(this.#page, pages.length - 1));
    const page = pages[this.#page] ?? null;
    const title = msg("newObject.new", model.presentation.nameOf(form.object.eClass()));
    frame.heading.textContent = title;
    frame.pageTitle.textContent = page === null ? "" : page.title;
    frame.pageTitle.hidden = page === null || (pages.length === 1 && page.title === title);
    let content: HTMLElement | null = null;
    let panel: HTMLElement | null = null;
    if (this.#whole !== null) {
      content = this.#whole.element;
    } else if (page !== null) {
      content = this.#replacement(page)?.element
        ?? (panel = pagePanel(form.form, page, { "aria-label": page.title }, (field) => this.#field(field, page)));
    }
    if (content === null) {
      frame.body.replaceChildren();
    } else if (panel !== null && this.#panel !== null && frame.body.firstChild === this.#panel) {
      updateNodes(frame.body, [this.#panel], [panel], null);
      panel = frame.body.firstChild as HTMLElement;
    } else if (frame.body.firstChild !== content) {
      frame.body.replaceChildren(content);
    }
    this.#panel = panel;
    const problem = this.#message ?? (page === null ? null : this.#touched.has(page) ? this.#problemOn(page) : null);
    frame.status.textContent = problem ?? "";
    frame.back.hidden = pages.length <= 1;
    frame.next.hidden = pages.length <= 1;
    frame.back.disabled = this.#page === 0;
    this.#refreshButtons();
    if (focusedId !== null && focusedId !== "" && this.root.activeElement?.id !== focusedId) {
      this.root.getElementById(focusedId)?.focus();
    }
  }

  /** The dialog and the parts of it that stay while it is open, so a click after a change still lands. */
  #makeFrame(): Frame {
    const headingId = `${this.#id}-title`;
    const heading = el("h2", { id: headingId });
    const pageTitle = el("h3");
    const body = el("div", { class: "body" });
    const status = el("div", { class: "status severity-error", role: "alert" });
    const back = el("button", { type: "button" }, msg("newObject.back"));
    const next = el("button", { type: "button" }, msg("newObject.next"));
    const finish = el("button", { type: "button" }, msg("newObject.finish"));
    const cancel = el("button", { type: "button" }, msg("newObject.cancel"));
    back.addEventListener("click", () => this.#go(-1));
    next.addEventListener("click", () => this.#go(1));
    finish.addEventListener("click", () => this.#finish());
    cancel.addEventListener("click", () => this.cancel());
    const footer = el("footer", {}, back, next, finish, cancel);
    const dialog = el("dialog", { "aria-labelledby": headingId }, el("header", {}, heading, pageTitle), body, status, footer);
    dialog.addEventListener("cancel", (event) => {
      event.preventDefault();
      this.cancel();
    });
    // Pressing a button takes the focus from a changed field, whose message would move the button from under the pointer
    // before the click: what changes is drawn once the pointer is up and the click has landed.
    footer.addEventListener("pointerdown", () => {
      this.#pressing = true;
      const up = () => {
        document.removeEventListener("pointerup", up, true);
        document.removeEventListener("pointercancel", up, true);
        setTimeout(() => {
          this.#pressing = false;
          if (this.#waiting) {
            this.#waiting = false;
            this.render();
          }
        });
      };
      document.addEventListener("pointerup", up, true);
      document.addEventListener("pointercancel", up, true);
    });
    dialog.addEventListener("input", () => this.#refreshButtons());
    dialog.addEventListener("change", () => this.#refreshButtons());
    this.#frame = { dialog, heading, pageTitle, body, status, back, next, finish };
    this.replace(dialog);
    return this.#frame;
  }


  /** Updates what can be pressed: on every render, and on input from a page the application wrote. */
  #refreshButtons(): void {
    const form = this.#form;
    const frame = this.#frame;
    if (form === null || frame === null) {
      return;
    }
    const pages = this.#whole === null ? form.shownPages : [];
    const page = pages[this.#page] ?? null;
    frame.next.disabled = page === null || this.#page >= pages.length - 1 || this.#problemOn(page) !== null;
    frame.finish.disabled = !this.#complete(pages);
  }


  #replacement(page: FormPage): ReplacementPage | null {
    const form = this.#form!;
    const cached = this.#replaced.get(page.title);
    if (cached !== undefined) {
      return cached;
    }
    const factory = this.replacements.pageFor(form.object.eClass(), page.title);
    if (factory === null) {
      return null;
    }
    const made = factory(form);
    this.#replaced.set(page.title, made);
    return made;
  }

  #problemOn(page: FormPage): string | null {
    const replacement = this.#replacement(page);
    if (replacement !== null) {
      return replacement.complete?.() === false ? msg("newObject.isntComplete", page.title) : null;
    }
    return this.#form!.problemOn(page);
  }

  #complete(pages: readonly FormPage[]): boolean {
    const form = this.#form!;
    if (this.#whole !== null) {
      return this.#whole.complete?.() !== false && form.check().length === 0;
    }
    return pages.every((page) => this.#problemOn(page) === null) && form.check().length === 0;
  }

  #field(field: Field, page: FormPage): HTMLElement {
    const form = this.#form!;
    const index = form.form.fields.indexOf(field);
    const edited = this.#touched.has(page);
    const problem = field.error ?? (edited ? form.checkProblem(field) : null);
    const key = problem === null && edited ? form.form.keyProblem(field) : null;
    return fieldRow(field, `${this.#id}-field-${index}`, this.model!.presentation, {
      message: problem ?? key?.message ?? null,
      // A key that can be shared doesn't keep the object from being added, so it is only a warning.
      severity: problem !== null || key?.rejected ? "error" : key === null ? null : "warning",
      changed: () => {
        this.#touched.add(page);
        this.#message = null;
        if (this.#pressing) {
          this.#waiting = true;
        } else {
          this.render();
        }
      },
    });
  }

  #go(by: number): void {
    const pages = this.#form!.shownPages;
    const page = pages[this.#page];
    if (by > 0 && page !== undefined && this.#problemOn(page) !== null) {
      this.#touched.add(page);
      this.render();
      return;
    }
    this.#page = Math.max(0, Math.min(pages.length - 1, this.#page + by));
    this.render();
    this.#focusFirst();
  }

  #finish(): void {
    const model = this.model!;
    const form = this.#form!;
    try {
      this.#close(model.finish(form));
    } catch (e) {
      this.#message = e instanceof Error ? e.message : String(e);
      this.render();
    }
  }

  #close(object: EObject | null): void {
    const done = this.#done;
    this.#done = null;
    this.#frame?.dialog?.close();
    this.#form = null;
    this.#whole = null;
    this.#replaced = new Map();
    this.render();
    done?.(object);
  }

  #focusFirst(): void {
    const target = this.#frame?.dialog?.querySelector<HTMLElement>(".body input, .body select, .body textarea, .body button")
      ?? this.#frame?.dialog?.querySelector<HTMLElement>("footer button:not([disabled])");
    target?.focus();
  }
}
