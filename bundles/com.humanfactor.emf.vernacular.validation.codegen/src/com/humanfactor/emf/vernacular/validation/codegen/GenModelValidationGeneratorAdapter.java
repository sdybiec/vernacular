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
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;

/**
 * Creates the validation plug-in's project, manifest and build properties.
 * Existing manifest and build files are left alone, so they can be edited.
 */
class GenModelValidationGeneratorAdapter extends ValidationGeneratorAdapter {

	private static final JETEmitterDescriptor[] TEMPLATES = {
			new JETEmitterDescriptor("manifest.mfjet",
					"com.humanfactor.emf.vernacular.validation.codegen.templates.ManifestTemplate"),
			new JETEmitterDescriptor("build.propertiesjet",
					"com.humanfactor.emf.vernacular.validation.codegen.templates.BuildPropertiesTemplate") };

	GenModelValidationGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	protected Diagnostic generateValidation(Object object, Monitor monitor) {
		GenModel genModel = (GenModel) object;
		monitor.beginTask("", 3);
		try {
			monitor.subTask("Creating the validation project " + ValidationNames.projectDirectory(genModel));
			ensureValidationProject(genModel, createMonitor(monitor, 1));
			String project = ValidationNames.projectDirectory(genModel);
			generateText(project + "/META-INF/MANIFEST.MF", getJETEmitter(TEMPLATES, 0), null, false, "UTF-8",
					createMonitor(monitor, 1));
			generateText(project + "/build.properties", getJETEmitter(TEMPLATES, 1), null, false, "ISO-8859-1",
					createMonitor(monitor, 1));
			return Diagnostic.OK_INSTANCE;
		} finally {
			monitor.done();
		}
	}
}
