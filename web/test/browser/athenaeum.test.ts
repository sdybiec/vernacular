// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The Athenaeum example as built for the browser, served as static files: the desktop's AthenaeumTest, in Chromium. Its
// clock says it is the evening of a day on which a loan is due.
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { extname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { after, before, test } from "node:test";
import type { EObject } from "@emf-sapwood/core";
import { chromium, type Browser, type Page } from "playwright";
import type { AppElement } from "../../src/ui/index.ts";
import { check } from "./axe.ts";

const TYPES: Record<string, string> = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".svg": "image/svg+xml",
};

let dist = "";
let browser: Browser;

before(async () => {
  dist = mkdtempSync(join(tmpdir(), "athenaeum-"));
  execFileSync(process.execPath, [fileURLToPath(new URL("../../examples/athenaeum/build.mjs", import.meta.url)), dist]);
  browser = await chromium.launch();
});

after(async () => {
  await browser?.close();
  rmSync(dist, { recursive: true, force: true });
});

/** Opens Athenaeum as a new user would, five minutes before midnight. */
async function open(): Promise<Page> {
  const context = await browser.newContext({ viewport: { width: 1300, height: 900 }, locale: "en-US" });
  await context.route("http://localhost/**", (route) => {
    const path = new URL(route.request().url()).pathname.replace(/\/$/, "/index.html");
    try {
      route.fulfill({ contentType: TYPES[extname(path)] ?? "application/xml; charset=utf-8", body: readFileSync(join(dist, path)) });
    } catch {
      route.fulfill({ status: 404, body: "" });
    }
  });
  const page = await context.newPage();
  await page.clock.install({ time: new Date(2026, 11, 3, 23, 55) });
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("http://localhost/");
  await page.waitForFunction(() => "athenaeum" in window || document.body.textContent?.startsWith("Athenaeum couldn't"));
  assert.deepEqual(errors, []);
  assert.equal(await page.title(), "Athenaeum");
  return page;
}

const tab = (page: Page, name: string) => page.locator("vn-navigator").getByRole("tab", { name, exact: true }).click();
const row = (page: Page, name: string | RegExp) => page.getByRole("treeitem", { name, exact: typeof name === "string" });

async function expand(page: Page, name: string | RegExp): Promise<void> {
  await row(page, name).first().click();
  await page.keyboard.press("ArrowRight");
}

/** Shows Harborside's loans, of which two are out, one due on this day. */
async function showLoans(page: Page): Promise<void> {
  await tab(page, "Circulation");
  await expand(page, "Harborside");
  await row(page, "Loans").click();
}

test("each context has a tab, its lists groups, and the model files no problems", async () => {
  const page = await open();
  assert.deepEqual(await page.locator("vn-navigator").getByRole("tab").allTextContents(), ["Catalog", "People", "Circulation"]);
  const shown: string[] = [];
  for (const name of ["Catalog", "People", "Circulation"]) {
    await tab(page, name);
    shown.push(...(await page.getByRole("treeitem").allTextContents()).map((each) => each.replace("\u25b8", "").trim()));
  }
  assert.deepEqual(shown, ["Books", "Recordings", "Writers", "Reading lists", "Borrowers", "Employees", "Central", "Harborside", "Northgate"]);
  await page.locator("vn-app").getByText("No problems").waitFor();
  await check(page, "Athenaeum");
});

test("a loan is overdue once its day has passed, without the page being loaded again", async () => {
  const page = await open();
  await showLoans(page);
  const loan = page.locator("vn-table").getByRole("row", { name: /^Letters from Madeira.*Conler, Hannah/ });
  assert.match(await loan.innerText(), /Nov 12, 2026\s+Dec 3, 2026\s*$/);
  const overdue = loan.getByRole("gridcell").last().getByRole("img");
  assert.equal(await overdue.getAttribute("aria-label"), "No");
  const icon = page.getByRole("treeitem", { name: "Harborside", exact: true }).locator("img.decoration");
  assert.equal(await icon.count(), 0);
  await page.clock.fastForward("10:00");
  await loan.getByText("\u2713").waitFor();
  assert.equal(await overdue.getAttribute("aria-label"), "Yes");
  assert.equal(await icon.count(), 1, "the branch is marked too");
  assert.equal(await page.evaluate(() => (window as unknown as { athenaeum: AppElement }).athenaeum.model!.isSaveNeeded), false);
});

test("a loan's days are picked or typed as days, and one can be renewed and returned", async () => {
  const page = await open();
  await showLoans(page);
  await page.locator("vn-table").getByRole("gridcell", { name: /^Letters from Madeira/ }).click();
  await check(page, "a loan");
  const due = page.getByLabel("Due", { exact: true });
  assert.equal(await due.getAttribute("type"), "date");
  assert.equal(await due.inputValue(), "2026-12-03");
  await due.focus();
  await page.keyboard.type("12312026");
  const undo = () => page.evaluate(() => (window as unknown as { athenaeum: AppElement }).athenaeum.model!.canUndo);
  assert.equal(await undo(), false, "nothing is set at each digit");
  await page.keyboard.press("Enter");
  const cells = page.locator("vn-table").getByRole("row", { name: /^Letters from Madeira/ });
  await cells.getByText("Dec 31, 2026").waitFor();
  assert.equal(await undo(), true);

  await expand(page, "Loans");
  const act = async (name: string) => {
    await row(page, /^Letters from Madeira/).click({ button: "right" });
    return page.getByRole("menuitem", { name, exact: true });
  };
  await (await act("Renew")).click();
  await cells.getByText("Dec 24, 2026").waitFor();
  await (await act("Return")).click();
  await cells.getByText("Dec 3, 2026").waitFor();
  assert.equal(await (await act("Return")).getAttribute("aria-disabled"), "true");
});

