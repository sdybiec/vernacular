// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The same cases as the desktop's DiagramsTest, on the same small shelf model.
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, type EClass, type EObject, type EPackage } from "@emf-sapwood/core";
import { DiagramContent, DiagramDefinition, Diagrams, Style } from "../src/diagrams.ts";
import { FileSettings, loadVernacularFiles, VernacularFileError } from "../src/file.ts";
import { loadEcore } from "../src/metamodels.ts";
import { PRESENTATION_SOURCE } from "../src/annotations.ts";

const ECORE = (nsURI: string, annotation: string) => `<?xml version="1.0" encoding="UTF-8"?>
<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="shelf" nsURI="${nsURI}" nsPrefix="shelf">
  <eClassifiers xsi:type="ecore:EClass" name="Library">
    ${annotation}
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="writers" upperBound="-1" eType="#//Writer" containment="true"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="books" upperBound="-1" eType="#//Book" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Branch" eSuperTypes="#//Library"/>
  <eClassifiers xsi:type="ecore:EClass" name="Writer">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Book">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="lost" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EBoolean"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="author" eType="#//Writer"/>
    <eStructuralFeatures xsi:type="ecore:EReference" name="chapters" upperBound="-1" eType="#//Chapter" containment="true"/>
  </eClassifiers>
  <eClassifiers xsi:type="ecore:EClass" name="Novel" eSuperTypes="#//Book"/>
  <eClassifiers xsi:type="ecore:EClass" name="Chapter">
    <eStructuralFeatures xsi:type="ecore:EAttribute" name="title" eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
  </eClassifiers>
</ecore:EPackage>`;

let models = 0;

/** A fresh shelf package, its Library annotated with `diagrams` if given, and a library of two writers and books. */
async function shelf(diagrams?: string) {
  const nsURI = `http://example.org/shelf-${++models}`;
  const annotation = diagrams === undefined ? ""
    : `<eAnnotations source="${PRESENTATION_SOURCE}"><details key="diagram" value="${diagrams.replace(/\n/g, "&#10;")}"/></eAnnotations>`;
  const [ePackage] = await loadEcore([{ uri: `mem:/shelf${models}.ecore`, contents: ECORE(nsURI, annotation) }]);
  const eClass = (name: string) => ePackage.getEClassifier(name) as EClass;
  const named = (className: string, feature: string, value: string) => {
    const object = create(eClass(className));
    object.eSet(feature, value);
    return object;
  };
  const add = (owner: EObject, feature: string, ...objects: EObject[]) => {
    const list = owner.eGet(feature) as { add(value: EObject): void };
    objects.forEach((each) => list.add(each));
  };
  const root = named("Library", "name", "City");
  const ann = named("Writer", "name", "Ann");
  const bob = named("Writer", "name", "Bob");
  add(root, "writers", ann, bob);
  const dune = named("Novel", "title", "Dune");
  dune.eSet("author", ann);
  const one = named("Chapter", "title", "One");
  add(dune, "chapters", one);
  const emma = named("Book", "title", "Emma");
  emma.eSet("author", ann);
  emma.eSet("lost", true);
  add(root, "books", dune, emma);
  return {
    ePackage, nsURI, root, ann, bob, dune, emma, one,
    library: eClass("Library"), branch: eClass("Branch"), writer: eClass("Writer"), book: eClass("Book"),
    novel: eClass("Novel"),
  };
}

function name(object: EObject): string {
  for (const feature of ["name", "title"]) {
    if (object.eClass().getEStructuralFeature(feature) !== null) {
      return String(object.eGet(feature));
    }
  }
  return String(object.eClass().name);
}

function describe(content: DiagramContent): string {
  const nodes = content.nodes.map((node) => name(node.object) + (node.parent === null ? "" : ` in ${name(node.parent)}`));
  const edges = content.edges.map((edge) => `${name(edge.source)} -${edge.definition.reference.name}-> ${name(edge.target)}`);
  return `${nodes.join(", ")} | ${edges.join(", ")}`;
}

