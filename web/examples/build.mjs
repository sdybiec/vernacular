// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// What both examples' builds do: bundle the application's script with one copy of Sapwood, and put its page, elkjs's
// worker and the desktop example's model folder beside it.
import { cpSync, mkdirSync, rmSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { build } from "esbuild";

const web = fileURLToPath(new URL("../", import.meta.url));

// Bindery's web package is linked by path and has its own copy of Sapwood: send every Sapwood import to web/'s copy.
export const dedupe = {
  name: "dedupe-sapwood",
  setup(on) {
    // One copy of each for the whole page, from web/: Sapwood tells model objects by class.
    on.onResolve({ filter: /^@(emf-sapwood\/|emf-vellum\/|humanfactor\/bindery-web)/ }, (args) =>
      args.pluginData === dedupe ? undefined : on.resolve(args.path, { resolveDir: web, kind: args.kind, pluginData: dedupe }));
  },
};

/** Builds an example's application into `out`, emptied first: `name` is its script's, and `bundle` its model bundle's. */
export async function buildApplication({ here, name, bundle, out }) {
  rmSync(out, { recursive: true, force: true });
  mkdirSync(out, { recursive: true });
  await build({
    entryPoints: [`${here}main.ts`],
    outdir: out,
    entryNames: name,
    chunkNames: "chunks/[name]-[hash]",
    bundle: true,
    splitting: true,
    format: "esm",
    target: "chrome120",
    sourcemap: true,
    plugins: [dedupe],
    logLevel: "warning",
  });
  cpSync(`${here}index.html`, `${out}/index.html`);
  cpSync(fileURLToPath(import.meta.resolve("elkjs/lib/elk-worker.min.js")), `${out}/elk-worker.js`);
  cpSync(`${web}../examples/${bundle}/model`, `${out}/model`, { recursive: true });
}
