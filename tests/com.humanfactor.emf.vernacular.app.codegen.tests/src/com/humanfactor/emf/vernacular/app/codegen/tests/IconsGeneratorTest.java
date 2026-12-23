/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.codegen.ApplicationGenerator;
import com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationGenerator;
import com.humanfactor.emf.vernacular.app.codegen.IconsGenerator;

/** Generating Librarian's icons in the workspace. */
class IconsGeneratorTest {

	private final IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();

	@AfterEach
	void deleteProjects() throws CoreException {
		for (IProject project : root.getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@Test
	void generatesIconsBesideTheApplicationsModelFile() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("icons.run");
		assertEquals(Diagnostic.OK, ApplicationGenerator.generate(model.genModel, new BasicMonitor()).getSeverity());
		Diagnostic diagnostic = IconsGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, diagnostic.getSeverity(), diagnostic::toString);

		Path folder = location("icons.run.app").resolve("model");
		assertIcons(folder);
		String before = Files.readString(folder.resolve("library.vernacular"));
		assertEquals(Diagnostic.OK, IconsGenerator.generate(model.genModel, new BasicMonitor()).getSeverity());
		assertEquals(before, Files.readString(folder.resolve("library.vernacular")), "generating again changes nothing");
	}

	@Test
	void generatesIconsForABrowserApplicationAlone() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("icons.web");
		BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		Diagnostic diagnostic = IconsGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, diagnostic.getSeverity(), diagnostic::toString);
		assertIcons(location("icons.web.web").resolve("model"));
	}

	@Test
	void needsAModelFile() {
		Diagnostic diagnostic = IconsGenerator.generate(new LibrarianGenModel("icons.none").genModel, new BasicMonitor());
		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertTrue(diagnostic.toString().contains("There is no Vernacular model file in /icons.none.app/model"),
				diagnostic::toString);
	}

	private static void assertIcons(Path folder) throws IOException {
		assertTrue(Files.exists(folder.resolve("icons/Book.svg")));
		assertTrue(Files.exists(folder.resolve("icons/Book-disabled.svg")));
		String file = Files.readString(folder.resolve("library.vernacular"));
		assertTrue(file.contains("<icons name=\"Book\" image=\"icons/Book.svg\">"), file);
		assertTrue(file.contains("<palette>"), file);
	}

	private Path location(String project) {
		return Path.of(root.getProject(project).getLocation().toOSString());
	}
}
