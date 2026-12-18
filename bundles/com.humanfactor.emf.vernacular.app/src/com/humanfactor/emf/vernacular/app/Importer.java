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

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;

/**
 * Reads data from another format into an open model, as one undoable command.
 * Register it with {@link ModelDocument#addImporter}; File &gt; Import lists it.
 *
 * <pre>
 * document.addImporter(new Importer() {
 *     public String getName() { return "Books from CSV"; }
 *     public List&lt;String&gt; getExtensions() { return List.of("csv"); }
 *     public Command read(ModelDocument d, URI source) throws IOException {
 *         return AddCommand.create(d.getEditingDomain(), d.getRoot(), BOOKS, parse(source));
 *     }
 * });
 * </pre>
 */
public interface Importer {

	/** The name File &gt; Import lists, such as "Books from CSV". */
	String getName();

	/** The file extensions it reads, without dots, such as {@code csv}; empty for any. */
	default List<String> getExtensions() {
		return List.of();
	}

	/**
	 * Reads {@code source} and returns the command that adds or changes what
	 * it holds; the document runs it, so one Undo reverses the import.
	 * {@code null} means there is nothing to import.
	 *
	 * @throws IOException if the source can't be read; its message is shown
	 */
	Command read(ModelDocument document, URI source) throws IOException;
}
