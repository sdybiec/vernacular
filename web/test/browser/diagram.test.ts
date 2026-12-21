// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian's diagram in Chromium: opened from the Diagram menu as a tab, laid out in elkjs's worker, its nodes
// selected with the mouse and the keyboard, and moved by dragging, which is kept in local storage.
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

const TAB = "Writers and books (City Library)";
const KEY = "vernacular.diagram:mem:/City.library";

async function openDiagram(page: Page) {
  await page.getByRole("menuitem", { name: "Diagram" }).click().catch(() => page.getByRole("button", { name: "Diagram" }).click());
  await page.getByRole("menuitem", { name: "Open Diagram…" }).click();
  const diagram = page.getByRole("listbox", { name: TAB });
  await diagram.getByRole("option").first().waitFor();
  return diagram;
}

/** Where a node is drawn, from its transform. */
async function placeOf(page: Page, name: string): Promise<{ x: number; y: number }> {
  const transform = await page.getByRole("option", { name, exact: true }).getAttribute("transform");
  const [, x, y] = /translate\(([-\d.]+) ([-\d.]+)\)/.exec(transform ?? "")!;
  return { x: Number(x), y: Number(y) };
}

test("Diagram > Open Diagram opens the root's diagram in a tab beside the table and form", async () => {
  const page = await librarianPage();
  const tabs = page.getByRole("tablist", { name: "Views" });
  assert.equal(await tabs.isVisible(), false, "the tabs show only once a diagram is open");
  const diagram = await openDiagram(page);
  assert.deepEqual(await tabs.getByRole("tab").allTextContents(), ["Table and form", TAB]);
  assert.equal(await tabs.getByRole("tab", { name: TAB }).getAttribute("aria-selected"), "true");
  assert.equal(await page.getByRole("tabpanel", { name: "Table and form" }).isVisible(), false);
  const labels = (await diagram.getByRole("option").evaluateAll((all) => all.map((o) => o.getAttribute("aria-label")))).sort();
  assert.deepEqual(labels, ["Austen", "Author: Emma by Austen to Austen", "Author: Persuasion by Austen to Austen", "Darwin",
    "Emma by Austen", "Evolution", "Persuasion by Austen"], "the nodes, and the lines between them");
  // Edges are told with the nodes they leave.
  assert.equal(await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).getAttribute("aria-description"), "Author: Austen");
  // Every node has its own place.
  const places = await Promise.all(["Austen", "Darwin", "Emma by Austen"].map((name) => placeOf(page, name)));
  assert.equal(new Set(places.map((p) => `${p.x},${p.y}`)).size, 3);
  // Opening it again shows the same tab.
  await page.getByRole("tab", { name: "Table and form" }).click();
  await openDiagram(page);
  assert.equal(await tabs.getByRole("tab").count(), 2);
});

test("choosing a node selects its object everywhere, and arrows move through the nodes", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).click();
  assert.equal(await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).getAttribute("aria-selected"), "true");
  assert.equal(await page.getByRole("treeitem", { name: "Emma by Austen" }).getAttribute("aria-selected"), "true");
  const focusedLabel = () => page.evaluate(() => {
    const app = document.querySelector("vn-app")!;
    let active: Element | null = app.shadowRoot!.activeElement;
    while (active?.shadowRoot?.activeElement) {
      active = active.shadowRoot.activeElement;
    }
    return active?.getAttribute("aria-label") ?? null;
  });
  const before = await focusedLabel();
  assert.equal(before, "Emma by Austen");
  await page.keyboard.press("Home");
  const first = await focusedLabel();
  assert.notEqual(first, before);
  assert.equal(await diagram.getByRole("option", { name: first!, exact: true }).getAttribute("aria-selected"), "true");
  // Choosing in the navigator selects in the diagram.
  await page.getByRole("tab", { name: "Table and form" }).click();
  await page.getByRole("tab", { name: "People" }).click();
  await page.getByRole("treeitem", { name: "Darwin" }).click();
  await page.getByRole("tab", { name: TAB }).click();
  assert.equal(await diagram.getByRole("option", { name: "Darwin", exact: true }).getAttribute("aria-selected"), "true");
});

