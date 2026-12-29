/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.shared;

import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Shell;

/**
 * Asks the user what to do about objects in conflict, and about objects that
 * share a key; by default with a {@link ConflictDialog} and a
 * {@link KeyConflictDialog}. Tests and other front ends can answer differently.
 */
@FunctionalInterface
public interface ConflictResolver {

	/**
	 * Shows the conflicts and records the user's choices in {@code choices}.
	 *
	 * @param documentName the shared model's name, such as "Crew.team"
	 * @return how the user left: resolve as chosen, roll back, or cancel
	 */
	ConflictChoices.Outcome resolve(Shell shell, ConflictChoices choices, String documentName);

	/**
	 * Shows the keys that several objects share and records the user's choices
	 * in {@code choices}. Asked after conflicts are resolved, since that
	 * brings in other users' changes, which can make duplicates. By default
	 * with a {@link KeyConflictDialog}. Combining a duplicate can bring
	 * together others inside its objects, which are asked about next.
	 *
	 * @return whether to apply the choices; otherwise the duplicates are left
	 *         for later
	 */
	default boolean resolveKeys(Shell shell, KeyConflictChoices choices, String documentName) {
		return new KeyConflictDialog(shell, choices, documentName).open() == Window.OK;
	}

	/** Asks with a {@link ConflictDialog} and a {@link KeyConflictDialog}. */
	static ConflictResolver dialog() {
		return (shell, choices, documentName) -> {
			ConflictDialog dialog = new ConflictDialog(shell, choices, documentName);
			dialog.open();
			return dialog.getOutcome();
		};
	}
}
