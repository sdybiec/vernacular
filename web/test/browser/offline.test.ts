// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Working offline in vn-app (docs/customization.md, Stage 27): the File menu's offline actions, the overlays and the
// conflict dialog, on the stand-in server the harness gives (stand-in-server.ts).
import assert from "node:assert/strict";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { closeBrowser, librarianPage } from "./page.ts";

after(closeBrowser);

const harness = (page: Page) => ({
  bookValue: (title: string, feature: string) => page.evaluate(([t, f]) =>
    (window as unknown as { harness: { bookValue(t: string, f: string): unknown } }).harness.bookValue(t, f), [title, feature]),
  serverChanges: (title?: string, theirs?: string) => page.evaluate(([t, h]) =>
    (window as unknown as { harness: { serverChanges(t?: string, h?: string): void } }).harness.serverChanges(t ?? undefined, h ?? undefined),
  [title ?? null, theirs ?? null] as const),
  serverCommits: () => page.evaluate(() =>
    (window as unknown as { harness: { serverCommits(): string[] } }).harness.serverCommits()),
});

async function file(page: Page, item: string | RegExp): Promise<void> {
  await page.getByRole("menuitem", { name: "File" }).click();
  await page.getByRole("menuitem", { name: item }).click();
}

async function retitleEmma(page: Page, title: string): Promise<void> {
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("gridcell", { name: "Emma by Austen" }).click();
  const field = page.getByRole("textbox", { name: "Title" });
  await field.fill(title);
  await field.press("Tab");
}

const status = (page: Page) => page.locator("vn-app >> [role=status].line").textContent();

test("a file offers no offline actions", async () => {
  const page = await librarianPage();
  await page.getByRole("menuitem", { name: "File" }).click();
  for (const name of ["Checkout…", "Share", "Commit…", "Update", "Sync…", "Resolve Conflicts…"]) {
    assert.equal(await page.getByRole("menuitem", { name, exact: true }).count(), 0, name);
  }
});

test("File offers the offline actions with Bindery's icons, and Commit sends a message", async () => {
  const page = await librarianPage({ offline: true });
  await page.getByRole("menuitem", { name: "File" }).click();
  for (const name of ["Checkout…", "Commit…", "Update", "Sync…", "Resolve Conflicts…"]) {
    assert.ok(await page.getByRole("menuitem", { name, exact: true }).isVisible(), name);
  }
  assert.equal(await page.getByRole("menuitem", { name: "Resolve Conflicts…" }).getAttribute("aria-disabled"), "true");
  assert.equal(await page.getByRole("menuitem", { name: "Share" }).getAttribute("aria-disabled"), "true", "already shared");
  assert.match(await page.getByRole("menuitem", { name: "Commit…" }).locator("img").getAttribute("src") ?? "", /\/icons\/commit\.svg$/);
  await page.keyboard.press("Escape");

  await retitleEmma(page, "Emma, a novel");
  // The changed book carries the changed overlay in the table.
  const changed = page.getByRole("gridcell", { name: "Emma, a novel by Austen" }).locator("img.decoration.topLeft");
  assert.match(await changed.getAttribute("src") ?? "", /ovr_changed\.svg$/);
  await file(page, "Commit…");
  const dialog = page.getByRole("dialog", { name: "Commit" });
  await dialog.getByRole("textbox", { name: "Message" }).fill("A longer title");
  await dialog.getByRole("button", { name: "Commit" }).click();
  assert.deepEqual(await harness(page).serverCommits(), ["A longer title"]);
  assert.match(await status(page) ?? "", /^Committed City/);
  assert.equal(await page.getByRole("gridcell", { name: "Emma, a novel by Austen" }).locator("img.decoration").count(), 0);
});

test("a newer version on the server shows in the title and status line until Update brings it in", async () => {
  const page = await librarianPage({ offline: true });
  await harness(page).serverChanges("Emma", "Emma (Penguin)");
  await page.getByText("City (out of date)").waitFor();
  assert.match(await status(page) ?? "", /A newer version of City is on the server/);
  assert.equal(await harness(page).bookValue("Emma", "title"), "Emma", "nothing changes by itself");
  await file(page, "Update");
  assert.equal(await harness(page).bookValue("Emma (Penguin)", "title"), "Emma (Penguin)");
  assert.match(await status(page) ?? "", /^Updated City/);
  assert.equal(await page.getByText("City (out of date)").count(), 0);
});

test("an Update that conflicts opens the conflict dialog, mine and theirs side by side, and keeps what's chosen", async () => {
  const page = await librarianPage({ offline: true });
  await retitleEmma(page, "Ana's Emma");
  await harness(page).serverChanges("Emma", "Bob's Emma");
  await file(page, "Update");
  const dialog = page.getByRole("dialog", { name: "Conflicts" });
  await dialog.waitFor();
  const rows = await dialog.getByRole("row").allTextContents();
  assert.ok(rows.some((row) => row.includes("Title") && row.includes("Ana's Emma") && row.includes("Bob's Emma")), rows.join(" | "));
  const keep = dialog.getByRole("combobox", { name: /^Keep for / });
  assert.equal(await keep.inputValue(), "KEEP_MINE");
  // Cancel leaves the conflict for later; the book shows it.
  await dialog.getByRole("button", { name: "Cancel" }).click();
  assert.match(await status(page) ?? "", /left for later/);
  const conflict = page.getByRole("gridcell", { name: "Ana's Emma by Austen" }).locator("img.decoration.topRight");
  assert.match(await conflict.getAttribute("src") ?? "", /ovr_conflict\.svg$/);

  await file(page, "Resolve Conflicts…");
  await dialog.getByRole("button", { name: "Keep All Theirs" }).click();
  assert.equal(await keep.inputValue(), "KEEP_THEIRS");
  await dialog.getByRole("button", { name: "Resolve" }).click();
  assert.equal(await harness(page).bookValue("Bob's Emma", "title"), "Bob's Emma");
  assert.match(await status(page) ?? "", /^Resolved the conflicts in City/);
  await page.getByRole("menuitem", { name: "File" }).click();
  assert.equal(await page.getByRole("menuitem", { name: "Resolve Conflicts…" }).getAttribute("aria-disabled"), "true");
});

test("Sync asks for a message, and Checkout asks for the model's address", async () => {
  const page = await librarianPage({ offline: true });
  await retitleEmma(page, "Emma, again");
  await file(page, "Sync…");
  const sync = page.getByRole("dialog", { name: "Sync" });
  await sync.getByRole("textbox", { name: "Message" }).fill("Synced title");
  await sync.getByRole("button", { name: "Sync" }).click();
  assert.deepEqual(await harness(page).serverCommits(), ["Synced title"]);
  assert.match(await status(page) ?? "", /^Synced City/);

  await file(page, "Checkout…");
  const checkout = page.getByRole("dialog", { name: "Checkout" });
  await checkout.getByRole("textbox", { name: "The model's address on the server" }).fill("server:/City.library");
  await checkout.getByRole("button", { name: "Checkout" }).click();
  assert.match(await status(page) ?? "", /^Checked out City/);
  assert.equal(await harness(page).bookValue("Emma, again", "title"), "Emma, again");
});