function writersAndBooks(library: EClass, book: EClass): DiagramDefinition {
  return DiagramDefinition.on(library, "Writers and books").layout("spring")
    .node("writers")
    .node("books", (node) => node.style(Style.of({ background: "#FFF0C0" }))
      .when("lost", Style.of({ foreground: "#c00000", shape: "ellipse" }))
      .node("chapters"))
    .edge(book, "author", (edge) => edge.style(Style.of({ lineStyle: "dashed" }))
      .when("lost", Style.of({ lineWidth: 3 })))
    .build();
}

test("a diagram shows nodes, nesting and edges", async () => {
  const { root, library, book, dune, one } = await shelf();
  const content = writersAndBooks(library, book).content(root);
  assert.equal(describe(content), "Ann, Bob, Dune, One in Dune, Emma | Dune -author-> Ann, Emma -author-> Ann");
  assert.equal(content.node(one)?.parent, dune);
  assert.deepEqual(content.children(dune).map((node) => node.object), [one]);
  assert.equal(content.children(null).length, 4);
});

test("styles come from conditions over the node's style over the defaults", async () => {
  const { root, library, book, dune, emma } = await shelf();
  const content = writersAndBooks(library, book).content(root);
  const duneStyle = content.node(dune)!.style();
  assert.equal(duneStyle.shape, "rectangle");
  assert.equal(duneStyle.background, "#fff0c0", "colors are kept lower-case");
  assert.equal(duneStyle.foreground, null);
  const emmaStyle = content.node(emma)!.style();
  assert.equal(emmaStyle.shape, "ellipse");
  assert.equal(emmaStyle.foreground, "#c00000");
  assert.equal(emmaStyle.background, "#fff0c0");
  const emmaEdge = content.edges[1].style();
  assert.equal(emmaEdge.lineStyle, "dashed");
  assert.equal(emmaEdge.lineWidth, 3);
  assert.equal(emmaEdge.arrow, "open");
  assert.equal(content.edges[0].style().lineWidth, 1);
});

test("a type shows only its objects, and each object once", async () => {
  const { root, library, book, novel, dune, emma } = await shelf();
  const novels = DiagramDefinition.on(library, "Novels").node("books", (node) => node.type(novel)).node("books").build();
  assert.equal(describe(novels.content(root)), "Dune, Emma | ");
  assert.equal(novels.content(root).node(dune)?.definition.objectClass, novel);
  assert.equal(novels.content(root).node(emma)?.definition.objectClass, book);
});

test("tools are offered where they can work", async () => {
  const { library, book } = await shelf();
  const diagram = DiagramDefinition.on(library, "Tools")
    .node("writers", (node) => node.tool(false))
    .node("books", (node) => node.node("chapters"))
    .node("books.author")
    .edge(book, "author")
    .edge(book, "chapters")
    .build();
  assert.deepEqual(diagram.creationTools().map((node) => node.path.toString()), ["books", "chapters"],
    "not writers, turned off, nor books.author, which is no single containment reference");
  assert.deepEqual(diagram.connectionTools().map((edge) => edge.reference.name), ["author"],
    "a containment reference would move objects");
  assert.equal(diagram.creationTools()[0].creationReference(), library.getEStructuralFeature("books"));
});

function message(run: () => unknown): string {
  try {
    run();
  } catch (e) {
    const text = (e as Error).message;
    return text.startsWith("Condition ") || !text.includes(": ") || text.startsWith("the ")
      ? text : text.slice(text.lastIndexOf(": ") + 2);
  }
  assert.fail("no mistake was reported");
}

