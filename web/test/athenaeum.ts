// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Athenaeum's model for tests, loaded without generated code, in Node and in the page, with the example's behavior.
import type { EPackage } from "@emf-sapwood/core";
import { athenaeumBehavior, loadPackages, PACKAGES, values } from "../examples/athenaeum/behavior.ts";
import type { Behavior } from "../src/behavior.ts";

export { PACKAGES, values };

/** Loads the packages from their files' texts, in PACKAGES' order, with the behavior the browser's Athenaeum gives them. */
export async function loadAthenaeum(texts: readonly string[]): Promise<{ packages: EPackage[]; behavior: Behavior }> {
  const packages = await loadPackages(PACKAGES.map((name) => `mem:/model/${name}.ecore`), texts);
  return { packages, behavior: athenaeumBehavior(packages) };
}
