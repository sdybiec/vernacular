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

import org.eclipse.swt.widgets.Composite;
import org.vernacular.app.ModelDocument;
import org.vernacular.app.ui.ModelNavigator;

/** The library's navigator: writers and books, each list also shown in a table. */
public class LibraryNavigator extends ModelNavigator {

	public static final String ID = "org.vernacular.examples.library.navigator";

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