test("mistakes are reported when declared", async () => {
  const { library, book, writer } = await shelf();
  assert.match(message(() => DiagramDefinition.on(library, "D").node("wrters")), /wrters/);
  assert.equal(message(() => DiagramDefinition.on(library, "D").node("name")),
    "'name' reaches values, not objects to show as nodes");
  assert.equal(message(() => DiagramDefinition.on(library, "D").node("books", (node) => node.type(writer))),
    "'books' reaches Book, and Writer is not one");
  assert.equal(message(() => DiagramDefinition.on(library, "D").node("books").edge(book, "title")),
    "Book has no reference 'title'");
  assert.equal(message(() => DiagramDefinition.on(library, "D").node("books").edge(book, "author").build()),
    "Book.author ends at Writer, which no node of the diagram 'D' shows");
  assert.equal(message(() => DiagramDefinition.on(library, "D").build()), "the diagram 'D' has no nodes");
  assert.equal(message(() => Style.of({ background: "red" })), "the background 'red' is not a color written #rrggbb");
  assert.equal(message(() => Style.of({ width: 0 })), "the width must be more than 0, not 0");
});

test("an annotation declares simple diagrams", async () => {
  const { root, library } = await shelf(
    "Writers and books: nodes writers, books { chapters }; edges Book.author; layout spring\nNovels: nodes books as Novel",
  );
  const diagrams = Diagrams.fromAnnotations().diagramsOf(library);
  assert.deepEqual(diagrams.map((diagram) => diagram.name), ["Writers and books", "Novels"]);
  assert.equal(diagrams[0].layout, "spring");
  assert.equal(describe(diagrams[0].content(root)), "Ann, Bob, Dune, One in Dune, Emma | Dune -author-> Ann, Emma -author-> Ann");
  assert.equal(describe(diagrams[1].content(root)), "Dune | ");
  assert.equal(diagrams[1].layout, "tree");
});

