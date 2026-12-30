/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

export type { Theme } from "../preferences.ts";

/** A color in the light theme and in the dark one. */
export interface ThemeColor {
  readonly light: string;
  readonly dark: string;
}

/**
 * The colors every element uses, by name. A page changes one by setting the custom property `--vn-` and its name on an
 * element or any of its ancestors, which then holds in both themes; `light-dark(…, …)` gives one for each.
 */
export const COLORS = {
  text: { light: "#1d1d1f", dark: "#f2f2f7" },
  background: { light: "#ffffff", dark: "#1c1c1e" },
  /** Behind menu bars, tool bars, tabs and table headers. */
  header: { light: "#f5f5f7", dark: "#2c2c2e" },
  /** Behind what is typed in. */
  input: { light: "#ffffff", dark: "#2c2c2e" },
  selection: { light: "#dbe9fb", dark: "#17406d" },
  border: { light: "#d2d2d7", dark: "#48484a" },
  muted: { light: "#66666b", dark: "#b4b4ba" },
  /** The names of a form's fields. */
  label: { light: "#3a3a3c", dark: "#d1d1d6" },
  accent: { light: "#0b63ce", dark: "#5eb0ff" },
  focus: { light: "#0b63ce", dark: "#5eb0ff" },
  error: { light: "#c4161c", dark: "#ff9d94" },
  warning: { light: "#8a5a00", dark: "#f0b94d" },
  info: { light: "#0b63ce", dark: "#7cc0ff" },
  /** The parts of a styled label. */
  qualifier: { light: "#66666b", dark: "#b4b4ba" },
  counter: { light: "#0b63ce", dark: "#7cc0ff" },
  decorations: { light: "#7f6400", dark: "#e3c04f" },
  /** Behind a diagram. One that declares a color without a value for the dark theme is light in both themes. */
  "diagram-background": { light: "#fafafa", dark: "#1c1c1e" },
  /** What fills a node that declares no color. */
  "diagram-node": { light: "#ffffff", dark: "#2c2c2e" },
  /** The names, outlines and lines of a diagram that declare no color. */
  "diagram-text": { light: "#444444", dark: "#e5e5ea" },
} as const satisfies Record<string, ThemeColor>;

/** Borders that are lighter or stronger than others, unless the page sets `--vn-border`, which is then all of them. */
const BORDERS = {
  "border-soft": { light: "#e5e5ea", dark: "#38383a" },
  "border-strong": { light: "#c7c7cc", dark: "#636366" },
} as const satisfies Record<string, ThemeColor>;

/** A color as CSS: the value of the theme the element is in. */
export const pair = ({ light, dark }: ThemeColor) => light === dark ? light : `light-dark(${light}, ${dark})`;

/** Gives an element's own CSS the theme's colors and font, as `var(--_text)` and so on. */
export const THEME_STYLE = `
:host {
  --_font: var(--vn-font, 14px/1.4 system-ui, sans-serif);
${Object.entries(COLORS).map(([name, color]) => `  --_${name}: var(--vn-${name}, ${pair(color)});`).join("\n")}
${Object.entries(BORDERS).map(([name, color]) => `  --_${name}: var(--vn-border, ${pair(color)});`).join("\n")}
}
`;
