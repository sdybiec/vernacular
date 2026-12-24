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

import java.util.Locale;
import java.util.regex.Pattern;

/** Colors as 0xrrggbb, and what the renderer does with them. */
final class Colors {

	private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

	static final int WHITE = 0xffffff;

	static final int BLACK = 0x000000;

	/** The least contrast white has to have with a shape to be used on it: WCAG's for graphics. */
	private static final double ENOUGH = 3;

	private Colors() {
	}

	static boolean isColor(String text) {
		return text != null && HEX.matcher(text).matches();
	}

	/** @param text {@code #rrggbb} */
	static int parse(String text) {
		return Integer.parseInt(text.substring(1), 16);
	}

	static String format(int color) {
		return String.format(Locale.ROOT, "#%06x", color);
	}

	/** A lighter color for an amount up to 1, which is white, or a darker one down to -1, which is black. */
	static int shade(int color, double amount) {
		double part = Math.max(-1, Math.min(1, amount));
		int target = part > 0 ? 255 : 0;
		int result = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			int channel = color >> shift & 0xff;
			result |= (int) Math.round(channel + (target - channel) * Math.abs(part)) << shift;
		}
		return result;
	}

	/** The gray that is as bright as a color. */
	static int gray(int color) {
		double light = luminance(color);
		double value = light <= 0.0031308 ? 12.92 * light : 1.055 * Math.pow(light, 1 / 2.4) - 0.055;
		return (int) Math.round(value * 255) * 0x010101;
	}

	/** White, or black on a color too light for white to stand out from. */
	static int over(int color) {
		return 1.05 / (luminance(color) + 0.05) >= ENOUGH ? WHITE : BLACK;
	}

	/** The relative luminance of WCAG 2, from 0 to 1. */
	static double luminance(int color) {
		return 0.2126 * linear(color >> 16 & 0xff) + 0.7152 * linear(color >> 8 & 0xff) + 0.0722 * linear(color & 0xff);
	}

	/** How much two colors stand out from each other: WCAG 2's contrast, from 1 to 21. */
	static double contrast(int color, int other) {
		double one = luminance(color), two = luminance(other);
		return (Math.max(one, two) + 0.05) / (Math.min(one, two) + 0.05);
	}

	/** How different two colors look: ΔE of CIE 1976, where 2 is hardly noticeable. */
	static double difference(int color, int other) {
		double[] one = lab(color), two = lab(other);
		return Math.sqrt(square(one[0] - two[0]) + square(one[1] - two[1]) + square(one[2] - two[2]));
	}

	private static double square(double value) {
		return value * value;
	}

	/** A color in CIE L*a*b*, seen in daylight (D65). The first is its lightness, from 0 to 100. */
	static double[] lab(int color) {
		double[] rgb = light(color);
		double x = curve((0.4124564 * rgb[0] + 0.3575761 * rgb[1] + 0.1804375 * rgb[2]) / 0.95047);
		double y = curve(0.2126729 * rgb[0] + 0.7151522 * rgb[1] + 0.0721750 * rgb[2]);
		double z = curve((0.0193339 * rgb[0] + 0.1191920 * rgb[1] + 0.9503041 * rgb[2]) / 1.08883);
		return new double[] { 116 * y - 16, 500 * (x - y), 200 * (y - z) };
	}

	private static double curve(double value) {
		return value > 216.0 / 24389 ? Math.cbrt(value) : (24389.0 / 27 * value + 16) / 116;
	}

	/** Red, green and blue as amounts of light, from 0 to 1. */
	static double[] light(int color) {
		return new double[] { linear(color >> 16 & 0xff), linear(color >> 8 & 0xff), linear(color & 0xff) };
	}

	/** The color of amounts of light; those that no display can show become the nearest it can. */
	static int ofLight(double[] light) {
		int color = 0;
		for (double each : light) {
			double value = Math.max(0, Math.min(1, each));
			double shown = value <= 0.0031308 ? 12.92 * value : 1.055 * Math.pow(value, 1 / 2.4) - 0.055;
			color = color << 8 | (int) Math.round(shown * 255);
		}
		return color;
	}

	private static double linear(int channel) {
		double value = channel / 255.0;
		return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
	}
}
