// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0
import assert from "node:assert/strict";
import { cpSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { test } from "node:test";
import { generateBrowserApplication, parseFiles, parseVersions, readEcores, readGenModel, render, starterFile, templatesFolder }
  from "../src/generate/index.ts";
import { format } from "../src/generate/model.ts";
import { npmName } from "../src/generate/names.ts";

const TESTS = fileURLToPath(new URL("../../tests/com.humanfactor.emf.vernacular.app.codegen.tests/snapshots/", import.meta.url));
const LIBRARY_ECORE = fileURLToPath(new URL(
  "../../examples/com.humanfactor.emf.vernacular.examples.library/model/versions/2.0.0/library.ecore", import.meta.url));

function workspace(): string {
  const folder = mkdtempSync(join(tmpdir(), "vernacular-generate-"));
  cpSync(join(TESTS, "inputs"), folder, { recursive: true });
  return folder;
}

test("writes Librarian's browser application as the Java generator does, byte for byte", async (t) => {
  const folder = workspace();
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  // As in BrowserSnapshotTest: the desktop application is there first, with its model file.
  mkdirSync(join(folder, "librarian.app/model"), { recursive: true });
  writeFileSync(join(folder, "librarian.app/model/library.vernacular"), "");
  const model = await readGenModel(join(folder, "librarian/model/library.genmodel"), { workspace: folder });
  const result = generateBrowserApplication(model, { out: join(folder, "librarian.web"), workspace: folder });
  assert.deepEqual(result.problems, []);
  const files = parseFiles(readFileSync(join(templatesFolder(), "files.txt"), "utf8")).map((each) => each.path);
  assert.deepEqual([...result.written].sort(), [...files].sort());
  for (const file of files) {
    assert.equal(readFileSync(join(folder, "librarian.web", file), "utf8"), readFileSync(join(TESTS, "browser", file), "utf8"),
      `${file} differs from the Java generator's`);
  }
});

test("writes the starter model file as the Java generator does, byte for byte", async () => {
  const folder = workspace();
  try {
    const model = await readGenModel(join(folder, "snapshot.library/model/library.genmodel"), { workspace: folder });
    assert.equal(starterFile(model.packages[0]), readFileSync(join(TESTS, "library.vernacular.txt"), "utf8"));
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
});

test("writes a starter of its own without a desktop application, and keeps the application's own files", async (t) => {
  const folder = workspace();
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  const model = await readGenModel(join(folder, "librarian/model/library.genmodel"), { workspace: folder });
  const out = join(folder, "librarian.web");
  const first = generateBrowserApplication(model, { out, workspace: folder });
  assert.ok(first.written.includes("model/library.vernacular"));
  assert.match(readFileSync(join(out, "build.mjs"), "utf8"), /^const MODEL_FILES = "model";$/m);
  writeFileSync(join(out, "src/behavior.ts"), "// mine\n");
  const second = generateBrowserApplication(model, { out, workspace: folder });
  assert.deepEqual([...second.kept].sort(), [".gitignore", "README.md", "src/behavior.ts"]);
  assert.equal(readFileSync(join(out, "src/behavior.ts"), "utf8"), "// mine\n");
});

test("generates from .ecore files alone, with EMF's defaults", async (t) => {
  const folder = mkdtempSync(join(tmpdir(), "vernacular-generate-"));
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  cpSync(LIBRARY_ECORE, join(folder, "model/library.ecore"), { recursive: true });
  const model = await readEcores([join(folder, "model/library.ecore")], new Map([["webCheckouts", "/work/"]]));
  assert.equal(model.modelName, "Library");
  const out = join(folder, "Library App");
  const result = generateBrowserApplication(model, { out });
  assert.deepEqual(result.problems, []);
  const manifest = JSON.parse(readFileSync(join(out, "package.json"), "utf8"));
  assert.equal(manifest.name, "library-app");
  assert.equal(manifest.dependencies["@humanfactor/vernacular-web"], "file:/work/vernacular/web");
  assert.match(readFileSync(join(out, "build.mjs"), "utf8"), /^  "\.\.\/model\/library\.ecore",$/m);
  const starter = readFileSync(join(out, "model/library.vernacular"), "utf8");
  assert.match(starter, /<language name="Book" label="\{title\}"\/>/);
  assert.match(starter, /modelVersion="2\.0\.0"/);
  assert.doesNotMatch(starter, /feature="books"/, "containments aren't columns");
});

test("stops when the model has no root class, and reports mistakes in the settings", async () => {
  const model = await readEcores([LIBRARY_ECORE], new Map([["webVellum", "yes"], ["colour", "red"], ["offline", "true"]]));
  const folder = mkdtempSync(join(tmpdir(), "vernacular-generate-"));
  try {
    const result = generateBrowserApplication(model, { out: folder });
    assert.deepEqual(result.problems, [
      "Unknown application setting 'colour'. The settings are cdo, extension, itemProviders, name, offline, packageName, pluginId, projectDirectory, rootClass, validation, webCheckouts, webProjectDirectory, webVellum.",
      "The application setting offline is for models on a CDO server; set cdo to 'true' too.",
      "The application setting webVellum is 'yes'; it must be one of true, false.",
    ]);
    const none = await readEcores([LIBRARY_ECORE], new Map([["rootClass", "Shelf"]]));
    assert.throws(() => generateBrowserApplication(none, { out: folder }), /The root class Shelf is not a class of this GenModel/);
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
});

test("fills templates as the Java renderer does", () => {
  assert.equal(render("a {{x}}\n{{#on}}\nyes\n{{/on}}\n{{^on}}\nno\n{{/on}}\n", { x: "$1 \\n", on: false }), "a $1 \\n\nno\n");
  assert.equal(render("{{#list}}\n- {{v}} {{w}}\n{{/list}}\n", { w: "!", list: [{ v: "1" }, { v: "2", w: "?" }] }), "- 1 !\n- 2 ?\n");
  assert.equal(render("a\r\nb", {}), "a\nb\n");
  assert.equal(render("${a} {b} {{ c }}", {}), "${a} {b} {{ c }}\n");
  assert.throws(() => render("{{x}}", {}), /names x, which has no value/);
  assert.throws(() => render("{{#on}}\n", { on: true }), /isn't closed/);
  assert.throws(() => render("{{/on}}\n", {}), /closes on, which isn't open/);
  assert.deepEqual(parseVersions("# c\nb = 2\na=1\n"), { a: "1", b: "2" });
});

test("formats and names as EMF does", () => {
  assert.equal(format("BookCopy", " ", "Library"), "Book Copy");
  assert.equal(format("LibraryBranch", " ", "Library"), "Branch");
  assert.equal(format("URLLink", " ", null), "URL Link");
  assert.equal(npmName("Library Web"), "library-web");
  assert.ok(existsSync(join(templatesFolder(), "main.ts.template")));
});
