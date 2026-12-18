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
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;

/**
 * Generates a package's {@code <Prefix>Validators} registration class.
 */
class GenPackageValidationGeneratorAdapter extends ValidationGeneratorAdapter {

	private static final JETEmitterDescriptor[] TEMPLATES = { new JETEmitterDescriptor("PackageValidators.javajet",
			"com.humanfactor.emf.vernacular.validation.codegen.templates.PackageValidatorsTemplate") };

	GenPackageValidationGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	protected Diagnostic generateValidation(Object object, Monitor monitor) {
		GenPackage genPackage = (GenPackage) object;
		if (genPackage.getGenClasses().isEmpty()) {
			return Diagnostic.OK_INSTANCE;
		}
		monitor.beginTask("", 1);
		try {
			String className = ValidationNames.validatorsClassName(genPackage);
			monitor.subTask("Generating " + className);
			generateJava(ValidationNames.sourceDirectory(genPackage.getGenModel()),
					ValidationNames.packageName(genPackage), className, getJETEmitter(TEMPLATES, 0), null,
					createMonitor(monitor, 1));
			return Diagnostic.OK_INSTANCE;
		} finally {
			monitor.done();
		}
	}
}
