/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.find;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.FeatureStep;
import com.humanfactor.emf.vernacular.expression.path.ModelPath.Step;

/**
 * A search written as an OCL query for a shared model's server, which runs it
 * with {@code self} as the scope and CDO's OCL operations
 * ({@code cdoAllProperContents}, {@code cdoMatches}).
 * <p>
 * The query finds at least every object in the scope that could match, though
 * not the scope itself, and the {@link Finder} checks each one as it would in
 * a local search:
 * <ul>
 * <li>Text is matched on the server against each object's text attributes
 * only; labels and other values, such as numbers and enumerations, can't be
 * computed there. {@link #exact()} is {@code false}.</li>
 * <li>A condition is written in OCL where it can be. A part that can't, such
 * as a {@code ^} or {@code *} step or a derived feature, is left for the finder
 * to check, so the server finds more objects than match and
 * {@link #exact()} is {@code false}. Preferences are read here and written as
 * {@code true} or {@code false}.</li>
 * </ul>
 *
 * @param expression the OCL expression
 * @param parameters the values of the variables it names
 * @param exact      whether every object that matches is among those the
 *                   expression finds, and only those
 * @param text       whether the search is for text
 */
public record OclSearch(String expression, Map<String, Object> parameters, boolean exact, boolean text) {

	/** The variable holding a text search's pattern. */
	public static final String PATTERN = "vernacularPattern";

	private static final Set<String> RESERVED = Set.of("and", "attr", "body", "context", "def", "derive", "else",
			"endif", "endpackage", "false", "if", "implies", "in", "init", "inv", "invalid", "let", "not", "null",
			"oper", "or", "package", "post", "pre", "self", "static", "then", "true", "xor", "OclInvalid",
			"OclVoid", "Bag", "Set", "Sequence", "OrderedSet", "Collection", "Tuple");

	public OclSearch {
		Objects.requireNonNull(expression, "expression");
		parameters = Map.copyOf(parameters);
	}

	/**
	 * Writes a search of {@code scope} as an OCL query.
	 *
	 * @return the query, or {@code null} for a search that can't be written in
	 *         OCL at all, such as one {@linkplain FindQuery#matching matching} in
	 *         code, or a condition for none of the scope's classes
	 */
	public static OclSearch of(EObject scope, FindQuery query) {
		Objects.requireNonNull(scope, "scope");
		Objects.requireNonNull(query, "query");
		if (query.getText() != null) {
			String pattern = "(?isu).*" + Pattern.quote(query.getText()) + ".*";
			return new OclSearch("self.cdoAllProperContents(ecore::EObject)->select(o | o.cdoMatches(" + PATTERN
					+ "))", Map.of(PATTERN, pattern), false, true);
		}
		if (query.getConditionText() == null) {
			return null;
		}
		return condition(scope, query.getConditionText());
	}

	private static OclSearch condition(EObject scope, String text) {
		List<String> clauses = new ArrayList<>();
		List<String> kinds = new ArrayList<>();
		boolean exact = true;
		boolean applies = false;
		for (EClass eClass : classes(scope)) {
			String type = name(eClass);
			if (type == null) {
				// A class OCL can't name is left for the finder to check.
				exact = false;
				continue;
			}
			kinds.add("o.oclIsTypeOf(" + type + ")");
			try {
				Preferences.condition(eClass, text);
			} catch (IllegalArgumentException e) {
				continue;
			}
			applies = true;
			Ocl ocl = new Writer().condition(eClass, text, "x");
			exact &= ocl.exact;
			clauses.add("(o.oclIsTypeOf(" + type + ") and (let x : " + type + " = o.oclAsType(" + type + ") in "
					+ ocl.expression + "))");
		}
		if (!applies) {
			return null;
		}
		// Objects of classes OCL can't name, or that aren't known here, such as
		// subclasses from another package, are left for the finder to check.
		clauses.add(kinds.isEmpty() ? "true" : "not (" + String.join(" or ", kinds) + ")");
		return new OclSearch("self.cdoAllProperContents(ecore::EObject)->select(o | " + String.join(" or ", clauses)
				+ ")", Map.of(), exact, false);
	}