test("what may be lent, to whom, and what a new loan starts with", async () => {
  const page = await open();
  const result = await page.evaluate(() => {
    const { model } = (window as unknown as { athenaeum: AppElement }).athenaeum;
    const list = (object: EObject, name: string) => [...object.eGet(name) as Iterable<EObject>];
    const branch = list(model!.root, "branches")[1];
    const loans = branch.eClass().getEStructuralFeature("loans")!;
    const child = model!.newChildren(branch).find((each) => each.reference === loans)!;
    const choices = (field: { choices: unknown[] }) => field.choices.filter((each) => each !== null) as EObject[];
    const made = model!.newObject(branch, child);
    const field = (name: string) => made.form.fields.find((each) => each.feature?.name === name)!;
    const copies = choices(field("copy"));
    const [blocked, ...allowed] = choices(field("borrower"));
    blocked.eSet("blocked", true);
    const borrowers = choices(field("borrower"));
    // A loan that is out keeps its own copy, and may change it for others of its branch.
    const out = list(branch, "loans").find((each) => each.eGet("returned") == null)!;
    const others = choices(model!.form(out).fields.find((each) => each.feature?.name === "copy")!);
    return {
      days: [field("borrowed").text, field("due").text],
      copies: [copies.length > 0, copies.every((each) => !each.eGet("onLoan") && !(each.eGet("work") as EObject).eGet("referenceOnly")),
        copies.every((each) => each.eContainer() === branch)],
      others: [others.length > 1, others.includes(out.eGet("copy") as EObject), others.every((each) => each.eContainer() === branch)],
      borrowers: allowed.length > 0 && borrowers.length === allowed.length && !borrowers.includes(blocked),
    };
  });
  assert.deepEqual(result, { days: ["Dec 3, 2026", "Dec 24, 2026"], copies: [true, true, true], others: [true, true, true],
    borrowers: true });
});

test("works dropped on a reading list are added to it, and on a writer become theirs", async () => {
  const page = await open();
  const result = await page.evaluate(() => {
    const { model } = (window as unknown as { athenaeum: AppElement }).athenaeum;
    const list = (object: EObject, name: string) => [...object.eGet(name) as Iterable<EObject>];
    const reading = list(model!.root, "readingLists")[0];
    const book = list(model!.root, "books").find((each) => !list(reading, "books").includes(each))!;
    const recording = list(model!.root, "recordings").find((each) => !list(reading, "recordings").includes(each))!;
    const writer = list(model!.root, "writers").at(-1)!;
    const count = list(reading, "items").length;
    // What the file says is on it, as the library's own objects.
    const known = [...list(reading, "books"), ...list(reading, "recordings")]
      .filter((each) => each.eContainer() === model!.root).length;
    const { isSaveNeeded } = model!;
    const drop = (target: EObject, objects: EObject[]) => {
      const planned = model!.planDrop(target, objects);
      model!.drop(planned);
      return model!.undoLabel;
    };
    const labels = [drop(reading, [book, recording]), drop(writer, [book, recording])];
    return { labels, added: list(reading, "items").length - count, works: writer.eGet("workCount"), theirs: book.eGet("writer") === writer,
      known: known === count, isSaveNeeded };
  });
  assert.deepEqual(result.labels, ["Undo Add 2 Works to List", "Undo Change Writer of 2 Works"]);
  assert.equal(result.added, 2);
  assert.equal(result.known, true);
  assert.equal(result.isSaveNeeded, false, "finding them changes nothing");
  assert.equal(result.theirs, true);
});

test("a year that nobody knows is empty, and stays unknown when it is cleared", async () => {
  const page = await open();
  await row(page, "Writers").click();
  const cells = page.locator("vn-table").getByRole("row", { name: /^Various/ }).getByRole("gridcell");
  assert.deepEqual((await cells.allInnerTexts()).slice(1, 3).map((each) => each.trim()), ["", ""]);
  await cells.first().click();
  const born = page.locator("vn-form").getByLabel("Born", { exact: true });
  assert.equal(await born.inputValue(), "");
  await born.fill("1812");
  await born.press("Tab");
  await cells.getByText("1812").or(cells.getByText("1,812")).waitFor();
  await born.fill("");
  await born.press("Tab");
  assert.equal(await page.evaluate(() => {
    const [various] = (window as unknown as { athenaeum: AppElement }).athenaeum.model!.root.eGet("writers") as Iterable<EObject>;
    return various.eIsSet("born");
  }), false);
});

