/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.List;

import org.eclipse.ui.IPageLayout;

import com.humanfactor.emf.vernacular.app.ui.ModelPerspective;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

/**
 * The Vernacular perspective: the workspace's files above the open model file
 * by context, with the preview, properties and problems below the editors, which
 * have the form beside them. It is a convenience: the editor and the views work in any perspective.
 */
public class VernacularPerspective extends ModelPerspective {

	public static final String ID = "com.humanfactor.emf.vernacular.workbench.ui.perspective";

	@Override
	protected String getNavigatorId() {
		return ModelFileNavigator.ID;
	}

	@Override
	public void createInitialLayout(IPageLayout layout) {
		super.createInitialLayout(layout);
		layout.addView(IPageLayout.ID_PROJECT_EXPLORER, IPageLayout.TOP, 0.4f, getNavigatorId());
		layout.addShowViewShortcut(IPageLayout.ID_PROJECT_EXPLORER);
		layout.addShowViewShortcut(getNavigatorId());
		// Beside the preview, which shows what a result is about.
		layout.addPlaceholder(RuleResultsView.ID, IPageLayout.RIGHT, 0.6f, "bottom");
		layout.addShowViewShortcut(RuleResultsView.ID);
	}

	@Override
	protected List<String> getBottomViewIds() {
		return List.of(PreviewView.ID, NavigatorDesignerView.ID, FormDesignerView.ID, TableDesignerView.ID, DiagramDesignerView.ID, IconDesignerView.ID, PaletteView.ID, IconLibraryView.ID, IPageLayout.ID_PROP_SHEET, ProblemsView.ID, IPageLayout.ID_PROBLEM_VIEW);
	}
}
