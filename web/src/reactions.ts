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
 * Runs a behavior's reactions after the document's commands, as the desktop's Reactions does: what a command
 * changes may set off reactions, whose changes may set off more, all in the command's undo step. Changes that come
 * in from elsewhere, such as Update on a shared model, don't go through the document's commands, so nothing reacts
 * to them.
 */
import { EContentAdapter, type EObject, type Notification, type Resource } from "@emf-sapwood/core";
import { CompoundCommand, type Command, type EditingDomain } from "@emf-sapwood/edit";
import type { Behavior, Reaction } from "./behavior.ts";
import { isEObject } from "./path.ts";

/** How many rounds of reactions to reactions run before they are stopped, as on the desktop. */
export const MAX_REACTION_ROUNDS = 16;

export class Reactions {
  readonly domain: EditingDomain;
  readonly behavior: Behavior;
  readonly #recorder: Recorder;
  readonly #watched = new Set<Resource>();

  private constructor(domain: EditingDomain, behavior: Behavior) {
    this.domain = domain;
    this.behavior = behavior;
    this.#recorder = new Recorder(behavior);
  }

  /** Watches a domain's model for changes the behavior reacts to. */
  static attach(domain: EditingDomain, behavior: Behavior): Reactions {
    const reactions = new Reactions(domain, behavior);
    reactions.#watch();
    return reactions;
  }

  detach(): void {
    for (const resource of this.#watched) {
      resource.eAdapters().remove(this.#recorder);
    }
    this.#watched.clear();
  }

  /** Watches the resources the domain's resource set has now; a command may have added one since. */
  #watch(): void {
    for (const resource of this.domain.resourceSet.resources) {
      if (!this.#watched.has(resource)) {
        resource.eAdapters().add(this.#recorder);
        this.#watched.add(resource);
      }
    }
  }

  /** The command and the reactions it sets off, as one: undo takes back both, and redo does both again. */
  wrap(command: Command): Command {
    return new ReactingCommand(this, command);
  }

  /** @internal */
  record<T>(run: () => T): { result: T; changes: Notification[] } {
    this.#watch();
    const changes: Notification[] = [];
    const outer = this.#recorder.into;
    this.#recorder.into = changes;
    try {
      return { result: run(), changes };
    } finally {
      this.#recorder.into = outer;
    }
  }

  /** Runs the reactions to changes, round after round, and returns the commands they ran. @internal */
  cascade(first: readonly Notification[]): Command[] {
    const ran: Command[] = [];
    const seen = new Map<EObject, Set<Reaction>>();
    let round = first;
    for (let rounds = 0; round.length > 0; rounds++) {
      if (rounds === MAX_REACTION_ROUNDS) {
        const feature = round[0].feature!;
        console.warn(`Reactions stopped after ${MAX_REACTION_ROUNDS} rounds: ${feature.eContainingClass?.name}.${feature.name}`
          + " keeps changing");
        break;
      }
      const next: Notification[] = [];
      for (const change of round) {
        const object = change.notifier as EObject;
        for (const reaction of this.behavior.getReactions(change.feature!)) {
          const done = seen.get(object) ?? new Set<Reaction>();
          if (done.has(reaction)) {
            continue; // a reaction runs once per object in a cascade, so a cycle stops
          }
          done.add(reaction);
          seen.set(object, done);
          const command = reaction(this.domain, object, change);
          if (command === null) {
            continue;
          }
          if (!command.canExecute()) {
            command.dispose();
            continue;
          }
          next.push(...this.record(() => command.execute()).changes);
          ran.push(command);
        }
      }
      round = next;
    }
    return ran;
  }
}

/** Collects the changes a behavior reacts to, while a command runs. */
class Recorder extends EContentAdapter {
  readonly #behavior: Behavior;
  into: Notification[] | null = null;

  constructor(behavior: Behavior) {
    super();
    this.#behavior = behavior;
  }

  override notifyChanged(notification: Notification): void {
    super.notifyChanged(notification);
    const feature = notification.feature;
    if (this.into === null || notification.isTouch || !isEObject(notification.notifier) || feature === null
      || !this.#behavior.hasReactionsTo(feature)) {
      return;
    }
    this.into.push(notification);
  }
}

class ReactingCommand implements Command {
  readonly #reactions: Reactions;
  readonly #command: Command;
  #ran: Command[] = [];

  constructor(reactions: Reactions, command: Command) {
    this.#reactions = reactions;
    this.#command = command;
  }

  get label(): string {
    return this.#command.label;
  }

  get description(): string {
    return this.#command.description;
  }

  get result(): readonly unknown[] {
    return this.#command.result;
  }

  get affectedObjects(): readonly unknown[] {
    return this.#command.affectedObjects;
  }

  /** The command this one runs before its reactions. */
  get command(): Command {
    return this.#command;
  }

  /** The reactions' commands, in the order they ran. */
  get reactions(): readonly Command[] {
    return this.#ran;
  }

  canExecute(): boolean {
    return this.#command.canExecute();
  }

  execute(): void {
    const { changes } = this.#reactions.record(() => this.#command.execute());
    this.#ran = this.#reactions.cascade(changes);
  }

  canUndo(): boolean {
    return this.#command.canUndo() && this.#ran.every((each) => each.canUndo());
  }

  undo(): void {
    for (let i = this.#ran.length - 1; i >= 0; i--) {
      this.#ran[i].undo();
    }
    this.#command.undo();
  }

  redo(): void {
    this.#command.redo();
    for (const each of this.#ran) {
      each.redo();
    }
  }

  dispose(): void {
    this.#command.dispose();
    for (const each of this.#ran) {
      each.dispose();
    }
  }

  chain(command: Command): Command {
    return new CompoundCommand([this, command], this.label);
  }
}
