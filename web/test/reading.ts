// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A shelf of works and a reading list that mixes them in one order, from the model the desktop's ReadingModel reads: its
// feature map `items` keeps `books` (at least one), `recordings` and `extras`, a book at most.
import { create, createFeatureMapEntry, MemoryURIHandler, type EClass, type EObject, type FeatureMap } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument } from "../src/document.ts";
import { loadEcore } from "../src/metamodels.ts";

/** Where the model is, from this folder. */
export const READING = "../../tests/com.humanfactor.emf.vernacular.validation.tests/src/com/humanfactor/emf/vernacular/validation/tests/reading.ecore";

let models = 0;

/** A fresh reading package from the model's text, with a document on a shelf and its list: Emma, Aida and Persuasion. */
export async function reading(ecore: string) {
  const nsURI = `http://example.org/reading-${++models}`;
  const [ePackage] = await loadEcore([{ uri: `mem:/reading${models}.ecore`, contents: ecore.replace("http://example.org/reading", nsURI) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const add = (owner: EObject, name: string, value: unknown) => (owner.eGet(name) as { add(o: unknown): void }).add(value);
  const root = create(eClass("Shelf"));
  const work = (type: string, title: string) => {
    const made = create(eClass(type));
    made.eSet("title", title);
    add(root, "works", made);
    return made;
  };
  const emma = work("Book", "Emma");
  const persuasion = work("Book", "Persuasion");
  const ulysses = work("Book", "Ulysses");
  const aida = work("Recording", "Aida");
  const tosca = work("Recording", "Tosca");
  const list = create(eClass("ReadingList"));
  list.eSet("title", "Summer");
  add(root, "lists", list);
  const feature = (name: string) => list.eClass().getEStructuralFeature(name)!;
  const entry = (name: string, value: unknown) => createFeatureMapEntry(feature(name), value);
  const map = list.eGet("items") as FeatureMap;
  [entry("books", emma), entry("recordings", aida), entry("books", persuasion)].forEach((each) => map.add(each));
  /** What the map holds, as in "books Emma". */
  const contents = () => [...map].map((each) => `${each.eStructuralFeature.name} ${(each.value as EObject).eGet("title")}`);
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const document = await VernacularDocument.create(engines, `mem:/reading-${models}.xmi`, root);
  document.layouts.form(eClass("ReadingList"), "title, items");
  return { ePackage, eClass, feature, entry, root, list, emma, persuasion, ulysses, aida, tosca, contents, document };
}
