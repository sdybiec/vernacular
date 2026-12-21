// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Builds Librarian for the browser into a folder of static files (dist/ unless one is given): the page, its script, the
// chunks the script loads only when needed (elkjs's API, when a diagram first opens), elkjs's worker, where diagrams
// are laid out, and the desktop example's model folder, which the page reads at run time.
import { cpSync, mkdirSync, rmSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { build } from "esbuild";

const here = fileURLToPath(new URL(".", import.meta.url));
const web = fileURLToPath(new URL("../../", import.meta.url));
const model = fileURLToPath(new URL("../../../examples/com.humanfactor.emf.vernacular.examples.library/model/", import.meta.url));
const out = process.argv[2] ?? `${here}dist`;

// Bindery's web package is linked by path and has its own copy of Sapwood: send every Sapwood import to web/'s copy.
const dedupe = {
  name: "dedupe-sapwood",
  setup(on) {
    on.onResolve({ filter: /^@emf-sapwood\// }, (args) =>
      args.pluginData === dedupe ? undefined : on.resolve(args.path, { resolveDir: web, kind: args.kind, pluginData: dedupe }));
  },
};

rmSync(out, { recursive: true, force: true });
mkdirSync(out, { recursive: true });
await build({
  entryPoints: [`${here}main.ts`],
  outdir: out,
  entryNames: "librarian",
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
cpSync(model, `${out}/model`, { recursive: true });
console.log(`Librarian is in ${out}`);
