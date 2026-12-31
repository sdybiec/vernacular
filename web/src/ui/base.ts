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
 * What every Vernacular element shares: the document it shows, the selection, labels with icons and
 * decorations, and the CSS custom properties that style them.
 */

import { updateNodes } from "./update.ts";
import type { EObject } from "@emf-sapwood/core";

import type { DocumentChange, VernacularDocument } from "../document.ts";
import type { Corner, Decoration } from "../decorators.ts";
import type { LabelSegment } from "../label.ts";
import type { TreeNode } from "../navigator.ts";
import type { Severity } from "../validation.ts";
import { decorationsOf } from "../offline.ts";
import { THEME_STYLE } from "./theme.ts";
import { Labels, msg, onLanguageChange } from "../texts.ts";

/** Sent when an element's selection changes; it bubbles out of shadow roots. */
export const SELECT_EVENT = "vn-select";

/** Sent by an element with a message for the status line, such as why a cell can't be edited; `vn-app` shows it. */
export const STATUS_EVENT = "vn-status";

export interface SelectDetail {
  readonly objects: readonly EObject[];
  /** The navigator node chosen, when the navigator sent it. */
  readonly node?: TreeNode;
}

/** The look every element shares, in the theme's colors, which pages change through custom properties: see `theme.ts`. */
export const BASE_STYLE = `${THEME_STYLE}:host {
  display: block;
  box-sizing: border-box;
  font: var(--_font);
  color: var(--_text);
  background: var(--_background);
  overflow: auto;
  /* So that a row given the focus isn't left under a table's header. */
  scroll-padding-top: 2em;
  overflow-anchor: none;
}
:host([hidden]) { display: none; }
* { box-sizing: border-box; }
:focus-visible { outline: 2px solid var(--_focus); outline-offset: -2px; }
[aria-selected="true"] { background: var(--_selection); }
.label { display: inline-flex; align-items: center; gap: 4px; min-width: 0; }
.icon { position: relative; display: inline-block; width: 16px; height: 16px; flex: none; }
.icon img { width: 16px; height: 16px; }
.icon img.grayed { filter: grayscale(1); opacity: 0.5; }
.icon img.decoration { position: absolute; width: 8px; height: 8px; }
.decoration.topLeft { top: -1px; left: -1px; }
.decoration.topRight { top: -1px; right: -1px; }
.decoration.bottomLeft { bottom: -1px; left: -1px; }
.decoration.bottomRight { bottom: -1px; right: -1px; }
.bold { font-weight: 600; }
.italic { font-style: italic; }
.qualifier { color: var(--_qualifier); }
.counter { color: var(--_counter); }
.decorations { color: var(--_decorations); }
.severity-error { color: var(--_error); }
.severity-warning { color: var(--_warning); }
.severity-info { color: var(--_info); }
.empty { color: var(--_muted); padding: 8px; }
`;

/** A custom element showing a Vernacular document, refreshed whenever it changes. */
export abstract class VernacularElement extends HTMLElement {
  readonly root: ShadowRoot;
  /** The texts that stay while the element lives, which follow the language. */
  protected readonly labels = new Labels();
  #stopLanguage: (() => void) | null = null;
  #document: VernacularDocument | null = null;
  #stop: (() => void) | null = null;
  #selection: readonly EObject[] = [];
  #scheduled = false;

  constructor() {
    super();
    this.root = this.attachShadow({ mode: "open" });
    const style = document.createElement("style");
    style.textContent = BASE_STYLE + this.css();
    this.root.append(style);
  }

  /** The element's own CSS, after the shared style. */
  protected css(): string {
    return "";
  }

  /** The document shown, or null for none. */
  get model(): VernacularDocument | null {
    return this.#document;
  }

