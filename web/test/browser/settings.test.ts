// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's model file changed while the application is open, in Chromium: every view shows it at once.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { librarianText } from "../fixtures.ts";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

/** Applies the model file with some of its text replaced, as a live preview would; returns the mistakes left out. */
function change(page: Page, ...replacements: [string, string][]): Promise<string[]> {
  let vernacular = librarianText("model/library.vernacular");
  for (const [from, to] of replacements) {
    assert.ok(vernacular.includes(from), from);
    vernacular = vernacular.replace(from, to);
  }
  return page.evaluate((sources) => (window as unknown as { harness: { settings(s: unknown): Promise<string[]> } })
    .harness.settings(sources), { ecore: "", vernacular, properties: librarianText("model/library.properties") });
}

const LABEL = "&lt;bold>{title}&lt;/bold>[ &lt;qualifier>by {author}&lt;/qualifier>]";

test("labels, columns, tabs and the form follow the model file", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  await page.locator("vn-table").getByRole("gridcell", { name: "Emma by Austen" }).click();
  await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  assert.deepEqual(await change(page,
    [LABEL, "{title} ({pages})"],
    ['<columns xsi:type="vernacular:FeatureColumn" feature="isbn"/>', '<columns xsi:type="vernacular:FeatureColumn" feature="title"/>'],
    ['<tabs title="People">', '<tabs title="Writers">'],
    ['<wizard title="Book">', '<wizard title="Size"><features>pages</features></wizard><wizard title="Book">']), []);
  await page.getByRole("treeitem", { name: "Emma (474)" }).waitFor();
  const tabs = page.locator("vn-navigator").getByRole("tab");
  assert.deepEqual(await tabs.allTextContents(), ["Writers", "Holdings"]);
  assert.equal(await tabs.nth(1).getAttribute("aria-selected"), "true");
  assert.deepEqual(await page.locator("vn-table").getByRole("columnheader").allTextContents(),
    ["Book", "Title", "Pages", "Category", "Author"]);
  const pages = page.locator("vn-form").getByRole("tab");
  assert.deepEqual(await pages.allTextContents(), ["Size", "Book", "Details"]);
  assert.equal(await pages.nth(2).getAttribute("aria-selected"), "true", "the page that was showing");
});

test("columns have the widths and alignments the file gives them", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  const headers = page.locator("vn-table").getByRole("columnheader");
  await headers.first().waitFor();
  const look = (index: number) => headers.nth(index).evaluate((th) => {
    const cell = th.closest("table")!.querySelector(`tbody [data-column="${(th as HTMLTableCellElement).cellIndex}"]`)!;
    return [th.getBoundingClientRect().width, getComputedStyle(cell).textAlign];
  });
  assert.equal((await look(2))[1], "right", "numbers, unless the file says otherwise");
  assert.deepEqual(await change(page, ['<columns xsi:type="vernacular:FeatureColumn" feature="isbn"/>', '<columns xsi:type="vernacular:FeatureColumn" feature="isbn" width="222" alignment="center"/>'],
    ['<columns xsi:type="vernacular:FeatureColumn" feature="pages"/>', '<columns xsi:type="vernacular:FeatureColumn" feature="pages" alignment="left"/>']), []);
  await page.waitForFunction(() => document.querySelector("vn-table")!.shadowRoot!.querySelectorAll("th")[1].style.width === "222px");
  assert.deepEqual(await look(1), [222, "center"]);
  assert.equal((await look(2))[1], "left");
});

test("a mistake costs only the setting it is in", async () => {
  const page = await librarianPage();
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  const mistakes = await change(page, [LABEL, "{title"], ['feature="isbn"/>', 'feature="isbm"/>'],
    ['<tabs title="Holdings">', '<tabs title="Books">']);
  assert.equal(mistakes.length, 2, mistakes.join("\n"));
  await page.locator("vn-navigator").getByRole("tab", { name: "Books" }).waitFor();
  assert.deepEqual(await page.locator("vn-table").getByRole("columnheader").allTextContents(),
    ["Book", "Pages", "Category", "Author"]);
});

