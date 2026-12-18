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

/**
 * Compares generated files with the reviewed copies in {@code snapshots/}.
 * <p>
 * Build with {@code -Dvernacular.updateSnapshots=true} to accept new output,
 * then review the difference.
 */
class GeneratedSnapshotTest {

	private static final String PROJECT = "snapshot.library";

	private static Path applicationProject;
	private static String packagePath;

	@BeforeAll
	static void generate() {
		LibraryGenModel model = new LibraryGenModel(PROJECT);
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(PROJECT + ".app");
		applicationProject = project.getLocation().toFile().toPath();
		packagePath = "src/" + model.basePackage().replace('.', '/') + "/app/";
	}

	@AfterAll
	static void deleteProjects() throws CoreException {
		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "META-INF/MANIFEST.MF", "build.properties", "plugin.xml", "LibraryModel.java",
			"LibraryApplication.java", "LibraryPerspective.java", "LibraryNavigator.java", "LibraryCustomization.java",
			"model/library.vernacular" })
	void matchesSnapshot(String file) throws Exception {
		Path generated = applicationProject.resolve(file.endsWith(".java") ? packagePath + file : file);
		String actual = read(generated);
		Path snapshot = CodegenBundle.testsDirectory().resolve("snapshots").resolve(Path.of(file).getFileName()
				+ ".txt");
		if (Boolean.getBoolean("vernacular.updateSnapshots")) {
			Files.writeString(snapshot, actual, StandardCharsets.UTF_8);
			return;
		}
		assertTrue(Files.exists(snapshot), () -> snapshot + " is missing; build with -Dvernacular.updateSnapshots=true");
		assertEquals(read(snapshot), actual,
				() -> file + " differs from its snapshot; build with -Dvernacular.updateSnapshots=true and review");
	}

	/**
	 * A file's text with {@code \n} line ends: the generator writes the
	 * platform's, and Git may check snapshots out with {@code \r\n} on Windows.
	 */
	private static String read(Path path) throws java.io.IOException {
		return Files.readString(path, StandardCharsets.UTF_8).replace("\r\n", "\n");
	}
}
