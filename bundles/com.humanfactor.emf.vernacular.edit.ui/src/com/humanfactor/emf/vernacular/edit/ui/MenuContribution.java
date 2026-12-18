/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * Context menu items for objects of one class, such as "Check Out" for books.
 * Register it with {@link EditorContextMenu#contribute}; it is asked whenever
 * every selected object is an instance of that class or a subclass, whether
 * one object is selected or several.
 */
@FunctionalInterface
public interface MenuContribution {

	/**
	 * Returns the items for a selection: {@link org.eclipse.jface.action.IAction}s
	 * or {@link org.eclipse.jface.action.IContributionItem}s, or an empty list.
	 *
	 * @param selection the selected objects, at least one
	 */
	List<?> getItems(List<EObject> selection, EditingDomain domain);

	/** The menu group the items go in; by default {@value EditorContextMenu#GROUP_ADDITIONS}. */
	default String getGroup() {
		return EditorContextMenu.GROUP_ADDITIONS;
	}
}
