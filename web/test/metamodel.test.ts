// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { VERNACULAR_ECORE } from "../src/metamodel.ts";
import { FILE_NS_URI, vernacularPackage } from "../src/file.ts";

test("the embedded metamodel is the model bundle's vernacular.ecore (run npm run embed if not)", () => {
  const ecore = readFileSync(
    new URL("../../bundles/com.humanfactor.emf.vernacular.model/model/vernacular.ecore", import.meta.url),
    "utf8",
  );
  assert.equal(VERNACULAR_ECORE, ecore);
});

test("the metamodel reads, with the file namespace", async () => {
  const ePackage = await vernacularPackage();
  assert.equal(ePackage.nsURI, FILE_NS_URI);
  assert.ok(ePackage.getEClassifier("VernacularModel"));
});
