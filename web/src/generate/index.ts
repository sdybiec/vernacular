// Copyright (c) 2026 Vernacular contributors.
//
// This program and the accompanying materials are made available under the
// terms of the Eclipse Public License 2.0 which is available at
// https://www.eclipse.org/legal/epl-2.0/
//
// SPDX-License-Identifier: EPL-2.0

/**
 * Generating a browser application without Java: what `vernacular-generate` runs, for build scripts of their own.
 * @module
 */
export { generateBrowserApplication, templatesFolder, type GenerateOptions, type GenerateResult } from "./generate.ts";
export { readEcores, readGenModel, type ApplicationModel, type ReadOptions } from "./model.ts";
export { starterFile } from "./starter.ts";
export { parseFiles, parseVersions, render, type TemplateFile, type TemplateValue, type TemplateValues } from "./template.ts";
