/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

/** What Vernacular changes in how a Vellum workspace reaches its server; kept apart so workers and tests share it. */
import { withoutKeys } from "@humanfactor/bindery-web-vellum";

/** The part of a workspace's endpoint that gives a project's conformance schema, where it has one. */
export interface SchemaEndpoint {
  conformanceSchema?(project: string): Promise<unknown>;
}

/**
 * Leaves two objects with the same key to the key policy. Vellum's merge would otherwise ask about every list with
 * `eKeys`, even one whose policy only warns.
 * @returns the endpoint, changed
 */
export function leaveKeysToPolicy<E extends SchemaEndpoint>(endpoint: E): E {
  const schemaOf = endpoint.conformanceSchema?.bind(endpoint);
  if (schemaOf !== undefined) {
    endpoint.conformanceSchema = async (project) => withoutKeys(await schemaOf(project));
  }
  return endpoint;
}
