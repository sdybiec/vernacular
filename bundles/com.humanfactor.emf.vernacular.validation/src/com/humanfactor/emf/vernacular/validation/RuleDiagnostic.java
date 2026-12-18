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

import java.util.List;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.validation.fix.Fix;

/**
 * A problem reported by a {@link Rule}. Its {@link #getData() data} follows EMF's
 * convention: the object first, then the feature when there is one, so EMF and
 * Eclipse tools (markers, "select in editor") understand it.
 */
public class RuleDiagnostic extends BasicDiagnostic {

	private final String ruleId;
	private final EObject object;
	private final EStructuralFeature feature;
	private final List<Fix> fixes;

	public RuleDiagnostic(int severity, String ruleId, String message, EObject object,
			EStructuralFeature feature) {
		this(severity, ruleId, message, object, feature, List.of());
	}

	/**
	 * Creates a rule diagnostic with fixes the user can choose from.
	 */
	public RuleDiagnostic(int severity, String ruleId, String message, EObject object,
			EStructuralFeature feature, List<Fix> fixes) {
		super(severity, VernacularValidator.DIAGNOSTIC_SOURCE, 0, message,
				feature == null ? new Object[] { object } : new Object[] { object, feature });
		this.ruleId = ruleId;
		this.object = object;
		this.feature = feature;
		this.fixes = List.copyOf(fixes);
	}

	/**
	 * Returns the fixes offered for this problem, best first.
	 */
	public List<Fix> getFixes() {
		return fixes;
	}

	/**
	 * Returns the identifier of the rule that reported this problem.
	 */
	public String getRuleId() {
		return ruleId;
	}

	/**
	 * Returns the object the problem is about.
	 */
	public EObject getObject() {
		return object;
	}

	/**
	 * Returns the feature the problem is about, or {@code null}.
	 */
	public EStructuralFeature getFeature() {
		return feature;
	}

	/**
	 * Returns every rule diagnostic in a diagnostic tree, depth first.
	 */
	public static List<RuleDiagnostic> collect(Diagnostic diagnostic) {
		List<RuleDiagnostic> result = new java.util.ArrayList<>();
		collect(diagnostic, result);
		return result;
	}

	private static void collect(Diagnostic diagnostic, List<RuleDiagnostic> result) {
		if (diagnostic instanceof RuleDiagnostic ruleDiagnostic) {
			result.add(ruleDiagnostic);
		}
		for (Diagnostic child : diagnostic.getChildren()) {
			collect(child, result);
		}
	}
}
