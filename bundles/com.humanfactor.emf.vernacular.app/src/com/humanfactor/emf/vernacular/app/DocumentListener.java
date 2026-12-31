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

/**
 * Hears about a {@link ModelDocument}'s life: opening, saving, closing, becoming
 * dirty, and, for a shared model, other users' commits.
 */
public interface DocumentListener {

	/**
	 * A model was opened or created, or the open one is now shown by other objects: those of another branch, on an
	 * engine that keeps a local copy of each ({@link ModelDocument#switchBranch}), or of the copy Save As made.
	 */
	default void opened(ModelDocument document) {
	}

	/** The model was saved. */
	default void saved(ModelDocument document) {
	}

	/**
	 * The user's changes to the shared model reached its server: by Save on an
	 * engine worked on online, or by a local copy's Commit, Sync or Share.
	 * Called as {@link #changedByOthers} is.
	 */
	default void committed(ModelDocument document) {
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

	/**
	 * Another user's commit changed the shared model: its changes have reached
	 * the objects, and the updates that depend on them have run. Called through
	 * the document's {@linkplain ModelDocument#setSharedEventExecutor shared
	 * event executor}: in a Vernacular workbench application, on the display
	 * thread. An object another user deleted has left its resource
	 * ({@code eResource()} is {@code null}).
	 */
	default void changedByOthers(ModelDocument document) {
	}

	/**
	 * Objects of the shared model came into conflict, or stopped being in
	 * conflict, with other users' commits. While any is, Undo and Redo are off.
	 * Called as {@link #changedByOthers} is.
	 */
	default void conflictsChanged(ModelDocument document, boolean conflicts) {
	}

	/**
	 * The shared model moved to another branch ({@link ModelDocument#switchBranch}).
	 * Its objects show that branch's model; {@link #changedByOthers} follows
	 * once the views' updates have run. Where the engine keeps a local copy of
	 * each branch, other objects show it, and {@link #opened} comes first.
	 */
	default void branchChanged(ModelDocument document, String branch) {
	}

	/**
	 * The server holds a newer version of the model than this copy of it,
	 * which is out of date until the user brings the version in, such as with
	 * an offline engine's Update or Sync. The model doesn't change. Called as
	 * {@link #changedByOthers} is.
	 */
	default void serverChanged(ModelDocument document) {
	}
}
