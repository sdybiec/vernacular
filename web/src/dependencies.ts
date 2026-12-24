// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// The dependency engine, as the desktop's Dependencies and ChangeBatches: watches what paths reach, and holds what
// depends on a change until the command that made it has finished, so each dependent is updated once per command.
import {
  EventType,
  type Adapter,
  type EObject,
  type EReference,
  type EStructuralFeature,
  type Notification,
  type ResourceSet,
} from "@emf-sapwood/core";
import { hasFeature, items } from "./annotations.ts";
import { derivedDependencies } from "./behavior.ts";
import { IncomingReferences, rootOf } from "./incoming.ts";
import { accepts, isEObject, type ModelPath, type Step } from "./path.ts";

/** How often one update runs in one batch, at most: a cycle stops there. */
export const MAX_ROUNDS = 8;

const installed = new WeakMap<ResourceSet, ChangeBatches>();

/**
 * Batches of changes: updates asked for while a batch is open wait until the outermost batch ends, and run once each.
 * A document's commands run as batches, so each dependent is updated once per command.
 */
export class ChangeBatches {
  readonly #pending = new Map<unknown, () => void>();
  readonly #rounds = new Map<unknown, number>();
  readonly #ran = new Set<unknown>();
  /** The watches whose `^` paths ended at an object with no container, by that object: it may get one, and need not say so. */
  readonly #tops = new Map<EObject, Set<Watch>>();
  #depth = 0;
  #running = false;
  #installed = false;
  #resourceSet: ResourceSet | null = null;

  /** The resource set's batches, installing them if it has none. */
  static install(resourceSet: ResourceSet): ChangeBatches {
    let batches = installed.get(resourceSet);
    if (batches === undefined) {
      batches = new ChangeBatches();
      batches.#installed = true;
      batches.#resourceSet = resourceSet;
      installed.set(resourceSet, batches);
    }
    return batches;
  }

  /** The batches for changes to an object: those installed on its resource set, or ones that run updates at once. */
  static of(object: EObject): ChangeBatches {
    const resourceSet = object.eResource()?.resourceSet ?? null;
    return (resourceSet === null ? undefined : installed.get(resourceSet)) ?? unbatched;
  }

  /** Whether these batches are installed on a resource set. */
  get isInstalled(): boolean {
    return this.#installed;
  }

  /** Whether a batch is open, or its updates are running. */
  get isOpen(): boolean {
    return this.#depth > 0 || this.#running;
  }

  /** Opens a batch. */
  begin(): void {
    this.#depth++;
  }

  /** Closes a batch; closing the outermost one runs the updates that wait. */
  end(): void {
    if (this.#depth === 0) {
      throw new Error("No batch is open");
    }
    if (--this.#depth === 0 && !this.#running) {
      this.#runPending();
    }
  }

  /** Runs a change as one batch. */
  run<T>(change: () => T): T {
    this.begin();
    try {
      return change();
    } finally {
      this.end();
    }
  }