  set model(document: VernacularDocument | null) {
    if (document === this.#document) {
      return;
    }
    this.#stop?.();
    this.#stop = null;
    this.#document = document;
    this.#selection = [];
    if (document !== null) {
      this.#stop = document.onChange((change) => {
        if (change === "root") {
          // Its objects are others now: show it as a document just given.
          this.model = null;
          this.model = document;
        } else {
          this.changed(change);
        }
      });
    }
    this.render();
  }

  get selection(): readonly EObject[] {
    return this.#selection;
  }

  /** Sets what is selected without announcing it, as the shell does to keep elements in step. */
  set selection(objects: readonly EObject[]) {
    this.#selection = [...objects];
    this.selectionChanged();
  }

  connectedCallback(): void {
    this.#stopLanguage?.();
    this.#stopLanguage = onLanguageChange(() => this.languageChanged());
    this.languageChanged();
  }

  /** Another language is in use: shows everything again in it. */
  protected languageChanged(): void {
    this.labels.show();
    this.render();
  }

  disconnectedCallback(): void {
    this.#stopLanguage?.();
    this.#stopLanguage = null;
    this.#stop?.();
    this.#stop = null;
  }

  /** Selects objects and announces it. */
  protected select(objects: readonly EObject[], node?: TreeNode): void {
    this.#selection = [...objects];
    this.selectionChanged();
    this.dispatchEvent(new CustomEvent<SelectDetail>(SELECT_EVENT, {
      detail: node === undefined ? { objects } : { objects, node },
      bubbles: true,
      composed: true,
    }));
  }

  /** Sends a message for the status line. */
  protected status(message: string): void {
    this.dispatchEvent(new CustomEvent<string>(STATUS_EVENT, { detail: message, bubbles: true, composed: true }));
  }

  /** The document changed; by default renders again, once per task. */
  protected changed(_change: DocumentChange): void {
    if (this.#scheduled) {
      return;
    }
    this.#scheduled = true;
    queueMicrotask(() => {
      this.#scheduled = false;
      this.render();
    });
  }

  protected selectionChanged(): void {
    this.render();
  }

  protected abstract render(): void;

  /** Nodes {@link replace} leaves in place, after the others, such as an open dialog. */
  protected readonly kept = new Set<Node>();

  /** Shows the nodes given as {@link replace} does, but keeps the controls shown now that edit the same things. */
  protected update(...nodes: ChildNode[]): void {
    const shown = [...this.root.childNodes].slice(1);
    updateNodes(this.root, shown.filter((child) => !this.kept.has(child)), nodes,
      shown.find((child) => this.kept.has(child)) ?? null);
  }

  /** Replaces everything after the style, except what is {@link kept}, with the nodes given. */
  protected replace(...nodes: Node[]): void {
    for (const child of [...this.root.childNodes].slice(1)) {
      if (!this.kept.has(child)) {
        child.remove();
      }
    }
    const anchor = [...this.root.childNodes].find((child) => this.kept.has(child)) ?? null;
    for (const node of nodes) {
      this.root.insertBefore(node, anchor);
    }
  }

}

/** Makes an element with attributes and children; text is always set as text, never as markup. */
export function el<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  attributes: Record<string, string | number | boolean | null | undefined> = {},
  ...children: (Node | string)[]
): HTMLElementTagNameMap[K] {
  const element = document.createElement(tag);
  for (const [name, value] of Object.entries(attributes)) {
    if (value === null || value === undefined || value === false) {
      continue;
    }
    if (name === "class") {
      element.className = String(value);
    } else {
      element.setAttribute(name, value === true ? "" : String(value));
    }
  }
  element.append(...children);
  return element;
}

/** An icon, or the space for one, with decorations in its corners. */
export function decoratedIcon(image: string | null, decorations: ReadonlyMap<Corner, Decoration>): HTMLElement {
  const icon = el("span", { class: "icon", "aria-hidden": "true" });
  if (image !== null) {
    icon.append(el("img", { src: image, alt: "" }));
  }
  for (const [corner, decoration] of decorations) {
    icon.append(el("img", { class: `decoration ${corner}`, src: decoration.image, alt: "" }));
  }
  return icon;
}

