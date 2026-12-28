// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's main tasks without a pointer (docs/customization.md, Stage 39): each test only presses keys, reaches
// what it needs with Tab and the arrow keys, and checks that the focus shows.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

/** What has the focus: its role or tag, its name, and whether its focus shows. */
interface Focus {
  readonly role: string;
  readonly name: string;
  readonly shows: boolean;
}

const focus = (page: Page): Promise<Focus> => page.evaluate(() => {
  let active: Element | null = document.activeElement;
  while (active?.shadowRoot?.activeElement) {
    active = active.shadowRoot.activeElement;
  }
  if (active === null || active === document.body) {
    return { role: "none", name: "", shows: true };
  }
  const root = active.getRootNode() as ShadowRoot;
  const label = active.id === "" ? null : root.querySelector(`label[for="${active.id}"]`);
  const shape = active.querySelector(":scope > .shape, :scope > .hit"); // a diagram's nodes and lines show it on their shape
  const style = getComputedStyle(active);
  return {
    role: active.getAttribute("role") ?? active.localName,
    name: (active.getAttribute("aria-label") ?? label?.textContent ?? active.textContent ?? "").replace(/^[▸▾]/, "").trim(),
    shows: active.matches(":focus-visible")
      && (style.outlineStyle !== "none" || shape !== null || active.getAttribute("role") === "menuitem"),
  };
});

/** Presses a key, `times` over, and checks that whatever has the focus then shows it. */
async function press(page: Page, key: string, times = 1): Promise<void> {
  for (let i = 0; i < times; i++) {
    await page.keyboard.press(key);
  }
  const now = await focus(page);
  assert.ok(now.shows, `after ${key}, the focus on the ${now.role} "${now.name}" doesn't show`);
}

/** Presses a key until something with the role and name has the focus. */
async function reach(page: Page, key: string, role: string, name: string | RegExp): Promise<void> {
  const seen: string[] = [];
  for (let i = 0; i < 60; i++) {
    const now = await focus(page);
    if (now.role === role && (typeof name === "string" ? now.name === name : name.test(now.name))) {
      assert.ok(now.shows, `the focus on ${now.name} doesn't show`);
      return;
    }
    seen.push(`${now.role} "${now.name}"`);
    await page.keyboard.press(key);
  }
  assert.fail(`${key} doesn't reach the ${role} ${name}, only ${[...new Set(seen)].join(", ")}`);
}

/** Runs a command from the menu bar. */
async function menu(page: Page, title: string, item: string | RegExp): Promise<void> {
  await reach(page, "Tab", "menuitem", /^(File|Edit|View|Diagram)$/);
  await reach(page, "ArrowRight", "menuitem", title);
  await press(page, "Enter");
  await reach(page, "ArrowDown", "menuitem", item);
  await page.keyboard.press("Enter");
}

/** Goes to a tab of the navigator, then to a row of its tree. */
async function row(page: Page, tab: string, name: string | RegExp): Promise<void> {
  await reach(page, "Tab", "tab", /^(People|Holdings)$/);
  await page.keyboard.press("Home");
  await reach(page, "ArrowRight", "tab", tab);
  await page.keyboard.press("Enter");
  await reach(page, "Tab", "treeitem", /./);
  await press(page, "Home");
  await reach(page, "ArrowDown", "treeitem", name);
}

const bookValue = (page: Page, title: string, feature: string) => page.evaluate(([t, f]) =>
  (window as unknown as { harness: { bookValue(t: string, f: string): unknown } }).harness.bookValue(t, f), [title, feature]);
const status = (page: Page) => page.locator("vn-app >> [role=status].line").first().textContent();

/** Types over what the field with the focus holds. */
async function type(page: Page, text: string): Promise<void> {
  await page.keyboard.press("Control+a");
  await page.keyboard.type(text);
}

