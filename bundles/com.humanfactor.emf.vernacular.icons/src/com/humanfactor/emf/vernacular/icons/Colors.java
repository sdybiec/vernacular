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

	private static double linear(int channel) {
		double value = channel / 255.0;
		return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
	}
}
