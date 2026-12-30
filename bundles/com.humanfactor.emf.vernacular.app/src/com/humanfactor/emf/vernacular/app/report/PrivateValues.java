/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.report;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.edit.Presentation;

/**
 * The values a model has for its {@linkplain Presentation#isPrivate private}
 * features, to mask them in text such as an error's message. It finds a value
 * written as the model has it. A user still has to read the text: a value the
 * model no longer has, or that was written another way, stays in it.
 */
public final class PrivateValues {

	/** Nothing to mask. */
	public static final PrivateValues NONE = new PrivateValues();

	/** A number of fewer digits is in too much that isn't private. */
	private static final int SHORTEST_NUMBER = 4;
	private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
	/** Lines of a stack trace and of a log's entries, which name code. */
	private static final Pattern CODE = Pattern.compile("\\s*at [\\w.$/@<>-]+\\(.*\\)\\s*|!(SUB)?ENTRY .*|!SESSION .*");

	/** @param text from its first word on */
	private record Value(String text, String name, String whole) {
	}

	/** By the first word in each, the longest first. */
	private final Map<String, List<Value>> byFirstWord = new HashMap<>();
	private final Map<String, String> names = new HashMap<>();

	private PrivateValues() {
	}

	/** Reads the private values in some objects and all they contain. */
	public static PrivateValues of(Collection<? extends EObject> roots, Presentation presentation) {
		PrivateValues values = new PrivateValues();
		Map<EClass, List<EStructuralFeature>> relevant = new HashMap<>();
		for (EObject root : roots) {
			values.read(root, presentation, relevant, false);
		}
		values.index();
		return values;
	}

	private void read(EObject object, Presentation presentation, Map<EClass, List<EStructuralFeature>> relevant,
			boolean all) {
		for (EStructuralFeature feature : relevant.computeIfAbsent(object.eClass(), PrivateValues::relevant)) {
			boolean isPrivate = all || presentation.isPrivate(feature);
			if (feature instanceof EReference || isPrivate) {
				if (!object.eIsSet(feature)) {
					continue;
				}
				Object value = object.eGet(feature);
				for (Object each : value instanceof Collection<?> many ? many : java.util.Collections.singletonList(value)) {
					if (each instanceof EObject child) {
						read(child, presentation, relevant, isPrivate);
					} else if (each != null && feature instanceof EAttribute attribute) {
						add(attribute, each);
					}
				}
			}
		}
	}

	/** The containment references, and the attributes whose values can be told in a text. */
	private static List<EStructuralFeature> relevant(EClass eClass) {
		return eClass.getEAllStructuralFeatures().stream().filter(feature -> feature instanceof EReference reference
				? reference.isContainment() && !reference.isDerived()
				: !(feature.getEType() instanceof EEnum) && feature.getEType().getInstanceClass() != boolean.class
						&& feature.getEType().getInstanceClass() != Boolean.class
						&& !org.eclipse.emf.ecore.util.FeatureMapUtil.isFeatureMap(feature))
				.toList();
	}

	private void add(EAttribute attribute, Object value) {
		String name = attribute.getEContainingClass().getName() + "." + attribute.getName();
		add(name, value.toString());
		String written;
		try {
			written = EcoreUtil.convertToString(attribute.getEAttributeType(), value);
		} catch (RuntimeException e) {
			return; // a data type that can't be written
		}
		add(name, written);
		if (value instanceof Date && written != null && written.length() > 10) {
			add(name, written.substring(0, 10));
		}
	}

	private void add(String name, String text) {
		if (text != null && text.strip().length() > 1
				&& !(text.strip().length() < SHORTEST_NUMBER && text.strip().chars().allMatch(Character::isDigit))) {
			names.putIfAbsent(text.strip(), name);
		}
	}

	private void index() {
		names.forEach((text, name) -> {
			Matcher word = WORD.matcher(text);
			if (word.find()) {
				byFirstWord.computeIfAbsent(word.group(), key -> new ArrayList<>())
						.add(new Value(text.substring(word.start()), name, text));
			}
		});
		byFirstWord.values().forEach(values -> values
				.sort(java.util.Comparator.comparingInt((Value value) -> value.text.length()).reversed()));
	}

	/** Whether there is nothing to mask. */
	public boolean isEmpty() {
		return byFirstWord.isEmpty();
	}

	/**
	 * A text with each private value in it replaced by its feature, such as
	 * {@code [Person.lastName]}. Only whole words are, and not those in the
	 * lines of a stack trace.
	 */
	public String mask(String text) {
		return replace(text, value -> "[" + value.name + "]");
	}

	/**
	 * A text with private values in it replaced.
	 *
	 * @param replacements for a value as the model has it; {@code null} for one to leave
	 */
	String replaceIn(String text, UnaryOperator<String> replacements) {
		return replace(text, value -> {
			String other = replacements.apply(value.whole);
			int skipped = value.whole.length() - value.text.length();
			return other == null || skipped > other.length() ? other : other.substring(skipped);
		});
	}

	private String replace(String text, Function<Value, String> replacements) {
		if (text == null || isEmpty()) {
			return text;
		}
		StringBuilder masked = new StringBuilder(text.length());
		Matcher word = WORD.matcher(text);
		int done = 0;
		int lineEnd = -1;
		int at = 0;
		while (word.find(at)) {
			at = word.end();
			if (word.start() > lineEnd) {
				int start = text.lastIndexOf('\n', word.start()) + 1;
				lineEnd = text.indexOf('\n', word.start());
				lineEnd = lineEnd < 0 ? text.length() : lineEnd;
				if (CODE.matcher(text.substring(start, lineEnd)).matches()) {
					at = lineEnd;
					continue;
				}
			}
			for (Value value : byFirstWord.getOrDefault(word.group(), List.of())) {
				int end = word.start() + value.text.length();
				String other = text.startsWith(value.text, word.start()) && !(inWord(text, end - 1) && inWord(text, end))
						? replacements.apply(value)
						: null;
				if (other != null) {
					masked.append(text, done, word.start()).append(other);
					done = end;
					at = end;
					break;
				}
			}
		}
		return masked.append(text, done, text.length()).toString();
	}

	private static boolean inWord(String text, int index) {
		return index < text.length() && Character.isLetterOrDigit(text.charAt(index));
	}
}
