/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.decorate;

import java.util.Locale;

/** The corner of an icon where a decorator is drawn. */
public enum Corner {
	TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

	/** The name used in files and annotations, such as {@code bottomRight}. */
	public String id() {
		String[] words = name().toLowerCase(Locale.ROOT).split("_");
		return words[0] + Character.toUpperCase(words[1].charAt(0)) + words[1].substring(1);
	}

	/**
	 * Reads a corner written as {@code bottomRight}, {@code bottom-right} or
	 * {@code BOTTOM_RIGHT}.
	 *
	 * @throws IllegalArgumentException naming the corners, if it is none of them
	 */
	public static Corner parse(String text) {
		String plain = text.strip().replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
		for (Corner corner : values()) {
			if (corner.id().toLowerCase(Locale.ROOT).equals(plain)) {
				return corner;
			}
		}
		throw new IllegalArgumentException(
				"there is no corner '" + text.strip() + "'; the corners are topLeft, topRight, bottomLeft and bottomRight");
	}
}
