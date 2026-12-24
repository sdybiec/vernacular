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

/** The ways that people see an icon's colors. */
public enum Vision {

	/** All colors. */
	NORMAL("all colors", null),

	/** Without the cones for red. */
	PROTANOPIA("protanopia", new double[][] { { 0.152286, 1.052583, -0.204868 }, { 0.114503, 0.786281, 0.099216 },
			{ -0.003882, -0.048116, 1.051998 } }),

	/** Without the cones for green, the most common of the three. */
	DEUTERANOPIA("deuteranopia", new double[][] { { 0.367322, 0.860646, -0.227968 },
			{ 0.280085, 0.672501, 0.047413 }, { -0.011820, 0.042940, 0.968881 } }),

	/** Without the cones for blue, which is rare. */
	TRITANOPIA("tritanopia", new double[][] { { 1.255528, -0.076749, -0.178779 },
			{ -0.078411, 0.930809, 0.147602 }, { 0.004733, 0.691367, 0.303900 } }),

	/** Without any color, as in a black and white print. */
	GRAYS("grays", null);

	private final String label;
	/** From Machado, Oliveira and Fernandes, 2009, for the strongest form of each, on amounts of light. */
	private final double[][] matrix;

	Vision(String label, double[][] matrix) {
		this.label = label;
		this.matrix = matrix;
	}

	/** Its name in a sentence, such as {@code deuteranopia}. */
	public String getLabel() {
		return label;
	}

	/** Whether this is a kind of color blindness that some people have. */
	public boolean isColorBlindness() {
		return matrix != null;
	}

	/** How a color looks, both as {@code #rrggbb}. */
	public String see(String color) {
		return Colors.format(see(Colors.parse(color)));
	}

	int see(int color) {
		if (this == GRAYS) {
			return Colors.gray(color);
		}
		if (matrix == null) {
			return color;
		}
		double[] light = Colors.light(color), seen = new double[3];
		for (int i = 0; i < 3; i++) {
			seen[i] = matrix[i][0] * light[0] + matrix[i][1] * light[1] + matrix[i][2] * light[2];
		}
		return Colors.ofLight(seen);
	}
}
