// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Builds the harness for the browser and opens it in Chromium with Librarian loaded.
import { fileURLToPath } from "node:url";
import { build, type Plugin } from "esbuild";
import { chromium, type Browser, type BrowserContext, type Page } from "playwright";
import { librarianText } from "../fixtures.ts";
import { MADE_UP } from "../made-up.ts";

const web = fileURLToPath(new URL("../../", import.meta.url));
/** elkjs's worker, served at /elk-worker.js, where the harness lays diagrams out. */
const elkWorker = fileURLToPath(new URL("../../node_modules/elkjs/lib/elk-worker.min.js", import.meta.url));
/** Bindery's icons, served at /icons/, where the offline harness says they are. */
const icons = fileURLToPath(new URL("../../node_modules/@humanfactor/bindery-web/icons/", import.meta.url));

// Bindery's web packages are linked by path, so their imports would look in the Bindery checkout, which has no packages
// installed in CI, or has its own copies: send them to this package's, as test/dedupe.ts does under Node.
const dedupe: Plugin = {
  name: "dedupe",
  setup(on) {
    on.onResolve({ filter: /^@(emf-sapwood|emf-vellum|humanfactor\/bindery-web)/ }, (args) =>
      args.pluginData === dedupe ? undefined : on.resolve(args.path, { resolveDir: web, kind: args.kind, pluginData: dedupe }));
  },
};

const bundles = new Map<string, Promise<string>>();

/** A script beside this one, bundled for the page. */
export function bundled(name: string): Promise<string> {
  let bundle = bundles.get(name);
  bundle ??= build({
    entryPoints: [fileURLToPath(new URL(name, import.meta.url))],
    bundle: true,
    write: false,
    format: "iife",
    target: "chrome120",
    plugins: [dedupe],
    logLevel: "silent",
  }).then((result) => result.outputFiles[0].text);
  bundles.set(name, bundle);
  return bundle;
}

let browser: Promise<Browser> | null = null;

/** A context of the browser the tests share, of its own. */
export async function newContext(): Promise<BrowserContext> {
  browser ??= chromium.launch();
  return (await browser).newContext({ viewport: { width: 1200, height: 800 } });
}

/** A page with Librarian open in <vn-app>: on a file, or with `offline`, on a stand-in server; in another tab of the
 * browser of `beside`, if given; with `madeUp`, in the made-up language. */
export async function librarianPage(options: { offline?: boolean; beside?: Page; madeUp?: boolean } = {}): Promise<Page> {
  const page = await (options.beside?.context() ?? await newContext()).newPage();
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  // Served from a routed localhost address, a secure context, so the page has crypto.subtle as a real app would.
  const script = await bundled("harness.ts");
  await page.route("http://localhost/**", (route) => route.request().url().endsWith("/harness.js")
    ? route.fulfill({ contentType: "text/javascript; charset=utf-8", body: script })
    : route.request().url().endsWith("/elk-worker.js")
    ? route.fulfill({ contentType: "text/javascript; charset=utf-8", path: elkWorker })
    : /\/icons\/[a-z_-]+\.svg$/.test(route.request().url())
    ? route.fulfill({ contentType: "image/svg+xml", path: icons + route.request().url().split("/icons/")[1] })
    : route.fulfill({ contentType: "text/html; charset=utf-8",
      body: `<!DOCTYPE html><html lang="${options.madeUp ? MADE_UP : "en"}">` + "<head><title>Librarian</title><script src=\"/harness.js\"></script></head><body></body></html>" }));
  await page.goto("http://localhost/");
  if (errors.length > 0) {
    throw new Error(errors.join("\n"));
  }
  await page.evaluate(([sources, offline]) => (window as unknown as { harness: { start(s: unknown, o: unknown): Promise<void> } })
    .harness.start(sources, offline), [{
    ecore: librarianText("model/versions/2.0.0/library.ecore"),
    vernacular: librarianText("model/library.vernacular"),
    properties: librarianText("model/library.properties"),
  }, { offline: options.offline, madeUp: options.madeUp }] as const);
  if (errors.length > 0) {
    throw new Error(errors.join("\n"));
  }
  return page;
}

export async function closeBrowser(): Promise<void> {
  if (browser !== null) {
    await (await browser).close();
    browser = null;
  }
}
