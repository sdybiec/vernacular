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

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;

/**
 * The Contents view: the selected object's children, and theirs, as the
 * navigator would show them below it, with its groups and partitions.
 */
public class ContentsView extends ModelSelectionView {

	/** The view's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.contents";

	@Override
	protected ITreeContentProvider createContentProvider(AdapterFactory adapterFactory) {
		// Given the selected object as input, EMF's provider lists its children.
		return new AdapterFactoryContentProvider(adapterFactory);
	}
}
