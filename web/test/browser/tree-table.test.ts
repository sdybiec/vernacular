// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// <vn-tree-table> in <vn-app>, in Chromium: the navigator's tree with vn-table's cells.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import type { AppElement } from "../../src/ui/index.ts";
import { librarianText } from "../fixtures.ts";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

type Shown = Window & { app: AppElement };

function bookValue(page: Page, title: string, feature: string): Promise<unknown> {
  return page.evaluate(([t, f]) =>
    (window as unknown as { harness: { bookValue(t: string, f: string): unknown } }).harness.bookValue(t, f), [title, feature]);
}

/** Librarian with its whole library in a tree-table. */
async function open(): Promise<Page> {
  const page = await librarianPage();
  await page.evaluate(() => void (window as unknown as Shown).app.openTreeTable());
  return page;
}

const grid = (page: Page) => page.getByRole("treegrid", { name: "City Library" });
/** The row whose first cell shows `label`, with or without a warning. */
const row = (page: Page, label: string) =>
  grid(page).locator("tbody tr").filter({ has: page.locator("td:first-child", { hasText: new RegExp(`^[▸▾]?${label}( ⚠)?$`) }) });
const cell = (page: Page, label: string, column: number) => row(page, label).getByRole("gridcell").nth(column);
const labels = async (page: Page) =>
  (await grid(page).locator("tbody td:first-child").allTextContents()).map((text) => text.replace(/^[▸▾]| ⚠$/g, ""));
/** The label and column of the cell with the focus. */
const focus = (page: Page) => page.evaluate(() => {
  const active = (window as unknown as Shown).app.shownTreeTable!.root.activeElement as HTMLElement | null;
  return active === null ? null : [active.closest("tr")?.cells[0].textContent!.replace(/^[▸▾]/, ""), active.dataset.column];
});

test("it shows the tree with columns, matched by name, and opens two levels", async () => {
  const page = await open();
  assert.equal(await page.getByRole("tab", { name: "City Library" }).getAttribute("aria-selected"), "true");
  assert.deepEqual(await grid(page).getByRole("columnheader").allTextContents(),
    ["Element", "Name", "Title", "ISBN", "Pages", "Category", "Author"]);
  assert.deepEqual(await labels(page), ["Writers", "Austen", "Darwin", "Books", "E", "P"]);
  assert.equal(await row(page, "Books").getAttribute("aria-level"), "1");
  assert.equal(await row(page, "E").getAttribute("aria-level"), "2");
  assert.equal(await row(page, "E").getAttribute("aria-expanded"), "false");
  await row(page, "E").locator(".twisty").click();
  // A writer has a name and no title, a book the other way round, and a partition only its label.
  assert.deepEqual(await row(page, "Darwin").getByRole("gridcell").allTextContents(), ["Darwin", "Darwin", "", "", "", "", ""]);
  assert.deepEqual(await row(page, "Emma by Austen").getByRole("gridcell").allTextContents(),
    ["Emma by Austen", "", "Emma", "9780141439587", "474", "Fiction", "Austen"]);
  assert.deepEqual((await row(page, "E").getByRole("gridcell").allTextContents()).slice(1), ["", "", "", "", "", ""]);
  // Opening it again shows the same tab.
  await page.getByRole("tab", { name: "Table and form" }).click();
  await page.evaluate(() => void (window as unknown as Shown).app.openTreeTable());
  assert.equal(await page.getByRole("tab", { name: "City Library" }).count(), 1);
});

