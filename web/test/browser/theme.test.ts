// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The light and dark themes of vn-app (docs/customization.md, Stage 39), in Chromium.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import type { AppElement } from "../../src/ui/index.ts";
import { COLORS, type ThemeColor } from "../../src/ui/theme.ts";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

type Shown = Window & { app: AppElement };

const rgb = (hex: string) => `rgb(${[1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)).join(", ")})`;
const both = ({ light, dark }: ThemeColor) => ({ light: rgb(light), dark: rgb(dark) });

/** The background and text color of the first element that matches, open shadow roots included. */
const look = (page: Page, selector: string) => page.locator(selector).first().evaluate((element) => {
  const { backgroundColor, color } = getComputedStyle(element);
  return { background: backgroundColor, color };
});
const BACKGROUND = both(COLORS.background);
const TEXT = both(COLORS.text);
const LIGHT = { background: BACKGROUND.light, color: TEXT.light };
const DARK = { background: BACKGROUND.dark, color: TEXT.dark };
const theme = (page: Page, value: "light" | "dark" | null) =>
  page.evaluate((v) => { (window as unknown as Shown).app.theme = v; }, value);

test("the theme follows the system's setting, and the app's own fixes it", async () => {
  const page = await librarianPage();
  for (const view of ["vn-app", "vn-navigator", "vn-table", "vn-form", "vn-problems"]) {
    await page.emulateMedia({ colorScheme: "light" });
    assert.deepEqual(await look(page, view), LIGHT, view);
    await page.emulateMedia({ colorScheme: "dark" });
    assert.deepEqual(await look(page, view), DARK, view);
  }
  await theme(page, "light");
  assert.equal(await page.locator("vn-app").getAttribute("theme"), "light");
  assert.deepEqual(await look(page, "vn-table"), LIGHT);
  await page.emulateMedia({ colorScheme: "light" });
  await theme(page, "dark");
  assert.deepEqual(await look(page, "vn-table"), DARK);
  await theme(page, null);
  assert.equal(await page.locator("vn-app").getAttribute("theme"), null);
  assert.deepEqual(await look(page, "vn-table"), LIGHT);
});

test("a color the page sets holds in both themes, unless it gives one for each", async () => {
  const page = await librarianPage();
  await page.evaluate(() => {
    document.documentElement.style.setProperty("--vn-background", "rgb(1, 2, 3)");
    document.documentElement.style.setProperty("--vn-text", "light-dark(rgb(4, 5, 6), rgb(7, 8, 9))");
  });
  await theme(page, "light");
  assert.deepEqual(await look(page, "vn-table"), { background: "rgb(1, 2, 3)", color: "rgb(4, 5, 6)" });
  await theme(page, "dark");
  assert.deepEqual(await look(page, "vn-table"), { background: "rgb(1, 2, 3)", color: "rgb(7, 8, 9)" });
});

test("menus, dialogs and fields are dark too", async () => {
  const page = await librarianPage();
  await theme(page, "dark");
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal((await look(page, "[role=menu]:visible")).background, BACKGROUND.dark);
  await page.getByRole("menuitem", { name: /Preferences/ }).click();
  assert.deepEqual(await look(page, "dialog[open]"), DARK);
  assert.equal(await page.locator("dialog[open] input").first().evaluate((input) => getComputedStyle(input).colorScheme), "dark");
  await page.keyboard.press("Escape");
  await page.getByRole("treeitem", { name: "Austen" }).click();
  const field = await look(page, "vn-form input");
  assert.deepEqual(field, { background: rgb(COLORS.input.dark), color: TEXT.dark });
});

test("a diagram keeps a light canvas in the dark theme, and what is on it stays dark", async () => {
  const page = await librarianPage();
  await theme(page, "dark");
  await page.getByRole("menuitem", { name: "Diagram" }).click();
  await page.getByRole("menuitem", { name: /^Open/ }).first().click();
  await page.locator("vn-diagram .node").first().waitFor();
  assert.deepEqual(await look(page, "vn-diagram"), DARK);
  assert.deepEqual(await look(page, "vn-diagram .canvas"), { background: rgb(COLORS["diagram-background"].dark), color: TEXT.light });
  assert.equal(await page.locator("vn-diagram .node .qualifier").first().evaluate((part) => getComputedStyle(part).fill),
    rgb(COLORS.qualifier.light));
});

test("a past version has the theme of the app it is shown in", async () => {
  const page = await librarianPage();
  await page.emulateMedia({ colorScheme: "light" });
  await theme(page, "dark");
  await page.evaluate(() => {
    const past = document.createElement("vn-app");
    past.setAttribute("embedded", "");
    (window as unknown as Shown).app.root.append(past);
  });
  assert.deepEqual(await look(page, "vn-app[embedded] vn-table"), DARK);
});
