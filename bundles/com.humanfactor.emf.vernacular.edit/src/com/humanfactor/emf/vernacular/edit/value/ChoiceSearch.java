/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.value;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Finds a choice among many by what the user types, for values with too many
 * choices for a drop-down. A choice is found if its label has every word typed,
 * in any order and ignoring case and accents. Those that start with the text
 * come first, then those where each word typed starts a word, then the others,
 * each in alphabetical order.
 */
public final class ChoiceSearch {

	/** With more choices than this, a value is searched for rather than picked from a drop-down. */
	public static final int LONG = 200;

	private static final Pattern MARKS = Pattern.compile("\\p{M}+");
	private static final Pattern SPACES = Pattern.compile("\\s+");

	/** What was found: the first choices, and how many there are in all. */
	public record Found(List<Choice> first, int total) {
	}

	/** A choice, and the label it is shown with. */
	public record Choice(Object value, String label) {
	}

	private record Entry(Choice choice, String plain) {
	}

	private final List<Entry> entries;

	/**
	 * @param choices the values to choose from; {@code null}, for none, isn't
	 *                found, since emptying the field picks it
	 * @param labels  how a choice is shown
	 */
	public ChoiceSearch(Collection<?> choices, Function<Object, String> labels) {
		entries = new ArrayList<>(choices.size());
		for (Object value : choices) {
			if (value != null) {
				String label = labels.apply(value);
				entries.add(new Entry(new Choice(value, label == null ? "" : label), plain(label)));
			}
		}
		Collator collator = Collator.getInstance();
		collator.setStrength(Collator.SECONDARY);
		record Keyed(Entry entry, java.text.CollationKey key) {
		}
		List<Entry> sorted = entries.stream().map(entry -> new Keyed(entry, collator.getCollationKey(entry.choice().label())))
				.sorted(Comparator.comparing(Keyed::key)).map(Keyed::entry).toList();
		entries.clear();
		entries.addAll(sorted);
	}

	/** Whether there are too many choices for a drop-down. */
	public static boolean isLong(Collection<?> choices) {
		return choices.size() > LONG;
	}

	/**
	 * Finds the choices for typed text; all of them for empty text.
	 *
	 * @param limit how many to return at most
	 */
	public Found find(String text, int limit) {
		String typed = plain(text);
		String[] words = typed.isEmpty() ? new String[0] : SPACES.split(typed);
		List<List<Choice>> ranked = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		int total = 0;
		for (Entry entry : entries) {
			int rank = rank(entry.plain(), typed, words);
			if (rank >= 0) {
				total++;
				if (ranked.get(rank).size() < limit) {
					ranked.get(rank).add(entry.choice());
				}
			}
		}
		return new Found(ranked.stream().flatMap(List::stream).limit(limit).toList(), total);
	}

	/**
	 * The only choice whose label is the text, ignoring case and accents, or
	 * {@code null} if there is none or several.
	 */
	public Choice exactly(String text) {
		String typed = plain(text);
		Choice only = null;
		for (Entry entry : entries) {
			if (entry.plain().equals(typed)) {
				if (only != null) {
					return null;
				}
				only = entry.choice();
			}
		}
		return only;
	}

	private static int rank(String label, String typed, String[] words) {
		boolean startsWords = true;
		for (String word : words) {
			if (!label.contains(word)) {
				return -1;
			}
			startsWords &= startsWord(label, word);
		}
		return label.startsWith(typed) ? 0 : startsWords ? 1 : 2;
	}

	private static boolean startsWord(String label, String word) {
		for (int at = label.indexOf(word); at >= 0; at = label.indexOf(word, at + 1)) {
			if (at == 0 || !Character.isLetterOrDigit(label.charAt(at - 1))) {
				return true;
			}
		}
		return false;
	}

	private static String plain(String text) {
		return text == null ? ""
				: MARKS.matcher(Normalizer.normalize(text.strip(), Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
	}
}
