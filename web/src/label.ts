// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Label templates, as the desktop's LabelTemplate: `{title}[ by {author}]`, `{books#} books`, `^.name`,
// `{$currency}`, and style tags `<bold>`, `<italic>`, `<qualifier>`, `<counter>` and `<decorations>`.
import { EEnum, type EClass, type EClassifier, type EObject, type EStructuralFeature } from "@emf-sapwood/core";
import { knownValue } from "./known.ts";
import { items } from "./annotations.ts";
import { accepts, follow, isEObject, isMany, ModelPath } from "./path.ts";
import { isPreferenceName, Preferences } from "./preferences.ts";

/** The colors a styled label can use, as the desktop's qualifier, counter and decorations stylers. */
export type LabelColor = "qualifier" | "counter" | "decorations";

/** A run of a styled label's text. */
export interface LabelSegment {
  readonly text: string;
  readonly bold?: boolean;
  readonly italic?: boolean;
  readonly color?: LabelColor;
}

/** How values in a label are shown. */
export interface LabelValueText {
  /** Turns a value into text: an object by its own label, a number, a date and so on. `type` is its feature's, if known. */
  (value: unknown, type?: EClassifier | null): string | null;
}

/** What a template asks about the features it shows; the presentation supplies it. */
export interface LabelFeatures {
  /** Whether a feature holds a password, shown as dots. */
  isPassword?(feature: EStructuralFeature): boolean;
  /** An enumeration value's display name. */
  enumText?(eEnum: EEnum, value: unknown): string | null;
}

/** The dots that stand for a password's value. */
export const PASSWORD_MASK = "\u2022".repeat(8);

const STYLES = ["bold", "italic", "qualifier", "counter", "decorations"] as const;
type StyleName = (typeof STYLES)[number];

type Part =
  | { readonly kind: "literal"; readonly text: string }
  | { readonly kind: "value"; readonly path: ModelPath; readonly count: boolean }
  | { readonly kind: "preference"; readonly name: string }
  | { readonly kind: "optional"; readonly parts: readonly Part[] }
  | { readonly kind: "styled"; readonly style: StyleName; readonly parts: readonly Part[] };

interface Font {
  readonly bold: boolean;
  readonly italic: boolean;
}

/** A compiled label template for objects of one class. */
export class LabelTemplate {
  readonly source: string;
  readonly #parts: readonly Part[];
  /** The paths the label depends on, each starting at the labelled object's class. */
  readonly paths: readonly ModelPath[];

  private constructor(source: string, parts: readonly Part[]) {
    this.source = source;
    this.#parts = parts;
    const paths: ModelPath[] = [];
    walk(parts, (part) => {
      if (part.kind === "value") {
        paths.push(part.path);
      }
    });
    this.paths = paths;
  }

  /**
   * Compiles a template for objects of a class.
   * @throws Error if the template is malformed or names a feature the class doesn't have
   */
  static compile(template: string, eClass: EClass): LabelTemplate {
    return new LabelTemplate(template, new Parser(template, eClass).parse());
  }

  /** The distinct features any path passes through, in the order the template names them, as the desktop's. */
  get features(): EStructuralFeature[] {
    const found = new Set<EStructuralFeature>();
    for (const path of this.paths) {
      for (const step of path.steps) {
        if (step.kind === "feature") {
          found.add(step.feature);
        }
      }
    }
    return [...found];
  }

  /** The preferences the template shows, as `{$name}`. */
  get preferences(): Set<string> {
    const found = new Set<string>();
    walk(this.#parts, (part) => {
      if (part.kind === "preference") {
        found.add(part.name);
      }
    });
    return found;
  }

  /** Whether the template has any style tags. */
  get isStyled(): boolean {
    let styled = false;
    walk(this.#parts, (part) => {
      styled ||= part.kind === "styled";
    });
    return styled;
  }

  /** The label as text. */
  render(object: EObject, valueText: LabelValueText, features: LabelFeatures = {}): string {
    return this.renderStyled(object, valueText, features)
      .map((segment) => segment.text)
      .join("");
  }

  /** The label with its styles, as runs of text; neighboring runs with the same style are joined. */
  renderStyled(object: EObject, valueText: LabelValueText, features: LabelFeatures = {}): LabelSegment[] {
    const segments: LabelSegment[] = [];
    render(this.#parts, object, valueText, features, segments, { bold: false, italic: false }, undefined);
    return segments;
  }

  toString(): string {
    return this.source;
  }
}

function walk(parts: readonly Part[], visit: (part: Part) => void): void {
  for (const part of parts) {
    visit(part);
    if (part.kind === "optional" || part.kind === "styled") {
      walk(part.parts, visit);
    }
  }
}

