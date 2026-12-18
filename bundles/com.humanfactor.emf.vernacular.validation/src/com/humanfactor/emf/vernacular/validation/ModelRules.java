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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * Rules declared in an Ecore model, read at run time.
 * <p>
 * Put an annotation with source {@link #SOURCE} on a feature. Its details are:
 * <table>
 * <caption>Annotation details</caption>
 * <tr><th>Key</th><th>On</th><th>Meaning</th></tr>
 * <tr><td>{@code notBlank}</td><td>single-valued attribute</td><td>{@code true} requires a non-blank value</td></tr>
 * <tr><td>{@code pattern}</td><td>attribute</td><td>a Java regular expression each value must match</td></tr>
 * <tr><td>{@code min}, {@code max}</td><td>numeric attribute</td><td>inclusive bounds</td></tr>
 * <tr><td>{@code uniqueBy}</td><td>many-valued reference</td><td>name of an attribute of the referenced class that must be unique among the referenced objects</td></tr>
 * <tr><td>{@code severity}</td><td>any</td><td>{@code error} (default), {@code warning} or {@code info}</td></tr>
 * <tr><td>{@code message}</td><td>any</td><td>a message pattern replacing the default; see {@link Rules}</td></tr>
 * </table>
 * <p>
 * The validation code generator reads the same annotations; with
 * {@link #registry(EPackage...)}, a model works without generated code.
 */
public final class ModelRules {

	/** The annotation source for Vernacular validation constraints. */
	public static final String SOURCE = "http://www.humanfactor.com/vernacular/validation";

	/** The kinds of rule that can be declared in the model. */
	public enum Kind {
		NOT_BLANK("NotBlank"), PATTERN("Pattern"), RANGE("Range"), UNIQUE("Unique");

		private final String suffix;

		Kind(String suffix) {
			this.suffix = suffix;
		}

		/** The name part used in rule ids and generated method names. */
		public String suffix() {
			return suffix;
		}
	}

	/**
	 * One rule declared on a feature.
	 *
	 * @param severity a {@link Diagnostic} severity
	 * @param message  the message pattern, or {@code null} for the default
	 * @param pattern  for {@link Kind#PATTERN}
	 * @param min      for {@link Kind#RANGE}, or {@code null}
	 * @param max      for {@link Kind#RANGE}, or {@code null}
	 * @param key      for {@link Kind#UNIQUE}: the attribute that must be unique
	 */
	public record Declared(Kind kind, EStructuralFeature feature, int severity, String message, String pattern,
			String min, String max, EAttribute key) {

		/** The rule's id: {@code <nsPrefix>.<Class>.<feature>.<kind>}, such as {@code library.Book.title.notBlank}. */
		public String ruleId() {
			EClass owner = feature.getEContainingClass();
			String kindName = Character.toLowerCase(kind.suffix().charAt(0)) + kind.suffix().substring(1);
			return owner.getEPackage().getNsPrefix() + "." + owner.getName() + "." + feature.getName() + "."
					+ kindName;
		}

		/** The rule itself. */
		public Rule<EObject> toRule() {
			return switch (kind) {
			case NOT_BLANK -> Rules.notBlank(ruleId(), (EAttribute) feature, severity, message);
			case PATTERN -> Rules.matches(ruleId(), (EAttribute) feature, Pattern.compile(pattern), severity, message);
			case RANGE -> Rules.inRange(ruleId(), (EAttribute) feature, min == null ? null : new BigDecimal(min),
					max == null ? null : new BigDecimal(max), severity, message);
			case UNIQUE -> Rules.uniqueBy(ruleId(), (EReference) feature, key, severity, message);
			};
		}
	}

	/** The rules declared on a class's own features, and any mistakes found. */
	public record Result(List<Declared> rules, List<String> problems) {
	}

	private static final Set<String> KEYS = Set.of("notBlank", "pattern", "min", "max", "uniqueBy", "severity",
			"message");
	private static final Map<String, Integer> SEVERITIES = Map.of("error", Diagnostic.ERROR, "warning",
			Diagnostic.WARNING, "info", Diagnostic.INFO);
	private static final Set<Class<?>> NUMBER_TYPES = Set.of(byte.class, short.class, int.class, long.class,
			float.class, double.class, Byte.class, Short.class, Integer.class, Long.class, Float.class,
			Double.class, BigDecimal.class, java.math.BigInteger.class);

	private ModelRules() {
	}

	/**
	 * A registry with a validator for each class of the packages that declares
	 * rules on its own features. Subclasses get their supertypes' rules from
	 * the registry, as usual.
	 *
	 * @throws IllegalArgumentException listing every mistake in the annotations
	 */
	public static ValidatorRegistry registry(EPackage... packages) {
		ValidatorRegistry registry = new ValidatorRegistry();
		List<String> problems = new ArrayList<>();
		for (EPackage ePackage : packages) {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					Result result = read(eClass);
					problems.addAll(result.problems());
					if (!result.rules().isEmpty()) {
						registry.register(ClassValidator.of(eClass,
								result.rules().stream().map(Declared::toRule).toArray(Rule[]::new)));
					}
				}
			}
		}
		if (!problems.isEmpty()) {
			throw new IllegalArgumentException(String.join("\n", problems));
		}
		return registry;
	}

	/** Reads the rules declared on the features a class defines itself. */
	public static Result read(EClass eClass) {
		List<Declared> rules = new ArrayList<>();
		List<String> problems = new ArrayList<>();
		for (EStructuralFeature feature : eClass.getEStructuralFeatures()) {
			EAnnotation annotation = feature.getEAnnotation(SOURCE);
			if (annotation != null) {
				read(feature, annotation.getDetails().map(), rules, problems);
			}
		}
		return new Result(List.copyOf(rules), List.copyOf(problems));
	}

	private static void read(EStructuralFeature feature, Map<String, String> details, List<Declared> rules,
			List<String> problems) {
		String where = feature.getEContainingClass().getName() + "." + feature.getName();
		for (String key : details.keySet()) {
			if (!KEYS.contains(key)) {
				problems.add(where + ": unknown validation key '" + key + "'. Known keys: " + String.join(", ",
						KEYS.stream().sorted().toList()) + ".");
			}
		}
		int severity = Diagnostic.ERROR;
		String severityText = trimmed(details.get("severity"));
		if (severityText != null) {
			Integer known = SEVERITIES.get(severityText.toLowerCase(Locale.ROOT));
			if (known == null) {
				problems.add(where + ": severity must be error, warning or info, not '" + severityText + "'.");
				return;
			}
			severity = known;
		}
		String message = details.get("message");

		String notBlank = trimmed(details.get("notBlank"));
		if (notBlank != null) {
			if (!"true".equalsIgnoreCase(notBlank) && !"false".equalsIgnoreCase(notBlank)) {
				problems.add(where + ": notBlank must be true or false, not '" + notBlank + "'.");
			} else if (Boolean.parseBoolean(notBlank)) {
				if (!(feature instanceof EAttribute) || feature.isMany()) {
					problems.add(where + ": notBlank applies only to single-valued attributes.");
				} else {
					rules.add(new Declared(Kind.NOT_BLANK, feature, severity, message, null, null, null, null));
				}
			}
		}

		String pattern = details.get("pattern");
		if (pattern != null) {
			if (!(feature instanceof EAttribute)) {
				problems.add(where + ": pattern applies only to attributes.");
			} else {
				try {
					Pattern.compile(pattern);
					rules.add(new Declared(Kind.PATTERN, feature, severity, message, pattern, null, null, null));
				} catch (PatternSyntaxException e) {
					problems.add(where + ": pattern is not a valid regular expression: " + e.getDescription()
							+ ".");
				}
			}
		}

		String min = trimmed(details.get("min"));
		String max = trimmed(details.get("max"));
		if (min != null || max != null) {
			if (!(feature instanceof EAttribute attribute) || !isNumeric(attribute.getEAttributeType())) {
				problems.add(where + ": min and max apply only to numeric attributes.");
			} else if (!isNumber(min) || !isNumber(max)) {
				problems.add(where + ": min and max must be numbers.");
			} else if (min != null && max != null && new BigDecimal(min).compareTo(new BigDecimal(max)) > 0) {
				problems.add(where + ": min " + min + " is greater than max " + max + ".");
			} else {
				rules.add(new Declared(Kind.RANGE, feature, severity, message, null, min, max, null));
			}
		}

		String uniqueBy = trimmed(details.get("uniqueBy"));
		if (uniqueBy != null) {
			if (!(feature instanceof EReference reference) || !feature.isMany()) {
				problems.add(where + ": uniqueBy applies only to many-valued references.");
			} else {
				EClass target = reference.getEReferenceType();
				EStructuralFeature key = target == null ? null : target.getEStructuralFeature(uniqueBy);
				if (!(key instanceof EAttribute attribute) || key.isMany()) {
					problems.add(where + ": uniqueBy must name a single-valued attribute of "
							+ (target == null ? "the referenced class" : target.getName()) + ", not '" + uniqueBy
							+ "'.");
				} else {
					rules.add(new Declared(Kind.UNIQUE, feature, severity, message, null, null, null, attribute));
				}
			}
		}
	}

	private static boolean isNumeric(EDataType type) {
		Class<?> instanceClass = type.getInstanceClass();
		return instanceClass != null && NUMBER_TYPES.contains(instanceClass);
	}

	private static boolean isNumber(String value) {
		if (value == null) {
			return true;
		}
		try {
			new BigDecimal(value);
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static String trimmed(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
