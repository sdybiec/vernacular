// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0
import assert from "node:assert/strict";
import { test } from "node:test";
import { create, EReference, type EObject, type EStructuralFeature } from "@emf-sapwood/core";
import {
  FileSettings,
  loadVernacularFiles,
  onVernacularFilesChange,
  parseProperties,
  readVernacularFile,
  registerValidVernacularFiles,
  registerVernacularFiles,
  translationsBeside,
  VernacularFileError,
  vernacularFileCheck,
  type VernacularFileSource,
} from "../src/file.ts";
import { Preferences } from "../src/preferences.ts";
import { Layouts } from "../src/layouts.ts";
import { Navigator } from "../src/navigator.ts";
import { Presentation } from "../src/presentation.ts";
import { ObjectAction } from "../src/actions.ts";
import { paletteOf } from "../src/diagram-editing.ts";
import { eClass, LIBRARIAN_FILE, librarianText, libraryPackage } from "./fixtures.ts";
import { registerModelTexts } from "../src/model-texts.ts";
import { ModelRules, ProblemTracker, RuleRegistry, Validator } from "../src/validation.ts";

function librarian(contents = librarianText("model/library.vernacular")): VernacularFileSource {
  return { uri: LIBRARIAN_FILE, contents, translations: [librarianText("model/library.properties")] };
}

function feature(className: string, name: string, ePackage: Awaited<ReturnType<typeof libraryPackage>>): EStructuralFeature {
  return eClass(ePackage, className).getEStructuralFeature(name)!;
}

test("Librarian's model file reads as the desktop reads it", async () => {
  const ePackage = await libraryPackage();
  const settings = await loadVernacularFiles(ePackage, librarian());
  try {
    const library = eClass(ePackage, "Library");
    const book = eClass(ePackage, "Book");
    assert.equal(FileSettings.of(book), settings);
    assert.deepEqual(settings.warnings, []);
    assert.equal(settings.label(library), "{name}");
    assert.equal(settings.tooltip(book), "{title}[ by {author}][, ISBN {isbn}][ ({category})]");
    assert.deepEqual(settings.navigator(library).map((tab) => [tab.title, tab.references.map((each) => each.name)]), [
      ["People", ["writers"]],
      ["Holdings", ["books"]],
    ]);
    assert.equal(settings.order(feature("Library", "books", ePackage)), "title");
    assert.deepEqual(settings.partitioning(feature("Library", "books", ePackage)), { kind: "classified", classifier: "firstLetter" });
    const [decorator] = settings.decoratorsOf(book);
    assert.equal(decorator.decoration.image, new URL("icons/no-author.svg", LIBRARIAN_FILE).href);
    assert.equal(decorator.decoration.corner, "bottomRight");
    assert.deepEqual(settings.filtersOf(book).map((each) => each.name), ["Hide Books Without an Author"]);
    assert.deepEqual(settings.actionsOf(book).map((each) => each.label), ["File Under Science"]);
    assert.deepEqual(settings.columnsOf(book), [
      { kind: "label", width: 0, alignment: "auto" },
      ...["isbn", "pages", "category", "author"].map((feature) => ({ kind: "feature", feature, width: 0, alignment: "auto" })),
    ]);
    const wizard = settings.wizard(book);
    assert.deepEqual(wizard.map((page) => page.title), ["Book", "Details"]);
    assert.deepEqual(wizard[1].sections.map((section) => [section.title, section.columns]), [["Catalog", 2], ["Author", 1]]);
    assert.equal(wizard[1].sections[1].fields[1].label, "Books by them");
    const isbn = feature("Book", "isbn", ePackage);
    assert.equal(settings.name(isbn), "ISBN");
    assert.equal(settings.description(isbn), "The book's 13-digit International Standard Book Number.");
    const category = ePackage.getEClassifier("Category") as unknown as { getEEnumLiteral(name: string): never };
    assert.equal(settings.name(category.getEEnumLiteral("Science")), "Science and nature");
    assert.equal(Preferences.default.get("flagUnattributed"), true);
  } finally {
    FileSettings.unregister(ePackage);
  }
  assert.equal(Preferences.default.declared("flagUnattributed"), undefined);
});

async function problems(contents: string, translations?: string[]): Promise<string[]> {
  const ePackage = await libraryPackage();
  try {
    await loadVernacularFiles(ePackage, { uri: LIBRARIAN_FILE, contents, translations });
  } catch (e) {
    assert.ok(e instanceof VernacularFileError, String(e));
    return e.problems.filter((each) => each.severity === "error").map((each) => each.message);
  } finally {
    FileSettings.unregister(ePackage);
  }
  assert.fail("the file was accepted");
}