test("View > Open Tree-Table shows what is below the selected object, or the whole document, and closes it again", async () => {
  const page = await librarianPage();
  const tabs = page.getByRole("tablist", { name: "Views" }).getByRole("tab");
  const view = async () => {
    await page.getByRole("menuitem", { name: "View" }).click();
    return page.getByRole("menuitem", { name: /^Open Tree-Table/ });
  };
  // Nothing is below a writer, so the command is for the document.
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("tree").getByRole("treeitem", { name: "Darwin" }).click();
  const open = await view();
  assert.equal(await open.textContent(), "Open Tree-Table of City Library");
  assert.equal(await page.getByRole("menuitem", { name: "Close Tree-Table" }).getAttribute("aria-disabled"), "true");
  await open.click();
  await row(page, "Books").waitFor();
  assert.equal(await row(page, "Darwin").getAttribute("aria-selected"), "true");
  assert.deepEqual(await tabs.allTextContents(), ["Table and form", "City Library"]);
  await view();
  await page.getByRole("menuitem", { name: "Close Tree-Table" }).click();
  assert.equal(await grid(page).count(), 0);
});

test("the keyboard moves between cells, and expands and collapses in the tree's column", async () => {
  const page = await open();
  await cell(page, "E", 0).click();
  await page.keyboard.press("ArrowRight");
  assert.deepEqual(await labels(page), ["Writers", "Austen", "Darwin", "Books", "E", "Emma by Austen", "Evolution", "P"]);
  assert.deepEqual(await focus(page), ["E", "0"]);
  await page.keyboard.press("ArrowRight");
  assert.deepEqual(await focus(page), ["E", "1"]);
  await page.keyboard.press("ArrowDown");
  assert.deepEqual(await focus(page), ["Emma by Austen", "1"]);
  await page.keyboard.press("End");
  assert.deepEqual(await focus(page), ["Emma by Austen", "6"]);
  await page.keyboard.press("Home");
  assert.deepEqual(await focus(page), ["Emma by Austen", "0"]);
  // From an object without children to its parent, which then collapses.
  await page.keyboard.press("ArrowLeft");
  assert.deepEqual(await focus(page), ["E", "0"]);
  await page.keyboard.press("ArrowLeft");
  assert.equal(await row(page, "E").getAttribute("aria-expanded"), "false");
  await page.keyboard.press("Control+Home");
  assert.deepEqual(await focus(page), ["Writers", "0"]);
  await page.keyboard.press("Control+End");
  assert.deepEqual(await focus(page), ["P", "0"]);
  assert.equal(await grid(page).locator('td[tabindex="0"]').count(), 1, "one cell in the tab order");
});

test("a cell edits in place, and its row stays in view when the value moves it", async () => {
  const page = await open();
  await cell(page, "E", 0).click();
  await page.keyboard.press("ArrowRight");
  await cell(page, "Emma by Austen", 4).click();
  await page.keyboard.press("Enter");
  const pages = grid(page).getByRole("textbox", { name: "Pages" });
  assert.equal(await pages.inputValue(), "474");
  // The editor keeps its own keys, and clicks in it don't choose the row again.
  await pages.press("Home");
  await pages.click();
  await pages.fill("lots");
  await pages.press("Enter");
  assert.equal(await pages.getAttribute("aria-invalid"), "true");
  await pages.fill("500");
  await pages.press("Tab");
  assert.equal(await bookValue(page, "Emma", "pages"), "500");
  assert.deepEqual(await focus(page), ["Emma by Austen", "5"]);
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Emma", "pages"), "474");
  // Another first letter moves the book to a partition that was collapsed.
  await cell(page, "Emma by Austen", 2).dblclick();
  const title = grid(page).getByRole("textbox", { name: "Title" });
  await title.fill("Pride");
  await title.press("Enter");
  assert.equal(await row(page, "P").getAttribute("aria-expanded"), "true");
  assert.deepEqual(await focus(page), ["Pride by Austen", "2"]);
  await page.keyboard.press("F2");
  await title.fill("Never");
  await title.press("Escape");
  assert.equal(await bookValue(page, "Pride", "title"), "Pride");
  assert.deepEqual(await focus(page), ["Pride by Austen", "2"]);
  // A writer has no pages to edit.
  await cell(page, "Darwin", 4).dblclick();
  assert.equal(await grid(page).getByRole("textbox").count(), 0);
});

