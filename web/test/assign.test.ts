// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Derived values that can be set, as the desktop's: a form edits one, and setting it changes what it is computed from.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler, type EClass, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior } from "../src/behavior.ts";
import { VernacularDocument } from "../src/document.ts";
import { Layouts, ObjectForm } from "../src/layouts.ts";
import { loadEcore } from "../src/metamodels.ts";
import { ModelPath } from "../src/path.ts";

const STRING = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString";
const DERIVED = 'volatile="true" transient="true" derived="true"';
const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="names" nsURI="${nsURI}" nsPrefix="names">
  <eClassifiers xsi:type="ecore:EClass" name="Root">
    <eStructuralFeatures xsi:type="ecore:EReference" name="things" upperBound="-1" eType="#//Thing" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="links" upperBound="-1" eType="#//Link" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="${STRING}"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Thing">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Entry" abstract="true"/>
  <eClassifiers xsi:type="ecore:EClass" name="Link" eSuperTypes="#//Entry">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" lowerBound="1" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="target" eType="#//Thing" ${DERIVED}/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="others" upperBound="-1" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="targets" upperBound="-1" eType="#//Thing" ${DERIVED}/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="length" eType="${STRING}" changeable="false" ${DERIVED}/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

async function links() {
  const nsURI = `http://example.org/names/${++models}`;
  const [ePackage] = await loadEcore([{ uri: `mem:/names${models}.ecore`, contents: ECORE(nsURI) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const f = (name: string) => eClass("Link").getEStructuralFeature(name)!;
  const things = (link: EObject) => [...(link.eContainer()!.eGet("things") as Iterable<EObject>)];
  const named = (link: EObject, name: unknown) => things(link).find((each) => each.eGet("name") === name) ?? null;
  const names = (values: unknown) => [...(values as Iterable<EObject>)].map((each) => each.eGet("name"));
  const list = (link: EObject) => [...(link.eGet("others") as Iterable<string>)];
  const behavior = Behavior.create()
    .derived(f("target"), (link) => named(link, link.eGet("name")), "name",
      (link, thing) => link.eSet("name", (thing as EObject | null)?.eGet("name") ?? null))
    .derived(f("targets"), (link) => list(link).map((name) => named(link, name)).filter((each) => each !== null), "others",
      (link, chosen) => link.eSet("others", [...names(chosen), ...list(link).filter((name) => named(link, name) === null)]))
    .derived(f("length"), (link) => String(link.eGet("name")).length.toString(), "name");
  behavior.install(ePackage);
  const root = create(eClass("Root"));
  for (const name of ["a", "b"]) {
    const thing = create(eClass("Thing"));
    thing.eSet("name", name);
    (root.eGet("things") as { add(o: EObject): void }).add(thing);
  }
  const link = create(eClass("Link"));
  link.eSet("name", "wrong");
  link.eSet("others", ["a", "lost"]);
  (root.eGet("links") as { add(o: EObject): void }).add(link);
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const document = await VernacularDocument.create(engines, `mem:/names-${models}.xmi`, root, { behavior });
  return { eClass, f, link, document, behavior, a: things(link)[0], b: things(link)[1], list };
}

test("a document sets a derived value by its function, and undo puts back what was stored", async () => {
  const { f, link, document, b, list } = await links();
  assert.equal(link.eGet(f("target")), null);
  document.set(link, f("target"), b);
  assert.equal(link.eGet("name"), "b");
  assert.equal(link.eGet(f("target")), b);
  document.undo();
  assert.equal(link.eGet("name"), "wrong");
  document.set(link, f("targets"), [b]);
  assert.deepEqual(list(link), ["b", "lost"], "a name that isn't found is kept");
  document.undo();
  assert.deepEqual(list(link), ["a", "lost"]);
  document.set(link, f("target"), null);
  assert.equal(link.eIsSet(f("name")), false, "a name that isn't found can be cleared");
});

test("a form edits a derived value that can be set, required as what stores it is", async () => {
  const { eClass, f, link, a, b, list } = await links();
  const form = ObjectForm.of(link, Layouts.empty().form(eClass("Link"), "Link: target, targets"));
  const target = form.field(f("target"))!;
  assert.equal(target.readOnlyReason, null);
  assert.equal(target.required, true);
  assert.equal(target.missing, true, "no thing has the name");
  assert.deepEqual(target.choices, [a, b]);
  target.setValue(a);
  assert.equal(target.error, null);
  assert.equal(link.eGet("name"), "a");
  assert.equal(target.missing, false);
  form.field(f("targets"))!.setValues([b, a]);
  assert.deepEqual(list(link), ["b", "a", "lost"]);
});

test("a derived value without a function to set it stays read-only", async () => {
  const { f, link, behavior, b } = await links();
  Behavior.create().derived(f("target"), () => b).install(link.eClass().ePackage!);
  const form = ObjectForm.of(link, Layouts.empty().form(link.eClass(), "Link: target"));
  assert.equal(form.field(f("target"))!.readOnlyReason, "it is computed");
  assert.throws(() => behavior.assign(link, f("length"), "3"), /No function sets Link.length/);
  assert.throws(() => Behavior.create().derived(f("length"), () => "", null, () => {}), /not changeable/);
});

test("a path reaches the container of an abstract class through its subclasses", async () => {
  const { eClass } = await links();
  assert.equal(String(ModelPath.parse(eClass("Entry"), "^.title")), "^.title");
  assert.equal(String(ModelPath.parse(eClass("Entry"), "^(Root).title")), "^(Root).title");
  assert.throws(() => ModelPath.parse(eClass("Root"), "^.title"), /never contained/);
});
