// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What a tool can tell about accessibility (docs/customization.md, Stage 39): axe-core, for WCAG 2.2 level AA, over
// every view, menu and dialog, in both themes. keyboard.test.ts does Librarian's tasks without a pointer.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import { after, test } from "node:test";
import type { AxeResults, RunOptions } from "axe-core";
import type { Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

const AXE = readFileSync(createRequire(import.meta.url).resolve("axe-core/axe.min.js"), "utf8");
const OPTIONS: RunOptions = {
  runOnly: ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa"],
  // Level AA's least size of a target, which axe-core leaves off unless it is asked for.
  rules: { "target-size": { enabled: true } },
  resultTypes: ["violations"],
};

type Axe = { axe: { run(context: Document, options: RunOptions): Promise<AxeResults> } };

/** Fails with what axe-core finds wrong on the page as it is, in each theme. */
async function check(page: Page, what: string): Promise<void> {
  if (!await page.evaluate(() => "axe" in window)) {
    await page.evaluate(AXE);
  }
  const found: string[] = [];
  for (const colorScheme of ["light", "dark"] as const) {
    await page.emulateMedia({ colorScheme });
    const { violations } = await page.evaluate((options) => (window as unknown as Axe).axe.run(document, options), OPTIONS);
    found.push(...violations.flatMap(({ id, nodes }) => nodes.map((node) =>
      `${what}, ${colorScheme}: ${id}: ${node.target.flat().join(" >> ")}: ${node.failureSummary?.split("\n").slice(1).join("; ").trim()}`)));
  }
  assert.deepEqual(found, []);
}

async function menu(page: Page, title: string, item: string | RegExp): Promise<void> {
  await page.getByRole("menuitem", { name: title, exact: true }).click();
  await page.getByRole("menuitem", { name: item }).click();
}

/** Chooses Emma, among the books that start with E. */
async function showEmma(page: Page): Promise<void> {
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  await page.locator("vn-table").getByRole("gridcell", { name: "Emma by Austen" }).click();
}

async function retitle(page: Page, title: string): Promise<void> {
  const field = page.getByRole("textbox", { name: "Title" });
  await field.fill(title);
  await field.press("Tab");
}

test("the navigator, table, form and problems", async () => {
  const page = await librarianPage();
  await check(page, "nothing chosen");
  await showEmma(page);
  await check(page, "a book chosen");
  await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  await check(page, "the form's second page");
  await page.locator("vn-table").getByRole("columnheader", { name: "Pages" }).click();
  await page.locator("vn-table").getByRole("gridcell", { name: "474" }).dblclick();
  const editor = page.locator("vn-table input");
  await editor.fill("many");
  await editor.press("Enter");
  await check(page, "a cell with a refused value");
});

test("long lists, and the field that finds a choice", async () => {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { addMany(): void } }).harness.addMany());
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "V", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  await page.locator("vn-table").getByRole("gridcell", { name: /^Volume 001/ }).click();
  await check(page, "long lists");
  await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  await page.getByRole("combobox", { name: "Author" }).fill("writer 01");
  await page.getByRole("option", { name: "Writer 010" }).waitFor();
  await check(page, "choices found");
});
test("the menus", async () => {
  const page = await librarianPage({ offline: true });
  await showEmma(page);
  for (const name of ["File", "Edit", "View", "Diagram"]) {
    await page.getByRole("menuitem", { name, exact: true }).click();
    await check(page, `the ${name} menu`);
    await page.keyboard.press("Escape");
  }
  await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
  await check(page, "a context menu");
});

test("Find and its matches", async () => {
  const page = await librarianPage();
  await menu(page, "Edit", /^Find/);
  await page.getByRole("searchbox", { name: "Find:" }).fill("Emma");
  await page.keyboard.press("Enter");
  await page.getByRole("grid", { name: "Matches" }).locator("tbody tr").first().click();
  await check(page, "matches");
});

test("the new-object wizard, and what it says is wrong", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book" }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("textbox", { name: "ISBN" }).fill("9780141439587");
  await page.keyboard.press("Tab");
  await check(page, "the first page, with a warning");
  await wizard.getByRole("textbox", { name: "Title" }).fill("");
  await page.keyboard.press("Tab");
  await check(page, "the first page, with an error");
  await wizard.getByRole("textbox", { name: "Title" }).fill("Middlemarch");
  await wizard.getByRole("button", { name: "Next" }).click();
  await check(page, "the second page");
});

test("the dialogs of deleting, operations, exporting and preferences", async () => {
  const page = await librarianPage();
  await page.evaluate(() => {
    const { harness } = window as unknown as { harness: { addTransfers(n: number): void; declarePreferences(): void } };
    harness.addTransfers(2);
    harness.declarePreferences();
  });
  const austen = page.getByRole("treeitem", { name: "Austen", exact: true });
  await austen.click();
  await austen.press("Delete");
  await page.getByRole("alertdialog", { name: "Cannot Delete" }).waitFor();
  await check(page, "a refused delete");
  await page.keyboard.press("Escape");
  await austen.click({ button: "right" });
  await page.getByRole("menuitem", { name: "Add book" }).click();
  await page.getByRole("dialog", { name: "Add book" }).getByRole("button", { name: "OK" }).click();
  await check(page, "an operation's dialog, with an error");
  await page.keyboard.press("Escape");
  await menu(page, "File", "Export…");
  await page.getByRole("dialog", { name: "Export as" }).waitFor();
  await check(page, "the choice of an exporter");
  await page.keyboard.press("Escape");
  await menu(page, "Edit", "Preferences…");
  const dialog = page.getByRole("dialog", { name: "Preferences" });
  await dialog.getByRole("tab", { name: "Lists" }).click();
  await dialog.getByRole("textbox", { name: "Books a page:" }).fill("lots");
  await page.keyboard.press("Tab");
  await check(page, "the preferences, with an error");
});