function file(body: string, version = "2.0.0"): string {
  return `<?xml version="1.0" encoding="UTF-8"?>
<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0" packageURI="http://www.humanfactor.com/vernacular/library" modelVersion="${version}">
${body}
</vernacular:VernacularModel>`;
}

test("every mistake is reported, with suggestions", async () => {
  assert.deepEqual(
    await problems(file(`
  <language name="Bok"/>
  <language name="Book" label="{titel}">
    <features name="isbn" displayName="%missing"/>
  </language>
  <tables name="Book">
    <columns xsi:type="vernacular:FeatureColumn" feature="pagez"/>
  </tables>
  <tables name="Book"/>`), [""]),
    [
      "there is no class 'Bok' in library; did you mean 'Book'?",
      "Book's label: " + (await labelError()),
      "Book.isbn's name: library.properties has no key 'missing'",
      "Book's columns: Book has no feature 'pagez'; did you mean 'pages'?",
      "class Book has two tables entries",
    ],
  );
});

async function labelError(): Promise<string> {
  const { LabelTemplate } = await import("../src/label.ts");
  try {
    LabelTemplate.compile("{titel}", eClass(await libraryPackage(), "Book"));
  } catch (e) {
    return (e as Error).message;
  }
  return "";
}

test("a file for a newer model is refused, and one for an older model warns", async () => {
  assert.deepEqual(await problems(file("", "3.0.0")), ["is for model version 3.0.0, newer than the model's 2.0.0"]);
  const ePackage = await libraryPackage();
  const settings = await loadVernacularFiles(ePackage, { uri: LIBRARIAN_FILE, contents: file("", "1.0.0") });
  FileSettings.unregister(ePackage);
  assert.match(settings.warnings[0].message, /checked against model version 1\.0\.0/);
});

test("a file for another package, or no model file at all, is refused", async () => {
  assert.deepEqual(
    await problems(file("").replace("vernacular/library\"", "vernacular/other\"")),
    ["describes package 'http://www.humanfactor.com/vernacular/other', not 'http://www.humanfactor.com/vernacular/library'"],
  );
  const [message] = await problems("<nonsense");
  assert.match(message, /^cannot be read/);
});

test("form fields must be features a form can show", async () => {
  const [message] = await problems(file(`
  <forms name="Library">
    <form><features>books</features></form>
  </forms>`));
  assert.equal(message, "Library's form: 'books' cannot be shown on a form: only attributes and non-containment references can");
});

test("a wizard may not name a many-valued feature", async () => {
  const [message] = await problems(file(`
  <forms name="Library">
    <wizard><features>books</features></wizard>
  </forms>`));
  assert.equal(message, "Library's wizard: 'books' cannot be filled in: only changeable, single-valued attributes and references can");
});

test("tree columns may name features of any class below", async () => {
  const ePackage = await libraryPackage();
  const settings = await loadVernacularFiles(ePackage, {
    uri: LIBRARIAN_FILE,
    contents: file(`
  <tables name="Library">
    <treeColumns xsi:type="vernacular:LabelColumn"/>
    <treeColumns xsi:type="vernacular:FeatureColumn" feature="isbn"/>
  </tables>`),
  });
  FileSettings.unregister(ePackage);
  assert.equal(settings.treeColumnsOf(eClass(ePackage, "Library")).length, 2);
  assert.ok(eClass(ePackage, "Library").getEStructuralFeature("books") instanceof EReference);
});

test("properties files read as Java reads them", () => {
  const properties = parseProperties("# comment\n a = one \\\n  two\nb:x\\u00e9\nc\\ d=\\t\n! also comment\n");
  assert.deepEqual([...properties], [["a", "one two"], ["b", "x\u00e9"], ["c d", "\t"]]);
});

test("translations are found most specific locale first", async () => {
  const asked: string[] = [];
  const found = await translationsBeside("https://example.com/app/library.vernacular", "de-ch", async (url) => {
    asked.push(url);
    return url.endsWith("library_de.properties") || url.endsWith("library.properties") ? url : null;
  });
  assert.deepEqual(asked, [
    "https://example.com/app/library_de_CH.properties",
    "https://example.com/app/library_de.properties",
    "https://example.com/app/library.properties",
  ]);
  assert.deepEqual(found, ["https://example.com/app/library_de.properties", "https://example.com/app/library.properties"]);
});

