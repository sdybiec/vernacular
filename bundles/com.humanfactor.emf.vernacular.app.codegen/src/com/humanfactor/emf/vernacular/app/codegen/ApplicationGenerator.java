/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen;

import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.util.GenModelUtil;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;

/**
 * Generates a Vernacular application for a GenModel: a plug-in with a
 * navigator, a perspective and an application for documents holding the
 * model's root class.
 * <p>
 * The generator is a normal EMF generator "project type", so it also runs from
 * any tool that drives EMF's {@link Generator} with {@link #PROJECT_TYPE},
 * such as the GenModel editor's "Generate Application" command.
 *
 * @see ApplicationNames
 */
public final class ApplicationGenerator {

	/** The EMF generator project type for an application. */
	public static final String PROJECT_TYPE = "com.humanfactor.emf.vernacular.app.codegen.ApplicationProject";

	/** The source of diagnostics reported by the generator. */
	public static final String DIAGNOSTIC_SOURCE = "com.humanfactor.emf.vernacular.app.codegen";

	private ApplicationGenerator() {
	}

	/**
	 * Generates the application plug-in for a GenModel. A GenModel loaded from a
	 * file should be reconciled with its Ecore model first, as EMF's editor does.
	 * The application uses the model plug-in, and by default the edit plug-in:
	 * generate those as well.
	 *
	 * @return problems found in the application settings; an error if the model
	 *         has no root class, in which case nothing is generated
	 */
	public static Diagnostic generate(GenModel genModel, Monitor monitor) {
		genModel.setCanGenerate(true);
		Generator generator = GenModelUtil.createGenerator(genModel);
		try {
			return generator.generate(genModel, PROJECT_TYPE, "Vernacular application", monitor);
		} finally {
			generator.dispose();
		}
	}
}
