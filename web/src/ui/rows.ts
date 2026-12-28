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
 * The rows of long lists: beyond {@link LONG_LIST} rows, an element draws only those in view and some around them, with
 * empty space for the others, and draws more as it is scrolled. The rows that must stay, such as the one with the focus,
 * are always drawn. Rows say where they are in the whole list, as assistive technology sees only those drawn.
 */

import { el } from "./base.ts";

/** With more rows than this, only those in view are drawn. */
export const LONG_LIST = 200;

/** How many rows are drawn above and below those in view, so scrolling a little shows no gap. */
const AROUND = 15;

/** How many rows are drawn at least, as for an element that has no height yet. */
const FEWEST = 50;

/** What draws the rows of one element, which scrolls them. */
export class RowWindow {
  readonly #host: HTMLElement;
  /** What holds the rows: a table's body or a list. */
  #body: HTMLElement | null = null;
  #count = 0;
  #make: (index: number) => HTMLElement = () => el("div");
  #pinned: () => readonly number[] = () => [];
  /** The rows drawn, by index. */
  readonly #drawn = new Map<number, HTMLElement>();
  /** The rows drawn for being in view or near it: from the first up to, but not including, the last. */
  #range: readonly [number, number] = [0, 0];
  /** A row's height, as last measured. */
  #height = 24;
  /** How far the top of the rows was above the top of the view, when last measured. */
  #above = 0;
  /** The row being dragged, which would never hear that the drag ended if it were removed. */
  #dragged: number | null = null;
  /** The widest each column has been, so columns don't change their widths back and forth while scrolling. */
  #widths: number[] = [];
  #stop: (() => void) | null = null;

  /** @param host the element that scrolls the rows */
  constructor(host: HTMLElement) {
    this.#host = host;
  }

  /** Whether only the rows in view are drawn. */
  get isLong(): boolean {
    return this.#count > LONG_LIST;
  }

  /**
   * Fills a new, empty table body or list with rows. Once it is in the page, {@link settle} must follow.
   *
   * @param make makes the row at an index
   * @param pinned the rows that must be drawn wherever the list is scrolled to; ones that aren't in it are ignored
   */
  fill(body: HTMLElement, count: number, make: (index: number) => HTMLElement, pinned: () => readonly number[]): void {
    if (this.#body !== null && this.#body.isConnected && this.isLong) {
      this.#measure();
    }
    this.#body = body;
    this.#count = count;
    this.#make = make;
    this.#pinned = pinned;
    this.#dragged = null;
    this.#drawn.clear();
    if (!this.isLong) {
      this.#widths = [];
      for (let i = 0; i < count; i++) {
        body.append(make(i));
      }
      return;
    }
    body.addEventListener("dragstart", (event) => {
      this.#dragged = [...this.#drawn].find(([, row]) => event.composedPath().includes(row))?.[0] ?? null;
    }, true);
    body.addEventListener("dragend", () => {
      this.#dragged = null;
    });
    this.#draw(this.#wanted());
  }

  /** Measures the rows once they are in the page, draws those missing, and follows scrolling. */
  settle(): void {
    if (!this.isLong || !this.#host.isConnected) {
      this.#stop?.();
      this.#stop = null;
      return;
    }
    this.#follow();
    this.#update();
  }

  /**
   * Scrolls the element, and nothing around it, so that a row can be seen: to the middle if it is out of view, or just
   * enough if a part of it is.
   */
  show(index: number): void {
    const body = this.#body;
    if (body === null || !body.isConnected || index < 0 || index >= this.#count) {
      return;
    }
    const host = this.#host.getBoundingClientRect();
    if (host.height === 0) {
      return;
    }
    const row = (this.isLong ? this.#drawn.get(index) : body.children[index])?.getBoundingClientRect();
    const top = row?.top ?? body.getBoundingClientRect().top + index * this.#height;
    const height = row?.height ?? this.#height;
    const first = host.top + this.#host.clientTop + this.#covered();
    const last = host.top + this.#host.clientTop + this.#host.clientHeight;
    if (top >= first && top + height <= last) {
      return;
    }
    if (top + height <= first || top >= last) {
      this.#host.scrollTop += top - (first + last - height) / 2;
    } else {
      this.#host.scrollTop += top < first ? top - first : top + height - last;
    }
    if (this.isLong) {
      this.#update();
    }
  }

  /** How much of the top of the view a table's header covers. */
  #covered(): number {
    const header = this.#body?.parentElement?.querySelector("thead th");
    return header instanceof HTMLElement && getComputedStyle(header).position === "sticky" ? header.offsetHeight : 0;
  }

