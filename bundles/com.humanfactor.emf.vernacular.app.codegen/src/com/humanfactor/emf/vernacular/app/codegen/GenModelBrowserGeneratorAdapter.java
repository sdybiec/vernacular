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

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.codegen.ecore.generator.GeneratorAdapterFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.codegen.ecore.genmodel.generator.GenBaseGeneratorAdapter;
import org.eclipse.emf.common.EMFPlugin;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.Monitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;

/**
 * Generates the browser application for a GenModel, for {@link BrowserApplicationGenerator#PROJECT_TYPE}.
 */
class GenModelBrowserGeneratorAdapter extends GenBaseGeneratorAdapter {

	/** The starter Vernacular model file, the desktop application's template. */
	private static final JETEmitterDescriptor[] TEMPLATES = { new JETEmitterDescriptor("vernacular.jet",
			"com.humanfactor.emf.vernacular.app.codegen.templates.VernacularFileTemplate") };

	GenModelBrowserGeneratorAdapter(GeneratorAdapterFactory factory) {
		super(factory);
	}

	@Override
	public boolean canGenerate(Object object, Object projectType) {
		return BrowserApplicationGenerator.PROJECT_TYPE.equals(projectType) && object instanceof GenModel genModel
				&& genModel.canGenerate();
	}

	@Override
	public Collection<?> getGenerateChildren(Object object, Object projectType) {
		return List.of();
	}

	@Override
	public Diagnostic doGenerate(Object object, Object projectType, Monitor monitor) {
		if (!BrowserApplicationGenerator.PROJECT_TYPE.equals(projectType)) {
			return Diagnostic.OK_INSTANCE;
		}
		GenModel genModel = (GenModel) object;
		List<String> problems = new ArrayList<>(ApplicationNames.problems(genModel));
		if (ApplicationNames.rootClass(genModel) == null) {
			return diagnostic(Diagnostic.ERROR,
					"No browser application was generated for " + genModel.getModelName() + ".", problems);
		}
		List<GenPackage> packages = ApplicationNames.packages(genModel);
		List<BrowserTemplate.File> files = BrowserTemplate.files();
		monitor.beginTask("", 2 + packages.size() + files.size());
		try {
			String project = BrowserNames.projectDirectory(genModel);
			monitor.subTask("Creating the browser application's folder " + project);
			ensureProject(genModel, project);
			monitor.worked(1);
			URI folder = location(project + "/");
			String modelFiles = modelFiles(genModel, project, packages, monitor);
			List<String> ecoreSources = new ArrayList<>();
			for (GenPackage genPackage : packages) {
				Resource resource = genPackage.getEcorePackage().eResource();
				ecoreSources.add(relative(resource == null ? null : resource.getURI(), folder,
						"the Ecore file of " + genPackage.getPackageName(), problems));
			}
			String modelFilesPath = relative(location(modelFiles + "/"), folder, "the Vernacular model files",
					problems);
			Map<String, Object> values = BrowserNames.values(genModel, ecoreSources,
					modelFilesPath.endsWith("/") ? modelFilesPath.substring(0, modelFilesPath.length() - 1)
							: modelFilesPath);
			for (BrowserTemplate.File file : files) {
				monitor.subTask("Generating " + file.path());
				write(project + "/" + file.path(),
						BrowserTemplate.render(BrowserTemplate.read(file.template()), values), file.once());
				monitor.worked(1);
			}
			return diagnostic(Diagnostic.WARNING,
					"The browser application of " + genModel.getModelName() + " was generated with problems.",
					problems);
		} catch (Exception e) {
			problems.add(String.valueOf(e.getMessage()));
			return diagnostic(Diagnostic.ERROR,
					"The browser application of " + genModel.getModelName() + " couldn't be written.", problems);
		} finally {
			monitor.done();
		}
	}

