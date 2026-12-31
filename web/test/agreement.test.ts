// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The TypeScript core shows Librarian's agreement library as the snapshot says, which the Java core also checks
// (LibrarianAgreementTest): one model file, the same labels, decorators, navigator, groups, table, tree-table, derived values,
// initial values, choices, taken keys, problems, Find results, deletion plans, drops and pastes, combined duplicates, the books exported as CSV and diagrams.
// There is a snapshot in English and one in German. UPDATE_SNAPSHOT=1 rewrites them, for a change both cores make.
import assert from "node:assert/strict";
import { readFileSync, writeFileSync } from "node:fs";
import { test } from "node:test";
import { SNAPSHOTS, typeScriptReport } from "./agreement/report.ts";

for (const [language, snapshot] of Object.entries(SNAPSHOTS)) {
  test(`the TypeScript core agrees with the snapshot both cores share, in ${language}`, async () => {
    const report = await typeScriptReport(language);
    if (process.env.UPDATE_SNAPSHOT === "1") {
      writeFileSync(snapshot, report);
    }
    assert.equal(report, readFileSync(snapshot, "utf8"));
  });
}
