/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.path;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcorePackage;

/**
 * Works out which classes can contain an object, from the containment
 * references of the model: those of the object's package, its super and
 * subpackages, and every package their classes refer to or extend.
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
		Set<EPackage> packages = new LinkedHashSet<>();
		Deque<EPackage> pending = new ArrayDeque<>();
		for (EClass eClass : classes) {
			add(eClass.getEPackage(), packages, pending);
		}
		Set<EClass> all = new LinkedHashSet<>();
		while (!pending.isEmpty()) {
			EPackage ePackage = pending.removeFirst();
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					all.add(eClass);
					for (EClass superType : eClass.getEAllSuperTypes()) {
						add(superType.getEPackage(), packages, pending);
					}
					for (EReference reference : eClass.getEAllReferences()) {
						if (reference.getEReferenceType() != null) {
							add(reference.getEReferenceType().getEPackage(), packages, pending);
						}
					}
				}
			}
		}
		return all;
	}

	/** Adds a package's whole tree, from its root package down. */
	private static void add(EPackage ePackage, Set<EPackage> packages, Deque<EPackage> pending) {
		if (ePackage == null || ePackage == EcorePackage.eINSTANCE) {
			return;
		}
		EPackage root = ePackage;
		while (root.getESuperPackage() != null) {
			root = root.getESuperPackage();
		}
		Deque<EPackage> tree = new ArrayDeque<>();
		tree.add(root);
		while (!tree.isEmpty()) {
			EPackage next = tree.removeFirst();
			if (packages.add(next)) {
				pending.add(next);
				tree.addAll(next.getESubpackages());
			}
		}
	}
}
