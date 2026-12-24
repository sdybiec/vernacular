// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Which objects of a resource set refer to an object, as the desktop's IncomingReferences: what the `~` steps of paths
// follow. It indexes each reference that a path follows back, from when the first one does, and keeps the index up to
// date. It covers what is loaded, and loads nothing itself.
import {
  EContentAdapter,
  EventType,
  RESOURCE__IS_LOADED,
  Resource,
  type EObject,
  type EReference,
  type Notification,
  type ResourceSet,
} from "@emf-sapwood/core";
import { hasFeature, items } from "./annotations.ts";
import { isEObject } from "./path.ts";

const installed = new WeakMap<ResourceSet, IncomingReferences>();

type Listener = (target: EObject) => void;

/** The references into the objects of a resource set, for the paths that follow them back. */
export class IncomingReferences {
  readonly #resourceSet: ResourceSet;
  readonly #indexes = new Map<EReference, Index>();
  readonly #watched = new Set<Resource>();
  readonly #recorder: Recorder;

  private constructor(resourceSet: ResourceSet) {
    this.#resourceSet = resourceSet;
    this.#recorder = new Recorder(this);
  }

  /** The index of the resource set an object is in, or null if it is in none. */
  static of(object: EObject): IncomingReferences | null {
    const resourceSet = object.eResource()?.resourceSet ?? null;
    if (resourceSet === null) {
      return null;
    }
    let references = installed.get(resourceSet);
    if (references === undefined) {
      references = new IncomingReferences(resourceSet);
      installed.set(resourceSet, references);
    }
    return references;
  }

  /** Has the index of a resource set, if it has one, take in the resources added since: a resource set doesn't say. */
  static refresh(resourceSet: ResourceSet): void {
    installed.get(resourceSet)?.refresh();
  }

  /** The objects that refer to one with a reference; for one that is in no resource set, those in the same tree. */
  static to(target: EObject, reference: EReference): EObject[] {
    const references = IncomingReferences.of(target);
    if (references !== null) {
      return references.#get(target, reference);
    }
    return [...tree(rootOf(target))].filter((source) => values(source, reference).includes(target));
  }

  /** Has a listener told when what refers to an object with a reference changes. */
  addListener(target: EObject, reference: EReference, listener: Listener): void {
    const listeners = this.#index(reference).listeners;
    const of = listeners.get(target) ?? new Set();
    listeners.set(target, of.add(listener));
  }

  removeListener(target: EObject, reference: EReference, listener: Listener): void {
    const listeners = this.#index(reference).listeners;
    const of = listeners.get(target);
    if (of?.delete(listener) && of.size === 0) {
      listeners.delete(target);
    }
  }

  /** Watches the resources that the resource set has now. */
  refresh(): void {
    let added = false;
    for (const resource of this.#resourceSet.resources) {
      if (!this.#watched.has(resource)) {
        this.#watched.add(resource);
        resource.eAdapters().add(this.#recorder);
        added = true;
      }
    }
    if (added) {
      this.changed((index) => index.resolve());
    }
  }

  #get(target: EObject, reference: EReference): EObject[] {
    return [...(this.#index(reference).sources.get(target) ?? [])];
  }

  #index(reference: EReference): Index {
    this.refresh();
    let index = this.#indexes.get(reference);
    if (index === undefined) {
      index = new Index(reference);
      this.#indexes.set(reference, index);
      for (const resource of this.#watched) {
        for (const root of items(resource.contents).filter(isEObject)) {
          for (const object of tree(root)) {
            index.update(object);
          }
        }
      }
    }
    return index;
  }

  /** @internal Changes the index of a reference, if it has one. */
  update(source: EObject, reference: EReference): void {
    if (this.#indexes.has(reference)) {
      this.changed((index) => (index.reference === reference ? index.update(source) : new Set()));
    }
  }

  /** @internal Changes the indexes, then tells the listeners of the objects that are referred to otherwise now. */
  changed(change: (index: Index) => Set<EObject>): void {
    const told = new Map<EObject, Set<Listener>>();
    for (const index of this.#indexes.values()) {
      for (const target of change(index)) {
        for (const listener of index.listeners.get(target) ?? []) {
          told.set(target, (told.get(target) ?? new Set()).add(listener));
        }
      }
    }
    told.forEach((listeners, target) => listeners.forEach((listener) => listener(target)));
  }
}

/** Follows the contents of the resources. */
class Recorder extends EContentAdapter {
  readonly #references: IncomingReferences;

