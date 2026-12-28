/*******************************************************************************
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package com.humanfactor.emf.vernacular.examples.athenaeum.ui.tests;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;

/** The navigator the measurements look at. */
public class AthenaeumNavigator extends ModelNavigator {

	static final String ID = "com.humanfactor.emf.vernacular.examples.athenaeum.ui.tests.navigator";

	static ModelDocument document;

	@Override
	protected ModelDocument getDocument() {
		return document;
	}
}