test("a reading list's form shows its books and recordings in their one order", async () => {
  const page = await open();
  await row(page, "Reading lists").click();
  await page.locator("vn-table").getByRole("gridcell").first().click();
  const form = page.locator("vn-form");
  assert.equal(await form.getByText("Recordings", { exact: true }).count(), 0, "not once more by kind");
  await form.getByRole("button", { name: /Items/ }).click();
  const dialog = page.getByRole("dialog");
  await dialog.waitFor();
  const shown = (await dialog.getByRole("option").allInnerTexts()).join();
  const kinds = await page.evaluate(() => {
    const [list] = (window as unknown as { athenaeum: AppElement }).athenaeum.model!.root.eGet("readingLists") as Iterable<EObject>;
    return [...list.eGet("items") as Iterable<{ value: EObject }>].map((each) => each.value.eGet("title") as string);
  });
  assert.ok(kinds.length > 3);
  let at = -1;
  for (const title of kinds) {
    const next = shown.indexOf(title);
    assert.ok(next > at, `${title} in ${shown}`);
    at = next;
  }
  await check(page, "a reading list's items");
});

test("a loan due before it was borrowed is a problem with a fix", async () => {
  const page = await open();
  await showLoans(page);
  await page.locator("vn-table").getByRole("gridcell", { name: /^Letters from Madeira/ }).click();
  const due = page.getByLabel("Due", { exact: true });
  await due.fill("2026-11-01");
  await due.press("Enter");
  await page.locator("vn-problems").getByText("The loan is due before it was borrowed.").click({ button: "right" });
  await page.getByRole("menuitem", { name: "Make It Due 21 Days After" }).click();
  await page.locator("vn-table").getByRole("row", { name: /^Letters from Madeira/ }).getByText("Dec 3, 2026").waitFor();
  await page.locator("vn-app").getByText("No problems").waitFor();
});

test("the tables and the staff diagram are as the model files say", async () => {
  const page = await open();
  const columns = async (group: string) => {
    await row(page, group).click();
    const table = page.locator("vn-table");
    await table.getByRole("grid", { name: group, exact: true }).waitFor();
    return table.getByRole("columnheader").allTextContents();
  };
  assert.deepEqual(await columns("Writers"), ["Writer", "Born", "Died", "Work count"]);
  assert.deepEqual(await columns("Reading lists"), ["Title", "Compiler"]);
  await tab(page, "People");
  assert.deepEqual(await columns("Borrowers"), ["Borrower", "Card number", "Profession", "Member since", "Blocked"]);
  assert.deepEqual(await columns("Employees"), ["Employee", "Job title", "Employed since", "Manager"]);
  await page.getByRole("menuitem", { name: "Diagram", exact: true }).click();
  await page.getByRole("menuitem", { name: /^Open Diagram/ }).click();
  await page.locator("vn-diagram").getByText("Zardale, Edmund").first().waitFor();
  await check(page, "the staff diagram");
});

test("the wizard for a new loan asks for a copy, a borrower and the days", async () => {
  const page = await open();
  await tab(page, "Circulation");
  await row(page, "Harborside").click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Loan" }).click();
  const wizard = page.getByRole("dialog", { name: "New Loan" });
  assert.equal(await wizard.getByLabel("Borrowed").inputValue(), "2026-12-03");
  assert.equal(await wizard.getByLabel("Due").inputValue(), "2026-12-24");
  // Nothing is chosen until the user does, and the list says so.
  const copy = wizard.getByLabel("Copy");
  assert.equal(await copy.locator("option:checked").innerText(), "");
  assert.equal(await wizard.getByRole("button", { name: "Finish" }).isDisabled(), true);
  await check(page, "the wizard");
  await copy.selectOption({ index: 1 });
  await wizard.getByLabel("Borrower").selectOption({ index: 1 });
  assert.equal(await copy.locator('option:text-is("")').count(), 0);
  await wizard.getByRole("button", { name: "Finish" }).click();
  await page.locator("vn-form").getByRole("heading", { name: / to / }).waitFor();
});

test("the table stays on its letter when one of its books changes, until the book leaves it", async () => {
  const page = await open();
  await expand(page, "Books");
  const letter = row(page, /^\u25b8?\s*[A-Z]$/).first();
  const name = (await letter.innerText()).replace("\u25b8", "").trim();
  await letter.click();
  const table = page.locator("vn-table").getByRole("grid");
  const caption = () => table.getAttribute("aria-label");
  const first = await caption();
  assert.equal(first, name);
  await table.getByRole("gridcell").first().click();
  const title = page.getByRole("textbox", { name: "Title" });
  await title.fill(`${name}zzz`);
  await title.press("Tab");
  await table.getByRole("gridcell", { name: new RegExp(`^${name}zzz`) }).waitFor();
  assert.equal(await caption(), name);
  await title.fill("Qqq");
  await title.press("Tab");
  await table.getByRole("gridcell", { name: /^Qqq/ }).first().waitFor();
  assert.equal(await caption(), "Books");
});