  /** Draws again whatever scrolling or a change of size brings into view. */
  #follow(): void {
    if (this.#stop !== null) {
      return;
    }
    const update = () => {
      if (!this.#host.isConnected || !this.isLong) {
        this.#stop?.();
        this.#stop = null;
      } else {
        this.#update();
      }
    };
    // Scrolling isn't heard outside a shadow root, so each root around the element is listened to.
    const scrolled: EventTarget[] = [this.#host];
    for (let root = this.#host.getRootNode(); ; root = (root as ShadowRoot).host.getRootNode()) {
      scrolled.push(root);
      if (!(root instanceof ShadowRoot)) {
        break;
      }
    }
    scrolled.forEach((target) => target.addEventListener("scroll", update, { capture: true, passive: true }));
    let width = this.#host.clientWidth;
    const resized = new ResizeObserver(() => {
      if (this.#host.clientWidth !== width) {
        width = this.#host.clientWidth;
        this.#widths = [];
        this.#headers().forEach((header) => header.style.removeProperty("min-width"));
      }
      update();
    });
    resized.observe(this.#host);
    window.addEventListener("resize", update);
    this.#stop = () => {
      scrolled.forEach((target) => target.removeEventListener("scroll", update, { capture: true }));
      resized.disconnect();
      window.removeEventListener("resize", update);
    };
  }

  /** Draws the rows now in view, unless they are drawn already. */
  #update(): void {
    // Measured rows may turn out higher or lower than thought, which moves those that are in view.
    for (let i = 0; i < 3; i++) {
      const height = this.#measure();
      const [first, last] = this.#visible();
      if (first >= this.#range[0] && last <= this.#range[1] && !height) {
        break;
      }
      this.#draw(this.#wanted());
    }
    this.#keepWidths();
  }

  /** Measures a row's height and where the view is; returns whether the height is another than before. */
  #measure(): boolean {
    const body = this.#body!;
    const [first, last] = this.#range;
    let changed = false;
    if (last > first) {
      const top = this.#drawn.get(first)!.getBoundingClientRect().top;
      const height = (this.#drawn.get(last - 1)!.getBoundingClientRect().bottom - top) / (last - first);
      if (height > 0 && Math.abs(height - this.#height) > 0.01) {
        this.#height = height;
        changed = true;
      }
    }
    const host = this.#host.getBoundingClientRect();
    if (host.height > 0) {
      this.#above = Math.max(host.top, 0) - body.getBoundingClientRect().top;
    }
    return changed;
  }

  /** The rows in view: from the first up to, but not including, the last. */
  #visible(): [number, number] {
    const host = this.#host.getBoundingClientRect();
    const height = Math.max(0, Math.min(host.bottom, window.innerHeight) - Math.max(host.top, 0));
    const inside = (index: number) => Math.min(this.#count, Math.max(0, index));
    return [inside(Math.floor(this.#above / this.#height)), inside(Math.ceil((this.#above + height) / this.#height))];
  }

  #wanted(): [number, number] {
    const [first, last] = this.#visible();
    const from = Math.min(Math.max(0, first - AROUND), Math.max(0, this.#count - FEWEST));
    return [from, Math.min(this.#count, Math.max(last + AROUND, from + FEWEST))];
  }

  /** Draws a range of rows and the pinned ones. Rows drawn already stay where they are, and so keep the focus. */
  #draw([first, last]: readonly [number, number]): void {
    const body = this.#body!;
    this.#range = [first, last];
    const indices = new Set<number>();
    for (let i = first; i < last; i++) {
      indices.add(i);
    }
    for (const i of [...this.#pinned(), this.#dragged ?? -1]) {
      if (i >= 0 && i < this.#count) {
        indices.add(i);
      }
    }
    const kept = new Set<Node>();
    for (const [i, row] of this.#drawn) {
      if (indices.has(i)) {
        kept.add(row);
      } else {
        this.#drawn.delete(i);
      }
    }
    [...body.childNodes].forEach((child) => kept.has(child) || child.remove());
    let next = 0;
    let at: ChildNode | null = body.firstChild;
    const space = (rows: number) => {
      if (rows > 0) {
        body.insertBefore(this.#space(rows * this.#height), at);
      }
    };
    for (const i of [...indices].sort((a, b) => a - b)) {
      space(i - next);
      const row = this.#drawn.get(i);
      if (row !== undefined) {
        at = row.nextSibling;
      } else {
        const made = this.#make(i);
        this.#drawn.set(i, made);
        body.insertBefore(made, at);
      }
      next = i + 1;
    }
    space(this.#count - next);
  }

  /** The space of rows that aren't drawn, which assistive technology doesn't hear of. */
  #space(height: number): HTMLElement {
    const style = `height: ${height}px; padding: 0; border: 0`;
    return this.#body instanceof HTMLTableSectionElement
      ? el("tr", { "aria-hidden": "true", class: "space" }, el("td", { style, colspan: Math.max(1, this.#headers().length) }))
      : el("li", { "aria-hidden": "true", class: "space", style });
  }

  #headers(): HTMLElement[] {
    return [...this.#body?.parentElement?.querySelectorAll<HTMLElement>("thead th") ?? []];
  }

  /** Lets columns become wider for the rows drawn, but not narrower again. */
  #keepWidths(): void {
    const headers = this.#headers();
    if (headers.length !== this.#widths.length) {
      this.#widths = headers.map(() => 0);
    }
    const widths = headers.map((header) => header.getBoundingClientRect().width);
    widths.forEach((width, i) => {
      if (width > this.#widths[i]) {
        this.#widths[i] = width;
      }
      if (headers[i].style.width === "") {
        headers[i].style.minWidth = `${this.#widths[i]}px`;
      }
    });
  }
}
