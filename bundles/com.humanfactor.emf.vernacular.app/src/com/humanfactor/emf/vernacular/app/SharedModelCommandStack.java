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

import com.humanfactor.emf.bindery.core.BasicEDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentStackOperation;

/**
 * Bindery's command stack, whose Undo and Redo a model document turns off while
 * objects of a shared model are in conflict ({@link UndoBlocking}).
 */
final class SharedModelCommandStack extends BasicEDocumentCommandStack implements UndoBlocking {

	private volatile boolean undoBlocked;

	SharedModelCommandStack(EDocumentStackOperation operation) {
		super(operation);
	}

	@Override
	public void setUndoBlocked(boolean blocked) {
		if (undoBlocked != blocked) {
			undoBlocked = blocked;
			notifyListeners();
		}
	}

	@Override
	public boolean isUndoBlocked() {
		return undoBlocked;
	}

	@Override
	public boolean canUndo() {
		return !undoBlocked && super.canUndo();
	}

	@Override
	public boolean canRedo() {
		return !undoBlocked && super.canRedo();
	}
}
