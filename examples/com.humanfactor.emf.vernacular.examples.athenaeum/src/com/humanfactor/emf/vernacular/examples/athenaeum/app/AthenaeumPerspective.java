/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.athenaeum.app;

import java.util.List;

import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.ModelPerspective;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

/** The navigator beside the editors, with the form and the problems below them. */
public class AthenaeumPerspective extends ModelPerspective {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.athenaeum.perspective";

	@Override
	protected String getNavigatorId() {
		return AthenaeumNavigator.ID;
	}

	@Override
	protected List<String> getBottomViewIds() {
		return List.of(FormView.ID, ProblemsView.ID);
	}
}
