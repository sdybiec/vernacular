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
import java.util.Locale;

import com.humanfactor.emf.vernacular.model.PaletteColor;

/**
 * Something to know about a palette's color. None of it keeps an icon from being
 * drawn, and few palettes are without any: an icon has letters or a picture too.
 *
 * @param colors  the color it is about, or two
 * @param message such as {@code orange and brown look alike with protanopia (ΔE 2)}
 */
public record PaletteAdvice(List<PaletteColor> colors, String message) {

	/** The least difference between two colors that are easy to tell apart. */
	static final double DISTINCT = 20;

	/** The least for somebody who sees fewer colors, to whom all are more alike. */
	private static final double DISTINCT_TO_SOME = 10;

	/** The least contrast of WCAG 2 for graphics. */
	private static final double CONTRAST = 3;

	/** The backgrounds of trees and tables in the light and dark themes. */
	private static final int LIGHT = 0xffffff, DARK = 0x2f2f2f;

	/** What there is to know about some colors. One whose value isn't a color is left out. */
	public static List<PaletteAdvice> of(List<PaletteColor> palette) {
		List<PaletteColor> colors = palette.stream().filter(each -> Colors.isColor(each.getValue())).toList();
		List<PaletteAdvice> found = new ArrayList<>();
		for (int i = 0; i < colors.size(); i++) {
			for (int j = i + 1; j < colors.size(); j++) {
				String alike = alike(value(colors.get(i)), value(colors.get(j)));
				if (alike != null) {
					found.add(new PaletteAdvice(List.of(colors.get(i), colors.get(j)),
							colors.get(i).getName() + " and " + colors.get(j).getName() + " " + alike));
				}
			}
		}
		for (PaletteColor color : colors) {
			faint(color, LIGHT, "light", found);
			faint(color, DARK, "dark", found);
		}
		return found;
	}

	private static String alike(int color, int other) {
		double difference = Colors.difference(color, other);
		if (difference < DISTINCT) {
			return "are hard to tell apart (ΔE " + (int) difference + ")";
		}
		List<String> visions = new ArrayList<>();
		for (Vision vision : Vision.values()) {
			double seen = Colors.difference(vision.see(color), vision.see(other));
			if (vision.isColorBlindness() && seen < DISTINCT_TO_SOME) {
				visions.add(vision.getLabel() + " (ΔE " + (int) seen + ")");
			}
		}
		return visions.isEmpty() ? null : "look alike with " + String.join(" and ", visions);
	}

	private static void faint(PaletteColor color, int background, String name, List<PaletteAdvice> found) {
		double contrast = Colors.contrast(value(color), background);
		if (contrast < CONTRAST) {
			// Rounded down here and above, so that none looks as if it were enough.
			found.add(new PaletteAdvice(List.of(color), color.getName() + " is faint on a " + name + " background ("
					+ String.format(Locale.ROOT, "%.1f", Math.floor(contrast * 10) / 10) + ":1)"));
		}
	}

	private static int value(PaletteColor color) {
		return Colors.parse(color.getValue());
	}
}
