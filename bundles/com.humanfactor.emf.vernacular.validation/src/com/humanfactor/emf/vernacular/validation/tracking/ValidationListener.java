/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tracking;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;

/**
 * Hears about validation changes from a {@link ValidationTracker}.
 */
public interface ValidationListener {

	/**
	 * An object's own problems changed: they appeared, changed or went away.
	 * Either diagnostic may be {@link Diagnostic#OK_INSTANCE}.
	 */
	default void diagnosticChanged(EObject object, Diagnostic oldDiagnostic, Diagnostic newDiagnostic) {
	}

	/**
	 * The worst severity among an object and everything it contains changed. A
	 * tree viewer typically refreshes the object's icon overlay.
	 */
	default void severityChanged(EObject object, int oldSeverity, int newSeverity) {
	}
}
