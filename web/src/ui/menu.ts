/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/** The context menu that the navigator, diagrams and problems open at a point, following the WAI-ARIA menu pattern. */

import { el, menuItemContent, moveIndex } from "./base.ts";

export interface MenuEntry {
  readonly label: string;
  readonly image?: string | null;
  /** Why it can't be chosen now, or null. */
  readonly reason: string | null;
  readonly run: () => void;
}

export const MENU_STYLE = `
[role="menu"] { position: fixed; z-index: 10; background: var(--_background); border: 1px solid var(--_border);
  box-shadow: 0 4px 12px rgb(0 0 0 / 15%); padding: 4px 0; min-width: 160px; }
[role="menuitem"] { padding: 4px 12px; cursor: default; }
[role="menuitem"][aria-disabled="true"] { color: var(--_muted); }
[role="menuitem"]:focus { background: var(--_selection); outline: none; }
[role="menu"] > [role="separator"] { border-top: 1px solid var(--_border); margin: 4px 0; }
`;

/**
 * Shows a menu at a point of the page, moved to fit in the window, with the focus on its first item. Null entries are
 * separators. `refocus` puts the focus back when the menu is closed by choosing an item or from the keyboard.
 */
export function showMenu(root: ShadowRoot, label: string, x: number, y: number, entries: readonly (MenuEntry | null)[],
  refocus: () => void): void {
  root.querySelector('[role="menu"]')?.remove();
  const menu = el("div", { role: "menu", "aria-label": label, style: `left: ${x}px; top: ${y}px` });
  let open = true;
  const close = (focus: boolean) => {
    // Removing the menu takes focus from it, and its focusout handler closes it again: close only once.
    if (!open) {
      return;
    }
    open = false;
    menu.remove();
    if (focus) {
      refocus();
    }
  };
  const icons = entries.some((entry) => entry?.image);
  const items: HTMLElement[] = [];
  for (const entry of entries) {
    if (entry === null) {
      menu.append(el("div", { role: "separator" }));
      continue;
    }
    const reason = entry.reason;
    const item = el("div", {
      role: "menuitem",
      tabindex: -1,
      "aria-disabled": reason !== null ? "true" : null,
      title: reason,
    }, ...menuItemContent(entry.label, entry.image ?? null, reason, icons));
    const run = () => {
      if (reason !== null) {
        return;
      }
      close(true);
      entry.run();
    };
    item.addEventListener("click", run);
    item.addEventListener("keydown", (event) => {
      event.stopPropagation();
      const to = moveIndex(event.key, items.indexOf(item), items.length);
      if (to !== null) {
        event.preventDefault();
        items[to].focus();
      } else if (event.key === "Enter" || event.key === " ") {
        event.preventDefault();
        run();
      } else if (event.key === "Escape" || event.key === "Tab") {
        event.preventDefault();
        close(true);
      }
    });
    items.push(item);
    menu.append(item);
  }
  menu.addEventListener("focusout", (event) => {
    if (!menu.contains(event.relatedTarget as Node | null)) {
      close(false);
    }
  });
  root.append(menu);
  const box = menu.getBoundingClientRect();
  menu.style.left = `${Math.max(0, Math.min(x, window.innerWidth - box.width))}px`;
  menu.style.top = `${Math.max(0, Math.min(y, window.innerHeight - box.height))}px`;
  items[0]?.focus();
}
