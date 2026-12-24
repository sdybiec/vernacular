/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.util.Objects;

import org.eclipse.emf.ecore.EObject;

/**
 * A mistake in an icon design or in the palette.
 *
 * @param object  the design, color or setting it is about
 * @param message what is wrong, naming what has the design
 */
public record IconProblem(EObject object, String message) {

	public IconProblem {
		Objects.requireNonNull(object);
		Objects.requireNonNull(message);
	}
}
