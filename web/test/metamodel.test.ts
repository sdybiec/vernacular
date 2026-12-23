// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { test } from "node:test";
import { fileURLToPath } from "node:url";
import { VERNACULAR_ECORE } from "../src/metamodel.ts";
import { FILE_NS_URI, vernacularPackage } from "../src/file.ts";

test("the embedded metamodel is the model bundle's vernacular.ecore (run npm run embed if not)", () => {
  const script = fileURLToPath(new URL("../scripts/embed-metamodel.mjs", import.meta.url));
  const check = spawnSync(process.execPath, [script, "--check"], { encoding: "utf8" });
  assert.equal(check.status, 0, check.stderr);
  assert.doesNotMatch(VERNACULAR_ECORE, /derived="true"|settingDelegates|2002\/Ecore#\/\/EClass/);
});

test("the metamodel reads, with the file namespace", async () => {
  const ePackage = await vernacularPackage();
  assert.equal(ePackage.nsURI, FILE_NS_URI);
  assert.ok(ePackage.getEClassifier("VernacularModel"));
});
