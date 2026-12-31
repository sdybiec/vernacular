// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The user interface in Chromium, driven the way people use it: by role and name, with the mouse and the keyboard.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, test } from "node:test";
import type { EObject } from "@emf-sapwood/core";
import type { Locator, Page } from "playwright";
import type { AppElement } from "../../src/ui/index.ts";
import { READING } from "../reading.ts";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

function bookValue(page: Page, title: string, feature: string): Promise<unknown> {
  return page.evaluate(([t, f]) =>
    (window as unknown as { harness: { bookValue(t: string, f: string): unknown } }).harness.bookValue(t, f), [title, feature]);
}

test("the navigator shows Librarian's tabs and partitions, and opens from the keyboard", async () => {
  const page = await librarianPage();
  const tree = page.getByRole("tree");
  await assert.doesNotReject(page.getByRole("tab", { name: "People" }).waitFor());
  await page.getByRole("tab", { name: "Holdings" }).click();
  // A tab that shows one grouped list shows its partitions at the top, as the desktop's tabs do.
  const names = () => tree.getByRole("treeitem").allTextContents().then((all) => all.map((n) => n.replace(/^[▸▾]/, "")));
  assert.deepEqual(await names(), ["E", "P"]);
  const partition = tree.getByRole("treeitem", { name: "E", exact: true });
  await partition.click();
  await page.keyboard.press("ArrowRight");
  assert.equal(await partition.getAttribute("aria-expanded"), "true");
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "P"]);
  // The partition's books show in the table, named after it.
  assert.deepEqual(await page.getByRole("grid", { name: "E", exact: true }).getByRole("columnheader").allTextContents(),
    ["Book", "ISBN", "Pages", "Category", "Author"]);
});

test("a table cell edits in place: Enter commits as one undoable change, Escape cancels, and errors stay", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  // After a change the table shows the books of the selected book's list, so it is found by its element.
  const grid = page.locator("vn-table").getByRole("grid");
  const row = grid.getByRole("row").filter({ hasText: "Emma" });
  const cell = (column: number) => row.getByRole("gridcell").nth(column);
  // Enter edits the Pages cell with a text field; Enter commits it, and the focus stays on the cell.
  await cell(2).click();
  await page.keyboard.press("Enter");
  const pages = grid.getByRole("textbox", { name: "Pages" });
  assert.equal(await pages.inputValue(), "474");
  await pages.fill("500");
  await pages.press("Enter");
  assert.equal(await grid.getByRole("textbox").count(), 0);
  assert.equal(await bookValue(page, "Emma", "pages"), "500");
  assert.equal(await cell(2).textContent(), "500");
  assert.equal(await cell(2).evaluate((td) => td === (td.getRootNode() as ShadowRoot).activeElement), true);
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Emma", "pages"), "474");
  // Text that isn't a number keeps the cell editing, with the error in the status line, until Escape cancels it.
  await page.keyboard.press("F2");
  await pages.fill("lots");
  await pages.press("Enter");
  assert.equal(await pages.getAttribute("aria-invalid"), "true");
  await page.getByRole("status").filter({ hasText: /^Pages: / }).waitFor();
  await pages.press("Escape");
  assert.equal(await grid.getByRole("textbox").count(), 0);
  assert.equal(await bookValue(page, "Emma", "pages"), "474");
  // Tab commits and moves to the next cell.
  await cell(1).dblclick();
  const isbn = grid.getByRole("textbox", { name: "ISBN" });
  await isbn.fill("9780141439588");
  await isbn.press("Tab");
  assert.equal(await bookValue(page, "Emma", "isbn"), "9780141439588");
  assert.equal(await cell(2).evaluate((td) => td === (td.getRootNode() as ShadowRoot).activeElement), true);
  // A choice is a list; choosing commits it.
  await cell(3).dblclick();
  await grid.getByRole("combobox", { name: "Category" }).selectOption({ label: "Science and nature" });
  assert.equal(await bookValue(page, "Emma", "category"), "Science and nature");
  assert.equal(await grid.getByRole("combobox").count(), 0);
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Emma", "category"), "Fiction");
});

/** Librarian's Books list in the table: its grid, and the titles and the header or cell with the focus. */
async function booksTable(page: Page) {
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  // The whole list, rather than a partition of it.
  await page.evaluate(() => {
    const app = (window as unknown as { app: AppElement }).app;
    app.table.rows = [...(app.model!.root.eGet("books") as Iterable<EObject>)];
  });
  const grid = page.locator("vn-table").getByRole("grid");
  return {
    grid,
    header: (name: string) => grid.getByRole("columnheader", { name, exact: true }),
    labels: async () => (await grid.locator("tbody td:first-child").allTextContents()).map((text) => text.replace(/ ⚠$/, "")),
    focus: () => page.evaluate(() => {
      const active = (window as unknown as { app: AppElement }).app.table.shadowRoot!.activeElement as HTMLElement | null;
      return active === null ? null : active.tagName === "TH" ? `header ${active.textContent}`
        : `${active.closest("tr")!.cells[0].textContent!.replace(/ ⚠$/, "")} ${active.dataset.column}`;
    }),
  };
}

test("choosing a header sorts the table, and again reverses it, without changing the document", async () => {
  const page = await librarianPage();
  const { grid, header, labels, focus } = await booksTable(page);
  const own = await labels();
  assert.equal(await grid.locator("th[aria-sort]").count(), 0);
  await header("Pages").click();
  assert.equal(await header("Pages").getAttribute("aria-sort"), "ascending");
  assert.equal(await header("Pages").evaluate((th) => getComputedStyle(th, "::after").content), '"▲" / ""');
  assert.equal((await labels()).at(-1), "Emma by Austen", "474 is the only number");
  await header("Pages").click();
  assert.equal(await header("Pages").getAttribute("aria-sort"), "descending");
  assert.equal((await labels())[0], "Emma by Austen");
  assert.equal(await grid.locator("th[aria-sort]").count(), 1);
  assert.equal(await focus(), "header Pages");
  assert.equal(await page.evaluate(() => (window as unknown as { app: AppElement }).app.model!.isSaveNeeded), false);
  // A row chosen as shown is that row's object.
  await grid.getByRole("gridcell", { name: "Persuasion by Austen" }).click();
  assert.equal(await page.getByRole("textbox", { name: "Title" }).inputValue(), "Persuasion");
  // Code can set the order, and go back to the list's own.
  await page.evaluate(() => {
    (window as unknown as { app: AppElement }).app.table.sortOrder = [];
  });
  await booksTable(page);
  assert.deepEqual(await labels(), own);
});

