#!/usr/bin/env node
// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// vernacular-generate: writes a browser application from a .genmodel, or from .ecore files, without Java. It writes the
// same files as Generate Browser Application in Eclipse and ModelForge in Maven.
import { existsSync } from "node:fs";
import { basename, dirname, extname, join, resolve } from "node:path";
import { parseArgs } from "node:util";
import { generateBrowserApplication } from "./generate.ts";
import { readEcores, readGenModel, type ApplicationModel } from "./model.ts";
import { webProjectDirectory } from "./names.ts";

const USAGE = `Usage: vernacular-generate <model.genmodel | model.ecore ...> [options]

Writes a browser application for the model: src/main.ts, src/behavior.ts, build.mjs, index.html, package.json,
tsconfig.json, README.md and .gitignore, and a starter Vernacular model file where there is none to read.

  --out <folder>         the application's folder; with a .genmodel, by default its webProjectDirectory setting,
                         or the model project's folder followed by .web, in the workspace
  --workspace <folder>   the folder the GenModel's projects are in, for platform:/resource/ references and the desktop
                         application's model files; by default the folder above the model project's
  --model-files <folder> the folder of the Vernacular model files to read
  --set <key=value>      an application setting, as the GenModel's annotation would give it (rootClass, name,
                         extension, validation, webVellum, webCheckouts, ...); repeat for more
  --vellum               the same as --set webVellum=true
  --checkouts <folder>   the same as --set webCheckouts=<folder>
  --help                 this text`;

async function main(argv: readonly string[]): Promise<number> {
  const { values: options, positionals } = parseArgs({
    args: [...argv],
    allowPositionals: true,
    options: {
      out: { type: "string" },
      workspace: { type: "string" },
      "model-files": { type: "string" },
      set: { type: "string", multiple: true },
      vellum: { type: "boolean" },
      checkouts: { type: "string" },
      help: { type: "boolean" },
    },
  });
  if (options.help || positionals.length === 0) {
    console.log(USAGE);
    return options.help ? 0 : 2;
  }
  const settings = new Map<string, string>();
  for (const each of options.set ?? []) {
    const at = each.indexOf("=");
    if (at <= 0) {
      throw new Error(`--set takes key=value, not ${each}`);
    }
    settings.set(each.slice(0, at), each.slice(at + 1));
  }
  if (options.vellum) {
    settings.set("webVellum", "true");
  }
  if (options.checkouts !== undefined) {
    settings.set("webCheckouts", resolve(options.checkouts));
  }

  const genModels = positionals.filter((each) => extname(each) === ".genmodel");
  if (genModels.length > 1 || (genModels.length === 1 && positionals.length > 1)) {
    throw new Error("Give one .genmodel, or .ecore files");
  }
  let model: ApplicationModel;
  let workspace = options.workspace;
  if (genModels.length === 1) {
    const file = resolve(genModels[0]);
    model = await readGenModel(file, { workspace });
    workspace ??= guessWorkspace(file, model.modelProjectDirectory);
    model = { ...model, settings: new Map([...model.settings, ...settings]) };
  } else {
    model = await readEcores(positionals.map((each) => resolve(each)), settings);
  }
  let out = options.out;
  const project = webProjectDirectory(model);
  if (out === undefined) {
    if (workspace === undefined || project === null) {
      throw new Error(genModels.length === 1
        ? "Give --out or --workspace: the GenModel's project isn't in a folder named after it, so its workspace is unknown"
        : "Give --out: with .ecore files alone, the application's folder can't be worked out");
    }
    out = join(workspace, project);
  }
  const result = generateBrowserApplication(model, { out, workspace, modelFiles: options["model-files"] });
  for (const problem of result.problems) {
    console.warn(`warning: ${problem}`);
  }
  console.log(`Wrote ${result.written.join(", ")} in ${resolve(out)}`);
  if (result.kept.length > 0) {
    console.log(`Kept, as they are the application's own: ${result.kept.join(", ")}`);
  }
  return 0;
}

/** The folder above the model project's: the nearest folder up from the GenModel named after the project. */
function guessWorkspace(file: string, project: string | null): string | undefined {
  const name = project?.split("/").filter((each) => each !== "").pop();
  for (let folder = dirname(file); name !== undefined && folder !== dirname(folder); folder = dirname(folder)) {
    if (basename(folder) === name && existsSync(folder)) {
      return dirname(folder);
    }
  }
  return undefined;
}

main(process.argv.slice(2)).then(
  (code) => (process.exitCode = code),
  (error: unknown) => {
    console.error(`vernacular-generate: ${error instanceof Error ? error.message : String(error)}`);
    process.exitCode = 1;
  },
);
