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
import java.util.Objects;

/**
 * A typed setting the user can change on the application's preference page,
 * and that conditions and label templates can read as {@code $name}.
 *
 * @param name         the name conditions and templates use, such as
 *                     {@code showLost}: a Java identifier
 * @param type         what kind of value it holds
 * @param defaultValue its value until the user changes it, as text, such as
 *                     {@code true}, {@code 14} or {@code USD}
 * @param label        what the preference page calls it
 * @param category     the preference page it is on, or {@code null} for the
 *                     application's main page
 * @param choices      the values a {@link PreferenceType#CHOICE} offers
 */
public record Preference(String name, PreferenceType type, String defaultValue, String label, String category,
		List<String> choices) {

	public Preference {
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(type, "type");
		if (!isName(name)) {
			throw new IllegalArgumentException("Preference name '" + name + "' must be a Java identifier");
		}
		choices = choices == null ? List.of() : List.copyOf(choices);
		if (type == PreferenceType.CHOICE && choices.isEmpty()) {
			throw new IllegalArgumentException("Preference '" + name + "' is a choice, so it needs choices");
		}
		if (defaultValue == null) {
			defaultValue = switch (type) {
			case BOOLEAN -> "false";
			case INTEGER -> "0";
			case STRING -> "";
			case CHOICE -> choices.get(0);
			};
		}
		type.parse(name, defaultValue, choices);
		if (label == null || label.isBlank()) {
			label = com.humanfactor.emf.vernacular.edit.Presentation.humanize(name);
		}
	}

	/** A preference with its default, a label made from its name and no category. */
	public static Preference of(String name, PreferenceType type, String defaultValue) {
		return new Preference(name, type, defaultValue, null, null, null);
	}

	/** A choice among values, the first by default. */
	public static Preference choice(String name, List<String> choices) {
		return new Preference(name, PreferenceType.CHOICE, null, null, null, choices);
	}

	public Preference withLabel(String newLabel) {
		return new Preference(name, type, defaultValue, newLabel, category, choices);
	}

	public Preference inCategory(String newCategory) {
		return new Preference(name, type, defaultValue, label, newCategory, choices);
	}

	/** The default value, typed. */
	public Object getDefault() {
		return type.parse(name, defaultValue, choices);
	}

	/** Whether a name can name a preference: a Java identifier. */
	public static boolean isName(String name) {
		if (name == null || name.isEmpty() || !Character.isJavaIdentifierStart(name.charAt(0))) {
			return false;
		}
		return name.chars().allMatch(Character::isJavaIdentifierPart);
	}
}
