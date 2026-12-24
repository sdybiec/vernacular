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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;

import com.humanfactor.emf.vernacular.expression.path.ModelPath.IncomingStep;

/** Works out what a {@code ~} step means: the references of a model that can refer to objects of a class. */
final class Incoming {

	private Incoming() {
	}

	/**
	 * Returns the references that can refer to an object of every one of the given
	 * classes and that have no other way back: those that are stored, and are
	 * neither a containment, for which there is {@code ^}, nor have an opposite.
	 */
	static List<EReference> to(Set<EClass> classes) {
		return all(classes).stream().filter(reference -> problem(reference) == null).toList();
	}

	private static List<EReference> all(Set<EClass> classes) {
		List<EReference> found = new ArrayList<>();
		if (classes.isEmpty()) {
			return found;
		}
		for (EPackage ePackage : ModelPackages.around(classes)) {
			for (EClassifier classifier : ePackage.getEClassifiers()) {
				if (classifier instanceof EClass eClass) {
					for (EReference reference : eClass.getEReferences()) {
						if (classes.stream().allMatch(each -> canReferTo(reference, each))) {
							found.add(reference);
						}
					}
				}
			}
		}
		return found;
	}

	private static boolean canReferTo(EReference reference, EClass eClass) {
		EClass type = reference.getEReferenceType();
		return type != null && (type == EcorePackage.Literals.EOBJECT || type.isSuperTypeOf(eClass) || eClass.isSuperTypeOf(type));
	}

	/** Why a reference can't be followed back, or {@code null}. */
	private static String problem(EReference reference) {
		String name = reference.getEContainingClass().getName() + "." + reference.getName();
		if (reference.isContainment()) {
			return name + " contains the object, so use '^'";
		}
		if (reference.getEOpposite() != null) {
			return name + " has an opposite, so use '" + reference.getEOpposite().getName() + "'";
		}
		if (reference.isDerived() || reference.isVolatile()) {
			return name + " is computed, so it can't be followed back";
		}
		return null;
	}

	/** Reads {@code ~item} or {@code ~item(Loan)}, without its {@code *}. */
	static IncomingStep step(String text, boolean repeated, Set<EClass> from) {
		String rest = text.substring(1).strip();
		String className = null;
		int open = rest.indexOf('(');
		if (open >= 0) {
			if (!rest.endsWith(")")) {
				throw new IllegalArgumentException("'~" + rest + "' should be '~reference' or '~reference(Class)'");
			}
			className = rest.substring(open + 1, rest.length() - 1).strip();
			rest = rest.substring(0, open).strip();
		}
		String name = rest;
		if (name.isEmpty()) {
			throw new IllegalArgumentException("'~' needs the name of a reference, as in '~item'");
		}
		List<EReference> named = all(from).stream().filter(reference -> reference.getName().equals(name)).toList();
		if (named.isEmpty()) {
			List<EReference> others = to(from);
			throw new IllegalArgumentException("no reference '" + name + "' can refer to " + names(from)
					+ (others.isEmpty() ? "" : "; what can is " + others.stream().map(EReference::getName).distinct()
							.collect(Collectors.joining(", "))));
		}
		EReference reference = null;
		EClass type = null;
		if (className != null) {
			for (EReference candidate : named) {
				type = classNamed(className, from);
				if (type != null && type.getEAllReferences().contains(candidate)) {
					reference = candidate;
					break;
				}
			}
			if (reference == null) {
				throw new IllegalArgumentException("no " + className + " has a reference '" + name + "' to " + names(from)
						+ "; what has is " + owners(named));
			}
		} else if (named.size() > 1) {
			throw new IllegalArgumentException("more than one class refers to " + names(from) + " with '" + name + "' ("
					+ owners(named) + "); name the one you mean, as in ~" + name + "("
					+ named.get(0).getEContainingClass().getName() + ")");
		} else {
			reference = named.get(0);
		}
		String problem = problem(reference);
		if (problem != null) {
			throw new IllegalArgumentException(problem);
		}
		IncomingStep step = new IncomingStep(reference, type, repeated);
		if (repeated && !canReferTo(reference, step.reached())) {
			throw new IllegalArgumentException("'" + step + "' repeats a step, but nothing refers to a "
					+ step.reached().getName() + " with '" + name + "'");
		}
		return step;
	}

	private static EClass classNamed(String name, Set<EClass> from) {
		for (EPackage ePackage : ModelPackages.around(from)) {
			if (ePackage.getEClassifier(name) instanceof EClass eClass) {
				return eClass;
			}
		}
		return null;
	}

	private static String owners(List<EReference> references) {
		return references.stream().map(EStructuralFeature::getEContainingClass).map(EClass::getName)
				.collect(Collectors.toCollection(LinkedHashSet::new)).stream().collect(Collectors.joining(", "));
	}

	private static String names(Set<EClass> classes) {
		return classes.stream().map(EClass::getName).collect(Collectors.joining(", "));
	}
}
