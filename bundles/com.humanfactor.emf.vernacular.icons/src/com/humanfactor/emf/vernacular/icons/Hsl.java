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

/**
 * A color by its hue, saturation and lightness, which a person can change one at
 * a time.
 *
 * @param hue        in degrees, from 0, red, up to 360
 * @param saturation from 0, gray, to 1
 * @param lightness  from 0, black, to 1, white
 */
public record Hsl(double hue, double saturation, double lightness) {

	/** @param color {@code #rrggbb} */
	public static Hsl of(String color) {
		int rgb = Colors.parse(color);
		double red = (rgb >> 16 & 0xff) / 255.0, green = (rgb >> 8 & 0xff) / 255.0, blue = (rgb & 0xff) / 255.0;
		double most = Math.max(red, Math.max(green, blue)), least = Math.min(red, Math.min(green, blue));
		double range = most - least, lightness = (most + least) / 2;
		if (range == 0) {
			return new Hsl(0, 0, lightness);
		}
		double hue = most == red ? (green - blue) / range + (green < blue ? 6 : 0)
				: most == green ? (blue - red) / range + 2 : (red - green) / range + 4;
		return new Hsl(hue * 60, range / (1 - Math.abs(2 * lightness - 1)), lightness);
	}

	/** The color as {@code #rrggbb}. */
	public String toColor() {
		return Colors.format(channel(0) << 16 | channel(8) << 8 | channel(4));
	}

	private int channel(double turn) {
		double at = (turn + (hue % 360 + 360) % 360 / 30) % 12;
		double part = saturation * Math.min(lightness, 1 - lightness);
		return (int) Math.round(255 * (lightness - part * Math.max(-1, Math.min(1, Math.min(at - 3, 9 - at)))));
	}
}