test("its menu makes and deletes objects, and Edit's commands act on the row chosen in it", async () => {
  const page = await open();
  await cell(page, "Darwin", 0).click();
  await page.keyboard.press("Control+c");
  // The navigator has Darwin selected too; what is pasted into is the group chosen here.
  await cell(page, "Writers", 0).click();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: /^Paste/ }).click();
  // The menu's Paste reads the clipboard first, which takes the browser a moment.
  await grid(page).locator("tbody td:first-child", { hasText: "Darwin" }).nth(1).waitFor();
  assert.equal((await labels(page)).filter((each) => each === "Darwin").length, 2);
  await page.keyboard.press("Control+z");
  assert.equal((await labels(page)).filter((each) => each === "Darwin").length, 1);
  await cell(page, "Books", 0).click({ button: "right" });
  assert.equal(await page.getByRole("menuitem", { name: "New Book", exact: true }).count(), 1);
  await page.keyboard.press("Escape");
  assert.deepEqual(await focus(page), ["Books", "0"]);
  await cell(page, "Darwin", 0).click();
  await page.keyboard.press("Delete");
  await grid(page).getByRole("gridcell", { name: "Darwin" }).first().waitFor({ state: "detached" });
  assert.deepEqual(await labels(page), ["Writers", "Austen", "Books", "E", "P"]);
});

test("a book is dragged onto a writer, from any of its row's cells", async () => {
  const page = await open();
  await cell(page, "E", 0).click();
  await page.keyboard.press("ArrowRight");
  await cell(page, "Evolution", 2).dragTo(cell(page, "Darwin", 1));
  assert.equal(await bookValue(page, "Evolution", "author"), "Darwin");
  assert.equal(await grid(page).locator("[data-drop]").count(), 0);
});

test("the selection is shared with the navigator, and the tab closes with its object", async () => {
  const page = await open();
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("tree").getByRole("treeitem", { name: "Darwin" }).click();
  assert.equal(await row(page, "Darwin").getAttribute("aria-selected"), "true");
  await page.evaluate(() => {
    const { app } = window as unknown as Shown;
    app.openTreeTable([...(app.model!.root.eGet("writers") as Iterable<never>)][1]);
  });
  const tabs = page.getByRole("tablist", { name: "Views" }).getByRole("tab");
  assert.deepEqual(await tabs.allTextContents(), ["Table and form", "City Library", "Darwin"]);
  await page.getByRole("tab", { name: "City Library" }).click();
  await cell(page, "Darwin", 1).dblclick();
  await grid(page).getByRole("textbox", { name: "Name" }).fill("Charles");
  await page.keyboard.press("Enter");
  await page.getByRole("tab", { name: "Charles" }).waitFor();
  await page.keyboard.press("Delete");
  await page.getByRole("tab", { name: "Charles" }).waitFor({ state: "detached" });
  await page.getByRole("button", { name: "Close City Library" }).click();
  assert.equal(await page.getByRole("treegrid").count(), 0);
});

test("the model file's tree columns show, with their widths, and change while it is open", async () => {
  const page = await open();
  const source = librarianText("model/library.vernacular");
  const from = '<tables name="Book">';
  assert.ok(source.includes(from));
  await page.evaluate((sources) => (window as unknown as { harness: { settings(s: unknown): Promise<string[]> } })
    .harness.settings(sources), {
    ecore: "",
    vernacular: source.replace(from, `<tables name="Library">
      <treeColumns xsi:type="vernacular:LabelColumn"/>
      <treeColumns xsi:type="vernacular:FeatureColumn" feature="pages" width="111"/>
      <treeColumns xsi:type="vernacular:FeatureColumn" feature="name"/>
    </tables>${from}`),
    properties: librarianText("model/library.properties"),
  }).then((problems) => assert.deepEqual(problems, []));
  await grid(page).getByRole("columnheader", { name: "Pages" }).waitFor();
  await page.waitForFunction(() =>
    (window as unknown as Shown).app.shownTreeTable!.root.querySelectorAll("th").length === 3);
  assert.deepEqual(await grid(page).getByRole("columnheader").allTextContents(), ["Element", "Pages", "Name"]);
  assert.equal(await grid(page).getByRole("columnheader").nth(1).evaluate((th) => th.getBoundingClientRect().width), 111);
});

