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

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.DiagnosticChain;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.validation.fix.Fix;

/**
 * Turns reported problems into {@link RuleDiagnostic}s on a diagnostic chain.
 */
final class DiagnosticReporter implements ProblemReporter {

	private static final String UNKNOWN_RULE = "unknown";

	private final EObject object;
	private final DiagnosticChain chain;
	private final Labels labels;
	private int worstSeverity = Diagnostic.OK;

	DiagnosticReporter(EObject object, DiagnosticChain chain, Labels labels) {
		this.object = object;
		this.chain = chain;
		this.labels = labels;
	}

	@Override
	public void report(int severity, String message, EStructuralFeature feature) {
		report(UNKNOWN_RULE, severity, message, feature, List.of());
	}

	@Override
	public void report(int severity, String message, EStructuralFeature feature, List<Fix> fixes) {
		report(UNKNOWN_RULE, severity, message, feature, fixes);
	}

	void report(String ruleId, int severity, String message, EStructuralFeature feature, List<Fix> fixes) {
		if (severity != Diagnostic.INFO && severity != Diagnostic.WARNING && severity != Diagnostic.ERROR) {
			throw new IllegalArgumentException("Severity must be INFO, WARNING or ERROR: " + severity);
		}
		worstSeverity = Math.max(worstSeverity, severity);
		if (chain != null) {
			chain.add(new RuleDiagnostic(severity, ruleId, message, object, feature, fixes));
		}
	}

	int getWorstSeverity() {
		return worstSeverity;
	}

	@Override
	public EObject getObject() {
		return object;
	}

	@Override
	public Labels getLabels() {
		return labels;
	}
}
