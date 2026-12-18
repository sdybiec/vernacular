// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Decorators, as the desktop's Decorator: an image over a corner of an object's icon while a condition holds.
import type { EClass, EObject } from "@emf-sapwood/core";
import { Condition } from "./condition.ts";
import { ModelPath } from "./path.ts";

/** The corners of an icon a decoration goes on. */
export type Corner = "topLeft" | "topRight" | "bottomLeft" | "bottomRight";

/** Where a decoration goes when none is named. */
export const DEFAULT_CORNER: Corner = "topRight";

/** An image on a corner; of several on one corner, the highest priority shows. */
export interface Decoration {
  /** The image: a URL, resolved against the model file it came from. */
  readonly image: string;
  readonly corner: Corner;
  readonly priority: number;
}

/** A decoration shown while a condition holds. */
export class Decorator {
  readonly condition: (object: EObject) => boolean;
  /** The paths the condition reads, so decorations are checked again when a value on one changes. */
  readonly paths: readonly ModelPath[];
  /** The preferences the condition reads. */
  readonly preferences: ReadonlySet<string>;
  readonly decoration: Decoration;

  constructor(
    condition: (object: EObject) => boolean,
    paths: readonly ModelPath[],
    decoration: Decoration,
    preferences: Iterable<string> = [],
  ) {
    this.condition = condition;
    this.paths = [...paths];
    this.decoration = decoration;
    this.preferences = new Set(preferences);
  }

  /** A decorator from a parsed condition. */
  static when(condition: Condition, image: string, corner: Corner = DEFAULT_CORNER, priority = 0): Decorator {
    return new Decorator((object) => condition.test(object), condition.paths, { image, corner, priority }, condition.preferences);
  }

  /** A decorator with a condition in code, reading `paths` from the object. */
  static of(
    eClass: EClass,
    condition: (object: EObject) => boolean,
    image: string,
    corner: Corner = DEFAULT_CORNER,
    priority = 0,
    ...paths: string[]
  ): Decorator {
    return new Decorator(condition, paths.map((each) => ModelPath.parse(eClass, each)), { image, corner, priority });
  }

  /**
   * Reads decorators separated by `;`, each `IMAGE when CONDITION [at CORNER] [priority N]`, as a presentation
   * annotation gives them.
   * @param image resolves an image path, such as one relative to the model
   * @throws Error if one is wrong; the message starts with it
   */
  static parseList(eClass: EClass, spec: string, image: (path: string) => string = (path) => path): Decorator[] {
    const decorators: Decorator[] = [];
    for (const raw of spec.split(";")) {
      const entry = raw.trim();
      if (entry === "") {
        continue;
      }
      const match = /^(.+?)\s+when\s+(.+?)(?:\s+at\s+(\S+))?(?:\s+priority\s+(-?\d+))?$/s.exec(entry);
      if (match === null) {
        throw new Error(`In '${entry}', expected IMAGE when CONDITION [at CORNER] [priority N]`);
      }
      let corner: Corner;
      try {
        corner = match[3] === undefined ? DEFAULT_CORNER : parseCorner(match[3]);
      } catch (e) {
        throw new Error(`In '${entry}', ${(e as Error).message}`, { cause: e });
      }
      let condition: Condition;
      try {
        condition = Condition.parse(eClass, match[2].trim());
      } catch (e) {
        throw new Error(`In decorator '${match[2].trim()}', ${(e as Error).message}`, { cause: e });
      }
      decorators.push(Decorator.when(condition, image(match[1].trim()), corner, match[4] === undefined ? 0 : Number(match[4])));
    }
    return decorators;
  }

  /** The decoration, if the condition holds for `object`. */
  apply(object: EObject): Decoration | null {
    return this.condition(object) ? this.decoration : null;
  }
}

const CORNERS: readonly Corner[] = ["topLeft", "topRight", "bottomLeft", "bottomRight"];

/**
 * A corner from its name, ignoring case, `-` and `_`: `topLeft`, `top-left`, `TOP_LEFT`.
 * @throws Error if there is no such corner
 */
export function parseCorner(text: string): Corner {
  const plain = text.trim().replaceAll("-", "").replaceAll("_", "").toLowerCase();
  const found = CORNERS.find((corner) => corner.toLowerCase() === plain);
  if (found === undefined) {
    throw new Error(`there is no corner '${text.trim()}'; the corners are topLeft, topRight, bottomLeft and bottomRight`);
  }
  return found;
}