function render(
  parts: readonly Part[],
  object: EObject,
  valueText: LabelValueText,
  features: LabelFeatures,
  into: LabelSegment[],
  font: Font,
  color: LabelColor | undefined,
): boolean {
  let complete = true;
  for (const part of parts) {
    switch (part.kind) {
      case "literal":
        append(into, part.text, font, color);
        break;
      case "value": {
        const resolved = resolve(part, object);
        const text = resolved === null ? "" : valueOf(part, resolved, valueText, features);
        if (text === null || text.trim() === "") {
          complete = false;
        } else {
          append(into, text, font, color);
        }
        break;
      }
      case "preference": {
        const text = Preferences.default.getString(part.name);
        if (text === null || text.trim() === "") {
          complete = false;
        } else {
          append(into, text, font, color);
        }
        break;
      }
      case "optional": {
        const inner: LabelSegment[] = [];
        if (render(part.parts, object, valueText, features, inner, font, color)) {
          inner.forEach((segment) =>
            append(into, segment.text, { bold: segment.bold === true, italic: segment.italic === true }, segment.color)
          );
        }
        break;
      }
      case "styled": {
        const inner = part.style === "bold" || part.style === "italic"
          ? { bold: font.bold || part.style === "bold", italic: font.italic || part.style === "italic" }
          : font;
        const innerColor = part.style === "bold" || part.style === "italic" ? color : part.style;
        complete = render(part.parts, object, valueText, features, into, inner, innerColor) && complete;
        break;
      }
    }
  }
  return complete;
}

function append(into: LabelSegment[], text: string, font: Font, color: LabelColor | undefined): void {
  if (text === "") {
    return;
  }
  // A color replaces the font, as on the desktop, where a styler sets one or the other.
  const segment: LabelSegment = color !== undefined
    ? { text, color }
    : { text, ...(font.bold ? { bold: true } : {}), ...(font.italic ? { italic: true } : {}) };
  const last = into[into.length - 1];
  if (last !== undefined && last.bold === segment.bold && last.italic === segment.italic && last.color === segment.color) {
    into[into.length - 1] = { ...last, text: last.text + text };
  } else {
    into.push(segment);
  }
}

function resolve(part: { path: ModelPath; count: boolean }, object: EObject): unknown {
  let current: unknown = object;
  for (const step of part.path.steps) {
    if (!isEObject(current)) {
      return null;
    }
    if (step.kind === "container") {
      const container = current.eContainer();
      current = accepts(step, container) ? container : null;
    } else if (step.kind === "incoming") {
      const sources = new Set<unknown>();
      follow(step, current, sources, new Set());
      current = [...sources];
    } else {
      current = knownValue(current, step.feature);
    }
  }
  if (part.count) {
    return current === null || current === undefined ? null : items(current).length;
  }
  if (Array.isArray(current)) {
    return current.length === 0 ? null : current;
  }
  if (current !== null && current !== undefined && typeof (current as { toArray?: unknown }).toArray === "function") {
    return items(current).length === 0 ? null : current;
  }
  return current ?? null;
}

/** A password as dots; an enumeration value by its display name; anything else by `valueText`. */
function valueOf(
  part: { path: ModelPath; count: boolean },
  resolved: unknown,
  valueText: LabelValueText,
  features: LabelFeatures,
): string | null {
  const last = part.path.last;
  if (!part.count && last.kind === "feature") {
    if (features.isPassword?.(last.feature)) {
      return String(resolved) === "" ? "" : PASSWORD_MASK;
    }
    if (last.feature.eType instanceof EEnum && !last.feature.many) {
      return features.enumText?.(last.feature.eType, resolved) ?? valueText(resolved);
    }
    return valueText(resolved, last.feature.eType);
  }
  return valueText(resolved);
}

class Parser {
  readonly #text: string;
  readonly #eClass: EClass;
  #position = 0;

  constructor(text: string, eClass: EClass) {
    this.#text = text;
    this.#eClass = eClass;
  }

  parse(): Part[] {
    const parts = this.#parts(false, []);
    if (this.#position < this.#text.length) {
      throw this.#error("unexpected ']'");
    }
    return parts;
  }

