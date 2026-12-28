// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Editing Librarian's diagram in Chromium: the palette creates a writer through the wizard where the canvas was
// clicked, and connects a book to its author; a selected line's end is dragged to another writer, removed with Delete
// and moved from its menu; a writer is renamed in place; each change undoes with Ctrl+Z.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

const TAB = "Writers and books (City Library)";

async function openDiagram(page: Page) {
  await page.getByRole("menuitem", { name: "Diagram" }).click();
  await page.getByRole("menuitem", { name: "Open Diagram…" }).click();
  const diagram = page.getByRole("listbox", { name: TAB });
  await diagram.getByRole("option").first().waitFor();
  return diagram;
}

/** The middle of an element, in page coordinates. */
async function middle(page: Page, name: string): Promise<{ x: number; y: number }> {
  const box = (await page.getByRole("option", { name, exact: true }).boundingBox())!;
  return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

const status = (page: Page) => page.locator("vn-diagram").getByRole("status");

test("the palette offers Select, the classes the diagram can make, and the references it can connect", async () => {
  const page = await librarianPage();
  await openDiagram(page);
  const palette = page.getByRole("toolbar", { name: "Palette" });
  assert.deepEqual(await palette.getByRole("button").allTextContents(), ["Select", "Writer", "Book", "Author"]);
  assert.equal(await palette.getByRole("button", { name: "Select" }).getAttribute("aria-pressed"), "true");
  assert.equal(await palette.getByRole("group", { name: "Lines" }).getByRole("button").getAttribute("title"),
    "Connects a Book to its author");
  // Arrow keys move between the tools.
  await palette.getByRole("button", { name: "Select" }).focus();
  await page.keyboard.press("ArrowDown");
  assert.equal(await palette.getByRole("button", { name: "Writer" }).evaluate((b) => b.matches(":focus")), true);
});

test("the Author tool connects a book to a writer, and Ctrl+Z disconnects it", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await page.getByRole("toolbar", { name: "Palette" }).getByRole("button", { name: "Author" }).click();
  assert.match(await status(page).textContent() ?? "", /Choose the Book the line starts at/);
  await diagram.getByRole("option", { name: "Evolution", exact: true }).click();
  assert.match(await status(page).textContent() ?? "", /Choose the Writer to connect Evolution to/);
  // A book can't be the end of an author line: the tool waits for a writer.
  await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).click();
  assert.match(await status(page).textContent() ?? "", /can't end at Emma by Austen/);
  await diagram.getByRole("option", { name: "Darwin", exact: true }).click();
  await diagram.getByRole("option", { name: "Evolution by Darwin", exact: true }).waitFor();
  await diagram.getByRole("option", { name: "Author: Evolution by Darwin to Darwin" }).waitFor();
  assert.equal(await page.getByRole("toolbar", { name: "Palette" }).getByRole("button", { name: "Select" })
    .getAttribute("aria-pressed"), "true", "back to Select once the line is drawn");
  await page.keyboard.press("Control+z");
  await diagram.getByRole("option", { name: "Evolution", exact: true }).waitFor();
});

test("Escape drops a line half drawn", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await page.getByRole("toolbar", { name: "Palette" }).getByRole("button", { name: "Author" }).click();
  await diagram.getByRole("option", { name: "Evolution", exact: true }).click();
  await page.keyboard.press("Escape");
  assert.equal(await status(page).textContent(), "");
  await diagram.getByRole("option", { name: "Darwin", exact: true }).click();
  assert.equal(await diagram.getByRole("option", { name: "Darwin", exact: true }).getAttribute("aria-selected"), "true");
  assert.equal(await diagram.getByRole("option", { name: "Evolution", exact: true }).count(), 1, "nothing connected");
});

test("dragging a selected line's end to another writer moves it, and Ctrl+Z moves it back", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  const line = diagram.getByRole("option", { name: "Author: Emma by Austen to Austen" });
  await line.locator(".hit").click({ force: true });
  assert.equal(await line.getAttribute("aria-selected"), "true");
  const handle = diagram.locator('.handle[data-end="target"]');
  const from = (await handle.boundingBox())!;
  const to = await middle(page, "Darwin");
  await page.mouse.move(from.x + from.width / 2, from.y + from.height / 2);
  await page.mouse.down();
  await page.mouse.move((from.x + to.x) / 2, (from.y + to.y) / 2, { steps: 5 });
  await page.mouse.move(to.x, to.y, { steps: 5 });
  await page.mouse.up();
  await diagram.getByRole("option", { name: "Emma by Darwin", exact: true }).waitFor();
  assert.equal(await page.evaluate(() => (window as unknown as { app: { model: { undoLabel: string } } }).app.model.undoLabel),
    "Undo Set");
  await page.keyboard.press("Control+z");
  await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).waitFor();
});