test("the keyboard reaches the headers and sorts, and the focus stays on its row when an edit moves it", async () => {
  const page = await librarianPage();
  const { grid, labels, focus } = await booksTable(page);
  const first = (await labels())[0];
  await grid.locator("tbody tr").first().locator("td").nth(1).click();
  await page.keyboard.press("ArrowUp");
  assert.equal(await focus(), "header ISBN");
  assert.equal(await grid.locator('[tabindex="0"]').count(), 1, "one stop in the tab order");
  await page.keyboard.press("ArrowRight");
  assert.equal(await focus(), "header Pages");
  await page.keyboard.press("Enter");
  await page.keyboard.press("Space");
  assert.equal(await grid.getByRole("columnheader", { name: "Pages" }).getAttribute("aria-sort"), "descending");
  assert.equal(await focus(), "header Pages");
  await page.keyboard.press("ArrowDown");
  assert.equal(await focus(), `${first} 2`);
  // Another book gets more pages than Emma: its row moves to the top, and the focus with it.
  await grid.getByRole("row").filter({ hasText: "Persuasion" }).locator("td").nth(2).dblclick();
  const pages = grid.getByRole("textbox", { name: "Pages" });
  await pages.fill("900");
  await pages.press("Enter");
  assert.equal(await bookValue(page, "Persuasion", "pages"), "900");
  assert.equal(await focus(), "Persuasion by Austen 2");
});

test("sorting commits what is being typed first, and waits if it is refused", async () => {
  const page = await librarianPage();
  const { grid, header } = await booksTable(page);
  const cell = grid.getByRole("row").filter({ hasText: "Emma" }).locator("td").nth(2);
  await cell.dblclick();
  const pages = grid.getByRole("textbox", { name: "Pages" });
  await pages.fill("lots");
  await header("ISBN").click();
  assert.equal(await pages.getAttribute("aria-invalid"), "true");
  assert.equal(await grid.locator("th[aria-sort]").count(), 0);
  await pages.fill("500");
  await header("ISBN").click();
  assert.equal(await bookValue(page, "Emma", "pages"), "500");
  assert.equal(await header("ISBN").getAttribute("aria-sort"), "ascending");
});

test("cells that can't be edited say why", async () => {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { lock(c: string, f: string): void } }).harness.lock("Book", "isbn"));
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  const grid = page.getByRole("grid", { name: "E", exact: true });
  const isbn = grid.getByRole("row").filter({ hasText: "Emma" }).getByRole("gridcell").nth(1);
  assert.equal(await isbn.getAttribute("aria-readonly"), "true");
  assert.equal(await isbn.getAttribute("title"), "ISBN can't be edited: the application doesn't allow it now");
  await isbn.dblclick();
  assert.equal(await grid.getByRole("textbox").count(), 0);
  await page.getByRole("status").filter({ hasText: "ISBN can't be edited: the application doesn't allow it now" }).waitFor();
});

test("choosing a book in the table shows it in the form, and editing it is undoable", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("gridcell", { name: "Emma by Austen" }).click();
  assert.equal(await page.getByRole("textbox", { name: "ISBN" }).inputValue(), "9780141439587");
  // A page of the form, by its tab.
  await page.getByRole("tab", { name: "Details" }).click();
  const pages = page.getByRole("textbox", { name: "Pages" });
  assert.equal(await pages.inputValue(), "474");
  await pages.fill("500");
  await pages.press("Tab");
  assert.equal(await bookValue(page, "Emma", "pages"), "500");
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: /^Undo/ }).click();
  assert.equal(await bookValue(page, "Emma", "pages"), "474");
  await page.getByLabel("Category").selectOption({ label: "Science and nature" });
  assert.equal(await bookValue(page, "Emma", "category"), "Science and nature");
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Emma", "category"), "Fiction");
});

test("a bad value is refused in place and announced", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("gridcell", { name: "Emma by Austen" }).click();
  await page.getByRole("tab", { name: "Details" }).click();
  const pages = page.getByRole("textbox", { name: "Pages" });
  await pages.fill("many");
  await pages.press("Tab");
  assert.equal(await pages.getAttribute("aria-invalid"), "true");
  const described = await pages.getAttribute("aria-describedby");
  assert.match(await page.locator(`vn-form #${described}`).textContent() ?? "", /'many' is not a valid/);
  assert.equal(await bookValue(page, "Emma", "pages"), "474");
});

test("problems list the declared rules, and choosing one reveals its book", async () => {
  const page = await librarianPage();
  const problems = page.getByRole("grid", { name: "Problems" });
  await problems.getByRole("gridcell", { name: "ISBN should be 13 digits." }).waitFor();
  assert.match(await page.locator("vn-problems").getByRole("status").textContent() ?? "", /2 warnings/);
  await problems.getByRole("gridcell", { name: "ISBN should be 13 digits." }).click();
  const selected = page.getByRole("tree").locator('[aria-selected="true"]');
  assert.match(await selected.textContent() ?? "", /Persuasion/);
  assert.equal(await page.getByLabel("ISBN").inputValue(), "123");
  await page.getByLabel("ISBN").fill("9780141439686");
  await page.getByLabel("ISBN").press("Tab");
  await page.getByRole("status").filter({ hasText: "1 warning" }).waitFor();
  assert.equal(await problems.getByRole("gridcell", { name: "ISBN should be 13 digits." }).count(), 0);
});

test("a problem's context menu applies its quick fix as one undoable change, from the mouse and the keyboard", async () => {
  const page = await librarianPage();
  const problems = page.getByRole("grid", { name: "Problems" });
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  await page.getByRole("treeitem", { name: "Emma by Austen" }).click();
  await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  await page.locator("vn-form").getByRole("textbox", { name: "Pages" }).fill("20000");
  await page.locator("vn-form").getByRole("textbox", { name: "Pages" }).press("Tab");
  const tooLong = problems.getByRole("gridcell", { name: /^Pages must be between/ });
  await tooLong.waitFor();
  assert.equal(await tooLong.getAttribute("aria-haspopup"), "menu");
  await tooLong.click({ button: "right" });
  const menu = page.getByRole("menu", { name: "Quick fixes" });
  assert.deepEqual(await menu.getByRole("menuitem").allTextContents(), ["Set Pages to 10000"]);
  const box = (await menu.boundingBox())!;
  const window = page.viewportSize()!;
  assert.ok(box.y + box.height <= window.height && box.x + box.width <= window.width, "the menu fits in the window");
  await menu.getByRole("menuitem").click();
  assert.equal(await bookValue(page, "Emma", "pages"), "10000");
  await tooLong.waitFor({ state: "detached" });
  // The focus stays in the list, on the problem that took its place, and Undo takes the fix back.
  const active = () => page.locator("vn-problems").evaluate((view) => view.shadowRoot!.activeElement?.textContent ?? null);
  assert.ok(await active());
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Emma", "pages"), "20000");
  await tooLong.waitFor();
  // Errors come first: Home reaches it.
  await page.keyboard.press("Home");
  assert.match(await active() ?? "", /^Pages must be between/);
  await page.keyboard.press("Shift+F10");
  await menu.waitFor();
  await page.keyboard.press("Escape");
  assert.equal(await menu.count(), 0);
  assert.match(await active() ?? "", /^Pages must be between/);
  await page.keyboard.press("Shift+F10");
  await page.keyboard.press("Enter");
  assert.equal(await bookValue(page, "Emma", "pages"), "10000");
  // A problem whose rule offers nothing says so.
  await problems.getByRole("gridcell", { name: "ISBN should be 13 digits." }).click({ button: "right" });
  const none = menu.getByRole("menuitem", { name: "No quick fixes available" });
  assert.equal(await none.getAttribute("aria-disabled"), "true");
});

