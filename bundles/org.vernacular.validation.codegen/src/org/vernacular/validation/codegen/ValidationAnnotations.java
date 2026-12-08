/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.validation.codegen;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenFeature;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * Reads validation constraints declared in an Ecore model.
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
 * <tr><td>{@code message}</td><td>any</td><td>a message pattern replacing the default; see {@code Rules}</td></tr>
 * </table>
 * <p>
 * Mistakes in annotations are reported as problems rather than generated.
 */
public final class ValidationAnnotations {

	/** The annotation source for Vernacular validation constraints. */
	public static final String SOURCE = "http://www.vernacular.org/validation";

	private static final Set<String> KEYS = Set.of("notBlank", "pattern", "min", "max", "uniqueBy", "severity",
			"message");
	private static final Map<String, String> SEVERITIES = Map.of("error", "ERROR", "warning", "WARNING", "info",
			"INFO");
	private static final Set<Class<?>> NUMBER_TYPES = Set.of(byte.class, short.class, int.class, long.class,
			float.class, double.class, Byte.class, Short.class, Integer.class, Long.class, Float.class,
			Double.class, BigDecimal.class, java.math.BigInteger.class);

	private ValidationAnnotations() {
	}

	/**
	 * The rules declared for a class's own features, and any mistakes found.
	 */
	public record Result(List<RuleSpec> rules, List<String> problems) {
	}

	/**
	 * Reads the rules declared on the features a class defines itself. Rules on
	 * inherited features belong to the supertype's validator.
	 */
	public static Result read(GenClass genClass) {
		List<RuleSpec> rules = new ArrayList<>();
		List<String> problems = new ArrayList<>();
		for (GenFeature genFeature : genClass.getGenFeatures()) {
			EStructuralFeature feature = genFeature.getEcoreFeature();
			EAnnotation annotation = feature.getEAnnotation(SOURCE);
			if (annotation != null) {
				read(genFeature, annotation.getDetails().map(), rules, problems);
			}
		}
		return new Result(List.copyOf(rules), List.copyOf(problems));
	}

	/**
	 * Returns just the rules for a class; used by the templates.
	 */
	public static List<RuleSpec> rules(GenClass genClass) {
		return read(genClass).rules();
	}

	private static void read(GenFeature genFeature, Map<String, String> details, List<RuleSpec> rules,
			List<String> problems) {
		EStructuralFeature feature = genFeature.getEcoreFeature();
		String where = feature.getEContainingClass().getName() + "." + feature.getName();
		for (String key : details.keySet()) {
			if (!KEYS.contains(key)) {
				problems.add(where + ": unknown validation key '" + key + "'. Known keys: " + String.join(", ",
						KEYS.stream().sorted().toList()) + ".");
			}
		}
		String severity = "ERROR";
		String severityText = trimmed(details.get("severity"));
		if (severityText != null) {
			severity = SEVERITIES.get(severityText.toLowerCase(Locale.ROOT));
			if (severity == null) {
				problems.add(where + ": severity must be error, warning or info, not '" + severityText + "'.");
				return;
			}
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
					rules.add(new RuleSpec(RuleSpec.Kind.NOT_BLANK, genFeature, severity, message, null, null, null,
							null));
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
					rules.add(new RuleSpec(RuleSpec.Kind.PATTERN, genFeature, severity, message, pattern, null, null,
							null));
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
				rules.add(new RuleSpec(RuleSpec.Kind.RANGE, genFeature, severity, message, null, min, max, null));
			}
		}

		String uniqueBy = trimmed(details.get("uniqueBy"));
		if (uniqueBy != null) {
			if (!(feature instanceof EReference) || !feature.isMany()) {
				problems.add(where + ": uniqueBy applies only to many-valued references.");
			} else {
				GenClass target = genFeature.getTypeGenClass();
				GenFeature key = null;
				if (target != null) {
					for (GenFeature candidate : target.getAllGenFeatures()) {
						if (candidate.getName().equals(uniqueBy)) {
							key = candidate;
						}
					}
				}
				if (key == null || !(key.getEcoreFeature() instanceof EAttribute) || key.getEcoreFeature().isMany()) {
					problems.add(where + ": uniqueBy must name a single-valued attribute of "
							+ (target == null ? "the referenced class" : target.getName()) + ", not '" + uniqueBy
							+ "'.");
				} else {
					rules.add(new RuleSpec(RuleSpec.Kind.UNIQUE, genFeature, severity, message, null, null, null,
							key));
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
