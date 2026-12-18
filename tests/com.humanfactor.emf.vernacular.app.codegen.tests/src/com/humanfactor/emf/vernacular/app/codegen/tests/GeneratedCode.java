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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.eclipse.core.runtime.FileLocator;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/** Compiles generated sources against the installed bundles and loads them. */
final class GeneratedCode {

	private GeneratedCode() {
	}

	/**
	 * Compiles every Java file below the source folders into {@code output} and
	 * returns a class loader for the result, whose parent is this bundle's.
	 */
	static ClassLoader compile(Path output, Path... sourceFolders) throws IOException {
		List<String> files = new ArrayList<>();
		for (Path folder : sourceFolders) {
			try (Stream<Path> walk = Files.walk(folder)) {
				walk.filter(p -> p.toString().endsWith(".java")).forEach(p -> files.add(p.toString()));
			}
		}
		List<String> arguments = new ArrayList<>(List.of("-d", output.toString(), "-classpath", classpath(),
				"--release", "21", "-proc:none", "-nowarn", "-encoding", "UTF-8"));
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

	/** Every installed bundle, as a jar or a directory of classes. */
	private static String classpath() {
		Set<String> entries = new LinkedHashSet<>();
		for (Bundle bundle : FrameworkUtil.getBundle(GeneratedCode.class).getBundleContext().getBundles()) {
			Optional<File> location = FileLocator.getBundleFileLocation(bundle);
			if (location.isEmpty()) {
				continue;
			}
			File file = location.get();
			entries.add(file.getAbsolutePath());
			// A bundle built in this reactor may be a project directory.
			File classes = new File(file, "target/classes");
			if (classes.isDirectory()) {
				entries.add(classes.getAbsolutePath());
			}
		}
		return String.join(File.pathSeparator, entries);
	}
}
