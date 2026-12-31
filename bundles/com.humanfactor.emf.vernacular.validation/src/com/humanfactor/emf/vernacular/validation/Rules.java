/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation;

import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;
import com.humanfactor.emf.vernacular.validation.fix.Fix;
import com.humanfactor.emf.vernacular.validation.messages.Messages;

/**
 * Ready-made rules for checks that EMF's built-in validation does not cover.
 * <p>
 * EMF already checks multiplicity, uniqueness of list entries and XML Schema
 * facets (patterns, ranges, lengths declared in extended metadata); those checks
 * run when {@link VernacularValidator#isStructuralChecks()} is on. The rules here
 * add what models commonly need on top: non-blank text, patterns and ranges not
 * declared in the metamodel, and unique keys among siblings.
 * <p>
 * Messages are {@link MessageFormat} patterns, or keys such as
 * {@code %isbn.pattern}, translated by {@link ModelTexts}. In each pattern,
 * {@code {0}} is the feature's label, unless its method says otherwise; the
 * other arguments are listed per method.
 */
public final class Rules {

	private Rules() {
	}

	/**
	 * Requires a single-valued attribute to have a value that is not empty or
	 * whitespace. Message argument {@code {0}} is the attribute label.
	 */
	public static <T extends EObject> Rule<T> notBlank(String id, EAttribute attribute, int severity,
			String message) {
		requireSingle(attribute);
		return Rule.of(id, "Completeness", "Requires " + attribute.getName() + " to have a value.",
				(object, reporter) -> {
					Object value = KnownValues.get(object, attribute);
					if (value == null || value.toString().isBlank()) {
						reporter.report(severity, format(attribute, message, Messages.Rules_notBlank,
								reporter.label(attribute)), attribute);
					}
				});
	}

	/**
	 * Requires each string value of an attribute to match a regular expression.
	 * Missing values pass; combine with {@link #notBlank} to require one. Message
	 * arguments: {@code {0}} attribute label, {@code {1}} the value.
	 */
	public static <T extends EObject> Rule<T> matches(String id, EAttribute attribute, Pattern regex,
			int severity, String message) {
		Objects.requireNonNull(regex, "regex");
		return Rule.of(id, "Format", "Requires " + attribute.getName() + " to match " + regex.pattern() + ".",
				(object, reporter) -> {
					for (Object value : values(object, attribute)) {
						if (value != null && !regex.matcher(value.toString()).matches()) {
							reporter.report(severity, format(attribute, message, Messages.Rules_pattern, reporter.label(attribute), value),
									attribute);
						}
					}
				});
	}

	/**
	 * Offers to set a single-valued attribute to the bound it crossed, when the
	 * bound can be stored in the attribute.
	 */
	private static List<Fix> rangeFixes(EObject object, EAttribute attribute, BigDecimal bound,
			ProblemReporter reporter) {
		if (attribute.isMany() || !attribute.isChangeable()) {
			return List.of();
		}
		try {
			Object value = EcoreUtil.createFromString(attribute.getEAttributeType(), bound.toPlainString());
			if (value == null) {
				return List.of();
			}
			return List.of(Fix.set(NLS.bind(Messages.Rules_set, reporter.label(attribute), bound.toPlainString()), object,
					attribute, value));
		} catch (RuntimeException e) {
			return List.of();
		}
	}

	/**
	 * Requires each numeric value of an attribute to lie within a closed range.
	 * Either bound may be {@code null} for an open end. Message arguments:
	 * {@code {0}} attribute label, {@code {1}} the value, {@code {2}} minimum,
	 * {@code {3}} maximum.
	 */
	public static <T extends EObject> Rule<T> inRange(String id, EAttribute attribute, Number min, Number max,
			int severity, String message) {
		if (min == null && max == null) {
			throw new IllegalArgumentException("At least one bound is required");
		}
		BigDecimal low = min == null ? null : new BigDecimal(min.toString());
		BigDecimal high = max == null ? null : new BigDecimal(max.toString());
		if (low != null && high != null && low.compareTo(high) > 0) {
			throw new IllegalArgumentException("min " + min + " is greater than max " + max);
		}
		return Rule.of(id, "Range", "Requires " + attribute.getName() + " to be within range.",
				(object, reporter) -> {
					for (Object value : values(object, attribute)) {
						if (value instanceof Number number) {
							BigDecimal decimal = new BigDecimal(number.toString());
							if ((low != null && decimal.compareTo(low) < 0)
									|| (high != null && decimal.compareTo(high) > 0)) {
								BigDecimal bound = low != null && decimal.compareTo(low) < 0 ? low : high;
								reporter.report(severity,
										format(attribute, message, defaultRangeMessage(low, high), reporter.label(attribute),
												value, min, max), attribute,
										rangeFixes(object, attribute, bound, reporter));
							}
						}
					}
				});
	}

