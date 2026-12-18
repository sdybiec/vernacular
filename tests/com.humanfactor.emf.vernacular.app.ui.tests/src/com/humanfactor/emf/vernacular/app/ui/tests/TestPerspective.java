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

import java.util.List;

import com.humanfactor.emf.vernacular.app.ui.ModelPerspective;

public class TestPerspective extends ModelPerspective {

	@Override
	protected String getNavigatorId() {
		return "com.humanfactor.emf.vernacular.app.ui.tests.navigator";
	}

	@Override
	protected List<String> getBottomViewIds() {
		return List.of("com.humanfactor.emf.vernacular.app.ui.tests.other");
	}
}
