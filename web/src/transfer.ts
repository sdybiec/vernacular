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
 * Importers and exporters, as the desktop's: an importer reads a file into the open model as one
 * undoable command, and an exporter writes the model, or what it holds, in another format, such as
 * CSV, or as a report in HTML. File > Import and Export list them. In the browser a file comes from
 * the file picker, and what an exporter writes is saved through the save picker or downloaded.
 */

import type { Command } from "@emf-sapwood/edit";

import type { VernacularDocument } from "./document.ts";

/** A file to import: the browser's `File`, or anything with a name that can give its text and bytes. */
export interface ImportSource {
  readonly name: string;
  text(): Promise<string>;
  arrayBuffer(): Promise<ArrayBuffer>;
}

/**
 * Reads data from another format into an open model, as one undoable command.
 *
 * ```ts
 * document.addImporter({
 *   name: "Books from CSV",
 *   extensions: ["csv"],
 *   async read(document, source) {
 *     return new AddCommand(document.document.editingDomain, document.root, books, parse(await source.text()));
 *   },
 * });
 * ```
 */
export interface Importer {
  /** The name File > Import lists, such as "Books from CSV". */
  readonly name: string;
  /** The file extensions it reads, without dots, such as `csv`; none for any. */
  readonly extensions?: readonly string[];
  /**
   * Reads the source and returns the command that adds or changes what it holds; the document runs
   * it, so one Undo reverses the import. Null means there is nothing to import. A thrown error's
   * message is shown.
   */
  read(document: VernacularDocument, source: ImportSource): Command | null | Promise<Command | null>;
}

/**
 * Writes an open model, or what it holds, in another format, such as CSV, or as a report in HTML.
 * Vernacular bundles no reporting engine: an exporter writes what it likes.
 */
export interface Exporter {
  /** The name File > Export lists, such as "Catalog as HTML". */
  readonly name: string;
  /** The file extensions it writes, without dots, such as `html`; the first names the file. */
  readonly extensions?: readonly string[];
  /** The media type of what it writes, such as `text/html`; plain text by default. */
  readonly mediaType?: string;
  /** What to write: text or bytes. A thrown error's message is shown. */
  write(document: VernacularDocument): string | Blob | Promise<string | Blob>;
}

/** The name an export is offered under: the document's name with the exporter's first extension. */
export function exportFileName(document: VernacularDocument, exporter: Exporter): string {
  const base = document.displayName.replace(/\.[^.]*$/, "") || "export";
  const extension = exporter.extensions?.[0];
  return extension === undefined ? base : `${base}.${extension}`;
}

/** What `accept` says for an `<input type="file">`, from an importer's extensions; empty for any file. */
export function acceptedFiles(extensions: readonly string[] | undefined): string {
  return (extensions ?? []).map((extension) => `.${extension}`).join(",");
}
