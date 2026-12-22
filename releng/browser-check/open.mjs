// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Opens a generated browser application, built into the folder given, in Chromium through web/'s Playwright, and
// checks that it starts, makes and saves its document in the browser's private file system, keeps a change made to
// it, and opens it again on the next visit, with no errors on the page and no missing files.
//
//   node releng/browser-check/open.mjs <dist> [screenshot.png]
import { readFile } from "node:fs/promises";
import { createServer } from "node:http";
import { createRequire } from "node:module";
import { extname, join, normalize } from "node:path";

const [root, screenshot] = process.argv.slice(2);
if (root === undefined) {
  console.error("Give the folder the application is built into");
  process.exit(2);
}
const { chromium } = createRequire(new URL("../../web/package.json", import.meta.url))("playwright");

const TYPES = {
  ".html": "text/html", ".js": "text/javascript", ".css": "text/css", ".map": "application/json",
  ".ecore": "application/xml", ".vernacular": "application/xml", ".svg": "image/svg+xml", ".properties": "text/plain",
};
const server = createServer(async (request, response) => {
  let path = decodeURIComponent(new URL(request.url, "http://localhost").pathname);
  if (path.endsWith("/")) {
    path += "index.html";
  }
  try {
    const contents = await readFile(join(root, normalize(path)));
    response.writeHead(200, { "content-type": TYPES[extname(path)] ?? "application/octet-stream" }).end(contents);
  } catch {
    response.writeHead(404).end();
  }
});
await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
const url = `http://127.0.0.1:${server.address().port}/`;

const problems = [];
const browser = await chromium.launch();
try {
  const page = await browser.newPage();
  page.on("pageerror", (error) => problems.push(`error on the page: ${error.message}`));
  page.on("response", (response) => {
    // A page asks for its model files' translations beside them, library.properties, library_en.properties and the
    // like, which an application without translations doesn't have.
    if (response.status() === 404 && !/\/model\/[^/]+\.properties$/.test(response.url())) {
      problems.push(`missing: ${response.url()}`);
    }
  });

  const started = async () => {
    await page.waitForFunction(() => window.app?.model != null || document.body.textContent.includes("couldn't start"),
      null, { timeout: 60000 });
    const failure = await page.evaluate(() => (window.app?.model == null ? document.body.textContent : null));
    if (failure !== null) {
      throw new Error(failure.trim());
    }
  };

  await page.goto(url);
  await started();
  const first = await page.evaluate(async () => {
    const saved = async () => {
      try {
        await (await navigator.storage.getDirectory()).getFileHandle("Library.library");
        return true;
      } catch {
        return false;
      }
    };
    const model = window.app.model;
    const root = model.root;
    const wasSaved = await saved();
    model.set(root, root.eClass().getEStructuralFeature("name"), "Checked in CI");
    await window.app.run("save");
    return { uri: model.uri, rootClass: root.eClass().name, wasSaved, title: document.title };
  });
  console.log(`Started at ${url}: ${first.title}, ${first.uri}, a ${first.rootClass}.`);
  if (first.uri !== "opfs:/Library.library" || first.rootClass !== "Library" || !first.wasSaved) {
    problems.push(`the first visit should make and save opfs:/Library.library, a Library: ${JSON.stringify(first)}`);
  }
  if (screenshot !== undefined) {
    await page.screenshot({ path: screenshot });
  }

  await page.reload();
  await started();
  const name = await page.evaluate(() => {
    const root = window.app.model.root;
    return root.eGet(root.eClass().getEStructuralFeature("name"));
  });
  console.log(`Opened again: the library is named "${name}".`);
  if (name !== "Checked in CI") {
    problems.push(`the next visit should open the saved library, named "Checked in CI", not "${name}"`);
  }
} finally {
  await browser.close();
  server.close();
}
if (problems.length > 0) {
  console.error(problems.join("\n"));
  process.exit(1);
}
console.log("Librarian's generated browser application starts, saves and opens its document again in Chromium.");
