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
 * changed and conflicting objects and for a document that is out of date, and the choices the dialogs for
 * conflicts and duplicate keys offer, as the desktop's SharedStateAdapterFactory, ConflictChoices and KeyConflictChoices
 * give them.
 */
import { EAttribute, EReference, type EObject, type EStructuralFeature } from "@emf-sapwood/core";
import { knownValue } from "./known.ts";
import type { Corner, Decoration } from "./decorators.ts";
import type {
  Conflict, KeyConflict, KeyDifference, KeyResolution, KeyValues, Resolution, VernacularDocument,
} from "./document.ts";
import { PASSWORD_MASK } from "./label.ts";
import { isEObject } from "./path.ts";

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

/** One business key that several objects share, as the dialog lists it. */
export interface KeyConflictRow {
  readonly conflict: KeyConflict;
  /** The key's values. */
  readonly key: string;
  /** The list the objects are in, or the document's name when the whole document is compared. */
  readonly in: string;
  /** My objects' labels. */
  readonly mine: string;
  /** The labels of those committed; empty when all are mine. */
  readonly theirs: string;
  /** The features in which the objects differ. */
  readonly features: readonly ConflictFeatureRow[];
}

/** Something the objects of a duplicate differ in when they are combined. */
export interface KeyValueRow {
  readonly difference: KeyDifference;
  /** The feature's name, with the key for an entry of a map. */
  readonly name: string;
  /** My objects' values. */
  readonly mine: string;
  /** The value of the one of theirs that is kept. */
  readonly theirs: string;
  /** Whether there is nothing to choose, because the value kept can't be changed; the others are lost. */
  readonly readOnly: boolean;
}

/** Between the values of several objects that are all mine, or all theirs. */
const BETWEEN = " / ";

/**
 * What the duplicate keys dialog shows and what the user chose, as the desktop's KeyConflictChoices: each key that several
 * objects share, the list they are in, what differs between mine and theirs, and whether to keep all of them, mine or
 * theirs, or to combine them, with whose value to take where they differ. Nothing is chosen to begin with, since equal
 * keys don't prove that two objects are the same thing; one left undecided stays.
 */
export class KeyConflictChoices {
  readonly rows: readonly KeyConflictRow[];
  readonly #choices = new Map<KeyConflict, KeyResolution>();
  readonly #model: VernacularDocument;
  readonly #differences: (conflict: KeyConflict) => readonly KeyDifference[];
  readonly #values = new Map<KeyConflict, readonly KeyValueRow[]>();
  readonly #taken = new Map<KeyDifference, EObject>();

  /** @param differences what combining a duplicate has to ask, if not what the document says */
  constructor(model: VernacularDocument, conflicts: readonly KeyConflict[],
    differences = (conflict: KeyConflict): readonly KeyDifference[] => model.keyDifferences(conflict)) {
    this.#model = model;
    this.#differences = differences;
    const { presentation } = model;
    const labels = (objects: readonly EObject[]) => objects.map((each) => presentation.labelText(each)).join(BETWEEN);
    const texts = (objects: readonly EObject[], feature: EStructuralFeature) => objects.map((each) =>
      has(each, feature) ? conflictText(model, feature, valueOf(each, feature)) : "").join(BETWEEN);
    this.rows = conflicts.map((conflict) => ({
      conflict,
      key: conflict.keys.map((key, i) => conflictText(model, key, conflict.values[i])).join(", "),
      in: conflict.owner === null ? model.displayName
        : `${presentation.labelText(conflict.owner)}, ${presentation.nameOf(conflict.reference)}`,
      mine: labels(conflict.mine),
      theirs: labels(conflict.theirs),
      features: differing([...conflict.mine, ...conflict.theirs]).map((feature) => ({
        feature,
        name: presentation.nameOf(feature),
        mine: texts(conflict.mine, feature),
        theirs: texts(conflict.theirs, feature),
      })),
    }));
  }

  /** What the user chose for a duplicate, or null while it is undecided. */
  choice(row: KeyConflictRow): KeyResolution | null {
    return this.#choices.get(row.conflict) ?? null;
  }

  /**
   * Whether a choice would work. Keeping all doesn't where the key policy rejects duplicates; keeping mine or theirs
   * doesn't where all of the objects are mine, or where the one to keep is inside one that would be deleted. Combining
   * doesn't there either, nor in a list that only refers to its objects.
   */
  canChoose({ conflict }: KeyConflictRow, resolution: KeyResolution): boolean {
    if (resolution === "KEEP_ALL") {
      return !conflict.rejected;
    }
    if (resolution === "COMBINE" && !conflict.reference.containment) {
      return false;
    }
    if (conflict.theirs.length === 0) {
      return resolution === "COMBINE" && !conflict.mine.slice(1).some((each) => contains(each, conflict.mine[0]));
    }
    const [kept, dropped] = resolution === "KEEP_MINE" ? [conflict.mine, conflict.theirs] : [conflict.theirs, conflict.mine];
    return !conflict.reference.containment || !dropped.some((each) => contains(each, kept[0]));
  }

