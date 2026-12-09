/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.behavior;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.vernacular.edit.path.ModelPath;

/**
 * Behavior that EMF runs, written in code: for now, derived values.
 * <p>
 * A derived value is computed by a function from the object, and declares the
 * paths it is computed from, so a change to any of them notifies a change to
 * the derived feature, as a {@code dependsOn} annotation does:
 *
 * <pre>
 * Behavior behavior = Behavior.create()
 *         .derived(WRITER__BOOK_COUNT, writer -&gt; ((List&lt;?&gt;) writer.eGet(WRITER__BOOKS)).size(), "books");
 * document.setBehavior(behavior);
 * </pre>
 *
 * {@link #install} puts the behavior in place for a package, as EMF's setting
 * delegates, so {@code eGet} computes the value:
 * <ul>
 * <li>In a <b>dynamic model</b>, every registered feature gets its delegate
 * directly.</li>
 * <li>In a <b>generated model</b>, the generated getter calls a delegate only
 * if the Ecore declared one before generation: the package lists
 * {@value #DELEGATE_URI} in its {@code settingDelegates} annotation, and the
 * feature has an annotation with that source. Such features are computed
 * here; on any other, the generated code runs, and {@code install} reports
 * the registration as having no effect.</li>
 * </ul>
 * A registration belongs to its feature, so subclasses inherit it. Installing
 * another behavior for the same feature replaces it.
 */
public final class Behavior {

	/** The delegate URI a generated model's Ecore declares for features computed by a behavior. */
	public static final String DELEGATE_URI = BehaviorDelegates.URI;

	private final Map<EStructuralFeature, Derived> derived = new LinkedHashMap<>();

	private Behavior() {
	}

	/** A behavior with nothing registered. */
	public static Behavior create() {
		return new Behavior();
	}

	/**
	 * Computes a derived feature with a function that is told nothing about
	 * what it reads: its value is right whenever it's asked for, but nothing
	 * notifies a change to it unless a {@code dependsOn} annotation says what
	 * it reads.
	 *
	 * @throws IllegalArgumentException if the feature is not derived
	 */
	public Behavior derived(EStructuralFeature feature, Function<? super EObject, ?> compute) {
		return derived(feature, compute, null);
	}

	/**
	 * Computes a derived feature with a function, and declares the paths it is
	 * computed from, in the {@code dependsOn} syntax (see {@link ModelPath}).
	 * A multi-valued feature's function returns a collection.
	 *
	 * @throws IllegalArgumentException if the feature is not derived or a path
	 *                                  is malformed
	 */
	public Behavior derived(EStructuralFeature feature, Function<? super EObject, ?> compute, String dependsOn) {
		Objects.requireNonNull(feature, "feature");
		Objects.requireNonNull(compute, "compute");
		if (!feature.isDerived()) {
			throw new IllegalArgumentException(name(feature) + " is not derived");
		}
		List<ModelPath> paths = dependsOn == null || dependsOn.isBlank() ? List.of()
				: ModelPath.parseList(feature.getEContainingClass(), dependsOn);
		derived.put(feature, new Derived(compute, paths));
		return this;
	}

	/** The derived features that have a function. */
	public Set<EStructuralFeature> getDerivedFeatures() {
		return Set.copyOf(derived.keySet());
	}

	/** The paths a derived feature is computed from, as registered; empty if none were given. */
	public List<ModelPath> getDependencies(EStructuralFeature feature) {
		Derived registered = derived.get(feature);
		return registered == null ? List.of() : registered.paths();
	}

	/**
	 * Computes a derived feature's value for an object with its registered
	 * function, as {@code eGet} would once installed.
	 *
	 * @throws IllegalArgumentException if no function is registered for it
	 */
	public Object compute(EObject object, EStructuralFeature feature) {
		Derived registered = derived.get(feature);
		if (registered == null) {
			throw new IllegalArgumentException("No function computes " + name(feature));
		}
		return registered.compute().apply(object);
	}

	/**
	 * Puts this behavior in place for the features of a package and its
	 * subpackages, and returns what couldn't take effect: one message per
	 * registration on a generated feature whose Ecore doesn't declare
	 * {@value #DELEGATE_URI}. Registrations for other packages are left for
	 * their own {@code install}.
	 */
	public List<String> install(EPackage ePackage) {
		List<String> problems = new ArrayList<>();
		install(ePackage, problems);
		return problems;
	}

	private void install(EPackage ePackage, List<String> problems) {
		for (Map.Entry<EStructuralFeature, Derived> entry : derived.entrySet()) {
			EStructuralFeature feature = entry.getKey();
			if (feature.getEContainingClass().getEPackage() != ePackage) {
				continue;
			}
			if (isGenerated(feature)) {
				if (!declaresDelegate(feature)) {
					problems.add(name(feature) + " is computed by its generated code, so its function has no effect:"
							+ " declare the setting delegate " + DELEGATE_URI + " in the Ecore and regenerate");
					continue;
				}
				BehaviorDelegates.register(feature, this);
			} else {
				BehaviorDelegates.register(feature, this);
				BehaviorDelegates.installDirectly(feature);
			}
		}
		for (EPackage subpackage : ePackage.getESubpackages()) {
			install(subpackage, problems);
		}
	}

	/** Whether any class of a package or its subpackages has a feature with a function here. */
	public boolean declaresAny(EPackage ePackage) {
		for (EStructuralFeature feature : derived.keySet()) {
			for (EPackage p = feature.getEContainingClass().getEPackage(); p != null; p = p.getESuperPackage()) {
				if (p == ePackage) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether a feature belongs to generated code: its class has a Java class of its own. */
	static boolean isGenerated(EStructuralFeature feature) {
		return feature.getEContainingClass().getInstanceClassName() != null;
	}

	/** Whether a feature's Ecore declares this behavior's setting delegate. */
	static boolean declaresDelegate(EStructuralFeature feature) {
		EPackage ePackage = feature.getEContainingClass().getEPackage();
		return feature.getEAnnotation(DELEGATE_URI) != null
				&& EcoreUtil.getSettingDelegates(ePackage).contains(DELEGATE_URI);
	}

	/** The value an installed delegate gives: the function's result, as EMF expects it. */
	Object value(EObject object, EStructuralFeature feature) {
		Object value = compute(object, feature);
		if (feature.isMany() && value != null && !(value instanceof Collection<?>)) {
			throw new IllegalStateException("The function for " + name(feature) + " must return a collection");
		}
		return value;
	}

	static String name(EStructuralFeature feature) {
		EClassifier owner = feature.getEContainingClass();
		return (owner == null ? "?" : owner.getName()) + "." + feature.getName();
	}

	private record Derived(Function<? super EObject, ?> compute, List<ModelPath> paths) {
	}
}
