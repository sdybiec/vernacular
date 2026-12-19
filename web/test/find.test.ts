// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Find, as the desktop's Finder: text in labels and values as shown, conditions, a subtree, and search providers.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, MemoryURIHandler, type EClass, type EList, type EObject } from "@emf-sapwood/core";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { Behavior } from "../src/behavior.ts";
import { VernacularDocument } from "../src/document.ts";
import { Finder, FindQuery } from "../src/find.ts";
import { loadEcore } from "../src/metamodels.ts";

const ECORE = `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="club" nsURI="http://example.org/club/find" nsPrefix="club">
  <eClassifiers xsi:type="ecore:EClass" name="Club">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="teams" upperBound="-1" eType="#//Team" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Team">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="members" upperBound="-1" eType="#//Member" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="size" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"
        changeable="false" volatile="true" transient="true" derived="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Member">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="nickname" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="age" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="active" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EBoolean"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="level" eType="#//Level"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="pin" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString">
      <eAnnotations source="http://www.humanfactor.com/vernacular/presentation">
        <details key="editor" value="password"/>
      </eAnnotations>
    </eStructuralFeatures>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="tags" upperBound="-1" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EEnum" name="Level">
    <eLiterals name="beginner"/>
    <eLiterals name="advanced" value="1" literal="Expert"/>
  </eClassifiers>
</ecore:EPackage>
`;

async function club() {
  const [ePackage] = await loadEcore([{ uri: `mem:/club${Math.random()}.ecore`, contents: ECORE }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const behavior = Behavior.create().derived(eClass("Team").getEStructuralFeature("size")!,
    (team) => (team.eGet("members") as EList<EObject>).size, "members");
  behavior.install();
  const member = (name: string, values: Record<string, unknown> = {}) => {
    const made = create(eClass("Member"));
    made.eSet("name", name);
    for (const [key, value] of Object.entries(values)) {
      if (key === "tags") {
        (made.eGet("tags") as EList<string>).addAll(value as string[]);
      } else if (key === "level") {
        made.eSet("level", (eClass("Level") as unknown as { getEEnumLiteral(name: string): unknown }).getEEnumLiteral(value as string));
      } else {
        made.eSet(key, value);
      }
    }
    return made;
  };
  const team = (name: string, ...members: EObject[]) => {
    const made = create(eClass("Team"));
    made.eSet("name", name);
    (made.eGet("members") as EList<EObject>).addAll(members);
    return made;
  };
  const root = create(eClass("Club"));
  root.eSet("name", "Riverside");
  const ann = member("Ann Lee", { age: 34, active: true, level: "advanced", pin: "4321" });
  const bob = member("Bob Ray", { nickname: "Bobby", age: 17, tags: ["junior", "goalie"] });
  const cy = member("Cy Fox", { age: 52, active: true });
  const teams = root.eGet("teams") as EList<EObject>;
  teams.add(team("Seniors", ann, cy));
  teams.add(team("Juniors", bob));
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const document = await VernacularDocument.create(engines, `mem:/club-${Math.random()}.xmi`, root, { behavior });
  return { document, root, ann, bob, cy, teams };
}

function found(result: { matches: readonly { object: EObject; where: string }[] }): string[] {
  return result.matches.map((match) => `${match.object.eGet("name")}: ${match.where}`);
}

test("text is found in labels first, then in values as shown, ignoring case, in tree order", async () => {
  const { document } = await club();
  assert.deepEqual(found(document.find("bobby")), ["Bob Ray: Nickname"]);
  assert.deepEqual(found(document.find("  RAY ")), ["Bob Ray: Label"], "trimmed, and a label match comes first");
  assert.deepEqual(found(document.find("goal")), ["Bob Ray: Tags"], "each value of a many-valued attribute");
  assert.deepEqual(found(document.find("expert")), ["Ann Lee: Level"], "an enumeration value by its display name");
  assert.deepEqual(found(document.find("advanced")), [], "not by its name in the model");
  assert.deepEqual(found(document.find("52")), ["Cy Fox: Age"], "numbers as their type writes them");
  assert.deepEqual(found(document.find("e")).map((each) => each.split(":")[0]),
    ["Riverside", "Seniors", "Ann Lee", "Cy Fox", "Juniors", "Bob Ray"], "each object before what it holds");
  assert.equal(document.find("nobody").describe(), 'No matches for "nobody"');
  assert.equal(document.find("bobby").describe(), '1 match for "bobby"');
  assert.equal(document.find("e").describe(), '6 matches for "e"');
  assert.throws(() => FindQuery.text("  "), /nothing to find/);
});

test("a password's text is never matched, and derived values are", async () => {
  const { document } = await club();
  assert.deepEqual(found(document.find("4321")), [], "a password can't be found by its text");
  assert.deepEqual(found(document.find(FindQuery.text("2"))).filter((each) => each.endsWith("Size")), ["Seniors: Size"],
    "a derived value is read although it is never set");
});

test("conditions find the objects that meet them, and say when they apply to nothing", async () => {
  const { document, root } = await club();
  assert.deepEqual(found(document.find(FindQuery.condition("active"))), ["Ann Lee: Condition", "Cy Fox: Condition"]);
  assert.deepEqual(found(document.find(FindQuery.condition("not active"))), ["Bob Ray: Condition"],
    "objects the condition doesn't apply to aren't found");
  assert.deepEqual(found(document.find(FindQuery.condition("any members: nickname"))), ["Juniors: Condition"]);
  const nothing = document.find(FindQuery.condition("retired"));
  assert.deepEqual(nothing.matches, []);
  assert.match(nothing.problem!, /^The condition "retired" doesn't apply to anything here: /);
  assert.equal(document.find(FindQuery.condition("active and nickname")).problem, null,
    "applies to members, so finding none is no problem");
  assert.deepEqual(found(document.find(FindQuery.matching((object) => object === root))), ["Riverside: Condition"]);
});

test("a search can be limited to an object and what it holds", async () => {
  const { document, teams } = await club();
  const juniors = teams.get(1);
  assert.deepEqual(found(document.find("fox", juniors)), []);
  assert.deepEqual(found(document.find("r", juniors)), ["Juniors: Label", "Bob Ray: Label"], "the object itself too");
  assert.equal(document.find("r", juniors).scope, juniors);
});

test("search providers add matches after the finder's own, once each", async () => {
  const { document, ann, bob } = await club();
  const seen: string[] = [];
  const provider = (scope: EObject, query: FindQuery) => {
    seen.push(`${scope.eGet("name")} ${query}`);
    return query.text === "notes" ? [{ object: bob, where: "Notes" }, { object: ann, where: "Notes" }] : [];
  };
  document.finder.addProvider(provider);
  assert.deepEqual(found(document.find("notes")), ["Bob Ray: Notes", "Ann Lee: Notes"]);
  assert.deepEqual(found(document.find("bobby")), ["Bob Ray: Nickname"], "the finder's match is kept");
  assert.deepEqual(seen, ["Riverside notes", "Riverside bobby"]);
  document.finder.removeProvider(provider);
  assert.deepEqual(document.find("notes").matches, []);
  assert.equal(document.finder.providers.length, 0);
});

test("an application can give the document its own finder", async () => {
  const finder = new Finder();
  const [ePackage] = await loadEcore([{ uri: `mem:/club${Math.random()}.ecore`, contents: ECORE }]);
  const engines = new EDocumentEngines();
  engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
  const root = create(ePackage.getEClassifier("Club") as EClass);
  const document = await VernacularDocument.create(engines, `mem:/own-${Math.random()}.xmi`, root, { finder });
  assert.equal(document.finder, finder);
});
