/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/**
 * What a document kept on a server shows beyond a file's (docs/customization.md, Stage 27): the overlays for new,
 * changed and conflicting objects and for a document that is out of date, and the choices the conflict dialog offers,
 * as the desktop's SharedStateAdapterFactory and ConflictChoices give them.
 */
import { EAttribute, type EObject, type EStructuralFeature } from "@emf-sapwood/core";
import type { Corner, Decoration } from "./decorators.ts";
import type { Conflict, Resolution, VernacularDocument } from "./document.ts";
import { PASSWORD_MASK } from "./label.ts";

/** The names of Bindery's overlay and action icons (`@humanfactor/bindery-web/icons/<name>.svg`). */
export type OfflineIcon =
  | "ovr_new" | "ovr_changed" | "ovr_conflict" | "ovr_out_of_date"
  | "checkout" | "share" | "commit" | "update" | "sync";

/** Where Bindery's icons are served from, ending in `/`; null until the app says, and then no overlays are drawn. */
let iconBase: string | null = null;

/**
 * Says where the app serves Bindery's icons (the folder `@humanfactor/bindery-web/icons/`), so documents kept on a
 * server show their overlays and the File menu its icons. Null, the default, shows neither.
 */
export function setOfflineIcons(base: string | null): void {
  iconBase = base === null ? null : base.endsWith("/") ? base : `${base}/`;
}

/** An icon's URL, or null when the app hasn't said where Bindery's icons are. */
export function offlineIcon(name: OfflineIcon): string | null {
  return iconBase === null ? null : `${iconBase}${name}.svg`;
}

/** Above the model's own decorators, as the desktop's shared-state overlays are. */
const STATE_PRIORITY = 150;
/** Below a conflict, on the same corner, as on the desktop. */
const OUT_OF_DATE_PRIORITY = 149;

/**
 * The overlays a document kept on a server adds to an object's icon: new and changed on the top left, a conflict on
 * the top right, and, on the root while the server has a newer version, out of date on the top right. None for a file.
 */
export function stateDecorations(model: VernacularDocument, object: EObject): Map<Corner, Decoration> {
  const overlays = new Map<Corner, Decoration>();
  if (!model.isOffline) {
    return overlays;
  }
  const add = (name: OfflineIcon, corner: Corner, priority: number) => {
    const image = offlineIcon(name);
    const current = overlays.get(corner);
    if (image !== null && (current === undefined || priority > current.priority)) {
      overlays.set(corner, { image, corner, priority });
    }
  };
  const state = model.elementState(object);
  if (state === "NEW") {
    add("ovr_new", "topLeft", STATE_PRIORITY);
  } else if (state === "CHANGED") {
    add("ovr_changed", "topLeft", STATE_PRIORITY);
  } else if (state === "CONFLICT") {
    add("ovr_conflict", "topRight", STATE_PRIORITY);
  }
  if (model.isOutOfDate && object === model.root) {
    add("ovr_out_of_date", "topRight", OUT_OF_DATE_PRIORITY);
  }
  return overlays;
}

/**
 * The decorations drawn on an object's icon: the model's own, with a document kept on a server's overlays over them
 * where they share a corner and rank higher.
 */
export function decorationsOf(model: VernacularDocument, object: EObject): Map<Corner, Decoration> {
  const all = model.presentation.decorationsOf(object);
  for (const [corner, overlay] of stateDecorations(model, object)) {
    const current = all.get(corner);
    if (current === undefined || overlay.priority > current.priority) {
      all.set(corner, overlay);
    }
  }
  return all;
}

/** One feature both users changed, with each value as text. */
export interface ConflictFeatureRow {
  readonly feature: EStructuralFeature;
  readonly name: string;
  readonly mine: string;
  readonly theirs: string;
}

/** One object in conflict, as the dialog lists it. */
export interface ConflictRow {
  readonly element: EObject;
  readonly label: string;
  readonly deleted: boolean;
  readonly linked: readonly EObject[];
  readonly features: readonly ConflictFeatureRow[];
}

/**
 * What the conflict dialog shows and what the user chose, as the desktop's ConflictChoices: each object in conflict
 * with mine and theirs as text, keeping mine unless another user deleted it, and only theirs for such an object.
 * Objects decided together are chosen together, as Bindery keeps theirs for all of them if for one.
 */
export class ConflictChoices {
  readonly rows: readonly ConflictRow[];
  readonly #choices = new Map<EObject, Resolution>();

  constructor(model: VernacularDocument, conflicts: readonly Conflict[]) {
    const presentation = model.presentation;
    this.rows = conflicts.map((conflict) => {
      this.#choices.set(conflict.element, conflict.deleted ? "KEEP_THEIRS" : "KEEP_MINE");
      return {
        element: conflict.element,
        label: presentation.labelText(conflict.element),
        deleted: conflict.deleted,
        linked: conflict.linked,
        features: conflict.features.map((each) => ({
          feature: each.feature,
          name: presentation.nameOf(each.feature),
          mine: conflictText(model, each.feature, each.mine),
          theirs: conflictText(model, each.feature, each.theirs),
        })),
      };
    });
  }

  /** What the user chose for an object, or null if it isn't in conflict. */
  choice(element: EObject): Resolution | null {
    return this.#choices.get(element) ?? null;
  }

  /**
   * Chooses what to keep for an object and the objects decided with it.
   * @throws Error for keeping mine of an object another user deleted, or of an object not in conflict
   */
  choose(element: EObject, resolution: Resolution): void {
    const row = this.#row(element);
    const group = [row, ...row.linked.map((each) => this.rows.find((r) => r.element === each)).filter((r) => r !== undefined)];
    if (resolution === "KEEP_MINE") {
      const gone = group.find((each) => each.deleted);
      if (gone !== undefined) {
        throw new Error(`Another user deleted ${gone.label}; only theirs can be kept.`);
      }
    }
    for (const each of group) {
      this.#choices.set(each.element, resolution);
    }
  }

  /** Keeps mine, or theirs, for every object; an object another user deleted keeps theirs. */
  chooseAll(resolution: Resolution): void {
    for (const row of this.rows) {
      this.#choices.set(row.element, row.deleted ? "KEEP_THEIRS" : resolution);
    }
  }

  /** Every choice, to hand to the document's `resolve`. */
  choices(): ReadonlyMap<EObject, Resolution> {
    return new Map(this.#choices);
  }

  #row(element: EObject): ConflictRow {
    const row = this.rows.find((each) => each.element === element);
    if (row === undefined) {
      throw new Error("That object isn't in conflict.");
    }
    return row;
  }
}

/**
 * A conflicting value as text, as the desktop shows it: none as "(none)", lists joined with commas, passwords hidden,
 * objects by their labels, and an object this copy doesn't have, such as one another user created, as "(new object)".
 */
export function conflictText(model: VernacularDocument, feature: EStructuralFeature, value: unknown): string {
  if (value === undefined) {
    return "(new object)";
  }
  if (value === null || value === "") {
    return "(none)";
  }
  if (Array.isArray(value)) {
    return value.length === 0 ? "(none)" : value.map((each) => conflictText(model, feature, each)).join(", ");
  }
  if (feature instanceof EAttribute && model.presentation.isPassword(feature)) {
    return PASSWORD_MASK;
  }
  return model.presentation.text(value) ?? String(value);
}
