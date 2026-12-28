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
import { cpSync, mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { build } from "esbuild";
import { buildApplication, dedupe } from "../build.mjs";

const here = fileURLToPath(new URL(".", import.meta.url));
const web = fileURLToPath(new URL("../../", import.meta.url));
const out = process.argv[2] ?? `${here}dist`;

await buildApplication({ here, name: "librarian", bundle: "com.humanfactor.emf.vernacular.examples.library", out });
// For working on a Vellum server: the worker that runs Vellum's merge engine, the engine's three bundles, and
// Bindery's icons for the File menu and the overlays.
await build({
  entryPoints: [`${web}src/vellum-worker.ts`],
  outfile: `${out}/vellum-worker.js`,
  bundle: true,
  format: "iife",
  target: "chrome120",
  plugins: [dedupe],
  logLevel: "warning",
});
const engine = `${web}node_modules/@emf-vellum/engine/bundles/`;
mkdirSync(`${out}/engine`);
cpSync(`${engine}engine-bootstrap.bundle.js`, `${out}/engine/bootstrap.js`);
cpSync(`${engine}engine-jre-emulation.bundle.js`, `${out}/engine/jre.js`);
cpSync(`${engine}engine-app.bundle.js`, `${out}/engine/app.js`);
cpSync(`${web}node_modules/@humanfactor/bindery-web/icons`, `${out}/icons`, { recursive: true });
console.log(`Librarian is in ${out}`);
