/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

/**
 * An item provider that gives hover text for the objects it shows. Vernacular's
 * item providers implement it; viewers ask for it when the pointer rests on an
 * item.
 */
public interface IItemToolTipProvider {

	/** Returns the hover text for an object, or {@code null} for none. */
	String getToolTipText(Object object);
}
