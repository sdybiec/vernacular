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
 * How a long list is arranged in the navigator, kept from one drawing to the next. Working out thousands of labels and
 * sorting them takes longer than a key press should, and a change seldom touches more than one of them: so the values
 * that changed are placed again, and the others stay.
 */

import {
  EContentAdapter,
  EventType,
  RESOURCE__IS_LOADED,
  Resource,
  type EClass,
  type EObject,
  type EReference,
  type EStructuralFeature,
  type Notification,
  type ResourceSet,
} from "@emf-sapwood/core";

import { items } from "./annotations.ts";
import { derivedDependencies } from "./behavior.ts";
import { vernacularFilesRevision } from "./file.ts";
import { LabelTemplate } from "./label.ts";
import { isEObject, ModelPath } from "./path.ts";
import { Preferences } from "./preferences.ts";
import type { Partitioning, Presentation } from "./presentation.ts";
import type { TreeOrder } from "./tree.ts";

/** Lists with more values than this are kept arranged; shorter ones are arranged afresh each time. */
export const KEPT = 200;

/** What a list's values were arranged as. */
export interface Arranged {
  /** The values shown, in order. */
  readonly values: readonly EObject[];
  /** A value's label, as last worked out. */
  readonly label: (object: EObject) => string;
  /** Changes whenever the values, their order, or anything a classifier says it reads does. */
  readonly version: number;
}

/** How to arrange a list. */
export interface Arrangement {
  readonly presentation: Presentation;
  readonly isShown: (object: EObject) => boolean;
  readonly order: TreeOrder | null;
  readonly partitioning: Partitioning;
}

/** The lists one navigator has arranged. */
export class ArrangedLists {
  readonly #lists = new Map<EObject, Map<EReference, ArrangedList>>();
  /** The resource sets whose changes are listened to. */
  readonly #heard = new WeakSet<ResourceSet>();
  #revision = "";

  /** A reference's values arranged, or null if they are few, or in no resource set, whose changes could be heard. */
  get(owner: EObject, reference: EReference, how: () => Arrangement): Arranged | null {
    const values = items(owner.eGet(reference)) as EObject[];
    const resourceSet = values.length > KEPT ? owner.eResource()?.resourceSet ?? null : null;
    if (resourceSet === null) {
      this.#lists.get(owner)?.delete(reference);
      return null;
    }
    const changes = ModelChanges.of(resourceSet);
    if (!this.#heard.has(resourceSet)) {
      this.#heard.add(resourceSet);
      changes.listen((object, feature) => this.#changed(object, feature));
    }
    changes.refresh();
    const arrangement = how();
    const revision = `${vernacularFilesRevision()} ${Preferences.changes} ${arrangement.presentation.changes}`;
    if (revision !== this.#revision) {
      this.#revision = revision;
      this.clear();
    }
    const lists = this.#lists.get(owner) ?? new Map<EReference, ArrangedList>();
    this.#lists.set(owner, lists);
    let list = lists.get(reference);
    if (list === undefined) {
      lists.set(reference, (list = new ArrangedList(arrangement)));
    }
    list.arrange(values);
    return list;
  }

  /** Forgets every list, as when a filter is switched. */
  clear(): void {
    this.#lists.clear();
  }

  #changed(object: EObject | null, feature: EStructuralFeature | null): void {
    for (const [owner, lists] of this.#lists) {
      if (owner.eResource() === null) {
        this.#lists.delete(owner); // deleted: if it is put back, its lists are arranged again
      }
      lists.forEach((list) => list.changed(object, feature));
    }
  }
}

/** A value of a list, and what decides its place. */
interface Entry {
  readonly object: EObject;
  /** Its place in the model, which decides among values that are otherwise equal. */
  index: number;
  shown: boolean;
  label: string;
  /** What it is ordered by, or null if code compares the objects. */
  key: unknown;
}

class ArrangedList implements Arranged {
  readonly #how: Arrangement;
  readonly #reads: Reads;
  /** Whether the labels matter: they order the values, or split them into partitions. */
  readonly #labelled: boolean;
  readonly #entries = new Map<EObject, Entry>();
  #model: readonly EObject[] = [];
  #sorted: Entry[] = [];
  /** The values to look at again. */
  readonly #touched = new Set<EObject>();
  /** Whether to look at every value again. */
  #all = false;
  values: readonly EObject[] = [];
  version = 0;

  constructor(how: Arrangement) {
    this.#how = how;
    this.#labelled = how.order?.byLabel === true || how.partitioning.kind === "classified";
    this.#reads = new Reads(how.presentation);
  }

  readonly label = (object: EObject): string => this.#entries.get(object)?.label ?? this.#how.presentation.labelText(object);

