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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.util.BasicMonitor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationGenerator;
import com.humanfactor.emf.vernacular.app.codegen.BrowserApplicationGenerator;

/**
 * Librarian's generated browser application, with Vellum, matches the snapshots in {@code snapshots/browser}, which
 * show what the templates write and which the TypeScript renderer is checked against. Build with
 * {@code -Dvernacular.updateSnapshots=true} to write them again after changing a template.
 */
class BrowserSnapshotTest {

	private static final String PROJECT = "librarian";

	private static Path application;

	@BeforeAll
	static void generate() {
		LibrarianGenModel model = new LibrarianGenModel(PROJECT).configure(Map.of("webVellum", "true"));
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		application = ResourcesPlugin.getWorkspace().getRoot().getProject(PROJECT + ".web").getLocation().toFile()
				.toPath();
	}

	@AfterAll
	static void deleteProjects() throws CoreException {
		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "package.json", "tsconfig.json", "build.mjs", "index.html", "src/main.ts",
			"src/behavior.ts", "README.md", ".gitignore" })
	void matchesSnapshot(String file) throws Exception {
		String actual = Files.readString(application.resolve(file), StandardCharsets.UTF_8);
		Path snapshot = CodegenBundle.testsDirectory().resolve("snapshots/browser").resolve(file);
		if (Boolean.getBoolean("vernacular.updateSnapshots")) {
			Files.createDirectories(snapshot.getParent());
			Files.writeString(snapshot, actual, StandardCharsets.UTF_8);
			return;
		}
		assertTrue(Files.exists(snapshot), () -> snapshot + " is missing; build with -Dvernacular.updateSnapshots=true");
		assertEquals(Files.readString(snapshot, StandardCharsets.UTF_8), actual,
				() -> file + " differs from its snapshot; build with -Dvernacular.updateSnapshots=true and review");
	}
}