test("an open diagram follows, and keeps its nodes in place", async () => {
  const page = await librarianPage();
  await page.getByRole("menuitem", { name: "Diagram" }).click().catch(() => page.getByRole("button", { name: "Diagram" }).click());
  await page.getByRole("menuitem", { name: "Open Diagram…" }).click();
  const diagram = page.getByRole("listbox", { name: "Writers and books (City Library)" });
  const austen = diagram.getByRole("option", { name: "Austen", exact: true });
  await austen.waitFor();
  const place = await austen.getAttribute("transform");
  const edge = /<edges source="Book".*?<\/edges>/s.exec(librarianText("model/library.vernacular"))![0];
  await change(page, [edge, ""], [LABEL, "{title}!"]);
  await diagram.getByRole("option", { name: "Emma!", exact: true }).waitFor();
  assert.equal(await diagram.getByRole("option", { name: /^Author: / }).count(), 0);
  assert.equal(await austen.getAttribute("transform"), place);
});

test("the root shows above each tab's lists when the model file says so", async () => {
  const page = await librarianPage();
  const rows = page.locator("vn-navigator").getByRole("treeitem");
  await page.getByRole("tab", { name: "Holdings" }).click();
  const before = await rows.allTextContents();
  assert.deepEqual(await change(page, ['<navigation name="Library"', '<navigation name="Library" showRoot="true"']), []);
  await page.waitForFunction((count) =>
    document.querySelector("vn-app")?.shadowRoot?.querySelector("vn-navigator")?.shadowRoot
      ?.querySelectorAll('[role="treeitem"]').length === count + 1, before.length);
  const root = rows.first();
  assert.equal(await root.getAttribute("aria-level"), "1");
  assert.equal(await root.getAttribute("aria-expanded"), "true", "open at first");
  assert.deepEqual((await rows.allTextContents()).slice(1), before);
  assert.equal(await rows.nth(1).getAttribute("aria-level"), "2");
  await root.click({ button: "right" });
  const items = await page.getByRole("menuitem").allTextContents();
  assert.ok(items.some((each) => /^New .*Book/.test(each)), items.join());
  assert.ok(!items.some((each) => /^New .*Writer/.test(each)), "only what the tab shows");
  await page.keyboard.press("Escape");
  await root.focus();
  await page.keyboard.press("ArrowLeft");
  assert.equal(await rows.count(), 1, "the user can close it");
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("tab", { name: "Holdings" }).click();
  assert.equal(await rows.count(), 1, "and it stays closed");
});

test("an empty group comes with its first object, made from its owner's menu", async () => {
  const page = await librarianPage();
  const rows = page.locator("vn-navigator").getByRole("treeitem");
  const file = librarianText("model/library.vernacular");
  const navigation = /<navigation name="Library".*?<\/navigation>/s.exec(file)![0];
  assert.deepEqual(await change(page, [navigation, '<navigation name="Library" hideEmptyGroups="true"/>']), []);
  const root = rows.first();
  await rows.filter({ hasText: "City Library" }).waitFor();
  await root.focus();
  if (await root.getAttribute("aria-expanded") !== "true") {
    await page.keyboard.press("ArrowRight");
  }
  assert.equal(await rows.filter({ hasText: /^.?Books$/ }).count(), 1);
  await rows.filter({ hasText: /^.?Books$/ }).click();
  await page.keyboard.press("Delete");
  await rows.filter({ hasText: /^.?Books$/ }).waitFor({ state: "detached" });
  await root.click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("textbox", { name: /Title/ }).fill("Persuasion");
  await dialog.getByRole("button", { name: "Finish" }).click();
  await rows.filter({ hasText: /^.?Books$/ }).waitFor();
});