test("labels and titles can be keys, translated beside the file", async () => {
  const ePackage = await libraryPackage();
  const [library, book] = [eClass(ePackage, "Library"), eClass(ePackage, "Book")];
  const contents = file(`
  <language name="Book" label="%book.label"/>
  <navigation name="Library">
    <tabs title="%holdings"><references>books</references></tabs>
    <features name="books"><grouping label="%books"/></features>
  </navigation>
  <forms name="Book">
    <wizard title="%book"><sections title="%catalog"><fields feature="isbn"/></sections></wizard>
  </forms>`);
  const own = librarianText("model/library.properties");
  try {
    await loadVernacularFiles(ePackage, { uri: LIBRARIAN_FILE, contents, translations: [librarianText("model/library_de.properties"), own] });
    const presentation = Presentation.fromAnnotations();
    assert.equal(String(presentation.labelOf(book)), "<bold>{title}</bold>[ <qualifier>von {author}</qualifier>]");
    assert.equal(presentation.groupName(library, library.getEStructuralFeature("books") as never), "Bücher");
    assert.deepEqual(new Navigator(presentation).tabs(library).map((tab) => tab.title), ["Bestand"]);
    const [page] = Layouts.fromAnnotations(presentation).wizardPages(book);
    assert.deepEqual([page.title, page.sections[0].title], ["Buch", "Katalog"]);
    await assert.rejects(loadVernacularFiles(ePackage, { uri: LIBRARIAN_FILE, contents, translations: ["book.label = {titel}\nholdings = H\nbooks = B\nbook = B"] }),
      (e: Error) => /titel/.test(e.message) && /no key 'catalog'/.test(e.message));
  } finally {
    await loadVernacularFiles(ePackage, librarian());
  }
});

test("a rule's message can be a key, translated beside the file", async () => {
  const ePackage = await libraryPackage();
  const rules = ModelRules.registry(ePackage);
  const book = create(eClass(ePackage, "Book"));
  book.eSet("title", "Emma");
  book.eSet("isbn", "123");
  const messages = async () => (await new Validator({ rules, structural: false }).validate(book)).map((each) => each.message).sort();
  const load = async (...translations: string[]) =>
    (await loadVernacularFiles(ePackage, { uri: LIBRARIAN_FILE, contents: file(""), translations })).warnings.map((each) => each.message);
  try {
    assert.deepEqual(await load("isbn.pattern = {0} braucht 13 Ziffern, nicht ''{1}''.", librarianText("model/library.properties")), []);
    assert.deepEqual(await messages(), ["Choose who wrote Book Emma, or file it under another category.", "Isbn braucht 13 Ziffern, nicht '123'."],
      "read when the rule runs, though the rules were made first");
    assert.deepEqual(await load("fictionHasAuthor = Who wrote {it}?\nbooks.unique = Twice."), [
      "Book.fictionHasAuthor's message: %fictionHasAuthor 'Who wrote {it}?' has a '{' that no number follows; its arguments are {0} and so on",
      "Book.isbn's message: library.properties has no key 'isbn.pattern'",
    ]);
    assert.deepEqual(await messages(), ["%fictionHasAuthor", "Isbn '123' is not in the expected format."], "the defaults");
    assert.deepEqual((await load())[0], "Library.books's message uses %books.unique, but there is no library.properties beside the file");
    registerModelTexts(ePackage, (key) => key === "isbn.pattern" ? "13 digits." : undefined);
    assert.equal((await messages())[1], "13 digits.");
  } finally {
    FileSettings.unregister(ePackage);
    registerModelTexts(ePackage, null);
  }
});