test("a book is made in the wizard, which gives the focus back", async () => {
  const page = await librarianPage();
  await row(page, "Holdings", "E");
  await press(page, "Shift+F10");
  await reach(page, "ArrowDown", "menuitem", "New Book");
  await page.keyboard.press("Enter");
  await page.getByRole("dialog", { name: "New Book" }).waitFor();
  await reach(page, "Tab", "input", "Title");
  await type(page, "Middlemarch");
  await reach(page, "Tab", "button", "Next");
  await page.keyboard.press("Enter");
  await reach(page, "Tab", "select", "Author");
  await page.keyboard.type("Aus");
  await reach(page, "Tab", "button", "Finish");
  await page.keyboard.press("Enter");
  await page.getByRole("dialog").waitFor({ state: "detached" });
  assert.equal(await bookValue(page, "Middlemarch", "author"), "Austen");
  assert.equal((await focus(page)).role, "treeitem", "the focus is back in the navigator");
});

test("a book is edited in the table and in its form, and undone", async () => {
  const page = await librarianPage();
  await row(page, "Holdings", "E");
  await page.keyboard.press("Enter");
  await reach(page, "Tab", "gridcell", /^E/);
  await reach(page, "ArrowDown", "gridcell", /^Evolution/);
  await press(page, " ");
  await reach(page, "ArrowRight", "gridcell", "0");
  await press(page, "Enter");
  await type(page, "208");
  await page.keyboard.press("Enter");
  assert.equal(await bookValue(page, "Evolution", "pages"), "208");
  await reach(page, "Tab", "input", "Title");
  await type(page, "On Evolution");
  await press(page, "Tab");
  assert.equal(await bookValue(page, "On Evolution", "pages"), "208");
  await menu(page, "Edit", /^Undo/);
  await menu(page, "Edit", /^Undo/);
  assert.equal(await bookValue(page, "Evolution", "pages"), "0");
});

test("Move To… does what dragging does: onto, before and after a row, and Escape cancels", async () => {
  const page = await librarianPage();
  // Librarian's drop policy: a book moved onto a writer becomes theirs.
  await row(page, "Holdings", "E");
  await press(page, "ArrowRight");
  await reach(page, "ArrowDown", "treeitem", /^Evolution/);
  await press(page, "Enter");
  await menu(page, "Edit", "Move To…");
  assert.match(await status(page) ?? "", /^Choose where to put Evolution: press Enter on a row, or click it\. Escape cancels\.$/);
  await page.keyboard.press("Shift+Tab");
  await press(page, "Home");
  await page.keyboard.press("Enter");
  await reach(page, "Tab", "treeitem", /./);
  await reach(page, "ArrowDown", "treeitem", "Darwin");
  await press(page, "Enter");
  await reach(page, "ArrowDown", "menuitem", /^Move Here$|^Link Here$/);
  await page.keyboard.press("Enter");
  assert.equal(await bookValue(page, "Evolution", "author"), "Darwin");

  // A writer moves after another, and stays the same object: their books still name them.
  await row(page, "People", "Austen");
  await press(page, "Shift+F10");
  await reach(page, "ArrowDown", "menuitem", "Move To…");
  await page.keyboard.press("Enter");
  await reach(page, "ArrowDown", "treeitem", "Darwin");
  await press(page, "Enter");
  await reach(page, "ArrowDown", "menuitem", "Move After Darwin");
  await page.keyboard.press("Enter");
  assert.deepEqual(await page.getByRole("treeitem").allTextContents(), ["Darwin", "Austen"]);
  assert.equal(await bookValue(page, "Emma", "author"), "Austen");
  assert.equal((await focus(page)).name, "Austen");

  await press(page, "Shift+F10");
  await reach(page, "ArrowDown", "menuitem", "Move To…");
  await page.keyboard.press("Enter");
  await press(page, "Escape");
  assert.equal(await status(page), "");
  await press(page, "Enter");
  assert.equal(await page.getByRole("menu").count(), 0, "Enter chooses the row as always");
});

test("a book is deleted, and a refused deletion's dialog closes", async () => {
  const page = await librarianPage();
  await row(page, "Holdings", "E");
  await press(page, "ArrowRight");
  await reach(page, "ArrowDown", "treeitem", /^Evolution/);
  await page.keyboard.press("Delete");
  assert.equal(await bookValue(page, "Evolution", "pages"), null);
  await row(page, "People", "Austen");
  await press(page, "Delete");
  assert.deepEqual(await focus(page), { role: "button", name: "OK", shows: true });
  await press(page, "Enter");
  assert.equal((await focus(page)).name, "Austen");
});

