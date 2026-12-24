/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Names for colors, for a palette whose colors nobody has named. */
public final class ColorNames {

	private static final Map<String, String> NAMES = Map.ofEntries(Map.entry("red", "#d62728"),
			Map.entry("orange", "#e8760a"), Map.entry("yellow", "#e6c619"), Map.entry("lime", "#a0d22d"),
			Map.entry("green", "#3a9b35"), Map.entry("teal", "#1b9e77"), Map.entry("turquoise", "#40c4b8"),
			Map.entry("sky", "#6cb8e6"), Map.entry("blue", "#2f6fd0"), Map.entry("navy", "#203a80"),
			Map.entry("indigo", "#5046b0"), Map.entry("purple", "#8045b5"), Map.entry("lavender", "#b5a0dc"),
			Map.entry("magenta", "#c030b8"), Map.entry("pink", "#ee82b4"), Map.entry("maroon", "#8c2038"),
			Map.entry("salmon", "#f09078"), Map.entry("brown", "#965a28"), Map.entry("tan", "#d2b48c"),
			Map.entry("olive", "#80802a"), Map.entry("forest", "#205c30"), Map.entry("slate", "#5c7488"),
			Map.entry("gray", "#808080"), Map.entry("silver", "#c4c4c4"), Map.entry("black", "#101010"),
			Map.entry("white", "#ffffff"));

	/** The most that a color can differ from the one a name is for, when a better name is taken. */
	private static final double NEAR = 40;

	private ColorNames() {
	}

	/**
	 * A name for a color: that of the most similar color with a name that isn't
	 * taken, or else a number after the best name, such as {@code blue2}.
	 *
	 * @param color {@code #rrggbb}
	 */
	public static String name(String color, Collection<String> taken) {
		int value = Colors.parse(color);
		List<Map.Entry<String, String>> nearest = NAMES.entrySet().stream()
				.sorted(Comparator.comparingDouble(each -> Colors.difference(value, Colors.parse(each.getValue()))))
				.toList();
		return nearest.stream().filter(each -> !taken.contains(each.getKey()))
				.filter(each -> Colors.difference(value, Colors.parse(each.getValue())) <= NEAR).map(Map.Entry::getKey)
				.findFirst().orElseGet(() -> unused(nearest.getFirst().getKey(), taken));
	}

	/** A name, or if it is taken, the name with the first number that makes it another. */
	public static String unused(String name, Collection<String> taken) {
		String found = name;
		for (int i = 2; taken.contains(found); i++) {
			found = name + i;
		}
		return found;
	}
}
