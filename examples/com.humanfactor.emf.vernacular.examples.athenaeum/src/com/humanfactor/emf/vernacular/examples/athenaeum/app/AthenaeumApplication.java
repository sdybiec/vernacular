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

import java.util.List;

import com.humanfactor.emf.vernacular.app.ui.ModelApplication;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;

/** Athenaeum: an application for a public library with a catalog, its people and several branches. */
public class AthenaeumApplication extends ModelApplication {

	/** The application's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.examples.athenaeum.application";

	/** The window's title. */
	public static final String NAME = "Athenaeum";

	@Override
	protected ModelWorkbenchAdvisor createAdvisor() {
		return new ModelWorkbenchAdvisor(Athenaeum.getDocument(), NAME, AthenaeumPerspective.ID,
				List.of(Athenaeum.EXTENSION));
	}
}
