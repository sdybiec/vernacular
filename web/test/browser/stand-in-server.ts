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
import { type EditingDomain, RecordingCommand, RemoveCommand } from "@emf-sapwood/edit";
import { copyOf } from "@humanfactor/bindery-web-vellum";
import {
  type EDocument,
  type EDocumentCommit,
  type EDocumentEngine,
  EDocumentError,
  EDocumentException,
  type EDocumentHistory,
  EDocumentKeyCheck,
  EDocumentKeyPolicies,
  type EDocumentListener,
  type EDocumentObjectState,
  type EDocumentOptions,
} from "@humanfactor/bindery-web";
import type { Conflict, KeyConflict, KeyDifference, KeyResolution, KeyValues, Resolution } from "../../src/document.ts";

/** What the server holds that the page's copy doesn't: another user's title for a book. */
interface Incoming {
  readonly title: string;
  readonly theirs: string;
}

/** A change to the model, as one command that can be undone. */
class Change extends RecordingCommand {
  readonly #change: () => void;

  constructor(domain: EditingDomain, change: () => void) {
    super(domain, "Resolve Duplicate Keys");
    this.#change = change;
  }

  protected override prepare(): boolean {
    return true;
  }

  protected override doExecute(): void {
    this.#change();
  }
}

/** One `server:` document's state on the stand-in server. */
export class StandInState {
  shared = true;
  outOfDate = false;
  incoming: Incoming | null = null;
  conflicts: Conflict[] = [];
  /** Whether a Commit has looked for books with the same ISBN. */
  lookedForKeys = false;
  /** Books the user chose to keep though they have the same ISBN. */
  readonly kept = new Set<EObject>();
  readonly commits: string[] = [];
  /** Each version, oldest first: its commit and a copy of the model as it left it. */
  readonly versions: { readonly commit: EDocumentCommit; readonly root: EObject }[] = [];
  /** Each book's title as the server last saw it. */
  readonly committed = new Map<EObject, unknown>();
  readonly listeners = new Set<EDocumentListener>();
}

/** What makes an object the same one in each version, as Vellum's element IDs do. */
const IDS = new WeakMap<EObject, number>();
let ids = 0;

const all = (root: EObject): EObject[] => [root, ...root.eAllContents()] as EObject[];

/** The object's identity, given the first time it is asked for. */
function idOf(object: EObject): number {
  let id = IDS.get(object);
  if (id === undefined) {
    IDS.set(object, id = ++ids);
  }
  return id;
}

/** A copy of a model whose objects have the identities of the ones they copy. */
function snapshot(root: EObject): EObject {
  const copy = copyOf(root);
  const copies = all(copy);
  all(root).forEach((each, i) => IDS.set(copies[i], idOf(each)));
  return copy;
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
    const record = (comment: string) => {
      const n = state.versions.length + 1;
      state.versions.push({
        commit: { id: `v${n}`, time: new Date(2026, 11, 20 + n, 9, 30), user: "ana", comment },
        root: snapshot(file.root),
      });
    };
    if (state.versions.length === 0) {
      record("Shared");
    }
    /** The history up to version `count`, or of the document as it is now. */
    const historyOf = (count?: number): EDocumentHistory => ({
      async getCommits(element) {
        const versions = state.versions.slice(0, count);
        const titleIn = (root: EObject | undefined) => root === undefined ? undefined
          : all(root).filter((each) => idOf(each) === idOf(element!)).map((each) => `${each.eGet(each.eClass().eAllAttributes[0])}`)[0];
        return versions.filter((each, i) => element === undefined || titleIn(each.root) !== titleIn(versions[i - 1]?.root))
          .map((each) => each.commit).reverse();
      },
      async getChanged() {
        return [];
      },
      open: async (commit) => {
        const at = state.versions.findIndex((each) => each.commit.id === commit.id);
        const past = await engine.#files.create(`mem:/past/${++ids}/City.library`, snapshot(state.versions[at].root));
        const history = historyOf(at + 1);
        return new Proxy(past, {
          get(target, property) {
            if (property === "isReadOnly" || property === "history") {
              return property === "history" ? history : true;
            }
            const value = Reflect.get(target, property, target);
            return typeof value === "function" ? value.bind(target) : value;
          },
        });
      },
      getCounterpart: (element, other) => all(other.root).find((each) => idOf(each) === idOf(element)) ?? null,
    });
    const engine = this;
    const history = historyOf();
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
    const keyConflicts = (): KeyConflict[] => !state.lookedForKeys ? []
      : new EDocumentKeyCheck(new EDocumentKeyPolicies()).check([file.root]).map(({ policy, owner, values, elements }) => ({
        reference: policy.reference,
        owner,
        keys: policy.keys,
        values,
        mine: elements.filter((each) => !state.committed.has(each)),
        theirs: elements.filter((each) => state.committed.has(each)),
        rejected: false,
      })).filter((each) => each.mine.some((book) => !state.kept.has(book)));
    const duplicateOf = ({ mine }: KeyConflict) => new EDocumentKeyCheck(new EDocumentKeyPolicies()).check([file.root])
      .find((each) => each.elements.includes(mine[0]))!;
    const keptOf = ({ mine, theirs }: KeyConflict) => theirs[0] ?? mine[0];
    const droppedOf = (conflict: KeyConflict) => conflict.mine.filter((each) => each !== keptOf(conflict));
    const offline = {
      get isShared() {
        return state.shared;
      },
      get history() {
        return state.shared ? history : null;
      },
      get isOutOfDate() {
        return state.outOfDate;
      },
      get conflictCount() {
        return state.conflicts.length;
      },
      async commit(message: string) {
        state.lookedForKeys = true;
        if (keyConflicts().length > 0) {
          throw new EDocumentException(EDocumentError.DUPLICATE_KEY, { count: keyConflicts().length, uri });
        }
        await file.save();
        state.commits.push(message);
        record(message);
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
      keyConflicts,
      keyDifferences: (conflict: KeyConflict): readonly KeyDifference[] =>
        duplicateOf(conflict).getDifferences(keptOf(conflict), droppedOf(conflict)),
      resolveKeys(choices: ReadonlyMap<KeyConflict, KeyResolution>, values: ReadonlyMap<KeyConflict, KeyValues>) {
        choices.forEach((choice, conflict) => {
          const { owner, reference, mine, theirs } = conflict;
          if (choice === "KEEP_ALL") {
            mine.forEach((each) => state.kept.add(each));
          } else if (choice === "COMBINE") {
            file.commandStack.execute(new Change(file.editingDomain, () => duplicateOf(conflict).combine(keptOf(conflict),
              droppedOf(conflict), (now) => [...values.get(conflict)!].find(([each]) => each.isAbout(now))?.[1], [file.root])));
          } else {
            file.commandStack.execute(new RemoveCommand(file.editingDomain, owner!, reference,
              [...choice === "KEEP_MINE" ? theirs : mine]));
          }
        });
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