test("what is right in a file applies beside its mistakes, and open readers follow", async () => {
  const ePackage = await libraryPackage();
  const book = eClass(ePackage, "Book");
  const heard: unknown[] = [];
  const stop = onVernacularFilesChange((each) => heard.push(each));
  const read = async (body: string) => [{ model: await readVernacularFile({ uri: LIBRARIAN_FILE, contents: file(body) }), uri: LIBRARIAN_FILE,
    translations: [librarianText("model/library.properties")] }];
  try {
    const presentation = Presentation.fromAnnotations();
    registerVernacularFiles(ePackage, await read(`<language name="Book" label="{title}" tooltip="{isbn}"/>`));
    assert.equal(String(presentation.labelOf(book)), "{title}");
    const wrong = await read(`
  <language name="Book" label="{titel}" tooltip="{pages}"/>
  <navigation name="Library">
    <tabs title="All"><references>books</references><references>bookz</references></tabs>
  </navigation>
  <forms name="Book">
    <wizard title="Book" condition="pages >">
      <features>title</features>
      <features>titel</features>
    </wizard>
    <wizard title="Nothing"><features>titel</features></wizard>
  </forms>
  <tables name="Book">
    <columns xsi:type="vernacular:LabelColumn"/>
    <columns xsi:type="vernacular:FeatureColumn" feature="pagez"/>
    <columns xsi:type="vernacular:FeatureColumn" feature="isbn" width="-5" alignment="right"/>
  </tables>`);
    assert.throws(() => registerVernacularFiles(ePackage, wrong), VernacularFileError);
    const settings = registerValidVernacularFiles(ePackage, wrong);
    assert.equal(settings.problems.length, 7, settings.problems.map((each) => each.message).join("\n"));
    assert.deepEqual(settings.warnings, []);
    assert.equal(presentation.labelOf(book), null, "the wrong label is left out, and the old one forgotten");
    assert.equal(settings.tooltip(book), "{pages}");
    assert.deepEqual(settings.navigator(eClass(ePackage, "Library")).map((tab) => tab.references.map((each) => each.name)), [["books"]]);
    assert.deepEqual(settings.columnsOf(book), [
      { kind: "label", width: 0, alignment: "auto" },
      { kind: "feature", feature: "isbn", width: 0, alignment: "right" },
    ]);
    assert.deepEqual(settings.wizard(book), [{ title: "Book", features: ["title"], sections: [], condition: null }]);
  } finally {
    FileSettings.unregister(ePackage);
    FileSettings.unregister(ePackage);
    stop();
  }
  assert.deepEqual(heard, [ePackage, ePackage, ePackage], "once for each change");
});

