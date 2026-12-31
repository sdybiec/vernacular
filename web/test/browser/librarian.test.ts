// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The Librarian example as built for the browser, served as static files: it starts with a sample library in the
// browser's private file system, and what the user saves there is what it opens next time.
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { extname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { after, before, test } from "node:test";
import { chromium, type Browser, type BrowserContext, type Page } from "playwright";

const TYPES: Record<string, string> = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".map": "application/json; charset=utf-8",
  ".ecore": "application/xml; charset=utf-8",
  ".vernacular": "application/xml; charset=utf-8",
  ".properties": "text/plain; charset=utf-8",
  ".svg": "image/svg+xml",
};

let dist = "";
let browser: Browser;

before(() => {
  dist = mkdtempSync(join(tmpdir(), "librarian-"));
  execFileSync(process.execPath, [fileURLToPath(new URL("../../examples/librarian/build.mjs", import.meta.url)), dist]);
});

after(async () => {
  await browser?.close();
  rmSync(dist, { recursive: true, force: true });
});

/** A context whose pages are served the built files from a localhost address, a secure context with its own OPFS. */
async function context(locale = "en-US"): Promise<BrowserContext> {
  browser ??= await chromium.launch();
  const context = await browser.newContext({ viewport: { width: 1200, height: 800 }, locale });
  await context.route("http://localhost/**", (route) => {
    const path = new URL(route.request().url()).pathname.replace(/\/$/, "/index.html");
    try {
      route.fulfill({ contentType: TYPES[extname(path)] ?? "application/octet-stream", body: readFileSync(join(dist, path)) });
    } catch {
      route.fulfill({ status: 404, body: "" });
    }
  });
  return context;
}

async function open(context: BrowserContext): Promise<Page> {
  const page = await context.newPage();
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("http://localhost/");
  await page.waitForFunction(() => "librarian" in window || document.body.textContent?.startsWith("Librarian couldn't"));
  assert.deepEqual(errors, []);
  assert.equal(await page.title(), "Librarian");
  return page;
}