test("a many-valued field and its dialog", async () => {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { showTeam(): Promise<void> } }).harness.showTeam());
  await check(page, "the form");
  for (const name of ["Members", "Scores"]) {
    await page.getByRole("button", { name: `Edit ${name}` }).click();
    await page.getByRole("dialog", { name: new RegExp(`^${name} of`) }).waitFor();
    await check(page, `the dialog of ${name}`);
    await page.keyboard.press("Escape");
  }
});

test("a tree-table", async () => {
  const page = await librarianPage();
  await menu(page, "View", /^Open Tree-Table/);
  const grid = page.getByRole("treegrid", { name: "City Library" });
  await grid.getByRole("gridcell").first().click();
  await grid.getByRole("columnheader", { name: "Title" }).click();
  await check(page, "sorted");
});

test("a diagram, its tools and its menus", async () => {
  const page = await librarianPage();
  await menu(page, "Diagram", "Open Diagram…");
  const emma = page.getByRole("option", { name: "Emma by Austen", exact: true });
  await emma.click();
  await check(page, "a node chosen");
  await emma.click({ button: "right" });
  await check(page, "a node's menu");
  await page.keyboard.press("Escape");
  await page.getByRole("toolbar", { name: "Palette" }).getByRole("button", { name: "Author" }).click();
  await page.getByRole("option", { name: "Evolution", exact: true }).click();
  await check(page, "a line half drawn");
  await page.keyboard.press("Escape");
  await page.getByRole("option", { name: "Darwin", exact: true }).click();
  await page.keyboard.press("F2");
  await check(page, "a node being renamed");
  await page.keyboard.press("Escape");
  await page.evaluate(() => (window as unknown as { harness: { openOther(): Promise<void> } }).harness.openOther());
  await menu(page, "Diagram", "Open Diagram…");
  await page.getByRole("listbox", { name: /Branch Library/ }).waitFor();
  await check(page, "an empty diagram");
});

test("the places Move To… offers", async () => {
  const page = await librarianPage();
  const writers = page.getByRole("treeitem");
  await writers.filter({ hasText: "Austen" }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Move To…" }).click();
  await writers.filter({ hasText: "Darwin" }).click();
  await page.getByRole("menuitem", { name: "Move After Darwin" }).waitFor();
  await check(page, "the menu");
});

test("a shared document's commits, history, comparison and past version", async () => {
  const page = await librarianPage({ offline: true });
  await showEmma(page);
  await retitle(page, "Emma, a novel");
  await menu(page, "File", "Commit…");
  await check(page, "the Commit dialog");
  await page.getByRole("dialog", { name: "Commit" }).getByRole("textbox", { name: "Message" }).fill("A longer title");
  await page.getByRole("dialog", { name: "Commit" }).getByRole("button", { name: "Commit" }).click();
  await menu(page, "File", "History");
  const commits = page.getByRole("grid", { name: "Commits" }).locator("tbody tr");
  await commits.nth(1).click();
  await check(page, "the history");
  await page.getByRole("button", { name: "Compare with Now" }).click();
  await page.getByRole("dialog", { name: "Changes since the commit" }).waitFor();
  await check(page, "the comparison");
  await page.keyboard.press("Escape");
  await commits.nth(1).dblclick();
  await page.getByRole("tabpanel", { name: /^City as of/ }).waitFor();
  await check(page, "a past version");
});

test("the dialogs of conflicts, duplicate keys and Checkout", async () => {
  const page = await librarianPage({ offline: true });
  await showEmma(page);
  await retitle(page, "Ana's Emma");
  await page.evaluate(() =>
    (window as unknown as { harness: { serverChanges(t: string, h: string): void } }).harness.serverChanges("Emma", "Bob's Emma"));
  await menu(page, "File", "Update");
  const conflicts = page.getByRole("dialog", { name: "Conflicts" });
  await conflicts.waitFor();
  await check(page, "the conflicts");
  await conflicts.getByRole("button", { name: "Resolve" }).click();
  await menu(page, "File", "Checkout…");
  await check(page, "Checkout");
  await page.keyboard.press("Escape");

  await page.getByRole("treeitem", { name: "P", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book", exact: true }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("textbox", { name: "ISBN" }).fill("9780141439587");
  await wizard.getByRole("button", { name: "Finish" }).click();
  await menu(page, "File", "Commit…");
  await page.getByRole("dialog", { name: "Commit" }).getByRole("button", { name: "Commit" }).click();
  await page.getByRole("dialog", { name: "Duplicate Keys" }).waitFor();
  await check(page, "duplicate keys");
});
