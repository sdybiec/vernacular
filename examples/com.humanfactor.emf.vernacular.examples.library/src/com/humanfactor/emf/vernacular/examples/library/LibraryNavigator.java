/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library;

import org.eclipse.swt.widgets.Composite;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;

/** The library's navigator: writers and books, each list also shown in a table. */
public class LibraryNavigator extends ModelNavigator {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.library.navigator";

	@Override
	protected ModelDocument getDocument() {
		return Library.getDocument();
	}

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		setListsOpenInTables(true);
	}
}
