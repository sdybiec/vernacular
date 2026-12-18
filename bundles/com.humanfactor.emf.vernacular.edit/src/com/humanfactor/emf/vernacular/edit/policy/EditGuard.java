/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.policy;

import org.eclipse.emf.ecore.EObject;

/**
 * Says which objects can't be changed now, and why, such as objects another
 * user of a shared model has locked. Added to a domain's
 * {@link com.humanfactor.emf.vernacular.edit.VernacularCommands}, it makes their features
 * read-only in the property sheet, tables and forms, and refuses commands that
 * would change them: Set, Add, Remove, Move, Replace, drop, paste and Delete.
 */
@FunctionalInterface
public interface EditGuard {

	/**
	 * Why an object can't be changed, as a phrase that completes "{label} is
	 * …", such as "locked by Bo"; or {@code null} if it can.
	 */
	String refusal(EObject object);
}
