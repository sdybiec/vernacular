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

const openDiagram = async (page: Page) => {
  await page.getByRole("menuitem", { name: "Diagram" }).click();
  await page.getByRole("menuitem", { name: /^Open/ }).first().click();
  await page.locator("vn-diagram .node").first().waitFor();
};
/** The fill of a node's box, and the color of its text. */
const node = (page: Page, name: string) => page.locator("vn-diagram").getByRole("option", { name, exact: true })
  .evaluate((element) => ({
    fill: getComputedStyle(element.querySelector(".shape")!).fill,
    text: getComputedStyle(element.querySelector("text")!).fill,
  }));

test("a diagram whose colors have values for the dark theme is dark in it", async () => {
  const page = await librarianPage();
  await theme(page, "light");
  await openDiagram(page);
  const canvas = both(COLORS["diagram-background"]);
  assert.equal((await look(page, "vn-diagram .canvas")).background, canvas.light);
  assert.deepEqual(await node(page, "Austen"), { fill: rgb("#e6eefc"), text: rgb("#444444") });
  await theme(page, "dark");
  assert.deepEqual(await look(page, "vn-diagram .canvas"), { background: canvas.dark, color: TEXT.dark });
  assert.deepEqual(await node(page, "Austen"), { fill: rgb("#1f3354"), text: rgb("#e5e5ea") });
  assert.deepEqual(await node(page, "Evolution"), { fill: rgb("#453a12"), text: rgb("#ff9d94") });
  assert.equal(await page.locator("vn-diagram .node .qualifier").first().evaluate((part) => getComputedStyle(part).fill),
    rgb(COLORS.qualifier.dark));
});

test("a diagram with a color that has none for the dark theme keeps its light canvas, and what is on it stays dark", async () => {
  const page = await librarianPage();
  await theme(page, "dark");
  await page.evaluate(() => {
    const { diagrams, root } = (window as unknown as Shown).app.model!;
    Object.assign(diagrams.diagramsOf(root!.eClass())[0].nodes[0].style, { darkBackground: null });
  });
  await openDiagram(page);
  assert.deepEqual(await look(page, "vn-diagram"), DARK);
  assert.deepEqual(await look(page, "vn-diagram .canvas"),
    { background: rgb(COLORS["diagram-background"].light), color: TEXT.light });
  assert.deepEqual(await node(page, "Austen"), { fill: rgb("#e6eefc"), text: rgb("#444444") });
  assert.deepEqual(await node(page, "Evolution"), { fill: rgb("#fff6d8"), text: rgb("#b42318") });
  assert.equal(await page.locator("vn-diagram .node .qualifier").first().evaluate((part) => getComputedStyle(part).fill),
    rgb(COLORS.qualifier.light));
});

test("the user chooses the theme in the preferences, and it is kept", async () => {
  const page = await librarianPage();
  await page.emulateMedia({ colorScheme: "light" });
  const preferences = async () => {
    await page.getByRole("menuitem", { name: "Edit" }).click();
    await page.getByRole("menuitem", { name: /Preferences/ }).click();
  };
  await preferences();
  const choice = page.getByRole("combobox", { name: "Theme:" });
  assert.equal(await choice.inputValue(), "");
  await choice.selectOption({ label: "Dark" });
  assert.deepEqual(await look(page, "vn-table"), DARK);
  assert.deepEqual(await look(page, "dialog[open]"), DARK);
  await page.keyboard.press("Escape");
  const kept = () => page.evaluate(() => Object.values(localStorage).some((each) => each.includes('"vn-theme":"dark"')));
  assert.equal(await kept(), true);
  // The page's own goes first, and then there is nothing to choose.
  await theme(page, "light");
  assert.deepEqual(await look(page, "vn-table"), LIGHT);
  await preferences();
  assert.equal(await choice.count(), 0);
  await page.keyboard.press("Escape");
  await theme(page, null);
  assert.deepEqual(await look(page, "vn-table"), DARK);
  await preferences();
  await page.getByRole("button", { name: "Restore Defaults" }).click();
  assert.equal(await choice.inputValue(), "");
  assert.deepEqual(await look(page, "vn-table"), LIGHT);
  assert.equal(await kept(), false);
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
