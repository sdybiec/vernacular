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

import java.util.List;
import java.util.function.BiConsumer;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * Decides what a copy of an object of a class contains and how it is set up:
 * features cleared on the copy (a containment reference leaves out the
 * copied children) and code that sets up the copy, such as a new identifier.
 * It applies to copies made by Copy, Paste and copying drops.
 */
public final class CopyPolicy {

	private final List<EStructuralFeature> cleared;
	private final BiConsumer<EObject, EObject> setUp;

	private CopyPolicy(List<EStructuralFeature> cleared, BiConsumer<EObject, EObject> setUp) {
		this.cleared = cleared;
		this.setUp = setUp;
	}

	/** A copy without these features' values. */
	public static CopyPolicy clearing(EStructuralFeature... features) {
		return new CopyPolicy(List.of(features), null);
	}

	/** A copy set up by code, given the original and the copy. */
	public static CopyPolicy settingUp(BiConsumer<EObject, EObject> setUp) {
		return new CopyPolicy(List.of(), setUp);
	}

	/** This policy, also clearing these features. */
	public CopyPolicy thenClearing(EStructuralFeature... features) {
		List<EStructuralFeature> all = new java.util.ArrayList<>(cleared);
		all.addAll(List.of(features));
		return new CopyPolicy(List.copyOf(all), setUp);
	}

	/** This policy, then setting the copy up with code. */
	public CopyPolicy thenSettingUp(BiConsumer<EObject, EObject> more) {
		BiConsumer<EObject, EObject> first = setUp;
		return new CopyPolicy(cleared, first == null ? more : first.andThen(more));
	}

	public List<EStructuralFeature> getCleared() {
		return cleared;
	}

	/** Applies the policy to a fresh copy. */
	public void apply(EObject original, EObject copy) {
		for (EStructuralFeature feature : cleared) {
			if (copy.eClass().getEAllStructuralFeatures().contains(feature) && feature.isChangeable()) {
				copy.eUnset(feature);
			}
		}
		if (setUp != null) {
			setUp.accept(original, copy);
		}
	}
}
