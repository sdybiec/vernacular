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
 * The Web Worker that runs Vellum's merge engine for {@link VellumServers}. An app bundles this module as a classic
 * worker script of its own and gives its address as `worker`.
 * @module
 */

import { defaultWorkerEnv, runMergeCoreWorker, type WorkerScope } from "@emf-vellum/client";
import { leaveKeysToPolicy } from "./vellum-endpoint.ts";

const scope = self as unknown as WorkerScope;
const env = defaultWorkerEnv(scope);
runMergeCoreWorker(scope, {
  ...env,
  makeEndpoint: (baseUrl, sessionId) => leaveKeysToPolicy(env.makeEndpoint(baseUrl, sessionId)),
});