test("Librarian is in German for a browser set to German: its model's names, its own texts and Vernacular's", async () => {
  const page = await open(await context("de-AT"));
  const pictures = process.env.PICTURES;
  const look = async (what: string) => {
    if (pictures !== undefined) {
      await page.screenshot({ path: `${pictures}/German ${what}.png` });
    }
  };
  assert.equal(await page.locator("html").getAttribute("lang"), "de");
  await page.getByRole("tab", { name: "Personen" }).waitFor();
  await page.getByRole("tab", { name: "Bestand" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  assert.deepEqual(await page.getByRole("grid", { name: "E", exact: true }).getByRole("columnheader").allTextContents(),
    ["Buch", "ISBN", "Seiten", "Kategorie", "Autor"]);
  await page.getByRole("gridcell", { name: "Emma von Jane Austen" }).click();
  await look("table and form");
  const menu = async (name: string, item: string) => {
    await page.getByRole("menuitem", { name, exact: true }).click();
    await page.getByRole("menuitem", { name: item }).waitFor();
    await look(`${name} menu`);
    await page.keyboard.press("Escape");
  };
  await menu("Datei", "Speichern unter…");
  await menu("Bearbeiten", "Suchen…");
  await page.getByRole("menuitem", { name: "Datei", exact: true }).click();
  await page.getByRole("menuitem", { name: "Importieren…" }).click();
  await look("import");
  await page.keyboard.press("Escape");
  await page.context().close();
});

test("Librarian starts with a sample library, saved in the browser's private file system", async () => {
  const page = await open(await context());
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  assert.deepEqual(await page.getByRole("grid", { name: "E", exact: true }).getByRole("columnheader").allTextContents(),
    ["Book", "ISBN", "Pages", "Category", "Author"]);
  await assert.doesNotReject(page.getByRole("gridcell", { name: "Emma by Jane Austen" }).waitFor());
  // A book without an author is decorated with the desktop example's icon, from the model folder beside the page.
  await page.getByRole("treeitem", { name: "B", exact: true }).click();
  const decoration = page.getByRole("grid", { name: "B", exact: true }).getByRole("gridcell", { name: "Beowulf" }).locator("img.decoration");
  const src = (await decoration.getAttribute("src")) ?? "";
  assert.match(src, /\/model\/icons\/no-author\.svg$/);
  assert.equal(await page.evaluate((url) => fetch(url).then((response) => response.ok), src), true);
  // It counts as fiction until it is filed elsewhere, which the model's own rule about two features reports.
  await page.getByRole("grid", { name: "Problems" })
    .getByRole("gridcell", { name: "Choose who wrote Beowulf, or file it under another category." }).waitFor();
  // So are the icons that the model file designs for its classes and for the books' partitions.
  const loaded = (icon: ReturnType<Page["locator"]>) => icon.evaluate((image: HTMLImageElement) =>
    image.decode().then(() => new URL(image.src).pathname.split("/").at(-1)));
  assert.equal(await loaded(page.getByRole("grid", { name: "B", exact: true }).getByRole("gridcell", { name: "Beowulf" }).locator(".icon img").first()), "Book.svg");
  assert.equal(await loaded(page.getByRole("treeitem", { name: "B", exact: true }).locator(".icon img").first()),
    "Library-books-partition.svg");
});

test("a change saved in Librarian is there when it's opened again", async () => {
  const shared = await context();
  const first = await open(shared);
  await first.getByRole("tab", { name: "Holdings" }).click();
  await first.getByRole("treeitem", { name: "E", exact: true }).click();
  await first.getByRole("gridcell", { name: "Emma by Jane Austen" }).click();
  await first.getByRole("tab", { name: "Details" }).click();
  const pages = first.getByRole("textbox", { name: "Pages" });
  await pages.fill("500");
  await pages.press("Tab");
  await first.getByRole("menuitem", { name: "File" }).click();
  await first.getByRole("menuitem", { name: "Save", exact: true }).click();
  await first.waitForFunction(() =>
    !(window as unknown as { librarian: { model: { isSaveNeeded: boolean } } }).librarian.model.isSaveNeeded);
  await first.close();

  const second = await open(shared);
  await second.getByRole("tab", { name: "Holdings" }).click();
  await second.getByRole("treeitem", { name: "E", exact: true }).click();
  await second.getByRole("gridcell", { name: "Emma by Jane Austen" }).click();
  await second.getByRole("tab", { name: "Details" }).click();
  assert.equal(await second.getByRole("textbox", { name: "Pages" }).inputValue(), "500");
});

test("Librarian's preference is kept between visits, Find searches, and books export and import as CSV", async () => {
  const shared = await context();
  const first = await open(shared);
  await first.getByRole("menuitem", { name: "Edit" }).click();
  await first.getByRole("menuitem", { name: "Preferences…" }).click();
  await first.getByRole("dialog", { name: "Preferences" }).getByRole("checkbox", { name: "Mark books without an author" }).uncheck();
  await first.getByRole("dialog", { name: "Preferences" }).getByRole("button", { name: "Close" }).click();
  await first.close();

  const page = await open(shared);
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "B", exact: true }).click();
  await page.getByRole("grid", { name: "B", exact: true }).getByRole("gridcell", { name: "Beowulf" }).waitFor();
  assert.equal(await page.getByRole("grid", { name: "B", exact: true }).getByRole("gridcell", { name: "Beowulf" }).locator("img.decoration").count(), 0,
    "the preference turned off on the first visit is still off");
  assert.deepEqual(await page.evaluate(() => JSON.parse(localStorage.getItem("librarian") ?? "null")), { flagUnattributed: "false" });

  await page.keyboard.press("Control+f");
  const text = page.getByRole("searchbox", { name: "Find:" });
  await text.fill("austen");
  await text.press("Enter");
  assert.deepEqual(await page.getByRole("grid", { name: "Matches" }).locator("tbody tr td:first-child").allTextContents(),
    ["Jane Austen", "Emma by Jane Austen", "Persuasion by Jane Austen"]);

  await page.evaluate(() => { (window as unknown as { showSaveFilePicker?: unknown }).showSaveFilePicker = undefined; });
  const download = page.waitForEvent("download");
  await page.getByRole("menuitem", { name: "File" }).click();
  await page.getByRole("menuitem", { name: "Export…" }).click();
  const file = await download;
  assert.equal(file.suggestedFilename(), "City.csv");
  const chunks: Buffer[] = [];
  for await (const chunk of await file.createReadStream()) {
    chunks.push(chunk as Buffer);
  }
  assert.equal(Buffer.concat(chunks).toString(), [
    "title,isbn,pages,category,author",
    "Emma,9780141439587,474,Fiction,Jane Austen",
    "Persuasion,9780141439686,,Fiction,Jane Austen",
    "On the Origin of Species,,,Fiction,Charles Darwin",
    "Beowulf,,,Fiction,",
    "",
  ].join("\n"));

  await page.getByRole("menuitem", { name: "File" }).click();
  const chooser = page.waitForEvent("filechooser");
  await page.getByRole("menuitem", { name: "Import…" }).click();
  await (await chooser).setFiles({ name: "more.csv", mimeType: "text/csv",
    buffer: Buffer.from("title,isbn,pages,category,author\n\"Middlemarch, a Study\",,880,Fiction,George Eliot\n") });
  await page.getByRole("status").filter({ hasText: "Imported more.csv" }).waitFor();
  await page.getByRole("tab", { name: "People" }).click();
  assert.ok((await page.getByRole("tree").getByRole("treeitem").allTextContents()).some((each) => each.includes("George Eliot")));
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: /^Undo/ }).locator(".text").textContent(), "Undo Import from more.csv");
});

