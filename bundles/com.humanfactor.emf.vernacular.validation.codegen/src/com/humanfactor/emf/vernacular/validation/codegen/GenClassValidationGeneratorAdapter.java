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

import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;

/**
 * Generates a class's {@code <Class>Validator}, including the rules declared in
 * the model. Mistakes in the declarations come back as warnings.
 */
class GenClassValidationGeneratorAdapter extends ValidationGeneratorAdapter {

	private static final JETEmitterDescriptor[] TEMPLATES = { new JETEmitterDescriptor("ClassValidator.javajet",
			"com.humanfactor.emf.vernacular.validation.codegen.templates.ClassValidatorTemplate") };

	GenClassValidationGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	protected Diagnostic generateValidation(Object object, Monitor monitor) {
		GenClass genClass = (GenClass) object;
		monitor.beginTask("", 1);
		try {
			String className = ValidationNames.validatorClassName(genClass);
			monitor.subTask("Generating " + className);
			generateJava(ValidationNames.sourceDirectory(genClass.getGenModel()),
					ValidationNames.packageName(genClass.getGenPackage()), className, getJETEmitter(TEMPLATES, 0),
					null, createMonitor(monitor, 1));
			return warnings("Some validation annotations on " + genClass.getName() + " were ignored",
					ValidationAnnotations.read(genClass).problems());
		} finally {
			monitor.done();
		}
	}
}
