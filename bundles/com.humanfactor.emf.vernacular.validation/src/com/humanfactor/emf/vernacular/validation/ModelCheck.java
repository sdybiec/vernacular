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

import org.eclipse.emf.ecore.EObject;

/**
 * Checks a whole model at once, for what a {@link Rule} about one object can't
 * see: an existing checker that reads a model from its root, or a condition
 * across distant objects. Each problem it returns is shown on the object the
 * problem names.
 * <p>
 * A {@link com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker}
 * runs it again after every change to the model, once for a compound change, so
 * prefer rules where they are enough.
 */
@FunctionalInterface
public interface ModelCheck {

	/**
	 * Returns the problems in a model.
	 *
	 * @param root an object that nothing contains; return an empty list if this
	 *             check isn't about its class
	 */
	List<RuleDiagnostic> check(EObject root);
}
