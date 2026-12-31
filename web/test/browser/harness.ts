// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The page the user interface tests drive in Chromium: Librarian in <vn-app>, on Bindery's XMI engine in memory.
import { create, MemoryURIHandler, type EClass, type EObject, type EPackage } from "@emf-sapwood/core";
import { AddCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { elkEngine, setDefaultLayoutEngine } from "../../src/diagram-layout.ts";
import { loadEcore } from "../../src/metamodels.ts";
import { loadVernacularFiles, readVernacularFile, registerValidVernacularFiles } from "../../src/file.ts";
import { preference, Preferences } from "../../src/preferences.ts";
import { Validator } from "../../src/validation.ts";
import { setOfflineIcons } from "../../src/offline.ts";
import { AppElement } from "../../src/ui/index.ts";
import { StandInServer } from "./stand-in-server.ts";
import { librarianBehavior, librarianInteraction } from "../../examples/librarian/behavior.ts";
import { Behavior } from "../../src/behavior.ts";
import type { FormElement, TableElement } from "../../src/ui/index.ts";
import { registerTexts, useLanguage } from "../../src/texts.ts";
import { ENGLISH } from "../../src/texts/en.ts";
import { MADE_UP, madeUp } from "../made-up.ts";
import { club } from "../club.ts";
import { reading } from "../reading.ts";
import { people } from "../people.ts";

export interface Sources {
  readonly ecore: string;
  readonly vernacular: string;
  readonly properties: string;
}

let server: StandInServer | null = null;
const OFFLINE_URI = "server:/City.library";

/** Starts Librarian on a file, or, with `offline`, on the stand-in server, with Bindery's icons served at /icons/. */
async function start(sources: Sources, options: { offline?: boolean; madeUp?: boolean } = {}): Promise<void> {
  if (options.madeUp) {
    registerTexts(MADE_UP, Object.fromEntries(Object.entries(ENGLISH).map(([key, text]) => [key, madeUp(text)])));
    await useLanguage();
  }
  // Diagrams are laid out in elkjs's worker, as an application serving it would.
  setDefaultLayoutEngine(elkEngine({ workerUrl: "/elk-worker.js" }));
  const [ePackage] = await loadEcore([{ uri: "mem:/model/versions/2.0.0/library.ecore", contents: sources.ecore }]);
  await loadVernacularFiles(ePackage, {
    uri: "mem:/model/library.vernacular",
    contents: sources.vernacular,
    translations: [sources.properties],
  });
  // Librarian's behavior in code, as the example app's and the Java example's.
  const behavior = librarianBehavior(ePackage);
  behavior.install();
  const make = (name: string, values: Record<string, unknown>) => {
    const object = create(ePackage.getEClassifier(name) as never);
    for (const [feature, value] of Object.entries(values)) {
      object.eSet(feature, value);
    }
    return object;
  };
  const add = (owner: EObject, feature: string, object: EObject) => (owner.eGet(feature) as { add(o: EObject): void }).add(object);
  const root = make("Library", { name: "City Library" });
  const austen = make("Writer", { name: "Austen" });
  add(root, "writers", austen);
  add(root, "writers", make("Writer", { name: "Darwin" }));
  const emma = make("Book", { title: "Emma", author: austen, isbn: "9780141439587", pages: 474 });
  add(root, "books", emma);
  add(root, "books", make("Book", { title: "Persuasion", author: austen, isbn: "123" }));
  add(root, "books", make("Book", { title: "Evolution" }));

  const engines = new EDocumentEngines();
  const files = new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") });
  engines.register(files);
  if (options.offline) {
    server = new StandInServer(files);
    engines.register(server);
    setOfflineIcons("/icons/");
  }
  const app = document.createElement("vn-app") as AppElement;
  app.style.height = "100vh";
  app.engines = engines;
  app.customizations = { validator: Validator.fromAnnotations([ePackage]), behavior, interaction: librarianInteraction(ePackage) };
  app.newRoot = () => make("Library", { name: "New Library" });
  document.body.style.margin = "0";
  document.body.append(app);
  app.offline = options.offline === true;
  await app.create(options.offline ? OFFLINE_URI : "mem:/City.library", root);
  Object.assign(window, { app, ePackage });
}

/** Adds 300 books called Volume 001 and on, and 300 writers called Writer 001 and on, each of whom wrote one. */
function addMany(): void {
  const { app, ePackage } = window as unknown as { app: AppElement; ePackage: EPackage };
  const model = app.model!;
  const make = (type: string, feature: string, name: string) => {
    const made = create(ePackage.getEClassifier(type) as EClass);
    made.eSet(feature, name);
    return made;
  };
  const numbers = Array.from({ length: 300 }, (_, i) => String(i + 1).padStart(3, "0"));
  const writers = numbers.map((number) => make("Writer", "name", `Writer ${number}`));
  const books = numbers.map((number, i) => {
    const book = make("Book", "title", `Volume ${number}`);
    book.eSet("author", writers[i]);
    return book;
  });
  for (const [feature, objects] of [["writers", writers], ["books", books]] as const) {
    model.execute(new AddCommand(model.document.editingDomain, model.root, model.root.eClass().getEStructuralFeature(feature)!, objects));
  }
}

/** Registers what is right in Librarian's model file as changed while the app is open; returns its mistakes. */
async function settings(sources: Sources): Promise<string[]> {
  const { ePackage } = window as unknown as { ePackage: EPackage };
  const uri = "mem:/model/library.vernacular";
  const model = await readVernacularFile({ uri, contents: sources.vernacular });
  return registerValidVernacularFiles(ePackage, [{ model, uri, translations: [sources.properties] }])
    .problems.map((each) => each.message);
}

/** A book's value, read from the model, for checking what the user interface did. */
function bookValue(title: string, feature: string): unknown {
  const app = (window as unknown as { app: AppElement }).app;
  const books = [...(app.model!.root.eGet("books") as Iterable<EObject>)];
  const book = books.find((each) => each.eGet("title") === title);
  const value = book?.eGet(feature);
  return value === null || value === undefined ? null : app.model!.presentation.text(value);
}

/**
 * Gives the open document an importer of writers, one name a line, and exporters of the books' titles: one, or two
 * so File > Export asks which.
 */
function addTransfers(exporters: number): void {
  const app = (window as unknown as { app: AppElement }).app;
  const model = app.model!;
  const ePackage = model.root.eClass().ePackage!;
  const writer = ePackage.getEClassifier("Writer") as EClass;
  model.addImporter({
    name: "Writers, one a line",
    extensions: ["txt"],
    async read(document, source) {
      const names = (await source.text()).split("\n").map((line) => line.trim()).filter((line) => line !== "");
      if (names.length === 0) {
        return null;
      }
      const writers = names.map((name) => {
        const made = create(writer);
        made.eSet("name", name);
        return made;
      });
      return new AddCommand(document.document.editingDomain, document.root,
        document.root.eClass().getEStructuralFeature("writers")!, writers);
    },
  });
  const titles = () => [...(model.root.eGet("books") as Iterable<EObject>)].map((book) => String(book.eGet("title")));
  model.addExporter({ name: "Titles as text", extensions: ["txt"], write: () => titles().join("\n") });
  if (exporters > 1) {
    model.addExporter({ name: "Titles as CSV", extensions: ["csv"], mediaType: "text/csv", write: () => `title\n${titles().join("\n")}` });
  }
}

/** Declares preferences on a page of their own, beside the file's one without a category. */
function declarePreferences(): void {
  Preferences.default.declare(preference("pageSize", "integer", "20", "Books a page", "Lists"));
  Preferences.default.declare(preference("sortBy", "choice", null, "Sort by", "Lists", ["title", "author"]));
}

/** A preference's value, and what local storage keeps for the app. */
function preferenceState(name: string): { value: unknown; stored: unknown } {
  const text = localStorage.getItem("vernacular.preferences:/");
  return { value: Preferences.default.get(name), stored: text === null ? null : JSON.parse(text) };
}

/** The stand-in server announces a newer version, in which another user retitled a book if `title` is given. */
function serverChanges(title?: string, theirs?: string): void {
  const state = server!.states.get(OFFLINE_URI)!;
  state.incoming = title === undefined ? null : { title, theirs: theirs! };
  state.outOfDate = true;
  for (const listener of state.listeners) {
    listener.serverChanged?.((window as unknown as { app: AppElement }).app.model!.document);
  }
}

/** What the stand-in server received: the commits' messages. */
function serverCommits(): readonly string[] {
  return server!.states.get(OFFLINE_URI)!.commits;
}

/** Makes a class's feature never editable, through the document's Behavior, as an application's rule would. */
function lock(className: string, feature: string): void {
  const app = (window as unknown as { app: AppElement }).app;
  const type = app.model!.root.eClass().ePackage!.getEClassifier(className) as EClass;
  Behavior.of(type)!.editable(type.getEStructuralFeature(feature)!, () => false);
}

/**
 * Puts a form on a club's team in place of Librarian, for many-valued fields: members picked from Ann, Bob and Cy (one
 * to three, starting with Ann), days picked from MONDAY and FRIDAY, and scores typed as numbers.
 */
async function showTeam(): Promise<void> {
  const made = await club();
  document.body.replaceChildren();
  const form = document.createElement("vn-form") as FormElement;
  form.model = made.document;
  form.object = made.team;
  document.body.append(form);
  const text = (feature: string) => {
    const value = made.team.eGet(feature) as Iterable<unknown>;
    return [...value].map((each) => each !== null && typeof each === "object" && "eClass" in each
      ? String((each as EObject).eGet("name")) : String(each));
  };
  Object.assign(window, { club: { document: made.document, values: text } });
}

/** Puts a form on a reading list, which mixes books and recordings in one order, in place of Librarian. */
async function showReading(ecore: string): Promise<void> {
  const made = await reading(ecore);
  document.body.replaceChildren();
  const form = document.createElement("vn-form") as FormElement;
  form.model = made.document;
  form.object = made.list;
  document.body.append(form);
  Object.assign(window, { reading: { document: made.document, contents: made.contents } });
}

/** Puts a table of a town's people, and a form on Ann, in place of Librarian, for values nobody knows and yes or no. */
async function showPeople(): Promise<void> {
  const made = await people();
  document.body.replaceChildren();
  const table = document.createElement("vn-table") as TableElement;
  const form = document.createElement("vn-form") as FormElement;
  document.body.append(table, form);
  table.model = made.document;
  table.show([made.ann, made.bob], "People");
  form.model = made.document;
  form.object = made.ann;
  Object.assign(window, { town: (name: string) => (made.ann.eIsSet(name) ? made.ann.eGet(name) : "unknown") });
}

/** Opens a second, empty library in the same page, in place of the first. */
async function openOther(): Promise<void> {
  const { app, ePackage } = window as unknown as { app: AppElement; ePackage: EPackage };
  const root = create(ePackage.getEClassifier("Library") as EClass);
  root.eSet("name", "Branch Library");
  await app.create("mem:/Branch.library", root);
}

Object.assign(window, { harness: { addMany, openOther, start, settings, bookValue, lock, addTransfers, declarePreferences, preferenceState, serverChanges, serverCommits, showPeople, showReading, showTeam } });
