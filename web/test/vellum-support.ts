// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// Users' browsers for Vellum documents in Node, as Bindery's web-vellum tests build them: Vellum's real engine,
// transpiled to JavaScript, behind both the workspaces and an in-memory Vellum server (@emf-vellum/testkit), with each
// workspace built from @emf-vellum/client's own parts. Only the network and the worker are replaced: a loopback
// channel stands for the worker, and the in-memory server for the HTTP one.
import {
  createWorkspaceHostEngine,
  DEFAULT_BRANCH,
  loopback,
  MemoryPendingLogStore,
  MemoryWorkspaceStore,
  Realtime,
  serveEngine,
  VellumTransport,
  VersionEventStream,
  WORKSPACE_HOST_MUTATING_METHODS,
  WorkspaceClient,
  workspaceFacade,
  WorkspaceHost,
} from "@emf-vellum/client";
import { type EngineBundle, MemoryRealtimeServer, MemoryVellumServer } from "@emf-vellum/testkit";
import { loadEngineBundle } from "@emf-vellum/testkit/engine";
import { EDocumentEngines, XmiDocumentEngine } from "@humanfactor/bindery-web";
import { MemoryURIHandler } from "@emf-sapwood/core";
import type { VellumBranchCopies } from "@humanfactor/bindery-web-vellum";
import { VellumDocumentEngine, type VellumHistorySource, type VellumWorkspace } from "../src/vellum.ts";
import { leaveKeysToPolicy } from "../src/vellum-endpoint.ts";

export { MemoryRealtimeServer };

let bundle: EngineBundle | null = null;
let tokens = 0;

function engineBundle(): EngineBundle {
  bundle ??= loadEngineBundle() as EngineBundle;
  return bundle;
}

/** An in-memory Vellum server on the real engine, which leaves keys to the key policy as `vellum-worker.ts` does. */
export function newServer(): MemoryVellumServer {
  return leaveKeysToPolicy(new MemoryVellumServer({ engine: engineBundle(), conformance: "record" }));
}

/**
 * One user's browser: its durable workspace storage, kept per server, project and branch, so a workspace opened again finds
 * what the last one saved, as IndexedDB does across reloads.
 */
export class Browser {
  readonly #storage = new Map<string, { store: MemoryWorkspaceStore; pendingLog: MemoryPendingLogStore }>();
  readonly servers: ReadonlyMap<string, MemoryVellumServer>;
  readonly author: string;

  constructor(servers: ReadonlyMap<string, MemoryVellumServer>, author: string) {
    this.servers = servers;
    this.author = author;
  }

  /** What the engine records of the local copies, as text, as an app keeps it. */
  readonly #copies = new Map<string, string>();
  readonly #branchCopies: VellumBranchCopies = {
    get: (server, project) => JSON.parse(this.#copies.get(`${server}/${project}`) ?? "null"),
    set: (server, project, copies) => void this.#copies.set(`${server}/${project}`, JSON.stringify(copies)),
  };
  /** The branches' copies in use: a worker holds its store, so there is one at a time. */
  readonly #inUse = new Set<string>();

  workspace(server: string, project: string, branch: string): VellumWorkspace {
    const backend = this.servers.get(server);
    if (backend === undefined) {
      throw Object.assign(new Error(`${server} can't be reached`), { name: "NetworkError" });
    }
    const key = `${server}/${project}@${branch}`;
    if (this.#inUse.has(key)) {
      throw new Error(`${key} is in use`);
    }
    this.#inUse.add(key);
    let durable = this.#storage.get(key);
    if (durable === undefined) {
      durable = { store: new MemoryWorkspaceStore(), pendingLog: new MemoryPendingLogStore() };
      this.#storage.set(key, durable);
    }
    const host = new WorkspaceHost({
      bundle: engineBundle(),
      store: durable.store,
      pendingLog: durable.pendingLog,
      endpoint: backend,
      projectId: project,
      branch,
      author: this.author,
      newCommitToken: () => `token-${++tokens}`,
    } as never);
    const [main, worker] = loopback();
    serveEngine(worker, createWorkspaceHostEngine(host), {
      mutatingMethods: WORKSPACE_HOST_MUTATING_METHODS,
      workspaceId: project,
    });
    return Object.assign(workspaceFacade(new WorkspaceClient(main)),
      { close: () => void this.#inUse.delete(key) }) as unknown as VellumWorkspace;
  }

  /** Version events through @emf-vellum/client's Realtime, over the test kit's in-memory realtime server. */
  watch(realtime: MemoryRealtimeServer, project: string, onVersion: (event: { branch: string; version: string }) => void) {
    const transport = new VellumTransport({
      baseUrl: "https://vellum.example",
      fetch: async () => new Response(JSON.stringify({ ticket: `ticket-${++tokens}`, expiresInSeconds: 60 }), {
        status: 200,
        headers: { "content-type": "application/json" },
      }),
    });
    return VersionEventStream.open(new Realtime(transport, realtime.factoriesFor(this.author)), project,
      { onEvent: onVersion });
  }

  /** The engines this browser's app registers: XMI in memory, and Vellum for the package `nsURI`. */
  engines(nsURI: string, realtime?: MemoryRealtimeServer): EDocumentEngines {
    const engines = new EDocumentEngines();
    engines.register(new XmiDocumentEngine({ memory: new MemoryURIHandler("mem") }));
    engines.register(new VellumDocumentEngine({
      workspace: (server, project, branch) => this.workspace(server, project, branch),
      branchCopies: this.#branchCopies,
      metamodel: () => nsURI,
      history: (server) => historySource(this.servers.get(server)!),
      watch: realtime === undefined ? undefined : (_server, project, onVersion) => this.watch(realtime, project, onVersion),
    }));
    return engines;
  }
}

/** A server's history, as VellumServers builds it from `@emf-vellum/client`, here over the in-memory server. */
function historySource(server: MemoryVellumServer): VellumHistorySource {
  return {
    history: async (project, branch) => server.historyRows(project, branch),
    getChanges: (project, from, to) => server.getChanges(project, from, to),
    checkoutVersion: (project, version) => server.checkoutVersion(project, version),
  };
}

/** What the server does after a commit: announces the project's new head on its version-event stream. */
export function announce(realtime: MemoryRealtimeServer, server: MemoryVellumServer, project: string): void {
  realtime.publishVersion({ projectId: project, branch: DEFAULT_BRANCH, version: server.head(project) });
}

/** Lets version streams connect, and documents look at their base version. */
export async function settle(): Promise<void> {
  for (let i = 0; i < 10; i++) {
    await new Promise((resolve) => setTimeout(resolve, 0));
  }
}
