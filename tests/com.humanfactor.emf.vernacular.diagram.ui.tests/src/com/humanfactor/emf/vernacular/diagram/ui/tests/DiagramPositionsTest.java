/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPositions;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class DiagramPositionsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private final DiagramDefinition writers = DiagramDefinition.on(m.library, "Writers").node("writers").build();
	private final DiagramDefinition books = DiagramDefinition.on(m.library, "Books").node("books").build();

	@TempDir
	Path folder;

	@Test
	void aFilesLayoutIsBesideItAndASharedModelsIsInTheStateFolderByUriAndBranch() {
		Path file = folder.resolve("city.library");
		assertEquals(folder.resolve("city.library.layout"),
				DiagramPositions.location(URI.createFileURI(file.toString()), null, folder.resolve("state")));

		Path shared = DiagramPositions.location(URI.createURI("cdo://server/repo/city"), "main/draft",
				folder.resolve("state"));
		assertEquals(folder.resolve("state").resolve("diagrams"), shared.getParent());
		assertEquals("cdo%3A%2F%2Fserver%2Frepo%2Fcity%40main%2Fdraft.layout", shared.getFileName().toString());
		assertNotEquals(shared, DiagramPositions.location(URI.createURI("cdo://server/repo/city"), "main",
				folder.resolve("state")), "each branch has its own");

		Path longName = DiagramPositions.location(URI.createURI("cdo://server/" + "x".repeat(200)), null, folder);
		assertTrue(longName.getFileName().toString().length() < 120, longName.toString());
	}

	@Test
	void positionsAreKeptPerDiagramAndRootAndSurviveReloading() {
		Resource resource = new ResourceImpl(URI.createFileURI(folder.resolve("city.library").toString()));
		EObject city = m.newLibrary("City");
		EObject ann = m.newWriter("Ann");
		m.writers(city).add(ann);
		resource.getContents().add(city);
		EObject unsaved = m.newWriter("Bob");
		Path file = folder.resolve("city.library.layout");

		DiagramPositions positions = DiagramPositions.load(file);
		assertTrue(positions.isEmpty(writers, city));
		positions.put(writers, city, ann, new Point(120, 40));
		positions.put(writers, city, unsaved, new Point(1, 1));
		positions.save();

		DiagramPositions reloaded = DiagramPositions.load(file);
		assertEquals(new Point(120, 40), reloaded.get(writers, city, ann));
		assertNull(reloaded.get(books, city, ann), "another diagram's");
		assertNull(reloaded.get(writers, city, unsaved), "an object outside a resource isn't kept");
		assertFalse(reloaded.isEmpty(writers, city));

		reloaded.clear(writers, city);
		reloaded.save();
		assertFalse(Files.exists(file), "a layout with nothing moved is removed");
	}

	@Test
	void aLineEditedBadlyIsIgnored() throws Exception {
		Resource resource = new ResourceImpl(URI.createFileURI(folder.resolve("city.library").toString()));
		EObject city = m.newLibrary("City");
		resource.getContents().add(city);
		Path file = folder.resolve("city.library.layout");
		Files.writeString(file, "Writers|/|/=oops\nWriters|/|/0=1,2\n");

		DiagramPositions positions = DiagramPositions.load(file);
		assertNull(positions.get(writers, city, city));
	}
}
