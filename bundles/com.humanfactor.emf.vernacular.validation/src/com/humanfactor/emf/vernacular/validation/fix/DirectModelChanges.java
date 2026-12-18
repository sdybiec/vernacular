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

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

/** Changes the model immediately. */
final class DirectModelChanges implements ModelChanges {

	static final DirectModelChanges INSTANCE = new DirectModelChanges();

	private DirectModelChanges() {
	}

	@Override
	public void set(EObject object, EStructuralFeature feature, Object value) {
		object.eSet(feature, value);
	}

	@Override
	public void unset(EObject object, EStructuralFeature feature) {
		object.eUnset(feature);
	}

	@Override
	public void add(EObject owner, EStructuralFeature feature, Object value) {
		many(owner, feature).add(value);
	}

	@Override
	public void remove(EObject owner, EStructuralFeature feature, Object value) {
		many(owner, feature).remove(value);
	}

	@Override
	public void delete(EObject object) {
		EcoreUtil.delete(object, true);
	}

	@SuppressWarnings("unchecked")
	private static List<Object> many(EObject owner, EStructuralFeature feature) {
		if (!feature.isMany()) {
			throw new IllegalArgumentException(feature.getName() + " is not many-valued");
		}
		return (List<Object>) owner.eGet(feature);
	}
}
