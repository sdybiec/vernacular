/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.fix;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * The changes a {@link Fix} can make. Implementations either change the model
 * at once ({@link #direct()}) or collect the changes into an undoable command
 * (see {@code com.humanfactor.emf.vernacular.validation.edit.FixCommands}).
 */
public interface ModelChanges {

	/** Sets a feature's value. */
	void set(EObject object, EStructuralFeature feature, Object value);

	/** Unsets a feature. */
	void unset(EObject object, EStructuralFeature feature);

	/** Adds a value to a many-valued feature. */
	void add(EObject owner, EStructuralFeature feature, Object value);

	/** Removes a value from a many-valued feature. */
	void remove(EObject owner, EStructuralFeature feature, Object value);

	/** Deletes an object from its container and removes references to it. */
	void delete(EObject object);

	/** Returns changes that are made immediately, for code without an editing domain. */
	static ModelChanges direct() {
		return DirectModelChanges.INSTANCE;
	}
}
