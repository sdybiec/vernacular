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
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.validation.fix.Fix;

/**
 * Receives the problems a {@link Rule} finds. Severities are EMF's
 * {@link Diagnostic#INFO}, {@link Diagnostic#WARNING} and {@link Diagnostic#ERROR}.
 */
public interface ProblemReporter {

	/**
	 * Reports a problem with the object being checked.
	 *
	 * @param severity one of {@link Diagnostic#INFO}, {@link Diagnostic#WARNING}
	 *                 or {@link Diagnostic#ERROR}
	 * @param message  the message shown to the user
	 * @param feature  the feature the problem is about, or {@code null} if it is
	 *                 about the object as a whole
	 */
	void report(int severity, String message, EStructuralFeature feature);

	/**
	 * Reports a problem with fixes the user can choose from. Reporters that do
	 * not keep fixes report the problem without them.
	 *
	 * @param fixes the fixes, best first; may be empty
	 */
	default void report(int severity, String message, EStructuralFeature feature, List<Fix> fixes) {
		report(severity, message, feature);
	}

	/**
	 * Returns the object being checked.
	 */
	EObject getObject();

	/**
	 * Returns the labels to use in messages.
	 */
	Labels getLabels();

	default void error(String message) {
		report(Diagnostic.ERROR, message, null);
	}

	default void error(String message, EStructuralFeature feature) {
		report(Diagnostic.ERROR, message, feature);
	}

	default void error(String message, EStructuralFeature feature, Fix... fixes) {
		report(Diagnostic.ERROR, message, feature, List.of(fixes));
	}

	default void warning(String message) {
		report(Diagnostic.WARNING, message, null);
	}

	default void warning(String message, EStructuralFeature feature) {
		report(Diagnostic.WARNING, message, feature);
	}

	default void warning(String message, EStructuralFeature feature, Fix... fixes) {
		report(Diagnostic.WARNING, message, feature, List.of(fixes));
	}

	default void info(String message) {
		report(Diagnostic.INFO, message, null);
	}

	default void info(String message, EStructuralFeature feature) {
		report(Diagnostic.INFO, message, feature);
	}

	default void info(String message, EStructuralFeature feature, Fix... fixes) {
		report(Diagnostic.INFO, message, feature, List.of(fixes));
	}

	/**
	 * Returns the user-facing label of a feature of the object being checked.
	 */
	default String label(EStructuralFeature feature) {
		return getLabels().featureLabel(getObject(), feature);
	}

	/**
	 * Returns the user-facing label of an object.
	 */
	default String label(EObject object) {
		return getLabels().objectLabel(object);
	}
}
