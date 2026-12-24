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

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The text of SVG files that others drew. */
public final class SvgFile {

	/** What can be before the root: comments, instructions and a document type. */
	private static final Pattern BEFORE = Pattern.compile(
			"\\G(?:\\s++|<\\?.*?\\?>|<!--.*?-->|<!DOCTYPE[^\\[>]*+(?:\\[.*?\\]\\s*+)?>)", Pattern.DOTALL);

	private static final Pattern ROOT = Pattern
			.compile("\\G<(?:[\\w.-]++:)?svg(?=[\\s/>])(?:[^>\"']++|\"[^\"]*+\"|'[^']*+')*+>");

	private static final Pattern ENCODING = Pattern.compile("^<\\?xml[^>]*?encoding=[\"']([\\w.-]+)[\"']");

	private static final Pattern NUMBER = Pattern.compile("\\s*(\\d*\\.?\\d+)(?:px)?\\s*");

	private SvgFile() {
	}

	/** The text in a file, in the encoding it says. */
	public static String text(byte[] content) {
		String start = new String(content, 0, Math.min(content.length, 200), StandardCharsets.ISO_8859_1);
		Charset charset = StandardCharsets.UTF_8;
		if (start.startsWith("\u00fe\u00ff") || start.startsWith("\u00ff\u00fe")) {
			charset = StandardCharsets.UTF_16;
		} else {
			Matcher encoding = ENCODING.matcher(start);
			if (encoding.find() && isSupported(encoding.group(1))) {
				charset = Charset.forName(encoding.group(1));
			}
		}
		String text = new String(content, charset);
		return text.startsWith("\ufeff") ? text.substring(1) : text;
	}

	private static boolean isSupported(String charset) {
		try {
			return Charset.isSupported(charset);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** An attribute of the root, such as {@code viewBox}, or {@code null} if the text isn't SVG or doesn't have it. */
	public static String attribute(String svg, String name) {
		int[] root = root(svg);
		Matcher found = root == null ? null : attribute(name).matcher(svg.substring(root[0], root[1]));
		return found != null && found.find() ? found.group(1).substring(1, found.group(1).length() - 1) : null;
	}

	private static Pattern attribute(String name) {
		return Pattern.compile("\\s" + name + "\\s*=\\s*(\"[^\"]*\"|'[^']*')");
	}

	/** Whether the text looks like SVG. */
	public static boolean isSvg(String text) {
		return root(text) != null;
	}

	/** Where the root's start tag is, or {@code null}. */
	private static int[] root(String svg) {
		int at = 0;
		Matcher before = BEFORE.matcher(svg);
		while (before.find()) {
			at = before.end();
		}
		Matcher root = ROOT.matcher(svg);
		return root.find(at) ? new int[] { root.start(), root.end() } : null;
	}

	/** The same drawing, to be drawn in a square of a number of pixels, as UTF-8. Text that isn't SVG stays as it is. */
	public static String sized(String svg, int pixels) {
		int[] root = root(svg);
		if (root == null) {
			return svg;
		}
		String tag = svg.substring(root[0], root[1]);
		String box = "";
		if (attribute(svg, "viewBox") == null) {
			String width = number(attribute(svg, "width")), height = number(attribute(svg, "height"));
			box = width == null || height == null ? "" : " viewBox=\"0 0 " + width + " " + height + "\"";
		}
		tag = attribute("height").matcher(attribute("width").matcher(tag).replaceFirst("")).replaceFirst("");
		int end = tag.endsWith("/>") ? tag.length() - 2 : tag.length() - 1;
		String before = svg.substring(0, root[0]).replaceFirst("(?s)^<\\?xml.*?\\?>", "");
		return before + tag.substring(0, end) + " width=\"" + pixels + "\" height=\"" + pixels + "\"" + box + tag.substring(end)
				+ svg.substring(root[1]);
	}

	private static String number(String length) {
		Matcher number = length == null ? null : NUMBER.matcher(length);
		return number != null && number.matches() ? number.group(1) : null;
	}
}