test("the context menu runs the file's action, and Save clears the dirty mark", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  const emma = page.getByRole("treeitem", { name: "Emma by Austen" });
  await emma.click({ button: "right" });
  await page.getByRole("menuitem", { name: "File Under Science" }).click();
  assert.equal(await bookValue(page, "Emma", "category"), "Science and nature");
  const title = page.locator("vn-app .title");
  assert.equal(await title.textContent(), "*City");
  await page.keyboard.press("Control+s");
  await page.locator("vn-app .title", { hasText: /^City$/ }).waitFor();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: /^Undo/ }).textContent(), "Undo File Under ScienceCtrl+Z");
});

test("an operation asks for its arguments in a dialog, and its book's title is trimmed in the same undo step", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("treeitem", { name: "Austen", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Add book" }).click();
  const dialog = page.getByRole("dialog", { name: "Add book" });
  const title = dialog.getByRole("textbox", { name: /Title/ });
  assert.equal(await title.evaluate((input) => (input.getRootNode() as ShadowRoot).activeElement === input), true,
    "the first field has the focus");
  // OK without a title says what is missing and keeps the dialog open.
  await dialog.getByRole("button", { name: "OK" }).click();
  assert.equal(await dialog.getByRole("alert").textContent(), "Title is required.");
  await title.fill("  Mansfield Park ");
  await dialog.getByRole("button", { name: "OK" }).click();
  await dialog.waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Mansfield Park", "author"), "Austen");
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: /^Undo/ }).textContent(), "Undo Add bookCtrl+Z");
  await page.keyboard.press("Escape");
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Mansfield Park", "author"), null, "one undo takes back the book and the trim");
  assert.equal(await bookValue(page, "  Mansfield Park ", "author"), null);
});

test("Cancel in an operation's dialog changes nothing", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("treeitem", { name: "Darwin", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Add book" }).click();
  const dialog = page.getByRole("dialog", { name: "Add book" });
  await dialog.getByRole("textbox", { name: /Title/ }).fill("Origin");
  await dialog.getByRole("button", { name: "Cancel" }).click();
  await dialog.waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Origin", "author"), null);
  assert.equal(await page.locator("vn-app .title").textContent(), "City");
});

test("New on a partition opens the wizard, whose pages, conditions and Finish make one undoable book", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book" }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("heading", { name: "Book", exact: true }).waitFor();
  const title = wizard.getByRole("textbox", { name: "Title" });
  assert.equal(await title.inputValue(), "Untitled", "the initial value is there before the user types");
  assert.equal(await title.evaluate((input) => (input.getRootNode() as ShadowRoot).activeElement === input), true,
    "the first field has the focus");
  assert.equal(await wizard.getByRole("button", { name: "Back" }).isDisabled(), true);
  await title.fill("Middlemarch");
  await wizard.getByRole("button", { name: "Next" }).click();
  await wizard.getByRole("heading", { name: "Details" }).waitFor();
  assert.equal(await wizard.getByText("Books by them").count(), 0, "a field shown only once there is an author");
  await wizard.getByRole("combobox", { name: "Author" }).selectOption({ label: "Austen" });
  await wizard.getByText("Books by them").waitFor();
  await wizard.getByRole("button", { name: "Back" }).click();
  assert.equal(await wizard.getByRole("textbox", { name: "Title" }).inputValue(), "Middlemarch", "Back keeps what was typed");
  assert.equal(await bookValue(page, "Middlemarch", "author"), null, "nothing is added before Finish");
  await wizard.getByRole("button", { name: "Finish" }).click();
  await wizard.waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Middlemarch", "author"), "Austen");
  await page.getByRole("treeitem", { name: /^Middlemarch/ }).waitFor();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: /^Undo/ }).textContent(), "Undo New BookCtrl+Z");
  await page.keyboard.press("Escape");
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Middlemarch", "title"), null);
});

test("Cancel and Escape in the wizard leave the model as it was", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  for (const close of ["Cancel", "Escape"]) {
    await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
    await page.getByRole("menuitem", { name: "New Book" }).click();
    const wizard = page.getByRole("dialog", { name: "New Book" });
    await wizard.getByRole("textbox", { name: "Title" }).fill("Daniel Deronda");
    if (close === "Cancel") {
      await wizard.getByRole("button", { name: "Cancel" }).click();
    } else {
      await page.keyboard.press("Escape");
    }
    await wizard.waitFor({ state: "hidden" });
    assert.equal(await bookValue(page, "Daniel Deronda", "title"), null, close);
  }
  assert.equal(await page.locator("vn-app .title").textContent(), "City");
});

test("Finish right after typing lands, though what was typed brings a message that moves the buttons", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book" }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("textbox", { name: "Title" }).fill("Emma again");
  await wizard.getByRole("textbox", { name: "ISBN" }).fill("9780141439587"); // Emma's: a warning
  await wizard.getByRole("button", { name: "Finish" }).click();
  await wizard.waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Emma again", "isbn"), "9780141439587");
});

test("a page the application replaces is shown in the wizard, and Finish waits for it", async () => {
  const page = await librarianPage();
  await page.evaluate(() => {
    const { app, ePackage } = window as unknown as {
      app: { wizards: { page(c: unknown, t: string, f: (form: { object: { eSet(f: string, v: unknown): void } }) => unknown): void } };
      ePackage: { getEClassifier(name: string): unknown };
    };
    app.wizards.page(ePackage.getEClassifier("Book"), "Details", (form) => {
      const input = document.createElement("input");
      input.setAttribute("aria-label", "Page count");
      input.addEventListener("input", () => form.object.eSet("pages", Number(input.value)));
      return { element: input, complete: () => input.value !== "" };
    });
  });
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book" }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("textbox", { name: "Title" }).fill("Felix Holt");
  assert.equal(await wizard.getByRole("button", { name: "Finish" }).isDisabled(), true, "the replaced page isn't complete");
  await wizard.getByRole("button", { name: "Next" }).click();
  const count = wizard.getByRole("textbox", { name: "Page count" });
  await count.fill("480");
  assert.equal(await wizard.getByRole("button", { name: "Finish" }).isDisabled(), false);
  await wizard.getByRole("button", { name: "Finish" }).click();
  await wizard.waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Felix Holt", "pages"), "480");
});

