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
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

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
 * A feature with several rules can give one its own severity or message, as in
 * {@code pattern.message} or {@code min.severity}. {@code min} and {@code max}
 * are one rule, under either key.
 * <p>
 * On a class, each key without a dot names a rule, and its value is the
 * {@linkplain Condition condition} that each object must meet, such as
 * {@code authorKnown} with {@code author or anthology}. Details that start with
 * the rule's name say the rest of it: {@code authorKnown.message}, which is
 * required and whose {@code {0}} is the object's label,
 * {@code authorKnown.severity}, and {@code authorKnown.feature}, the feature the
 * problem is shown on. Conditions of rules can't read preferences: whether a
 * model is valid can't depend on who looks at it.
 * <p>
 * The validation code generator reads the same annotations; with
 * {@link #registry(EPackage...)}, a model works without generated code.
 */
public final class ModelRules {

	/** The annotation source for Vernacular validation constraints. */
	public static final String SOURCE = "http://www.humanfactor.com/vernacular/validation";

	/** The kinds of rule that can be declared in the model. */
	public enum Kind {
		NOT_BLANK("NotBlank"), PATTERN("Pattern"), RANGE("Range"), UNIQUE("Unique"), CONDITION("Condition");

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
	 * One rule declared on a feature, or on a class.
	 *
	 * @param eClass    the class whose objects the rule checks
	 * @param feature   the feature it is declared on; for
	 *                  {@link Kind#CONDITION} the one its problem is shown on, or
	 *                  {@code null}
	 * @param severity  a {@link Diagnostic} severity
	 * @param message   the message pattern, or {@code null} for the default
	 * @param pattern   for {@link Kind#PATTERN}
	 * @param min       for {@link Kind#RANGE}, or {@code null}
	 * @param max       for {@link Kind#RANGE}, or {@code null}
	 * @param key       for {@link Kind#UNIQUE}: the attribute that must be unique
	 * @param name      for {@link Kind#CONDITION}: the rule's name
	 * @param condition for {@link Kind#CONDITION}: what must hold
	 */
	public record Declared(Kind kind, EClass eClass, EStructuralFeature feature, int severity, String message,
			String pattern, String min, String max, EAttribute key, String name, Condition condition) {

		/**
		 * The rule's id: {@code <nsPrefix>.<Class>.<feature>.<kind>}, such as
		 * {@code library.Book.title.notBlank}, or for a condition
		 * {@code <nsPrefix>.<Class>.<name>}.
		 */
		public String ruleId() {
			String owner = eClass.getEPackage().getNsPrefix() + "." + eClass.getName() + ".";
			if (kind == Kind.CONDITION) {
				return owner + name;
			}
			return owner + feature.getName() + "." + Character.toLowerCase(kind.suffix().charAt(0))
					+ kind.suffix().substring(1);
		}

		/** The features the rule names or reads. */
		public Set<EStructuralFeature> features() {
			Set<EStructuralFeature> features = new LinkedHashSet<>();
			if (feature != null) {
				features.add(feature);
			}
			if (key != null) {
				features.add(key);
			}
			if (condition != null) {
				for (ModelPath path : condition.getPaths()) {
					for (ModelPath.Step step : path.steps()) {
						if (step instanceof ModelPath.FeatureStep on) {
							features.add(on.feature());
						} else if (step instanceof ModelPath.IncomingStep back) {
							features.add(back.reference());
						}
					}
				}
			}
			return features;
		}

		/** The rule itself. */
		public Rule<EObject> toRule() {
			return switch (kind) {
			case NOT_BLANK -> Rules.notBlank(ruleId(), (EAttribute) feature, severity, message);
			case PATTERN -> Rules.matches(ruleId(), (EAttribute) feature, Pattern.compile(pattern), severity, message);
			case RANGE -> Rules.inRange(ruleId(), (EAttribute) feature, min == null ? null : new BigDecimal(min),
					max == null ? null : new BigDecimal(max), severity, message);
			case UNIQUE -> Rules.uniqueBy(ruleId(), (EReference) feature, key, severity, message);
			case CONDITION -> Rules.holds(ruleId(), condition, feature, severity, message);
			};
		}
	}

	/** The rules declared on a class and its own features, and any mistakes found. */
	public record Result(List<Declared> rules, List<String> problems) {
	}

	private static final Set<String> KEYS = Set.of("notBlank", "pattern", "min", "max", "uniqueBy", "severity",
			"message");
	/** The feature keys that declare a rule, which can have a severity and message of its own. */
	private static final Set<String> FEATURE_RULES = Set.of("notBlank", "pattern", "min", "max", "uniqueBy");
	private static final List<String> CLASS_SETTINGS = List.of("message", "severity", "feature");
	private static final Pattern RULE_NAME = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*");
	private static final Pattern MESSAGE_ARGUMENT = Pattern.compile("\\{\\s*\\d+\\s*[,}]");
	private static final Map<String, Integer> SEVERITIES = Map.of("error", Diagnostic.ERROR, "warning",
			Diagnostic.WARNING, "info", Diagnostic.INFO);
	private static final Set<Class<?>> NUMBER_TYPES = Set.of(byte.class, short.class, int.class, long.class,
			float.class, double.class, Byte.class, Short.class, Integer.class, Long.class, Float.class,
			Double.class, BigDecimal.class, java.math.BigInteger.class);

	private ModelRules() {
	}

	/**
	 * A registry with a validator for each class of the packages that declares
	 * rules on itself or its own features. Subclasses get their supertypes' rules
	 * from the registry, as usual.
	 *
	 * @throws IllegalArgumentException listing every mistake in the annotations
	 */
	public static ValidatorRegistry registry(EPackage... packages) {
		List<EClass> classes = new ArrayList<>();
		for (EPackage ePackage : packages) {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					classes.add(eClass);
				}
			}
		}
		List<String> problems = new ArrayList<>();
		ValidatorRegistry registry = registry(classes, rule -> true, problems::add);
		if (!problems.isEmpty()) {
			throw new IllegalArgumentException(String.join("\n", problems));
		}
		return registry;
	}

	/**
	 * A registry with the rules that some classes declare, for tools that show a
	 * model whose rules are being written: a rule with a mistake is left out, and
	 * the others still run.
	 *
	 * @param included which rules to run
	 * @param mistakes is told each mistake in the annotations
	 */
	public static ValidatorRegistry registry(Collection<EClass> classes, Predicate<Declared> included,
			Consumer<String> mistakes) {
		ValidatorRegistry registry = new ValidatorRegistry();
		for (EClass eClass : classes) {
			Result result = read(eClass);
			result.problems().forEach(mistakes);
			@SuppressWarnings("unchecked")
			Rule<EObject>[] rules = result.rules().stream().filter(included).map(Declared::toRule)
					.toArray(Rule[]::new);
			if (rules.length > 0) {
				registry.register(ClassValidator.of(eClass, rules));
			}
		}
		return registry;
	}

	/**
	 * Reads the rules declared on the features a class defines itself, then those
	 * on the class. A rule with a mistake is left out.
	 */
	public static Result read(EClass eClass) {
		List<Declared> rules = new ArrayList<>();
		List<String> problems = new ArrayList<>();
		for (EStructuralFeature feature : eClass.getEStructuralFeatures()) {
			EAnnotation annotation = feature.getEAnnotation(SOURCE);
			if (annotation != null) {
				readFeature(feature, new Details(eClass.getName() + "." + feature.getName(), annotation, problems), rules);
			}
		}
		EAnnotation annotation = eClass.getEAnnotation(SOURCE);
		if (annotation != null) {
			readClass(eClass, new Details(eClass.getName(), annotation, problems), rules);
		}
		return new Result(List.copyOf(rules), List.copyOf(problems));
	}

	/**
	 * Reads the rules that an annotation with some details would declare on a
	 * class or a feature, whatever it declares now, for tools that edit them.
	 */
	public static Result read(ENamedElement element, Map<String, String> details) {
		List<Declared> rules = new ArrayList<>();
		List<String> problems = new ArrayList<>();
		if (element instanceof EClass eClass) {
			readClass(eClass, new Details(eClass.getName(), details, problems), rules);
		} else if (element instanceof EStructuralFeature feature) {
			readFeature(feature,
					new Details(feature.getEContainingClass().getName() + "." + feature.getName(), details, problems), rules);
		}
		return new Result(List.copyOf(rules), List.copyOf(problems));
	}

	/** What stops one rule from being read. */
	private static final class Mistake extends RuntimeException {
		private static final long serialVersionUID = 1L;

		Mistake(String message) {
			super(message, null, false, false);
		}
	}

	/** An annotation's details, in order, and where to report mistakes in them. */
	private static final class Details {
		final String where;
		final Map<String, String> values = new LinkedHashMap<>();
		private final List<String> problems;

		Details(String where, EAnnotation annotation, List<String> problems) {
			this(where, Map.of(), problems);
			// The list, since its map isn't in order.
			annotation.getDetails().forEach(detail -> values.put(detail.getKey(), detail.getValue()));
		}

		Details(String where, Map<String, String> details, List<String> problems) {
			this.where = where;
			this.problems = problems;
			values.putAll(details);
		}

		String get(String key) {
			return values.get(key);
		}

		String trimmed(String key) {
			String value = values.get(key);
			return value == null || value.isBlank() ? null : value.trim();
		}

		/** Reads one rule, reporting the mistake that stops it, if any. */
		void read(Runnable rule) {
			try {
				rule.run();
			} catch (Mistake e) {
				String problem = where + e.getMessage();
				if (!problems.contains(problem)) { // a severity or message that several rules share
					problems.add(problem);
				}
			}
		}

		/** What one rule says of itself under any of its keys, else what all of them share, or {@code null}. */
		private String keyOf(String setting, String... rule) {
			String own = null;
			for (String key : rule) {
				String candidate = key + "." + setting;
				if (trimmed(candidate) == null) {
					continue;
				}
				if (own != null && !get(own).equals(get(candidate))) {
					throw new Mistake(": " + own + " and " + candidate + " are about one rule, and differ.");
				}
				own = candidate;
			}
			return own != null ? own : setting;
		}

		int severity(String... rule) {
			String key = keyOf("severity", rule);
			String text = trimmed(key);
			if (text == null) {
				return Diagnostic.ERROR;
			}
			Integer known = SEVERITIES.get(text.toLowerCase(Locale.ROOT));
			if (known == null) {
				throw new Mistake(": " + key + " must be error, warning or info, not '" + text + "'.");
			}
			return known;
		}

		String message(String... rule) {
			String key = keyOf("message", rule);
			String text = trimmed(key) == null ? null : get(key);
			if (text != null && !isMessage(text)) {
				throw new Mistake(": " + key + " '" + text
						+ "' has a '{' that no number follows; its arguments are {0} and so on.");
			}
			return text;
		}
	}

	/** Whether each brace that opens outside quotes starts a numbered argument, and ends. */
	private static boolean isMessage(String text) {
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\'') {
				int end = text.indexOf('\'', i + 1);
				if (end < 0) {
					return true;
				}
				i = end;
			} else if (c == '{') {
				Matcher argument = MESSAGE_ARGUMENT.matcher(text).region(i, text.length());
				int end = text.indexOf('}', i);
				if (!argument.lookingAt() || end < 0) {
					return false;
				}
				i = end;
			}
		}
		return true;
	}

	private static void readClass(EClass eClass, Details details, List<Declared> rules) {
		for (String key : details.values.keySet()) {
			int dot = key.indexOf('.');
			if (dot < 0) {
				details.read(() -> rules.add(condition(eClass, key, details)));
				continue;
			}
			String name = key.substring(0, dot);
			String setting = key.substring(dot + 1);
			if (!CLASS_SETTINGS.contains(setting)) {
				details.problems.add(details.where + "." + name + ": unknown setting '" + setting
						+ "'. A rule's settings: " + String.join(", ", CLASS_SETTINGS) + ".");
			} else if (!details.values.containsKey(name)) {
				details.problems.add(details.where + "." + name + ": there is no rule '" + name + "' for " + key + ".");
			}
		}
	}

	private static Declared condition(EClass eClass, String name, Details details) {
		if (CLASS_SETTINGS.contains(name)) {
			throw new Mistake(": '" + name + "' on a class needs its rule's name first, as in 'known." + name + "'.");
		}
		if (!RULE_NAME.matcher(name).matches()) {
			throw new Mistake(": '" + name + "' can't be a rule's name; use letters, digits and '_'.");
		}
		Condition condition;
		try {
			condition = Condition.parse(eClass, details.get(name) == null ? "" : details.get(name));
		} catch (IllegalArgumentException e) {
			throw new Mistake("." + name + ": " + e.getMessage() + ".");
		}
		String on = details.trimmed(name + ".feature");
		EStructuralFeature feature = on == null ? null : eClass.getEStructuralFeature(on);
		if (on != null && feature == null) {
			throw new Mistake("." + name + ": " + eClass.getName() + " has no feature '" + on + "' to show the problem on.");
		}
		if (details.trimmed(name + ".message") == null) {
			throw new Mistake("." + name + ": needs " + name + ".message, to say what to do about it.");
		}
		return new Declared(Kind.CONDITION, eClass, feature, details.severity(name), details.message(name), null, null,
				null, null, name, condition);
	}

	private static void readFeature(EStructuralFeature feature, Details details, List<Declared> rules) {
		for (String key : details.values.keySet()) {
			int dot = key.indexOf('.');
			String rule = dot < 0 ? key : key.substring(0, dot);
			String setting = dot < 0 ? null : key.substring(dot + 1);
			if (setting == null ? !KEYS.contains(key)
					: !FEATURE_RULES.contains(rule) || !setting.equals("severity") && !setting.equals("message")) {
				details.problems.add(details.where + ": unknown validation key '" + key + "'. Known keys: "
						+ String.join(", ", KEYS.stream().sorted().toList()) + ".");
			} else if (setting != null && !details.values.containsKey(rule)) {
				details.problems.add(details.where + ": there is no " + rule + " for " + key + ".");
			}
		}
		if (details.trimmed("notBlank") != null) {
			details.read(() -> notBlank(feature, details, rules));
		}
		if (details.get("pattern") != null) {
			details.read(() -> pattern(feature, details, rules));
		}
		if (details.trimmed("min") != null || details.trimmed("max") != null) {
			details.read(() -> range(feature, details, rules));
		}
		if (details.trimmed("uniqueBy") != null) {
			details.read(() -> unique(feature, details, rules));
		}
	}

	private static Declared onFeature(Kind kind, EStructuralFeature feature, Details details, String pattern, String min,
			String max, EAttribute key, String... rule) {
		return new Declared(kind, feature.getEContainingClass(), feature, details.severity(rule), details.message(rule),
				pattern, min, max, key, null, null);
	}

	private static void notBlank(EStructuralFeature feature, Details details, List<Declared> rules) {
		String notBlank = details.trimmed("notBlank");
		if (!"true".equalsIgnoreCase(notBlank) && !"false".equalsIgnoreCase(notBlank)) {
			throw new Mistake(": notBlank must be true or false, not '" + notBlank + "'.");
		}
		if (Boolean.parseBoolean(notBlank)) {
			if (!(feature instanceof EAttribute) || feature.isMany()) {
				throw new Mistake(": notBlank applies only to single-valued attributes.");
			}
			rules.add(onFeature(Kind.NOT_BLANK, feature, details, null, null, null, null, "notBlank"));
		}
	}

	private static void pattern(EStructuralFeature feature, Details details, List<Declared> rules) {
		String pattern = details.get("pattern");
		if (!(feature instanceof EAttribute)) {
			throw new Mistake(": pattern applies only to attributes.");
		}
		try {
			Pattern.compile(pattern);
		} catch (PatternSyntaxException e) {
			throw new Mistake(": pattern is not a valid regular expression: " + e.getDescription() + ".");
		}
		rules.add(onFeature(Kind.PATTERN, feature, details, pattern, null, null, null, "pattern"));
	}

	private static void range(EStructuralFeature feature, Details details, List<Declared> rules) {
		String min = details.trimmed("min");
		String max = details.trimmed("max");
		if (!(feature instanceof EAttribute attribute) || !isNumeric(attribute.getEAttributeType())) {
			throw new Mistake(": min and max apply only to numeric attributes.");
		}
		if (!isNumber(min) || !isNumber(max)) {
			throw new Mistake(": min and max must be numbers.");
		}
		if (min != null && max != null && new BigDecimal(min).compareTo(new BigDecimal(max)) > 0) {
			throw new Mistake(": min " + min + " is greater than max " + max + ".");
		}
		rules.add(onFeature(Kind.RANGE, feature, details, null, min, max, null, "min", "max"));
	}

	private static void unique(EStructuralFeature feature, Details details, List<Declared> rules) {
		String uniqueBy = details.trimmed("uniqueBy");
		if (!(feature instanceof EReference reference) || !feature.isMany()) {
			throw new Mistake(": uniqueBy applies only to many-valued references.");
		}
		EClass target = reference.getEReferenceType();
		EStructuralFeature key = target == null ? null : target.getEStructuralFeature(uniqueBy);
		if (!(key instanceof EAttribute attribute) || key.isMany()) {
			throw new Mistake(": uniqueBy must name a single-valued attribute of "
					+ (target == null ? "the referenced class" : target.getName()) + ", not '" + uniqueBy + "'.");
		}
		rules.add(onFeature(Kind.UNIQUE, feature, details, null, null, null, attribute, "uniqueBy"));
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
}
