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

import java.util.function.Supplier;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.jface.viewers.TreeViewer;

import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;

/** What New Child offers in a navigator tab's tree, which can show one list of its root without the root itself. */
public final class TabMenus {

	private TabMenus() {
	}

	/**
	 * Makes a tab's context menu offer New Child for what the tab shows: with
	 * nothing or the root selected, objects of the tab's lists only.
	 *
	 * @param rootClass      the class of the root the tab shows
	 * @param adapterFactory the editing domain's
	 */
	public static void configure(EditorContextMenu menu, Tab tab, TreeViewer viewer, Supplier<EClass> rootClass,
			Supplier<AdapterFactory> adapterFactory) {
		menu.setEmptySelectionTarget(() -> newChildTarget(tab, viewer, adapterFactory.get()));
		// The root offers New Child for the tab's list too, whose group node a tab of one list doesn't show.
		menu.setNewChildTarget(selected -> tab.showsRoot() && selected == TabContentProvider.rootOf(viewer.getInput())
				? newChildTarget(tab, viewer, adapterFactory.get()) : selected);
		// The root's references that other tabs show are not offered here.
		menu.setChildFilter(descriptor -> !(descriptor.getEStructuralFeature() instanceof EReference reference)
				|| !rootClass.get().getEAllContainments().contains(reference) || tab.references().contains(reference));
	}

	/** New Child with nothing or the root selected adds to the tab's list: its group node, or the root. */
	private static Object newChildTarget(Tab tab, TreeViewer viewer, AdapterFactory adapterFactory) {
		if (!(TabContentProvider.rootOf(viewer.getInput()) instanceof EObject root)) {
			return null;
		}
		if (tab.references().size() == 1 && adapterFactory instanceof PresentationAdapterFactory presentation
				&& presentation.getPresentation().getGrouping(root.eClass(), tab.references().get(0)) != null) {
			return presentation.getGroup(root, tab.references().get(0));
		}
		return root;
	}
}
