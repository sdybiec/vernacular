/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.find;

import java.util.Objects;

import org.eclipse.emf.ecore.EObject;

/**
 * One object a search found, and where the match is, such as "Label" or the
 * display name of the attribute whose value matched.
 */
public record FindMatch(EObject object, String where) {

	public FindMatch {
		Objects.requireNonNull(object, "object");
		Objects.requireNonNull(where, "where");
	}
}
