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

import java.util.List;

import com.humanfactor.emf.vernacular.app.ui.ModelApplication;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;

/**
 * Librarian: an application for one library, in a file; on a CDO server,
 * edited with other librarians at once (File &gt; Save on Server... and Open
 * Shared...); or checked out from a Vellum, CDO or EMFStore server to work on
 * offline (File &gt; Open from Server..., then Commit, Update and Sync).
 */
public class LibraryApplication extends ModelApplication {

	/** The application's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.examples.library.application";

	/** The window's title. */
	public static final String NAME = "Librarian";

	@Override
	protected ModelWorkbenchAdvisor createAdvisor() {
		ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(Library.getDocument(), NAME,
				LibraryPerspective.ID, List.of(Library.EXTENSION));
		OfflineActions.install(advisor);
		SharedModels.install(advisor);
		return advisor;
	}
}