	/**
	 * Requires the objects in a many-valued reference to have distinct keys, for
	 * example distinct names among a library's books. Objects with a
	 * {@code null} key are ignored. One problem is reported per duplicated key, on
	 * the owning object. Message arguments: {@code {0}} reference label,
	 * {@code {1}} the key, {@code {2}} how many objects share it.
	 */
	public static <T extends EObject> Rule<T> uniqueBy(String id, EReference reference,
			Function<? super EObject, ?> key, int severity, String message) {
		if (!reference.isMany()) {
			throw new IllegalArgumentException(reference.getName() + " is not a many-valued reference");
		}
		Objects.requireNonNull(key, "key");
		return Rule.of(id, "Uniqueness", "Requires " + reference.getName() + " to have unique keys.",
				(object, reporter) -> {
					Map<Object, Integer> counts = new LinkedHashMap<>();
					for (Object value : values(object, reference)) {
						if (value instanceof EObject element) {
							Object k = key.apply(element);
							if (k != null) {
								counts.merge(k, 1, Integer::sum);
							}
						}
					}
					counts.forEach((k, count) -> {
						if (count > 1) {
							reporter.report(severity, format(reference, message, Messages.Rules_unique,
									reporter.label(reference), k, count), reference);
						}
					});
				});
	}

	/**
	 * Requires the objects in a many-valued reference to have distinct values of
	 * a single-valued attribute, such as their name.
	 *
	 * @see #uniqueBy(String, EReference, Function, int, String)
	 */
	public static <T extends EObject> Rule<T> uniqueBy(String id, EReference reference, EAttribute keyAttribute,
			int severity, String message) {
		requireSingle(keyAttribute);
		Rule<T> rule = uniqueBy(id, reference,
				element -> element.eClass().getEAllStructuralFeatures().contains(keyAttribute)
						? KnownValues.get(element, keyAttribute)
						: null,
				severity, message);
		return new Rule<>() {
			@Override
			public String getId() {
				return rule.getId();
			}

			@Override
			public String getCategory() {
				return rule.getCategory();
			}

			@Override
			public String getDescription() {
				return rule.getDescription();
			}

			@Override
			public boolean checksKey(EReference list, List<EAttribute> keys) {
				return list == reference && keys.equals(List.of(keyAttribute));
			}

			@Override
			public void check(T object, ProblemReporter reporter) {
				rule.check(object, reporter);
			}

			@Override
			public String toString() {
				return rule.toString();
			}
		};
	}

	/**
	 * Requires a condition to hold for an object. The rule is checked again when
	 * anything the condition reads changes. Message argument {@code {0}} is the
	 * object's label.
	 *
	 * @param condition what must hold; see {@link Condition#parse(EClass, String)}
	 * @param feature   the feature the problem is shown on, or {@code null} for
	 *                  the object itself
	 * @param message   the message pattern, which is required: a condition
	 *                  doesn't say what to do about it
	 */
	public static <T extends EObject> Rule<T> holds(String id, Condition condition, EStructuralFeature feature,
			int severity, String message) {
		Objects.requireNonNull(condition, "condition");
		Objects.requireNonNull(message, "message");
		return Rule.<T>of(id, "Consistency", "Requires " + condition.getSource() + ".", (object, reporter) -> {
			if (!condition.test(object)) {
				reporter.report(severity, format(condition.getEClass(), message, message,
						reporter.getLabels().objectLabel(object)), feature);
			}
		}).reading(condition.getPaths());
	}

	/**
	 * Convenience for an error-level {@link #notBlank} with the default message.
	 */
	public static <T extends EObject> Rule<T> notBlank(String id, EAttribute attribute) {
		return notBlank(id, attribute, Diagnostic.ERROR, null);
	}

	private static String defaultRangeMessage(BigDecimal low, BigDecimal high) {
		if (low == null) {
			return Messages.Rules_atMost;
		}
		if (high == null) {
			return Messages.Rules_atLeast;
		}
		return Messages.Rules_between;
	}

	private static void requireSingle(EStructuralFeature feature) {
		if (feature.isMany()) {
			throw new IllegalArgumentException(feature.getName() + " is many-valued");
		}
	}

	private static Collection<?> values(EObject object, EStructuralFeature feature) {
		Object value = KnownValues.isUnknown(object, feature) ? null : object.eGet(feature, false);
		if (feature.isMany()) {
			return (Collection<?>) value;
		}
		return value == null ? List.of() : List.of(value);
	}

	/**
	 * A rule's own message, or the default if it has none. A key is looked up only
	 * now, since the model's translations may be loaded after its rules are made; if
	 * it has no text, or one that is no message, the default is used.
	 *
	 * @param on what in the model declares the message
	 */
	private static String format(EModelElement on, String message, String defaultMessage, Object... arguments) {
		EPackage ePackage = (on instanceof EClass eClass ? eClass : ((EStructuralFeature) on).getEContainingClass())
				.getEPackage();
		String text = message == null ? null : ModelTexts.get(ePackage, message);
		return new MessageFormat(text != null && ModelTexts.isMessage(text) ? text : defaultMessage).format(arguments);
	}
}
