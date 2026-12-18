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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.codegen.ecore.Generator;
import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenBase;
import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.EMFPlugin;
import org.eclipse.emf.common.util.Monitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jdt.core.JavaCore;

/**
 * Shared behaviour of the validation generator adapters: they take part only
 * in {@link ValidationGenerator#PROJECT_TYPE} generation, and use the
 * precompiled templates in this bundle.
 */
abstract class ValidationGeneratorAdapter extends GenBaseGeneratorAdapter {

	/** Where the JET templates live in this bundle, for dynamic templates. */
	static final String TEMPLATE_LOCATION = "platform:/plugin/com.humanfactor.emf.vernacular.validation.codegen/templates";

	ValidationGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	public boolean canGenerate(Object object, Object projectType) {
		return ValidationGenerator.PROJECT_TYPE.equals(projectType) && object instanceof GenBase genBase
				&& genBase.canGenerate();
	}

	@Override
	public Collection<?> getGenerateChildren(Object object, Object projectType) {
		if (!ValidationGenerator.PROJECT_TYPE.equals(projectType)) {
			return List.of();
		}
		if (object instanceof GenModel genModel) {
			return genModel.getGenPackages();
		}
		if (object instanceof GenPackage genPackage) {
			List<Object> children = new ArrayList<>(genPackage.getNestedGenPackages());
			for (GenClass genClass : genPackage.getGenClasses()) {
				if (ValidationNames.hasValidator(genClass)) {
					children.add(genClass);
				}
			}
			return children;
		}
		return List.of();
	}

	@Override
	public Diagnostic doGenerate(Object object, Object projectType, Monitor monitor) {
		if (!ValidationGenerator.PROJECT_TYPE.equals(projectType)) {
			return Diagnostic.OK_INSTANCE;
		}
		return generateValidation(object, monitor);
	}

	/** Generates this adapter's files. */
	protected abstract Diagnostic generateValidation(Object object, Monitor monitor);

	@Override
	protected void addBaseTemplatePathEntries(List<String> templatePath) {
		templatePath.add(TEMPLATE_LOCATION);
		super.addBaseTemplatePathEntries(templatePath);
	}

	/**
	 * Makes sure the validation project and its source folder exist. A new
	 * project is a Java plug-in project placed next to the model project and
	 * referencing it.
	 */
	protected void ensureValidationProject(GenModel genModel, Monitor monitor) {
		try {
			if (EMFPlugin.IS_ECLIPSE_RUNNING) {
				Workspace.ensureProjectExists(genModel, monitor);
			}
		} finally {
			monitor.done();
		}
	}

	/** Workspace access, kept apart so the class loads outside Eclipse. */
	private static final class Workspace {

		static void ensureProjectExists(GenModel genModel, Monitor monitor) {
			IPath source = new Path(ValidationNames.sourceDirectory(genModel));
			IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
			IProject project = root.getProject(source.segment(0));
			if (project.exists()) {
				return;
			}
			URI location = null;
			List<IProject> referenced = new ArrayList<>();
			String modelProjectName = genModel.getModelProjectDirectory();
			if (modelProjectName != null && !modelProjectName.isEmpty()) {
				IProject modelProject = root.getProject(new Path(modelProjectName).segment(0));
				if (modelProject.exists()) {
					if (JavaCore.create(modelProject).exists()) {
						referenced.add(modelProject);
					}
					java.net.URI modelLocation = modelProject.getLocationURI();
					if (modelLocation != null && !modelProject.getLocation().removeLastSegments(1)
							.equals(root.getLocation())) {
						location = URI.createURI(modelLocation.toString()).trimSegments(1)
								.appendSegment(source.segment(0));
					}
				}
			}
			Generator.createEMFProject(source, location, referenced, monitor, Generator.EMF_PLUGIN_PROJECT_STYLE,
					genModel.getEffectiveModelPluginVariables());
		}
	}

	protected static Diagnostic warnings(String message, List<String> problems) {
		if (problems.isEmpty()) {
			return Diagnostic.OK_INSTANCE;
		}
		BasicDiagnostic diagnostic = new BasicDiagnostic(Diagnostic.WARNING, ValidationGenerator.DIAGNOSTIC_SOURCE,
				0, message, null);
		for (String problem : problems) {
			diagnostic.add(new BasicDiagnostic(Diagnostic.WARNING, ValidationGenerator.DIAGNOSTIC_SOURCE, 0,
					problem, null));
		}
		return diagnostic;
	}
}
