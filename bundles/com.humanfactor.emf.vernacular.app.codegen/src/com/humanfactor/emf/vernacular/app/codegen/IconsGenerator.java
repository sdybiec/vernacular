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
 * Generates an application's icons from the designs in its Vernacular model files, after giving the classes without an
 * icon a design. Other generators can be set up with {@link #PROJECT_TYPE} and {@link IconsGeneratorAdapterFactory},
 * such as ModelForge in plain Maven.
 */
public final class IconsGenerator {

	/** The EMF generator project type for icons. */
	public static final String PROJECT_TYPE = "com.humanfactor.emf.vernacular.app.codegen.IconsProject";

	private IconsGenerator() {
	}

	/**
	 * Generates the icons for a GenModel's application: those of the model files in the {@code model} folder of its
	 * desktop application, or else of its browser application.
	 *
	 * @return problems found in the designs; an error if there are no model files, or if they can't be read or written
	 */
	public static Diagnostic generate(GenModel genModel, Monitor monitor) {
		genModel.setCanGenerate(true);
		Generator generator = GenModelUtil.createGenerator(genModel);
		try {
			return generator.generate(genModel, PROJECT_TYPE, "Vernacular icons", monitor);
		} finally {
			generator.dispose();
		}
	}
}
