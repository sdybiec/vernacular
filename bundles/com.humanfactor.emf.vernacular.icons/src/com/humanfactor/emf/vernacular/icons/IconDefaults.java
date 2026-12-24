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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.IconShape;
import com.humanfactor.emf.vernacular.model.Palette;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.ShapeDesign;
import com.humanfactor.emf.vernacular.model.VernacularFactory;

/** The designs that classes, groups and partitions get until somebody designs them. */
final class IconDefaults {

	/** ColorBrewer's Dark2, whose colors are easy to tell apart. */
	private static final String[][] DARK2 = { { "teal", "#1b9e77" }, { "orange", "#d95f02" }, { "purple", "#7570b3" },
			{ "pink", "#e7298a" }, { "green", "#66a61e" }, { "yellow", "#e6ab02" }, { "brown", "#a6761d" },
			{ "gray", "#666666" } };

	/** How the shades of related classes differ, in turn. */
	private static final double[] TINTS = { 0, 0.35, -0.3, 0.55, -0.5, 0.2, -0.15 };

	private IconDefaults() {
	}

	static Palette palette() {
		Palette palette = VernacularFactory.eINSTANCE.createPalette();
		for (String[] each : DARK2) {
			PaletteColor color = VernacularFactory.eINSTANCE.createPaletteColor();
			color.setName(each[0]);
			color.setValue(each[1]);
			palette.getColors().add(color);
		}
		return palette;
	}

	/** Makes a design, or makes a generated one again, as it is for these letters and this color. */
	static IconDesign design(String letters, Shade shade) {
		IconDesign design = VernacularFactory.eINSTANCE.createIconDesign();
		design.setGenerated(true);
		ShapeDesign shape = VernacularFactory.eINSTANCE.createShapeDesign();
		shape.setFill(shade.color());
		shape.setTint(shade.tint());
		design.setShape(shape);
		design.setFigure(letters(letters));
		return design;
	}

	record Shade(String color, double tint) {
	}

	/** Letters as a design's figure. */
	static FigureDesign letters(String letters) {
		FigureDesign figure = VernacularFactory.eINSTANCE.createFigureDesign();
		figure.setText(letters);
		return figure;
	}

	/** A design for a reference's group node: a figure on a square, in its class's color. */
	static IconDesign group(FigureDesign figure, IconDesign ofClass, Shade shade) {
		ShapeDesign shapeOfClass = ofClass == null ? null : ofClass.getShape();
		boolean colored = shapeOfClass != null && shapeOfClass.getFill() != null;
		IconDesign design = design(null, colored ? new Shade(shapeOfClass.getFill(), shapeOfClass.getTint()) : shade);
		design.setFigure(EcoreUtil.copy(figure));
		design.getShape().setKind(shapeOfClass != null && shapeOfClass.getKind() == IconShape.SQUARE ? IconShape.CIRCLE
				: IconShape.SQUARE);
		return design;
	}

	/** A design for the partitions of what a group node holds: the group's, lighter, or darker if it is light. */
	static IconDesign partition(IconDesign group) {
		IconDesign design = EcoreUtil.copy(group);
		double tint = design.getShape().getTint();
		design.getShape().setTint(tint > 0.4 ? tint - 0.5 : tint + 0.5);
		design.getFigure().setColor(null);
		return design;
	}

	/** What tells one figure from another. */
	static String key(FigureDesign figure) {
		return figure.getFigure() != null ? figure.getFigure() : figure.getText();
	}

	/**
	 * A color for each class: one of the palette's for each family of related
	 * classes, in shades that differ within the family.
	 */
	static Map<EClass, Shade> shades(List<EClass> classes, List<String> colors) {
		Map<EClass, List<EClass>> families = new LinkedHashMap<>();
		for (EClass each : classes) {
			families.computeIfAbsent(family(each, classes), key -> new ArrayList<>()).add(each);
		}
		Map<EClass, Shade> shades = new HashMap<>();
		int family = 0;
		for (List<EClass> members : families.values()) {
			// Once every color is taken, a color's next family starts at its next shade.
			int round = family / colors.size();
			for (int i = 0; i < members.size(); i++) {
				shades.put(members.get(i), new Shade(colors.get(family % colors.size()), TINTS[(round + i) % TINTS.length]));
			}
			family++;
		}
		return shades;
	}

	/**
	 * What makes a class related to others: its furthest ancestor that not most
	 * classes have, so a base class of everything doesn't make everything one
	 * color.
	 */
	private static EClass family(EClass eClass, List<EClass> classes) {
		EClass family = eClass;
		Set<EClass> seen = new HashSet<>();
		for (EClass next = eClass; next != null && seen.add(next);) {
			EClass ancestor = next;
			long descendants = classes.stream().filter(ancestor::isSuperTypeOf).count();
			if (classes.size() > 3 && descendants * 2 > classes.size()) {
				break;
			}
			family = ancestor;
			next = ancestor.getESuperTypes().stream().filter(parent -> !parent.eIsProxy()).findFirst().orElse(null);
		}
		return family;
	}

	/**
	 * Letters for a class that none taken has: the first of its name, or else the
	 * first and one more, the second before the capitals after it and the others.
	 */
	static String letters(String name, Set<String> taken) {
		List<String> choices = choices(name);
		return choices.stream().filter(each -> !taken.contains(each)).findFirst()
				.orElse(choices.get(Math.min(1, choices.size() - 1)));
	}

	/** Whether letters are ones that a class of this name could have been given. */
	static boolean fits(String letters, String name) {
		return choices(name).contains(letters);
	}

	private static List<String> choices(String name) {
		// Only these can be drawn. A name with none of them, in another alphabet, gets an X.
		String usable = name.replaceAll("[^A-Za-z0-9]", "");
		if (usable.isEmpty()) {
			return List.of("X");
		}
		String first = usable.substring(0, 1).toUpperCase(Locale.ROOT), rest = usable.substring(1);
		Set<String> choices = new LinkedHashSet<>();
		choices.add(first);
		if (!rest.isEmpty()) {
			choices.add(first + rest.charAt(0));
		}
		rest.chars().filter(Character::isUpperCase).forEach(each -> choices.add(first + (char) each));
		rest.chars().forEach(each -> choices.add(first + (char) each));
		return List.copyOf(choices);
	}
}
