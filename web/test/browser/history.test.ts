// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A shared document's history in vn-app (docs/customization.md, Stage 30): the History tab, past versions in read-only
// tabs, and Compare with Now, on the stand-in server (stand-in-server.ts).
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

const status = (page: Page) => page.locator("vn-app >> [role=status].line").first();

async function menu(page: Page, title: string, item: string): Promise<void> {
  await page.getByRole("menuitem", { name: title, exact: true }).click();
  await page.getByRole("menuitem", { name: item, exact: true }).click();
}

async function showEmma(page: Page): Promise<void> {
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("gridcell", { name: "Emma by Austen" }).click();
}

/** Librarian on the stand-in server with one commit after it was shared: Emma's longer title. */
async function committed(): Promise<Page> {
  const page = await librarianPage({ offline: true });
  await showEmma(page);
  const field = page.getByRole("textbox", { name: "Title" });
  await field.fill("Emma, a novel");
  await field.press("Tab");
  await menu(page, "File", "Commit…");
  const dialog = page.getByRole("dialog", { name: "Commit" });
  await dialog.getByRole("textbox", { name: "Message" }).fill("A longer title");
  await dialog.getByRole("button", { name: "Commit" }).click();
  await status(page).filter({ hasText: /^Committed/ }).waitFor();
  return page;
}

const commits = (page: Page) => page.getByRole("grid", { name: "Commits" }).locator("tbody tr");

/** The text selected in the History panel, which only its own shadow root's selection tells (Chromium). */
const selectedText = (page: Page) => page.locator("vn-history").first().evaluate((history) =>
  (history.shadowRoot as unknown as { getSelection(): Selection }).getSelection().toString());

test("a file has no History tab or menu item", async () => {
  const page = await librarianPage();
  assert.equal(await page.getByRole("tab", { name: "History" }).count(), 0);
  await page.getByRole("menuitem", { name: "File" }).click();
  assert.equal(await page.getByRole("menuitem", { name: "History", exact: true }).count(), 0);
});

test("the History tab lists the selected object's commits, or the whole model's, and new ones as they are made", async () => {
  const page = await committed();
  await menu(page, "File", "History");
  assert.equal(await page.getByRole("tab", { name: "History" }).getAttribute("aria-selected"), "true");
  await page.getByText("History of Emma, a novel by Austen", { exact: true }).waitFor();
  assert.equal(await commits(page).count(), 2);
  assert.match(await commits(page).nth(0).textContent() ?? "", /Dec 22, 2026.*ana.*A longer title/);
  assert.match(await commits(page).nth(1).textContent() ?? "", /Shared$/);

  // Persuasion hasn't changed since it was shared.
  await page.getByRole("treeitem", { name: "P", exact: true }).click();
  await page.getByRole("gridcell", { name: "Persuasion by Austen" }).click();
  await page.getByText("History of Persuasion by Austen", { exact: true }).waitFor();
  assert.equal(await commits(page).count(), 1);
  await page.getByRole("checkbox", { name: "Whole model" }).check();
  await page.getByText("History of City", { exact: true }).waitFor();
  assert.equal(await commits(page).count(), 2);

  // Nothing is chosen until the user chooses it; arrows move through the commits.
  assert.equal(await page.getByRole("button", { name: "Compare with Now" }).isDisabled(), true);
  await commits(page).nth(0).click();
  await page.keyboard.press("ArrowDown");
  assert.equal(await commits(page).nth(1).getAttribute("aria-selected"), "true");
  assert.equal(await page.getByRole("button", { name: "Compare with Now" }).isDisabled(), false);

  await menu(page, "File", "Commit…");
  await page.getByRole("dialog", { name: "Commit" }).getByRole("button", { name: "Commit" }).click();
  await commits(page).nth(2).waitFor();
  assert.equal(await commits(page).nth(2).getAttribute("aria-selected"), "true", "the chosen commit stays chosen");
});

