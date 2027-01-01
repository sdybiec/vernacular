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
import java.util.stream.Stream;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.codegen.ecore.Generator;
import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.common.EMFPlugin;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jdt.core.JavaCore;

/**
 * Generates the application plug-in for a GenModel: its project, manifest,
 * {@code plugin.xml}, {@code build.properties} and classes, and a launch
 * configuration for a CDO server if it opens models on one. Existing manifest,
 * {@code plugin.xml}, build and launch files are left alone, so they can be edited;
 * the classes merge, keeping what is marked {@code @generated NOT}.
 */
class GenModelApplicationGeneratorAdapter extends GenBaseGeneratorAdapter {

	/** Where the JET templates live in this bundle, for dynamic templates. */
	static final String TEMPLATE_LOCATION = "platform:/plugin/com.humanfactor.emf.vernacular.app.codegen/templates";

	private static final String TEMPLATES_PACKAGE = "com.humanfactor.emf.vernacular.app.codegen.templates.";

	private static final JETEmitterDescriptor[] TEMPLATES = {
			new JETEmitterDescriptor("manifest.mfjet", TEMPLATES_PACKAGE + "ManifestTemplate"),
			new JETEmitterDescriptor("build.propertiesjet", TEMPLATES_PACKAGE + "BuildPropertiesTemplate"),
			new JETEmitterDescriptor("plugin.xmljet", TEMPLATES_PACKAGE + "PluginXmlTemplate"),
			new JETEmitterDescriptor("Model.javajet", TEMPLATES_PACKAGE + "ModelTemplate"),
			new JETEmitterDescriptor("Application.javajet", TEMPLATES_PACKAGE + "ApplicationTemplate"),
			new JETEmitterDescriptor("Perspective.javajet", TEMPLATES_PACKAGE + "PerspectiveTemplate"),
			new JETEmitterDescriptor("Navigator.javajet", TEMPLATES_PACKAGE + "NavigatorTemplate"),
			new JETEmitterDescriptor("vernacular.jet", TEMPLATES_PACKAGE + "VernacularFileTemplate"),
			new JETEmitterDescriptor("Customization.javajet", TEMPLATES_PACKAGE + "CustomizationTemplate"),
			new JETEmitterDescriptor("server.launchjet", TEMPLATES_PACKAGE + "ServerLaunchTemplate") };

	GenModelApplicationGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	public boolean canGenerate(Object object, Object projectType) {
		return ApplicationGenerator.PROJECT_TYPE.equals(projectType) && object instanceof GenModel genModel
				&& genModel.canGenerate();
	}

	@Override
	public Collection<?> getGenerateChildren(Object object, Object projectType) {
		return List.of();
	}