  /** Parses until the end, a `]` closing an optional part, or a closing tag, leaving the position at the closer. */
  #parts(inOptional: boolean, open: readonly StyleName[]): Part[] {
    const text = this.#text;
    const parts: Part[] = [];
    let literal = "";
    const flush = () => {
      if (literal !== "") {
        parts.push({ kind: "literal", text: literal });
        literal = "";
      }
    };
    while (this.#position < text.length) {
      const c = text[this.#position];
      if (c === "\\") {
        if (this.#position + 1 >= text.length) {
          throw this.#error("'\\' at the end");
        }
        literal += text[this.#position + 1];
        this.#position += 2;
      } else if (c === "{") {
        flush();
        parts.push(this.#value());
      } else if (c === "<" && this.#isTag(this.#position)) {
        if (text[this.#position + 1] === "/") {
          if (open.length === 0) {
            throw this.#error(`'${this.#closingTag()}' at ${this.#position} closes nothing`);
          }
          break;
        }
        flush();
        parts.push(this.#styled(open));
      } else if (c === "[") {
        flush();
        const start = this.#position;
        this.#position++;
        const inner = this.#parts(true, open);
        if (this.#position >= text.length || text[this.#position] !== "]") {
          throw this.#error(`'[' at ${start} is not closed`);
        }
        this.#position++;
        parts.push({ kind: "optional", parts: inner });
      } else if (c === "]") {
        if (!inOptional) {
          throw this.#error("unexpected ']'");
        }
        break;
      } else if (c === "}") {
        throw this.#error("unexpected '}'");
      } else {
        literal += c;
        this.#position++;
      }
    }
    flush();
    return parts;
  }

  #isTag(at: number): boolean {
    let next = at + 1;
    if (this.#text[next] === "/") {
      next++;
    }
    return next < this.#text.length && /\p{L}/u.test(this.#text[next]);
  }

  #closingTag(): string {
    const end = this.#text.indexOf(">", this.#position);
    return end < 0 ? this.#text.slice(this.#position) : this.#text.slice(this.#position, end + 1);
  }

  #styled(open: readonly StyleName[]): Part {
    const start = this.#position;
    const end = this.#text.indexOf(">", this.#position);
    if (end < 0) {
      throw this.#error(`'<' at ${start} is not closed`);
    }
    const tag = this.#text.slice(this.#position + 1, end);
    if (!(STYLES as readonly string[]).includes(tag)) {
      throw this.#error(`there is no style '${tag}'; the styles are bold, italic, qualifier, counter and decorations`);
    }
    const style = tag as StyleName;
    const isColor = (name: StyleName) => name !== "bold" && name !== "italic";
    for (const enclosing of open) {
      if (enclosing === style) {
        throw this.#error(`<${tag}> at ${start} is inside another <${tag}>`);
      }
      if (isColor(enclosing) || isColor(style)) {
        throw this.#error(`<${tag}> at ${start} cannot be combined with <${enclosing}>`);
      }
    }
    this.#position = end + 1;
    const inner = this.#parts(false, [...open, style]);
    const expected = `</${tag}>`;
    if (!this.#text.startsWith(expected, this.#position)) {
      if (this.#position >= this.#text.length) {
        throw this.#error(`<${tag}> at ${start} is not closed`);
      }
      throw this.#error(`expected '${expected}' at ${this.#position} but found '${this.#closingTag()}'`);
    }
    this.#position += expected.length;
    return { kind: "styled", style, parts: inner };
  }

  #value(): Part {
    const start = this.#position;
    const end = this.#text.indexOf("}", this.#position);
    if (end < 0) {
      throw this.#error(`'{' at ${start} is not closed`);
    }
    let expression = this.#text.slice(this.#position + 1, end).trim();
    this.#position = end + 1;
    const count = expression.endsWith("#");
    if (count) {
      expression = expression.slice(0, -1).trim();
    }
    if (expression === "") {
      throw this.#error(`empty '{}' at ${start}`);
    }
    if (expression.startsWith("$")) {
      const name = expression.slice(1).trim();
      if (count || !isPreferenceName(name)) {
        throw this.#error(`'{${expression}${count ? "#" : ""}}' is not a preference`);
      }
      return { kind: "preference", name };
    }
    let path: ModelPath;
    try {
      path = ModelPath.parse(this.#eClass, expression);
    } catch (e) {
      throw this.#error((e as Error).message);
    }
    const steps = path.steps;
    steps.forEach((step, i) => {
      const shown = new ModelPath([step]).toString();
      if (step.repeated) {
        throw this.#error(`'${shown}' is followed any number of times, which a label cannot show`);
      }
      if (i < steps.length - 1 && isMany(step)) {
        throw this.#error(`'${shown}' has many values, so '.${new ModelPath([steps[i + 1]])}' cannot follow it`);
      }
    });
    if (count && !isMany(path.last)) {
      throw this.#error(`'#' counts values, but '${expression}' has only one`);
    }
    return { kind: "value", path, count };
  }

  #error(problem: string): Error {
    return new Error(`Label template "${this.#text}" for ${this.#eClass.name}: ${problem}`);
  }
}

/** Whether a group's label is a template: whether it has a brace in it. */
export function isGroupTemplate(groupLabel: string): boolean {
  return groupLabel.includes("{");
}

/**
 * Compiles a group's label if it is a template, for the class that declares the group's reference, else returns null.
 *
 * @throws if the template has a mistake
 */
export function groupTemplate(groupLabel: string | null, owner: EClass): LabelTemplate | null {
  return groupLabel !== null && isGroupTemplate(groupLabel) ? LabelTemplate.compile(groupLabel, owner) : null;
}
