/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.derived;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * A path from an object to the values a derived feature is computed from, such
 * as {@code author.name}.
 * <ul>
 * <li>Each step is a feature. Every step but the last is a reference, and the
 * path goes on from each of its values, so {@code books.pages} reaches the
 * pages of every book.</li>
 * <li>A reference followed by {@code *} is followed any number of times,
 * including none: {@code parent*.name} reaches the object's own name, its
 * parent's, its grandparent's, and so on.</li>
 * </ul>
 *
 * @param steps the features, in order from the object
 */
public record FeaturePath(List<Step> steps) {

	/**
	 * One step of a path.
	 *
	 * @param feature  the feature followed or watched
	 * @param repeated whether the reference is followed any number of times
	 */
	public record Step(EStructuralFeature feature, boolean repeated) {
		@Override
		public String toString() {
			return feature.getName() + (repeated ? "*" : "");
		}
	}

	public FeaturePath {
		steps = List.copyOf(steps);
		if (steps.isEmpty()) {
			throw new IllegalArgumentException("A path needs a step");
		}
	}

	/**
	 * Reads paths separated by commas, such as {@code "first, last"} or
	 * {@code "members.age"}, from objects of a class.
	 *
	 * @throws IllegalArgumentException if a step names no feature, a step but
	 *                                  the last is not a reference, or a
	 *                                  repeated reference leads to a class
	 *                                  without it
	 */
	public static List<FeaturePath> parse(EClass eClass, String spec) {
		List<FeaturePath> paths = new ArrayList<>();
		for (String text : spec.split(",")) {
			text = text.strip();
			if (!text.isEmpty()) {
				paths.add(parsePath(eClass, text));
			}
		}
		if (paths.isEmpty()) {
			throw new IllegalArgumentException("No paths in '" + spec + "'");
		}
		return List.copyOf(paths);
	}

	private static FeaturePath parsePath(EClass eClass, String text) {
		List<Step> steps = new ArrayList<>();
		EClass current = eClass;
		String[] names = text.split("\\.", -1);
		for (int i = 0; i < names.length; i++) {
			String name = names[i].strip();
			boolean repeated = name.endsWith("*");
			if (repeated) {
				name = name.substring(0, name.length() - 1).strip();
			}
			if (current == null) {
				throw new IllegalArgumentException(
						"In '" + text + "', " + steps.get(steps.size() - 1) + " is not a reference to go on from");
			}
			EStructuralFeature feature = name.isEmpty() ? null : current.getEStructuralFeature(name);
			if (feature == null) {
				throw new IllegalArgumentException(
						"In '" + text + "', " + current.getName() + " has no feature '" + name + "'");
			}
			if (repeated && !(feature instanceof EReference reference
					&& reference.getEReferenceType().getEAllStructuralFeatures().contains(reference))) {
				throw new IllegalArgumentException("In '" + text + "', " + name
						+ "* must be a reference to objects that have it too");
			}
			steps.add(new Step(feature, repeated));
			current = feature instanceof EReference reference ? reference.getEReferenceType() : null;
		}
		return new FeaturePath(steps);
	}

	@Override
	public String toString() {
		return steps.stream().map(Step::toString).collect(Collectors.joining("."));
	}
}
