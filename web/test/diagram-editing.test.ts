// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The same cases as the desktop's DiagramCommandsTest and palette, on a small club model: people with many friends
// and one mentor, and teams whose label names no attribute.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, ResourceSet, type EClass, type EObject } from "@emf-sapwood/core";
import { EditingDomain, type Command } from "@emf-sapwood/edit";
import {
  canCreateIn,
  connect,
  disconnect,
  nameAttribute,
  nameText,
  paletteOf,
  reconnectSource,
  reconnectTarget,
  removeLines,
  rename,
} from "../src/diagram-editing.ts";
import { DiagramDefinition } from "../src/diagrams.ts";
import { loadEcore } from "../src/metamodels.ts";
import { Presentation } from "../src/presentation.ts";

const STRING = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString";
const INT = "ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EInt";
const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="club" nsURI="${nsURI}" nsPrefix="club">
  <eClassifiers xsi:type="ecore:EClass" name="Club">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="people" upperBound="-1" eType="#//Person" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="guests" upperBound="-1" eType="#//Person" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="teams" upperBound="-1" eType="#//Team" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Person">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="${STRING}"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="age" eType="${INT}"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="friends" upperBound="-1" eType="#//Person"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="mentor" eType="#//Person"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Team">
    <eStructuralFeatures xsi:type="ecore:EReference" name="members" upperBound="-1" eType="#//Person"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