test("Delete in Librarian refuses a writer with books, and deletes a book as one step that undoes", async () => {
  const page = await open(await context());
  await page.getByRole("tab", { name: "People" }).click();
  const austen = page.getByRole("tree").getByRole("treeitem").filter({ hasText: "Jane Austen" }).first();
  await austen.click({ button: "right" });
  await page.getByRole("menu", { name: "Actions" }).getByRole("menuitem", { name: "Delete" }).click();
  const refusal = page.getByRole("alertdialog", { name: "Cannot Delete" });
  await refusal.waitFor();
  assert.match(await refusal.textContent() ?? "", /cannot be deleted while other objects refer to (it|them):.*the Author of Emma/s);
  await refusal.getByRole("button", { name: "OK" }).click();
  await refusal.waitFor({ state: "detached" });
  assert.ok(await austen.isVisible(), "the writer stays");

  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).click();
  await page.getByRole("treeitem", { name: "E", exact: true }).press("ArrowRight");
  const emma = page.getByRole("tree").getByRole("treeitem").filter({ hasText: "Emma" }).first();
  await emma.click();
  await emma.press("Delete");
  await page.getByRole("tree").getByRole("treeitem").filter({ hasText: "Emma" }).waitFor({ state: "detached" });
  await page.getByRole("menuitem", { name: "Edit" }).click();
  assert.equal(await page.getByRole("menuitem", { name: /^Undo/ }).locator(".text").textContent(), "Undo Delete Emma by Jane Austen");
  await page.getByRole("menuitem", { name: /^Undo/ }).click();
  await page.getByRole("tree").getByRole("treeitem").filter({ hasText: "Emma" }).first().waitFor();
});

