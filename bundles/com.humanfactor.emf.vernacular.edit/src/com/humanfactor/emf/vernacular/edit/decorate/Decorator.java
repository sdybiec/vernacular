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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * Draws an image in a corner of an object's icon while a condition holds.
 *
 * @param condition when the decoration is drawn
 * @param paths     the paths the condition reads; when a value on one changes,
 *                  the icon is refreshed
 * @param decoration the image, its corner and its priority
 */
public record Decorator(Predicate<? super EObject> condition, List<ModelPath> paths, Decoration decoration) {

	public Decorator {
		Objects.requireNonNull(condition, "condition");
		Objects.requireNonNull(decoration, "decoration");
		paths = List.copyOf(paths);
	}

	/** A decorator whose condition is written without code. */
	public static Decorator when(Condition condition, Object image, Corner corner, int priority) {
		return new Decorator(condition, condition.getPaths(), new Decoration(image, corner, priority));
	}

	/**
	 * A decorator whose condition is code.
	 *
	 * @param paths the {@link ModelPath paths} the condition reads, such as
	 *              {@code "loans.due"}
	 * @throws IllegalArgumentException if a path does not fit the class
	 */
	public static Decorator when(EClass eClass, Predicate<? super EObject> condition, Object image, Corner corner,
			int priority, String... paths) {
		List<ModelPath> parsed = new ArrayList<>();
		for (String path : paths) {
			parsed.add(ModelPath.parse(eClass, path));
		}
		return new Decorator(condition, parsed, new Decoration(image, corner, priority));
	}

	/** The corner decorators are drawn in when they do not say. */
	public static final Corner DEFAULT_CORNER = Corner.TOP_RIGHT;

	private static final Pattern ENTRY = Pattern
			.compile("(?s)(.+?)\\s+when\\s+(.+?)(?:\\s+at\\s+(\\S+))?(?:\\s+priority\\s+(-?\\d+))?");

	/**
	 * One entry of a {@code decorators} annotation, as written.
	 *
	 * @param image     the image's text, such as a path
	 * @param condition the condition's text
	 * @param corner    the corner, {@link #DEFAULT_CORNER} unless given
	 * @param priority  the priority, 0 unless given
	 */
	public record Entry(String image, String condition, Corner corner, int priority) {
	}

	/**
	 * Splits the text of a {@code decorators} annotation into its entries:
	 * entries separated by {@code ;}, each {@code IMAGE when CONDITION [at
	 * CORNER] [priority N]}, such as {@code icons/overdue.png when any loans:
	 * overdue at bottomRight priority 10}. Conditions are not checked.
	 *
	 * @throws IllegalArgumentException naming the entry and its problem
	 */
	public static List<Entry> parseEntries(String spec) {
		List<Entry> entries = new ArrayList<>();
		for (String entry : spec.split(";")) {
			entry = entry.strip();
			if (entry.isEmpty()) {
				continue;
			}
			Matcher matcher = ENTRY.matcher(entry);
			if (!matcher.matches()) {
				throw new IllegalArgumentException("In '" + entry
						+ "', expected IMAGE when CONDITION [at CORNER] [priority N]");
			}
			try {
				Corner corner = matcher.group(3) == null ? DEFAULT_CORNER : Corner.parse(matcher.group(3));
				int priority = matcher.group(4) == null ? 0 : Integer.parseInt(matcher.group(4));
				entries.add(new Entry(matcher.group(1).strip(), matcher.group(2).strip(), corner, priority));
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("In '" + entry + "', " + e.getMessage(), e);
			}
		}
		return List.copyOf(entries);
	}

	/**
	 * Reads decorators written as in a {@code decorators} annotation.
	 *
	 * @param images turns an entry's image text into an image, such as a URI
	 *               resolved against the model's location
	 * @throws IllegalArgumentException naming the entry and its problem
	 * @see #parseEntries
	 */
	public static List<Decorator> parseList(EClass eClass, String spec, Function<String, Object> images) {
		List<Decorator> decorators = new ArrayList<>();
		for (Entry entry : parseEntries(spec)) {
			Condition condition;
			try {
				condition = Preferences.condition(eClass, entry.condition());
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("In decorator '" + entry.condition() + "', " + e.getMessage(), e);
			}
			decorators.add(when(condition, images.apply(entry.image()), entry.corner(), entry.priority()));
		}
		return List.copyOf(decorators);
	}

	/** Returns the decoration if the condition holds for an object, else {@code null}. */
	public Decoration apply(EObject object) {
		return condition.test(object) ? decoration : null;
	}
}
