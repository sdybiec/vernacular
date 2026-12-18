/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.jface.viewers.StructuredSelection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.codegen.ui.GenModelSelection;

class GenModelSelectionTest {

	@AfterEach
	void deleteProjects() throws CoreException {
		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@Test
	void findsTheGenModelOfASelectedElement() {
		ShelfModel model = ShelfModel.plain("selection");
		assertSame(model.genModel, GenModelSelection.resolve(new StructuredSelection(model.genPackage())));
		assertSame(model.genModel,
				GenModelSelection.resolve(new StructuredSelection(model.genPackage().getGenClasses().get(1))));
	}

	@Test
	void loadsASelectedGenModelFile() throws Exception {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject("selection.files");
		project.create(null);
		project.open(null);
		project.getFolder("model").create(true, true, null);
		ShelfModel model = ShelfModel.annotated("selection.files");
		model.ePackage.eResource().save(null);
		model.genModel.eResource().save(null);
		project.refreshLocal(IProject.DEPTH_INFINITE, null);

		IFile file = project.getFile("model/shelf.genmodel");
		GenModel loaded = GenModelSelection.resolve(new StructuredSelection(file));
		assertNotNull(loaded);
		assertEquals("Shelf", loaded.getModelName());
		assertEquals(3, loaded.getGenPackages().get(0).getGenClasses().size());
	}

	@Test
	void ignoresOtherSelections() throws Exception {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject("selection.other");
		project.create(null);
		project.open(null);
		IFile text = project.getFile("notes.txt");
		text.create(new ByteArrayInputStream("notes".getBytes(StandardCharsets.UTF_8)), true, null);

		assertNull(GenModelSelection.resolve(new StructuredSelection(text)));
		assertNull(GenModelSelection.resolve(new StructuredSelection("text")));
		assertNull(GenModelSelection.resolve(StructuredSelection.EMPTY));
		ShelfModel model = ShelfModel.plain("selection.two");
		assertNull(GenModelSelection.resolve(new StructuredSelection(new Object[] { model.genModel, model.genPackage() })),
				"one GenModel at a time");
	}
}
