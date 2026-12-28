// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// How long a library of 33,900 objects keeps its user waiting in the browser, as SpeedTest measures on the desktop. Each
// time ends when the page has been drawn, and is reported whether or not it passes. A time fails at twice its limit,
// since machines vary.
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { after, test } from "node:test";
import { PACKAGES } from "../athenaeum.ts";
import { bundled, closeBrowser, newContext } from "../browser/page.ts";

const EXAMPLE = new URL("../../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/", import.meta.url);

/** What is measured, and its limit in milliseconds. */
const MEASURES = {
  open: ["Opening the document until the navigator shows", 5000],
  expand: ["Expanding a list", 500],
  expandLargest: ["Expanding the largest partition, books under T", 500],
  table: ["Showing a table of every book", 500],
  select: ["Selecting a book until the form shows it", 500],
  type: ["Typing in a form, with the navigator and form open", 100],
  typeAll: ["Typing in a form, with the table, Find and Problems open too", 100],
  add: ["Adding a book, and undoing it", 500],
  find: ["Finding text through the whole document", 2000],
  findMany: ["Finding a word that thousands of books have", 2000],
  check: ["Checking the whole document", 5000],
} as const satisfies Record<string, readonly [string, number]>;
type Measure = keyof typeof MEASURES;
/** How far over its limit a time may be before the test fails. */
const MARGIN = 2;

const folder = mkdtempSync(join(tmpdir(), "athenaeum-"));
after(async () => {
  await closeBrowser();
  rmSync(folder, { recursive: true });
});

/** Makes up the library with the example's script, which needs Python 3. */
function largeLibrary(): string {
  const file = join(folder, "large.athenaeum");
  execFileSync(process.platform === "win32" ? "python" : "python3", ["-I", fileURLToPath(new URL("data/athenaeum.py", EXAMPLE)), file]);
  return readFileSync(file, "utf8");
}

const median = (times: readonly number[]) => [...times].sort((a, b) => a - b)[Math.floor(times.length / 2)];

test("a library of 33,900 objects is usable", async () => {
  const page = await (await newContext()).newPage();
  page.setDefaultTimeout(0);
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  // Served from a routed localhost address, a secure context, so the page has crypto.subtle as a real app would.
  const script = await bundled("../speed/harness.ts");
  await page.route("http://localhost/**", (route) => route.fulfill(route.request().url().endsWith("/speed.js")
    ? { contentType: "text/javascript; charset=utf-8", body: script }
    : { contentType: "text/html; charset=utf-8", body: "<!DOCTYPE html><html lang=\"en\"><head><title>Athenaeum</title>"
      + "<script src=\"/speed.js\"></script></head><body></body></html>" }));
  await page.goto("http://localhost/");
  const run = <T>(name: string, ...args: unknown[]) => page.evaluate(([n, a]) =>
    (window as unknown as { speed: Record<string, (...args: unknown[]) => unknown> }).speed[n](...a), [name, args] as const) as Promise<T>;
  const times = new Map<Measure, number[]>();
  const time = async (measure: Measure, name: string, ...args: unknown[]) => {
    const taken = await run<number>(name, ...args);
    times.set(measure, [...times.get(measure) ?? [], taken]);
  };
  const type = async (measure: Measure) => {
    for (let i = 0; i < 5; i++) {
      await time(measure, "type", `The Title Typed ${measure}${i}`);
      assert.equal(await run("title"), `The Title Typed ${measure}${i}`);
    }
  };
  const model = (extension: string) => PACKAGES.map((name) => readFileSync(new URL(`model/${name}.${extension}`, EXAMPLE), "utf8"));
  await run("start", model("ecore"), model("vernacular"), largeLibrary());
  try {
    await time("open", "open");
    assert.equal(await run("problems"), 0);
    await time("expand", "expand", "Books");
    await time("expand", "expand", "Writers");
    await time("expandLargest", "expandLargest");
    assert.ok(await run<number>("rows") > 8000);
    await time("select", "select");
    await run("clearTable");
    await type("type");
    await time("find", "find", await run("cardNumber"));
    assert.ok(await run<number>("matches") > 0);
    await time("findMany", "find", "the");
    assert.ok(await run<number>("matches") > 1000);
    await time("table", "click", "Books");
    await run("select");
    await type("typeAll");
    const books = await run<number>("books");
    for (let i = 0; i < 2; i++) {
      await time("add", "add");
      assert.equal(await run("books"), books + 1);
      await time("add", "undo");
      assert.equal(await run("books"), books);
    }
    await run("breakKey");
    await time("check", "check");
    assert.ok(await run<number>("problems") > 0, "two borrowers have one card number");
    assert.deepEqual(errors, []);
  } finally {
    console.log("SPEED browser: median ms (each) | limit | fails at");
    for (const [measure, taken] of times) {
      const [what, limit] = MEASURES[measure];
      console.log(`SPEED ${String(median(taken)).padStart(6)} | ${String(limit).padStart(5)} | ${String(limit * MARGIN).padStart(6)} | ${what} [${taken.join(", ")}]`);
    }
  }
  assert.deepEqual([...times].filter(([measure, taken]) => median(taken) > MEASURES[measure][1] * MARGIN)
    .map(([measure, taken]) => `${MEASURES[measure][0]}: ${median(taken)} ms, more than ${MEASURES[measure][1] * MARGIN}`), []);
});
