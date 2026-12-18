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
 * A command stack whose Undo and Redo can be turned off for a while: a model
 * document turns them off while objects of a shared model are in conflict with
 * other users' commits, because the values those put in place would be
 * overwritten without the user knowing.
 */
public interface UndoBlocking {

	/**
	 * Turns Undo and Redo off, or on again, and tells the stack's listeners, so
	 * the Undo and Redo actions update.
	 */
	void setUndoBlocked(boolean blocked);

	/** Whether Undo and Redo are off. */
	boolean isUndoBlocked();
}
