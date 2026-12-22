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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.Test;

/**
 * The GenModels and Ecore files behind the snapshots, saved in {@code snapshots/inputs} as projects of a workspace, so
 * that {@code web/}'s TypeScript renderer generates from exactly what this bundle's tests generate from and can be
 * checked against the same snapshots, byte for byte. {@code BrowserSnapshotTest}'s browser application comes from
 * {@code inputs/librarian}, and {@code GeneratedSnapshotTest}'s starter model file from {@code inputs/snapshot.library}.
 * Build with {@code -Dvernacular.updateSnapshots=true} to save them again.
 */
class RendererInputsTest {

	@Test
	void librarianWithVellum() throws IOException {
		LibrarianGenModel model = new LibrarianGenModel("librarian").configure(Map.of("webVellum", "true"));
		check("librarian/model/library.genmodel", save(model.genModel.eResource()));
		check("librarian/model/library.ecore", save(model.ePackage.eResource()));
	}

	@Test
	void snapshotLibrary() throws IOException {
		LibraryGenModel model = new LibraryGenModel("snapshot.library");
		check("snapshot.library/model/library.genmodel", save(model.genModel.eResource()));
		check("snapshot.library/model/library.ecore", save(model.ePackage.eResource()));
	}

	private static String save(Resource resource) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		resource.save(out, Map.of(Resource.OPTION_LINE_DELIMITER, "\n"));
		return out.toString(StandardCharsets.UTF_8);
	}

	private static void check(String file, String actual) throws IOException {
		Path saved = CodegenBundle.testsDirectory().resolve("snapshots/inputs").resolve(file);
		if (Boolean.getBoolean("vernacular.updateSnapshots")) {
			Files.createDirectories(saved.getParent());
			Files.writeString(saved, actual, StandardCharsets.UTF_8);
			return;
		}
		assertTrue(Files.exists(saved), () -> saved + " is missing; build with -Dvernacular.updateSnapshots=true");
		assertEquals(Files.readString(saved, StandardCharsets.UTF_8), actual,
				() -> file + " differs from what the tests generate from; build with -Dvernacular.updateSnapshots=true");
	}
}