  /**
   * Chooses what to keep; null leaves it undecided.
   * @throws Error where {@link canChoose} says no
   */
  choose(row: KeyConflictRow, resolution: KeyResolution | null): void {
    if (resolution === null) {
      this.#choices.delete(row.conflict);
      return;
    }
    if (!this.canChoose(row, resolution)) {
      throw new Error(`${resolution} isn't possible for ${row.key}`);
    }
    this.#choices.set(row.conflict, resolution);
  }

  /**
   * What the objects of a duplicate differ in when they are combined. What only one of them has isn't here: it is kept
   * without asking.
   */
  values(row: KeyConflictRow): readonly KeyValueRow[] {
    let rows = this.#values.get(row.conflict);
    if (rows === undefined) {
      const { mine, theirs } = row.conflict;
      rows = this.#differences(row.conflict).map((difference) => {
        const text = (object: EObject) => this.#text(object, difference);
        const name = this.#model.presentation.nameOf(difference.feature);
        return {
          difference,
          name: difference.key === null ? name : `${name} ${difference.key}`,
          mine: mine.map(text).join(BETWEEN),
          theirs: theirs.length === 0 ? "" : text(theirs[0]),
          readOnly: difference.readOnly,
        };
      });
      this.#values.set(row.conflict, rows);
    }
    return rows;
  }

  #text(object: EObject, { feature, key }: KeyDifference): string {
    if (!has(object, feature)) {
      return "";
    }
    const value = valueOf(object, feature);
    if (key === null) {
      return conflictText(this.#model, feature, value);
    }
    const entry = (value as readonly EObject[]).find((each) => each.eGet("key") === key);
    return entry === undefined ? conflictText(this.#model, feature, null)
      : conflictText(this.#model, entry.eClass().getEStructuralFeature("value")!, entry.eGet("value") ?? null);
  }

  /** The object whose value the user takes, or null while that is undecided. */
  taken(value: KeyValueRow): EObject | null {
    return this.#taken.get(value.difference) ?? null;
  }

  /** Whether an object has a value of its own to take. */
  canTake(value: KeyValueRow, object: EObject): boolean {
    return !value.readOnly && value.difference.elements.includes(object);
  }

  /**
   * Takes an object's value when the duplicate is combined; null leaves it undecided.
   * @throws Error where {@link canTake} says no
   */
  take(value: KeyValueRow, object: EObject | null): void {
    if (object === null) {
      this.#taken.delete(value.difference);
      return;
    }
    if (!this.canTake(value, object)) {
      throw new Error(`There is no ${value.name} to take from that object.`);
    }
    this.#taken.set(value.difference, object);
  }

  /** The objects that have a value the user can take, mine first. */
  sources(row: KeyConflictRow): readonly EObject[] {
    return [...row.conflict.mine, ...row.conflict.theirs]
      .filter((object) => this.values(row).some((value) => this.canTake(value, object)));
  }

  /** Whose an object is: "Mine" or "Theirs", my objects numbered where there are several. */
  whose({ conflict: { mine } }: KeyConflictRow, object: EObject): string {
    // Of several of theirs only the first is combined, so there is no other to tell it from.
    return !mine.includes(object) ? "Theirs" : mine.length > 1 ? `Mine ${mine.indexOf(object) + 1}` : "Mine";
  }

  /** Whether a duplicate is to be combined and a value is still to be chosen. */
  isIncomplete(row: KeyConflictRow): boolean {
    return this.choice(row) === "COMBINE" && this.values(row).some((value) => !value.readOnly && this.taken(value) === null);
  }

  /** Whether there is a choice to apply, and none lacks a value. */
  get canResolve(): boolean {
    return this.#choices.size > 0 && !this.rows.some((row) => this.isIncomplete(row));
  }

  /** What each choice would do to a duplicate, and why one can't be made. */
  note(row: KeyConflictRow): string {
    const { conflict } = row;
    const mine = this.canChoose(row, "KEEP_MINE");
    const theirs = this.canChoose(row, "KEEP_THEIRS");
    const combined = this.canChoose(row, "COMBINE");
    const notes: string[] = [];
    if (conflict.theirs.length === 0) {
      notes.push("All of them are yours.");
    }
    if (conflict.rejected) {
      notes.push("They can't be committed with the same key.");
    }
    if (mine || theirs) {
      const keep = mine && theirs ? "Mine or Theirs" : mine ? "Mine" : "Theirs";
      notes.push(conflict.reference.containment
        ? `Keeping ${keep} deletes the others with everything in them. References to them will point to the one kept.`
        : `Keeping ${keep} takes the others out of this list. They stay in the document.`);
    }
    if (combined) {
      notes.push(conflict.theirs.length === 0
        ? "Combining makes one of them: the first gets what only the others have, and the others are deleted."
        : "Combining makes one of them: theirs gets what only yours has, and yours is deleted.");
      notes.push("Where they differ, you choose whose value to take.");
    }
    if (!mine && !theirs && !combined) {
      notes.push(conflict.rejected ? "Cancel, and give one of them another key."
        : "Keep them all, or cancel and give one of them another key.");
    }
    if ((mine && conflict.mine.length > 1) || (theirs && conflict.theirs.length > 1)) {
      notes.push("Where several are on the side you keep, they still share the key.");
    }
    if (conflict.theirs.length > 0 && !(mine && theirs)) {
      notes.push("One of them is inside another, which can't be deleted without it.");
    }
    return notes.join(" ");
  }

  /** The choices made, to hand to the document's `resolveKeys`. */
  choices(): ReadonlyMap<KeyConflict, KeyResolution> {
    return new Map(this.#choices);
  }

  /** The values taken for the duplicates to combine, to hand to the document's `resolveKeys`. */
  takenValues(): ReadonlyMap<KeyConflict, KeyValues> {
    return new Map(this.rows.filter((row) => this.choice(row) === "COMBINE").map((row) => [row.conflict,
      new Map(this.values(row).map((value) => [value.difference, this.taken(value)] as const)
        .filter((each): each is readonly [KeyDifference, EObject] => each[1] !== null))]));
  }
}

/**
 * Asks about a document's duplicate keys and does as the user chose, as the desktop's DuplicateKeys. Combining two objects
 * can bring together two inside them that share a key; those are asked about next. What the user leaves undecided isn't
 * asked about again.
 * @param ask fills in the choices; false if the user cancels
 * @returns whether anything was decided
 */
export async function decideKeys(model: VernacularDocument, ask: (choices: KeyConflictChoices) => Promise<boolean>): Promise<boolean> {
  const asked: KeyConflict[] = [];
  for (let decided = false; ; decided = true) {
    const conflicts = model.keyConflicts().filter((each) => !asked.some((other) => isSameDuplicate(each, other)));
    if (conflicts.length === 0) {
      return decided;
    }
    asked.push(...conflicts);
    const choices = new KeyConflictChoices(model, conflicts);
    if (!await ask(choices)) {
      return decided;
    }
    model.resolveKeys(choices.choices(), choices.takenValues());
  }
}

/** Whether two answers of `keyConflicts` are about the same objects sharing a key. */
function isSameDuplicate(one: KeyConflict, other: KeyConflict): boolean {
  const same = (a: readonly EObject[], b: readonly EObject[]) => a.length === b.length && a.every((each, i) => each === b[i]);
  return one.reference === other.reference && one.owner === other.owner && same(one.mine, other.mine)
    && same(one.theirs, other.theirs);
}

function has(object: EObject, feature: EStructuralFeature): boolean {
  return object.eClass().eAllStructuralFeatures.includes(feature);
}

function valueOf(object: EObject, feature: EStructuralFeature): unknown {
  const value = knownValue(object, feature);
  return feature.many ? [...(value as Iterable<unknown>)] : value ?? null;
}

function contains(ancestor: EObject, object: EObject): boolean {
  for (let up: EObject | null = object; up !== null; up = up.eContainer()) {
    if (up === ancestor) {
      return true;
    }
  }
  return false;
}

/** The stored features whose values aren't the same in all the objects, contained ones compared by content. */
function differing(objects: readonly EObject[]): EStructuralFeature[] {
  const features = new Set(objects.flatMap((each) => each.eClass().eAllStructuralFeatures));
  return [...features].filter((feature) => !isUnstored(feature)
    && !objects.every((each) => has(each, feature) && has(objects[0], feature)
      && isSameValue(valueOf(objects[0], feature), valueOf(each, feature), feature)));
}

/** Whether files don't keep a feature: it is worked out, or says what the object is in. */
function isUnstored(feature: EStructuralFeature): boolean {
  return feature.derived || feature.transient || (feature instanceof EReference && (feature.eOpposite?.containment ?? false));
}

function isSameValue(one: unknown, other: unknown, feature: EStructuralFeature): boolean {
  if (Array.isArray(one) && Array.isArray(other)) {
    return one.length === other.length && one.every((each, i) => isSameValue(each, other[i], feature));
  }
  if (feature instanceof EReference && feature.containment && isEObject(one) && isEObject(other)) {
    return one === other || (one.eClass() === other.eClass() && one.eClass().eAllStructuralFeatures.every((each) =>
      isUnstored(each) || isSameValue(valueOf(one, each), valueOf(other, each), each)));
  }
  return one === other || (one instanceof Date && other instanceof Date && one.getTime() === other.getTime());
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
  return model.presentation.text(value, feature.eType) ?? String(value);
}
