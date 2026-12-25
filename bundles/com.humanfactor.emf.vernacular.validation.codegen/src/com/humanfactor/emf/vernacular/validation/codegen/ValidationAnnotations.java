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


import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenFeature;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.validation.ModelRules;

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
 * On a class, each detail without a dot is a rule across features: its name, and the condition every object must meet,
 * with {@code <name>.message}, {@code <name>.severity} and {@code <name>.feature}. See {@link ModelRules}.
 * <p>
 * Mistakes in annotations are reported as problems rather than generated.
 */
public final class ValidationAnnotations {

	/** The annotation source for Vernacular validation constraints. */
	public static final String SOURCE = ModelRules.SOURCE;

	private ValidationAnnotations() {
	}

	/**
	 * The rules declared for a class and its own features, and any mistakes found.
	 */
	public record Result(List<RuleSpec> rules, List<String> problems) {
	}

	/**
	 * Reads the rules declared on a class and the features it defines itself.
	 * Inherited rules belong to the supertype's validator. The annotations
	 * are read by {@link ModelRules}, as at run time.
	 */
	public static Result read(GenClass genClass) {
		ModelRules.Result declared = ModelRules.read(genClass.getEcoreClass());
		List<RuleSpec> rules = new ArrayList<>();
		List<String> problems = new ArrayList<>(declared.problems());
		Set<String> methods = new HashSet<>();
		for (ModelRules.Declared rule : declared.rules()) {
			GenFeature feature = rule.feature() == null ? null
					: genFeature(genClass.getAllGenFeatures(), rule.feature());
			GenFeature key = rule.key() == null ? null
					: genFeature(feature.getTypeGenClass().getAllGenFeatures(), rule.key());
			rules.add(new RuleSpec(genClass, rule, feature, key, methodName(rule, feature, methods)));
		}
		return new Result(List.copyOf(rules), List.copyOf(problems));
	}

	/** A name for the rule's method that no earlier rule of the class has, as {@code known} and {@code Known} would. */
	private static String methodName(ModelRules.Declared rule, GenFeature feature, Set<String> taken) {
		String subject = rule.kind() == ModelRules.Kind.CONDITION ? identifier(rule.name()) : feature.getCapName();
		String name = "create" + subject + rule.kind().suffix() + "Rule";
		String unique = name;
		for (int i = 2; !taken.add(unique); i++) {
			unique = name + i;
		}
		return unique;
	}

	/** A condition's name as part of a Java name: some of its digits, such as a superscript, can't be. */
	private static String identifier(String name) {
		StringBuilder result = new StringBuilder();
		name.codePoints().map(c -> Character.isJavaIdentifierPart(c) ? c : '_').forEach(result::appendCodePoint);
		int first = result.codePointAt(0);
		return new StringBuilder().appendCodePoint(Character.toUpperCase(first))
				.append(result.substring(Character.charCount(first))).toString();
	}

	private static GenFeature genFeature(List<GenFeature> candidates, EStructuralFeature feature) {
		for (GenFeature candidate : candidates) {
			if (candidate.getEcoreFeature() == feature) {
				return candidate;
			}
		}
		throw new IllegalStateException("No GenFeature for " + feature.getName());
	}

	/**
	 * Returns just the rules for a class; used by the templates.
	 */
	public static List<RuleSpec> rules(GenClass genClass) {
		return read(genClass).rules();
	}
}
