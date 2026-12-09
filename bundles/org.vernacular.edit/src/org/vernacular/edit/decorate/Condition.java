/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.decorate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.vernacular.edit.path.ModelPath;
import org.vernacular.edit.path.ModelPath.FeatureStep;
import org.vernacular.edit.path.ModelPath.Step;

/**
 * A condition on an object written without code, for decorators declared in a
 * Vernacular model file or an annotation:
 * <ul>
 * <li>{@code overdue}: a boolean is true; for any other feature, it has a value
 * (not null, not blank, not zero, not an empty list).</li>
 * <li>{@code no loans}, or {@code not lost}: the opposite: false, or no value.</li>
 * <li>{@code category = science}: an enumeration has a value, named by its name
 * or literal; or a boolean is {@code true} or {@code false}.</li>
 * <li>{@code any books: overdue}: some object a path reaches meets one of the
 * conditions above. The path may be many-valued, and {@code books*} follows
 * any depth.</li>
 * </ul>
 * Paths are {@link ModelPath paths}, so {@code author.name} and {@code ^.open}
 * work too. Conditions are checked against a class when they are read, and
 * name the paths they depend on, so decorations are refreshed when those
 * change.
 */
public final class Condition implements Predicate<EObject> {

	private final String source;
	private final Predicate<EObject> test;
	private final List<ModelPath> paths;

	private Condition(String source, Predicate<EObject> test, List<ModelPath> paths) {
		this.source = source;
		this.test = test;
		this.paths = List.copyOf(paths);
	}

	/**
	 * Reads a condition on objects of a class.
	 *
	 * @throws IllegalArgumentException with a message naming the problem
	 */
	public static Condition parse(EClass eClass, String text) {
		String source = text.strip();
		try {
			if (source.startsWith("any ")) {
				int colon = source.indexOf(':');
				if (colon < 0) {
					throw new IllegalArgumentException("'any' needs a path, ':' and a condition, as in 'any books: overdue'");
				}
				ModelPath path = ModelPath.parse(eClass, source.substring(4, colon).strip());
				if (!(path.last() instanceof FeatureStep step && step.feature() instanceof EReference reference)) {
					throw new IllegalArgumentException("'" + path + "' must reach objects for 'any'");
				}
				Condition inner = parse(reference.getEReferenceType(), source.substring(colon + 1));
				List<ModelPath> paths = new ArrayList<>();
				paths.add(path);
				for (ModelPath innerPath : inner.paths) {
					List<Step> steps = new ArrayList<>(path.steps());
					steps.addAll(innerPath.steps());
					paths.add(new ModelPath(steps));
				}
				return new Condition(source, object -> {
					for (Object value : path.reach(object)) {
						if (value instanceof EObject reached && inner.test(reached)) {
							return true;
						}
					}
					return false;
				}, paths);
			}
			if (source.startsWith("no ") || source.startsWith("not ")) {
				ModelPath path = ModelPath.parse(eClass, source.substring(source.indexOf(' ') + 1).strip());
				return new Condition(source, object -> !holds(path.reach(object)), List.of(path));
			}
			int equals = source.indexOf('=');
			if (equals >= 0) {
				ModelPath path = ModelPath.parse(eClass, source.substring(0, equals).strip());
				Object expected = expected(path, source.substring(equals + 1).strip());
				return new Condition(source, object -> {
					for (Object value : path.reach(object)) {
						if (matches(value, expected)) {
							return true;
						}
					}
					return false;
				}, List.of(path));
			}
			if (source.isEmpty()) {
				throw new IllegalArgumentException("the condition is empty");
			}
			ModelPath path = ModelPath.parse(eClass, source);
			return new Condition(source, object -> holds(path.reach(object)), List.of(path));
		} catch (IllegalArgumentException e) {
			if (e.getMessage() != null && e.getMessage().startsWith("Condition '")) {
				throw e;
			}
			throw new IllegalArgumentException("Condition '" + source + "' for " + eClass.getName() + ": " + e.getMessage(), e);
		}
	}

	/** Whether any value reached is true, or present. */
	private static boolean holds(Collection<Object> values) {
		for (Object value : values) {
			if (isSet(value)) {
				return true;
			}
		}
		return false;
	}

	private static Object expected(ModelPath path, String literal) {
		if (!(path.last() instanceof FeatureStep step)) {
			throw new IllegalArgumentException("'" + path + "' reaches objects, which '=' cannot compare");
		}
		EStructuralFeature feature = step.feature();
		if (feature.getEType() instanceof EEnum eEnum) {
			EEnumLiteral found = eEnum.getEEnumLiteral(literal);
			if (found == null) {
				found = eEnum.getEEnumLiteralByLiteral(literal);
			}
			if (found == null) {
				List<String> names = eEnum.getELiterals().stream().map(EEnumLiteral::getName).toList();
				throw new IllegalArgumentException(eEnum.getName() + " has no value '" + literal + "'; its values are "
						+ String.join(", ", names));
			}
			return found;
		}
		Class<?> type = feature.getEType().getInstanceClass();
		if (type == boolean.class || type == Boolean.class || feature.getEType() == EcorePackage.Literals.EBOOLEAN) {
			if (!literal.equals("true") && !literal.equals("false")) {
				throw new IllegalArgumentException("'" + path + "' is true or false, not '" + literal + "'");
			}
			return Boolean.valueOf(literal);
		}
		throw new IllegalArgumentException("'=' compares enumerations and booleans, and '" + path + "' is a "
				+ feature.getEType().getName());
	}

	private static boolean matches(Object value, Object expected) {
		if (expected instanceof EEnumLiteral literal && value instanceof Enumerator enumerator) {
			return enumerator.getValue() == literal.getValue() && enumerator.getName().equals(literal.getName());
		}
		return expected.equals(value);
	}

	@Override
	public boolean test(EObject object) {
		return test.test(object);
	}

	/** The paths the condition reads, each starting at its class. */
	public List<ModelPath> getPaths() {
		return paths;
	}

	public String getSource() {
		return source;
	}

	@Override
	public String toString() {
		return source;
	}

	/**
	 * Whether a value counts as set: true, text that is not blank, a number
	 * other than zero (a primitive's default), or any other value.
	 */
	static boolean isSet(Object value) {
		if (value instanceof Boolean flag) {
			return flag;
		}
		if (value instanceof String text) {
			return !text.isBlank();
		}
		if (value instanceof Number number) {
			return number.doubleValue() != 0;
		}
		return value != null;
	}
}
