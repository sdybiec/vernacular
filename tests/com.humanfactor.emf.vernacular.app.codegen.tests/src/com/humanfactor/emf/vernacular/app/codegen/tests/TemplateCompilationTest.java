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
import java.util.stream.Stream;

import org.eclipse.emf.codegen.jet.JETCompiler;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Checks that the committed template classes match their JET templates.
 * <p>
 * Run the build with {@code -Dvernacular.updateTemplates=true} to rewrite the
 * template classes after changing a template.
 */
class TemplateCompilationTest {

	static Stream<String> templates() {
		return Stream.of("Model.javajet", "Application.javajet", "Perspective.javajet", "Navigator.javajet",
				"manifest.mfjet", "plugin.xmljet",
				"build.propertiesjet", "vernacular.jet", "Customization.javajet", "server.launchjet");
	}

	@ParameterizedTest
	@MethodSource("templates")
	void templateClassIsUpToDate(String template) throws Exception {
		Path bundle = CodegenBundle.directory();
		Path source = bundle.resolve("templates").resolve(template);
		JETCompiler compiler = new JETCompiler(source.toUri().toString(), "UTF-8");
		compiler.parse();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		compiler.generate(out);
		String expected = normalize(out.toString(StandardCharsets.UTF_8));

		Path target = bundle.resolve("src")
				.resolve(compiler.getSkeleton().getPackageName().replace('.', '/'))
				.resolve(compiler.getSkeleton().getClassName() + ".java");
		if (Boolean.getBoolean("vernacular.updateTemplates")) {
			Files.createDirectories(target.getParent());
			Files.writeString(target, expected, StandardCharsets.UTF_8);
			return;
		}
		assertTrue(Files.exists(target), () -> target + " is missing; build with -Dvernacular.updateTemplates=true");
		assertEquals(expected, normalize(read(target)),
				() -> target.getFileName() + " is out of date; build with -Dvernacular.updateTemplates=true");
	}

	private static String read(Path path) throws IOException {
		return Files.readString(path, StandardCharsets.UTF_8);
	}

	private static String normalize(String text) {
		return text.replace("\r\n", "\n");
	}
}
