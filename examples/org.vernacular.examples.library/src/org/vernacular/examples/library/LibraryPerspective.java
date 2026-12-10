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

import java.util.List;

import org.eclipse.ui.IPageLayout;
import org.vernacular.app.ui.FormView;
import org.vernacular.app.ui.ModelPerspective;
import org.vernacular.validation.ui.ProblemsView;

public class LibraryPerspective extends ModelPerspective {

	public static final String ID = "org.vernacular.examples.library.perspective";

	@Override
	protected String getNavigatorId() {
		return LibraryNavigator.ID;
	}

	@Override
	protected List<String> getBottomViewIds() {
		return List.of(ProblemsView.ID, IPageLayout.ID_PROP_SHEET, FormView.ID);
	}
}
