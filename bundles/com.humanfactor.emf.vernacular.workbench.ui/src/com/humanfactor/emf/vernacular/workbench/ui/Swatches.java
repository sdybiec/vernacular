/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import org.eclipse.swt.graphics.RGB;

/** Colors as the model file has them, for showing them. */
final class Swatches {

	private Swatches() {
	}

	/** The color of {@code #rrggbb}, or {@code null} for anything else. */
	static RGB rgb(String value) {
		if (value == null || !value.matches("#[0-9a-fA-F]{6}")) {
			return null;
		}
		int color = Integer.parseInt(value.substring(1), 16);
		return new RGB(color >> 16, color >> 8 & 0xff, color & 0xff);
	}

	/** Black or white, whichever text is easier to read in on a color. */
	static RGB over(RGB color) {
		return 299 * color.red + 587 * color.green + 114 * color.blue > 140_000 ? new RGB(0, 0, 0) : new RGB(255, 255, 255);
	}
}
