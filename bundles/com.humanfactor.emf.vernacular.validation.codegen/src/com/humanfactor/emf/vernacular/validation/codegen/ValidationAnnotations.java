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
import java.util.List;
import java.util.Map;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenFeature;
import org.eclipse.emf.common.util.Diagnostic;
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
 * Mistakes in annotations are reported as problems rather than generated.
 */
public final class ValidationAnnotations {

	/** The annotation source for Vernacular validation constraints. */
	public static final String SOURCE = ModelRules.SOURCE;

	private static final Map<Integer, String> SEVERITIES = Map.of(Diagnostic.ERROR, "ERROR", Diagnostic.WARNING,
			"WARNING", Diagnostic.INFO, "INFO");

	private ValidationAnnotations() {
	}

	/**
	 * The rules declared for a class's own features, and any mistakes found.
	 */
	public record Result(List<RuleSpec> rules, List<String> problems) {
	}

	/**
	 * Reads the rules declared on the features a class defines itself. Rules on
	 * inherited features belong to the supertype's validator. The annotations
	 * are read by {@link ModelRules}, as at run time.
	 */
	public static Result read(GenClass genClass) {
		ModelRules.Result declared = ModelRules.read(genClass.getEcoreClass());
		List<RuleSpec> rules = new ArrayList<>();
		List<String> problems = new ArrayList<>(declared.problems());
		for (ModelRules.Declared rule : declared.rules()) {
			if (rule.kind() == ModelRules.Kind.CONDITION) {
				problems.add(genClass.getName() + "." + rule.name()
						+ ": condition rules aren't generated yet; read the rules with ModelRules to check it.");
				continue;
			}
			GenFeature feature = genFeature(genClass.getGenFeatures(), rule.feature());
			GenFeature key = null;
			if (rule.key() != null) {
				key = genFeature(feature.getTypeGenClass().getAllGenFeatures(), rule.key());
			}
			rules.add(new RuleSpec(RuleSpec.Kind.valueOf(rule.kind().name()), feature, SEVERITIES.get(rule.severity()),
					rule.message(), rule.pattern(), rule.min(), rule.max(), key));
		}
		return new Result(List.copyOf(rules), List.copyOf(problems));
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
