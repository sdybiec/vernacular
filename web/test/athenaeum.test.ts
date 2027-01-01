// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Athenaeum's model without generated code: its four packages load together, and its small library reads, validates and
// is saved as the desktop's generated code does.
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { test } from "node:test";
import { ResourceSet, type EObject } from "@emf-sapwood/core";
import { loadXmi, saveXmi } from "@emf-sapwood/xmi";
import { Behavior, loadVernacularFiles, modelPackages, resolveFeatureMaps, translationsBeside, Validator } from "../src/index.ts";
import { loadAthenaeum, PACKAGES, values } from "./athenaeum.ts";

const EXAMPLE = new URL("../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/", import.meta.url);
const text = (path: string) => readFileSync(new URL(path, EXAMPLE), "utf8");

test("Athenaeum's packages and small library load, validate and save in the browser core", async () => {
  const { packages, behavior } = await loadAthenaeum(PACKAGES.map((name) => text(`model/${name}.ecore`)));
  const [library] = packages;
  assert.deepEqual(modelPackages(library).map((each) => each.name).sort(), [...PACKAGES].sort());
  behavior.install();

  const set = new ResourceSet();
  modelPackages(library).forEach((each) => set.packageRegistry.register(each));
  const resource = set.createResource("mem:/small.athenaeum");
  const small = text("data/small.athenaeum");
  loadXmi(resource, small);
  assert.deepEqual([...resource.errors], []);
  const root = resource.contents.get(0);
  assert.equal(values(root, "books").length, 300);
  const various = values(root, "writers")[0];
  assert.equal(various.eGet("lastName"), "Various");
  assert.equal(various.eGet("workCount"), values(various, "works").length);
  const [list] = values(root, "readingLists");
  assert.deepEqual([...list.eGet("items") as Iterable<{ eStructuralFeature: { name: string } }>].slice(0, 3)
    .map((entry) => entry.eStructuralFeature.name), ["recordings", "books", "books"], "one order for both");

  const validator = Validator.fromAnnotations(modelPackages(library));
  assert.deepEqual((await validator.validate(root)).map((problem) => problem.message), []);
  const loan = values(values(root, "branches")[0], "loans")[0];
  ((loan.eGet("copy") as EObject).eGet("work") as EObject).eSet("referenceOnly", true);
  assert.ok((await validator.validate(root)).some((problem) => problem.rule === "circulation.Loan.mayBeLent"));
  ((loan.eGet("copy") as EObject).eGet("work") as EObject).eSet("referenceOnly", false);
  assert.equal(saveXmi(resource).trim(), small.trim());
  Behavior.uninstall(library);
});

test("what a file's reading lists link to is found when it is opened, and what isn't there stays a link", async () => {
  const { packages: [library] } = await loadAthenaeum(PACKAGES.map((name) => text(`model/${name}.ecore`)));
  const file = (last: string) => `<?xml version="1.0" encoding="UTF-8"?>
<athenaeum:Library xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:athenaeum="${library.nsURI}">
  <books title="Emma"/>
  <recordings title="Aida"/>
  <readingLists title="All">
    <recordings href="#//@recordings.0"/>
    <books href="#//@books.0"/>
    ${last}
  </readingLists>
</athenaeum:Library>`;
  for (const last of ["<books href=\"#//@books.7\"/>", "<books href=\"other.athenaeum#//@books.0\"/>", "<books href=\"#//@recordings.0\"/>"]) {
    const set = new ResourceSet();
    modelPackages(library).forEach((each) => set.packageRegistry.register(each));
    const resource = set.createResource("mem:/links.athenaeum");
    loadXmi(resource, file(last));
    const root = resource.contents.get(0);
    resolveFeatureMaps(set, root);
    const items = [...values(root, "readingLists")[0].eGet("items") as Iterable<{ value: EObject }>].map((each) => each.value);
    assert.equal(items[0], values(root, "recordings")[0]);
    assert.equal(items[1], values(root, "books")[0], last);
    assert.equal(items[2].eIsProxy(), true, last);
    assert.equal([...set.resources].length, 1, "nothing was loaded for it");
  }
});

test("the rules' messages are in the user's language", async () => {
  for (const [language, ...expected] of [
    ["en", "This work stays in the library, so In the Old Lion to ", " may not borrow for now.", "Card number should be 8 digits."],
    ["de", "Dieses Werk bleibt in der Bibliothek, daher kann In the Old Lion to ", ": Diese Person darf derzeit nichts ausleihen.", "sollte aus 8 Ziffern bestehen."],
  ]) {
    const { packages } = await loadAthenaeum(PACKAGES.map((name) => text(`model/${name}.ecore`)));
    for (const [i, name] of PACKAGES.entries()) {
      await loadVernacularFiles(packages[i], {
        uri: `mem:/${name}.vernacular`,
        contents: text(`model/${name}.vernacular`),
        translations: await translationsBeside(`model/${name}.vernacular`, language, async (path) =>
          existsSync(new URL(path, EXAMPLE)) ? text(path) : null),
      });
    }
    const [library] = packages;
    const set = new ResourceSet();
    modelPackages(library).forEach((each) => set.packageRegistry.register(each));
    const resource = set.createResource("mem:/small.athenaeum");
    loadXmi(resource, text("data/small.athenaeum"));
    const root = resource.contents.get(0);
    const loan = values(values(root, "branches")[0], "loans")[0];
    loan.eSet("returned", null);
    ((loan.eGet("copy") as EObject).eGet("work") as EObject).eSet("referenceOnly", true);
    (loan.eGet("borrower") as EObject).eSet("blocked", true);
    (loan.eGet("borrower") as EObject).eSet("cardNumber", "12");
    const messages = (await Validator.fromAnnotations(modelPackages(library)).validate(root)).map((problem) => problem.message);
    for (const text of expected) {
      assert.ok(messages.some((message) => message.includes(text)), `${text} in ${messages.join("\n")}`);
    }
  }
});
