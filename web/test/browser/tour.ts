// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Opens every view, menu and dialog of the user interface, for the tests that look at each: accessibility.test.ts, and
// translation.test.ts, which does it in a made-up language, so what the tour looks for is said through `say`.
import { readFileSync } from "node:fs";
import type { Page } from "playwright";
import { READING } from "../reading.ts";
import type { Say } from "../made-up.ts";

/** How a test takes the tour. */
export interface Tour {
  /** Runs a step of the tour as a test. */
  readonly step: (name: string, run: () => Promise<void>) => void;
  /** A new page with Librarian. */
  readonly open: (options?: { offline?: boolean }) => Promise<Page>;
  /** Looks at what the page shows now; `what` says what that is. */
  readonly look: (page: Page, what: string) => Promise<void>;
  /** Vernacular's texts as the page shows them. */
  readonly say: Say;
}

export function takeTour({ step, open, look, say }: Tour): void {
  async function menu(page: Page, title: string, item: string | RegExp): Promise<void> {
    await page.getByRole("menuitem", { name: say(title), exact: true }).click();
    await page.getByRole("menuitem", { name: typeof item === "string" ? say(item) : item }).click();
  }

  /** Chooses Emma, among the books that start with E. */
  async function showEmma(page: Page): Promise<void> {
    await page.getByRole("tab", { name: "Holdings" }).click();
    await page.getByRole("treeitem", { name: "E", exact: true }).click();
    await page.keyboard.press("ArrowRight");
    await page.locator("vn-table").getByRole("gridcell", { name: "Emma by Austen" }).click();
  }

  async function retitle(page: Page, title: string): Promise<void> {
    const field = page.getByRole("textbox", { name: "Title" });
    await field.fill(title);
    await field.press("Tab");
  }

  step("the navigator, table, form and problems", async () => {
    const page = await open();
    await look(page, "nothing chosen");
    await showEmma(page);
    await look(page, "a book chosen");
    await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
    await look(page, "the form's second page");
    await page.locator("vn-table").getByRole("columnheader", { name: "Pages" }).click();
    await page.locator("vn-table").getByRole("gridcell", { name: "474" }).dblclick();
    const editor = page.locator("vn-table input");
    await editor.fill("many");
    await editor.press("Enter");
    await look(page, "a cell with a refused value");
    await editor.fill("20000");
    await editor.press("Enter");
    await page.getByRole("gridcell", { name: say.starting("Pages", " must be between") }).click({ button: "right" });
    await page.getByRole("menu", { name: say("Quick fixes") }).waitFor();
    await look(page, "a problem's quick fixes");
  });

  step("long lists, and the field that finds a choice", async () => {
    const page = await open();
    await page.evaluate(() => (window as unknown as { harness: { addMany(): void } }).harness.addMany());
    await page.getByRole("tab", { name: "Holdings" }).click();
    await page.getByRole("treeitem", { name: "V", exact: true }).click();
    await page.keyboard.press("ArrowRight");
    await page.locator("vn-table").getByRole("gridcell", { name: /^Volume 001/ }).click();
    await look(page, "long lists");
    await page.locator("vn-form").getByRole("tab", { name: "Details" }).click();
    await page.getByRole("combobox", { name: "Author" }).fill("writer 01");
    await page.getByRole("option", { name: "Writer 010" }).waitFor();
    await look(page, "choices found");
  });
  step("the menus", async () => {
    const page = await open({ offline: true });
    await showEmma(page);
    for (const name of ["File", "Edit", "View", "Diagram"]) {
      await page.getByRole("menuitem", { name: say(name), exact: true }).click();
      await look(page, `the ${name} menu`);
      await page.keyboard.press("Escape");
    }
    await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
    await look(page, "a context menu");
  });

  step("Find and its matches", async () => {
    const page = await open();
    await menu(page, "Edit", "Find…");
    await page.getByRole("searchbox", { name: say("Find:") }).fill("Emma");
    await page.keyboard.press("Enter");
    await page.getByRole("grid", { name: say("Matches") }).locator("tbody tr").first().click();
    await look(page, "matches");
  });

  step("the new-object wizard, and what it says is wrong", async () => {
    const page = await open();
    await page.getByRole("tab", { name: "Holdings" }).click();
    await page.getByRole("treeitem", { name: "E", exact: true }).click({ button: "right" });
    await page.getByRole("menuitem", { name: say("New {0}", "Book") }).click();
    const wizard = page.getByRole("dialog", { name: say("New {0}", "Book") });
    await wizard.getByRole("textbox", { name: "ISBN" }).fill("9780141439587");
    await page.keyboard.press("Tab");
    await look(page, "the first page, with a warning");
    await wizard.getByRole("textbox", { name: "Title" }).fill("");
    await page.keyboard.press("Tab");
    await look(page, "the first page, with an error");
    await wizard.getByRole("textbox", { name: "Title" }).fill("Middlemarch");
    await wizard.getByRole("button", { name: say("Next") }).click();
    await look(page, "the second page");
  });

  step("the dialogs of deleting, operations, exporting and preferences", async () => {
    const page = await open();
    await page.evaluate(() => {
      const { harness } = window as unknown as { harness: { addTransfers(n: number): void; declarePreferences(): void } };
      harness.addTransfers(2);
      harness.declarePreferences();
    });
    const austen = page.getByRole("treeitem", { name: "Austen", exact: true });
    await austen.click();
    await austen.press("Delete");
    await page.getByRole("alertdialog", { name: say("Cannot Delete") }).waitFor();
    await look(page, "a refused delete");
    await page.keyboard.press("Escape");
    await austen.click({ button: "right" });
    await page.getByRole("menuitem", { name: "Add book" }).click();
    await page.getByRole("dialog", { name: "Add book" }).getByRole("button", { name: say("OK") }).click();
    await look(page, "an operation's dialog, with an error");
    await page.keyboard.press("Escape");
    await menu(page, "File", "Export…");
    await page.getByRole("dialog", { name: say("Export as") }).waitFor();
    await look(page, "the choice of an exporter");
    await page.keyboard.press("Escape");
    await menu(page, "Edit", "Preferences…");
    const dialog = page.getByRole("dialog", { name: say("Preferences") });
    await dialog.getByRole("tab", { name: "Lists" }).click();
    await dialog.getByRole("textbox", { name: "Books a page:" }).fill("lots");
    await page.keyboard.press("Tab");
    await look(page, "the preferences, with an error");
  });

  step("a many-valued field and its dialog", async () => {
    const page = await open();
    await page.evaluate(() => (window as unknown as { harness: { showTeam(): Promise<void> } }).harness.showTeam());
    await look(page, "the form");
    for (const name of ["Members", "Scores"]) {
      await page.getByRole("button", { name: say("Edit {0}", name) }).click();
      await page.getByRole("dialog", { name: say.starting(name, " of") }).waitFor();
      await look(page, `the dialog of ${name}`);
      await page.keyboard.press("Escape");
    }
  });

  step("a mixed list's dialog, and the choice of a list", async () => {
    const page = await open();
    await page.evaluate((ecore) => (window as unknown as { harness: { showReading(ecore: string): Promise<void> } }).harness.showReading(ecore),
      readFileSync(new URL(`../${READING}`, import.meta.url), "utf8"));
    await page.getByRole("button", { name: say("Edit {0}", "Items") }).click();
    await look(page, "the dialog");
    await page.getByRole("listbox", { name: say("Choices") }).selectOption({ label: "Book Ulysses" });
    await page.getByRole("button", { name: say("Add \u203a") }).click();
    await page.getByRole("dialog", { name: say.starting("", "Which list") }).waitFor();
    await look(page, "the choice of a list");
  });

  step("a tree-table", async () => {
    const page = await open();
    await menu(page, "View", say.starting("", "Open Tree-Table"));
    const grid = page.getByRole("treegrid", { name: "City Library" });
    await grid.getByRole("gridcell").first().click();
    await grid.getByRole("columnheader", { name: "Title" }).click();
    await look(page, "sorted");
  });

  step("a diagram, its tools and its menus", async () => {
    const page = await open();
    await menu(page, "Diagram", "Open Diagram…");
    const emma = page.getByRole("option", { name: "Emma by Austen", exact: true });
    await emma.click();
    await look(page, "a node chosen");
    await emma.click({ button: "right" });
    await look(page, "a node's menu");
    await page.keyboard.press("Escape");
    await page.getByRole("toolbar", { name: say("Palette") }).getByRole("button", { name: "Author" }).click();
    await page.getByRole("option", { name: "Evolution", exact: true }).click();
    await look(page, "a line half drawn");
    await page.keyboard.press("Escape");
    await page.getByRole("option", { name: "Darwin", exact: true }).click();
    await page.keyboard.press("F2");
    await look(page, "a node being renamed");
    await page.keyboard.press("Escape");
    await page.evaluate(() => (window as unknown as { harness: { openOther(): Promise<void> } }).harness.openOther());
    await menu(page, "Diagram", "Open Diagram…");
    await page.getByRole("listbox", { name: /Branch Library/ }).waitFor();
    await look(page, "an empty diagram");
  });

  step("the places Move To… offers", async () => {
    const page = await open();
    const writers = page.getByRole("treeitem");
    await writers.filter({ hasText: "Austen" }).click({ button: "right" });
    await page.getByRole("menuitem", { name: say("Move To…") }).click();
    await writers.filter({ hasText: "Darwin" }).click();
    await page.getByRole("menuitem", { name: say("Move After {0}", "Darwin") }).waitFor();
    await look(page, "the menu");
  });

  step("a shared document's commits, history, comparison and past version", async () => {
    const page = await open({ offline: true });
    await showEmma(page);
    await retitle(page, "Emma, a novel");
    await menu(page, "File", "Commit…");
    await look(page, "the Commit dialog");
    await page.getByRole("dialog", { name: say("Commit") }).getByRole("textbox", { name: say("Message") }).fill("A longer title");
    await page.getByRole("dialog", { name: say("Commit") }).getByRole("button", { name: say("Commit") }).click();
    await menu(page, "File", "History");
    const commits = page.getByRole("grid", { name: say("Commits") }).locator("tbody tr");
    await commits.nth(1).click();
    await look(page, "the history");
    await page.getByRole("button", { name: say("Compare with Now") }).click();
    await page.getByRole("dialog", { name: say("Changes since the commit") }).waitFor();
    await look(page, "the comparison");
    await page.keyboard.press("Escape");
    await commits.nth(1).dblclick();
    await page.getByRole("tabpanel", { name: say.starting("City", " as of") }).waitFor();
    await look(page, "a past version");
  });

  step("the dialogs of conflicts, duplicate keys and Checkout", async () => {
    const page = await open({ offline: true });
    await showEmma(page);
    await retitle(page, "Ana's Emma");
    await page.evaluate(() =>
      (window as unknown as { harness: { serverChanges(t: string, h: string): void } }).harness.serverChanges("Emma", "Bob's Emma"));
    await menu(page, "File", "Update");
    const conflicts = page.getByRole("dialog", { name: say("Conflicts") });
    await conflicts.waitFor();
    await look(page, "the conflicts");
    await conflicts.getByRole("button", { name: say("Resolve") }).click();
    await menu(page, "File", "Checkout…");
    await look(page, "Checkout");
    await page.keyboard.press("Escape");

    await page.getByRole("treeitem", { name: "P", exact: true }).click({ button: "right" });
    await page.getByRole("menuitem", { name: say("New {0}", "Book"), exact: true }).click();
    const wizard = page.getByRole("dialog", { name: say("New {0}", "Book") });
    await wizard.getByRole("textbox", { name: "ISBN" }).fill("9780141439587");
    await wizard.getByRole("button", { name: say("Finish") }).click();
    await menu(page, "File", "Commit…");
    await page.getByRole("dialog", { name: say("Commit") }).getByRole("button", { name: say("Commit") }).click();
    await page.getByRole("dialog", { name: say("Duplicate Keys") }).waitFor();
    await look(page, "duplicate keys");
    await page.getByRole("combobox", { name: say("Keep for {0}", "9780141439587") }).selectOption({ label: say("Combine") });
    await page.getByRole("combobox", { name: say.starting("", "Take ") }).first().waitFor();
    await look(page, "combining duplicate keys");
  });
}
