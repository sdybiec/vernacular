/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

// The page the real-server tests drive (server.test.ts): Librarian in <vn-app> with Bindery's browser Vellum engine on
// a real Vellum server, through VellumServers, signed in as the user the test names.
import { create, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines } from "@humanfactor/bindery-web";
import { loadEcore } from "../../src/metamodels.ts";
import { loadVernacularFiles } from "../../src/file.ts";
import { setOfflineIcons } from "../../src/offline.ts";
import { Validator } from "../../src/validation.ts";
import { VellumServers } from "../../src/vellum.ts";
import { AppElement } from "../../src/ui/index.ts";
import { librarianBehavior } from "../../examples/librarian/behavior.ts";

interface Sources {
  readonly ecore: string;
  readonly vernacular: string;
  readonly properties: string;
}

let servers: VellumServers;

function app(): AppElement {
  return (window as unknown as { app: AppElement }).app;
}

/** Starts Librarian with no document, signed in to Vellum servers as `user`. */
async function start(sources: Sources, user: string): Promise<void> {
  const [ePackage] = await loadEcore([{ uri: "mem:/model/versions/2.0.0/library.ecore", contents: sources.ecore }]);
  await loadVernacularFiles(ePackage, {
    uri: "mem:/model/library.vernacular",
    contents: sources.vernacular,
    translations: [sources.properties],
  });
  const behavior = librarianBehavior(ePackage);
  behavior.install();
  servers = new VellumServers({
    signIn: async () => ({ user, password: user }),
    engineScripts: ["/engine/bootstrap.js", "/engine/jre.js", "/engine/app.js"],
    worker: "/vellum-worker.js",
  });
  const engines = new EDocumentEngines();
  engines.register(servers.engine());
  setOfflineIcons("/icons/");
  const element = document.createElement("vn-app") as AppElement;
  element.engines = engines;
  element.customizations = { validator: Validator.fromAnnotations([ePackage]), behavior };
  element.offline = true;
  document.body.style.margin = "0";
  document.body.append(element);
  Object.assign(window, { app: element, ePackage });
}

/** Puts a new library with two books by Austen on the server at `uri`, shared at once. */
async function share(uri: string): Promise<void> {
  const ePackage = (window as unknown as { ePackage: { getEClassifier(name: string): unknown } }).ePackage;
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
  add(root, "books", make("Book", { title: "Emma", author: austen, isbn: "9780141439587", pages: 474 }));
  add(root, "books", make("Book", { title: "Persuasion", author: austen, isbn: "9780141439686", pages: 249 }));
  await app().create(uri, root);
}

/** Lets another user commit to a project, as its owner. */
async function grant(server: string, project: string, user: string): Promise<void> {
  await (await servers.client(server)).acl.grant(project, user, "WRITER");
}

/** The books' titles, in order. */
function titles(): string[] {
  return [...(app().model!.root.eGet("books") as Iterable<EObject>)].map((book) => String(book.eGet("title")));
}

Object.assign(window, { harness: { start, share, grant, titles } });
