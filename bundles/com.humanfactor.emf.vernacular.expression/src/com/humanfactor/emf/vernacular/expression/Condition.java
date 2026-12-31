/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.expression;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.ContainerStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.Step;

/**
 * A condition on an object written without code, for decorators declared in a
 * Vernacular model file or an annotation:
 * <ul>
 * <li>{@code overdue}: a boolean is true; for any other feature, it has a value
 * (not null, not blank, not zero, not an empty list).</li>
 * <li>{@code no loans}, or {@code not lost}: the opposite: false, or no value.</li>
 * <li>{@code category = science}: an enumeration has a value, named by its name
 * or literal; or a boolean is {@code true} or {@code false}. With {@code not}
 * before it, the opposite: any other value, or none.</li>
 * <li>{@code any books: overdue}: some object a path reaches meets one of the
 * conditions above. The path may be many-valued, and {@code books*} follows
 * any depth.</li>
 * <li>{@code $showLost}: a preference of the application is true, or has
 * a value; {@code not $showLost}, or {@code $currency = EUR}, compare it.</li>
 * <li>{@code not lost or $showLost}, {@code overdue and not lost}: conditions
 * combined; {@code and} binds tighter than {@code or}. Inside {@code any},
 * they apply to the objects reached.</li>
 * </ul>
 * Paths are {@link ModelPath paths}, so {@code author.name} and {@code ^.open}
 * work too. Conditions are checked against a class when they are read, and
 * name the paths they depend on, so decorations are refreshed when those
 * change. Preferences can be read only where a condition is {@linkplain
 * #parse(EClass, String, Function) given} them.
 */
public final class Condition implements Predicate<EObject> {

	private final EClass eClass;
	private final String source;
	private final Predicate<EObject> test;
	private final List<ModelPath> paths;
	private final Set<String> preferences;

	private Condition(EClass eClass, String source, Predicate<EObject> test, List<ModelPath> paths) {
		this(eClass, source, test, paths, Set.of());
	}

	private Condition(EClass eClass, String source, Predicate<EObject> test, List<ModelPath> paths, Set<String> preferences) {
		this.eClass = eClass;
		this.source = source;
		this.test = test;
		this.paths = List.copyOf(paths);
		this.preferences = Set.copyOf(preferences);
	}

	/**
	 * Reads a condition on objects of a class, which can't read preferences.
	 *
	 * @throws IllegalArgumentException with a message naming the problem
	 */
	public static Condition parse(EClass eClass, String text) {
		return parse(eClass, text, null);
	}

	/**
	 * Reads a condition on objects of a class.
	 *
	 * @param preferences gives a preference's value now, by name, or
	 *                    {@code null} if it has none; {@code null} if the
	 *                    condition can't read any
	 * @throws IllegalArgumentException with a message naming the problem
	 */
	public static Condition parse(EClass eClass, String text, Function<String, Object> preferences) {
		String source = text.strip();
		try {
			if (!source.startsWith("any ")) {
				Condition combined = combine(eClass, source, " or ", false, preferences);
				if (combined == null) {
					combined = combine(eClass, source, " and ", true, preferences);
				}
				if (combined != null) {
					return combined;
				}
			}
			if (source.startsWith("$") || source.startsWith("not $") || source.startsWith("no $")) {
				return preference(eClass, source, preferences);
			}
			if (source.startsWith("any ")) {
				int colon = source.indexOf(':');
				if (colon < 0) {
					throw new IllegalArgumentException("'any' needs a path, ':' and a condition, as in 'any books: overdue'");
				}
				ModelPath path = ModelPath.parse(eClass, source.substring(4, colon).strip());
				EClass type = path.last() instanceof ContainerStep ? null : path.last().reached();
				if (type == null) {
					throw new IllegalArgumentException("'" + path + "' must reach objects for 'any'");
				}
				Condition inner = parse(type, source.substring(colon + 1), preferences);
				List<ModelPath> paths = new ArrayList<>();
				paths.add(path);
				for (ModelPath innerPath : inner.paths) {
					List<Step> steps = new ArrayList<>(path.steps());
					steps.addAll(innerPath.steps());
					paths.add(new ModelPath(steps));
				}
				return new Condition(eClass, source, object -> {
					for (Object value : path.reach(object)) {
						if (value instanceof EObject reached && inner.test(reached)) {
							return true;
						}
					}
					return false;
				}, paths, inner.preferences);
			}
			int equals = source.indexOf('=');
			if (equals < 0 && (source.startsWith("no ") || source.startsWith("not "))) {
				ModelPath path = ModelPath.parse(eClass, source.substring(source.indexOf(' ') + 1).strip());
				return new Condition(eClass, source, object -> !holds(path.reach(object)), List.of(path));
			}
			if (equals >= 0) {
				boolean negated = source.startsWith("not ");
				ModelPath path = ModelPath.parse(eClass, source.substring(negated ? 4 : 0, equals).strip());
				Object expected = expected(path, source.substring(equals + 1).strip());
				return new Condition(eClass, source, object -> {
					for (Object value : path.reach(object)) {
						if (matches(value, expected)) {
							return !negated;
						}
					}
					return negated;
				}, List.of(path));
			}
			if (source.isEmpty()) {
				throw new IllegalArgumentException("the condition is empty");
			}
			ModelPath path = ModelPath.parse(eClass, source);
			return new Condition(eClass, source, object -> holds(path.reach(object)), List.of(path));
		} catch (IllegalArgumentException e) {
			if (e.getMessage() != null && e.getMessage().startsWith("Condition '")) {
				throw e;
			}
			throw new IllegalArgumentException("Condition '" + source + "' for " + eClass.getName() + ": " + e.getMessage(), e);
		}
	}

