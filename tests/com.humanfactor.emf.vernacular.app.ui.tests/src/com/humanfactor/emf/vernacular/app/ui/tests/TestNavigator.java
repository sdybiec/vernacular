/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;
import com.humanfactor.emf.vernacular.edit.init.Initialization;

/** A navigator on whichever document the test sets. */
public class TestNavigator extends ModelNavigator {

	static ModelDocument document;
	static NavigatorTabs tabs = NavigatorTabs.empty();

	@Override
	protected ModelDocument getDocument() {
		return document;
	}

	@Override
	protected NavigatorTabs getNavigatorTabs() {
		return tabs;
	}

	@Override
	protected Initialization getInitialization() {
		return Initialization.empty();
	}
}