test("Edit > Find lists matches by text, follows changes, and choosing one reveals its object", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("tree").getByRole("treeitem").first().click();
  await page.keyboard.press("Control+f");
  assert.equal(await page.getByRole("tab", { name: "Find" }).getAttribute("aria-selected"), "true");
  const text = page.getByRole("searchbox", { name: "Find:" });
  assert.equal(await text.evaluate((input) => input === (input.getRootNode() as ShadowRoot).activeElement), true);
  await text.fill("austen");
  await text.press("Enter");
  const matches = page.getByRole("grid", { name: "Matches" });
  const objects = () => matches.locator("tbody tr td:first-child").allTextContents();
  assert.deepEqual(await objects(), ["Austen", "Emma by Austen", "Persuasion by Austen"]);
  assert.match(await page.locator("vn-find .summary").textContent() ?? "", /^3 matches for "austen"$/);
  await matches.getByRole("gridcell", { name: "Persuasion by Austen" }).click();
  assert.match(await page.getByRole("tree").locator('[aria-selected="true"]').textContent() ?? "", /Persuasion/);
  assert.equal(await page.getByLabel("ISBN").inputValue(), "123");
  // The search runs again as the model changes.
  await page.getByRole("textbox", { name: "Title" }).fill("Sense");
  await page.getByRole("textbox", { name: "Title" }).press("Tab");
  await matches.getByRole("gridcell", { name: "Sense by Austen" }).waitFor();
  assert.deepEqual(await objects(), ["Austen", "Emma by Austen", "Sense by Austen"]);
  // From the keyboard: arrows move among the matches, Enter chooses one.
  await matches.getByRole("gridcell", { name: "Sense by Austen" }).focus();
  await page.keyboard.press("ArrowUp");
  await page.keyboard.press("Enter");
  assert.match(await page.getByRole("tree").locator('[aria-selected="true"]').textContent() ?? "", /Emma/);
});

test("Find by a condition, only in the selected object, and says when a condition applies to nothing", async () => {
  const page = await librarianPage();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: /^Find/ }).click();
  const text = page.getByRole("searchbox", { name: "Find:" });
  await page.getByRole("radio", { name: /A condition/ }).check();
  await text.fill("category = Fiction");
  await page.getByRole("button", { name: "Find", exact: true }).click();
  const summary = page.locator("vn-find .summary");
  assert.match(await summary.textContent() ?? "", /^\d+ match(es)? for "category = Fiction"$/);
  assert.ok((await page.getByRole("grid", { name: "Matches" }).locator("tbody tr").allTextContents())
    .every((row) => row.includes("Condition")));
  await text.fill("overdue");
  await text.press("Enter");
  assert.match(await summary.textContent() ?? "", /^The condition "overdue" doesn't apply to anything here/);
  assert.equal(await page.getByRole("grid", { name: "Matches" }).count(), 0);
  // Only in an object: the choice names it, and is off while nothing is selected.
  const only = page.getByRole("checkbox", { name: /^Only in/ });
  assert.equal(await only.isDisabled(), true);
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("tree").getByRole("treeitem", { name: "Austen", exact: true }).click();
  assert.equal(await page.getByRole("checkbox", { name: "Only in Austen" }).isDisabled(), false);
  await page.getByRole("radio", { name: "Text in labels and values" }).check();
  await page.getByRole("checkbox", { name: "Only in Austen" }).check();
  await text.fill("e");
  await text.press("Enter");
  assert.match(await summary.textContent() ?? "", /^\d+ match(es)? for "e" in Austen$/);
  assert.deepEqual(await page.getByRole("grid", { name: "Matches" }).locator("tbody tr td:first-child").allTextContents(),
    ["Austen"]);
});

function addTransfers(page: Page, exporters: number): Promise<void> {
  return page.evaluate((count) =>
    (window as unknown as { harness: { addTransfers(n: number): void } }).harness.addTransfers(count), exporters);
}

test("File > Import is listed once there is an importer, and an import is one undoable change", async () => {
  const page = await librarianPage();
  await page.getByRole("menuitem", { name: "File" }).click();
  assert.equal(await page.getByRole("menuitem", { name: "Import…" }).isVisible(), false);
  assert.equal(await page.getByRole("menuitem", { name: "Export…" }).isVisible(), false);
  await page.keyboard.press("Escape");
  await addTransfers(page, 1);
  await page.getByRole("menuitem", { name: "File" }).click();
  const chooser = page.waitForEvent("filechooser");
  await page.getByRole("menuitem", { name: "Import…" }).click();
  const files = await chooser;
  assert.equal(await files.element().getAttribute("accept"), ".txt");
  await files.setFiles({ name: "writers.txt", mimeType: "text/plain", buffer: Buffer.from("Brontë\nEliot\n") });
  await page.getByRole("status").filter({ hasText: "Imported writers.txt" }).waitFor();
  await page.getByRole("tab", { name: "People" }).click();
  const writers = () => page.getByRole("tree").getByRole("treeitem").allTextContents();
  assert.ok((await writers()).some((each) => each.includes("Eliot")));
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: /^Undo/ }).locator(".text").textContent(), "Undo Import from writers.txt");
  await page.getByRole("menuitem", { name: /^Undo/ }).click();
  assert.ok(!(await writers()).some((each) => each.includes("Eliot")));
  // A file with nothing in it is refused, and says so.
  await page.getByRole("menuitem", { name: "File" }).click();
  const again = page.waitForEvent("filechooser");
  await page.getByRole("menuitem", { name: "Import…" }).click();
  await (await again).setFiles({ name: "empty.txt", mimeType: "text/plain", buffer: Buffer.from("\n") });
  await page.getByRole("status").filter({ hasText: "empty.txt has nothing to import." }).waitFor();
});

test("File > Export downloads what the exporter writes where the browser has no save picker", async () => {
  const page = await librarianPage();
  await addTransfers(page, 1);
  await page.evaluate(() => { (window as unknown as { showSaveFilePicker?: unknown }).showSaveFilePicker = undefined; });
  const download = page.waitForEvent("download");
  await page.getByRole("menuitem", { name: "File" }).click();
  await page.getByRole("menuitem", { name: "Export…" }).click();
  const file = await download;
  assert.equal(file.suggestedFilename(), "City.txt");
  const chunks: Buffer[] = [];
  for await (const chunk of await file.createReadStream()) {
    chunks.push(chunk as Buffer);
  }
  assert.equal(Buffer.concat(chunks).toString(), "Emma\nPersuasion\nEvolution");
  await page.getByRole("status").filter({ hasText: "Exported City.txt" }).waitFor();
});

