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

import java.util.Objects;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * A quick fix for a problem: a named change to the model that the user can
 * choose to make.
 * <p>
 * A fix describes its change through {@link ModelChanges}, so the same fix
 * can run as one undoable command in an editor or directly in headless code.
 */
public interface Fix {

	/** The label shown to the user, such as "Set Pages to 900". */
	String getLabel();

	/** Describes the change. Called once each time the fix is applied. */
	void apply(ModelChanges changes);

	/** Creates a fix from a label and a change. */
	static Fix of(String label, Consumer<ModelChanges> change) {
		Objects.requireNonNull(label, "label");
		Objects.requireNonNull(change, "change");
		return new Fix() {
			@Override
			public String getLabel() {
				return label;
			}

			@Override
			public void apply(ModelChanges changes) {
				change.accept(changes);
			}

			@Override
			public String toString() {
				return "Fix[" + label + "]";
			}
		};
	}

	/** A fix that sets one feature. */
	static Fix set(String label, EObject object, EStructuralFeature feature, Object value) {
		return of(label, changes -> changes.set(object, feature, value));
	}

	/** A fix that unsets one feature. */
	static Fix unset(String label, EObject object, EStructuralFeature feature) {
		return of(label, changes -> changes.unset(object, feature));
	}

	/** A fix that deletes an object, removing references to it. */
	static Fix delete(String label, EObject object) {
		return of(label, changes -> changes.delete(object));
	}
}
