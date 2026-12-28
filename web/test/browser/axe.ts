// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Runs axe-core, for WCAG 2.2 level AA, over a page as it is.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import type { AxeResults, RunOptions } from "axe-core";
import type { Page } from "playwright";

const AXE = readFileSync(createRequire(import.meta.url).resolve("axe-core/axe.min.js"), "utf8");
const OPTIONS: RunOptions = {
  runOnly: ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa"],
  // Level AA's least size of a target, which axe-core leaves off unless it is asked for.
  rules: { "target-size": { enabled: true } },
  resultTypes: ["violations"],
};

type Axe = { axe: { run(context: Document, options: RunOptions): Promise<AxeResults> } };

/** Fails with what axe-core finds wrong on the page as it is, in each theme. */
export async function check(page: Page, what: string): Promise<void> {
  if (!await page.evaluate(() => "axe" in window)) {
    await page.evaluate(AXE);
  }
  const found: string[] = [];
  for (const colorScheme of ["light", "dark"] as const) {
    await page.emulateMedia({ colorScheme });
    const { violations } = await page.evaluate((options) => (window as unknown as Axe).axe.run(document, options), OPTIONS);
    found.push(...violations.flatMap(({ id, nodes }) => nodes.map((node) =>
      `${what}, ${colorScheme}: ${id}: ${node.target.flat().join(" >> ")}: ${node.failureSummary?.split("\n").slice(1).join("; ").trim()}`)));
  }
  assert.deepEqual(found, []);
}
