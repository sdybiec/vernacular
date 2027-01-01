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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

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
import com.humanfactor.emf.vernacular.app.codegen.BrowserNames;

/** Generating Librarian's browser application in the workspace. */
class BrowserApplicationGeneratorTest {

	private final IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();

	@AfterEach
	void deleteProjects() throws CoreException {
		for (IProject project : root.getProjects()) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	@Test
	void namesTheApplicationAfterTheModel() {
		LibrarianGenModel model = new LibrarianGenModel("web.names");
		assertEquals("/web.names.web", BrowserNames.projectDirectory(model.genModel));
		assertEquals("web.names.web", BrowserNames.npmName(model.genModel));
		assertEquals("library", BrowserNames.scriptName(model.genModel));
		assertFalse(BrowserNames.vellum(model.genModel));
		model.configure(Map.of("webProjectDirectory", "Library Web", "webVellum", "true", "webCheckouts", "/src/"));
		assertEquals("/Library Web", BrowserNames.projectDirectory(model.genModel));
		assertEquals("library-web", BrowserNames.npmName(model.genModel));
		assertTrue(BrowserNames.vellum(model.genModel));
		assertEquals("/src", BrowserNames.checkouts(model.genModel));
	}

	@Test
	void generatesAnApplicationThatReadsTheModelFromItsProject() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("web.run");
		Diagnostic diagnostic = BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK, diagnostic.getSeverity(), diagnostic::toString);

		Path app = location("web.run.web");
		String build = read(app.resolve("build.mjs"));
		assertTrue(build.contains("  \"../web.run/model/library.ecore\",\n"), build);
		assertTrue(build.contains("const MODEL_FILES = \"model\";"), "its own starter, with no desktop application");
		assertTrue(Files.exists(app.resolve("model/library.vernacular")));
		assertFalse(build.contains("vellum-worker"), "no Vellum unless asked");

		String main = read(app.resolve("src/main.ts"));
		assertTrue(main.contains("  { ecore: \"library.ecore\", vernacular: \"library.vernacular\" },\n"), main);
		assertTrue(main.contains("export const ROOT = { nsURI: \"" + model.ePackage.getNsURI() + "\", name: \"Library\" };"),
				main);
		assertTrue(main.contains("export const DOCUMENT = \"opfs:/Library.library\";"), main);
		assertTrue(main.contains("    validator: Validator.fromAnnotations(packages),\n"), main);
		assertFalse(main.contains("Vellum"), main);

		String manifest = read(app.resolve("package.json"));
		assertTrue(manifest.contains("\"name\": \"web.run.web\""), manifest);
		assertTrue(manifest.contains("\"@humanfactor/vernacular-web\": \"^0.1.0\""), manifest);
		assertFalse(manifest.contains("@emf-vellum"), manifest);
		assertTrue(read(app.resolve("index.html")).contains("<script type=\"module\" src=\"library.js\"></script>"));
		assertTrue(read(app.resolve("src/behavior.ts")).contains("export function createBehavior("));
		assertTrue(Files.exists(app.resolve(".gitignore")));
		assertTrue(Files.exists(app.resolve("README.md")));
	}

	@Test
	void sharesTheDesktopApplicationsModelFile() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("web.shared");
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.OK,
				BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor()).getSeverity());
		Path app = location("web.shared.web");
		assertTrue(read(app.resolve("build.mjs")).contains("const MODEL_FILES = \"../web.shared.app/model\";"));
		assertFalse(Files.exists(app.resolve("model")), "no copy of its own");
	}

	@Test
	void keepsItsOwnModelFileOnceItHasOne() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("web.own");
		BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		ApplicationGenerator.generate(model.genModel, new BasicMonitor());
		BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertTrue(read(location("web.own.web").resolve("build.mjs")).contains("const MODEL_FILES = \"model\";"),
				"the file the browser application was already reading");
	}

	@Test
	void writesTheApplicationsOwnFilesOnlyOnce() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("web.once");
		BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		Path app = location("web.once.web");
		Files.writeString(app.resolve("src/behavior.ts"), "// mine\n", StandardCharsets.UTF_8);
		Files.writeString(app.resolve("src/main.ts"), "// changed\n", StandardCharsets.UTF_8);
		root.getProject("web.once.web").refreshLocal(IProject.DEPTH_INFINITE, null);
		BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals("// mine\n", read(app.resolve("src/behavior.ts")));
		assertTrue(read(app.resolve("src/main.ts")).contains("export async function start()"), "written again");
	}

	@Test
	void addsVellumAndCheckoutsWhenAsked() throws Exception {
		LibrarianGenModel model = new LibrarianGenModel("web.vellum")
				.configure(Map.of("webVellum", "true", "webCheckouts", "/work/"));
		assertEquals(Diagnostic.OK,
				BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor()).getSeverity());
		Path app = location("web.vellum.web");
		String manifest = read(app.resolve("package.json"));
		assertTrue(manifest.contains("\"@humanfactor/vernacular-web\": \"file:/work/vernacular/web\""), manifest);
		assertTrue(manifest.contains("\"@humanfactor/bindery-web-vellum\": \"file:/work/bindery/web-vellum\""), manifest);
		assertTrue(manifest.contains("\"@emf-vellum/engine\": \"^1.13.0\""), manifest);
		assertTrue(read(app.resolve("tsconfig.json")).contains("\"preserveSymlinks\": true"));
		assertTrue(read(app.resolve("build.mjs")).contains("vellum-worker.js"));
		String main = read(app.resolve("src/main.ts"));
		assertTrue(main.contains("const { VellumServers } = await import(\"@humanfactor/vernacular-web/vellum\");"), main);
		assertTrue(main.contains("preferences.useLocalStorage({ key: \"web.vellum.web\" });"), main);
	}

	@Test
	void reportsMistakesInTheSettings() {
		LibrarianGenModel model = new LibrarianGenModel("web.mistakes").configure(Map.of("webVellum", "yes"));
		Diagnostic diagnostic = BrowserApplicationGenerator.generate(model.genModel, new BasicMonitor());
		assertEquals(Diagnostic.WARNING, diagnostic.getSeverity());
		assertTrue(messages(diagnostic).contains("The application setting webVellum is 'yes'; it must be one of true, false."),
				messages(diagnostic));

		LibrarianGenModel unknown = new LibrarianGenModel("web.unknown").configure(Map.of("rootClass", "Shelf"));
		assertEquals(Diagnostic.ERROR,
				BrowserApplicationGenerator.generate(unknown.genModel, new BasicMonitor()).getSeverity());
		assertFalse(root.getProject("web.unknown.web").exists(), "nothing generated");
	}

	private Path location(String project) {
		IProject p = root.getProject(project);
		assertTrue(p.exists(), project + " was not created");
		return p.getLocation().toFile().toPath();
	}

	private static String read(Path path) throws java.io.IOException {
		return Files.readString(path, StandardCharsets.UTF_8);
	}

	private static String messages(Diagnostic diagnostic) {
		StringBuilder text = new StringBuilder(String.valueOf(diagnostic.getMessage())).append('\n');
		for (Diagnostic child : diagnostic.getChildren()) {
			text.append(messages(child));
		}
		return text.toString();
	}
}
