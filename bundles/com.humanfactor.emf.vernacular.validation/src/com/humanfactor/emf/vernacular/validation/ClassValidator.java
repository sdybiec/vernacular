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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

/**
 * The rules for one {@link EClass}. Generated validators extend this class and
 * add rules in {@link #createRules(List)}; methods marked {@code @generated} may
 * be customized and survive regeneration.
 * <p>
 * Rules for supertypes are not repeated here: the {@link ValidatorRegistry}
 * applies the validators of every supertype as well.
 *
 * @param <T> the model interface for the class
 */
public abstract class ClassValidator<T extends EObject> {

	private final EClass eClass;
	private List<Rule<? super T>> rules;

	protected ClassValidator(EClass eClass) {
		this.eClass = Objects.requireNonNull(eClass, "eClass");
	}

	/**
	 * Creates a validator from a fixed list of rules.
	 */
	@SafeVarargs
	public static <T extends EObject> ClassValidator<T> of(EClass eClass, Rule<? super T>... rules) {
		List<Rule<? super T>> copy = List.of(rules);
		return new ClassValidator<>(eClass) {
			@Override
			protected void createRules(List<Rule<? super T>> target) {
				target.addAll(copy);
			}
		};
	}

	public final EClass getEClass() {
		return eClass;
	}

	/**
	 * Adds this class's rules, in the order they should run.
	 */
	protected abstract void createRules(List<Rule<? super T>> rules);

	/**
	 * Returns the rules, creating them on first use.
	 */
	public final synchronized List<Rule<? super T>> getRules() {
		if (rules == null) {
			List<Rule<? super T>> created = new ArrayList<>();
			createRules(created);
			for (Rule<? super T> rule : created) {
				Objects.requireNonNull(rule, () -> "null rule in " + getClass().getName());
			}
			rules = Collections.unmodifiableList(created);
		}
		return rules;
	}

	/**
	 * Runs every rule against an object.
	 *
	 * @throws ClassCastException if the object is not an instance of this
	 *                            validator's class
	 */
	@SuppressWarnings("unchecked")
	public void check(EObject object, ProblemReporter reporter) {
		if (!eClass.isInstance(object)) {
			throw new ClassCastException(object.eClass().getName() + " is not a " + eClass.getName());
		}
		T typed = (T) object;
		for (Rule<? super T> rule : getRules()) {
			RuleScopedReporter scoped = new RuleScopedReporter(reporter, rule.getId());
			try {
				rule.check(typed, scoped);
			} catch (RuntimeException e) {
				scoped.report(org.eclipse.emf.common.util.Diagnostic.ERROR,
						"Validation rule '" + rule.getId() + "' failed: " + e, null);
			}
		}
	}

	/**
	 * Lets the rule being run be known to the reporter, so problems carry its id.
	 */
	static final class RuleScopedReporter implements ProblemReporter {
		private final ProblemReporter delegate;
		private final String ruleId;

		RuleScopedReporter(ProblemReporter delegate, String ruleId) {
			this.delegate = delegate;
			this.ruleId = ruleId;
		}

		@Override
		public void report(int severity, String message, org.eclipse.emf.ecore.EStructuralFeature feature) {
			report(severity, message, feature, java.util.List.of());
		}

		@Override
		public void report(int severity, String message, org.eclipse.emf.ecore.EStructuralFeature feature,
				java.util.List<com.humanfactor.emf.vernacular.validation.fix.Fix> fixes) {
			if (delegate instanceof DiagnosticReporter diagnosticReporter) {
				diagnosticReporter.report(ruleId, severity, message, feature, fixes);
			} else {
				delegate.report(severity, message, feature, fixes);
			}
		}

		@Override
		public EObject getObject() {
			return delegate.getObject();
		}

		@Override
		public Labels getLabels() {
			return delegate.getLabels();
		}
	}
}