  /** Runs an update when the batch ends, unless one with the same key already waits; with none open, at once. */
  update(key: unknown, update: () => void): void {
    if ((this.#rounds.get(key) ?? 0) >= MAX_ROUNDS) {
      return; // a cycle: it has run often enough in this batch
    }
    if (!this.#pending.has(key)) {
      this.#pending.set(key, update);
    }
    if (!this.isOpen) {
      this.#runPending();
    }
  }

  /** As {@link ChangeBatches.update | update}, but not if an update with the key has already run in this batch. */
  updateOnce(key: unknown, update: () => void): void {
    if (!this.#ran.has(key)) {
      this.update(key, update);
    }
  }

  /** The keys of the updates waiting: for tests. */
  get pendingKeys(): unknown[] {
    return [...this.#pending.keys()];
  }

  /** @internal Has a watch updated at the end of the batch in which an object gets a container. */
  addTop(top: EObject, watch: Watch): void {
    const watches = this.#tops.get(top) ?? new Set();
    this.#tops.set(top, watches.add(watch));
  }

  /** @internal */
  removeTop(top: EObject, watch: Watch): void {
    const watches = this.#tops.get(top);
    if (watches?.delete(watch) && watches.size === 0) {
      this.#tops.delete(top);
    }
  }

  /** Adds the updates of watches whose top object has a container, or is in a model, now. */
  #addAttached(): void {
    if (this.#resourceSet !== null) {
      IncomingReferences.refresh(this.#resourceSet);
    }
    const attached = [...this.#tops].filter(([top, watches]) => [...watches].some((watch) => watch.isPlaced(top)))
      .flatMap(([, watches]) => [...watches]);
    for (const watch of attached) {
      this.update(watch, () => watch.run(this));
    }
  }

  #runPending(): void {
    this.#running = true;
    const failures: unknown[] = [];
    try {
      while (true) {
        if (this.#pending.size === 0) {
          this.#addAttached();
        }
        if (this.#pending.size === 0) {
          break;
        }
        const [key, update] = this.#pending.entries().next().value!;
        this.#pending.delete(key);
        this.#rounds.set(key, (this.#rounds.get(key) ?? 0) + 1);
        this.#ran.add(key);
        try {
          update();
        } catch (e) {
          failures.push(e); // the other updates still run; the first failure is thrown after them
        }
      }
    } finally {
      this.#running = false;
      this.#pending.clear();
      this.#rounds.clear();
      this.#ran.clear();
    }
    if (failures.length === 1) {
      throw failures[0];
    }
    if (failures.length > 1) {
      throw new AggregateError(failures, String((failures[0] as Error)?.message ?? failures[0]));
    }
  }
}

/** For changes that have no installed batches: each a batch of its own. */
const unbatched = new ChangeBatches();

/** Watches what paths reach from owners, and calls back when any of it changes. */
export class Dependencies {
  readonly #watchers = new Map<EObject, Watcher>();
  readonly #watches = new Set<Watch>();

  /** Watches what the paths from an owner reach, and runs `changed` when any of it changes. */
  watch(owner: EObject, paths: readonly ModelPath[], changed: () => void): Watch {
    const watch = new Watch(this, owner, [...paths], changed);
    this.#watches.add(watch);
    watch.rewatch(ChangeBatches.of(owner));
    return watch;
  }

  /** Stops every watch. */
  dispose(): void {
    [...this.#watches].forEach((watch) => watch.stop());
  }

  /** Whether anything is watched: for tests. */
  get isWatching(): boolean {
    return this.#watches.size > 0 || this.#watchers.size > 0;
  }

  /** @internal */
  forget(watch: Watch): void {
    this.#watches.delete(watch);
  }

  /** @internal */
  add(target: Target, watch: Watch): void {
    let watcher = this.#watchers.get(target.object);
    if (watcher === undefined) {
      watcher = new Watcher();
      this.#watchers.set(target.object, watcher);
      target.object.eAdapters().add(watcher);
    }
    watcher.add(target.feature, watch);
  }

  /** @internal */
  remove(target: Target, watch: Watch): void {
    const watcher = this.#watchers.get(target.object);
    if (watcher !== undefined && watcher.remove(target.feature, watch)) {
      this.#watchers.delete(target.object);
      target.object.eAdapters().remove(watcher);
    }
  }
}

/** A feature of an object that a watch depends on. */
interface Target {
  readonly object: EObject;
  readonly feature: EStructuralFeature;
}

/** What one owner's paths reach, and what to do when it changes. */
export class Watch {
  readonly owner: EObject;
  readonly #dependencies: Dependencies;
  readonly #paths: ModelPath[];
  readonly #changed: () => void;
  /** Feature by object, for the targets watched now. */
  #watching = new Map<EObject, Set<EStructuralFeature>>();
  #stopped = false;
  /** The objects with no container that the paths' `^` steps ended at. */
  #tops = new Set<EObject>();
  /** Those of them that were in no model, so that nothing said what refers to what is in them. */
  readonly #unplaced = new Set<EObject>();
  /** Where the references to objects are looked up, by object. */
  #lookedUp = new Map<EObject, Map<EReference, IncomingReferences>>();
  readonly #referred = (target: EObject) => this.fire(target);
  /** The batches that look at those objects when they end. */
  #waitingIn: ChangeBatches | null = null;

  /** @internal */
  constructor(dependencies: Dependencies, owner: EObject, paths: ModelPath[], changed: () => void) {
    this.#dependencies = dependencies;
    this.owner = owner;
    this.#paths = paths;
    this.#changed = changed;
  }

  /** Stops watching. */
  stop(): void {
    if (this.#stopped) {
      return;
    }
    this.#stopped = true;
    this.#dependencies.forget(this);
    this.#waitIn(null, new Set());
    for (const [object, features] of this.#watching) {
      features.forEach((feature) => this.#dependencies.remove({ object, feature }, this));
    }
    this.#watching.clear();
    this.#lookUp(new Map());
  }

  /** @internal A watched value changed: follows the paths again and calls back when the batch ends. */
  fire(changedObject: EObject): void {
    // A change to an object just removed from the model belongs to the owner's batch.
    let batches = ChangeBatches.of(changedObject);
    if (!batches.isInstalled) {
      batches = ChangeBatches.of(this.owner);
    }
    batches.update(this, () => this.run(batches));
  }

  /** @internal Follows the paths again and calls back. */
  run(batches: ChangeBatches): void {
    if (!this.#stopped) {
      this.rewatch(batches);
      this.#changed();
    }
  }

  /** @internal Whether a top object has a container now, or is in a model where one was missed. */
  isPlaced(top: EObject): boolean {
    return top.eContainer() !== null || (this.#unplaced.has(top) && IncomingReferences.of(top) !== null);
  }

  /** @internal Whether an object that a path ended at, for want of a container, has one now. */
  get isOutOfDate(): boolean {
    return [...this.#tops].some((top) => this.isPlaced(top));
  }

  /**
   * Follows the paths again if an object they ended at, for want of a container, has one now, without calling back.
   * Installed batches see to it as they end; without them, call this before relying on the watch again.
   */
  update(): void {
    if (!this.#stopped && this.isOutOfDate) {
      this.rewatch(ChangeBatches.of(this.owner));
    }
  }

  /** Has batches look at the paths' top objects from now on, instead of at the ones before. */
  #waitIn(batches: ChangeBatches | null, tops: Set<EObject>): void {
    for (const top of this.#tops) {
      this.#waitingIn?.removeTop(top, this);
    }
    this.#tops = tops;
    this.#waitingIn = batches;
    for (const top of tops) {
      batches?.addTop(top, this);
    }
  }

  /** Is told of the references to some objects from now on, instead of those before. */
  #lookUp(next: Map<EObject, Map<EReference, IncomingReferences>>): void {
    for (const [object, references] of this.#lookedUp) {
      for (const [reference, incoming] of references) {
        if (next.get(object)?.get(reference) !== incoming) {
          incoming.removeListener(object, reference, this.#referred);
        }
      }
    }
    for (const [object, references] of next) {
      for (const [reference, incoming] of references) {
        if (this.#lookedUp.get(object)?.get(reference) !== incoming) {
          incoming.addListener(object, reference, this.#referred);
        }
      }
    }
    this.#lookedUp = next;
  }

  /** @internal Follows the paths again, watching what they reach now. */
  rewatch(batches: ChangeBatches): void {
    const tops = new Set<EObject>();
    const reached = new Map<EObject, Set<EStructuralFeature>>();
    const visited = new Map<readonly Step[], Map<EObject, Set<number>>>();
    const lookedUp = new Map<EObject, Map<EReference, IncomingReferences>>();
    this.#unplaced.clear();
    for (const path of this.#paths) {
      this.#walk(path.steps, 0, this.owner, reached, tops, visited, lookedUp);
    }
    this.#lookUp(lookedUp);
    // A change to a deleted object finds no batches, but those it was deleted in may put it back.
    this.#waitIn(batches.isInstalled ? batches : this.#waitingIn, tops);
    for (const [object, features] of this.#watching) {
      for (const feature of features) {
        if (!reached.get(object)?.has(feature)) {
          this.#dependencies.remove({ object, feature }, this);
        }
      }
    }
    for (const [object, features] of reached) {
      for (const feature of features) {
        if (!this.#watching.get(object)?.has(feature)) {
          this.#dependencies.add({ object, feature }, this);
        }
      }
    }
    this.#watching = reached;
  }

  #walk(
    steps: readonly Step[],
    index: number,
    object: EObject,
    reached: Map<EObject, Set<EStructuralFeature>>,
    tops: Set<EObject>,
    visited: Map<readonly Step[], Map<EObject, Set<number>>>,
    lookedUp: Map<EObject, Map<EReference, IncomingReferences>>,
  ): void {
    if (index === steps.length) {
      return;
    }
    let byObject = visited.get(steps);
    if (byObject === undefined) {
      byObject = new Map();
      visited.set(steps, byObject);
    }
    let indices = byObject.get(object);
    if (indices === undefined) {
      indices = new Set();
      byObject.set(object, indices);
    }
    if (indices.has(index)) {
      return;
    }
    indices.add(index);
    const reach = (target: EObject, feature: EStructuralFeature) => {
      let features = reached.get(target);
      if (features === undefined) {
        features = new Set();
        reached.set(target, features);
      }
      features.add(feature);
    };
    const step = steps[index];
    if (step.kind === "container") {
      const parent = object.eContainer();
      const containment = object.eContainmentFeature();
      if (parent !== null && containment !== null) {
        // Moving the object out of its container changes what '^' reaches.
        reach(parent, containment);
      } else if (parent === null) {
        tops.add(object);
        // Where its class refers to its container, the object says itself when it gets one.
        for (const reference of object.eClass().eAllReferences) {
          if (reference.container) {
            reach(object, reference);
          }
        }
      }
      if (step.repeated) {
        if (step.type === null || step.type.isInstance(object)) {
          this.#walk(steps, index + 1, object, reached, tops, visited, lookedUp);
        }
        if (parent !== null) {
          this.#walk(steps, index, parent, reached, tops, visited, lookedUp);
        }
      } else if (accepts(step, parent)) {
        this.#walk(steps, index + 1, parent, reached, tops, visited, lookedUp);
      }
      return;
    }
    if (step.kind === "incoming") {
      const incoming = IncomingReferences.of(object);
      if (incoming !== null) {
        const references = lookedUp.get(object) ?? new Map<EReference, IncomingReferences>();
        lookedUp.set(object, references.set(step.reference, incoming));
      } else {
        // Nothing says what refers to it until it is in a model.
        const root = rootOf(object);
        tops.add(root);
        this.#unplaced.add(root);
      }
      if (step.repeated) {
        this.#walk(steps, index + 1, object, reached, tops, visited, lookedUp);
      }
      for (const source of IncomingReferences.to(object, step.reference)) {
        if (step.type === null || step.type.isInstance(source)) {
          this.#walk(steps, step.repeated ? index : index + 1, source, reached, tops, visited, lookedUp);
        }
      }
      return;
    }
    if (!hasFeature(object.eClass(), step.feature)) {
      return; // reached through a subclass's reference, or an object of another class
    }
    reach(object, step.feature);
    if (step.feature.derived) {
      // A derived value changes when what it is computed from does, as the desktop's derived notifications say.
      for (const dependency of derivedDependencies(step.feature)) {
        this.#walk(dependency.steps, 0, object, reached, tops, visited, lookedUp);
      }
    }
    if (step.repeated) {
      this.#walk(steps, index + 1, object, reached, tops, visited, lookedUp);
    }
    for (const next of objectValues(object, step.feature)) {
      this.#walk(steps, step.repeated ? index : index + 1, next, reached, tops, visited, lookedUp);
    }
  }
}

function objectValues(object: EObject, feature: EStructuralFeature): EObject[] {
  let value: unknown;
  try {
    value = object.eGet(feature);
  } catch {
    return [];
  }
  return items(value).filter(isEObject);
}

/** Watches one object for the watches that depend on its features. */
class Watcher implements Adapter {
  readonly #byFeature = new Map<EStructuralFeature, Set<Watch>>();

  add(feature: EStructuralFeature, watch: Watch): void {
    let set = this.#byFeature.get(feature);
    if (set === undefined) {
      set = new Set();
      this.#byFeature.set(feature, set);
    }
    set.add(watch);
  }

  /** Returns whether nothing is watched any more. */
  remove(feature: EStructuralFeature, watch: Watch): boolean {
    const set = this.#byFeature.get(feature);
    if (set !== undefined && set.delete(watch) && set.size === 0) {
      this.#byFeature.delete(feature);
    }
    return this.#byFeature.size === 0;
  }

  notifyChanged(notification: Notification): void {
    if (notification.isTouch || notification.eventType === EventType.REMOVING_ADAPTER || notification.feature === null) {
      return;
    }
    const dependents = this.#byFeature.get(notification.feature);
    if (dependents !== undefined && isEObject(notification.notifier)) {
      for (const watch of [...dependents]) {
        watch.fire(notification.notifier);
      }
    }
  }
}
