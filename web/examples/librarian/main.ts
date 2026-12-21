// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Librarian in the browser: the desktop example's library.ecore, library.vernacular and translations, read from
// model/ beside the page, with libraries kept in the browser's private file system or in files the user picks. Books
// import from and export to CSV, as on the desktop, Edit > Find searches, and preferences are kept between visits.
import { create, type EClass, type EObject, type EPackage } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { elkEngine, loadEcore, loadVernacularFiles, setDefaultLayoutEngine, translationsBeside, Validator } from "../../src/index.ts";
import { AppElement } from "../../src/ui/index.ts";
import { librarianBehavior } from "./behavior.ts";
import { booksCsv } from "./books-csv.ts";

/** The library the app opens first, in the browser's private file system. */
export const LIBRARY = "opfs:/City.library";

async function text(url: URL): Promise<string> {
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`${url} isn't there (${response.status})`);
  }
  return response.text();
}

/** Reads Librarian's model and model file from `model/` relative to the page. */
export async function loadLibrarian(base: URL = new URL("model/", location.href)): Promise<EPackage> {
  const ecore = new URL("versions/2.0.0/library.ecore", base);
  const [ePackage] = await loadEcore([{ uri: ecore.href, contents: await text(ecore) }]);
  const vernacular = new URL("library.vernacular", base);
  await loadVernacularFiles(ePackage, {
    uri: vernacular.href,
    contents: await text(vernacular),
    translations: await translationsBeside(vernacular.href),
  });
  return ePackage;
}

function make(ePackage: EPackage, name: string, values: Record<string, unknown>): EObject {
  const object = create(ePackage.getEClassifier(name) as EClass);
  for (const [feature, value] of Object.entries(values)) {
    object.eSet(feature, value);
  }
  return object;
}

function add(owner: EObject, feature: string, object: EObject): EObject {
  (owner.eGet(feature) as { add(o: EObject): void }).add(object);
  return object;
}

/** A small library to start from, as the desktop's File > New makes one. */
export function sampleLibrary(ePackage: EPackage): EObject {
  const library = make(ePackage, "Library", { name: "City Library" });
  const austen = add(library, "writers", make(ePackage, "Writer", { name: "Jane Austen" }));
  const darwin = add(library, "writers", make(ePackage, "Writer", { name: "Charles Darwin" }));
  add(library, "books", make(ePackage, "Book", { title: "Emma", author: austen, isbn: "9780141439587", pages: 474 }));
  add(library, "books", make(ePackage, "Book", { title: "Persuasion", author: austen, isbn: "9780141439686" }));
  add(library, "books", make(ePackage, "Book", { title: "On the Origin of Species", author: darwin }));
  add(library, "books", make(ePackage, "Book", { title: "Beowulf" }));
  return library;
}

async function exists(name: string): Promise<boolean> {
  try {
    await (await navigator.storage.getDirectory()).getFileHandle(name);
    return true;
  } catch {
    return false;
  }
}

/** Starts Librarian in the page: opens the library in the private file system, or makes and saves the sample. */
export async function start(): Promise<AppElement> {
  const ePackage = await loadLibrarian();
  // Installed before any object is made or read, so writers count their books.
  const behavior = librarianBehavior(ePackage);
  behavior.install();
  // Diagrams are laid out in elkjs's worker, served beside the page, so a layout doesn't hold the page up.
  setDefaultLayoutEngine(elkEngine({ workerUrl: new URL("elk-worker.js", location.href) }));
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine());
  const app = document.createElement("vn-app") as AppElement;
  app.style.height = "100%";
  // Preferences, such as marking books without an author, kept in local storage under Librarian's own key.
  app.setAttribute("preferences-key", "librarian");
  app.engines = engines;
  const csv = booksCsv(ePackage);
  app.customizations = {
    validator: Validator.fromAnnotations([ePackage]),
    behavior,
    importers: [csv.importer],
    exporters: [csv.exporter],
  };
  app.newRoot = () => make(ePackage, "Library", { name: "New Library" });
  document.body.append(app);
  if (await exists(LIBRARY.slice("opfs:/".length))) {
    await app.open(LIBRARY);
  } else {
    await app.create(LIBRARY, sampleLibrary(ePackage));
    await app.run("save");
  }
  return app;
}

start().then(
  (app) => Object.assign(window, { librarian: app }),
  (error: unknown) => {
    document.body.textContent = `Librarian couldn't start: ${error instanceof Error ? error.message : String(error)}`;
    console.error(error);
  },
);