test("choosing a header sorts the children of each node, from the mouse or the keyboard", async () => {
  const page = await open();
  await row(page, "E").locator(".twisty").click();
  const header = (name: string) => grid(page).getByRole("columnheader", { name, exact: true });
  await header("Element").click();
  assert.equal(await header("Element").getAttribute("aria-sort"), "ascending");
  assert.deepEqual(await labels(page), ["Books", "E", "Emma by Austen", "Evolution", "P", "Writers", "Austen", "Darwin"]);
  await header("Element").click();
  assert.deepEqual(await labels(page), ["Writers", "Darwin", "Austen", "Books", "P", "E", "Evolution", "Emma by Austen"]);
  // Groups and partitions have no pages: they tie, and keep the order that the column before gives.
  await header("Pages").click();
  assert.deepEqual(await labels(page), ["Writers", "Darwin", "Austen", "Books", "P", "E", "Evolution", "Emma by Austen"]);
  await header("Pages").click();
  assert.deepEqual(await labels(page), ["Writers", "Darwin", "Austen", "Books", "P", "E", "Emma by Austen", "Evolution"]);
  // Down goes back to the rows, and Up from the first one reaches the headers again.
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Control+Home");
  assert.deepEqual(await focus(page), ["Writers", "4"]);
  await page.keyboard.press("ArrowUp");
  await page.keyboard.press("Home");
  await page.keyboard.press("Enter");
  assert.equal(await header("Element").getAttribute("aria-sort"), "ascending");
  assert.equal((await labels(page))[0], "Books");
  assert.equal(await grid(page).locator('[tabindex="0"]').count(), 1, "one stop in the tab order");
  // The navigator's own tree isn't sorted, and nothing changed in the document.
  await page.getByRole("tab", { name: "People" }).click();
  assert.deepEqual(await page.getByRole("tree").getByRole("treeitem").allTextContents(), ["Austen", "Darwin"]);
  assert.equal(await page.evaluate(() => (window as unknown as Shown).app.model!.isSaveNeeded), false);
});

test("a group or partition without an icon of its own shows a folder or a stack of rows", async () => {
  const page = await open();
  const icon = (label: string) => row(page, label).locator("td:first-child img").first();
  const source = (label: string) => icon(label).getAttribute("src");
  assert.match((await source("Writers"))!, /Library-writers\.svg$/, "its own");
  assert.match((await source("Books"))!, /Library-books\.svg$/, "its own");
  assert.match((await source("E"))!, /Library-books-partition\.svg$/, "its own");
  const file = librarianText("model/library.vernacular");
  const without = file.replace(' partitionImage="icons/Library-books-partition.svg"', "").replace(' image="icons/Library-writers.svg"', "");
  assert.doesNotMatch(without, /Library-(writers|books-partition)\.svg/);
  await page.evaluate((sources) => (window as unknown as { harness: { settings(s: unknown): Promise<string[]> } }).harness.settings(sources),
    { ecore: "", vernacular: without, properties: librarianText("model/library.properties") });
  assert.match((await source("Writers"))!, /^data:image\/svg/);
  assert.equal(await icon("Writers").evaluate((img: HTMLImageElement) => img.decode().then(() => img.naturalWidth > 0)), true);
  assert.match((await source("E"))!, /^data:image\/svg/);
  assert.equal(await icon("E").evaluate((img: HTMLImageElement) => img.decode().then(() => img.naturalWidth > 0)), true);
  assert.notEqual(await source("E"), await source("Writers"));
});
