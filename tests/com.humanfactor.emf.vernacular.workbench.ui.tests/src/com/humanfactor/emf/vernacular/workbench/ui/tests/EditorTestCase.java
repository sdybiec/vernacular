/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;

/** A project in the workspace, and what opening and changing its files in the IDE takes. */
abstract class EditorTestCase {

	private static final String LIBRARIAN = "/com.humanfactor.emf.vernacular.examples.library/model/";

	protected IProject project;
	protected final Answers interaction = new Answers();

	@BeforeEach
	void createProject() throws CoreException {
		if (page().findView("org.eclipse.ui.internal.introview") != null) {
			page().hideView(page().findView("org.eclipse.ui.internal.introview"));
		}
		project = ResourcesPlugin.getWorkspace().getRoot().getProject("app");
		project.create(null);
		project.open(null);
	}

	@AfterEach
	void deleteProject() throws CoreException {
		page().closeAllEditors(false);
		settle();
		project.delete(true, true, null);
		settle();
	}

	/** Librarian's model file, with its model beside it. */
	protected IFile librarian() throws Exception {
		for (String name : List.of("library.properties", "versions/2.0.0/library.ecore")) {
			file("model/" + name, librarian(name));
		}
		URI example = URI.createURI(LIBRARIAN);
		for (URL icon : Collections.list(Platform.getBundle(example.segment(0)).findEntries("model/icons", "*.svg", false))) {
			String name = "icons/" + icon.getPath().substring(icon.getPath().lastIndexOf('/') + 1);
			file("model/" + name, librarian(name));
		}
		return file("model/library.vernacular", librarian("library.vernacular"));
	}

	private static byte[] librarian(String name) throws Exception {
		try (InputStream in = URIConverter.INSTANCE.createInputStream(URI.createPlatformPluginURI(LIBRARIAN + name, true))) {
			return in.readAllBytes();
		}
	}

	protected IFile file(String path, String text) throws CoreException {
		return file(path, text.getBytes(StandardCharsets.UTF_8));
	}

	/** Creates a file, or replaces what is in it, as another editor would. */
	protected IFile file(String path, byte[] content) throws CoreException {
		IFile file = project.getFile(IPath.fromPortableString(path));
		create(file.getParent());
		if (file.exists()) {
			file.setContents(new ByteArrayInputStream(content), true, false, null);
		} else {
			file.create(new ByteArrayInputStream(content), true, null);
		}
		return file;
	}

	private static void create(IContainer folder) throws CoreException {
		if (folder instanceof IFolder missing && !missing.exists()) {
			create(missing.getParent());
			missing.create(IResource.NONE, true, null);
		}
	}

	protected static String text(IFile file) throws Exception {
		try (InputStream in = file.getContents(true)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	/** An {@code .ecore} of one class with a name. */
	protected static String ecore(String name, String className, String features) {
		return """
				<?xml version="1.0" encoding="UTF-8"?>
				<ecore:EPackage xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
				    xmlns:ecore="http://www.eclipse.org/emf/2002/Ecore" name="%1$s"
				    nsURI="http://example.org/%1$s/1.0" nsPrefix="%1$s">
				  <eClassifiers xsi:type="ecore:EClass" name="%2$s">
				    <eStructuralFeatures xsi:type="ecore:EAttribute" name="name"
				        eType="ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString"/>
				    %3$s
				  </eClassifiers>
				</ecore:EPackage>
				""".formatted(name, className, features);
	}

	protected static String settings(String name, String settings) {
		return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
				+ "<vernacular:VernacularModel xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
				+ " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
				+ " xmlns:vernacular=\"http://www.humanfactor.com/vernacular/file/1.0\" packageURI=\"http://example.org/"
				+ name + "\" modelVersion=\"1.0\">" + settings + "</vernacular:VernacularModel>\n";
	}

	/** Opens a file as a double click does, with a test answering its questions. */
	protected ModelFileEditor open(IFile file) throws Exception {
		ModelFileEditor editor = assertInstanceOf(ModelFileEditor.class, IDE.openEditor(page(), file));
		DocumentHost.setInteraction(editor.getDocument(), interaction);
		settle();
		return editor;
	}

	protected static IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	/** Lets the workbench react, for a moment at least and until it has nothing left to do. */
	protected static void settle() {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 300;
		while (true) {
			if (!display.readAndDispatch()) {
				if (System.currentTimeMillis() >= end) {
					return;
				}
				try {
					Thread.sleep(10);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					return;
				}
			}
		}
	}

	/** Answers questions as told, and remembers them. */
	protected static final class Answers implements Interaction {

		boolean confirm;
		boolean replace;
		final List<String> savesAsked = new ArrayList<>();
		final List<String> reloadsAsked = new ArrayList<>();
		final List<String> warnings = new ArrayList<>();

		@Override
		public boolean confirmSave(Shell shell, List<String> asked) {
			asked.forEach(text -> savesAsked.add(text.substring(0, text.indexOf(". "))));
			return confirm;
		}

		@Override
		public boolean confirmReload(Shell shell, String name) {
			reloadsAsked.add(name);
			return replace;
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			warnings.add(warning.getMessage());
			return Decision.CANCEL;
		}

		@Override
		public URI chooseToOpen(Shell shell, List<String> extensions) {
			throw new AssertionError("not asked in the IDE");
		}

		@Override
		public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
			throw new AssertionError("not asked in the IDE");
		}

		@Override
		public Answer askToSave(Shell shell, String name) {
			throw new AssertionError("the workbench asks");
		}

		@Override
		public void showError(Shell shell, String title, Diagnostic diagnostic) {
			throw new AssertionError(title + ": " + diagnostic);
		}
	}
}
