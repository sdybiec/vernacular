// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Builds Athenaeum for the browser into a folder of static files (dist/ unless one is given): the page, its script, the
// chunks the script loads only when needed (elkjs's API, when a diagram first opens), elkjs's worker, the desktop
// example's model folder, which the page reads at run time, and the small library it starts with.
import { cpSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { buildApplication } from "../build.mjs";

const here = fileURLToPath(new URL(".", import.meta.url));
const bundle = "com.humanfactor.emf.vernacular.examples.athenaeum.model";
const out = process.argv[2] ?? `${here}dist`;

await buildApplication({ here, name: "athenaeum", bundle, out });
cpSync(fileURLToPath(new URL(`../../../examples/${bundle}/data/small.athenaeum`, import.meta.url)), `${out}/small.athenaeum`);
console.log(`Athenaeum is in ${out}`);
