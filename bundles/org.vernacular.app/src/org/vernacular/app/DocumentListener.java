/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app;

/** Hears about a {@link ModelDocument}'s life: opening, saving, closing, and becoming dirty. */
public interface DocumentListener {

	/** A model was opened or created. */
	default void opened(ModelDocument document) {
	}

	/** The model was saved. */
	default void saved(ModelDocument document) {
	}

	/** The model is about to close; it is still open. */
	default void closing(ModelDocument document) {
	}

	/** The model was closed. */
	default void closed(ModelDocument document) {
	}

	/** The model started or stopped needing to be saved. */
	default void dirtyChanged(ModelDocument document, boolean dirty) {
	}
}