	/** The classes whose objects the scope can contain, and its own. */
	private static List<EClass> classes(EObject scope) {
		Set<EPackage> packages = new LinkedHashSet<>();
		List<EPackage> queue = new ArrayList<>();
		queue.add(scope.eClass().getEPackage());
		while (!queue.isEmpty()) {
			EPackage ePackage = queue.remove(0);
			if (ePackage == null || ePackage == EcorePackage.eINSTANCE || !packages.add(ePackage)) {
				continue;
			}
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					for (EReference reference : eClass.getEAllReferences()) {
						queue.add(reference.getEReferenceType().getEPackage());
					}
					for (EClass superType : eClass.getEAllSuperTypes()) {
						queue.add(superType.getEPackage());
					}
				}
			}
		}
		List<EClass> classes = new ArrayList<>();
		for (EPackage ePackage : packages) {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass && !eClass.isAbstract() && !eClass.isInterface()) {
					classes.add(eClass);
				}
			}
		}
		return classes;
	}

	/** A classifier's qualified OCL name, or {@code null} if OCL can't name it. */
	private static String name(EClassifier classifier) {
		List<String> parts = new ArrayList<>();
		if (!identifier(classifier.getName())) {
			return null;
		}
		parts.add(classifier.getName());
		for (EPackage ePackage = classifier.getEPackage(); ePackage != null; ePackage = ePackage.getESuperPackage()) {
			if (!identifier(ePackage.getName())) {
				return null;
			}
			parts.add(0, ePackage.getName());
		}
		return String.join("::", parts);
	}

	private static boolean identifier(String name) {
		return name != null && name.matches("[A-Za-z_][A-Za-z0-9_]*") && !RESERVED.contains(name);
	}

	/** An OCL expression, and whether it's true exactly when the condition is. */
	private record Ocl(String expression, boolean exact) {

		static final Ocl ANY = new Ocl("true", false);
	}

	/** Writes one condition, naming its variables in turn. */
	private static final class Writer {

		private int variables;

		private String variable() {
			return "v" + ++variables;
		}

		/** Mirrors {@link Condition#parse}. */
		Ocl condition(EClass eClass, String text, String self) {
			String source = text.strip();
			try {
				if (!source.startsWith("any ")) {
					Ocl combined = combine(eClass, source, " or ", self);
					if (combined == null) {
						combined = combine(eClass, source, " and ", self);
					}
					if (combined != null) {
						return combined;
					}
				}
				if (source.startsWith("$") || source.startsWith("not $") || source.startsWith("no $")) {
					return new Ocl(String.valueOf(Preferences.condition(eClass, source).test(null)), true);
				}
				if (source.startsWith("any ")) {
					int colon = source.indexOf(':');
					ModelPath path = ModelPath.parse(eClass, source.substring(4, colon).strip());
					EClass type = ((EReference) ((FeatureStep) path.last()).feature()).getEReferenceType();
					String values = values(path, self);
					String each = variable();
					Ocl inner = condition(type, source.substring(colon + 1), each);
					if (values == null) {
						return Ocl.ANY;
					}
					return new Ocl(values + "->exists(" + each + " | " + inner.expression + ")", inner.exact);
				}
				int equals = source.indexOf('=');
				if (equals < 0 && (source.startsWith("no ") || source.startsWith("not "))) {
					ModelPath path = ModelPath.parse(eClass, source.substring(source.indexOf(' ') + 1).strip());
					Ocl holds = holds(path, self);
					return holds.exact ? new Ocl("not (" + holds.expression + ")", true) : Ocl.ANY;
				}
				if (equals >= 0) {
					boolean negated = source.startsWith("not ");
					ModelPath path = ModelPath.parse(eClass, source.substring(negated ? 4 : 0, equals).strip());
					String literal = literal(((FeatureStep) path.last()).feature(), source.substring(equals + 1).strip());
					String values = values(path, self);
					if (values == null || literal == null) {
						return Ocl.ANY;
					}
					String each = variable();
					String equal = values + "->exists(" + each + " | " + each + " = " + literal + ")";
					return new Ocl(negated ? "not (" + equal + ")" : equal, true);
				}
				return holds(ModelPath.parse(eClass, source), self);
			} catch (RuntimeException e) {
				// What Condition.parse accepts but this can't follow is left for
				// the finder to check.
				return Ocl.ANY;
			}
		}

		private Ocl combine(EClass eClass, String source, String word, String self) {
			String[] parts = source.split(Pattern.quote(word));
			if (parts.length < 2) {
				return null;
			}
			List<String> expressions = new ArrayList<>();
			boolean exact = true;
			for (String part : parts) {
				Ocl ocl = condition(eClass, part, self);
				expressions.add("(" + ocl.expression + ")");
				exact &= ocl.exact;
			}
			return new Ocl(String.join(word, expressions), exact);
		}

		/** Whether a path reaches a value that is set, as Condition.isSet says. */
		private Ocl holds(ModelPath path, String self) {
			String values = values(path, self);
			if (values == null) {
				return Ocl.ANY;
			}
			EStructuralFeature feature = ((FeatureStep) path.last()).feature();
			if (feature instanceof EReference || feature.getEType() instanceof EEnum) {
				return new Ocl(values + "->notEmpty()", true);
			}
			Class<?> type = feature.getEType().getInstanceClass();
			String each = variable();
			if (type == boolean.class || type == Boolean.class) {
				return new Ocl(values + "->exists(" + each + " | " + each + " = true)", true);
			}
			if (type == String.class) {
				// Blank text isn't set, which OCL can't tell from other text.
				return new Ocl(values + "->exists(" + each + " | " + each + ".size() > 0)", false);
			}
			if (type != null && (type.isPrimitive() && type != char.class || Number.class.isAssignableFrom(type)
					|| type == BigInteger.class || type == BigDecimal.class)) {
				return new Ocl(values + "->exists(" + each + " | " + each + " <> 0)", false);
			}
			return new Ocl(values + "->notEmpty()", false);
		}

		/**
		 * The values a path reaches, as an OCL collection without nulls, or
		 * {@code null} if the server can't follow it.
		 */
		private String values(ModelPath path, String self) {
			StringBuilder values = new StringBuilder("Set{" + self + "}");
			for (Step step : path.steps()) {
				if (!(step instanceof FeatureStep feature) || feature.repeated() || !stored(feature.feature())) {
					return null;
				}
				String each = variable();
				values.append("->collect(").append(each).append(" | ").append(each).append('.')
						.append(feature.feature().getName()).append(")->select(").append(each).append(" | not ")
						.append(each).append(".oclIsUndefined())");
			}
			return values.toString();
		}

		/** Whether the server has a feature's values. */
		private static boolean stored(EStructuralFeature feature) {
			return !feature.isDerived() && !feature.isTransient() && !feature.isVolatile()
					&& identifier(feature.getName());
		}

		/** An enumeration's or a boolean's literal in OCL, or {@code null}. */
		private static String literal(EStructuralFeature feature, String literal) {
			if (feature instanceof EAttribute attribute && attribute.getEAttributeType() instanceof EEnum eEnum) {
				EEnumLiteral found = eEnum.getEEnumLiteral(literal);
				if (found == null) {
					found = eEnum.getEEnumLiteralByLiteral(literal);
				}
				String type = name(eEnum);
				return found == null || type == null || !identifier(found.getName()) ? null
						: type + "::" + found.getName();
			}
			return literal.equals("true") || literal.equals("false") ? literal : null;
		}
	}
}
