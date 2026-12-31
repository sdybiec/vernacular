// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Laying diagrams out with elkjs, in-process, and keeping where nodes were moved.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, ResourceSet, type EClass, type EObject } from "@emf-sapwood/core";
import {
  arrange, DiagramPositions, elkOptions, MARGIN, placeTopLevel, positionsKey, type LayoutEngine, type TextStorage,
} from "../src/diagram-layout.ts";
import { DiagramDefinition } from "../src/diagrams.ts";
import { loadEcore } from "../src/metamodels.ts";

const ECORE = (nsURI: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shelf" nsURI="${nsURI}" nsPrefix="shelf">
  <eClassifiers xsi:type="ecore:EClass" name="Library">
    <eStructuralFeatures xsi:type="ecore:EReference" name="writers" upperBound="-1" eType="#//Writer" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="-1" eType="#//Book" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Writer">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Book">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="author" eType="#//Writer"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="chapters" upperBound="-1" eType="#//Chapter" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Chapter">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="about" eType="#//Writer"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

/** A library of two writers, a book by one with a chapter about the other, in a resource. */
async function shelf() {
  const [ePackage] = await loadEcore([{ uri: `mem:/layout${++models}.ecore`, contents: ECORE(`http://example.org/layout-${models}`) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const add = (owner: EObject, feature: string, object: EObject) => (owner.eGet(feature) as { add(v: EObject): void }).add(object);
  const root = create(eClass("Library"));
  const ann = create(eClass("Writer"));
  const bob = create(eClass("Writer"));
  add(root, "writers", ann);
  add(root, "writers", bob);
  const dune = create(eClass("Book"));
  dune.eSet("author", ann);
  add(root, "books", dune);
  const one = create(eClass("Chapter"));
  one.eSet("about", bob);
  add(dune, "chapters", one);
  new ResourceSet().createResource(`mem:/layout${models}.xmi`).contents.add(root);
  const diagram = DiagramDefinition.on(eClass("Library"), "Writers and books").layout("tree")
    .node("writers")
    .node("books", (node) => node.node("chapters"))
    .edge(eClass("Book"), "author")
    .edge(eClass("Chapter"), "about")
    .build();
  return { root, ann, bob, dune, one, diagram };
}

class MemoryStorage implements TextStorage {
  readonly items = new Map<string, string>();
  getItem(key: string): string | null {
    return this.items.get(key) ?? null;
  }
  setItem(key: string, value: string): void {
    this.items.set(key, value);
  }
  removeItem(key: string): void {
    this.items.delete(key);
  }
}

test("each layout maps to an ELK algorithm, with the desktop's margin and gap", () => {
  assert.equal(elkOptions("tree")["elk.algorithm"], "mrtree");
  assert.equal(elkOptions("tree")["elk.direction"], "DOWN");
  assert.equal(elkOptions("spring")["elk.algorithm"], "force");
  assert.equal(elkOptions("radial")["elk.algorithm"], "radial");
  assert.equal(elkOptions("grid")["elk.algorithm"], "box");
  assert.equal(elkOptions("manual")["elk.algorithm"], "box");
  assert.equal(elkOptions("grid")["elk.spacing.nodeNode"], "40");
});

test("arranging places every node apart, the top-left one at the margin", async () => {
  const sizes = new Map([["a", { width: 80, height: 30 }], ["b", { width: 60, height: 30 }], ["c", { width: 70, height: 40 }]]);
  for (const layout of ["tree", "spring", "radial", "grid"] as const) {
    const placed = await arrange(sizes, [["a", "b"], ["a", "c"], ["a", "b"], ["b", "b"], ["a", "nowhere"]], layout);
    assert.equal(placed.size, 3, layout);
    assert.equal(Math.min(...[...placed.values()].map((p) => p.x)), MARGIN, layout);
    assert.equal(Math.min(...[...placed.values()].map((p) => p.y)), MARGIN, layout);
    const boxes = [...placed].map(([key, p]) => ({ ...p, ...sizes.get(key)! }));
    for (const [i, one] of boxes.entries()) {
      for (const other of boxes.slice(i + 1)) {
        const apart = one.x + one.width <= other.x || other.x + other.width <= one.x
          || one.y + one.height <= other.y || other.y + other.height <= one.y;
        assert.ok(apart, `${layout}: nodes overlap`);
      }
    }
  }
});

test("a tree layout puts what an edge leaves above where it arrives", async () => {
  const placed = await arrange(new Map([["parent", { width: 50, height: 20 }], ["child", { width: 50, height: 20 }]]),
    [["parent", "child"]], "tree");
  assert.ok(placed.get("parent")!.y < placed.get("child")!.y);
});

test("positions are kept by diagram, root and object, and read back", async () => {
  const { root, ann, bob, diagram } = await shelf();
  const storage = new MemoryStorage();
  const positions = DiagramPositions.of("mem:/city.xmi", storage);
  assert.equal(positions.key, positionsKey("mem:/city.xmi"));
  assert.equal(positions.key, "vernacular.diagram:mem:/city.xmi");
  positions.put(diagram, root, ann, { x: 10.4, y: 20.6 });
  assert.deepEqual(DiagramPositions.of("mem:/city.xmi", storage).get(diagram, root, ann), { x: 10, y: 21 });
  assert.equal(positions.get(diagram, root, bob), null);
  assert.equal(positions.isEmpty(diagram, root), false);
  positions.clear(diagram, root);
  assert.equal(positions.isEmpty(diagram, root), true);
  assert.equal(storage.items.size, 0, "nothing is left in storage once every position is forgotten");
});

test("each branch has positions of its own, and the first takes over those from before Share", async () => {
  const { root, ann, diagram } = await shelf();
  const storage = new MemoryStorage();
  const at = (branch: string | null) => DiagramPositions.of("vellum://s/p/m", storage, branch);
  at(null).put(diagram, root, ann, { x: 10, y: 21 });
  assert.deepEqual(at("trunk").get(diagram, root, ann), { x: 10, y: 21 });
  assert.equal(at("draft").get(diagram, root, ann), null);
  at("draft").put(diagram, root, ann, { x: 5, y: 6 });
  assert.deepEqual(at("trunk").get(diagram, root, ann), { x: 10, y: 21 });
  at("trunk").clear(diagram, root);
  assert.equal(at("trunk").get(diagram, root, ann), null, "Arrange All doesn't bring the old ones back");
  assert.deepEqual(at("draft").get(diagram, root, ann), { x: 5, y: 6 });
});

test("damaged positions are ignored", async () => {
  const { root, ann, diagram } = await shelf();
  const storage = new MemoryStorage();
  storage.setItem(positionsKey("mem:/bad.xmi"), "{not json");
  const warn = console.warn;
  const warnings: unknown[] = [];
  console.warn = (...args: unknown[]) => warnings.push(args);
  try {
    assert.equal(DiagramPositions.of("mem:/bad.xmi", storage).get(diagram, root, ann), null);
  } finally {
    console.warn = warn;
  }
  assert.equal(warnings.length, 1);
});

test("top-level nodes moved by hand stay where they were moved; the rest are laid out", async () => {
  const { root, ann, bob, dune, one, diagram } = await shelf();
  const content = diagram.content(root);
  assert.deepEqual(content.children(null).map((n) => n.object), [ann, bob, dune]);
  const positions = new DiagramPositions("test", new MemoryStorage());
  positions.put(diagram, root, bob, { x: 500, y: 400 });
  const links: [EObject, EObject][] = [];
  const engine: LayoutEngine = {
    async layout(graph) {
      for (const edge of graph.edges ?? []) {
        links.push([edge.sources[0], edge.targets[0]] as unknown as [EObject, EObject]);
      }
      return { ...graph, children: graph.children!.map((child, i) => ({ ...child, x: i * 100, y: 0 })) };
    },
  };
  const sizes = new Map([ann, bob, dune].map((object) => [object, { width: 60, height: 30 }]));
  const placed = await placeTopLevel(content, sizes, positions, new Map(), engine);
  assert.deepEqual(placed.get(bob), { x: 500, y: 400 });
  assert.deepEqual(placed.get(ann), { x: MARGIN, y: MARGIN });
  assert.deepEqual(placed.get(dune), { x: 200 + MARGIN, y: MARGIN });
  // The chapter's edge to Bob is laid out from the book it is in.
  assert.deepEqual(links, [["n2", "n0"], ["n2", "n1"]]);
  // When every node has a place, nothing is laid out again.
  let called = false;
  await placeTopLevel(content, sizes, positions, placed, { layout: async (graph) => { called = true; return graph; } });
  assert.equal(called, false);
  assert.ok(one.eContainer() === dune);
});
