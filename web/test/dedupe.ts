// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// @humanfactor/bindery-web is linked by path and has its own copy of Sapwood. Sapwood keeps one global package
// registry and checks classes by identity, so every import of it must reach this package's copy, as Bindery's
// web-vellum does with Vitest's dedupe. Loaded with `node --import`.
import { registerHooks } from "node:module";
import { pathToFileURL } from "node:url";

const here = pathToFileURL(`${process.cwd()}/`).href;

registerHooks({
  resolve(specifier, context, nextResolve) {
    if (specifier.startsWith("@emf-sapwood/")) {
      return nextResolve(specifier, { ...context, parentURL: here });
    }
    return nextResolve(specifier, context);
  },
});
