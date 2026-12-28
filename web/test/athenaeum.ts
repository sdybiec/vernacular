// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Athenaeum's model for tests, loaded without generated code, in Node and in the page.
import type { EClass, EDataType, EObject, EPackage } from "@emf-sapwood/core";
import { Behavior } from "../src/behavior.ts";
import { loadEcore } from "../src/metamodels.ts";

/** The model's packages, the library's first: each has a file of its own. */
export const PACKAGES = ["athenaeum", "catalog", "people", "circulation"] as const;

/** What an object's many-valued feature holds. */
export const values = (object: EObject, name: string) => [...object.eGet(name) as Iterable<EObject>];

/** Loads the packages from their files' texts, in PACKAGES' order, and the derived values generated code has by hand. */
export async function loadAthenaeum(texts: readonly string[]): Promise<{ packages: EPackage[]; behavior: Behavior }> {
  const packages = await loadEcore(PACKAGES.map((name, i) => ({ uri: `mem:/model/${name}.ecore`, contents: texts[i] })));
  const [, catalog, people, circulation] = packages;
  const feature = (ePackage: EPackage, owner: string, name: string) =>
    (ePackage.getEClassifier(owner) as EClass).getEStructuralFeature(name)!;
  const behavior = Behavior.create()
    .conversion(people.getEClassifier("Date") as EDataType, (day) => new Date(`${day}T00:00`), (day: Date) =>
      `${day.getFullYear()}-${`${day.getMonth() + 1}`.padStart(2, "0")}-${`${day.getDate()}`.padStart(2, "0")}`)
    .derived(feature(catalog, "Writer", "workCount"), (writer) => values(writer, "works").length, "works")
    .derived(feature(circulation, "Copy", "onLoan"), (copy) => values(copy, "loans").some((loan) => loan.eGet("returned") == null), "loans.returned")
    .derived(feature(circulation, "Loan", "overdue"), (loan) => loan.eGet("returned") == null && (loan.eGet("due") as Date) < new Date(), "due, returned");
  return { packages, behavior };
}
