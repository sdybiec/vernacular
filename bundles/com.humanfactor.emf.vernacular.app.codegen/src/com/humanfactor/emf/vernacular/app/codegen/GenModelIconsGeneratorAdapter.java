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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;

import com.humanfactor.emf.vernacular.icons.IconSet;

/** Generates the icons for a GenModel's application, for {@link IconsGenerator#PROJECT_TYPE}. */
class GenModelIconsGeneratorAdapter extends GenBaseGeneratorAdapter {

	GenModelIconsGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	public boolean canGenerate(Object object, Object projectType) {
		return IconsGenerator.PROJECT_TYPE.equals(projectType) && object instanceof GenModel genModel
				&& genModel.canGenerate();
	}

	@Override
	public Collection<?> getGenerateChildren(Object object, Object projectType) {
		return List.of();
	}

	@Override
	public Diagnostic doGenerate(Object object, Object projectType, Monitor monitor) {
		if (!IconsGenerator.PROJECT_TYPE.equals(projectType)) {
			return Diagnostic.OK_INSTANCE;
		}
		GenModel genModel = (GenModel) object;
		monitor.beginTask("", 1);
		try {
			List<EPackage> packages = new ArrayList<>();
			List<URI> files = new ArrayList<>();
			for (String project : List.of(ApplicationNames.projectDirectory(genModel),
					BrowserNames.projectDirectory(genModel))) {
				for (GenPackage genPackage : files.isEmpty() ? ApplicationNames.packages(genModel) : List.<GenPackage>of()) {
					URI file = toPlatformResourceURI(
							toURI(project + "/model/" + ApplicationNames.presentationFile(genPackage)));
					if (getURIConverter().exists(file, null)) {
						files.add(file);
						packages.add(genPackage.getEcorePackage());
					}
				}
			}
			if (files.isEmpty()) {
				return diagnostic(Diagnostic.ERROR, genModel, List.of("There is no Vernacular model file in "
						+ ApplicationNames.projectDirectory(genModel) + "/model; generate the application first."));
			}
			monitor.subTask("Generating the icons of " + genModel.getModelName());
			IconSet icons = IconSet.load(packages, files, getURIConverter());
			icons.addDesigns();
			icons.save();
			return diagnostic(Diagnostic.WARNING, genModel, icons.problems());
		} catch (Exception e) {
			return diagnostic(Diagnostic.ERROR, genModel, List.of(String.valueOf(e.getMessage())));
		} finally {
			monitor.done();
		}
	}

	private static Diagnostic diagnostic(int severity, GenModel genModel, List<String> problems) {
		return GenModelApplicationGeneratorAdapter.diagnostic(severity,
				"The icons of " + genModel.getModelName()
						+ (severity == Diagnostic.ERROR ? " couldn't be generated." : " were generated with problems."),
				problems);
	}
}
