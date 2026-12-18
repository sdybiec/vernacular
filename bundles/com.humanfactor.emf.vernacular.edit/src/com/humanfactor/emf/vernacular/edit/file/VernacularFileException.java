/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.file;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Thrown when Vernacular model files cannot be used, listing every mistake
 * found in them at once.
 */
public class VernacularFileException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final transient List<FileProblem> problems;

	public VernacularFileException(List<FileProblem> problems) {
		super(message(problems));
		this.problems = List.copyOf(problems);
	}

	/** Every problem found, errors and warnings, in the order found. */
	public List<FileProblem> getProblems() {
		return problems;
	}

	private static String message(List<FileProblem> problems) {
		long errors = problems.stream().filter(FileProblem::isError).count();
		return (errors == 1 ? "1 mistake" : errors + " mistakes") + " in Vernacular model files:"
				+ problems.stream().map(p -> "\n  " + p).collect(Collectors.joining());
	}
}