test("File > Export asks which exporter when there are several, and saves through the save picker", async () => {
  const page = await librarianPage();
  await addTransfers(page, 2);
  await page.evaluate(() => {
    const record = window as unknown as { written?: string; suggested?: string; showSaveFilePicker: unknown };
    record.showSaveFilePicker = async (options: { suggestedName: string }) => {
      record.suggested = options.suggestedName;
      return {
        name: "catalog.csv",
        createWritable: async () => ({
          write: async (data: Blob) => { record.written = await data.text(); },
          close: async () => {},
        }),
      };
    };
  });
  await page.getByRole("menuitem", { name: "File" }).click();
  await page.getByRole("menuitem", { name: "Export…" }).click();
  const dialog = page.getByRole("dialog", { name: "Export as" });
  assert.deepEqual(await dialog.getByRole("listitem").allTextContents(), ["Titles as text", "Titles as CSV"]);
  await page.keyboard.press("Escape");
  assert.equal(await dialog.count(), 0, "Escape exports nothing");
  await page.getByRole("menuitem", { name: "File" }).click();
  await page.getByRole("menuitem", { name: "Export…" }).click();
  await page.getByRole("dialog", { name: "Export as" }).getByRole("button", { name: "Titles as CSV" }).click();
  await page.getByRole("status").filter({ hasText: "Exported catalog.csv" }).waitFor();
  assert.deepEqual(await page.evaluate(() => {
    const record = window as unknown as { written?: string; suggested?: string };
    return [record.suggested, record.written];
  }), ["City.csv", "title\nEmma\nPersuasion\nEvolution"]);
});

function preferenceState(page: Page, name: string): Promise<{ value: unknown; stored: unknown }> {
  return page.evaluate((n) =>
    (window as unknown as { harness: { preferenceState(n: string): { value: unknown; stored: unknown } } }).harness.preferenceState(n), name);
}

test("Edit > Preferences shows the file's preference, and changing it marks books at once and is kept", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  const evolution = page.getByRole("tree").getByRole("treeitem", { name: "E", exact: true });
  await evolution.click();
  await page.keyboard.press("ArrowRight");
  const marks = () => page.getByRole("tree").getByRole("treeitem", { name: "Evolution" }).locator("img.decoration").count();
  assert.equal(await marks(), 1);
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: "Preferences…" }).click();
  const dialog = page.getByRole("dialog", { name: "Preferences" });
  assert.equal(await dialog.getByRole("tablist").count(), 0, "one page needs no tabs");
  assert.equal(await dialog.getByRole("heading", { name: "General" }).count(), 1);
  const check = dialog.getByRole("checkbox", { name: "Mark books without an author" });
  assert.equal(await check.isChecked(), true);
  await check.uncheck();
  assert.equal(await marks(), 0, "the decoration follows the preference");
  assert.deepEqual(await preferenceState(page, "flagUnattributed"), { value: false, stored: { flagUnattributed: "false" } });
  await dialog.getByRole("button", { name: "Restore Defaults" }).click();
  assert.equal(await check.isChecked(), true);
  assert.equal(await marks(), 1);
  assert.deepEqual(await preferenceState(page, "flagUnattributed"), { value: true, stored: null },
    "only values that differ from their defaults are kept");
  await page.keyboard.press("Escape");
  assert.equal(await dialog.count(), 0);
});

test("preferences in categories have pages of their own, and a value of the wrong kind is refused in place", async () => {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { declarePreferences(): void } }).harness.declarePreferences());
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: "Preferences…" }).click();
  const dialog = page.getByRole("dialog", { name: "Preferences" });
  assert.deepEqual(await dialog.getByRole("tab").allTextContents(), ["General", "Lists"]);
  await dialog.getByRole("tab", { name: "General" }).focus();
  await page.keyboard.press("ArrowDown");
  assert.equal(await dialog.getByRole("tab", { name: "Lists" }).getAttribute("aria-selected"), "true");
  const size = dialog.getByRole("textbox", { name: "Books a page:" });
  assert.equal(await size.inputValue(), "20");
  await size.fill("lots");
  await size.press("Tab");
  assert.equal(await size.getAttribute("aria-invalid"), "true");
  assert.match(await dialog.getByRole("alert").filter({ hasText: /./ }).textContent() ?? "", /whole number, not 'lots'/);
  assert.equal((await preferenceState(page, "pageSize")).value, 20, "a refused value isn't kept");
  await size.fill("30");
  await size.press("Tab");
  assert.equal(await size.getAttribute("aria-invalid"), null);
  await dialog.getByRole("combobox", { name: "Sort by:" }).selectOption("author");
  assert.deepEqual(await preferenceState(page, "sortBy"), { value: "author", stored: { pageSize: "30", sortBy: "author" } });
  await dialog.getByRole("button", { name: "Restore Defaults" }).click();
  assert.equal(await size.inputValue(), "20");
  assert.deepEqual(await preferenceState(page, "pageSize"), { value: 20, stored: null });
  await dialog.getByRole("button", { name: "Close" }).click();
  assert.equal(await dialog.count(), 0);
});

test("Edit > Delete deletes what the navigator has selected, and is off while nothing is", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: "Delete" }).getAttribute("aria-disabled"), "true");
  await page.keyboard.press("Escape");
  const tree = page.getByRole("tree");
  await tree.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  await tree.getByRole("treeitem", { name: "Evolution" }).click();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: "Delete" }).click();
  await tree.getByRole("treeitem", { name: "Evolution" }).waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Evolution", "title"), null);
  await page.keyboard.press("Control+z");
  await tree.getByRole("treeitem", { name: "Evolution" }).waitFor();
});

test("Delete on a writer with books says why it can't, and Escape closes the dialog", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "People" }).click();
  const austen = page.getByRole("tree").getByRole("treeitem").filter({ hasText: "Austen" }).first();
  await austen.click();
  await austen.press("Delete");
  const refusal = page.getByRole("alertdialog", { name: "Cannot Delete" });
  assert.deepEqual(await refusal.getByRole("listitem").allTextContents(), ["Cannot delete Austen: the Author of Emma by Austen refers to it.",
    "Cannot delete Austen: the Author of Persuasion by Austen refers to it."]);
  assert.ok(await refusal.getByRole("button", { name: "OK" }).evaluate((button) =>
    (button.getRootNode() as ShadowRoot).activeElement === button), "OK has the focus");
  await page.keyboard.press("Escape");
  await refusal.waitFor({ state: "detached" });
  assert.ok(await austen.isVisible());
});

/** A team's form in place of Librarian, and its values of a feature as names or numbers. */
async function teamPage(): Promise<{ page: Page; values(feature: string): Promise<string[]>; undo(): Promise<void> }> {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { showTeam(): Promise<void> } }).harness.showTeam());
  type Club = { club: { values(f: string): string[]; document: { undo(): void } } };
  return {
    page,
    values: (feature) => page.evaluate((f) => (window as unknown as Club).club.values(f), feature),
    undo: () => page.evaluate(() => (window as unknown as Club).club.document.undo()),
  };
}

