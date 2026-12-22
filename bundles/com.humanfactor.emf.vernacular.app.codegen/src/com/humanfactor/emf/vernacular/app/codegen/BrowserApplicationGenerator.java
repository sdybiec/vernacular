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
 * Generates a Vernacular browser application for a GenModel: a folder with the page, its script, a build script and
 * {@code package.json}, for documents holding the model's root class, as {@link ApplicationGenerator} does for the
 * desktop. Its files come from templates in this bundle's {@code browser} folder, which {@link BrowserTemplate} fills
 * in.
 * <p>
 * The application reads the model's Ecore files and its Vernacular model files when its page starts, from a
 * {@code model} folder its build script fills: the Ecore files from where the model's project keeps them, and the
 * Vernacular model files from the browser application's own {@code model} folder if it has them, or else from the
 * desktop application's, so that both read one file, or else from starters written into its own.
 * <p>
 * The generator is an EMF generator "project type", so it runs from any tool that drives EMF's {@link Generator} with
 * {@link #PROJECT_TYPE} and {@link BrowserApplicationGeneratorAdapterFactory}, such as ModelForge in plain Maven.
 */
public final class BrowserApplicationGenerator {

	/** The EMF generator project type for a browser application. */
	public static final String PROJECT_TYPE = "com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationProject";

	private BrowserApplicationGenerator() {
	}

	/**
	 * Generates the browser application for a GenModel. A GenModel loaded from a file should be reconciled with its
	 * Ecore model first, as EMF's editor does.
	 *
	 * @return problems found in the application settings and paths; an error if the model has no root class, when
	 *         nothing is generated
	 */
	public static Diagnostic generate(GenModel genModel, Monitor monitor) {
		genModel.setCanGenerate(true);
		Generator generator = GenModelUtil.createGenerator(genModel);
		try {
			return generator.generate(genModel, PROJECT_TYPE, "Vernacular browser application", monitor);
		} finally {
			generator.dispose();
		}
	}
}