	/**
	 * Conditions joined by {@code or} or {@code and}, or {@code null} if the
	 * source has no such word.
	 */
	private static Condition combine(EClass eClass, String source, String word, boolean all,
			Function<String, Object> values) {
		String[] parts = source.split(java.util.regex.Pattern.quote(word));
		if (parts.length < 2) {
			return null;
		}
		List<Condition> conditions = new ArrayList<>();
		List<ModelPath> paths = new ArrayList<>();
		Set<String> preferences = new HashSet<>();
		for (String part : parts) {
			if (part.isBlank()) {
				throw new IllegalArgumentException("'" + word.strip() + "' needs a condition on each side");
			}
			Condition condition = parse(eClass, part, values);
			conditions.add(condition);
			paths.addAll(condition.paths);
			preferences.addAll(condition.preferences);
		}
		Predicate<EObject> test = all ? object -> conditions.stream().allMatch(c -> c.test(object))
				: object -> conditions.stream().anyMatch(c -> c.test(object));
		return new Condition(eClass, source, test, paths, preferences);
	}

	/** {@code $name} or {@code $name = value}, or either with {@code not} before it. */
	private static Condition preference(EClass eClass, String source, Function<String, Object> preferences) {
		if (preferences == null) {
			throw new IllegalArgumentException("preferences can't be read here");
		}
		boolean negated = !source.startsWith("$");
		String term = negated ? source.substring(source.indexOf('$')) : source;
		int equals = term.indexOf('=');
		String name = (equals < 0 ? term.substring(1) : term.substring(1, equals)).strip();
		if (!isPreferenceName(name)) {
			throw new IllegalArgumentException("'$" + name + "' is not a preference name");
		}
		if (equals >= 0) {
			if (source.startsWith("no ")) {
				throw new IllegalArgumentException("a comparison needs 'not' before it, rather than 'no'");
			}
			String expected = term.substring(equals + 1).strip();
			return new Condition(eClass, source,
					object -> expected.equals(text(preferences.apply(name))) != negated, List.of(), Set.of(name));
		}
		return new Condition(eClass, source, object -> isSet(preferences.apply(name)) != negated, List.of(),
				Set.of(name));
	}

	/** Whether a name can name a preference: a Java identifier. */
	public static boolean isPreferenceName(String name) {
		if (name == null || name.isEmpty() || !Character.isJavaIdentifierStart(name.charAt(0))) {
			return false;
		}
		return name.chars().allMatch(Character::isJavaIdentifierPart);
	}

	private static String text(Object value) {
		return value == null ? null : String.valueOf(value);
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

	/**
	 * The names of the preferences the condition reads, so that what it decides
	 * is checked again when one changes.
	 */
	public Set<String> getPreferences() {
		return preferences;
	}

	/** The paths the condition reads, each starting at its class. */
	public List<ModelPath> getPaths() {
		return paths;
	}

	/** The class of the objects the condition is on. */
	public EClass getEClass() {
		return eClass;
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
