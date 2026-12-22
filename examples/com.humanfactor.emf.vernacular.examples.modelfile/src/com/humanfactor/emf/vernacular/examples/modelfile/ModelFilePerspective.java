/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.modelfile;

import java.util.List;

import org.eclipse.ui.IPageLayout;

import com.humanfactor.emf.vernacular.app.ui.ModelPerspective;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

/** The navigator, with the form, properties and problems below. */
public class ModelFilePerspective extends ModelPerspective {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.modelfile.perspective";

	@Override
	protected String getNavigatorId() {
		return ModelFileNavigator.ID;
	}

	@Override
	protected List<String> getBottomViewIds() {
		return List.of(ModelFileForm.ID, IPageLayout.ID_PROP_SHEET, ProblemsView.ID);
	}
}
