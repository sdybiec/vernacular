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

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Finds the code generator bundle's source directory in the repository. */
final class CodegenBundle {

	private CodegenBundle() {
	}

	static Path directory() {
		return find("bundles/com.humanfactor.emf.vernacular.validation.codegen", "templates");
	}

	static Path testsDirectory() {
		return find("tests/com.humanfactor.emf.vernacular.validation.codegen.tests", "snapshots");
	}

	private static Path find(String relative, String marker) {
		String root = System.getProperty("vernacular.root");
		Path start = root != null ? Paths.get(root) : Paths.get("").toAbsolutePath();
		for (Path dir = start; dir != null; dir = dir.getParent()) {
			Path candidate = dir.resolve(relative);
			if (Files.isDirectory(candidate.resolve(marker))) {
				return candidate;
			}
		}
		throw new IllegalStateException("Cannot find " + relative + " from " + start);
	}
}