test("each mistake names its setting, and an open file's are its document's problems", async () => {
  const ePackage = await libraryPackage();
  const model = await readVernacularFile({
    uri: LIBRARIAN_FILE,
    contents: file(`
  <language name="Bok"/>
  <language name="Book" label="{titel}"/>
  <forms name="Book"><wizard title="A"><features>title</features></wizard>
    <wizard title="B"><sections><fields feature="title" condition="pages >"/></sections></wizard></forms>
  <tables name="Book"><columns xsi:type="vernacular:FeatureColumn" feature="pagez"/></tables>
  <diagrams name="Library"><diagrams name="Map"><nodes path="books"><styles condition="pages >"/></nodes></diagrams></diagrams>`),
  });
  const rules = new RuleRegistry().addModelCheck(vernacularFileCheck(() => ({ ePackage, uri: LIBRARIAN_FILE,
    translations: [librarianText("model/library.properties")] })));
  const tracker = new ProblemTracker(new Validator({ rules, structural: false }));
  await tracker.validate(model);
  const about = () => tracker.problems.map((each) => `${each.object.eClass().name}.${each.feature?.name}`);
  assert.deepEqual(about(), [
    "ClassLanguage.name",
    "ClassLanguage.label",
    "Field.condition",
    "FeatureColumn.feature",
    "StyleSettings.condition",
  ]);
  const list = (object: EObject, feature: string) => object.eGet(feature) as { get(index: number): EObject };
  const column = list(list(model, "tables").get(0), "columns").get(0);
  assert.match(tracker.problem(column, column.eClass().getEStructuralFeature("feature")!)!.message, /^Book's columns: .*'pages'/);
  assert.equal(tracker.severityOf(model), "error");
  column.eSet("feature", "pages");
  await tracker.validate(model);
  assert.equal(about().length, 4);
  assert.equal(tracker.severityOf(column), null);
});

test("groups, partitions, actions and diagram tools have images", async () => {
  const ePackage = await libraryPackage();
  const text = librarianText("model/library.vernacular")
    .replace('<nodes path="writers"', '<nodes path="writers" toolImage="icons/new-writer.svg"');
  const settings = await loadVernacularFiles(ePackage, librarian(text));
  const url = (name: string) => new URL(`icons/${name}`, LIBRARIAN_FILE).href;
  try {
    const books = feature("Library", "books", ePackage) as EReference;
    const presentation = Presentation.fromAnnotations();
    assert.equal(presentation.groupImageOf(books), url("Library-books.svg"));
    assert.equal(presentation.partitionImageOf(books), url("Library-books-partition.svg"));
    assert.equal(presentation.groupImageOf(feature("Writer", "books", ePackage) as EReference), null);
    assert.equal(presentation.groupImage(books, "coded.svg").groupImageOf(books), "coded.svg");
    assert.equal(ObjectAction.setValues(settings.actionsOf(eClass(ePackage, "Book"))[0]).image, url("file-under-science.svg"));
    const palette = paletteOf(settings.diagramsOf(eClass(ePackage, "Library"))[0], presentation);
    assert.deepEqual(palette.objects.map((tool) => tool.image), [url("new-writer.svg"), url("Book.svg")]);
    assert.deepEqual(palette.lines.map((tool) => tool.image), [url("author.svg")]);
  } finally {
    FileSettings.unregister(ePackage);
  }
  await assert.rejects(loadVernacularFiles(ePackage, librarian(librarianText("model/library.vernacular")
    .replace('  <icons name="Book" image="icons/Book.svg">', '  <icons name="Book">\n    <features name="author" image="icons/a.svg"/>'))),
  /Book\.author: only many-valued containment references have groups and partitions to give an icon/);
});

test("diagram tools can have names of their own", async () => {
  const ePackage = await libraryPackage();
  const text = librarianText("model/library.vernacular")
    .replace('<nodes path="writers"', '<nodes path="writers" toolLabel="New Writer"')
    .replace('<edges source="Book"', '<edges source="Book" toolLabel=" Written By "');
  const settings = await loadVernacularFiles(ePackage, librarian(text));
  try {
    const palette = paletteOf(settings.diagramsOf(eClass(ePackage, "Library"))[0], Presentation.fromAnnotations());
    assert.deepEqual(palette.objects.map((tool) => tool.label), ["New Writer", "Book"]);
    assert.deepEqual(palette.lines.map((tool) => tool.label), ["Written By"]);
    assert.equal(palette.lines[0].description, "Line from Book: Author");
  } finally {
    FileSettings.unregister(ePackage);
  }
  await assert.rejects(loadVernacularFiles(ePackage, librarian(text.replace('"New Writer"', '"%"'))),
    /the name of the tool for 'writers': '%' names no key/);
});

test("groups have label templates and decorators, and mistakes in them are reported", async () => {
  const ePackage = await libraryPackage();
  const file = (label: string, condition: string) => librarian(librarianText("model/library.vernacular")
    .replace('<features name="books" order="title">', `$&\n      <grouping label="${label}"/>`)
    .replace(/<features name="books" image="[^>]*>/, `$&\n      <decorators condition="${condition}" image="icons/no-author.svg"/>`));
  try {
    await loadVernacularFiles(ePackage, file("Books ({books#})", "any books: no author"));
    const books = feature("Library", "books", ePackage) as EReference;
    const presentation = Presentation.fromAnnotations();
    assert.equal(presentation.grouping(books.eContainingClass!, books)!.label, "Books ({books#})");
    assert.deepEqual(presentation.groupDecoratorsOf(books).map((each) => each.decoration.image),
      [new URL("icons/no-author.svg", LIBRARIAN_FILE).href]);
  } finally {
    FileSettings.unregister(ePackage);
  }
  await assert.rejects(loadVernacularFiles(ePackage, file("Books ({boks#})", "any books: no autor")), (e: Error) => {
    assert.match(e.message, /Library\.books's group label: .*boks/);
    assert.match(e.message, /Library\.books's group's decorator 'any books: no autor': /);
    return true;
  });
});

test("naming a feature under privacy makes it private", async () => {
  const ePackage = await libraryPackage();
  const pages = eClass(ePackage, "Book").getEStructuralFeature("pages")!;
  const read = async (body: string) => [{ model: await readVernacularFile({ uri: LIBRARIAN_FILE, contents: file(body) }), uri: LIBRARIAN_FILE,
    translations: [librarianText("model/library.properties")] }];
  try {
    registerVernacularFiles(ePackage, await read(`<privacy name="Book"><features name="pages"/></privacy>`));
    assert.equal(Presentation.fromAnnotations().isPrivate(pages), true);
    registerVernacularFiles(ePackage, await read(`<privacy name="Book"><features name="pages" private="false"/></privacy>`));
    assert.equal(Presentation.fromAnnotations().isPrivate(pages), false);
  } finally {
    FileSettings.unregister(ePackage);
  }
});
