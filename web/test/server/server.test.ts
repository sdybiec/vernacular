/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

// Working offline against a real Vellum server (docs/customization.md, Stage 27): Vellum's server from Maven Central,
// started with ServerLauncher and allowing the test page's origin, and Librarian in Chromium for two users, each in a
// browser context of their own, so each keeps a local copy of their own in IndexedDB. Needs Java 21 and Maven.
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { type ChildProcess, execFileSync, spawn } from "node:child_process";
import { existsSync, mkdtempSync, readFileSync, rmSync, statSync } from "node:fs";
import { createServer, type Server } from "node:http";
import { tmpdir } from "node:os";
import { extname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { build, type Plugin } from "esbuild";
import { VellumClient } from "@emf-vellum/client";
import { type Browser, chromium, type Page } from "playwright";
import { check } from "../browser/axe.ts";
import { librarianText } from "../fixtures.ts";

const VELLUM_PORT = 47811;
const PAGE_PORT = 5299;
const PAGE = `http://localhost:${PAGE_PORT}`;
/** Where the built Librarian is served. */
const LIBRARIAN = "http://localhost:5300";
const SERVER = `localhost:${VELLUM_PORT}`;
const URI = `vellum://localhost:${VELLUM_PORT}/city/city`;

const here = fileURLToPath(new URL(".", import.meta.url));
const web = fileURLToPath(new URL("../../", import.meta.url));
const engine = join(web, "node_modules/@emf-vellum/engine/bundles");
const icons = join(web, "node_modules/@humanfactor/bindery-web/icons");

/** One copy of each package for the whole page: Sapwood tells model objects by class. */
const dedupe: Plugin = {
  name: "dedupe",
  setup(on) {
    on.onResolve({ filter: /^@(emf-sapwood|emf-vellum|humanfactor\/bindery-web)/ }, (args) =>
      args.pluginData === dedupe ? undefined : on.resolve(args.path, { resolveDir: web, kind: args.kind, pluginData: dedupe }));
  },
};

async function bundle(entry: string): Promise<string> {
  const result = await build({
    entryPoints: [entry],
    bundle: true,
    write: false,
    format: "iife",
    target: "chrome120",
    plugins: [dedupe],
    logLevel: "silent",
  });
  return result.outputFiles[0].text;
}

let data: string;
let vellum: ChildProcess | null = null;
let site: Server | null = null;
let librarianSite: Server | null = null;
let browser: Browser | null = null;

async function waitFor(url: string, what: string, output: () => string): Promise<void> {
  for (let i = 0; i < 240; i++) {
    try {
      await fetch(url);
      return;
    } catch {
      await new Promise((resolve) => setTimeout(resolve, 500));
    }
  }
  throw new Error(`${what} didn't start at ${url}:\n${output()}`);
}

before(async () => {
  data = mkdtempSync(join(tmpdir(), "vernacular-web-vellum-"));
  const classpath = join(data, "classpath.txt");
  execFileSync("mvn", ["-B", "-ntp", "-q", "-f", join(here, "pom.xml"), "dependency:build-classpath",
    `-Dmdep.outputFile=${classpath}`], { stdio: "inherit" });
  vellum = spawn("java", ["-cp", readFileSync(classpath, "utf8").trim(), "com.humanfactor.emf.repository.launch.ServerLauncher"], {
    stdio: ["ignore", "pipe", "pipe"],
    env: {
      ...process.env,
      VELLUM_REPOSITORY_PORT: String(VELLUM_PORT),
      VELLUM_ADMIN_PORT: "0",
      VELLUM_DB_URL: `jdbc:h2:file:${join(data, "vellum")}`,
      VELLUM_USERS: "ana:ana,bob:bob",
      VELLUM_EVENTS_ENABLED: "true",
      VELLUM_ALLOWED_ORIGINS: `${PAGE},${LIBRARIAN}`,
      VELLUM_BLOB_DIR: join(data, "blobs"),
    },
  });
  let output = "";
  vellum.stdout!.on("data", (chunk) => (output += chunk));
  vellum.stderr!.on("data", (chunk) => (output += chunk));

  const files = new Map<string, { type: string; body: string | Buffer }>([
    ["/", { type: "text/html", body: "<!DOCTYPE html><html lang=\"en\"><head><title>Librarian</title><script src=\"/harness.js\"></script></head><body></body></html>" }],
    ["/harness.js", { type: "text/javascript", body: await bundle(join(here, "harness.ts")) }],
    ["/vellum-worker.js", { type: "text/javascript", body: await bundle(join(web, "src/vellum-worker.ts")) }],
    ["/engine/bootstrap.js", { type: "text/javascript", body: readFileSync(join(engine, "engine-bootstrap.bundle.js")) }],
    ["/engine/jre.js", { type: "text/javascript", body: readFileSync(join(engine, "engine-jre-emulation.bundle.js")) }],
    ["/engine/app.js", { type: "text/javascript", body: readFileSync(join(engine, "engine-app.bundle.js")) }],
  ]);
  site = createServer((request, response) => {
    const path = new URL(request.url ?? "/", PAGE).pathname;
    const file = files.get(path);
    if (file !== undefined) {
      response.writeHead(200, { "content-type": `${file.type}; charset=utf-8` }).end(file.body);
    } else if (/^\/icons\/[a-z_-]+\.svg$/.test(path)) {
      response.writeHead(200, { "content-type": "image/svg+xml" }).end(readFileSync(join(icons, path.slice("/icons/".length))));
    } else {
      response.writeHead(404).end();
    }
  });
  await new Promise<void>((resolve) => site!.listen(PAGE_PORT, "localhost", resolve));

  // Librarian as its build makes it (examples/librarian/build.mjs), served as files.
  const dist = join(data, "librarian");
  execFileSync(process.execPath, [join(web, "examples/librarian/build.mjs"), dist]);
  const types: Record<string, string> = { ".html": "text/html", ".js": "text/javascript", ".svg": "image/svg+xml" };
  librarianSite = createServer((request, response) => {
    const path = join(dist, new URL(request.url ?? "/", LIBRARIAN).pathname.replace(/\/$/, "/index.html"));
    if (path.startsWith(dist) && existsSync(path) && statSync(path).isFile()) {
      response.writeHead(200, { "content-type": types[extname(path)] ?? "text/plain" }).end(readFileSync(path));
    } else {
      response.writeHead(404).end();
    }
  });
  await new Promise<void>((resolve) => librarianSite!.listen(5300, "localhost", resolve));
  await waitFor(`http://localhost:${VELLUM_PORT}/`, "Vellum's server", () => output);
  browser = await chromium.launch();
});

after(async () => {
  await browser?.close();
  site?.close();
  librarianSite?.close();
  vellum?.kill();
  if (data !== undefined) {
    rmSync(data, { recursive: true, force: true });
  }
});

/**
 * The library's metamodel as a server that validates projects describes it, with the books keyed by ISBN: Vellum's merge
 * would then ask about two books with one ISBN itself. The server here only stores metamodels, so the page is answered this.
 */
function librarySchema(): unknown {
  const field = (n: string, t: string, reference: boolean, up = 1, extra = {}) => ({
    n, k: reference ? "REFERENCE" : "ATTRIBUTE", lo: 0, up, m: up !== 1, t, vk: "UNCHECKED", el: [], hd: false, un: false,
    rt: reference ? t : null, ...extra,
  });
  const described = (n: string, ...f: ReturnType<typeof field>[]) => ({ n, ab: false, ct: [n], df: f.map((each) => each.n), f });
  const list = { cn: true, uq: true };
  return {
    mm: "http://www.humanfactor.com/vernacular/library/2.0.0",
    c: [
      described("Library", field("name", "EString", false), field("writers", "Writer", true, -1, list),
        field("books", "Book", true, -1, { ...list, ek: ["isbn"] })),
      described("Writer", field("name", "EString", false)),
      described("Book", field("title", "EString", false), field("isbn", "EString", false), field("pages", "EInt", false),
        field("category", "BookCategory", false), field("author", "Writer", true)),
    ],
    a: [],
  };
}

/** How often a page's worker asked the server for its project's schema. */
let schemasAsked = 0;

/** Librarian for one user, in a browser context of its own. */
async function librarian(user: string): Promise<Page> {
  const context = await browser!.newContext({ viewport: { width: 1200, height: 800 } });
  await context.route("**/conformanceSchema", async (route) => {
    schemasAsked++;
    const response = await route.fetch();
    await route.fulfill({ response, json: { ...await response.json(), schema: librarySchema() } });
  });
  const page = await context.newPage();
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto(PAGE);
  await page.evaluate(([sources, name]) =>
    (window as unknown as { harness: { start(s: unknown, u: string): Promise<void> } }).harness.start(sources, name), [{
    ecore: librarianText("model/versions/2.0.0/library.ecore"),
    vernacular: librarianText("model/library.vernacular"),
    properties: librarianText("model/library.properties"),
  }, user] as const);
  assert.deepEqual(errors, []);
  return page;
}

const titles = (page: Page) => page.evaluate(() => (window as unknown as { harness: { titles(): string[] } }).harness.titles());
const status = (page: Page) => page.locator("vn-app >> [role=status].line");

async function file(page: Page, item: string): Promise<void> {
  await page.getByRole("menuitem", { name: "File" }).click();
  await page.getByRole("menuitem", { name: item, exact: true }).click();
}

async function said(page: Page, text: RegExp): Promise<void> {
  await status(page).filter({ hasText: text }).waitFor({ timeout: 60_000 }).catch(async () => {
    throw new Error(`Waiting for ${text}; the status line says "${await status(page).textContent()}"`);
  });
}

async function retitle(page: Page, from: string, to: string): Promise<void> {
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.getByRole("treeitem", { name: from[0], exact: true }).click();
  await page.getByRole("gridcell", { name: `${from} by Austen` }).click();
  const field = page.getByRole("textbox", { name: "Title" });
  await field.fill(to);
  await field.press("Tab");
}

/** Adds a book through New Book on the first of the Holdings tab's partitions. */
async function addBook(page: Page, title: string, isbn: string): Promise<void> {
  await page.getByRole("tab", { name: "Holdings" }).click();
  await page.locator("vn-navigator").getByRole("treeitem").first().click({ button: "right" });
  await page.getByRole("menuitem", { name: "New Book", exact: true }).click();
  const wizard = page.getByRole("dialog", { name: "New Book" });
  await wizard.getByRole("textbox", { name: "Title" }).fill(title);
  await wizard.getByRole("textbox", { name: "ISBN" }).fill(isbn);
  await wizard.getByRole("textbox", { name: "ISBN" }).press("Tab");
  await wizard.getByRole("button", { name: "Finish" }).click();
  await wizard.waitFor({ state: "hidden" });
}

async function commit(page: Page, message: string): Promise<void> {
  await file(page, "Commit…");
  const dialog = page.getByRole("dialog", { name: "Commit" });
  await dialog.getByRole("textbox", { name: "Message" }).fill(message);
  await dialog.getByRole("button", { name: "Commit" }).click();
  await said(page, /^Committed /);
}

/** Update; if it conflicts, keeps `keep` for every object in the conflict dialog. */
async function update(page: Page, keep?: "Mine" | "Theirs"): Promise<void> {
  await file(page, "Update");
  if (keep === undefined) {
    await said(page, /^Updated /);
    return;
  }
  const dialog = page.getByRole("dialog", { name: "Conflicts" });
  await dialog.waitFor({ timeout: 60_000 });
  await dialog.getByRole("button", { name: `Keep All ${keep}` }).click();
  await dialog.getByRole("button", { name: "Resolve" }).click();
  await said(page, /^Resolved the conflicts/);
}

test("two users share a library through a real Vellum server: Checkout, Commit, Update, and conflicts both ways", async () => {
  const ana = await librarian("ana");
  await ana.evaluate((uri) => (window as unknown as { harness: { share(u: string): Promise<void> } }).harness.share(uri), URI);
  // The project is Ana's; she lets Bob commit to it.
  await ana.evaluate((server) => (window as unknown as { harness: { grant(s: string, p: string, u: string): Promise<void> } })
    .harness.grant(server, "city", "bob"), `localhost:${VELLUM_PORT}`);

  // Bob checks the library out from the server.
  const bob = await librarian("bob");
  await file(bob, "Checkout…");
  const checkout = bob.getByRole("dialog", { name: "Checkout" });
  await checkout.getByRole("textbox", { name: "The model's address on the server" }).fill(URI);
  await checkout.getByRole("button", { name: "Checkout" }).click();
  await said(bob, /^Checked out city/);
  assert.deepEqual(await titles(bob), ["Emma", "Persuasion"]);

  // Ana commits a title; Bob's copy shows it is out of date until he updates.
  await retitle(ana, "Emma", "Emma, a novel");
  await commit(ana, "A longer title");
  await bob.getByText("city [trunk] (out of date)").waitFor({ timeout: 60_000 });
  assert.deepEqual(await titles(bob), ["Emma", "Persuasion"], "nothing changes by itself");
  await update(bob);
  assert.deepEqual(await titles(bob), ["Emma, a novel", "Persuasion"]);
  assert.equal(await bob.getByText("city [trunk] (out of date)").count(), 0);

  // Both retitle Persuasion; Bob's Update conflicts, shows both titles, and he keeps his.
  await retitle(ana, "Persuasion", "Ana's Persuasion");
  await commit(ana, "Ana's title");
  await retitle(bob, "Persuasion", "Bob's Persuasion");
  await file(bob, "Update");
  const dialog = bob.getByRole("dialog", { name: "Conflicts" });
  await dialog.waitFor({ timeout: 60_000 });
  const rows = await dialog.getByRole("row").allTextContents();
  assert.ok(rows.some((row) => row.includes("Bob's Persuasion") && row.includes("Ana's Persuasion")), rows.join(" | "));
  await dialog.getByRole("button", { name: "Keep All Mine" }).click();
  await dialog.getByRole("button", { name: "Resolve" }).click();
  await said(bob, /^Resolved the conflicts/);
  await commit(bob, "Bob's title wins");
  await update(ana);
  assert.deepEqual(await titles(ana), ["Emma, a novel", "Bob's Persuasion"]);

  // Again, and this time Ana keeps Bob's.
  await retitle(bob, "Emma, a novel", "Bob's Emma");
  await commit(bob, "Bob's Emma");
  await retitle(ana, "Emma, a novel", "Ana's Emma");
  await update(ana, "Theirs");
  assert.deepEqual(await titles(ana), ["Bob's Emma", "Bob's Persuasion"]);

  // Both add a book with the same ISBN: the server's merge has no conflict, but Bob is asked which to keep, and keeps his.
  await addBook(ana, "Sanditon", "9780140431025");
  await commit(ana, "Ana's Sanditon");
  await addBook(bob, "Sanditon, unfinished", "9780140431025");
  await file(bob, "Update");
  const keys = bob.getByRole("dialog", { name: "Duplicate Keys" });
  await keys.waitFor({ timeout: 60_000 });
  await keys.getByRole("combobox", { name: "Keep for 9780140431025" }).selectOption("Mine");
  await keys.getByRole("button", { name: "Resolve" }).click();
  await said(bob, /^Resolved the conflicts/);
  assert.deepEqual((await titles(bob)).slice(2), ["Sanditon, unfinished"]);
  await commit(bob, "One Sanditon");
  await update(ana);
  assert.deepEqual((await titles(ana)).slice(2), ["Sanditon, unfinished"]);

  // Again, each with something the other lacks: Bob combines them, with his title, and Ana gets one book with both.
  await addBook(ana, "Lady Susan", "9780140431026");
  const pages = ana.locator("vn-form").getByLabel("Pages").and(ana.locator("input")); // New Book selects the book it made
  await ana.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  await pages.fill("104");
  await pages.press("Tab");
  await commit(ana, "Ana's Lady Susan");
  await addBook(bob, "Lady Susan (Bob's)", "9780140431026");
  await file(bob, "Update");
  await keys.waitFor({ timeout: 60_000 });
  await keys.getByRole("combobox", { name: "Keep for 9780140431026" }).selectOption("Combine");
  await keys.getByRole("combobox", { name: "Take Title for 9780140431026" }).selectOption("Mine");
  await keys.getByRole("button", { name: "Resolve" }).click();
  await said(bob, /^Resolved the conflicts/);
  assert.deepEqual((await titles(bob)).slice(3), ["Lady Susan (Bob's)"]);
  await commit(bob, "One Lady Susan");
  await update(ana);
  assert.deepEqual((await titles(ana)).slice(3), ["Lady Susan (Bob's)"]);
  await ana.getByRole("tab", { name: "Holdings" }).click();
  await ana.getByRole("treeitem", { name: "L", exact: true }).click();
  await ana.getByRole("gridcell", { name: "Lady Susan (Bob's)" }).first().click();
  await ana.locator("vn-form").getByRole("tab", { name: "Details" }).click();
  assert.equal(await pages.inputValue(), "104");
  assert.ok(schemasAsked > 0, "the workers knew the books' key");
});

/** The built Librarian for one user, in a browser context of its own; `vellum` names its server. */
async function builtLibrarian(query = ""): Promise<Page> {
  const context = await browser!.newContext({ viewport: { width: 1200, height: 800 } });
  const page = await context.newPage();
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto(`${LIBRARIAN}/${query}`);
  await page.waitForFunction(() => "librarian" in window || document.body.textContent?.startsWith("Librarian couldn't"));
  assert.deepEqual(errors, []);
  return page;
}

async function signIn(page: Page, user: string): Promise<void> {
  const dialog = page.getByRole("dialog", { name: `Sign in to ${SERVER}` });
  await dialog.waitFor({ timeout: 60_000 });
  await dialog.getByRole("textbox", { name: "User" }).fill(user);
  await dialog.getByLabel("Password").fill(user);
  await dialog.getByRole("button", { name: "Sign In" }).click();
}

test("Librarian names a Vellum server with ?vellum=, keeps it, and saves its library on the server for another user", async () => {
  const ana = await builtLibrarian(`?vellum=http://${SERVER}`);
  await file(ana, "Save On Server…");
  const save = ana.getByRole("dialog", { name: "Save On Server" });
  const address = save.getByRole("textbox", { name: "The new model's address on the server" });
  assert.equal(await address.inputValue(), `vellum://${SERVER}/`, "the address starts with Librarian's server");
  await address.fill(`vellum://${SERVER}/branch/branch`);
  await save.getByRole("button", { name: "Save On Server" }).click();
  await signIn(ana, "ana");
  await said(ana, /^Saved City on the server as branch/);
  await ana.getByRole("menuitem", { name: "File" }).click();
  assert.ok(await ana.getByRole("menuitem", { name: "Commit…" }).isVisible());
  await ana.keyboard.press("Escape");

  // The project is Ana's; she lets Bob commit to it.
  const client = VellumClient.open(`http://${SERVER}`);
  await client.login("ana", "ana");
  await client.acl.grant("branch", "bob", "WRITER");

  // Bob's Librarian keeps the server it was given once, from one visit to the next, and checks the library out.
  const bob = await builtLibrarian(`?vellum=http://${SERVER}`);
  await bob.goto(`${LIBRARIAN}/`);
  await bob.waitForFunction(() => "librarian" in window);
  await file(bob, "Checkout…");
  const checkout = bob.getByRole("dialog", { name: "Checkout" });
  await checkout.getByRole("textbox", { name: "The model's address on the server" }).fill(`vellum://${SERVER}/branch/branch`);
  await checkout.getByRole("button", { name: "Checkout" }).click();
  await signIn(bob, "bob");
  await said(bob, /^Checked out branch/);
  await bob.getByRole("tab", { name: "Holdings" }).click();
  await bob.getByRole("treeitem", { name: "E", exact: true }).click();
  await bob.getByRole("gridcell", { name: /^Emma by/ }).waitFor();

  // Bob retitles Emma and commits; Ana updates, and her History tab says who changed it, and why.
  await bob.getByRole("gridcell", { name: /^Emma by/ }).click();
  const field = bob.getByRole("textbox", { name: "Title" });
  await field.fill("Emma, a novel");
  await field.press("Tab");
  await commit(bob, "The title page's title");
  await update(ana);
  await file(ana, "History");
  await ana.getByRole("checkbox", { name: "Whole model" }).check();
  const commits = ana.getByRole("grid", { name: "Commits" }).locator("tbody tr");
  await commits.nth(1).waitFor({ timeout: 60_000 });
  assert.equal(await commits.count(), 2);
  assert.match(await commits.nth(0).textContent() ?? "", /bob.*The title page's title$/);
  assert.match(await commits.nth(1).textContent() ?? "", /ana/);

  // The library as Ana saved it, read-only, with Librarian's own labels.
  await commits.nth(1).dblclick();
  const past = ana.getByRole("tabpanel", { name: /^branch as of / });
  await past.waitFor({ timeout: 60_000 });
  await past.getByRole("tab", { name: "Holdings" }).click();
  await past.getByRole("treeitem", { name: "E", exact: true }).click();
  await past.getByRole("gridcell", { name: "Emma by Jane Austen", exact: true }).click();
  assert.equal(await past.getByRole("status", { name: "Title" }).textContent(), "Emma");
  assert.equal(await past.getByRole("textbox", { name: "Title" }).count(), 0, "a past version is read-only");
  await ana.getByRole("button", { name: /^Close branch as of / }).click();

  await commits.nth(1).click();
  await ana.getByRole("button", { name: "Compare with Now" }).click();
  const changes = ana.getByRole("dialog", { name: "Changes since the commit" });
  await changes.waitFor({ timeout: 60_000 });
  const rows = await changes.getByRole("row").allTextContents();
  assert.ok(rows.includes("TitleEmmaEmma, a novel"), rows.join(" | "));
  await changes.getByRole("button", { name: "Close" }).click();
});

test("Librarian without a server offers no offline actions", async () => {
  const page = await builtLibrarian();
  await page.getByRole("menuitem", { name: "File" }).click();
  for (const name of ["Checkout…", "Save On Server…", "Commit…"]) {
    assert.equal(await page.getByRole("menuitem", { name, exact: true }).count(), 0, name);
  }
});

test("the History tab lists a real server's commits, opens one, and compares it with now", async () => {
  const uri = `vellum://${SERVER}/annex/annex`;
  const page = await librarian("ana");
  await page.evaluate((u) => (window as unknown as { harness: { share(u: string): Promise<void> } }).harness.share(u), uri);
  await retitle(page, "Emma", "Emma, a novel");
  await commit(page, "A longer title");
  await file(page, "History");
  const commits = page.getByRole("grid", { name: "Commits" }).locator("tbody tr");
  await commits.nth(1).waitFor({ timeout: 60_000 });
  await page.getByText("History of Emma, a novel by Austen on branch trunk", { exact: true }).waitFor();
  assert.equal(await commits.count(), 2);
  const latest = await commits.nth(0).textContent() ?? "";
  assert.match(latest, /ana/);
  assert.match(latest, /A longer title/);
  // the server records when it got a commit, since Vellum's browser client sends no time
  const year = String(new Date().getFullYear());
  assert.ok(latest.includes(year), latest);
  const first = await commits.nth(1).textContent() ?? "";
  assert.match(first, /ana.*Shared annex/);
  assert.ok(first.includes(year), first);

  await commits.nth(1).dblclick();
  const past = page.getByRole("tabpanel", { name: /^annex as of .*\d{4}/ });
  await past.waitFor({ timeout: 60_000 });
  await past.getByRole("tab", { name: "Holdings" }).click();
  await past.getByRole("treeitem", { name: "E", exact: true }).click();
  await past.getByRole("gridcell", { name: "Emma by Austen" }).waitFor();
  await page.getByRole("button", { name: /^Close annex as of/ }).click();

  await page.getByRole("button", { name: "Compare with Now" }).click();
  const dialog = page.getByRole("dialog", { name: "Changes since the commit" });
  await dialog.waitFor({ timeout: 60_000 });
  const rows = await dialog.getByRole("row").allTextContents();
  assert.ok(rows.includes("TitleEmmaEmma, a novel"), rows.join(" | "));
  await dialog.getByRole("button", { name: "Close" }).click();
});

test("New, Switch and Merge Branch on a real server, with a conflict, a branch from a past commit, and no server", async () => {
  const uri = `vellum://${SERVER}/wing/wing`;
  const page = await librarian("ana");
  await page.evaluate((u) => (window as unknown as { harness: { share(u: string): Promise<void> } }).harness.share(u), uri);
  await page.getByText("wing [trunk]", { exact: true }).waitFor();
  await file(page, "Switch Branch…");
  await said(page, /^wing has no other branch/);

  // A new branch leaves what isn't committed behind, and says so.
  await retitle(page, "Emma", "Emma on trunk");
  await file(page, "New Branch…");
  const name = page.getByRole("dialog", { name: "New Branch" });
  await name.getByText("Your uncommitted changes stay on trunk.").waitFor();
  await check(page, "New Branch");
  await name.getByRole("textbox", { name: "Name of the new branch from trunk" }).fill("draft 1");
  await name.getByRole("button", { name: "New Branch" }).click();
  await said(page, /^A branch's name can't contain spaces/);
  await file(page, "New Branch…");
  await name.getByRole("textbox").fill("draft");
  await name.getByRole("button", { name: "New Branch" }).click();
  await said(page, /^wing is on draft$/);
  await page.getByText("wing [draft]", { exact: true }).waitFor();
  assert.deepEqual(await titles(page), ["Emma", "Persuasion"]);
  assert.equal(await page.locator("vn-table").getByRole("gridcell").count(), 0, "trunk's rows are gone");
  await retitle(page, "Emma", "Emma in the draft");
  await retitle(page, "Persuasion", "Persuasion in the draft");
  await commit(page, "The draft's titles");

  // Back on trunk, its change is still there, even with the server out of reach.
  await page.route(`http://${SERVER}/**`, (route) => route.abort());
  await file(page, "Switch Branch…");
  const choose = page.getByRole("dialog", { name: "Switch wing from draft to" });
  await check(page, "Switch Branch");
  await choose.getByRole("button", { name: "trunk" }).click();
  await said(page, /^wing is on trunk$/);
  assert.deepEqual(await titles(page), ["Emma on trunk", "Persuasion"]);
  await page.unroute(`http://${SERVER}/**`);
  await commit(page, "Trunk's title");

  // The merge conflicts over Emma; the user takes the draft's.
  await file(page, "Merge Branch…");
  await page.getByRole("dialog", { name: "Merge into wing on trunk" }).getByRole("button", { name: "draft" }).click();
  const conflicts = page.getByRole("dialog", { name: "Conflicts" });
  await conflicts.getByText("Changes on draft conflict with those on trunk in wing.").waitFor({ timeout: 60_000 });
  const rows = await conflicts.getByRole("row").allTextContents();
  assert.ok(rows.some((row) => row.includes("Emma on trunkEmma in the draft")), rows.join(" | "));
  await conflicts.getByRole("button", { name: "Keep All Theirs" }).click();
  await conflicts.getByRole("button", { name: "Resolve" }).click();
  await said(page, /^Resolved the conflicts/);
  assert.deepEqual(await titles(page), ["Emma in the draft", "Persuasion in the draft"]);
  await commit(page, "Merge the draft");

  // History names the branch and the merge, and starts a branch at the first commit.
  await file(page, "History");
  await page.getByRole("checkbox", { name: "Whole model" }).check();
  await page.getByText("History of wing on branch trunk", { exact: true }).waitFor();
  const commits = page.getByRole("grid", { name: "Commits" }).locator("tbody tr");
  await commits.nth(2).waitFor({ timeout: 60_000 });
  assert.match(await commits.nth(0).textContent() ?? "", /Merge the draftMerge$/);
  assert.match(await commits.nth(1).textContent() ?? "", /Trunk's title$/);
  await commits.nth(2).click();
  await check(page, "History with branches");
  await page.getByRole("button", { name: "New Branch from This Commit…" }).click();
  await name.getByRole("textbox", { name: /^Name of the new branch from trunk as of .*\d{4}/ }).fill("first");
  await name.getByRole("button", { name: "New Branch" }).click();
  await said(page, /^wing is on first$/);
  assert.deepEqual(await titles(page), ["Emma", "Persuasion"]);
  await page.getByText("History of wing on branch first", { exact: true }).waitFor();
  await file(page, "New Branch…");
  await name.getByRole("textbox").fill("draft");
  await name.getByRole("button", { name: "New Branch" }).click();
  await said(page, /already has a branch named draft/);
  await page.getByText("wing [first]", { exact: true }).waitFor();
});