test("a node dragged stays where it was put, across closing and opening, until Arrange All", async () => {
  const page = await librarianPage();
  await page.evaluate((key) => localStorage.removeItem(key), KEY);
  await openDiagram(page);
  const from = await placeOf(page, "Darwin");
  const box = (await page.getByRole("option", { name: "Darwin", exact: true }).boundingBox())!;
  await page.mouse.move(box.x + 10, box.y + 10);
  await page.mouse.down();
  await page.mouse.move(box.x + 60, box.y + 40, { steps: 5 });
  await page.mouse.move(box.x + 130, box.y + 90, { steps: 5 });
  await page.mouse.up();
  const to = await placeOf(page, "Darwin");
  assert.deepEqual(to, { x: from.x + 120, y: from.y + 80 });
  const stored = await page.evaluate((key) => localStorage.getItem(key), KEY);
  assert.ok(stored !== null && Object.values(JSON.parse(stored)).some((p) => JSON.stringify(p) === JSON.stringify([to.x, to.y])));
  // Closing the tab keeps the place; opening it again shows the node there.
  await page.getByRole("button", { name: `Close ${TAB}` }).click();
  assert.equal(await page.getByRole("tablist", { name: "Views" }).isVisible(), false);
  assert.equal(await page.getByRole("tabpanel", { name: "Table and form" }).isVisible(), true);
  await openDiagram(page);
  assert.deepEqual(await placeOf(page, "Darwin"), to);
  // Arrange All forgets it.
  await page.getByRole("toolbar", { name: "Diagram" }).getByRole("button", { name: "Arrange All" }).click();
  await page.waitForFunction((key) => localStorage.getItem(key) === null, KEY);
  for (let tries = 0; tries < 50 && JSON.stringify(await placeOf(page, "Darwin")) !== JSON.stringify(from); tries++) {
    await page.waitForTimeout(100);
  }
  assert.deepEqual(await placeOf(page, "Darwin"), from, "laid out again, as before it was moved");
});

test("a change to the model is drawn at once, and so is undoing it", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  const retitle = (title: string | null) => page.evaluate((to) => {
    type Obj = { eGet(f: string): unknown; eClass(): { getEStructuralFeature(f: string): unknown } };
    const app = (window as unknown as { app: { model: { root: Obj; set(o: Obj, f: unknown, v: unknown): void; undo(): void } } }).app;
    const book = [...(app.model.root.eGet("books") as Iterable<Obj>)].find((each) => each.eGet("title") === "Emma")!;
    if (to === null) {
      app.model.undo();
    } else {
      app.model.set(book, book.eClass().getEStructuralFeature("title"), to);
    }
  }, title);
  await retitle("Emma, again");
  await diagram.getByRole("option", { name: "Emma, again by Austen", exact: true }).waitFor();
  assert.equal(await page.getByRole("tab", { name: "Writers and books (City Library)" }).count(), 1);
  await retitle(null);
  await diagram.getByRole("option", { name: "Emma by Austen", exact: true }).waitFor();
});

test("zoom changes the drawing's size, and the tab closes from the keyboard", async () => {
  const page = await librarianPage();
  const diagram = await openDiagram(page);
  const width = Number(await diagram.getAttribute("width"));
  const toolbar = page.getByRole("toolbar", { name: "Diagram" });
  await toolbar.getByRole("button", { name: "Zoom in" }).click();
  assert.ok(Number(await diagram.getAttribute("width")) > width);
  assert.equal(await toolbar.getByText("125%").count(), 1);
  await toolbar.getByRole("button", { name: "Actual size" }).click();
  assert.equal(Number(await diagram.getAttribute("width")), width);
  const tab = page.getByRole("tab", { name: TAB });
  await tab.focus();
  await page.keyboard.press("Delete");
  assert.equal(await tab.count(), 0);
});
