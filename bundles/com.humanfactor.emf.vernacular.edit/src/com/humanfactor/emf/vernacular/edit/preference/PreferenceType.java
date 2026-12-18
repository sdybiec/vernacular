/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.preference;

import java.util.List;

/** What kind of value a {@link Preference} holds. */
public enum PreferenceType {

	/** True or false, shown as a check box. */
	BOOLEAN,

	/** Any text. */
	STRING,

	/** A whole number. */
	INTEGER,

	/** One of a fixed list of values, shown as a drop-down. */
	CHOICE;

	/**
	 * Reads a value of this type from text.
	 *
	 * @throws IllegalArgumentException naming the preference, if the text is
	 *                                  not a value of this type
	 */
	public Object parse(String name, String text, List<String> choices) {
		String value = text == null ? "" : text.strip();
		switch (this) {
		case BOOLEAN:
			if (!value.equals("true") && !value.equals("false")) {
				throw new IllegalArgumentException("Preference '" + name + "' is true or false, not '" + text + "'");
			}
			return Boolean.valueOf(value);
		case INTEGER:
			try {
				return Integer.valueOf(value);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Preference '" + name + "' is a whole number, not '" + text + "'");
			}
		case CHOICE:
			if (!choices.contains(value)) {
				throw new IllegalArgumentException("Preference '" + name + "' is one of " + String.join(", ", choices)
						+ ", not '" + text + "'");
			}
			return value;
		default:
			return text == null ? "" : text;
		}
	}
}
