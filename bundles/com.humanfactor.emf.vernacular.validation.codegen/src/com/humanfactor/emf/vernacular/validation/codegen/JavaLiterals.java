/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen;

/**
 * Writes Java source literals.
 */
final class JavaLiterals {

	private JavaLiterals() {
	}

	/**
	 * Returns a Java string literal for a value, quotes included.
	 */
	static String string(String value) {
		StringBuilder result = new StringBuilder(value.length() + 2).append('"');
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
			case '"' -> result.append("\\\"");
			case '\\' -> result.append("\\\\");
			case '\n' -> result.append("\\n");
			case '\r' -> result.append("\\r");
			case '\t' -> result.append("\\t");
			default -> {
				if (c < 0x20 || c > 0x7e) {
					result.append(String.format("\\u%04x", (int) c));
				} else {
					result.append(c);
				}
			}
			}
		}
		return result.append('"').toString();
	}
}
