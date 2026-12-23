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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Figures drawn as SVG paths: the letters of a typeface, or pictures. The sets
 * are {@code jost} and {@code inter}, with letters and digits, and
 * {@code fontawesome}, with pictures. They are made by
 * {@code releng/figures/figures.py}.
 */
public final class FigureSet {

	/** The names of the sets of pictures, which designs name as {@code SET/NAME}. */
	public static final List<String> PICTURES = List.of("fontawesome");

	private static final Set<String> NAMES = Set.of("jost", "inter", "fontawesome");

	private static final Map<String, FigureSet> SETS = new ConcurrentHashMap<>();

	/**
	 * A figure, with y growing downwards.
	 *
	 * @param advance how far right of a letter the next one starts
	 * @param path    the data of an SVG path
	 */
	record Figure(double x, double y, double width, double height, double advance, String path) {
	}

	private final Map<String, Figure> figures;

	private FigureSet(Map<String, Figure> figures) {
		this.figures = figures;
	}

	/** The set of a name, or {@code null}. */
	public static FigureSet get(String name) {
		return NAMES.contains(name) ? SETS.computeIfAbsent(name, FigureSet::read) : null;
	}

	/** The figure that a design names as {@code SET/NAME}, or {@code null}. */
	static Figure picture(String name) {
		int slash = name == null ? -1 : name.indexOf('/');
		return slash < 0 || !PICTURES.contains(name.substring(0, slash)) ? null
				: get(name.substring(0, slash)).figures.get(name.substring(slash + 1));
	}

	/** The names of the figures, in alphabetical order. */
	public Set<String> names() {
		return Collections.unmodifiableSet(figures.keySet());
	}

	Figure figure(String name) {
		return figures.get(name);
	}

	private static FigureSet read(String name) {
		Map<String, Figure> figures = new LinkedHashMap<>();
		try (InputStream in = FigureSet.class.getResourceAsStream("figures/" + name + ".figures");
				BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			for (String line; (line = lines.readLine()) != null;) {
				String[] parts = line.split("\t");
				String[] box = parts[1].split(" ");
				figures.put(parts[0], new Figure(Double.parseDouble(box[0]), Double.parseDouble(box[1]),
						Double.parseDouble(box[2]), Double.parseDouble(box[3]), Double.parseDouble(parts[2]), parts[3]));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return new FigureSet(figures);
	}
}
