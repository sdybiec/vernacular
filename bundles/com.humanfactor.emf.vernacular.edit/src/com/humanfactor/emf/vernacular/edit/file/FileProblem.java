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

import java.util.Objects;

import org.eclipse.emf.common.util.URI;

/**
 * A mistake in a Vernacular model file, or a warning about one.
 *
 * @param file     the file, or {@code null} for one made in code
 * @param severity whether the file can still be used
 * @param message  what is wrong, naming the class or feature concerned
 */
public record FileProblem(URI file, Severity severity, String message) {

	/** How serious a problem is. */
	public enum Severity {
		/** The file can be used, but should be looked at. */
		WARNING,
		/** The file cannot be used until this is fixed. */
		ERROR
	}

	public FileProblem {
		Objects.requireNonNull(severity);
		Objects.requireNonNull(message);
	}

	/** Whether this problem stops the file from being used. */
	public boolean isError() {
		return severity == Severity.ERROR;
	}

	@Override
	public String toString() {
		String where = file == null ? "" : (file.lastSegment() != null ? file.lastSegment() : file.toString()) + ": ";
		return where + (isError() ? "" : "warning: ") + message;
	}
}