test("a conflict is resolved, choosing theirs for the book", async () => {
  const page = await librarianPage({ offline: true });
  await row(page, "Holdings", "E");
  await press(page, "ArrowRight");
  await reach(page, "ArrowDown", "treeitem", /^Emma/);
  await press(page, "Enter");
  await reach(page, "Tab", "input", "Title");
  await type(page, "Ana's Emma");
  await press(page, "Tab");
  await page.evaluate(() =>
    (window as unknown as { harness: { serverChanges(t: string, h: string): void } }).harness.serverChanges("Emma", "Bob's Emma"));
  await menu(page, "File", "Update");
  await page.getByRole("dialog", { name: "Conflicts" }).waitFor();
  await reach(page, "Tab", "select", /^Keep for/);
  await page.keyboard.type("The");
  await reach(page, "Tab", "button", "Resolve");
  await page.keyboard.press("Enter");
  await page.getByRole("dialog").waitFor({ state: "detached" });
  assert.notEqual(await bookValue(page, "Bob's Emma", "title"), null);
});

test("a line is drawn in the diagram, and a node is put elsewhere", async () => {
  const page = await librarianPage();
  await menu(page, "Diagram", "Open Diagram…");
  await page.getByRole("option").first().waitFor();
  await reach(page, "Tab", "button", "Select");
  await reach(page, "ArrowDown", "button", "Author");
  await page.keyboard.press("Enter");
  const said = page.locator("vn-diagram").getByRole("status");
  assert.match(await said.textContent() ?? "", /^Choose the Book the line starts at/);
  await reach(page, "Tab", "option", /./);
  await press(page, "Home");
  await reach(page, "ArrowDown", "option", "Evolution");
  await press(page, "Enter");
  await press(page, "Home");
  await reach(page, "ArrowDown", "option", "Darwin");
  await page.keyboard.press("Enter");
  assert.equal(await bookValue(page, "Evolution", "author"), "Darwin");

  const node = page.getByRole("option", { name: "Darwin", exact: true });
  await reach(page, "Tab", "option", /./);
  await press(page, "Home");
  await reach(page, "ArrowDown", "option", "Darwin");
  const place = () => node.getAttribute("transform");
  const [, x, y] = (/translate\((\d+) (\d+)\)/.exec(await place() ?? "") ?? []).map(Number);
  const start = async () => {
    await press(page, "Shift+F10");
    await reach(page, "ArrowDown", "menuitem", "Move Node…");
    await page.keyboard.press("Enter");
  };
  await start();
  assert.match(await said.textContent() ?? "", /^Click where Darwin goes, or move it with the arrow keys/);
  await press(page, "ArrowRight", 3);
  await press(page, "Shift+ArrowDown", 2);
  assert.equal(await place(), `translate(${x + 30} ${y + 2})`);
  await press(page, "Escape");
  assert.equal(await place(), `translate(${x} ${y})`, "Escape puts it back");
  await start();
  await press(page, "ArrowDown");
  await press(page, "Enter");
  assert.equal(await place(), `translate(${x} ${y + 10})`);
  await press(page, "ArrowDown");
  assert.notEqual((await focus(page)).name, "Darwin", "the arrows move between the nodes again");
});

test("the first node of an empty diagram is made from the keyboard", async () => {
  const page = await librarianPage();
  await page.evaluate(() => (window as unknown as { harness: { openOther(): Promise<void> } }).harness.openOther());
  await menu(page, "Diagram", "Open Diagram…");
  await page.locator("vn-diagram").waitFor();
  await reach(page, "Tab", "button", "Select");
  await reach(page, "ArrowDown", "button", "Writer");
  await page.keyboard.press("Enter");
  await reach(page, "Tab", "listbox", /Branch Library/);
  await page.keyboard.press("Enter");
  await page.getByRole("dialog", { name: "New Writer" }).waitFor();
  await reach(page, "Tab", "input", "Name");
  await type(page, "Eliot");
  await reach(page, "Tab", "button", "Finish");
  await page.keyboard.press("Enter");
  await page.getByRole("option", { name: "Eliot" }).waitFor();
});
