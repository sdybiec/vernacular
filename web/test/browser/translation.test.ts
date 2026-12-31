// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Finds texts that can't be translated: takes the tour of every view, menu and dialog in a made-up language, and fails on
// any text without accents that isn't the model's or the user's. Longer texts also show what doesn't fit.
import assert from "node:assert/strict";
import { mkdirSync } from "node:fs";
import { after, test } from "node:test";
import type { Page } from "playwright";
import { librarianText } from "../fixtures.ts";
import { isMadeUp, madeUp, MADE_UP_SAY as say } from "../made-up.ts";
import { closeBrowser, librarianPage } from "./page.ts";
import { takeTour } from "./tour.ts";

after(closeBrowser);

/** A feature's or class's name as it is shown when the model file has no other: "startDate" as "Start Date". */
function titleCase(name: string): string {
  return name.replace(/([a-z])([A-Z])/g, "$1 $2").replace(/^./, (first) => first.toUpperCase());
}

/** What the model, the test's documents and the test's own importers, exporters and preferences call things. */
const OWN = [
  ...librarianText("model/library.properties").split("\n").filter((line) => !line.startsWith("#")).flatMap((line) =>
    line.split(/\s*=\s*/).slice(1).flatMap((value) => value.replaceAll("''", "'").split(/\{[^}]*\}/))),
  ...["model/library.vernacular", "model/versions/2.0.0/library.ecore"].flatMap((file) =>
    [...librarianText(file).matchAll(/ (name|title|label|value|text|description)="([^"]*)"/g)].flatMap(([, attribute, value]) =>
      // A name as the user reads it, or a text around its places.
      attribute === "name" ? [value, titleCase(value)] : value.replaceAll("''", "'").split(/\{[^}]*\}/))),
  "City Library", "Branch Library", "Branch", "New Library", "City", "Austen", "Darwin", "Emma", "Persuasion", "Evolution", "Emma, a novel",
  "Middlemarch", "Untitled", "Ana's Emma", "Bob's Emma", "A longer title", "many", "lots", "Volume", "Writer", "Lists", "Books a page", "Sort by",
  "title", "author", "Writers, one a line", "Titles as text", "Titles as CSV", "txt", "csv", "example.com", "ana", "bob", "PM", "AM", " by ", "by ",
  // The club and the reading list of other tests.
  "Team", "Reds", "Members", "Scores", "Days", "Person", "Ann", "Bob", "Cy", "Reading list", "Summer", "Items", "Recording", "Tosca",
  "Aida", "Ulysses", "Extras",
  // The stand-in server's first commit, an address to type one like, and an operation's name.
  "Shared", "vellum://server/project/model", "Add book",
];

/** The texts the page shows, or tells assistive technology, that aren't in the made-up language, without what is known. */
async function missed(page: Page): Promise<string[]> {
  const texts = await page.evaluate(() => {
    const found: string[] = [];
    const visit = (node: Node) => {
      if (node instanceof Text) {
        found.push(node.data);
      } else if (node instanceof HTMLElement || node instanceof ShadowRoot || node instanceof SVGElement) {
        if (node instanceof HTMLStyleElement || (node instanceof HTMLElement && node !== document.body && !node.checkVisibility())) {
          return;
        }
        if (node instanceof Element) {
          for (const name of ["aria-label", "title", "placeholder", "alt", "aria-description", "aria-roledescription"]) {
            found.push(node.getAttribute(name) ?? "");
          }
          if (node.shadowRoot !== null) {
            visit(node.shadowRoot);
          }
        }
        node.childNodes.forEach(visit);
      }
    };
    visit(document.body);
    return found;
  });
  const own = [...new Set(OWN.filter((each) => each.trim() !== ""))].sort((a, b) => b.length - a.length);
  return [...new Set(texts)].filter((text) => {
    if (isMadeUp(text)) {
      return false;
    }
    let rest = text.replace(/\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec) \d+, \d+/g, "");
    for (const each of own) {
      rest = rest.replaceAll(each, "");
    }
    return /[A-Za-z]{2}/.test(rest);
  });
}

const pictures = process.env.PICTURES;
let count = 0;

async function look(page: Page, what: string): Promise<void> {
  if (pictures !== undefined) {
    mkdirSync(pictures, { recursive: true });
    await page.screenshot({ path: `${pictures}/${String(++count).padStart(2, "0")} ${what}.png` });
  }
  assert.deepEqual(await missed(page), [], `texts of ${what} that aren't translated`);
}

takeTour({ step: test, open: (options) => librarianPage({ ...options, madeUp: true }), look, say });

test("the sign-in dialog", async () => {
  const page = await librarianPage({ madeUp: true });
  await page.evaluate(() => void (window as unknown as { app: { signIn(server: string): unknown } }).app.signIn("example.com:4100"));
  await page.getByRole("dialog", { name: say("Sign in to {0}", "example.com:4100") }).waitFor();
  await look(page, "signing in");
});

test("another language shows at once, in what is open too", async () => {
  const page = await librarianPage({ madeUp: true });
  await look(page, "the made-up language");
  await page.evaluate(() => document.querySelector("vn-app")!.setAttribute("lang", "en"));
  await page.getByRole("menuitem", { name: "File", exact: true }).waitFor();
  const shown = await page.evaluate(() => {
    const text = (root: ParentNode): string => [...root.querySelectorAll("*")].filter((each) => !(each instanceof HTMLStyleElement))
      .map((each) => `${[...each.childNodes].filter((node) => node instanceof Text).map((node) => node.textContent).join(" ")} ${
        ["aria-label", "title"].map((name) => each.getAttribute(name) ?? "").join(" ")} ${each.shadowRoot === null ? "" : text(each.shadowRoot)}`).join("\n");
    return text(document);
  });
  // The status line keeps what it said when it said it.
  assert.deepEqual(shown.split("\n").filter((line) => isMadeUp(line) && !line.includes(madeUp("Opened {0}").replace("{0}", "City"))), []);
  // Shown when they are opened, but made once.
  await page.getByRole("menuitem", { name: "Edit", exact: true }).click();
  await page.getByRole("menuitem", { name: /^Find…/ }).click();
  await page.getByRole("searchbox", { name: "Find:" }).waitFor();
});