	/**
	 * The workspace path of the folder of the application's Vernacular model files: its own {@code model} folder if
	 * it holds them, or else the desktop application's if it does, or else its own, with starters written into it.
	 */
	private String modelFiles(GenModel genModel, String project, List<GenPackage> packages, Monitor monitor) {
		String own = project + "/model";
		String desktop = ApplicationNames.projectDirectory(genModel) + "/model";
		if (holds(own, packages)) {
			return own;
		}
		if (holds(desktop, packages)) {
			return desktop;
		}
		for (GenPackage genPackage : packages) {
			generateText(own + "/" + ApplicationNames.presentationFile(genPackage), getJETEmitter(TEMPLATES, 0),
					new Object[] { genPackage }, false, "UTF-8", createMonitor(monitor, 1));
		}
		return own;
	}

	private boolean holds(String folder, List<GenPackage> packages) {
		for (GenPackage genPackage : packages) {
			if (!exists(toURI(folder + "/" + ApplicationNames.presentationFile(genPackage)))) {
				return false;
			}
		}
		return true;
	}

	/** Where a workspace path is, as the generator's URI converter maps it: in the workspace, or in a folder. */
	private URI location(String workspacePath) {
		return getURIConverter().normalize(toPlatformResourceURI(toURI(workspacePath)));
	}

	/**
	 * A file's or folder's path relative to the application's folder, or its absolute path, with a problem saying so,
	 * if it has none.
	 */
	private static String relative(URI target, URI folder, String what, List<String> problems) {
		if (target == null) {
			problems.add("The GenModel doesn't say where " + what + " is; build.mjs names it as unknown.");
			return "unknown";
		}
		URI relative = target.deresolve(folder, true, true, false);
		if (relative.isRelative()) {
			String path = URI.decode(relative.toString());
			return path.isEmpty() ? "." : path;
		}
		String absolute = target.isFile() ? target.toFileString() : URI.decode(target.toString());
		problems.add("build.mjs names " + what + " by its absolute location, " + absolute
				+ ", since it isn't beside the browser application.");
		return absolute;
	}

	private void write(String workspacePath, String text, boolean once) throws Exception {
		URI uri = toURI(workspacePath);
		if (once && exists(uri)) {
			return;
		}
		ensureContainerExists(uri.trimSegments(1), new BasicMonitor());
		try (OutputStream out = createOutputStream(uri)) {
			out.write(text.getBytes(StandardCharsets.UTF_8));
		}
	}

	@Override
	protected void addBaseTemplatePathEntries(List<String> templatePath) {
		templatePath.add(GenModelApplicationGeneratorAdapter.TEMPLATE_LOCATION);
		super.addBaseTemplatePathEntries(templatePath);
	}

	private static Diagnostic diagnostic(int severity, String message, List<String> problems) {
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
	 * In Eclipse, makes the application's folder a project of its own, with no natures, beside the model's project
	 * if that isn't in the workspace's folder. Outside Eclipse, writing a file makes its folders.
	 */
	private static void ensureProject(GenModel genModel, String project) throws CoreException {
		if (EMFPlugin.IS_ECLIPSE_RUNNING) {
			Workspace.ensureProjectExists(genModel, project);
		}
	}

	/** Workspace access, kept apart so the class loads outside Eclipse. */
	private static final class Workspace {
		static void ensureProjectExists(GenModel genModel, String directory) throws CoreException {
			IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
			IProject project = root.getProject(new Path(directory).segment(0));
			if (!project.exists()) {
				IProjectDescription description = ResourcesPlugin.getWorkspace().newProjectDescription(project.getName());
				String modelDirectory = genModel.getModelProjectDirectory();
				if (modelDirectory != null && !modelDirectory.isEmpty()) {
					IProject model = root.getProject(new Path(modelDirectory).segment(0));
					if (model.exists() && model.getLocation() != null
							&& !model.getLocation().removeLastSegments(1).equals(root.getLocation())) {
						description.setLocation(model.getLocation().removeLastSegments(1).append(project.getName()));
					}
				}
				project.create(description, null);
			}
			if (!project.isOpen()) {
				project.open(null);
			}
		}
	}
}
