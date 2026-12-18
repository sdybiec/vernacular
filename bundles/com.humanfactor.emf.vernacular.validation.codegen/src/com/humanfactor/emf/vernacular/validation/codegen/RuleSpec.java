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

import java.util.Objects;

import org.eclipse.emf.codegen.ecore.genmodel.GenFeature;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;

/**
 * One rule to generate from a model annotation: a factory method on the class's
 * validator that returns a ready-made rule from {@code com.humanfactor.emf.vernacular.validation.Rules}.
 */
public final class RuleSpec {

	/** The kinds of rule that can be declared in the model. */
	public enum Kind {
		NOT_BLANK("NotBlank"), PATTERN("Pattern"), RANGE("Range"), UNIQUE("Unique");

		private final String suffix;

		Kind(String suffix) {
			this.suffix = suffix;
		}

		/** Returns the name part used in rule ids and method names. */
		public String suffix() {
			return suffix;
		}
	}

	private final Kind kind;
	private final GenFeature feature;
	private final String severity;
	private final String message;
	private final String pattern;
	private final String min;
	private final String max;
	private final GenFeature key;

	RuleSpec(Kind kind, GenFeature feature, String severity, String message, String pattern, String min,
			String max, GenFeature key) {
		this.kind = Objects.requireNonNull(kind);
		this.feature = Objects.requireNonNull(feature);
		this.severity = Objects.requireNonNull(severity);
		this.message = message;
		this.pattern = pattern;
		this.min = min;
		this.max = max;
		this.key = key;
	}

	public Kind getKind() {
		return kind;
	}

	public GenFeature getFeature() {
		return feature;
	}

	/**
	 * Returns the rule id: {@code <nsPrefix>.<Class>.<feature>.<kind>}, for example
	 * {@code library.Book.title.notBlank}.
	 */
	public String getRuleId() {
		String kindName = Character.toLowerCase(kind.suffix().charAt(0)) + kind.suffix().substring(1);
		return feature.getGenPackage().getNSName() + "." + feature.getGenClass().getName() + "."
				+ feature.getName() + "." + kindName;
	}

	/**
	 * Returns the name of the factory method, for example
	 * {@code createTitleNotBlankRule}.
	 */
	public String getMethodName() {
		return "create" + feature.getCapName() + kind.suffix() + "Rule";
	}

	/**
	 * Returns a sentence for the method's Javadoc.
	 */
	public String getDescription() {
		String name = feature.getFormattedName();
		return switch (kind) {
		case NOT_BLANK -> "Requires " + name + " to have a value.";
		case PATTERN -> "Requires " + name + " to match <code>" + html(pattern) + "</code>.";
		case RANGE -> "Requires " + name + " to be " + rangeText() + ".";
		case UNIQUE -> "Requires each " + key.getFormattedName() + " in " + name + " to be unique.";
		};
	}

	/**
	 * Returns the Java expression that creates the rule. Call it while generating,
	 * so that {@code genModel} adds the needed imports.
	 */
	public String getExpression(GenModel genModel) {
		String rules = genModel.getImportedName("com.humanfactor.emf.vernacular.validation.Rules");
		String severityExpression = genModel.getImportedName("org.eclipse.emf.common.util.Diagnostic") + "."
				+ severity;
		String messageExpression = message == null ? "null" : JavaLiterals.string(message);
		String id = JavaLiterals.string(getRuleId());
		String accessor = feature.getQualifiedFeatureAccessor();
		return switch (kind) {
		case NOT_BLANK -> rules + ".notBlank(" + id + ", " + accessor + ", " + severityExpression + ", "
				+ messageExpression + ")";
		case PATTERN -> rules + ".matches(" + id + ", " + accessor + ", "
				+ genModel.getImportedName("java.util.regex.Pattern") + ".compile(" + JavaLiterals.string(pattern)
				+ "), " + severityExpression + ", " + messageExpression + ")";
		case RANGE -> rules + ".inRange(" + id + ", " + accessor + ", " + number(genModel, min) + ", "
				+ number(genModel, max) + ", " + severityExpression + ", " + messageExpression + ")";
		case UNIQUE -> rules + ".uniqueBy(" + id + ", " + accessor + ", " + key.getQualifiedFeatureAccessor()
				+ ", " + severityExpression + ", " + messageExpression + ")";
		};
	}

	private String rangeText() {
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

	private static String html(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("*/", "*&#47;");
	}
}
