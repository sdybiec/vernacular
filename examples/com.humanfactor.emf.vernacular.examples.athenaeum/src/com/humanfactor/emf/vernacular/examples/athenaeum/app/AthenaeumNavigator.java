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

import org.eclipse.swt.widgets.Composite;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;

/** The library's navigator, with a tab for each of its contexts. Each list also opens in a table. */
public class AthenaeumNavigator extends ModelNavigator {

	public static final String ID = "com.humanfactor.emf.vernacular.examples.athenaeum.navigator";

	@Override
	protected ModelDocument getDocument() {
		return Athenaeum.getDocument();
	}

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		setListsOpenInTables(true);
	}
}
