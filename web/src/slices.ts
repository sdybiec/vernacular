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
 * Long work done a slice at a time, so that a page stays usable meanwhile: between slices the browser draws, and hears
 * what the user does.
 */

/** How long a slice may take, in milliseconds: with the drawing around it, about one frame of the screen. */
const SLICE = 8;
/** How long the first slice may take: work often starts with a change that is still to be drawn. */
const FIRST = 2;

/** Says when a slice is over, and waits for the next. */
export class Slices {
  #until = performance.now() + FIRST;

  /** Whether the slice has taken its time, so that {@link next} should be awaited. */
  get isOver(): boolean {
    return performance.now() >= this.#until;
  }

  /** Lets the page do what waits, then starts the next slice. */
  async next(): Promise<void> {
    await new Promise<void>((resolve) => afterOthers(resolve));
    this.#until = performance.now() + SLICE;
  }
}

/**
 * Runs work that yields now and then. The first slice runs at once, so short work is done when this returns.
 *
 * @param done is given what the work returns
 * @param isOutdated whether the work is no longer wanted: asked before each later slice, and then `done` isn't called
 */
export function runInSlices<T>(work: Iterator<void, T>, done: (result: T) => void, isOutdated: () => boolean): void {
  runSlice(work, done, isOutdated, FIRST);
}

function runSlice<T>(work: Iterator<void, T>, done: (result: T) => void, isOutdated: () => boolean, length: number): void {
  const until = performance.now() + length;
  do {
    const step = work.next();
    if (step.done === true) {
      done(step.value);
      return;
    }
  } while (performance.now() < until);
  afterOthers(() => {
    if (!isOutdated()) {
      runSlice(work, done, isOutdated, SLICE);
    }
  });
}

/** Runs work to its end at once, and returns what it returns. */
export function runAtOnce<T>(work: Iterator<void, T>): T {
  for (;;) {
    const step = work.next();
    if (step.done === true) {
      return step.value;
    }
  }
}

/** Calls back after what already waits. A message does that without the least delay that timers have. */
function afterOthers(callback: () => void): void {
  const channel = new MessageChannel();
  channel.port1.onmessage = () => {
    channel.port1.close();
    callback();
  };
  channel.port2.postMessage(null);
}
