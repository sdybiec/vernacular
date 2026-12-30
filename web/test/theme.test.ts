// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

import assert from "node:assert/strict";
import { readdirSync, readFileSync } from "node:fs";
import { test } from "node:test";
import { COLORS } from "../src/ui/theme.ts";

type Name = keyof typeof COLORS;

const luminance = (hex: string) => {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255)
    .map((c) => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
};
/** WCAG 2's contrast of two colors, from 1 to 21. */
const contrast = (a: string, b: string) => {
  const [low, high] = [luminance(a), luminance(b)].sort((x, y) => x - y);
  return (high + 0.05) / (low + 0.05);
};

/** What is written on what, and the least contrast: 4.5 for text, and 3 for lines that say something. */
const TEXT: readonly Name[] = ["text", "muted", "label", "error", "warning", "info", "qualifier", "counter", "decorations"];
const PAIRS: readonly [Name, Name, number][] = [
  ...TEXT.flatMap((name) => (["background", "header", "selection"] as const).map((on): [Name, Name, number] => [name, on, 4.5])),
  ["text", "input", 4.5],
  ["diagram-text", "diagram-node", 4.5],
  ["diagram-text", "diagram-background", 4.5],
  // A half-drawn line, and the outline of what is selected.
  ["focus", "diagram-background", 3],
  ["focus", "diagram-node", 3],
  ...(["focus", "accent"] as const).flatMap((name) => (["background", "header", "input", "selection"] as const)
    .map((on): [Name, Name, number] => [name, on, 3])),
];

for (const theme of ["light", "dark"] as const) {
  test(`the ${theme} theme's text and focus stand out from what they are on`, () => {
    const faint = PAIRS.map(([name, on, least]) => ({ pair: `${name} on ${on}`, least, is: contrast(COLORS[name][theme], COLORS[on][theme]) }))
      .filter(({ is, least }) => is < least).map(({ pair, is }) => `${pair}: ${is.toFixed(2)}`);
    assert.deepEqual(faint, []);
  });
}

test("the elements take their colors from the theme", () => {
  const folder = new URL("../src/ui/", import.meta.url);
  const own = readdirSync(folder).filter((name) => !["theme.ts", "icons.ts"].includes(name)).flatMap((name) =>
    readFileSync(new URL(name, folder), "utf8").split("\n").filter((line) => /^[^/]*[:\s"]#([0-9a-f]{3}|[0-9a-f]{6})\b/i.test(line))
      .map((line) => `${name}: ${line.trim()}`));
  assert.deepEqual(own, []);
});
