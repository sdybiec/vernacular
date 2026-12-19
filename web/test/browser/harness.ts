// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The page the user interface tests drive in Chromium: Librarian in <vn-app>, on Bindery's XMI engine in memory.
import { create, MemoryURIHandler, type EClass, type EList, type EObject } from "@emf-sapwood/core";
import { SetCommand } from "@emf-sapwood/edit";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior } from "../../src/behavior.ts";
import { loadEcore } from "../../src/metamodels.ts";
import { loadVernacularFiles } from "../../src/file.ts";
import { Validator } from "../../src/validation.ts";
import { AppElement } from "../../src/ui/index.ts";

export interface Sources {
  readonly ecore: string;
  readonly vernacular: string;
  readonly properties: string;
}

async function start(sources: Sources): Promise<void> {
  const [ePackage] = await loadEcore([{ uri: "mem:/model/versions/2.0.0/library.ecore", contents: sources.ecore }]);
  await loadVernacularFiles(ePackage, {
    uri: "mem:/model/library.vernacular",
    contents: sources.vernacular,
    translations: [sources.properties],
  });
  // Librarian's behavior in code, as the Java example's: addBook(title) adds a book by the writer, a new book starts
  // out "Untitled", a book's author is chosen from the writers of its own library (a new book, not in one yet, is
  // offered those of the library it is made in), and a title loses the spaces around it.
  const writer = ePackage.getEClassifier("Writer") as EClass;
  const book = ePackage.getEClassifier("Book") as EClass;
  const title = book.getEStructuralFeature("title")!;
  const behavior = Behavior.create()
    .operation(writer.eOperations.get(0), (author, [text]) => {
      const added = create(book);
      ((author.eContainer() as EObject).eGet("books") as EList<EObject>).add(added);
      added.eSet(title, text);
      added.eSet("author", author);
      return null;
    })
    .initial(title, () => "Untitled")
    .choices(book.getEStructuralFeature("author")!, (changed, offered) =>
      offered.filter((each) => each === null || changed.eContainer() === null
        || (each as EObject).eContainer() === changed.eContainer()))
    .react(title, (domain, changed, change) => typeof change.newValue === "string"
        && change.newValue !== change.newValue.trim()
      ? new SetCommand(domain, changed, title, change.newValue.trim())
      : null);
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
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const app = document.createElement("vn-app") as AppElement;
  app.style.height = "100vh";
  app.engines = engines;
  app.customizations = { validator: Validator.fromAnnotations([ePackage]), behavior };
  app.newRoot = () => make("Library", { name: "New Library" });
  document.body.style.margin = "0";
  document.body.append(app);
  await app.create("mem:/City.library", root);
  Object.assign(window, { app, ePackage });
}

/** A book's value, read from the model, for checking what the user interface did. */
function bookValue(title: string, feature: string): unknown {
  const app = (window as unknown as { app: AppElement }).app;
  const books = [...(app.model!.root.eGet("books") as Iterable<EObject>)];
  const book = books.find((each) => each.eGet("title") === title);
  const value = book?.eGet(feature);
  return value === null || value === undefined ? null : app.model!.presentation.text(value);
}

Object.assign(window, { harness: { start, bookValue } });
