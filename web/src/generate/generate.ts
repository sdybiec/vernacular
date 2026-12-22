// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Writes a browser application for a model, as Generate Browser Application does in Eclipse and ModelForge does in
// Maven: the same files, from the same templates.
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { basename, dirname, isAbsolute, join, relative, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";
import type { ApplicationModel } from "./model.ts";
import { desktopProjectDirectory, packages, presentationFile, problems as settingProblems, rootClass, values } from "./names.ts";
import { starterFile } from "./starter.ts";
import { parseFiles, parseVersions, render } from "./template.ts";

/** Where the application goes, and where to find what it reads. */
export interface GenerateOptions {
  /** The application's folder. */
  readonly out: string;
  /** The folder the GenModel's projects are in, where the desktop application's model files may be; none to skip it. */
  readonly workspace?: string;
  /** The folder of the Vernacular model files to read, in place of the application's own or the desktop application's. */
  readonly modelFiles?: string;
  /** The templates' folder; by default the package's own. */
  readonly templates?: string;
}

/** What generating did. */
export interface GenerateResult {
  /** The files written, relative to the application's folder. */
  readonly written: readonly string[];
  /** The files left as they were, since they are written only once. */
  readonly kept: readonly string[];
  /** What the generator found wrong, which didn't stop it. */
  readonly problems: readonly string[];
}

/**
 * The templates' folder: `templates/browser` in the package as npm publishes it, or the codegen bundle's in the
 * repository, the one the Java generator reads.
 */
export function templatesFolder(): string {
  const published = fileURLToPath(new URL("../../templates/browser/", import.meta.url));
  if (existsSync(join(published, "files.txt"))) {
    return published;
  }
  return fileURLToPath(new URL(
    "../../../bundles/com.humanfactor.emf.vernacular.app.codegen/src/com/humanfactor/emf/vernacular/app/codegen/browser/",
    import.meta.url));
}

/**
 * Writes the browser application of a model.
 * @throws Error if the model has no root class, so nothing could be written
 */
export function generateBrowserApplication(model: ApplicationModel, options: GenerateOptions): GenerateResult {
  const found = settingProblems(model);
  if (rootClass(model) === null) {
    throw new Error(`No browser application was generated for ${model.modelName}: ${found.join(" ")}`);
  }
  const templates = options.templates ?? templatesFolder();
  const out = resolve(options.out);
  mkdirSync(out, { recursive: true });
  const written: string[] = [];
  const kept: string[] = [];
  const shown = packages(model);

  const holds = (folder: string): boolean => shown.every((pkg) => existsSync(join(folder, presentationFile(pkg))));
  const own = join(out, "model");
  const desktop = options.workspace === undefined || desktopProjectDirectory(model) === null ? null
    : join(resolve(options.workspace), desktopProjectDirectory(model)!, "model");
  let modelFiles: string;
  if (options.modelFiles !== undefined) {
    modelFiles = resolve(options.modelFiles);
  } else if (holds(own)) {
    modelFiles = own;
  } else if (desktop !== null && holds(desktop)) {
    modelFiles = desktop;
  } else {
    modelFiles = own;
    mkdirSync(own, { recursive: true });
    for (const pkg of shown) {
      const file = join(own, presentationFile(pkg));
      if (existsSync(file)) {
        kept.push(relative(out, file).split(sep).join("/"));
      } else {
        writeFileSync(file, starterFile(pkg));
        written.push(relative(out, file).split(sep).join("/"));
      }
    }
  }

  const from = (target: string, what: string): string => {
    const path = relative(out, target);
    if (isAbsolute(path) || /^[a-zA-Z]:/.test(path)) {
      found.push(`build.mjs names ${what} by its absolute location, ${target}, since it isn't beside the browser application.`);
      return target;
    }
    return path === "" ? "." : path.split(sep).join("/");
  };
  const ecoreSources = shown.map((pkg) => from(pkg.ecoreFile, `the Ecore file of ${pkg.ePackage.name}`));
  const vals = values(model, parseVersions(readFileSync(join(templates, "versions.properties"), "utf8")), basename(out),
    ecoreSources, from(modelFiles, "the Vernacular model files"));
  for (const file of parseFiles(readFileSync(join(templates, "files.txt"), "utf8"))) {
    const target = join(out, file.path);
    if (file.once && existsSync(target)) {
      kept.push(file.path);
      continue;
    }
    mkdirSync(dirname(target), { recursive: true });
    writeFileSync(target, render(readFileSync(join(templates, file.template), "utf8"), vals));
    written.push(file.path);
  }
  return { written, kept, problems: found };
}
