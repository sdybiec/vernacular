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
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Makes up palettes of colors that are easy to tell apart, around those to keep.
 *
 * @param hue        how far a hue can be from its place on an even color wheel, in degrees up to 180
 * @param saturation how much of the way to gray and to full color a color can be, from 0 to 1
 * @param lightness  how much of the way to black and to white a color can be, from 0 to 1
 */
public record PaletteGenerator(double hue, double saturation, double lightness) {

	/** Evenly spaced hues, all as strong and as light: always the same colors. */
	public static final PaletteGenerator SPECTRUM = new PaletteGenerator(0, 0, 0);
	public static final PaletteGenerator BALANCED = new PaletteGenerator(30, 0.5, 0.5);
	public static final PaletteGenerator VIBRANT = new PaletteGenerator(20, 0.9, 0.4);
	public static final PaletteGenerator SUBTLE = new PaletteGenerator(60, 0.3, 0.3);

	/** The most colors in a palette. */
	public static final int MOST = 20;

	private static final int ATTEMPTS = 100;

	/**
	 * A palette's colors, as {@code #rrggbb}. Kept colors stay where they are, and
	 * the others take their saturation and lightness from the range of those.
	 *
	 * @param now   the colors there are, of which those not kept don't matter
	 * @param kept  the indexes of those to keep
	 * @param count how many to have; kept ones after that are gone
	 */
	public List<String> generate(List<String> now, Set<Integer> kept, int count, RandomGenerator random) {
		String[] colors = new String[count];
		List<Integer> placed = new ArrayList<>();
		List<Hsl> around = new ArrayList<>();
		for (int i = 0; i < Math.min(count, now.size()); i++) {
			if (kept.contains(i)) {
				colors[i] = now.get(i);
				placed.add(Colors.parse(now.get(i)));
				around.add(Hsl.of(now.get(i)));
			}
		}
		double[] saturations = range(around.stream().mapToDouble(Hsl::saturation).toArray(), saturation);
		double[] lightnesses = range(around.stream().mapToDouble(Hsl::lightness).toArray(), lightness);
		// The wheel is turned so that the first color kept has its place on it.
		double start = 0;
		for (int i = 0; i < count; i++) {
			if (colors[i] != null) {
				start = Hsl.of(colors[i]).hue() - i * 360.0 / count;
				break;
			}
		}
		for (int i = 0; i < count; i++) {
			if (colors[i] == null) {
				colors[i] = distinct(start + i * 360.0 / count, saturations, lightnesses, placed, random);
				placed.add(Colors.parse(colors[i]));
			}
		}
		return List.of(colors);
	}

	/** The first color tried that differs enough from all others, or else the one that differs most. */
	private String distinct(double place, double[] saturations, double[] lightnesses, List<Integer> others,
			RandomGenerator random) {
		String best = null;
		double most = -1;
		for (int i = 0; i < ATTEMPTS && most < PaletteAdvice.DISTINCT; i++) {
			// A place next to a color that is kept is no use, so the search widens around the wheel.
			double wider = hue + 180.0 * i / ATTEMPTS;
			double turn = i == 0 && hue == 0 ? 0 : (2 * random.nextDouble() - 1) * wider;
			String color = new Hsl(((place + turn) % 360 + 360) % 360, within(saturations, random),
					within(lightnesses, random)).toColor();
			double nearest = others.stream().mapToDouble(each -> Colors.difference(each, Colors.parse(color))).min()
					.orElse(Double.MAX_VALUE);
			if (nearest > most) {
				most = nearest;
				best = color;
			}
		}
		return best;
	}

	/** From the least to the most of some values, or the middle without any, extended by a part of what is left on each side. */
	private static double[] range(double[] values, double part) {
		double least = 1, most = 0;
		for (double value : values) {
			least = Math.min(least, value);
			most = Math.max(most, value);
		}
		if (values.length == 0) {
			least = most = 0.5;
		}
		return new double[] { least * (1 - part), most + (1 - most) * part };
	}

	private static double within(double[] range, RandomGenerator random) {
		return range[0] + random.nextDouble() * (range[1] - range[0]);
	}
}
