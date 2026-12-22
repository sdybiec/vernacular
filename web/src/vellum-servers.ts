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
 * Real Vellum servers for a browser app: the functions Bindery's browser Vellum engine asks for, built on
 * `@emf-vellum/client`. Each local copy is kept in IndexedDB by Vellum's merge engine, which runs in a Web Worker.
 * @module
 */

import {
  connectMergeCoreWorker,
  transportBlobs,
  VellumClient,
  VersionEventStream,
  workspaceFacade,
} from "@emf-vellum/client";
import {
  MemoryContentStore,
  VellumDocumentEngine,
  type VellumContent,
  type VellumDocumentEngineOptions,
  type VellumVersionRow,
  type VellumWorkspace,
} from "@humanfactor/bindery-web-vellum";

/** A user's name and password for a server; null when they cancel. */
export type VellumSignIn = (server: string) => Promise<{ readonly user: string; readonly password: string } | null>;

export interface VellumServersOptions {
  /** Asks the user to sign in to a server, the first time a page needs it. */
  readonly signIn: VellumSignIn;
  /**
   * Where the page serves Vellum's merge engine: the three bundles `@emf-vellum/engine` carries, in load order
   * (bootstrap, JRE emulation, engine).
   */
  readonly engineScripts: readonly (string | URL)[];
  /** Where the page serves its worker, a script that calls `runVellumWorker` from `vellum-worker.ts`. */
  readonly worker: string | URL;
  /** A server's address; by default `https://<server>`, or `http://` on a page served over plain HTTP. */
  readonly baseUrl?: (server: string) => string;
}

/**
 * The page's sessions with Vellum servers: one sign-in per server, a worker per project, and Bindery's engine over
 * them. `engine()` gives the engine to register.
 */
export class VellumServers {
  readonly #options: VellumServersOptions;
  readonly #clients = new Map<string, Promise<{ client: VellumClient; user: string }>>();
  readonly #content = new Map<string, VellumContent>();

  constructor(options: VellumServersOptions) {
    this.#options = options;
  }

  /** A server's address. */
  baseUrl(server: string): string {
    if (this.#options.baseUrl !== undefined) {
      return this.#options.baseUrl(server);
    }
    const scheme = typeof location !== "undefined" && location.protocol === "http:" ? "http" : "https";
    return `${scheme}://${server}`;
  }

  /** The signed-in client for a server, asking the user to sign in the first time. */
  async client(server: string): Promise<VellumClient> {
    return (await this.#session(server)).client;
  }

  #session(server: string): Promise<{ client: VellumClient; user: string }> {
    let session = this.#clients.get(server);
    if (session === undefined) {
      session = (async () => {
        const credentials = await this.#options.signIn(server);
        if (credentials === null) {
          throw Object.assign(new Error(`Signing in to ${server} was canceled.`), { name: "AbortError" });
        }
        const client = VellumClient.open(this.baseUrl(server));
        await client.login(credentials.user, credentials.password);
        return { client, user: credentials.user };
      })();
      this.#clients.set(server, session);
      session.catch(() => this.#clients.delete(server));
    }
    return session;
  }

  /** Whether the page has signed in to a server. */
  isSignedIn(server: string): boolean {
    return this.#clients.has(server);
  }

  /** The projects on a server that the user can see. */
  async projects(server: string): Promise<string[]> {
    return (await this.client(server)).projects.listProjects();
  }

  /** Bindery's browser Vellum engine on these servers; `options` adds to or replaces what it is given. */
  engine(options: Partial<VellumDocumentEngineOptions> = {}): VellumDocumentEngine {
    return new VellumDocumentEngine({
      workspace: (server, project) => this.#workspace(server, project),
      metamodel: async (server, project) => (await (await this.client(server)).projects.details(project)).metamodel,
      watch: (server, project, onVersion) => {
        let stream: { close(): void } | null = null;
        let closed = false;
        void this.client(server).then(async (client) => {
          const opened = await VersionEventStream.open(client.realtime, project, {
            onEvent: (event) => onVersion({ branch: event.branch, version: event.version }),
          });
          if (closed) {
            opened.close();
          } else {
            stream = opened;
          }
        });
        return {
          close: () => {
            closed = true;
            stream?.close();
          },
        };
      },
      blobs: (server) => ({
        putBlob: async (bytes) => transportBlobs((await this.client(server)).transport).putBlob(bytes),
        getBlob: async (hash) => transportBlobs((await this.client(server)).transport).getBlob(hash),
      }),
      history: (server) => ({
        // The client's own HistoryGateway leaves out each version's time (@emf-vellum/client 1.3.0), so ask as it does.
        history: async (project, branch) => {
          const answer = await (await this.client(server)).transport.request<{ versions?: VellumVersionRow[] }>(
            "GET", `/projects/${encodeURIComponent(project)}/history`, { query: { branch } });
          return answer.versions ?? [];
        },
        getChanges: async (project, from, to) => (await this.client(server)).endpoint.getChanges(project, from, to),
        checkoutVersion: async (project, version) => (await this.client(server)).endpoint.checkoutVersion(project, version),
      }),
      // Attachment content saved but not yet committed lasts as long as the page.
      content: (server, project) => {
        const key = `${server}/${project}`;
        let content = this.#content.get(key);
        if (content === undefined) {
          content = { pending: new MemoryContentStore(), cache: new MemoryContentStore() };
          this.#content.set(key, content);
        }
        return content;
      },
      ...options,
    });
  }

  async #workspace(server: string, project: string): Promise<VellumWorkspace> {
    const { client, user } = await this.#session(server);
    const worker = new Worker(new URL(this.#options.worker, location.href));
    const rpc = await connectMergeCoreWorker(worker, {
      bundleScripts: this.#options.engineScripts.map((script) => new URL(script, location.href).href),
      projectId: project,
      baseUrl: client.baseUrl(),
      sessionId: client.session(),
      author: user,
      dbName: `vellum:${server}/${project}`,
    });
    return workspaceFacade(rpc) as unknown as VellumWorkspace;
  }
}
