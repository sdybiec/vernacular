/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

import java.io.IOException;
import java.util.List;

import org.eclipse.emf.common.util.URI;

/**
 * Writes an open model, or what it holds, in another format, such as CSV, or
 * as a report in HTML or PDF. Register it with
 * {@link ModelDocument#addExporter}; File &gt; Export lists it. Vernacular
 * bundles no reporting engine: an exporter writes what it likes.
 */
public interface Exporter {

	/** The name File &gt; Export lists, such as "Catalog as HTML". */
	String getName();

	/** The file extensions it writes, without dots, such as {@code html}; empty for any. */
	default List<String> getExtensions() {
		return List.of();
	}

	/**
	 * Writes the document to {@code target}.
	 *
	 * @throws IOException if it can't be written; its message is shown
	 */
	void write(ModelDocument document, URI target) throws IOException;
}
