/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen;

import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenFeature;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.common.util.Diagnostic;

import com.humanfactor.emf.vernacular.validation.ModelRules;

/**
 * One rule to generate from a model annotation: a factory method on the class's
 * validator that returns a ready-made rule from {@code com.humanfactor.emf.vernacular.validation.Rules}.
 */
public final class RuleSpec {

	private static final Map<Integer, String> SEVERITIES = Map.of(Diagnostic.ERROR, "ERROR", Diagnostic.WARNING,
			"WARNING", Diagnostic.INFO, "INFO");

	private final GenClass genClass;
	private final ModelRules.Declared declared;
	private final GenFeature feature;
	private final GenFeature key;
	private final String methodName;

	/**
	 * @param feature the rule's feature; {@code null} for a condition on the whole object
	 * @param key     for a unique rule: the attribute that must be unique
	 */
	RuleSpec(GenClass genClass, ModelRules.Declared declared, GenFeature feature, GenFeature key, String methodName) {
		this.genClass = Objects.requireNonNull(genClass);
		this.declared = Objects.requireNonNull(declared);
		this.feature = feature;
		this.key = key;
		this.methodName = Objects.requireNonNull(methodName);
	}

	/**
	 * Returns the rule id: {@code <nsPrefix>.<Class>.<feature>.<kind>}, for example
	 * {@code library.Book.title.notBlank}, or {@code <nsPrefix>.<Class>.<name>} for a condition.
	 */
	public String getRuleId() {
		return declared.ruleId();
	}

	/**
	 * Returns the name of the factory method, for example
	 * {@code createTitleNotBlankRule}, or {@code createAuthorKnownConditionRule} for
	 * the condition {@code authorKnown}.
	 */
	public String getMethodName() {
		return methodName;
	}

	/**
	 * Returns a sentence for the method's Javadoc.
	 */
	public String getDescription() {
		return switch (declared.kind()) {
		case NOT_BLANK -> "Requires " + feature.getFormattedName() + " to have a value.";
		case PATTERN -> "Requires " + feature.getFormattedName() + " to match <code>" + html(declared.pattern())
				+ "</code>.";
		case RANGE -> "Requires " + feature.getFormattedName() + " to be " + rangeText() + ".";
		case UNIQUE -> "Requires each " + key.getFormattedName() + " in " + feature.getFormattedName()
				+ " to be unique.";
		case CONDITION -> "Requires <code>" + html(declared.condition().getSource()) + "</code>.";
		};
	}

	/**
	 * Returns the Java expression that creates the rule. Call it while generating,
	 * so that {@code genModel} adds the needed imports.
	 */
	public String getExpression(GenModel genModel) {
		String rules = genModel.getImportedName("com.humanfactor.emf.vernacular.validation.Rules");
		String severity = genModel.getImportedName("org.eclipse.emf.common.util.Diagnostic") + "."
				+ SEVERITIES.get(declared.severity());
		String message = declared.message() == null ? "null" : JavaLiterals.string(declared.message());
		String id = JavaLiterals.string(getRuleId());
		String accessor = feature == null ? "null" : feature.getQualifiedFeatureAccessor();
		return switch (declared.kind()) {
		case NOT_BLANK -> rules + ".notBlank(" + id + ", " + accessor + ", " + severity + ", " + message + ")";
		case PATTERN -> rules + ".matches(" + id + ", " + accessor + ", "
				+ genModel.getImportedName("java.util.regex.Pattern") + ".compile("
				+ JavaLiterals.string(declared.pattern()) + "), " + severity + ", " + message + ")";
		case RANGE -> rules + ".inRange(" + id + ", " + accessor + ", " + number(genModel, declared.min()) + ", "
				+ number(genModel, declared.max()) + ", " + severity + ", " + message + ")";
		case UNIQUE -> rules + ".uniqueBy(" + id + ", " + accessor + ", " + key.getQualifiedFeatureAccessor() + ", "
				+ severity + ", " + message + ")";
		case CONDITION -> rules + ".holds(" + id + ", "
				+ genModel.getImportedName("com.humanfactor.emf.vernacular.expression.Condition") + ".parse("
				+ genClass.getQualifiedClassifierAccessor() + ", "
				+ JavaLiterals.string(declared.condition().getSource()) + "), " + accessor + ", " + severity + ", "
				+ message + ")";
		};
	}

	private String rangeText() {
		String min = declared.min();
		String max = declared.max();
		if (min != null && max != null) {
			return "between " + min + " and " + max;
		}
		return min != null ? "at least " + min : "at most " + max;
	}

	private static String number(GenModel genModel, String value) {
		if (value == null) {
			return "null";
		}
		return "new " + genModel.getImportedName("java.math.BigDecimal") + "(" + JavaLiterals.string(value) + ")";
	}

	/** Text for a comment: on one line, with nothing that ends it, starts a tag or is a Unicode escape to Java. */
	private static String html(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("*/", "*&#47;")
				.replace("@", "&#64;").replace("\\u", "&#92;u").replaceAll("\\s*\\R\\s*", " ");
	}
}
