/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.ui.tests;

import org.vernacular.app.ModelDocument;
import org.vernacular.app.NavigatorTabs;
import org.vernacular.app.ui.ModelNavigator;
import org.vernacular.edit.init.Initialization;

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
