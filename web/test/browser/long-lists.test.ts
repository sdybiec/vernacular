// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Long lists, of which only the rows in view are drawn, and values with too many choices for a drop-down list, which are
// searched for, in Chromium.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Locator, Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

/** Librarian with 300 more books and writers, the books listed in the tree and the table. */
async function longPage(): Promise<Page> {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { addMany(): void } }).harness.addMany());
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "V", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  return page;
}

const table = (page: Page) => page.locator("vn-table");
const cell = (page: Page, name: RegExp) => table(page).getByRole("gridcell", { name }).first();
const value = (page: Page, title: string, feature: string) => page.evaluate(([t, f]) =>
  (window as unknown as { harness: { bookValue(t: string, f: string): unknown } }).harness.bookValue(t, f), [title, feature]);
const inView = (locator: Locator) => locator.evaluate((element) => {
  const box = element.getBoundingClientRect();
  const host = (element.getRootNode() as ShadowRoot).host.getBoundingClientRect();
  return box.top >= host.top && box.bottom <= host.bottom + 1;
});

test("a long table draws the rows in view, and says how many there are", async () => {
  const page = await longPage();
  const grid = table(page).getByRole("grid");
  assert.equal(await grid.getAttribute("aria-rowcount"), "301", "the header is a row too");
  assert.ok(await table(page).locator("tbody tr[aria-rowindex]").count() < 100);
  assert.equal(await cell(page, /^Volume 300/).count(), 0);

  await cell(page, /^Volume 001/).click();
  await page.keyboard.press("Control+End");
  const last = cell(page, /^Volume 300/);
  await last.waitFor();
  assert.equal(await last.locator("xpath=..").getAttribute("aria-rowindex"), "301");
  assert.ok(await inView(last));

  await table(page).evaluate((host) => { host.scrollTop = 0; });
  await cell(page, /^Volume 002/).waitFor();
  assert.equal(await table(page).evaluate((host) => host.shadowRoot!.activeElement?.closest("tr")?.getAttribute("aria-rowindex")), "301",
    "the focused row stays, so the keyboard goes on from it");
  await page.keyboard.press("ArrowUp");
  assert.ok(await inView(cell(page, /^Volume 299/)));
});

test("a cell being edited in a long table keeps what was typed when it is scrolled away", async () => {
  const page = await longPage();
  await cell(page, /^Volume 003/).click();
  await page.keyboard.press("ArrowRight");
  await page.keyboard.press("F2");
  const editor = table(page).locator("td input");
  await editor.waitFor();
  await editor.fill("9780141439587");
  await table(page).evaluate((host) => { host.scrollTop = host.scrollHeight; });
  await cell(page, /^Volume 300/).waitFor();
  assert.equal(await editor.inputValue(), "9780141439587");
});

test("a long tree draws the rows in view, and says where each is", async () => {
  const page = await longPage();
  const tree = page.locator("vn-navigator");
  assert.ok(await tree.getByRole("treeitem").count() < 150);
  const first = tree.getByRole("treeitem", { name: /^Volume 001/ });
  assert.equal(await first.getAttribute("aria-setsize"), "300");
  await first.click();
  await page.keyboard.press("End");
  const last = tree.getByRole("treeitem").last();
  assert.ok(await inView(last));
  await page.evaluate(() => {
    const { app } = window as unknown as { app: { model: { root: { eGet(f: string): Iterable<unknown> } }; select(o: unknown[]): void } };
    app.select([[...app.model.root.eGet("books")][150]]);
  });
  const chosen = tree.getByRole("treeitem", { selected: true });
  await chosen.waitFor();
  assert.ok(await inView(chosen), "what is chosen elsewhere is shown");
});

test("a value with many choices is found by typing", async () => {
  const page = await longPage();
  await cell(page, /^Volume 001/).click();
  await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  const author = page.locator("vn-form").getByRole("combobox", { name: "Author" });
  const options = page.locator("vn-form .choices").getByRole("option");
  assert.equal(await author.inputValue(), "Writer 001");

  await author.fill("25 writer");
  assert.deepEqual(await options.allTextContents(), ["Writer 250", "Writer 251", "Writer 252",
    "Writer 253", "Writer 254", "Writer 255", "Writer 256", "Writer 257", "Writer 258", "Writer 259", "Writer 025", "Writer 125", "Writer 225"],
    "those with a word that starts with 25 first");
  await author.press("ArrowDown");
  assert.equal(await author.getAttribute("aria-activedescendant"), await options.nth(1).getAttribute("id"));
  await author.press("Enter");
  assert.equal(await value(page, "Volume 001", "author"), "Writer 251");
  assert.equal(await author.inputValue(), "Writer 251");
  assert.equal(await options.count(), 0, "the list is closed");
  assert.equal(await author.evaluate((each) => (each.getRootNode() as ShadowRoot).activeElement === each), true);

  await author.fill("Nobody");
  await page.locator("vn-form").getByText("No matches").waitFor();
  await author.press("Tab");
  assert.equal(await author.inputValue(), "Writer 251", "text that is no choice changes nothing");

  await author.fill("darwin");
  await author.press("Escape");
  await author.press("Tab");
  assert.equal(await value(page, "Volume 001", "author"), "Darwin", "leaving the field picks the choice it names");

  await author.fill("");
  await author.press("Escape");
  await author.press("Tab");
  assert.equal(await value(page, "Volume 001", "author"), null);

  await author.focus();
  await author.press("Control+Space");
  assert.equal(await options.count(), 100);
  await page.locator("vn-form").getByText("(202 more: type more of the name)").waitFor();
  await options.filter({ hasText: "Austen" }).click();
  assert.equal(await value(page, "Volume 001", "author"), "Austen");
});

test("a table's cell finds a choice too", async () => {
  const page = await longPage();
  await cell(page, /^Volume 002/).click();
  const column = await table(page).getByRole("columnheader").allTextContents().then((all) => all.findIndex((each) => each.startsWith("Author")));
  assert.ok(column >= 0, "Librarian's table has an Author column");
  await table(page).getByRole("row", { name: /^Volume 002/ }).getByRole("gridcell").nth(column).dblclick();
  const editor = table(page).getByRole("combobox");
  await editor.fill("writer 299");
  await editor.press("Enter");
  assert.equal(await value(page, "Volume 002", "author"), "Writer 299");
  assert.equal(await editor.count(), 0);
});

test("the wizard finds a choice, and Escape closes its list before the wizard", async () => {
  const page = await longPage();
  await page.getByRole("treeitem", { name: "V", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book" }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("button", { name: "Next" }).click();
  const author = wizard.getByRole("combobox", { name: "Author" });
  await author.fill("Writer 07");
  await wizard.getByRole("option", { name: "Writer 070" }).waitFor();
  await author.press("Escape");
  assert.equal(await wizard.locator(".choices").getByRole("option").count(), 0);
  assert.ok(await wizard.isVisible());
  await author.fill("writer 077");
  await author.press("Enter");
  assert.equal(await author.inputValue(), "Writer 077");
});
