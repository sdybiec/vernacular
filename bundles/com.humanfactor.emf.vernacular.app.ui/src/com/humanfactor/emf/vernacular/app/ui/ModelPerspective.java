/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

/**
 * The application's perspective: the navigator on the left, table editors in
 * the middle, and the Properties view and any others, such as Problems, below
 * them.
 * <p>
 * Subclass it, name the application's navigator, and register the subclass as
 * a perspective.
 */
public abstract class ModelPerspective implements IPerspectiveFactory {

	/** The id of the application's {@link ModelNavigator} subclass. */
	protected abstract String getNavigatorId();

	/**
	 * Views offered in Window &gt; Show View: by default the views below the
	 * editors, the Contents, References, Form and Find views, and the Properties view.
	 */
	protected List<String> getShowViewIds() {
		List<String> ids = new ArrayList<>(getBottomViewIds());
		for (String id : List.of(ContentsView.ID, ReferencesView.ID, FormView.ID, FindView.ID, IPageLayout.ID_PROP_SHEET)) {
			if (!ids.contains(id)) {
				ids.add(id);
			}
		}
		return ids;
	}

	/** Views stacked below the editors; by default the Properties view. */
	protected List<String> getBottomViewIds() {
		return List.of(IPageLayout.ID_PROP_SHEET);
	}

	@Override
	public void createInitialLayout(IPageLayout layout) {
		String editors = layout.getEditorArea();
		layout.setEditorAreaVisible(true);
		layout.addView(getNavigatorId(), IPageLayout.LEFT, 0.3f, editors);
		layout.getViewLayout(getNavigatorId()).setCloseable(false);
		List<String> bottom = getBottomViewIds();
		if (!bottom.isEmpty()) {
			IFolderLayout folder = layout.createFolder("bottom", IPageLayout.BOTTOM, 0.7f, editors);
			bottom.forEach(folder::addView);
		}
		getShowViewIds().forEach(layout::addShowViewShortcut);
	}
}
