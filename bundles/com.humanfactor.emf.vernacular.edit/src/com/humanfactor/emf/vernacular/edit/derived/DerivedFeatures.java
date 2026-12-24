/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.derived;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * What derived features are computed from, so that a change to those values
 * notifies a change to the derived feature.
 * <p>
 * EMF sends no notification when a derived feature's value changes: the
 * generated getter computes it each time, and labels, tables and the property
 * sheet that show it are left stale. Declare the paths it is computed from
 * with a {@code dependsOn} annotation on the feature (source
 * {@link ModelAnnotations#SOURCE}), or in code, which wins:
 *
 * <pre>
 * fullName:   dependsOn = "firstName, lastName"
 * totalPages: dependsOn = "books.pages"
 * path:       dependsOn = "parent*.name"
 * </pre>
 *
 * See {@link ModelPath} for the syntax. Then {@link #attach} a
 * {@link DerivedFeatureNotifier} to the resource set; a model document does
 * this itself.
 */
public final class DerivedFeatures {

	/** Annotation key for what a derived feature is computed from. */
	public static final String DEPENDS_ON = ModelAnnotations.DEPENDS_ON;

	private final boolean annotations;
	private final Map<EStructuralFeature, List<ModelPath>> configured = new HashMap<>();
	private Behavior behavior;

	private DerivedFeatures(boolean annotations) {
		this.annotations = annotations;
	}

	/** Dependencies read from the model's annotations. */
	public static DerivedFeatures fromAnnotations() {
		return new DerivedFeatures(true);
	}

	/** Dependencies set up only in code. */
	public static DerivedFeatures empty() {
		return new DerivedFeatures(false);
	}

	/**
	 * These dependencies, followed by the paths a behavior's derived values
	 * declare: code set here first, then the behavior, then annotations. This
	 * object is left as it is.
	 */
	public DerivedFeatures including(Behavior behavior) {
		DerivedFeatures combined = new DerivedFeatures(annotations);
		combined.configured.putAll(configured);
		combined.behavior = Objects.requireNonNull(behavior, "behavior");
		return combined;
	}

	/**
	 * Sets what a derived feature is computed from, in the annotation's syntax.
	 *
	 * @throws IllegalArgumentException if the feature is not derived or a path
	 *                                  is malformed
	 */
	public DerivedFeatures dependsOn(EStructuralFeature derived, String paths) {
		checkDerived(derived);
		configured.put(derived, ModelPath.parseList(derived.getEContainingClass(), paths));
		return this;
	}

	/**
	 * Returns the paths a derived feature is computed from: set in code, or
	 * else declared by an {@linkplain #including included} behavior, or else
	 * from its annotation; empty if none says.
	 *
	 * @throws IllegalArgumentException if an annotation is malformed, or on a
	 *                                  feature that is not derived
	 */
	public List<ModelPath> getDependencies(EStructuralFeature feature) {
		List<ModelPath> paths = configured.get(feature);
		if (paths != null) {
			return paths;
		}
		if (behavior != null && !behavior.getDependencies(feature).isEmpty()) {
			return behavior.getDependencies(feature);
		}
		if (annotations) {
			String spec = ModelAnnotations.get(feature, DEPENDS_ON);
			if (spec != null) {
				checkDerived(feature);
				return ModelPath.parseList(feature.getEContainingClass(), spec);
			}
		}
		return List.of();
	}

	/** The features of a class, inherited ones included, that have dependencies. */
	public List<EStructuralFeature> getDerivedFeatures(EClass eClass) {
		List<EStructuralFeature> features = new ArrayList<>();
		for (EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
			if (!getDependencies(feature).isEmpty()) {
				features.add(feature);
			}
		}
		return features;
	}

	/** Whether any class of a package, or of its subpackages, has a feature with dependencies. */
	public boolean declaresAny(EPackage ePackage) {
		for (EClassifier classifier : ePackage.getEClassifiers()) {
			if (classifier instanceof EClass eClass) {
				for (EStructuralFeature feature : eClass.getEStructuralFeatures()) {
					if (!getDependencies(feature).isEmpty()) {
						return true;
					}
				}
			}
		}
		return ePackage.getESubpackages().stream().anyMatch(this::declaresAny);
	}

	/**
	 * Starts notifying changes to derived features of the objects in a resource
	 * set, resource or object and everything it contains.
	 */
	public DerivedFeatureNotifier attach(Notifier target) {
		DerivedFeatureNotifier notifier = new DerivedFeatureNotifier(this);
		target.eAdapters().add(notifier);
		return notifier;
	}

	private static void checkDerived(EStructuralFeature feature) {
		if (!feature.isDerived()) {
			throw new IllegalArgumentException(
					feature.getEContainingClass().getName() + "." + feature.getName() + " is not derived");
		}
	}
}