  /** Hears that a feature of an object changed; with no feature, that any may have; and with no object, that any object may have. */
  changed(object: EObject | null, feature: EStructuralFeature | null): void {
    if (this.#all) {
      return;
    }
    if (object === null || (feature === null ? this.#reads.elsewhereOf(object.eClass()) : this.#reads.elsewhere(feature))) {
      this.#all = true;
    } else if (this.#entries.has(object) && (feature === null || this.#reads.own(feature))) {
      this.#touched.add(object);
    }
  }

  /** Brings the arrangement up to date with the model's values. */
  arrange(model: readonly EObject[]): void {
    const moved = model.length !== this.#model.length || model.some((each, i) => each !== this.#model[i]);
    const again = this.#all || this.#reads.isUnknown ? model : [...this.#touched].filter((each) => this.#entries.has(each));
    this.#all = false;
    this.#touched.clear();
    let changed = moved;
    if (moved) {
      const now = new Set(model);
      for (const object of this.#entries.keys()) {
        if (!now.has(object)) {
          this.#entries.delete(object);
        }
      }
      this.#sorted = this.#sorted.filter((entry) => now.has(entry.object));
      model.forEach((object, index) => {
        const entry = this.#entries.get(object);
        if (entry !== undefined) {
          entry.index = index;
        } else {
          const made = this.#look({ object, index, shown: true, label: "", key: null });
          this.#entries.set(object, made);
          this.#sorted.push(made);
        }
      });
      this.#model = model;
    }
    for (const object of again) {
      const entry = this.#entries.get(object)!;
      const { shown, label, key } = entry;
      this.#look(entry);
      changed ||= entry.shown !== shown || entry.label !== label || !same(entry.key, key);
    }
    // Code that compares objects may see another value where the key can't show it.
    if (changed || (again.length > 0 && (this.#how.order?.comparesObjects === true || this.#classifierReadsMore))) {
      const order = this.#how.order;
      const compare = order === null ? () => 0 : order.comparesObjects
        ? (a: Entry, b: Entry) => order.compareObjects(a.object, b.object)
        : (a: Entry, b: Entry) => order.compareKeys(a.key, b.key);
      // Nearly sorted already, which takes little more than going through the values once.
      this.#sorted.sort((a, b) => compare(a, b) || a.index - b.index);
      this.values = this.#sorted.filter((entry) => entry.shown).map((entry) => entry.object);
      this.version++;
    }
  }

  get #classifierReadsMore(): boolean {
    return this.#how.partitioning.kind === "classified" && (this.#how.partitioning.classifier.paths?.length ?? 0) > 0;
  }

  /** Works out what decides a value's place, and notes what that reads. */
  #look(entry: Entry): Entry {
    const { presentation, isShown, order, partitioning } = this.#how;
    const { object } = entry;
    this.#reads.addValue(object.eClass(), this.#labelled, order, partitioning);
    entry.shown = isShown(object);
    entry.label = this.#labelled ? this.#reads.whileLabelling(() => presentation.labelText(object)) : "";
    entry.key = order === null ? null : order.keyOf(object, () => entry.label);
    return entry;
  }
}

function same(a: unknown, b: unknown): boolean {
  return a === b || (a instanceof Date && b instanceof Date && a.getTime() === b.getTime());
}

/** The features that a list's arrangement reads: of its values themselves, and of other objects. */
class Reads {
  readonly #presentation: Presentation;
  readonly #own = new Set<EStructuralFeature>();
  readonly #elsewhere = new Set<EStructuralFeature>();
  /** Whether containers are read, so that any move matters. */
  #containers = false;
  readonly #values = new Set<EClass>();
  readonly #labels = new Map<EClass, boolean>();
  /** Whether something is read that isn't known, as by code that doesn't say. */
  isUnknown = false;

  constructor(presentation: Presentation) {
    this.#presentation = presentation;
  }

  own(feature: EStructuralFeature): boolean {
    return this.#own.has(feature);
  }

  elsewhere(feature: EStructuralFeature): boolean {
    return this.#elsewhere.has(feature) || (this.#containers && feature.isReference && (feature as EReference).containment);
  }

  /** Whether any feature of a class is read of objects that aren't values. */
  elsewhereOf(eClass: EClass): boolean {
    return this.#containers || eClass.eAllStructuralFeatures.some((feature) => this.#elsewhere.has(feature));
  }