	@Override
	public Diagnostic doGenerate(Object object, Object projectType, Monitor monitor) {
		if (!ApplicationGenerator.PROJECT_TYPE.equals(projectType)) {
			return Diagnostic.OK_INSTANCE;
		}
		GenModel genModel = (GenModel) object;
		List<String> problems = ApplicationNames.problems(genModel);
		if (ApplicationNames.rootClass(genModel) == null) {
			return diagnostic(Diagnostic.ERROR, "No application was generated for " + genModel.getModelName() + ".",
					problems);
		}
		problems = Stream.concat(problems.stream(), ApplicationNames.cdoProblems(genModel).stream()).toList();
		List<GenPackage> packages = ApplicationNames.packages(genModel);
		monitor.beginTask("", 10 + packages.size());
		try {
			String project = ApplicationNames.projectDirectory(genModel);
			monitor.subTask("Creating the application project " + project);
			ensureProject(genModel, createMonitor(monitor, 1));
			generateText(project + "/META-INF/MANIFEST.MF", getJETEmitter(TEMPLATES, 0), null, false, "UTF-8",
					createMonitor(monitor, 1));
			generateText(project + "/build.properties", getJETEmitter(TEMPLATES, 1), null, false, "ISO-8859-1",
					createMonitor(monitor, 1));
			generateText(project + "/plugin.xml", getJETEmitter(TEMPLATES, 2), null, false, "UTF-8",
					createMonitor(monitor, 1));
			if (ApplicationNames.cdo(genModel)) {
				generateText(project + "/" + ApplicationNames.serverLaunchName(genModel) + ".launch",
						getJETEmitter(TEMPLATES, 9), null, false, "UTF-8", createMonitor(monitor, 1));
			}
			for (GenPackage genPackage : packages) {
				// A starter for the package's presentation, written only once: the application's own file afterwards.
				generateText(project + "/model/" + ApplicationNames.presentationFile(genPackage),
						getJETEmitter(TEMPLATES, 7), new Object[] { genPackage }, false, "UTF-8",
						createMonitor(monitor, 1));
			}
			String source = ApplicationNames.sourceDirectory(genModel);
			String packageName = ApplicationNames.packageName(genModel);
			String[] classes = { ApplicationNames.modelClassName(genModel),
					ApplicationNames.applicationClassName(genModel), ApplicationNames.perspectiveClassName(genModel),
					ApplicationNames.navigatorClassName(genModel), ApplicationNames.customizationClassName(genModel) };
			int[] templates = { 3, 4, 5, 6, 8 };
			for (int i = 0; i < classes.length; i++) {
				monitor.subTask("Generating " + classes[i]);
				generateJava(source, packageName, classes[i], getJETEmitter(TEMPLATES, templates[i]), null,
						createMonitor(monitor, 1));
			}
			return diagnostic(Diagnostic.WARNING, "The application settings of " + genModel.getModelName()
					+ " have mistakes.", problems);
		} finally {
			monitor.done();
		}
	}

	@Override
	protected void addBaseTemplatePathEntries(List<String> templatePath) {
		templatePath.add(TEMPLATE_LOCATION);
		super.addBaseTemplatePathEntries(templatePath);
	}

	static Diagnostic diagnostic(int severity, String message, List<String> problems) {
		if (problems.isEmpty()) {
			return Diagnostic.OK_INSTANCE;
		}
		BasicDiagnostic diagnostic = new BasicDiagnostic(severity, ApplicationGenerator.DIAGNOSTIC_SOURCE, 0, message,
				null);
		for (String problem : problems) {
			diagnostic.add(new BasicDiagnostic(severity, ApplicationGenerator.DIAGNOSTIC_SOURCE, 0, problem, null));
		}
		return diagnostic;
	}

	/**
	 * Makes sure the application project exists: a new one is a Java plug-in
	 * project placed next to the model project and referencing it.
	 */
	private static void ensureProject(GenModel genModel, Monitor monitor) {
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
			IPath source = new Path(ApplicationNames.sourceDirectory(genModel));
			IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
			IProject project = root.getProject(source.segment(0));
			if (project.exists()) {
				return;
			}
			URI location = null;
			List<IProject> referenced = new ArrayList<>();
			for (String directory : new String[] { genModel.getModelProjectDirectory(),
					genModel.getEditProjectDirectory() }) {
				if (directory == null || directory.isEmpty()) {
					continue;
				}
				IProject other = root.getProject(new Path(directory).segment(0));
				if (!other.exists()) {
					continue;
				}
				if (JavaCore.create(other).exists() && !referenced.contains(other)) {
					referenced.add(other);
				}
				java.net.URI otherLocation = other.getLocationURI();
				if (location == null && otherLocation != null
						&& !other.getLocation().removeLastSegments(1).equals(root.getLocation())) {
					location = URI.createURI(otherLocation.toString()).trimSegments(1)
							.appendSegment(source.segment(0));
				}
			}
			Generator.createEMFProject(source, location, referenced, monitor, Generator.EMF_PLUGIN_PROJECT_STYLE,
					genModel.getEffectiveModelPluginVariables());
		}
	}
}
