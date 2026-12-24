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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.humanfactor.emf.vernacular.model.BadgeDesign;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.ShapeDesign;

/** What the colors that designs name are, and what is wrong with a design. */
final class IconColors {

	private final Map<String, Integer> named = new LinkedHashMap<>();

	private final List<IconProblem> problems = new ArrayList<>();

	/** @param palettes those of an application's files; the first color of a name is the one used */
	IconColors(List<Palette> palettes) {
		for (Palette palette : palettes) {
			for (PaletteColor color : palette.getColors()) {
				if (blank(color.getName())) {
					problems.add(new IconProblem(color, "A color of the palette has no name"));
				} else if (!Colors.isColor(color.getValue())) {
					problems.add(new IconProblem(color,
							"The palette's " + color.getName() + " is " + color.getValue() + ", not a color such as #1b9e77"));
				} else if (named.putIfAbsent(color.getName(), Colors.parse(color.getValue())) != null) {
					problems.add(new IconProblem(color, "The palette has two colors named " + color.getName()));
				}
			}
		}
	}

	/** What is wrong with the palettes. */
	List<IconProblem> paletteProblems() {
		return problems;
	}

	List<String> names() {
		return List.copyOf(named.keySet());
	}

	/** @param color one that {@link #problems} finds nothing wrong with */
	int get(String color) {
		Integer value = named.get(color);
		return value != null ? value : Colors.parse(color);
	}

	/** What keeps a design from being drawn. */
	List<String> problems(IconDesign design) {
		List<String> found = new ArrayList<>();
		ShapeDesign shape = design.getShape();
		FigureDesign figure = design.getFigure();
		if (design.getLibrary() != null) {
			if (shape != null || figure != null || !design.getBadges().isEmpty()) {
				found.add("is an icon from a library, but has a shape, a figure or badges too");
			}
			return found;
		}
		if (shape == null && figure == null) {
			found.add("has neither a shape nor a figure");
		}
		if (design.getMargin() < 0 || design.getMargin() >= 50) {
			found.add("has a margin of " + design.getMargin() + ", not from 0 to less than 50");
		}
		if (shape != null) {
			color(shape.getFill(), "shape", true, found);
			color(shape.getStroke(), "outline", false, found);
			range(shape.getTint(), -1, 1, "tint", found);
			range(shape.getGradient(), 0, 1, "gradient", found);
			range(shape.getStrokeWidth(), 0, 100, "outline's width", found);
			range(shape.getCornerRadius(), 0, 50, "corner radius", found);
		}
		if (figure != null) {
			color(figure.getColor(), "figure", false, found);
			if (!(figure.getScale() > 0)) {
				found.add("has a figure's scale of " + figure.getScale() + ", which has to be more than 0");
			}
			if (figure.getFigure() != null) {
				picture(figure.getFigure(), found);
				if (figure.getText() != null) {
					found.add("has both letters and a figure");
				}
			} else if (figure.getText() == null || !figure.getText().matches("[A-Za-z0-9]{1,2}")) {
				found.add(blank(figure.getText()) ? "has a figure with no letters and no picture"
						: "says \"" + figure.getText() + "\", not one or two letters (A to Z) or digits");
			}
		}
		for (BadgeDesign badge : design.getBadges()) {
			picture(badge.getFigure(), found);
			color(badge.getColor(), "badge", true, found);
		}
		return found;
	}

	private void color(String color, String what, boolean required, List<String> found) {
		if (color == null) {
			if (required) {
				found.add("has a " + what + " with no color");
			}
		} else if (!named.containsKey(color) && !Colors.isColor(color)) {
			found.add("colors its " + what + " " + color + ", which is neither in the palette nor a color such as #1b9e77");
		}
	}

	private static void picture(String figure, List<String> found) {
		if (FigureSet.picture(figure) == null) {
			found.add(figure == null ? "has a badge with no figure"
					: "has the figure " + figure + ", which doesn't exist; figures are named such as fontawesome/book");
		}
	}

	private static void range(double value, double least, double most, String what, List<String> found) {
		if (!(value >= least && value <= most)) {
			found.add("has a " + what + " of " + value + ", not from " + (int) least + " to " + (int) most);
		}
	}

	private static boolean blank(String text) {
		return text == null || text.isBlank();
	}
}
