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

import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcorePackage;

/**
 * Works out which classes can contain an object, from the containment
 * references of the {@linkplain ModelPackages packages of the model}: those of
 * the object's package, its super and subpackages, every package their classes
 * refer to or extend, and those known to use them.
 */
final class Containers {

	private Containers() {
	}

	/**
	 * Returns the classes that can contain an object of any of the given classes:
	 * each class with a containment reference, its own or inherited, whose type
	 * is the object's class, a superclass of it, or {@code EObject}. If there are
	 * none, those that can contain an object of a subclass, as for an abstract
	 * class that is only contained as one of its subclasses.
	 */
	static Set<EClass> of(Set<EClass> classes) {
		Set<EClass> containers = of(classes, false);
		return containers.isEmpty() ? of(classes, true) : containers;
	}

	/**
	 * Returns the classes that can contain an object of any of the given classes,
	 * or if asked, also those that can contain only some of their subclasses.
	 */
	static Set<EClass> of(Set<EClass> classes, boolean subclasses) {
		Set<EClass> containers = new LinkedHashSet<>();
		for (EClass candidate : classesInScope(classes)) {
			for (EReference containment : candidate.getEAllContainments()) {
				EClass type = containment.getEReferenceType();
				if (type == null) {
					continue;
				}
				for (EClass contained : classes) {
					if (type == EcorePackage.Literals.EOBJECT || type.isSuperTypeOf(contained)
							|| subclasses && contained.isSuperTypeOf(type)) {
						containers.add(candidate);
					}
				}
			}
		}
		return containers;
	}

	/** Returns every class of the packages in scope of the given classes. */
	private static Set<EClass> classesInScope(Set<EClass> classes) {
		Set<EClass> all = new LinkedHashSet<>();
		for (EPackage ePackage : ModelPackages.around(classes)) {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					all.add(eClass);
				}
			}
		}
		return all;
	}
}
