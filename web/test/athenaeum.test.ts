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
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { ResourceSet, type EClass, type EDataType, type EObject } from "@emf-sapwood/core";
import { loadXmi, saveXmi } from "@emf-sapwood/xmi";
import { Behavior, modelPackages, Validator } from "../src/index.ts";
import { loadEcore } from "../src/metamodels.ts";

const EXAMPLE = new URL("../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/", import.meta.url);
const text = (path: string) => readFileSync(new URL(path, EXAMPLE), "utf8");

test("Athenaeum's packages and small library load, validate and save in the browser core", async () => {
  const names = ["athenaeum", "catalog", "people", "circulation"];
  const [library, catalog, people, circulation] = await loadEcore(names.map((name) =>
    ({ uri: new URL(`model/${name}.ecore`, EXAMPLE).href, contents: text(`model/${name}.ecore`) })));
  assert.deepEqual(modelPackages(library).map((each) => each.name).sort(), [...names].sort());

  const values = (object: EObject, name: string) => [...object.eGet(name) as Iterable<EObject>];
  const feature = (ePackage: typeof library, owner: string, name: string) =>
    (ePackage.getEClassifier(owner) as EClass).getEStructuralFeature(name)!;
  Behavior.create()
    .conversion(people.getEClassifier("Date") as EDataType, (day) => new Date(`${day}T00:00`), (day: Date) =>
      `${day.getFullYear()}-${`${day.getMonth() + 1}`.padStart(2, "0")}-${`${day.getDate()}`.padStart(2, "0")}`)
    .derived(feature(catalog, "Writer", "workCount"), (writer) => values(writer, "works").length, "works")
    .derived(feature(circulation, "Copy", "onLoan"), (copy) => values(copy, "loans").some((loan) => loan.eGet("returned") == null), "loans.returned")
    .derived(feature(circulation, "Loan", "overdue"), (loan) => loan.eGet("returned") == null && (loan.eGet("due") as Date) < new Date(), "due, returned")
    .install();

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