test("a yes is a check mark, read as Yes, and a value nobody knows is empty, or a dash for yes or no", async () => {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { showPeople(): Promise<void> } }).harness.showPeople());
  const known = (name: string) => page.evaluate((n) => (window as unknown as { town(name: string): unknown }).town(n), name);
  const table = page.locator("vn-table");
  const cells = (row: string) => table.locator("tbody tr").filter({ hasText: row }).getByRole("gridcell");
  assert.deepEqual((await table.getByRole("columnheader").allTextContents()).slice(1), ["Name", "Born", "Rank", "Height", "Alive", "Member"]);
  assert.deepEqual((await cells("Ann").allTextContents()).slice(1), ["Ann", "", "", "0", "\u2013", ""]);
  assert.deepEqual((await cells("Bob").allTextContents()).slice(1), ["Bob", "0", "", "0", "\u2713", "\u2713"]);
  const spoken = (row: string) => cells(row).getByRole("img").evaluateAll((marks) => marks.map((mark) => mark.getAttribute("aria-label")));
  assert.deepEqual([await spoken("Ann"), await spoken("Bob")], [["Unknown", "No"], ["Yes", "Yes"]]);
  assert.equal(await cells("Bob").nth(6).evaluate((cell) => getComputedStyle(cell).textAlign), "center");

  // A cell that can be unknown opens neither on nor off, and Enter leaves it so.
  await cells("Ann").nth(5).dblclick();
  const box = table.getByRole("checkbox", { name: "Alive" });
  assert.equal(await box.evaluate((input: HTMLInputElement) => input.indeterminate), true);
  await box.press("Enter");
  assert.equal(await known("alive"), "unknown");
  await cells("Ann").nth(5).dblclick();
  await box.press("Space");
  assert.equal(await known("alive"), true);

  // The form's check box goes from yes to no, to unknown and back.
  const alive = page.locator("vn-form").getByRole("checkbox", { name: "Alive" });
  const states: unknown[] = [];
  for (let i = 0; i < 3; i++) {
    await alive.press("Space");
    states.push(await known("alive"), await alive.evaluate((input: HTMLInputElement) => input.indeterminate));
  }
  assert.deepEqual(states, [false, false, "unknown", true, true, false]);

  const born = page.locator("vn-form").getByLabel("Born");
  assert.equal(await born.inputValue(), "");
  await born.fill("0");
  await born.press("Enter");
  assert.equal(await known("born"), 0);
  await born.fill("");
  await born.press("Enter");
  assert.equal(await known("born"), "unknown");
  assert.equal(await cells("Ann").nth(2).textContent(), "");
});

test("a many-valued field's Edit opens the values dialog: choices are added, ordered and removed, and OK is one undoable change", async () => {
  const { page, values, undo } = await teamPage();
  const form = page.locator("vn-form");
  const row = form.locator(".field").filter({ hasText: "Members" });
  assert.equal(await row.locator("output").textContent(), "Person Ann");
  await row.getByRole("button", { name: "Edit Members" }).click();
  const dialog = page.getByRole("dialog", { name: "Members of Team Reds" });
  await dialog.waitFor();
  const choices = dialog.getByRole("listbox", { name: "Choices" });
  assert.deepEqual(await choices.locator("option").allTextContents(), ["Person Bob", "Person Cy"], "Ann is chosen already");
  assert.equal(await dialog.getByText("Members takes at least 1 and at most 3 values.").count(), 1);
  // The filter narrows the choices; double-clicking one adds it.
  await dialog.getByRole("searchbox", { name: "Filter choices" }).fill("cy");
  assert.deepEqual(await choices.locator("option").allTextContents(), ["Person Cy"]);
  await choices.locator("option").first().dblclick();
  await dialog.getByRole("searchbox", { name: "Filter choices" }).fill("");
  await choices.selectOption({ label: "Person Bob" });
  await dialog.getByRole("button", { name: "Add \u203a" }).click();
  assert.equal(await dialog.getByRole("button", { name: "Add \u203a" }).isDisabled(), true, "three is the upper bound");
  const list = dialog.getByRole("listbox", { name: "Members" });
  assert.deepEqual(await list.locator("option").allTextContents(), ["Person Ann", "Person Cy", "Person Bob"]);
  // Up moves the selected value; Up is off for the first.
  await list.selectOption({ label: "Person Bob" });
  await dialog.getByRole("button", { name: "Up" }).click();
  await dialog.getByRole("button", { name: "Up" }).click();
  assert.equal(await dialog.getByRole("button", { name: "Up" }).isDisabled(), true);
  // Removing Ann gives her back to the choices.
  await list.selectOption({ label: "Person Ann" });
  await dialog.getByRole("button", { name: "\u2039 Remove" }).click();
  assert.deepEqual(await choices.locator("option").allTextContents(), ["Person Ann"]);
  assert.deepEqual(await values("members"), ["Ann"], "nothing changes before OK");
  await dialog.getByRole("button", { name: "OK" }).click();
  await dialog.waitFor({ state: "detached" });
  assert.deepEqual(await values("members"), ["Bob", "Cy"]);
  assert.equal(await row.locator("output").textContent(), "Person Bob, Person Cy");
  await undo();
  assert.deepEqual(await values("members"), ["Ann"], "OK was one change");
});

test("the values dialog checks typed values, keeps OK off below the lower bound, and Cancel changes nothing", async () => {
  const { page, values } = await teamPage();
  const form = page.locator("vn-form");
  const scores = form.locator(".field").filter({ hasText: "Scores" });
  await scores.getByRole("button", { name: "Edit Scores" }).click();
  const dialog = page.getByRole("dialog", { name: "Scores of Team Reds" });
  const typed = dialog.getByRole("textbox", { name: "Value:" });
  await typed.fill("seven");
  assert.equal(await typed.getAttribute("aria-invalid"), "true");
  assert.match(await dialog.getByRole("status").textContent() ?? "", /Scores/);
  assert.equal(await dialog.getByRole("button", { name: "Add \u203a" }).isDisabled(), true);
  await typed.fill("7");
  await typed.press("Enter");
  await typed.fill("7");
  await typed.press("Enter");
  const list = dialog.getByRole("listbox", { name: "Scores" });
  assert.deepEqual(await list.locator("option").allTextContents(), ["7", "7"], "scores may repeat");
  // Removing a typed value puts it back in the field to correct it.
  await list.selectOption({ index: 1 });
  await dialog.getByRole("button", { name: "\u2039 Remove" }).click();
  assert.equal(await typed.inputValue(), "7");
  await dialog.getByRole("button", { name: "Cancel" }).click();
  await dialog.waitFor({ state: "detached" });
  assert.deepEqual(await values("scores"), []);

  const members = form.locator(".field").filter({ hasText: "Members" });
  await members.getByRole("button", { name: "Edit Members" }).click();
  const membersDialog = page.getByRole("dialog", { name: "Members of Team Reds" });
  await membersDialog.getByRole("listbox", { name: "Members" }).selectOption({ label: "Person Ann" });
  await membersDialog.getByRole("button", { name: "\u2039 Remove" }).click();
  assert.equal(await membersDialog.getByRole("button", { name: "OK" }).isDisabled(), true, "a team needs a member");
  await page.keyboard.press("Escape");
  await membersDialog.waitFor({ state: "detached" });
  assert.deepEqual(await values("members"), ["Ann"]);
});