async function club() {
  const [ePackage] = await loadEcore([{ uri: `mem:/club${++models}.ecore`, contents: ECORE(`http://example.org/club-${models}`) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const person = (name: string) => {
    const object = create(eClass("Person"));
    object.eSet("name", name);
    return object;
  };
  const root = create(eClass("Club"));
  root.eSet("name", "Chess");
  const [ann, bob, cy] = [person("Ann"), person("Bob"), person("Cy")];
  const people = root.eGet("people") as { add(o: EObject): void };
  [ann, bob, cy].forEach((each) => people.add(each));
  const crew = create(eClass("Team"));
  (root.eGet("teams") as { add(o: EObject): void }).add(crew);
  (ann.eGet("friends") as { add(o: EObject): void }).add(bob);
  const resources = new ResourceSet();
  resources.createResource(`mem:/club${models}.xmi`).contents.add(root);
  const domain = new EditingDomain(resources);
  const presentation = Presentation.empty()
    .label(eClass("Person"), "{name}[ ({age})]")
    .label(eClass("Team"), "Crew");
  const diagram = DiagramDefinition.on(eClass("Club"), "Friends")
    .node("people")
    .node("guests")
    .node("teams")
    .edge(eClass("Person"), "friends")
    .edge(eClass("Person"), "mentor")
    .edge(eClass("Team"), "members", (edge) => edge.tool(false))
    .build();
  const friendsOf = (object: EObject) => [...(object.eGet("friends") as Iterable<EObject>)];
  const run = (command: Command | null) => {
    assert.ok(command !== null, "the command can be made");
    assert.ok(command.canExecute());
    domain.execute(command);
  };
  return { ePackage, eClass, root, ann, bob, cy, crew, domain, presentation, diagram, friendsOf, run };
}

test("the palette names its tools as the desktop's does", async () => {
  const { diagram, presentation, eClass, root, crew } = await club();
  const palette = paletteOf(diagram, presentation);
  assert.deepEqual(palette.objects.map((tool) => [tool.label, tool.description]), [
    ["Person in Club", "Creates a Person in a Club's people"],
    ["Person in Club", "Creates a Person in a Club's guests"],
    ["Team", "Creates a Team in a Club's teams"],
  ]);
  // A reference whose tool is turned off has none.
  assert.deepEqual(palette.lines.map((tool) => [tool.label, tool.description]), [
    ["Friends", "Connects a Person to its friends"],
    ["Mentor", "Connects a Person to its mentor"],
  ]);
  assert.ok(canCreateIn(palette.objects[0].node, root));
  assert.equal(canCreateIn(palette.objects[0].node, crew), false, "a team holds no people");
  assert.equal(eClass("Team"), palette.objects[2].node.objectClass);
});

test("connecting adds to a reference that holds many once", async () => {
  const { diagram, domain, ann, bob, cy, crew, friendsOf, run } = await club();
  const friends = diagram.edges[0];
  run(connect(domain, friends, ann, cy));
  assert.deepEqual(friendsOf(ann), [bob, cy]);
  assert.equal(connect(domain, friends, ann, bob), null, "already connected");
  assert.equal(connect(domain, friends, crew, bob), null, "a team has no friends");
  assert.equal(connect(domain, diagram.edges[2], crew, bob), null, "members have no tool");
});

test("connecting sets a reference that holds one, and disconnecting unsets it", async () => {
  const { diagram, domain, ann, bob, root, run } = await club();
  const mentor = diagram.edges[1];
  run(connect(domain, mentor, ann, bob));
  assert.equal(ann.eGet("mentor"), bob);
  assert.equal(connect(domain, mentor, ann, bob), null, "already connected");
  const line = diagram.content(root).edges.find((edge) => edge.definition === mentor)!;
  run(disconnect(domain, line));
  assert.equal(ann.eIsSet("mentor"), false);
});

test("moving a line's end keeps its place, and moving its start moves the value, in one undo", async () => {
  const { diagram, domain, root, ann, bob, cy, friendsOf, run } = await club();
  const friends = diagram.edges[0];
  run(connect(domain, friends, ann, cy));
  const toBob = () => diagram.content(root).edges.find((edge) => edge.source === ann && edge.target === bob)!;
  run(reconnectTarget(domain, toBob(), ann));
  assert.deepEqual(friendsOf(ann), [ann, cy], "the new end takes the old one's place");
  domain.commandStack.undo();
  run(reconnectSource(domain, toBob(), cy));
  assert.deepEqual(friendsOf(ann), [cy]);
  assert.deepEqual(friendsOf(cy), [bob]);
  assert.equal(domain.commandStack.undoCommand?.label, "Reconnect");
  domain.commandStack.undo();
  assert.deepEqual(friendsOf(ann), [bob, cy], "one undo for both halves");
  assert.deepEqual(friendsOf(cy), []);
  assert.equal(reconnectSource(domain, toBob(), ann), null, "the same start");
  assert.equal(reconnectTarget(domain, toBob(), cy), null, "already a friend");
});

test("removing lines is one command named for how many", async () => {
  const { diagram, domain, root, ann, cy, friendsOf, run } = await club();
  run(connect(domain, diagram.edges[0], ann, cy));
  const lines = diagram.content(root).edges.filter((edge) => edge.source === ann);
  const command = removeLines(domain, lines)!;
  assert.equal(command.label, "Remove Lines");
  run(command);
  assert.deepEqual(friendsOf(ann), []);
  domain.commandStack.undo();
  assert.equal(friendsOf(ann).length, 2);
  assert.equal(removeLines(domain, lines.slice(0, 1))!.label, "Remove Line");
  assert.equal(removeLines(domain, []), null);
});

test("renaming sets the first attribute of the label template", async () => {
  const { domain, presentation, ann, crew, eClass, run } = await club();
  const name = eClass("Person").getEStructuralFeature("name");
  assert.equal(nameAttribute(presentation, ann), name);
  assert.equal(nameText(presentation, ann), "Ann");
  run(rename(domain, presentation, ann, "Anne"));
  assert.equal(ann.eGet("name"), "Anne");
  assert.equal(rename(domain, presentation, ann, "Anne"), null, "no change");
  run(rename(domain, presentation, ann, ""));
  assert.equal(ann.eIsSet("name"), false, "empty text unsets it");
  assert.equal(nameAttribute(presentation, crew), null, "a fixed label has nothing to edit");
});

test("a name that can't be edited isn't offered, and text of the wrong type is refused", async () => {
  const { domain, presentation, ann, eClass } = await club();
  const person = eClass("Person");
  ann.eSet("age", 30);
  presentation.label(person, "{age}: {name}").readOnlyWhen(person.getEStructuralFeature("age")!, "age");
  assert.equal(nameAttribute(presentation, ann), person.getEStructuralFeature("name"), "age is read-only");
  presentation.label(person, "{age}");
  presentation.readOnlyWhen(person.getEStructuralFeature("age")!, "no age");
  assert.throws(() => rename(domain, presentation, ann, "old"), /'old' is not a valid/);
});
