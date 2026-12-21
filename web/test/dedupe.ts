// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

// @humanfactor/bindery-web and @humanfactor/bindery-web-vellum are linked by path, so their imports would look in the
// Bindery checkout, which has no packages installed in CI, or has its own copies. Sapwood keeps one global package
// registry and checks classes by identity, so every import of Sapwood, of Vellum's packages and of Bindery's web
// package must reach this package's copy, as Bindery's web-vellum does with Vitest's dedupe. Loaded with
// `node --import`.
import { registerHooks } from "node:module";
import { pathToFileURL } from "node:url";

const here = pathToFileURL(`${process.cwd()}/`).href;

registerHooks({
  resolve(specifier, context, nextResolve) {
    if (specifier.startsWith("@emf-sapwood/") || specifier.startsWith("@emf-vellum/")
      || specifier === "@humanfactor/bindery-web") {
      return nextResolve(specifier, { ...context, parentURL: here });
    }
    return nextResolve(specifier, context);
  },
});