test("a malformed annotation names the class and the problem", async () => {
  const { library } = await shelf();
  assert.throws(() => Diagrams.parse(library, "Odd: nodes books; colour red"), {
    message: "Library's diagram 'Odd: nodes books; colour red': 'colour' is not nodes, edges or layout",
  });
  assert.throws(() => Diagrams.parse(library, "Odd: nodes books { chapters"), /'\{' without '\}' in the nodes$/);
  assert.throws(() => Diagrams.parse(library, "nodes books"), /write the diagram's name, ':' and its nodes/);
  assert.throws(() => Diagrams.parse(library, "Odd: nodes books; layout sideways"),
    /'sideways' is not a layout: tree, spring, grid, radial or manual$/);
});

test("code wins over annotations, and subclasses inherit diagrams", async () => {
  const { library, branch, novel } = await shelf("Shelf: nodes books\nWriters: nodes writers");
  const diagrams = Diagrams.fromAnnotations()
    .add(DiagramDefinition.on(library, "Shelf").node("books", (node) => node.type(novel)).build());
  const found = diagrams.diagramsOf(branch);
  assert.deepEqual(found.map((diagram) => diagram.name), ["Shelf", "Writers"]);
  assert.equal(found[0].nodes[0].objectClass, novel, "code's Shelf, not the annotation's");
  assert.deepEqual(Diagrams.none().diagramsOf(library), [], "none reads only code");
  assert.equal(diagrams.diagram(library, "Nothing"), null);
});

function file(nsURI: string, body: string): string {
  return `<?xml version="1.0" encoding="UTF-8"?>
<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0" packageURI="${nsURI}">
${body}
</vernacular:VernacularModel>`;
}

async function load(ePackage: EPackage, contents: string): Promise<FileSettings> {
  return loadVernacularFiles(ePackage, { uri: "mem:/shelf.vernacular", contents });
}

test("the file declares diagrams with styles and tools", async () => {
  const { ePackage, nsURI, root, library, emma } = await shelf("Writers and books: nodes writers");
  try {
    await load(ePackage, file(nsURI, `
  <diagrams name="Library">
    <diagrams name="Writers and books" layout="radial">
      <nodes path="writers" tool="false"/>
      <nodes path="books" shape="rounded" width="120" background="#fff0c0">
        <styles condition="lost" foreground="#c00000" shape="ellipse"/>
        <nodes path="chapters"/>
      </nodes>
      <edges source="Book" reference="author" lineStyle="dotted" arrow="none"/>
    </diagrams>
  </diagrams>`));
    const diagram = Diagrams.fromAnnotations().diagram(library, "Writers and books")!;
    assert.equal(diagram.layout, "radial", "the file wins over the annotation");
    const content = diagram.content(root);
    assert.equal(describe(content), "Ann, Bob, Dune, One in Dune, Emma | Dune -author-> Ann, Emma -author-> Ann");
    const duneStyle = content.nodes[2].style();
    assert.equal(duneStyle.shape, "rounded");
    assert.equal(duneStyle.width, 120);
    const emmaStyle = content.node(emma)!.style();
    assert.equal(emmaStyle.shape, "ellipse");
    assert.equal(emmaStyle.foreground, "#c00000");
    assert.equal(emmaStyle.background, "#fff0c0");
    assert.equal(content.nodes[0].style().shape, "rectangle");
    assert.equal(content.edges[0].style().lineStyle, "dotted");
    assert.equal(content.edges[0].style().arrow, "none");
    assert.deepEqual(diagram.creationTools().map((node) => node.path.toString()), ["books", "chapters"]);
  } finally {
    FileSettings.unregister(ePackage);
  }
});

test("mistakes in the file are reported", async () => {
  const { ePackage, nsURI } = await shelf();
  try {
    await load(ePackage, file(nsURI, `
  <diagrams name="Library">
    <diagrams><nodes path="books"/></diagrams>
    <diagrams name="Bad path"><nodes path="bokes"/></diagrams>
    <diagrams name="Bad edge"><nodes path="books"/><edges source="Bok" reference="author"/></diagrams>
    <diagrams name="Bad style"><nodes path="books"><styles condition="lots"/></nodes></diagrams>
    <diagrams name="Bad path"><nodes path="books"/></diagrams>
  </diagrams>`));
    assert.fail("the file was accepted");
  } catch (e) {
    assert.ok(e instanceof VernacularFileError, String(e));
    const messages = e.problems.map((problem) => problem.message);
    const has = (test: (message: string) => boolean) => assert.ok(messages.some(test), messages.join("\n"));
    has((m) => m === "Library's diagram has no name");
    has((m) => m.startsWith("Library's diagram 'Bad path': ") && m.includes("bokes"));
    has((m) => m.startsWith("Library's diagram 'Bad edge': shelf has no class 'Bok'") && m.includes("Book"));
    has((m) => m.startsWith("Library's diagram 'Bad style': ") && m.includes("lots"));
    has((m) => m === "Library's diagram 'Bad path' is declared twice");
  } finally {
    FileSettings.unregister(ePackage);
  }
});

test("a color and its value for the dark theme go together, and a diagram is dark only if all its colors are", () => {
  const books = Style.of({ background: "#fff0c0", darkBackground: "#403000" });
  assert.equal(Style.of({ foreground: "#c00000" }).over(books).darkBackground, "#403000");
  assert.equal(Style.of({ background: "#eeeeee" }).over(books).darkBackground, null, "the other color's isn't taken");
  const dark = Style.of({ darkBackground: "#222222" }).over(books);
  assert.deepEqual([dark.background, dark.darkBackground], ["#fff0c0", "#222222"]);
  assert.throws(() => Style.of({ darkForeground: "red" }), /the dark foreground 'red' is not a color written #rrggbb/);
  assert.equal(Style.NODE.isForDarkTheme(), true);
  assert.equal(books.isForDarkTheme(), true);
  assert.equal(books.with({ foreground: "#c00000" }).isForDarkTheme(), false);
});