test("Librarian's diagram is laid out in elkjs's worker, edited, saved, and opens again as it was left", async () => {
  const shared = await context();
  const first = await open(shared);
  const workers: string[] = [];
  first.on("worker", (worker) => workers.push(worker.url()));
  const openDiagram = async (page: Page) => {
    await page.getByRole("menuitem", { name: "Diagram" }).click();
    await page.getByRole("menuitem", { name: "Open Diagram…" }).click();
    const diagram = page.getByRole("listbox", { name: "Writers and books (City Library)" });
    await diagram.getByRole("option").first().waitFor();
    return diagram;
  };
  const diagram = await openDiagram(first);
  assert.deepEqual(workers, ["http://localhost/elk-worker.js"], "laid out in the worker served beside the page");
  const stroke = (name: string) => diagram.getByRole("option", { name, exact: true }).locator(".shape")
    .evaluate((shape) => getComputedStyle(shape).stroke);
  // A book without an author is drawn in the color its declared style gives it.
  assert.equal(await stroke("Beowulf"), "rgb(180, 35, 24)");
  // The palette's Author line gives Beowulf an author, and the style follows.
  await first.getByRole("toolbar", { name: "Palette" }).getByRole("button", { name: "Author" }).click();
  await diagram.getByRole("option", { name: "Beowulf", exact: true }).click();
  await diagram.getByRole("option", { name: "Jane Austen", exact: true }).click();
  await diagram.getByRole("option", { name: "Beowulf by Jane Austen", exact: true }).waitFor();
  assert.notEqual(await stroke("Beowulf by Jane Austen"), "rgb(180, 35, 24)");
  // A writer dragged to a new place stays there.
  const before = await diagram.getByRole("option", { name: "Charles Darwin", exact: true }).getAttribute("transform");
  const box = (await diagram.getByRole("option", { name: "Charles Darwin", exact: true }).boundingBox())!;
  const center = { x: box.x + box.width / 2, y: box.y + box.height / 2 };
  await first.mouse.move(center.x, center.y);
  await first.mouse.down();
  await first.mouse.move(center.x + 60, center.y + 40, { steps: 5 });
  await first.mouse.up();
  const place = await diagram.getByRole("option", { name: "Charles Darwin", exact: true }).getAttribute("transform");
  assert.notEqual(place, before, "dragged");
  await first.getByRole("menuitem", { name: "File" }).click();
  await first.getByRole("menuitem", { name: "Save", exact: true }).click();
  await first.waitForFunction(() =>
    !(window as unknown as { librarian: { model: { isSaveNeeded: boolean } } }).librarian.model.isSaveNeeded);
  await first.close();

  const second = await open(shared);
  const again = await openDiagram(second);
  await again.getByRole("option", { name: "Beowulf by Jane Austen", exact: true }).waitFor();
  assert.equal(await again.getByRole("option", { name: "Charles Darwin", exact: true }).getAttribute("transform"), place);
});

test("Librarian's library opens as a tree-table, a book is pasted in another tab without its ISBN, and a taken ISBN is said", async () => {
  const shared = await context();
  await shared.grantPermissions(["clipboard-read", "clipboard-write"], { origin: "http://localhost" });
  const page = await open(shared);
  await page.getByRole("menuitem", { name: "View" }).click();
  await page.getByRole("menuitem", { name: "Open Tree-Table of City Library" }).click();
  const tree = page.getByRole("treegrid", { name: "City Library" });
  assert.deepEqual(await tree.getByRole("columnheader").allTextContents(),
    ["Element", "Name", "Title", "ISBN", "Pages", "Category", "Author"]);
  await tree.getByRole("row", { name: /^.?P\b/ }).locator(".twisty").click();
  // Emma's ISBN, written another way: the same key all the same.
  const persuasion = tree.locator("tbody tr").filter({ hasText: "Persuasion by Jane Austen" });
  await persuasion.getByRole("gridcell").nth(3).dblclick();
  await tree.getByRole("textbox", { name: "ISBN" }).fill(" 9780141439587");
  await page.keyboard.press("Enter");
  await page.getByRole("grid", { name: "Problems" }).getByRole("gridcell", { name: /'9780141439587' is used 2 times/ }).waitFor();
  await page.keyboard.press("Control+z");
  await page.getByRole("grid", { name: "Problems" }).getByRole("gridcell", { name: /is used 2 times/ }).waitFor({ state: "detached" });
  await persuasion.getByRole("gridcell").first().click();
  await page.keyboard.press("Control+c");

  const other = await open(shared);
  await other.getByRole("tab", { name: "Holdings" }).click();
  await other.getByRole("treeitem", { name: "P", exact: true }).click();
  await other.keyboard.press("Control+v");
  const copies = other.getByRole("grid", { name: "Books" }).or(other.getByRole("grid", { name: "P", exact: true }))
    .locator("tbody tr").filter({ hasText: "Persuasion" });
  await copies.nth(1).waitFor();
  assert.deepEqual((await copies.locator("td:nth-child(2)").allTextContents()).sort(), ["", "9780141439686"],
    "an ISBN names one book, so a pasted one has none");
});