test("a mixed list's Edit orders the values of all its lists, and asks which list takes a value that fits several", async () => {
  const page = await librarianPage();
  await page.evaluate((ecore) => (window as unknown as { harness: { showReading(ecore: string): Promise<void> } }).harness.showReading(ecore),
    readFileSync(new URL(`../${READING}`, import.meta.url), "utf8"));
  const contents = () => page.evaluate(() => (window as unknown as { reading: { contents(): string[] } }).reading.contents());
  const row = page.locator("vn-form .field").filter({ hasText: "Items" });
  assert.equal(await row.locator("output").textContent(), "Book Emma, Recording Aida, Book Persuasion");
  await row.getByRole("button", { name: "Edit Items" }).click();
  const dialog = page.getByRole("dialog", { name: "Items of Reading List Summer" });
  const list = dialog.getByRole("listbox", { name: "Items" });
  const shown = () => list.locator("option").allTextContents();
  assert.deepEqual(await shown(), ["Book Emma (Books)", "Recording Aida", "Book Persuasion (Books)"]);
  await list.selectOption({ label: "Recording Aida" });
  await dialog.getByRole("button", { name: "Up" }).click();
  // Only one list takes a recording; two take a book, and Escape there leaves the values dialog open.
  const choices = dialog.getByRole("listbox", { name: "Choices" });
  await choices.selectOption({ label: "Recording Tosca" });
  await dialog.getByRole("button", { name: "Add \u203a" }).click();
  assert.deepEqual(await shown(), ["Recording Aida", "Book Emma (Books)", "Book Persuasion (Books)", "Recording Tosca"]);
  await choices.selectOption({ label: "Book Ulysses" });
  await dialog.getByRole("button", { name: "Add \u203a" }).click();
  const which = page.getByRole("dialog", { name: "Which list does Book Ulysses go in?" });
  assert.deepEqual(await which.getByRole("button").allTextContents(), ["Books", "Extras", "Cancel"]);
  await page.keyboard.press("Escape");
  await which.waitFor({ state: "detached" });
  assert.equal((await shown()).length, 4, "no list was picked");
  await dialog.getByRole("button", { name: "Add \u203a" }).click();
  await which.getByRole("button", { name: "Extras" }).click();
  assert.equal((await shown())[4], "Book Ulysses (Extras)");
  // The lists need a book.
  await list.selectOption([{ label: "Book Emma (Books)" }, { label: "Book Persuasion (Books)" }]);
  await dialog.getByRole("button", { name: "\u2039 Remove" }).click();
  assert.equal(await dialog.getByRole("button", { name: "OK" }).isDisabled(), true);
  assert.equal(await dialog.getByText("Books needs at least 1 value.").count(), 1);
  await choices.selectOption({ label: "Book Emma" });
  await dialog.getByRole("button", { name: "Add \u203a" }).click();
  assert.equal((await contents())[0], "books Emma", "nothing changes before OK");
  await dialog.getByRole("button", { name: "OK" }).click();
  await dialog.waitFor({ state: "detached" });
  assert.deepEqual(await contents(), ["recordings Aida", "recordings Tosca", "extras Ulysses", "books Emma"]);
  assert.equal(await row.locator("output").textContent(), "Recording Aida, Recording Tosca, Book Ulysses, Book Emma");
  await page.evaluate(() => (window as unknown as { reading: { document: { undo(): void } } }).reading.document.undo());
  assert.deepEqual(await contents(), ["books Emma", "recordings Aida", "books Persuasion"], "OK was one change");
});

/** The Holdings tab with its E partition open, and the tree's row names. */
async function holdings(page: Page): Promise<{ names(): Promise<string[]> }> {
  const tree = page.getByRole("tree");
  await page.getByRole("tab", { name: "Holdings" }).click();
  await tree.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  return { names: () => tree.getByRole("treeitem").allTextContents().then((all) => all.map((n) => n.replace(/^[▸▾]/, ""))) };
}

test("Copy and Paste in the navigator add a copy as one undoable change, from the keyboard and Edit menu", async () => {
  const page = await librarianPage();
  const { names } = await holdings(page);
  const tree = page.getByRole("tree");
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: "Paste" }).getAttribute("aria-disabled"), "false",
    "another tab may have copied objects, which only reading the clipboard can tell");
  await page.keyboard.press("Escape");
  await tree.getByRole("treeitem", { name: "Evolution" }).click();
  await page.keyboard.press("Control+c");
  await page.getByRole("status").filter({ hasText: "Copied Evolution." }).waitFor();
  await tree.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: "Paste" }).click();
  // The menu's Paste reads the clipboard first, which takes the browser a moment.
  await tree.getByRole("treeitem", { name: "Evolution" }).nth(1).waitFor();
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "Evolution", "P"]);
  await page.keyboard.press("Control+z");
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "P"]);
});

test("a book copied in one tab is pasted in another with Ctrl+V, saying what was left out", async () => {
  const page = await librarianPage();
  await holdings(page);
  await page.getByRole("tree").getByRole("treeitem", { name: "Emma by Austen" }).click();
  await page.keyboard.press("Control+c");
  await page.getByRole("status").filter({ hasText: "Copied Emma" }).waitFor();
  const other = await librarianPage({ beside: page });
  const { names } = await holdings(other);
  const tree = other.getByRole("tree");
  await tree.getByRole("treeitem", { name: "E", exact: true }).click();
  await other.keyboard.press("Control+v");
  await other.getByRole("status").filter({ hasText: "Pasted. 1 reference to an object that wasn't copied was left out." }).waitFor();
  assert.equal((await names()).filter((name) => name.startsWith("Emma")).length, 2);
  await other.keyboard.press("Control+z");
  assert.equal((await names()).filter((name) => name.startsWith("Emma")).length, 1);
});