test("a past version opens in a read-only tab with views of its own, and closing the tab closes it", async () => {
  const page = await committed();
  await menu(page, "File", "History");
  await commits(page).nth(1).locator("td").last().dblclick({ position: { x: 16, y: 10 } }); // on the comment's first word
  assert.equal(await selectedText(page), "", "opening a commit selects no text");
  const name = /^City as of Dec 21, 2026/;
  await page.getByRole("tab", { name }).waitFor();
  assert.match(await status(page).textContent() ?? "", /^Opened City as of Dec 21, 2026.*, read-only$/);
  const past = page.getByRole("tabpanel", { name });
  assert.equal(await page.getByRole("menubar").count(), 1, "the version uses the application's menus");

  await past.getByRole("tab", { name: "Holdings" }).click();
  await past.getByRole("treeitem", { name: "E", exact: true }).click();
  await past.getByRole("gridcell", { name: "Emma by Austen" }).click();
  const form = past.locator("vn-form");
  await form.getByText("Emma", { exact: true }).waitFor();
  assert.equal(await form.getByRole("textbox").count(), 0, "its form can't be edited");

  // What is selected in the version leaves the document's own selection alone, and Edit acts on the version.
  const selected = () => page.evaluate(() => (window as unknown as { app: { navigator: { selection: { eGet(f: string): unknown }[] } } })
    .app.navigator.selection.map((each) => each.eGet("title")));
  assert.deepEqual(await selected(), ["Emma, a novel"]);
  await page.getByRole("menuitem", { name: "Edit", exact: true }).click();
  assert.equal(await page.getByRole("menuitem", { name: "Delete" }).getAttribute("aria-disabled"), "true");
  await page.getByRole("menuitem", { name: "Find…" }).click();
  await past.getByRole("searchbox").fill("Emma");
  await past.getByRole("button", { name: "Find" }).click();
  await past.getByRole("grid", { name: "Matches" }).getByText("Emma by Austen").first().waitFor();

  // The version's own History stops at its commit.
  await past.getByRole("tab", { name: "History" }).click();
  await past.getByRole("grid", { name: "Commits" }).waitFor();
  assert.equal(await past.getByRole("grid", { name: "Commits" }).locator("tbody tr").count(), 1);

  // Opening it again shows its tab; back in the table and form, the document is as it was.
  await page.getByRole("tab", { name: "Table and form" }).click();
  assert.equal(await page.getByRole("textbox", { name: "Title" }).inputValue(), "Emma, a novel");
  await commits(page).nth(1).dblclick();
  assert.equal(await page.getByRole("tab", { name }).count(), 1);
  const open = () => page.evaluate(() => (window as unknown as { app: { versions: { model: unknown }[] } }).app.versions.length);
  assert.equal(await open(), 1);
  await page.getByRole("button", { name: /^Close City as of/ }).click();
  assert.equal(await page.getByRole("tab", { name }).count(), 0);
  assert.equal(await open(), 0);
});

test("a past version opens its diagrams and tree-tables in its own tabs", async () => {
  const page = await committed();
  await menu(page, "File", "History");
  await commits(page).nth(1).dblclick();
  const past = page.getByRole("tabpanel", { name: /^City as of/ });
  await past.waitFor();
  await menu(page, "Diagram", "Open Diagram…");
  await past.locator("vn-diagram").waitFor();
  assert.equal(await page.evaluate(() => (window as unknown as { app: { diagrams: unknown[] } }).app.diagrams.length), 0);
  await menu(page, "Diagram", "Close Diagram");
  assert.equal(await past.locator("vn-diagram").count(), 0);
  await menu(page, "View", "Open Tree-Table of City Library");
  await past.locator("vn-tree-table").waitFor();
  assert.equal(await page.evaluate(() => (window as unknown as { app: { treeTables: unknown[] } }).app.treeTables.length), 0);
  await menu(page, "View", "Close Tree-Table");
  assert.equal(await past.locator("vn-tree-table").count(), 0);
});

test("Compare with Now lists the values then and now, and choosing an object selects it", async () => {
  const page = await committed();
  await page.getByRole("treeitem", { name: "P", exact: true }).click();
  await page.locator("vn-table").getByRole("gridcell", { name: "Persuasion by Austen" }).click();
  await menu(page, "Edit", "Delete");
  await menu(page, "File", "History");
  await page.getByText("History of City", { exact: true }).waitFor();
  await commits(page).nth(1).click();
  await page.getByRole("button", { name: "Compare with Now" }).click();
  const dialog = page.getByRole("dialog", { name: "Changes since the commit" });
  await dialog.getByText(/^What changed between City as of Dec 21, 2026.* and now\.$/).waitFor();
  const rows = await dialog.getByRole("row").allTextContents();
  assert.ok(rows.includes("TitleEmmaEmma, a novel"), rows.join(" | "));
  assert.ok(rows.some((row) => /^Persuasion by Austen.*\(deleted\)$/.test(row)), rows.join(" | "));
  assert.equal(await dialog.getByRole("button", { name: /^Persuasion/ }).count(), 0, "a deleted object can't be selected");
  await dialog.getByRole("button", { name: "Emma, a novel by Austen" }).click();
  assert.equal(await dialog.count(), 0);
  assert.equal(await page.getByRole("textbox", { name: "Title" }).inputValue(), "Emma, a novel");

  // The latest commit differs only by what isn't committed yet; after a commit, by nothing.
  await menu(page, "File", "Commit…");
  await page.getByRole("dialog", { name: "Commit" }).getByRole("button", { name: "Commit" }).click();
  await page.getByRole("checkbox", { name: "Whole model" }).check();
  await commits(page).nth(2).waitFor();
  await commits(page).nth(0).click();
  await page.getByRole("button", { name: "Compare with Now" }).click();
  await dialog.getByText(/^Nothing has changed between/).waitFor();
  await page.keyboard.press("Escape");
  assert.equal(await dialog.count(), 0);
});
