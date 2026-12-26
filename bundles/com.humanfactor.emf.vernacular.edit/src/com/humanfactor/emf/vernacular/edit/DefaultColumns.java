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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;

import com.humanfactor.emf.vernacular.expression.path.ModelPackages;

/** The features that tables show, after the objects' labels, when nothing says which columns they have. */
public final class DefaultColumns {

	private DefaultColumns() {
	}

	/** Every attribute and non-containment reference of a class that has a single value, is stored and can be changed. */
	public static List<EStructuralFeature> of(EClass eClass) {
		return eClass.getEAllStructuralFeatures().stream()
				.filter(feature -> !feature.isMany() && !feature.isDerived() && !feature.isTransient() && feature.isChangeable()
						&& feature.getEContainingClass() != EcorePackage.Literals.EOBJECT
						&& !(feature instanceof EReference reference && (reference.isContainment() || reference.isContainer())))
				.toList();
	}

	/** Those of the classes below a tree-table's root, once per name. */
	public static List<EStructuralFeature> below(EClass rootType) {
		Map<String, EStructuralFeature> features = new LinkedHashMap<>();
		ModelPackages.descendants(rootType).forEach(
				eClass -> of(eClass).forEach(feature -> features.putIfAbsent(feature.getName(), feature)));
		return List.copyOf(features.values());
	}
}