test("Edit > Paste reads the system clipboard if the browser lets it, and says so if not", async () => {
  const page = await librarianPage();
  await page.context().grantPermissions(["clipboard-write"]);
  await holdings(page);
  await page.getByRole("tree").getByRole("treeitem", { name: "Evolution" }).click();
  await page.keyboard.press("Control+c");
  await page.getByRole("status").filter({ hasText: "Copied Evolution." }).waitFor();
  const other = await librarianPage({ beside: page });
  const { names } = await holdings(other);
  const paste = async () => {
    await other.getByRole("tree").getByRole("treeitem", { name: "E", exact: true }).click();
    await other.getByRole("menuitem", { name: "Edit" }).click();
    await other.getByRole("menuitem", { name: "Paste" }).click();
  };
  await paste();
  await other.getByRole("status").filter({ hasText: "Can't paste: the browser doesn't let this page read the clipboard" }).waitFor();
  await page.context().grantPermissions(["clipboard-read", "clipboard-write"]);
  await paste();
  await other.waitForFunction(() => (window as never as { app: { model: { canUndo: boolean } } }).app.model.canUndo);
  assert.equal((await names()).filter((name) => name === "Evolution").length, 2);
});

test("a copy goes to another document opened in the page, though the browser refuses the clipboard", async () => {
  const page = await librarianPage();
  await page.evaluate(() => {
    navigator.clipboard.writeText = () => Promise.reject(new Error("refused"));
    navigator.clipboard.readText = () => Promise.reject(new Error("refused"));
  });
  await page.evaluate(() => {
    document.execCommand = () => false;
  });
  await holdings(page);
  await page.getByRole("tree").getByRole("treeitem", { name: "Evolution" }).click();
  await page.keyboard.press("Control+c");
  await page.evaluate(() => (window as never as { harness: { openOther(): Promise<void> } }).harness.openOther());
  assert.equal(await page.getByRole("treeitem").count(), 0, "with nothing in it, Paste goes into the library itself");
  await page.getByRole("menuitem", { name: "Edit" }).click();
  await page.getByRole("menuitem", { name: "Paste" }).click();
  await page.waitForFunction(() => (window as never as { app: { model: { canUndo: boolean } } }).app.model.canUndo);
  assert.equal(await bookValue(page, "Evolution", "title"), "Evolution");
});

test("Cut in the context menu deletes the object and Paste puts its copy back", async () => {
  const page = await librarianPage();
  const { names } = await holdings(page);
  const tree = page.getByRole("tree");
  await tree.getByRole("treeitem", { name: "Evolution" }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Cut" }).click();
  await tree.getByRole("treeitem", { name: "Evolution" }).waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Evolution", "title"), null);
  await tree.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("Control+v");
  await tree.getByRole("treeitem", { name: "Evolution" }).waitFor();
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "P"]);
});

test("dragging a book with Ctrl onto its partition copies it, and a link where it can't go says why", async () => {
  const page = await librarianPage();
  const { names } = await holdings(page);
  const tree = page.getByRole("tree");
  const evolution = tree.getByRole("treeitem", { name: "Evolution" });
  await page.keyboard.down("Control");
  await evolution.dragTo(tree.getByRole("treeitem", { name: "E", exact: true }));
  await page.keyboard.up("Control");
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "Evolution", "P"]);
  await page.keyboard.press("Control+z");
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "P"]);
  // With Ctrl and Shift, a link: a book has no reference that can refer to another.
  await page.keyboard.down("Control");
  await page.keyboard.down("Shift");
  await evolution.dragTo(tree.getByRole("treeitem", { name: "Emma by Austen" }));
  await page.keyboard.up("Shift");
  await page.keyboard.up("Control");
  await page.getByRole("status").filter({ hasText: "Can't drop here: Emma by Austen can't refer to Evolution." }).waitFor();
  assert.deepEqual(await names(), ["E", "Emma by Austen", "Evolution", "P"]);
});

test("Move To… works by clicking: a place that is refused says why, and Cancel changes nothing", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "People" }).click();
  const writers = page.getByRole("treeitem");
  await writers.filter({ hasText: "Austen" }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Move To…" }).click();
  await writers.filter({ hasText: "Darwin" }).click();
  await page.getByRole("menuitem", { name: "Cancel", exact: true }).click();
  assert.deepEqual(await writers.allTextContents(), ["Austen", "Darwin"]);
  await writers.filter({ hasText: "Austen" }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Move To…" }).click();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("status").filter({ hasText: /^Can't drop here: / }).waitFor();
  assert.equal(await page.getByRole("menu").count(), 0);
  await page.getByRole("tab", { name: "People" }).click();
  await writers.filter({ hasText: "Darwin" }).click();
  await page.getByRole("menuitem", { name: "Move After Darwin" }).click();
  assert.deepEqual(await writers.allTextContents(), ["Darwin", "Austen"]);
});

test("a book dragged from the table onto a writer becomes theirs, as Librarian's drop policy says", async () => {
  const page = await librarianPage();
  await holdings(page);
  const grid = page.getByRole("grid", { name: "E", exact: true });
  await grid.getByRole("gridcell", { name: "Evolution" }).waitFor();
  await page.getByRole("tab", { name: "People" }).click();
  const darwin = page.getByRole("tree").getByRole("treeitem").filter({ hasText: "Darwin" }).first();
  await grid.getByRole("gridcell", { name: "Evolution" }).dragTo(darwin);
  assert.equal(await bookValue(page, "Evolution", "author"), "Darwin");
  await page.keyboard.press("Control+z");
  assert.equal(await bookValue(page, "Evolution", "author"), null);
});

for (const how of ["mouse", "keyboard"] as const) {
  test(`after an edit, typing goes on in the field the user moved to by ${how}, in the form and the wizard`, async () => {
    const page = await librarianPage();
    await page.getByRole("tab", { name: "Holdings" }).click();
    const twoFields = async (scope: Locator) => {
      const title = scope.getByRole("textbox", { name: "Title" });
      const isbn = scope.getByRole("textbox", { name: "ISBN" });
      await isbn.fill("");
      await title.click();
      await title.selectText();
      await page.keyboard.type("Sanditon");
      await (how === "mouse" ? isbn.click() : page.keyboard.press("Tab"));
      await page.keyboard.type("9780140431025");
      await page.keyboard.press("Enter");
      return [await title.inputValue(), await isbn.inputValue()];
    };
    await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
    await page.getByRole("menuitem", { name: "New Book", exact: true }).click();
    assert.deepEqual(await twoFields(page.getByRole("dialog", { name: "New Book" })), ["Sanditon", "9780140431025"]);
    await page.keyboard.press("Escape");

    await page.getByRole("treeitem", { name: "E", exact: true }).click();
    await page.getByRole("gridcell", { name: /^Emma by/ }).click();
    const form = page.locator("vn-form");
    assert.deepEqual(await twoFields(form), ["Sanditon", "9780140431025"]);
    // A page's tab clicked straight after an edit is shown, and the edit is kept.
    await form.getByRole("textbox", { name: "Title" }).click();
    await page.keyboard.type("!");
    await form.getByRole("tab", { name: "Details" }).click();
    assert.equal(await form.getByRole("tab", { name: "Details" }).getAttribute("aria-selected"), "true");
    await form.getByRole("tab", { name: "Book" }).click();
    assert.match(await form.getByRole("textbox", { name: "Title" }).inputValue(), /!/);
  });
}
