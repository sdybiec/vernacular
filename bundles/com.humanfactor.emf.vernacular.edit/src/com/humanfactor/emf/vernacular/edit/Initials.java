/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.text.Collator;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The first letters of labels, as the user's language files them. */
final class Initials implements Comparator<String> {

	private final Collator collator = Collator.getInstance();
	private final Map<Integer, String> known = new ConcurrentHashMap<>();

	Initials() {
		collator.setStrength(Collator.PRIMARY);
	}

	@Override
	public int compare(String a, String b) {
		int order = collator.compare(a, b);
		return order != 0 ? order : a.compareTo(b);
	}

	String of(String text) {
		String trimmed = text == null ? "" : text.strip();
		return trimmed.isEmpty() ? PartitionClassifier.OTHER : known.computeIfAbsent(trimmed.codePointAt(0), this::letter);
	}

	private String letter(int first) {
		if (!Character.isLetter(first)) {
			return PartitionClassifier.OTHER;
		}
		String letter = Character.toString(Character.toUpperCase(first));
		String plain = Character.toString(Normalizer.normalize(letter, Normalizer.Form.NFD).codePointAt(0));
		return collator.compare(letter, plain) == 0 ? plain : letter;
	}
}
