/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.expression.path;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * Reads values so that one nobody knows is no value, rather than its type's
 * default. A model says that a value can be unknown with EMF's own setting: an
 * <em>unsettable</em> attribute, such as a writer's year of birth, that isn't
 * set. Forms, tables, labels, conditions and rules read values with this.
 */
public final class KnownValues {

	private KnownValues() {
	}

	/** Whether a feature's value can be unknown: it is a single-valued unsettable attribute, and not derived. */
	public static boolean canBeUnknown(EStructuralFeature feature) {
		return feature instanceof EAttribute && feature.isUnsettable() && !feature.isMany() && !feature.isDerived();
	}

	/** Whether an object's value for a feature is unknown: it can be, and isn't set. */
	public static boolean isUnknown(EObject object, EStructuralFeature feature) {
		return canBeUnknown(feature) && !object.eIsSet(feature);
	}

	/** An object's value for a feature, or {@code null} if it is unknown. */
	public static Object get(EObject object, EStructuralFeature feature) {
		return isUnknown(object, feature) ? null : object.eGet(feature);
	}
}
