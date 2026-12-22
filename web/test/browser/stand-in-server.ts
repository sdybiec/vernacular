// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// A stand-in for Bindery's browser Vellum engine, for the user interface tests: `server:` documents are the in-memory
// XMI engine's, with the offline API Bindery's Vellum documents have (05-browser.md, Vellum engine) acted out in the
// page. The tests tell it what the server holds: a newer version, or one whose change to a book's title conflicts with
// the user's. Vellum's real engine is tested in Node (test/vellum.test.ts) and against a real server in CI.
import type { EObject } from "@emf-sapwood/core";
import {
  type EDocument,
  type EDocumentEngine,
  EDocumentError,
  EDocumentException,
  type EDocumentListener,
  type EDocumentObjectState,
  type EDocumentOptions,
} from "@humanfactor/bindery-web";
import type { Conflict, Resolution } from "../../src/document.ts";

/** What the server holds that the page's copy doesn't: another user's title for a book. */
interface Incoming {
  readonly title: string;
  readonly theirs: string;
}

/** One `server:` document's state on the stand-in server. */
export class StandInState {
  shared = true;
  outOfDate = false;
  incoming: Incoming | null = null;
  conflicts: Conflict[] = [];
  readonly commits: string[] = [];
  /** Each book's title as the server last saw it. */
  readonly committed = new Map<EObject, unknown>();
  readonly listeners = new Set<EDocumentListener>();
}

export class StandInServer implements EDocumentEngine {
  readonly id = "stand-in";
  readonly name = "Stand-in server";
  readonly schemes = ["server"];
  readonly states = new Map<string, StandInState>();
  readonly #files: EDocumentEngine;

  constructor(files: EDocumentEngine) {
    this.#files = files;
  }

  canHandle(uri: string): boolean {
    return uri.startsWith("server:");
  }

  async create(uri: string, root: EObject, options?: EDocumentOptions): Promise<EDocument> {
    return this.#offline(uri, await this.#files.create(uri.replace(/^server:/, "mem:"), root, options));
  }

  async open(uri: string, options?: EDocumentOptions): Promise<EDocument> {
    return this.#offline(uri, await this.#files.open(uri.replace(/^server:/, "mem:"), options));
  }

  checkout(uri: string, options?: EDocumentOptions): Promise<EDocument> {
    return this.open(uri, options);
  }

  #offline(uri: string, file: EDocument): EDocument {
    const state = this.states.get(uri) ?? new StandInState();
    this.states.set(uri, state);
    const books = () => [...(file.root.eGet("books") as Iterable<EObject>)];
    const remember = () => {
      state.committed.clear();
      for (const book of books()) {
        state.committed.set(book, book.eGet("title"));
      }
    };
    remember();
    let self: EDocument;
    const tell = (event: "serverChanged" | "statesChanged") => {
      for (const listener of state.listeners) {
        listener[event]?.(self);
      }
    };
    const bringIn = async () => {
      await file.save();
      const incoming = state.incoming;
      if (incoming !== null) {
        const book = books().find((each) => each.eGet("title") === incoming.title
          || state.committed.get(each) === incoming.title);
        if (book !== undefined && book.eGet("title") !== state.committed.get(book)) {
          const feature = book.eClass().getEStructuralFeature("title")!;
          state.conflicts = [{ element: book, deleted: false, linked: [], features: [{ feature, mine: book.eGet("title"), theirs: incoming.theirs }] }];
          tell("statesChanged");
          throw new EDocumentException(EDocumentError.MERGE_NEEDED, { count: 1, uri });
        }
        book?.eSet("title", incoming.theirs);
        state.incoming = null;
      }
      state.outOfDate = false;
      await file.save();
      remember();
      file.commandStack.flush();
      tell("serverChanged");
      tell("statesChanged");
    };
    const offline = {
      get isShared() {
        return state.shared;
      },
      get isOutOfDate() {
        return state.outOfDate;
      },
      get conflictCount() {
        return state.conflicts.length;
      },
      async commit(message: string) {
        await file.save();
        state.commits.push(message);
        remember();
        tell("statesChanged");
      },
      update: bringIn,
      async sync(message: string) {
        await bringIn();
        await offline.commit(message);
      },
      async share() {
        state.shared = true;
      },
      async conflicts() {
        return state.conflicts;
      },
      async resolve(choices: Resolution | ReadonlyMap<EObject, Resolution>) {
        for (const conflict of state.conflicts) {
          const choice = typeof choices === "string" ? choices : choices.get(conflict.element) ?? "KEEP_MINE";
          for (const each of conflict.features) {
            if (choice === "KEEP_THEIRS") {
              conflict.element.eSet(each.feature, each.theirs);
            }
            state.committed.set(conflict.element, each.theirs);
          }
        }
        state.conflicts = [];
        state.incoming = null;
        state.outOfDate = false;
        await file.save();
        file.commandStack.flush();
        tell("serverChanged");
        tell("statesChanged");
      },
      objectState(object: EObject): EDocumentObjectState | null {
        if (state.conflicts.some((each) => each.element === object)) {
          return "CONFLICT";
        }
        if (!state.committed.has(object) && object !== file.root && object.eClass().name === "Book") {
          return "NEW";
        }
        return state.committed.has(object) && state.committed.get(object) !== object.eGet("title") ? "CHANGED" : "CLEAN";
      },
      addListener(listener: EDocumentListener) {
        state.listeners.add(listener);
        file.addListener(listener);
      },
      removeListener(listener: EDocumentListener) {
        state.listeners.delete(listener);
        file.removeListener(listener);
      },
    };
    self = new Proxy(file, {
      get(target, property) {
        if (property in offline) {
          return Reflect.get(offline, property, offline);
        }
        if (property === "uri") {
          return uri;
        }
        const value = Reflect.get(target, property, target);
        return typeof value === "function" ? value.bind(target) : value;
      },
    });
    return self;
  }
}
