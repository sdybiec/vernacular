/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.report;

import java.util.Arrays;

/** Stands for a time in which the display thread didn't answer. Its stack trace is what that thread was doing. */
final class Unresponsive extends Exception {

	private static final long serialVersionUID = 1L;

	Unresponsive(String message, StackTraceElement[] doing) {
		super(message, null, false, true);
		setStackTrace(fromCaller(doing));
	}

	/**
	 * Without Java's own methods at the top. Every wait for a lock begins with the same ones, and an error is told from
	 * others by its first methods.
	 */
	private static StackTraceElement[] fromCaller(StackTraceElement[] doing) {
		for (int i = 0; i < doing.length; i++) {
			String type = doing[i].getClassName();
			if (!type.startsWith("java.") && !type.startsWith("jdk.") && !type.startsWith("sun.")) {
				return Arrays.copyOfRange(doing, i, doing.length);
			}
		}
		return doing;
	}
}
