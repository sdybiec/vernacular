/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.examples.library;

import org.vernacular.app.ui.ModelPerspective;

public class LibraryPerspective extends ModelPerspective {

	public static final String ID = "org.vernacular.examples.library.perspective";

	@Override
	protected String getNavigatorId() {
		return LibraryNavigator.ID;
	}
}
