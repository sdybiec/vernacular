/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.diagram;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * How a node or an edge looks. Each part is optional: what a style leaves
 * {@code null} comes from the style {@linkplain #over below} it, and in the end
 * from the defaults, {@link #NODE} and {@link #EDGE}. A node uses the shape,
 * size and colors; an edge the foreground, line and arrow. A color holds in light
 * themes, and in the dark one too unless it has another value there.
 *
 * <pre>
 * Style.of().background("#fff0c0").shape(NodeShape.ROUNDED)
 * </pre>
 *
 * @param shape      a node's shape
 * @param width      a node's width in pixels, or {@code null} to fit its label
 * @param height     a node's height in pixels, or {@code null} to fit its label
 * @param foreground the color of a node's text and outline, or of an edge's
 *                   line, as {@code #rrggbb}
 * @param background a node's fill color, as {@code #rrggbb}
 * @param darkForeground the foreground in the dark theme, or {@code null} if it
 *                   has none
 * @param darkBackground the background in the dark theme, or {@code null} if it
 *                   has none
 * @param lineStyle  how an edge's line is drawn
 * @param lineWidth  an edge's line width in pixels
 * @param arrow      an edge's arrowhead
 */
public record Style(NodeShape shape, Integer width, Integer height, String foreground, String background,
		String darkForeground, String darkBackground,
		LineStyle lineStyle, Integer lineWidth, Arrow arrow) {

	private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

	/** A style that sets nothing. */
	public static final Style NONE = new Style(null, null, null, null, null, null, null, null, null, null);

	/** A node's defaults: a rectangle fitted to its label, in the viewer's colors. */
	public static final Style NODE = NONE.shape(NodeShape.RECTANGLE);

	/** An edge's defaults: a solid line one pixel wide, with an open arrowhead. */
	public static final Style EDGE = NONE.lineStyle(LineStyle.SOLID).lineWidth(1).arrow(Arrow.OPEN);

	public Style {
		positive("width", width);
		positive("height", height);
		positive("line width", lineWidth);
		foreground = color("foreground", foreground);
		background = color("background", background);
		darkForeground = color("dark foreground", darkForeground);
		darkBackground = color("dark background", darkBackground);
	}

	/** A style that sets nothing, to set parts of. */
	public static Style of() {
		return NONE;
	}

	private static void positive(String what, Integer value) {
		if (value != null && value <= 0) {
			throw new IllegalArgumentException("the " + what + " must be more than 0, not " + value);
		}
	}

	private static String color(String what, String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String color = value.strip();
		if (!COLOR.matcher(color).matches()) {
			throw new IllegalArgumentException("the " + what + " '" + value + "' is not a color written #rrggbb");
		}
		return color.toLowerCase(Locale.ROOT);
	}

	/**
	 * This style, with what it leaves unset taken from {@code below}. A color and
	 * its value in the dark theme go together: a style that sets a color doesn't
	 * take the other color's dark value.
	 */
	public Style over(Style below) {
		if (below == null) {
			return this;
		}
		return new Style(shape != null ? shape : below.shape, width != null ? width : below.width,
				height != null ? height : below.height, foreground != null ? foreground : below.foreground,
				background != null ? background : below.background,
				foreground != null || darkForeground != null ? darkForeground : below.darkForeground,
				background != null || darkBackground != null ? darkBackground : below.darkBackground,
				lineStyle != null ? lineStyle : below.lineStyle,
				lineWidth != null ? lineWidth : below.lineWidth, arrow != null ? arrow : below.arrow);
	}

	public Style shape(NodeShape value) {
		return new Style(value, width, height, foreground, background, darkForeground, darkBackground, lineStyle,
				lineWidth, arrow);
	}

	public Style size(Integer newWidth, Integer newHeight) {
		return new Style(shape, newWidth, newHeight, foreground, background, darkForeground, darkBackground, lineStyle,
				lineWidth, arrow);
	}

	public Style foreground(String value) {
		return new Style(shape, width, height, value, background, darkForeground, darkBackground, lineStyle,
				lineWidth, arrow);
	}

	public Style background(String value) {
		return new Style(shape, width, height, foreground, value, darkForeground, darkBackground, lineStyle,
				lineWidth, arrow);
	}

	/** The foreground in the dark theme, beside the one of {@link #foreground(String)}. */
	public Style darkForeground(String value) {
		return new Style(shape, width, height, foreground, background, value, darkBackground, lineStyle,
				lineWidth, arrow);
	}

	/** The background in the dark theme, beside the one of {@link #background(String)}. */
	public Style darkBackground(String value) {
		return new Style(shape, width, height, foreground, background, darkForeground, value, lineStyle,
				lineWidth, arrow);
	}

	/** Whether each color this style sets has a value for the dark theme. */
	public boolean isForDarkTheme() {
		return (foreground == null || darkForeground != null) && (background == null || darkBackground != null);
	}

	public Style lineStyle(LineStyle value) {
		return new Style(shape, width, height, foreground, background, darkForeground, darkBackground, value,
				lineWidth, arrow);
	}

	public Style lineWidth(Integer value) {
		return new Style(shape, width, height, foreground, background, darkForeground, darkBackground, lineStyle,
				value, arrow);
	}

	public Style arrow(Arrow value) {
		return new Style(shape, width, height, foreground, background, darkForeground, darkBackground, lineStyle,
				lineWidth, value);
	}
}
