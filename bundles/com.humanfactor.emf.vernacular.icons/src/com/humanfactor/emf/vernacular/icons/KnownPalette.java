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

import java.util.ArrayList;
import java.util.List;

/** Palettes made with care by others: ColorBrewer 2.0's for categories, by Cynthia Brewer. */
public enum KnownPalette {

	/** Eight strong colors, the default. */
	DARK2("Dark2", "teal #1b9e77 orange #d95f02 purple #7570b3 pink #e7298a green #66a61e yellow #e6ab02 brown #a6761d gray #666666"),

	/** Nine bright colors. */
	SET1("Set1", "red #e41a1c blue #377eb8 green #4daf4a purple #984ea3 orange #ff7f00 yellow #ffff33 brown #a65628 pink #f781bf gray #999999"),

	/** Eight soft colors. */
	SET2("Set2", "turquoise #66c2a5 orange #fc8d62 blue #8da0cb pink #e78ac3 green #a6d854 yellow #ffd92f tan #e5c494 gray #b3b3b3"),

	/** Twelve colors, a light and a dark one of each. */
	PAIRED("Paired", "lightblue #a6cee3 blue #1f78b4 lightgreen #b2df8a green #33a02c salmon #fb9a99 red #e31a1c"
			+ " lightorange #fdbf6f orange #ff7f00 lavender #cab2d6 purple #6a3d9a yellow #ffff99 brown #b15928");

	/** A color of a palette, as {@code #rrggbb}. */
	public record NamedColor(String name, String value) {
	}

	private final String label;
	private final List<NamedColor> colors;

	KnownPalette(String label, String colors) {
		this.label = label;
		String[] words = colors.split(" ");
		List<NamedColor> named = new ArrayList<>();
		for (int i = 0; i < words.length; i += 2) {
			named.add(new NamedColor(words[i], words[i + 1]));
		}
		this.colors = List.copyOf(named);
	}

	/** What its author calls it. */
	public String getLabel() {
		return label;
	}

	public List<NamedColor> getColors() {
		return colors;
	}
}
