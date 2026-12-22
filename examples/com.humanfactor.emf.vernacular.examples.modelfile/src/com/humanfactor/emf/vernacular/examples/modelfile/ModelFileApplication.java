/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.modelfile;

import java.util.List;

import com.humanfactor.emf.vernacular.app.ui.ModelApplication;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;

/** A prototype: a Vernacular application whose documents are Vernacular model files. */
public class ModelFileApplication extends ModelApplication {

	/** The window's title. */
	public static final String NAME = "Model File Editor";

	@Override
	protected ModelWorkbenchAdvisor createAdvisor() {
		return new ModelWorkbenchAdvisor(ModelFile.getDocument(), NAME, ModelFilePerspective.ID, List.of("vernacular"));
	}
}
