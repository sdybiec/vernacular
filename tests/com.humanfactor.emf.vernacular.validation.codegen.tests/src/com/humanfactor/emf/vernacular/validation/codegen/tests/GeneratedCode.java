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

import java.io.File;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Platform;
import org.osgi.framework.Bundle;

/** Compiles generated sources against the running bundles and loads them. */
final class GeneratedCode {

	private static final List<String> CLASSPATH_BUNDLES = List.of("org.eclipse.emf.common",
			"org.eclipse.emf.ecore", "com.humanfactor.emf.vernacular.expression",
			"com.humanfactor.emf.vernacular.validation");

	private GeneratedCode() {
	}

	/**
	 * Compiles every Java file below the source folders into {@code output} and
	 * returns a class loader for the result.
	 */
	static ClassLoader compile(Path output, Path... sourceFolders) throws IOException {
		List<String> files = new ArrayList<>();
		for (Path folder : sourceFolders) {
			try (Stream<Path> walk = Files.walk(folder)) {
				walk.filter(p -> p.toString().endsWith(".java")).forEach(p -> files.add(p.toString()));
			}
		}
		List<String> arguments = new ArrayList<>(List.of("-d", output.toString(), "-classpath", classpath(),
				"--release", "17", "-proc:none", "-nowarn", "-encoding", "UTF-8"));
		arguments.addAll(files);
		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		ByteArrayOutputStream errors = new ByteArrayOutputStream();
		int result = compiler.run(null, errors, errors, arguments.toArray(String[]::new));
		if (result != 0) {
			throw new AssertionError("Generated code does not compile:\n" + errors);
		}
		try {
			return new URLClassLoader(new URL[] { output.toUri().toURL() }, GeneratedCode.class.getClassLoader());
		} catch (MalformedURLException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String classpath() throws IOException {
		List<String> entries = new ArrayList<>();
		for (String id : CLASSPATH_BUNDLES) {
			Bundle bundle = Platform.getBundle(id);
			if (bundle == null) {
				throw new IllegalStateException("Bundle " + id + " is not installed");
			}
			File location = FileLocator.getBundleFileLocation(bundle)
					.orElseThrow(() -> new IllegalStateException("No file for " + id));
			entries.add(location.getAbsolutePath());
			// A bundle built in this reactor may be a project directory.
			File classes = new File(location, "target/classes");
			if (classes.isDirectory()) {
				entries.add(classes.getAbsolutePath());
			}
		}
		return String.join(File.pathSeparator, entries);
	}
}
