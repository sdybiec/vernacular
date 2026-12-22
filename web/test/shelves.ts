// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A library of shelves, for the tests of drag and drop, Copy, Cut and Paste: shelves hold up to three books in order,
// a book's author is a writer whose books list it (an opposite), and a book's sequel refers to another book (no
// opposite).
import { create, MemoryURIHandler, type EClass, type EObject, type EReference } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument, type Customizations } from "../src/document.ts";
import { loadEcore } from "../src/metamodels.ts";

const STRING = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString";

const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shelves" nsURI="${nsURI}" nsPrefix="shelves">
  <eClassifiers xsi:type="ecore:EClass" name="Library">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="shelves" upperBound="-1" eType="#//Shelf" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="writers" upperBound="-1" eType="#//Writer" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Shelf">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="3" eType="#//Book" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="favorites" upperBound="-1" eType="#//Book"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Book">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="isbn" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="author" eType="#//Writer" eOpposite="#//Writer/books"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="sequel" eType="#//Book"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Writer">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="-1" eType="#//Book" eOpposite="#//Book/author"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

/**
 * A fresh shelves package, with a document on the library City: shelf A holds Dune and Dune Messiah by Frank
 * Herbert, Dune's sequel being Dune Messiah; shelf B holds Emma by Jane Austen.
 */
export async function shelves(customize: (eClass: (name: string) => EClass) => Customizations = () => ({})) {
  const [ePackage] = await loadEcore([{ uri: `mem:/shelves${++models}.ecore`, contents: ECORE(`http://example.org/shelves-${models}`) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const reference = (owner: string, name: string) => eClass(owner).getEStructuralFeature(name) as EReference;
  const list = (owner: EObject, name: string) => [...owner.eGet(name) as Iterable<EObject>];
  const add = (owner: EObject, name: string, value: EObject) => (owner.eGet(name) as { add(o: unknown): void }).add(value);
  const named = (className: string, feature: string, value: string) => {
    const made = create(eClass(className));
    made.eSet(feature, value);
    return made;
  };
  const library = named("Library", "name", "City");
  const herbert = named("Writer", "name", "Frank Herbert");
  const austen = named("Writer", "name", "Jane Austen");
  add(library, "writers", herbert);
  add(library, "writers", austen);
  const a = named("Shelf", "name", "A");
  const b = named("Shelf", "name", "B");
  add(library, "shelves", a);
  add(library, "shelves", b);
  const book = (shelf: EObject, title: string, author: EObject) => {
    const made = named("Book", "title", title);
    made.eSet("isbn", `isbn-${title}`);
    made.eSet("author", author);
    add(shelf, "books", made);
    return made;
  };
  const dune = book(a, "Dune", herbert);
  const messiah = book(a, "Dune Messiah", herbert);
  dune.eSet("sequel", messiah);
  const emma = book(b, "Emma", austen);
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const document = await VernacularDocument.create(engines, `mem:/shelves-${models}.xmi`, library, customize(eClass));
  const titles = (shelf: EObject) => list(shelf, "books").map((each) => each.eGet("title"));
  return { eClass, reference, list, titles, library, herbert, austen, a, b, dune, messiah, emma, document };
}
