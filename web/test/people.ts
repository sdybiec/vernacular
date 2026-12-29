// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A town's people, for the tests of values nobody knows: the year of birth, the rank (5 unless set) and whether somebody
// is alive can be unknown, as their attributes are unsettable; the height, and whether somebody is a member, can't.
import { create, MemoryURIHandler, type EClass, type EObject, type EReference } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument, type Customizations } from "../src/document.ts";
import { loadEcore } from "../src/metamodels.ts";

const TYPE = (name: string) => `ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//${name}`;

const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="town" nsURI="${nsURI}" nsPrefix="town">
  <eClassifiers xsi:type="ecore:EClass" name="Town">
    <eStructuralFeatures xsi:type="ecore:EReference" name="people" upperBound="-1" eType="#//Person" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Person">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${TYPE("EString")}"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="born" eType="${TYPE("EInt")}" unsettable="true"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="rank" eType="${TYPE("EInt")}" unsettable="true" defaultValueLiteral="5"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="height" eType="${TYPE("EInt")}"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="alive" eType="${TYPE("EBoolean")}" unsettable="true"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="member" eType="${TYPE("EBoolean")}"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

/** A fresh town package, with a document on Ann, of whom only the name is known, and Bob, born in the year 0, who is alive and a member. */
export async function people(customize: (person: EClass) => Customizations = () => ({})) {
  const [ePackage] = await loadEcore([{ uri: `mem:/town${++models}.ecore`, contents: ECORE(`http://example.org/town-${models}`) }]);
  const person = ePackage.getEClassifier("Person") as EClass;
  const town = ePackage.getEClassifier("Town") as EClass;
  const list = town.getEStructuralFeature("people") as EReference;
  const customizations = customize(person);
  const root = create(town);
  const add = (values: Record<string, unknown>) => {
    const made = create(person);
    for (const [name, value] of Object.entries(values)) {
      made.eSet(name, value);
    }
    (root.eGet(list) as { add(o: EObject): void }).add(made);
    return made;
  };
  const ann = add({ name: "Ann" });
  const bob = add({ name: "Bob", born: 0, alive: true, member: true });
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const uri = `mem:/town-${models}.xmi`;
  const document = await VernacularDocument.create(engines, uri, root, customizations);
  return { person, list, root, ann, bob, document, engines, uri };
}
