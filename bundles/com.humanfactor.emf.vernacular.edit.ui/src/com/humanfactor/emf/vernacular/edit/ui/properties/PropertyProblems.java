/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.properties;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * The problem, if any, with one property of an object, for the property sheet
 * to show beside it.
 */
@FunctionalInterface
public interface PropertyProblems {

	/** No problems anywhere. */
	PropertyProblems NONE = (object, feature) -> null;

	/**
	 * Returns the worst problem with the feature's value, or {@code null} if it
	 * has none.
	 */
	Diagnostic getProblem(EObject object, EStructuralFeature feature);
}