test("a group shows its label's styles and decorations, which follow its owner", async () => {
  const page = await librarianPage();
  assert.deepEqual(await change(page,
    ["      <references>writers</references>", "      <references>writers</references>\n      <references>books</references>"],
    ['<features name="books" order="title">', '<features name="books" order="title">\n      <grouping label="Books &lt;counter>({books#})&lt;/counter>"/>'],
    ['partitionImage="icons/Library-books-partition.svg">',
      'partitionImage="icons/Library-books-partition.svg">\n      <decorators condition="any books: category = Science" image="icons/no-author.svg" corner="bottomRight"/>']), []);
  // The People tab has two references now, so each has its group node.
  const group = page.locator("vn-navigator").getByRole("treeitem", { name: /^Books/ });
  const count = Number(/\((\d+)\)/.exec((await group.locator(".counter").textContent())!)![1]);
  assert.ok(count > 0);
  assert.equal(await group.locator("img.decoration.bottomRight").count(), 0, "no book is filed under Science");
  await group.click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("textbox", { name: /Title/ }).fill("Beowulf");
  await dialog.getByRole("button", { name: "Finish" }).click();
  await group.locator(".counter", { hasText: `(${count + 1})` }).waitFor();
  await group.click();
  await page.keyboard.press("ArrowRight");
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.keyboard.press("ArrowRight");
  await page.getByRole("treeitem", { name: "Emma by Austen" }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "File Under Science" }).click();
  await group.locator("img.decoration.bottomRight").waitFor();
});

test("groups, menu items and tools show their icons, and disabled ones the image made for that or grays", async () => {
  const page = await librarianPage();
  const asked: string[] = [];
  await page.route("http://localhost/pictures/**", (route) => {
    const name = route.request().url().split("/pictures/")[1];
    asked.push(name);
    return ["file.svg", "file-disabled.svg", "books.svg", "some.svg", "author.svg", "plain.svg"].includes(name)
      ? route.fulfill({ contentType: "image/svg+xml", body: '<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16"><rect width="16" height="16"/></svg>' })
      : route.fulfill({ status: 404 });
  });
  const url = (name: string) => `http://localhost/pictures/${name}`;
  assert.deepEqual(await change(page,
    ['image="icons/Library-books.svg" partitionImage="icons/Library-books-partition.svg"',
      `image="${url("books.svg")}" partitionImage="${url("some.svg")}"`],
    ["      <references>writers</references>", "      <references>writers</references>\n      <references>books</references>"],
    ['<actions label="File Under Science"', `<actions label="Lose" values="pages = 0" condition="no title" image="${url("plain.svg")}"/>\n    <actions label="File Under Science"`],
    ['image="icons/file-under-science.svg"', `image="${url("file.svg")}"`],
    ['toolImage="icons/author.svg"', `toolImage="${url("author.svg")}"`]), []);
  const image = (within: ReturnType<Page["locator"]>) => within.locator(".icon img").first();

  // The People tab has two references now, so each has its group node.
  const group = page.getByRole("treeitem", { name: "Books", exact: true });
  assert.equal(await image(group).getAttribute("src"), url("books.svg"));
  await page.getByRole("tab", { name: "Holdings" }).click();
  const partition = page.getByRole("treeitem", { name: "E", exact: true });
  assert.equal(await image(partition).getAttribute("src"), url("some.svg"));
  await partition.click();
  await page.keyboard.press("ArrowRight");
  await page.getByRole("treeitem", { name: "Emma by Austen" }).click({ button: "right" });
  const file = page.getByRole("menuitem", { name: "File Under Science" });
  assert.equal(await image(file).getAttribute("src"), url("file.svg"));
  const lose = page.getByRole("menuitem", { name: "Lose" });
  assert.equal(await lose.getAttribute("aria-disabled"), "true");
  await lose.locator("img.grayed").waitFor();
  assert.equal(await image(lose).getAttribute("src"), url("plain.svg"), "there is no plain-disabled.svg");
  await file.click();

  // Filing it under Science disables the action.
  await page.getByRole("treeitem", { name: "Emma by Austen" }).click({ button: "right" });
  assert.equal(await image(file).getAttribute("src"), url("file-disabled.svg"));
  assert.equal(await file.locator("img.grayed").count(), 0);
  await lose.locator("img.grayed").waitFor();
  assert.equal(asked.filter((name) => name === "plain-disabled.svg").length, 1, "looked for once");
  await page.keyboard.press("Escape");
});
