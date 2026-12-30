/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.report;

import java.security.SecureRandom;
import java.time.temporal.ChronoField;
import java.time.temporal.Temporal;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * Makes up values in the place of private ones, of the same kind: the same
 * value always gets the same other one, and two values get two, unless they are too short for that. A text keeps
 * its length, its capitals and whatever isn't a letter or digit, so what goes
 * wrong with a long or an odd name still does. A date keeps its year.
 */
final class InventedValues {

	private static final String VOWELS = "aeiou";
	private static final String CONSONANTS = "bdfghklmnprstvw";
	private static final String ACCENTED = "\u00e0\u00e1\u00e2\u00e4\u00e7\u00e8\u00e9\u00ea\u00eb\u00ed\u00ef\u00f1\u00f3\u00f4\u00f6\u00fa\u00fc";
	private static final int TRIES = 100;

	private final Random random;
	private final Map<String, String> texts = new HashMap<>();
	private final Set<String> used = new HashSet<>();
	private final Map<Object, Object> others = new HashMap<>();

	InventedValues() {
		this(new SecureRandom());
	}

	InventedValues(Random random) {
		this.random = random;
	}

	/** The value in the place of another, or {@code null} if there is none of its kind. */
	Object inventFor(EDataType type, Object value) {
		if (value instanceof String text) {
			return textFor(text);
		}
		if (type instanceof EEnum || value instanceof Boolean) {
			return null; // which of a few it is can't be hidden by another
		}
		return others.computeIfAbsent(value, key -> {
			try {
				if (key instanceof Temporal date && date.isSupported(ChronoField.DAY_OF_YEAR)) {
					return date.with(ChronoField.DAY_OF_YEAR, dayOtherThan(date.get(ChronoField.DAY_OF_YEAR)));
				}
				if (key instanceof Date date) {
					Calendar calendar = Calendar.getInstance();
					calendar.setTime(date);
					calendar.set(Calendar.DAY_OF_YEAR, dayOtherThan(calendar.get(Calendar.DAY_OF_YEAR)));
					return calendar.getTime();
				}
				if (key instanceof Number) {
					return EcoreUtil.createFromString(type, textFor(EcoreUtil.convertToString(type, key)));
				}
			} catch (RuntimeException e) {
				// such as a number too big for its type
			}
			return null;
		});
	}

	/** A day of any year, but not the real one. */
	private int dayOtherThan(int day) {
		int other = 1 + random.nextInt(364);
		return other < day ? other : other + 1;
	}

	String textFor(String text) {
		if (text.isBlank()) {
			return text;
		}
		return texts.computeIfAbsent(text.strip(), key -> {
			String made = make(key);
			// A short one may have too few others.
			for (int i = 0; i < TRIES && (made.equals(key) || used.contains(made)); i++) {
				made = make(key);
			}
			// Then it shares one, rather than stay the real one.
			for (int i = 0; i < TRIES && made.equals(key); i++) {
				made = make(key);
			}
			used.add(made);
			return made;
		});
	}

	/** What was made up for a text already, or {@code null}. */
	String madeFor(String text) {
		return texts.get(text.strip());
	}

	private String make(String text) {
		int at = text.indexOf('@');
		if (at > 0 && text.indexOf(' ') < 0) {
			return scramble(text.substring(0, at)) + "@example.org"; // no one's
		}
		return scramble(text);
	}

	private String scramble(String text) {
		StringBuilder made = new StringBuilder(text.length());
		boolean vowel = random.nextBoolean();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (Character.isDigit(c)) {
				// A first digit other than 0 stays one, so that a number keeps its length.
				made.append((char) (c == '0' || i > 0 && Character.isDigit(text.charAt(i - 1)) ? '0' + random.nextInt(10)
						: '1' + random.nextInt(9)));
			} else if (Character.isLetter(c)) {
				String from = c > 127 ? ACCENTED : vowel ? VOWELS : CONSONANTS;
				char other = from.charAt(random.nextInt(from.length()));
				made.append(Character.isUpperCase(c) ? Character.toUpperCase(other) : other);
				vowel = !vowel;
			} else {
				made.append(c);
			}
		}
		return made.toString();
	}
}
