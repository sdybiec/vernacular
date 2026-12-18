/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen;

import org.eclipse.emf.codegen.ecore.generator.Generator;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.util.GenModelUtil;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;

/**
 * Runs validation code generation for a GenModel.
 * <p>
 * The generator is a normal EMF generator "project type", so it also runs from
 * any tool that drives EMF's {@link Generator} with
 * {@link #PROJECT_TYPE}, such as the GenModel editor's "Generate Validation
 * Code" command.
 */
public final class ValidationGenerator {

	/** The EMF generator project type for validation code. */
	public static final String PROJECT_TYPE = "com.humanfactor.emf.vernacular.validation.codegen.ValidationProject";

	/** The source of diagnostics reported by the generator. */
	public static final String DIAGNOSTIC_SOURCE = "com.humanfactor.emf.vernacular.validation.codegen";

	private ValidationGenerator() {
	}

	/**
	 * Generates the validation plug-in for a GenModel. A GenModel loaded from a
	 * file should be reconciled with its Ecore model first, as EMF's editor does.
	 *
	 * @return problems found, such as annotation mistakes; the files are
	 *         generated regardless
	 */
	public static Diagnostic generate(GenModel genModel, Monitor monitor) {
		genModel.setCanGenerate(true);
		Generator generator = GenModelUtil.createGenerator(genModel);
		try {
			return generator.generate(genModel, PROJECT_TYPE, "Vernacular validation", monitor);
		} finally {
			generator.dispose();
		}
	}
}
