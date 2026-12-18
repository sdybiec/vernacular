/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.file.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.emf.common.util.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.FileProblem.Severity;
import com.humanfactor.emf.vernacular.edit.file.PresentationMove;
import com.humanfactor.emf.vernacular.file.ui.MovePresentationHandler;

/** The workspace rules of the Move Presentation to Vernacular Model File command. */
class MovePresentationHandlerTest {

	private IProject project;

	@BeforeEach
	void createProject() throws CoreException {
		project = ResourcesPlugin.getWorkspace().getRoot().getProject("move.handler.test");
		project.create(null);
		project.open(null);
	}

	@AfterEach
	void deleteProject() throws CoreException {
		project.delete(true, true, null);
	}

	@Test
	void theDefaultTargetIsInTheProjectsModelFolder() throws CoreException {
		IFile ecore = file("model/versions/2.0.0/library.ecore");
		assertEquals(IPath.fromOSString("/move.handler.test/model/library.vernacular"),
				MovePresentationHandler.defaultTarget(ecore));
	}

	@Test
	void onlyAnEarlierVersionFolderHasANewerVersion() throws CoreException {
		IFile one = file("model/versions/1.0.0/library.ecore");
		IFile two = file("model/versions/2.0.0/library.ecore");
		IFile ten = file("model/versions/1.10.0/library.ecore");
		file("model/versions/3.0.0/other.ecore");
		assertEquals("2.0.0", MovePresentationHandler.newerVersion(one));
		assertEquals("2.0.0", MovePresentationHandler.newerVersion(ten));
		assertNull(MovePresentationHandler.newerVersion(two));
		assertNull(MovePresentationHandler.newerVersion(file("model/library.ecore")));
	}

	@Test
	void theSummaryListsEachKindOfResult() {
		PresentationMove.Result result = new PresentationMove.Result(List.of("Book: label"),
				List.of("Book.author: onDelete"), List.of("Book: columns (the file sets it)"));
		FileProblem problem = new FileProblem(URI.createURI("library.vernacular"),
				Severity.WARNING, "old version");
		String summary = MovePresentationHandler.summary(new PresentationMove.Checked(result, List.of(problem)),
				IPath.fromOSString("/p/model/library.vernacular"));
		assertEquals(String.join("\n", "Moved into library.vernacular:", "  Book: label", "",
				"Moved to the domain source:", "  Book.author: onDelete", "", "Dropped or left in place:",
				"  Book: columns (the file sets it)", "", "Problems in library.vernacular:", "  " + problem),
				summary);
	}

	@Test
	void anEmptyMoveSaysSo() {
		PresentationMove.Result result = new PresentationMove.Result(List.of(), List.of(), List.of());
		assertEquals("The model has no presentation annotations to move.", MovePresentationHandler
				.summary(new PresentationMove.Checked(result, List.of()), IPath.fromOSString("/p/x.vernacular")));
	}

	private IFile file(String path) throws CoreException {
		IPath full = IPath.fromOSString(path);
		for (int i = 1; i < full.segmentCount(); i++) {
			IFolder folder = project.getFolder(full.uptoSegment(i));
			if (!folder.exists()) {
				folder.create(true, true, null);
			}
		}
		IFile file = project.getFile(full);
		file.create(new ByteArrayInputStream(new byte[0]), true, null);
		return file;
	}
}
