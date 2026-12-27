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
 * Offline work on Vellum servers: Bindery's browser Vellum engine, which keeps `vellum://<server>/<project>/<model>`
 * documents in a local workspace (IndexedDB in a browser) and reaches the server for Commit, Update and Sync. It is
 * its own entry point, so an app that only opens files never loads Vellum's packages.
 *
 * Register the engine beside the XMI engine, with the functions it asks for, built with `@emf-vellum/client`:
 * `workspace` for a project's workspace, `metamodel` for the namespace URI the server records for a project, and,
 * optionally, `watch` for the server's version events, `history` for its versions and `content` for attachment content. A
 * {@link VernacularDocument} opened through it then offers `commit`, `update`, `sync`, `share`, `conflicts`,
 * `resolve`, `keyConflicts` and `resolveKeys`, and {@link VernacularDocument.checkout} checks a model out.
 *
 * ```ts
 * engines.register(new XmiDocumentEngine());
 * engines.register(new VellumDocumentEngine({ workspace, metamodel, watch }));
 * const document = await VernacularDocument.open(engines, "vellum://models.example.com/library/library", customizations);
 * ```
 */
export {
  VellumDocument,
  VellumDocumentEngine,
  type VellumAddress,
  type VellumConflict,
  type VellumDocumentEngineOptions,
  type VellumHistorySource,
  type VellumKeyConflict,
  type VellumOptions,
  type VellumWatch,
  type VellumWorkspace,
  type VellumVersionRow,
  type VersionAnnouncement,
} from "@humanfactor/bindery-web-vellum";
/**
 * A project's conformance schema without its lists' keys. An app that builds workspaces of its own gives them this, so
 * Vellum's merge leaves two objects with the same key to the key policy; Vernacular's worker already does.
 */
export { withoutKeys } from "@humanfactor/bindery-web-vellum";
export { VellumServers, type VellumServersOptions, type VellumSignIn } from "./vellum-servers.ts";
