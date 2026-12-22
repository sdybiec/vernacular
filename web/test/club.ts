// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A club whose teams have many-valued features of each kind, for the tests of the values dialog and its fields:
// members (objects chosen, unique, one to three), days (enumeration values chosen) and scores (numbers typed,
// repeats allowed).
import { create, MemoryURIHandler, type EClass, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { VernacularDocument } from "../src/document.ts";
import { loadEcore } from "../src/metamodels.ts";

const STRING = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString";
const INT = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt";

const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="club" nsURI="${nsURI}" nsPrefix="club">
  <eClassifiers xsi:type="ecore:EClass" name="Club">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="people" upperBound="-1" eType="#//Person" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="teams" upperBound="-1" eType="#//Team" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Person">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Team">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="members" lowerBound="1" upperBound="3" eType="#//Person"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="days" upperBound="-1" eType="#//Day"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="scores" upperBound="-1" eType="${INT}" unique="false"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="size" eType="${INT}"
        changeable="false" volatile="true" transient="true" derived="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EEnum" name="Day">
    <eLiterals name="MONDAY"/>
    <eLiterals name="FRIDAY" value="4"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

/** A fresh club package, with a document on Ann, Bob and Cy and the team Reds, whose only member is Ann. */
export async function club() {
  const [ePackage] = await loadEcore([{ uri: `mem:/club${++models}.ecore`, contents: ECORE(`http://example.org/club-${models}`) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const list = (owner: EObject, name: string) => owner.eGet(name) as { add(o: unknown): void } & Iterable<unknown>;
  const root = create(eClass("Club"));
  const person = (name: string) => {
    const made = create(eClass("Person"));
    made.eSet("name", name);
    list(root, "people").add(made);
    return made;
  };
  const ann = person("Ann");
  const bob = person("Bob");
  const cy = person("Cy");
  const team = create(eClass("Team"));
  team.eSet("name", "Reds");
  list(root, "teams").add(team);
  list(team, "members").add(ann);
  const memory = new MemoryURIHandler("mem");
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory }));
  const document = await VernacularDocument.create(engines, `mem:/club-${models}.xmi`, root);
  return { eClass, root, ann, bob, cy, team, document, list };
}