test("Move Start… in a line's menu moves the line to another book, as one undoable Reconnect", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await diagram.getByRole("option", { name: "Author: Emma by Austen to Austen" }).locator(".hit").click({ button: "right", force: true });
  await page.getByRole("menuitem", { name: "Move Start…" }).click();
  assert.match(await status(page).textContent() ?? "", /Choose the Book the line's start moves to/);
  await diagram.getByRole("option", { name: "Evolution", exact: true }).click();
  await diagram.getByRole("option", { name: "Evolution by Austen", exact: true }).waitFor();
  await diagram.getByRole("option", { name: "Emma", exact: true }).waitFor();
  assert.equal(await page.evaluate(() => (window as unknown as { app: { model: { undoLabel: string } } }).app.model.undoLabel),
    "Undo Reconnect");
  await page.keyboard.press("Control+z");
  await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).waitFor();
  await diagram.getByRole("option", { name: "Evolution", exact: true }).waitFor();
});

test("Delete on a selected line removes the reference, and the line goes", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  const line = diagram.getByRole("option", { name: "Author: Persuasion by Austen to Austen" });
  await line.locator(".hit").click({ force: true });
  await page.keyboard.press("Delete");
  await diagram.getByRole("option", { name: "Persuasion", exact: true }).waitFor();
  assert.equal(await line.count(), 0);
  assert.equal(await page.evaluate(() => (window as unknown as { app: { model: { undoLabel: string } } }).app.model.undoLabel),
    "Undo Remove Line");
  await page.keyboard.press("Control+z");
  await diagram.getByRole("option", { name: "Persuasion by Austen", exact: true }).waitFor();
});

test("F2 renames a writer in place; Escape leaves the name, Enter keeps it, and a double-click edits too", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await diagram.getByRole("option", { name: "Darwin", exact: true }).click();
  await page.keyboard.press("F2");
  const input = page.getByRole("textbox", { name: "Rename Darwin" });
  assert.equal(await input.inputValue(), "Darwin");
  await input.fill("Charles");
  await page.keyboard.press("Escape");
  assert.equal(await input.count(), 0);
  assert.equal(await diagram.getByRole("option", { name: "Darwin", exact: true }).count(), 1);
  await page.keyboard.press("F2");
  await input.fill("Charles Darwin");
  await page.keyboard.press("Enter");
  await diagram.getByRole("option", { name: "Charles Darwin", exact: true }).waitFor();
  // The book's label follows its author's name.
  await diagram.getByRole("option", { name: "Author: Evolution to Charles Darwin" }).count();
  await page.keyboard.press("Control+z");
  await diagram.getByRole("option", { name: "Darwin", exact: true }).waitFor();
  await diagram.getByRole("option", { name: "Austen", exact: true }).dblclick();
  await page.getByRole("textbox", { name: "Rename Austen" }).waitFor();
});

test("the Writer tool makes a writer through the wizard, put where the canvas was clicked", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await page.getByRole("toolbar", { name: "Palette" }).getByRole("button", { name: "Writer" }).click();
  assert.match(await status(page).textContent() ?? "", /Click where the new Writer goes/);
  const box = (await diagram.boundingBox())!;
  await page.mouse.click(box.x + box.width - 60, box.y + box.height - 30);
  const wizard = page.getByRole("dialog", { name: "New Writer" });
  await wizard.getByRole("textbox", { name: "Name" }).fill("Woolf");
  await wizard.getByRole("button", { name: "Finish" }).click();
  const woolf = diagram.getByRole("option", { name: "Woolf", exact: true });
  await woolf.waitFor();
  assert.equal(await woolf.getAttribute("aria-selected"), "true");
  const placed = (await woolf.boundingBox())!;
  assert.ok(Math.abs(placed.x - (box.x + box.width - 60)) < 2 && Math.abs(placed.y - (box.y + box.height - 30)) < 2,
    `put at the click, not laid out: ${JSON.stringify(placed)}`);
  await page.keyboard.press("Control+z");
  await woolf.waitFor({ state: "detached" });
});

test("a node's menu has New, the actions, Rename and Delete; Delete deletes as the navigator does", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).click({ button: "right" });
  const items = await page.getByRole("menu", { name: "Diagram actions" }).getByRole("menuitem").allTextContents();
  assert.ok(items.includes("Rename") && items.includes("Delete") && items.includes("Arrange All"), items.join(", "));
  await page.keyboard.press("Escape");
  await diagram.getByRole("option", { name: "Evolution", exact: true }).click({ button: "right" });
  await page.getByRole("menuitem", { name: "Delete" }).click();
  await diagram.getByRole("option", { name: "Evolution", exact: true }).waitFor({ state: "detached" });
  await page.keyboard.press("Control+z");
  await diagram.getByRole("option", { name: "Evolution", exact: true }).waitFor();
});
