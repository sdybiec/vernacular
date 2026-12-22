// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The browser application's templates, filled in as the Java renderer, BrowserTemplate in the app.codegen bundle, fills
// them, so both write the same bytes. A template's lines are written as they are, with {{name}} replaced by text; a
// line holding only {{#name}}, {{^name}} or {{/name}} opens, inverts or closes a section, kept when its value is true
// or a list that isn't empty (a list repeats the section once per item, whose values come first), and isn't written.

/** A file of the browser application: its template, where it goes, and whether it is written only once. */
export interface TemplateFile {
  readonly template: string;
  readonly path: string;
  readonly once: boolean;
}

/** A value a template is filled in with: text, a flag, or a list of values for a section to repeat. */
export type TemplateValue = string | boolean | readonly TemplateValues[];

/** Values by name. */
export interface TemplateValues {
  readonly [name: string]: TemplateValue;
}

const TAG = /^\s*\{\{([#^/])(\w+)\}\}\s*$/;
const PLACEHOLDER = /\{\{(\w+)\}\}/g;

/** The files `files.txt` lists: one a line, as `template path`, with `once` after a file written only once. */
export function parseFiles(text: string): TemplateFile[] {
  const files: TemplateFile[] = [];
  for (const line of text.split("\n")) {
    const trimmed = line.trim();
    if (trimmed === "" || trimmed.startsWith("#")) {
      continue;
    }
    const parts = trimmed.split(/\s+/);
    files.push({ template: parts[0], path: parts[1], once: parts.length > 2 && parts[2] === "once" });
  }
  return files;
}

/** The versions `versions.properties` gives, by key in key order. */
export function parseVersions(text: string): Record<string, string> {
  const versions: Record<string, string> = {};
  const entries: [string, string][] = [];
  for (const line of text.replace(/\r\n/g, "\n").split("\n")) {
    const trimmed = line.trimStart();
    if (trimmed === "" || trimmed.startsWith("#") || trimmed.startsWith("!")) {
      continue;
    }
    const at = trimmed.search(/[=:]/);
    entries.push(at < 0 ? [trimmed.trim(), ""] : [trimmed.slice(0, at).trim(), trimmed.slice(at + 1).trimStart()]);
  }
  entries.sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0)).forEach(([key, value]) => (versions[key] = value));
  return versions;
}

/**
 * Fills in a template.
 * @throws Error if the template names an unknown value, uses one of the wrong kind, or leaves a section open
 */
export function render(template: string, values: TemplateValues): string {
  const lines = template.replace(/\r\n/g, "\n").split("\n");
  if (lines.length > 0 && lines[lines.length - 1] === "") {
    lines.pop();
  }
  const out: string[] = [];
  section(lines, 0, null, [values], out, true);
  return out.join("");
}

function section(lines: readonly string[], start: number, closing: string | null, scopes: TemplateValues[], out: string[],
  write: boolean): number {
  let i = start;
  while (i < lines.length) {
    const line = lines[i];
    const tag = TAG.exec(line);
    if (tag === null) {
      if (write) {
        out.push(substitute(line, scopes, i), "\n");
      }
      i++;
      continue;
    }
    const [, kind, name] = tag;
    if (kind === "/") {
      if (name !== closing) {
        throw new Error(`Line ${i + 1} closes ${name}, which isn't open`);
      }
      return i + 1;
    }
    const value = write ? lookup(name, scopes, i) : undefined;
    if (kind === "#" && Array.isArray(value) && value.length > 0) {
      let next = i + 1;
      for (const item of value as readonly unknown[]) {
        if (typeof item !== "object" || item === null || Array.isArray(item)) {
          throw new Error(`The list ${name} holds something other than values`);
        }
        scopes.unshift(item as TemplateValues);
        next = section(lines, i + 1, name, scopes, out, true);
        scopes.shift();
      }
      i = next;
    } else {
      const on = write && (kind === "#" ? isSet(name, value, i) : !isSet(name, value, i));
      i = section(lines, i + 1, name, scopes, out, on);
    }
  }
  if (closing !== null) {
    throw new Error(`The section ${closing} isn't closed`);
  }
  return i;
}

function isSet(name: string, value: unknown, line: number): boolean {
  if (typeof value === "boolean") {
    return value;
  }
  if (Array.isArray(value)) {
    return value.length > 0;
  }
  throw new Error(`Line ${line + 1} opens a section on ${name}, which is neither true or false nor a list`);
}

function substitute(line: string, scopes: readonly TemplateValues[], index: number): string {
  return line.replace(PLACEHOLDER, (_, name: string) => {
    const value = lookup(name, scopes, index);
    if (typeof value !== "string") {
      throw new Error(`Line ${index + 1} puts ${name} in the text, but it isn't text`);
    }
    return value;
  });
}

function lookup(name: string, scopes: readonly TemplateValues[], line: number): TemplateValue {
  for (const scope of scopes) {
    if (Object.hasOwn(scope, name)) {
      return scope[name];
    }
  }
  throw new Error(`Line ${line + 1} names ${name}, which has no value`);
}