  constructor(references: IncomingReferences) {
    super();
    this.#references = references;
  }

  override setTarget(notifier: Parameters<EContentAdapter["setTarget"]>[0]): void {
    super.setTarget(notifier);
    if (isEObject(notifier)) {
      this.#references.changed((index) => index.update(notifier));
    }
  }

  override unsetTarget(notifier: Parameters<EContentAdapter["unsetTarget"]>[0]): void {
    super.unsetTarget(notifier);
    if (isEObject(notifier)) {
      this.#references.changed((index) => index.remove(notifier));
    }
  }

  override notifyChanged(notification: Notification): void {
    super.notifyChanged(notification);
    const { notifier, feature } = notification;
    if (notification.eventType === EventType.REMOVING_ADAPTER) {
      return;
    }
    if (isEObject(notifier)) {
      if (feature !== null && feature.isReference) {
        this.#references.update(notifier, feature as EReference);
      }
    } else if (notifier instanceof Resource && notification.featureID === RESOURCE__IS_LOADED) {
      this.#references.changed((index) => index.resolve());
    }
  }
}

/** One reference, followed back. */
class Index {
  readonly reference: EReference;
  readonly sources = new Map<EObject, Set<EObject>>();
  readonly listeners = new Map<EObject, Set<Listener>>();
  /** What each object referred to when it was last looked at. */
  readonly #targets = new Map<EObject, Set<EObject>>();
  /** The objects that refer to something that isn't loaded. */
  readonly #unresolved = new Set<EObject>();

  constructor(reference: EReference) {
    this.reference = reference;
  }

  /** Looks at what an object refers to again, and returns the objects it refers to since, or no longer. */
  update(source: EObject): Set<EObject> {
    const now = new Set<EObject>();
    this.#unresolved.delete(source);
    for (const value of values(source, this.reference)) {
      const target = loaded(value, source);
      if (target !== null) {
        now.add(target);
      } else {
        this.#unresolved.add(source);
      }
    }
    return this.#replace(source, now);
  }

  remove(source: EObject): Set<EObject> {
    this.#unresolved.delete(source);
    return this.#replace(source, new Set());
  }

  resolve(): Set<EObject> {
    return new Set([...this.#unresolved].flatMap((source) => [...this.update(source)]));
  }

  #replace(source: EObject, now: Set<EObject>): Set<EObject> {
    const before = this.#targets.get(source) ?? new Set();
    if (now.size === 0) {
      this.#targets.delete(source);
    } else {
      this.#targets.set(source, now);
    }
    const changed = new Set<EObject>();
    for (const target of before) {
      if (!now.has(target)) {
        const of = this.sources.get(target);
        if (of?.delete(source) && of.size === 0) {
          this.sources.delete(target);
        }
        changed.add(target);
      }
    }
    for (const target of now) {
      if (!before.has(target)) {
        this.sources.set(target, (this.sources.get(target) ?? new Set()).add(source));
        changed.add(target);
      }
    }
    return changed;
  }
}

/** The object at the top of the tree that an object is in. */
export function rootOf(object: EObject): EObject {
  let root = object;
  for (let next = root.eContainer(); next !== null; next = root.eContainer()) {
    root = next;
  }
  return root;
}

function* tree(root: EObject): Iterable<EObject> {
  yield root;
  for (const child of root.eContents()) {
    yield* tree(child);
  }
}

function values(source: EObject, reference: EReference): EObject[] {
  return hasFeature(source.eClass(), reference) ? items(source.eGet(reference)).filter(isEObject) : [];
}

/** The object a reference's value stands for, or null if that isn't loaded. */
function loaded(value: EObject, source: EObject): EObject | null {
  if (!value.eIsProxy()) {
    return value;
  }
  const uri = value.eProxyURI();
  return uri === null ? null : source.eResource()?.resourceSet?.getEObject(uri) ?? null;
}
