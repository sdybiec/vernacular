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

import org.eclipse.swt.widgets.Shell;

/**
 * Asks the user what to do about objects in conflict; by default with a
 * {@link ConflictDialog}. Tests and other front ends can answer differently.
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

	/** Asks with a {@link ConflictDialog}. */
	static ConflictResolver dialog() {
		return (shell, choices, documentName) -> {
			ConflictDialog dialog = new ConflictDialog(shell, choices, documentName);
			dialog.open();
			return dialog.getOutcome();
		};
	}
}
