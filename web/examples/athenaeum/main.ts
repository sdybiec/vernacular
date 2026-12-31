// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Athenaeum in the browser: the desktop example's four .ecore and .vernacular files, read from model/ beside the page, with
// the library kept in the browser's private file system or in files the user picks. The first visit starts with the small
// library beside the page.
import { create, type EClass, type EPackage } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { elkEngine, loadVernacularFiles, setDefaultLayoutEngine, translationsBeside, useLanguage, Validator } from "../../src/index.ts";
import { AppElement } from "../../src/ui/index.ts";
import { athenaeumBehavior, athenaeumInteraction, athenaeumRules, loadPackages, PACKAGES } from "./behavior.ts";

/** The library the app opens first, in the browser's private file system. */
export const LIBRARY = "opfs:/Town.athenaeum";

async function text(url: URL): Promise<string> {
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`${url} isn't there (${response.status})`);
  }
  return response.text();
}

/** Reads Athenaeum's packages and their model files from `model/` relative to the page. */
export async function loadAthenaeum(base: URL = new URL("model/", location.href)): Promise<EPackage[]> {
  const files = (extension: string) => PACKAGES.map((name) => new URL(`${name}.${extension}`, base));
  const ecores = files("ecore");
  const packages = await loadPackages(ecores.map((each) => each.href), await Promise.all(ecores.map(text)));
  for (const [i, file] of files("vernacular").entries()) {
    await loadVernacularFiles(packages[i], { uri: file.href, contents: await text(file), translations: await translationsBeside(file.href) });
  }
  return packages;
}

/** Puts the small library in the private file system, unless a library is there already. */
async function firstLibrary(): Promise<void> {
  const name = LIBRARY.slice("opfs:/".length);
  const folder = await navigator.storage.getDirectory();
  try {
    await folder.getFileHandle(name);
  } catch {
    const small = await text(new URL("small.athenaeum", location.href));
    const file = await (await folder.getFileHandle(name, { create: true })).createWritable();
    await file.write(small);
    await file.close();
  }
}

/** Starts Athenaeum in the page. */
export async function start(): Promise<AppElement> {
  // Waited for, so nothing shows in English first.
  await useLanguage();
  const packages = await loadAthenaeum();
  // Installed before any object is made or read, so that they compute their derived values.
  const behavior = athenaeumBehavior(packages);
  behavior.install();
  // Diagrams are laid out in elkjs's worker, served beside the page, so a layout doesn't hold the page up.
  setDefaultLayoutEngine(elkEngine({ workerUrl: new URL("elk-worker.js", location.href) }));
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine());
  const app = document.createElement("vn-app") as AppElement;
  app.style.height = "100%";
  app.setAttribute("preferences-key", "athenaeum");
  app.engines = engines;
  app.customizations = { validator: new Validator({ rules: athenaeumRules(packages) }), behavior, interaction: athenaeumInteraction(packages) };
  app.newRoot = () => {
    const library = create(packages[0].getEClassifier("Library") as EClass);
    library.eSet("name", "New Library");
    return library;
  };
  document.body.append(app);
  await firstLibrary();
  await app.open(LIBRARY);
  return app;
}

start().then(
  (app) => Object.assign(window, { athenaeum: app }),
  (error: unknown) => {
    document.body.textContent = `Athenaeum couldn't start: ${error instanceof Error ? error.message : String(error)}`;
    console.error(error);
  },
);