  /** Adds what is read of values of a class. */
  addValue(eClass: EClass, labelled: boolean, order: TreeOrder | null, partitioning: Partitioning): void {
    if (this.#values.has(eClass)) {
      return;
    }
    this.#values.add(eClass);
    if (labelled) {
      this.#addLabel(eClass, false);
    }
    order?.paths.forEach((path) => this.#addPath(path, false));
    if (order?.comparesObjects === true && order.paths.length === 0) {
      this.isUnknown = true;
    }
    for (const filter of this.#presentation.filtersOf(eClass)) {
      filter.paths.forEach((path) => this.#addPath(path, false));
    }
    if (partitioning.kind === "classified") {
      for (const path of partitioning.classifier.paths ?? []) {
        this.#addPath(ModelPath.parse(eClass, path), false);
      }
    }
  }

  /** Works out a value's label, adding what is read of the objects whose labels are part of it. */
  whileLabelling(label: () => string): string {
    const nested = new Set<EClass>();
    const text = this.#presentation.collectingLabels(nested, label);
    nested.forEach((eClass) => this.#addLabel(eClass, true));
    return text;
  }

  #addLabel(eClass: EClass, elsewhere: boolean): void {
    if (this.#labels.get(eClass) === true || this.#labels.get(eClass) === elsewhere) {
      return;
    }
    this.#labels.set(eClass, elsewhere);
    const label = this.#presentation.labelOf(eClass);
    if (label === null) {
      const feature = this.#presentation.defaultLabelFeature(eClass);
      if (feature !== null) {
        this.#addFeature(feature, elsewhere);
      }
    } else if (label instanceof LabelTemplate) {
      label.paths.forEach((path) => this.#addPath(path, elsewhere));
    } else if (label.paths === undefined) {
      this.isUnknown = true;
    } else {
      label.paths.forEach((path) => this.#addPath(ModelPath.parse(eClass, path), elsewhere));
    }
  }

  #addPath(path: ModelPath, elsewhere: boolean): void {
    let other = elsewhere;
    for (const step of path.steps) {
      if (step.kind === "container") {
        this.#containers = true;
      } else if (step.kind === "incoming") {
        this.#elsewhere.add(step.reference);
      } else {
        this.#addFeature(step.feature, other);
        if (step.repeated) {
          this.#addFeature(step.feature, true);
        }
      }
      other = true;
    }
  }

  #addFeature(feature: EStructuralFeature, elsewhere: boolean): void {
    const features = elsewhere ? this.#elsewhere : this.#own;
    if (features.has(feature)) {
      return;
    }
    features.add(feature);
    if (feature.derived || feature.volatile) {
      // A computed value says nothing itself: what it is computed from does, if that is known.
      const dependencies = derivedDependencies(feature);
      if (dependencies.length === 0) {
        this.isUnknown = true;
      }
      dependencies.forEach((path) => this.#addPath(path, elsewhere));
    }
  }
}

type Listener = (object: EObject | null, feature: EStructuralFeature | null) => void;

const installed = new WeakMap<ResourceSet, ModelChanges>();

/** Has the kept lists of a resource set look at every value again, as when something else than the model has changed. @internal */
export function arrangeAgain(resourceSet: ResourceSet): void {
  installed.get(resourceSet)?.changedAll();
}

/** Tells of each change to the objects of a resource set. */
class ModelChanges extends EContentAdapter {
  readonly #resourceSet: ResourceSet;
  readonly #watched = new Set<Resource>();
  readonly #listeners = new Set<Listener>();

  private constructor(resourceSet: ResourceSet) {
    super();
    this.#resourceSet = resourceSet;
  }

  static of(resourceSet: ResourceSet): ModelChanges {
    let changes = installed.get(resourceSet);
    if (changes === undefined) {
      installed.set(resourceSet, (changes = new ModelChanges(resourceSet)));
    }
    return changes;
  }

  listen(listener: Listener): void {
    this.#listeners.add(listener);
  }

  changedAll(): void {
    this.#tell(null, null);
  }

  /** Listens to the resources added since: a resource set doesn't say. */
  refresh(): void {
    for (const resource of this.#resourceSet.resources) {
      if (!this.#watched.has(resource)) {
        this.#watched.add(resource);
        resource.eAdapters().add(this);
        this.#tell(null, null);
      }
    }
  }

  /** An object that comes, or comes back, into the model may have changed while it was in none, which nothing told of. */
  override setTarget(notifier: Parameters<EContentAdapter["setTarget"]>[0]): void {
    super.setTarget(notifier);
    if (isEObject(notifier)) {
      this.#tell(notifier, null);
    }
  }

  override notifyChanged(notification: Notification): void {
    super.notifyChanged(notification);
    const { notifier, feature, eventType } = notification;
    if (eventType === EventType.REMOVING_ADAPTER) {
      return;
    }
    if (isEObject(notifier)) {
      if (!notification.isTouch || eventType === EventType.RESOLVE) {
        this.#tell(notifier, feature as EStructuralFeature | null);
      }
    } else if (notifier instanceof Resource && notification.featureID === RESOURCE__IS_LOADED) {
      this.#tell(null, null);
    }
  }

  #tell(object: EObject | null, feature: EStructuralFeature | null): void {
    this.#listeners.forEach((listener) => listener(object, feature));
  }
}