/** A label's text with its styles. */
export function styledText(segments: readonly LabelSegment[]): HTMLElement {
  const text = el("span");
  for (const segment of segments) {
    const classes = [segment.bold ? "bold" : "", segment.italic ? "italic" : "", segment.color ?? ""]
      .filter((each) => each !== "").join(" ");
    text.append(classes === "" ? segment.text : el("span", { class: classes }, segment.text));
  }
  return text;
}

/** An object's icon, decorations and styled label, as the navigator, tables and problems show it. */
export function objectLabel(model: VernacularDocument, object: EObject): HTMLElement {
  const presentation = model.presentation;
  const label = el("span", { class: "label" });
  const image = presentation.imageOf(object);
  const decorations = decorationsOf(model, object);
  if (image !== null || decorations.size > 0) {
    label.append(decoratedIcon(image, decorations));
  }
  label.append(styledText(presentation.labelSegments(object)));
  const tooltip = presentation.tooltipText(object);
  if (tooltip !== null) {
    label.title = tooltip;
  }
  return label;
}

/** Images found to have no `-disabled` one beside them, which are grayed instead. */
const withoutDisabled = new Set<string>();

/**
 * An icon that isn't an object's: a group's, a menu item's or a tool's. A disabled one is the image made for that,
 * `NAME-disabled.svg` beside `NAME.svg`, if there is one, and otherwise the same image in grays.
 */
export function plainIcon(image: string, disabled = false): HTMLElement {
  const img = el("img", { src: image, alt: "" });
  const other = disabled ? disabledImage(image) : null;
  if (disabled && (other === null || withoutDisabled.has(image))) {
    img.classList.add("grayed");
  } else if (other !== null) {
    img.addEventListener("error", () => {
      withoutDisabled.add(image);
      img.classList.add("grayed");
      img.src = image;
    }, { once: true });
    img.src = other;
  }
  return el("span", { class: "icon", "aria-hidden": "true" }, img);
}

/** The address an image's disabled one would have, or null for an image that is no file, such as a data URL. */
function disabledImage(image: string): string | null {
  const parts = /^(?!data:|blob:)([^?#]*[^/?#])(\.[a-z0-9]+)([?#].*)?$/i.exec(image);
  return parts === null ? null : `${parts[1]}-disabled${parts[2]}${parts[3] ?? ""}`;
}

/** What a menu item shows: its label, after its icon or the space for one if any of the menu's items has one. */
export function menuItemContent(label: string, image: string | null, reason: string | null, icons: boolean): (Node | string)[] {
  if (!icons) {
    return [label];
  }
  return [el("span", { class: "label" },
    image === null ? el("span", { class: "icon", "aria-hidden": "true" }) : plainIcon(image, reason !== null), el("span", {}, label))];
}

/** The words a severity is announced by. */
export function severityText(severity: Severity): string {
  return severity === "error" ? msg("severity.error") : severity === "warning" ? msg("severity.warning") : msg("severity.info");
}

/** Moves focus among items, the WAI-ARIA way: arrows, Home and End. Returns the new index, or null if the key isn't one. */
export function moveIndex(key: string, index: number, count: number, previous = "ArrowUp", next = "ArrowDown"): number | null {
  if (count === 0) {
    return null;
  }
  switch (key) {
    case previous:
      return Math.max(0, index - 1);
    case next:
      return Math.min(count - 1, index + 1);
    case "Home":
      return 0;
    case "End":
      return count - 1;
    default:
      return null;
  }
}

/** Runs a change and shows its refusal, if any, rather than throwing. */
export function attempt(change: () => void, report: (message: string) => void): boolean {
  try {
    change();
    return true;
  } catch (e) {
    report(e instanceof Error ? e.message : String(e));
    return false;
  }
}

/** Whether an event's target takes text or a choice itself, so it keeps its own Cut, Copy and Paste. */
export function isTextField(target: EventTarget | undefined): boolean {
  return target instanceof HTMLInputElement || target instanceof HTMLTextAreaElement || target instanceof HTMLSelectElement
    || (target instanceof HTMLElement && target.isContentEditable);
}
