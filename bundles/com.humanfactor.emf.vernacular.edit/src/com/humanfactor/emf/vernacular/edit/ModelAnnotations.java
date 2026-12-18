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

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * Reads the domain annotations of a model: facts about the model itself, which
 * any application over it would want, as opposed to how one application
 * presents it.
 * <p>
 * Their source is {@value #SOURCE}, and their keys are:
 * <ul>
 * <li>{@value #ON_DELETE} on a reference: what deleting the object it refers
 * to does, read by {@link com.humanfactor.emf.vernacular.edit.delete.DeletionRules};</li>
 * <li>{@value #DEPENDS_ON} on a derived feature: the paths its value is
 * computed from, read by {@link com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures};</li>
 * <li>{@value #CATEGORY} on a feature: the category it belongs to, which the
 * property sheet groups by.</li>
 * </ul>
 * {@value #ON_DELETE} and {@value #DEPENDS_ON} were first read from the
 * presentation source, {@link Presentation#SOURCE}. They are still read there
 * when the domain source does not give them, with a warning, once per element,
 * that names the source to move them to.
 */
public final class ModelAnnotations {

	/** The source of domain annotations. */
	public static final String SOURCE = "http://www.humanfactor.com/vernacular/model";

	/** What deleting the object a reference refers to does: clear, cascade or restrict. */
	public static final String ON_DELETE = "onDelete";

	/** The paths a derived feature's value is computed from. */
	public static final String DEPENDS_ON = "dependsOn";

	/** The category a feature belongs to. */
	public static final String CATEGORY = "category";

	/** The keys still read from the presentation source. */
	private static final Set<String> MOVED = Set.of(ON_DELETE, DEPENDS_ON);

	private static final Map<EModelElement, Set<String>> WARNED = Collections.synchronizedMap(new WeakHashMap<>());

	private static volatile Consumer<String> warnings = EcorePlugin.INSTANCE::log;

	private ModelAnnotations() {
	}

	/**
	 * Returns an element's domain annotation for a key, or {@code null} if it
	 * has none. An {@value #ON_DELETE} or {@value #DEPENDS_ON} found only under
	 * the presentation source is returned too, with a warning.
	 */
	public static String get(EModelElement element, String key) {
		String value = EcoreUtil.getAnnotation(element, SOURCE, key);
		if (value != null || !MOVED.contains(key)) {
			return value;
		}
		value = EcoreUtil.getAnnotation(element, Presentation.SOURCE, key);
		if (value != null && WARNED.computeIfAbsent(element, e -> Collections.synchronizedSet(new java.util.HashSet<>()))
				.add(key)) {
			warnings.accept("The '" + key + "' annotation of " + name(element) + " is under " + Presentation.SOURCE
					+ "; it belongs under " + SOURCE + ", where it is read first");
		}
		return value;
	}

	/** Returns a feature's category, or {@code null} if it has none. */
	public static String getCategory(EStructuralFeature feature) {
		String category = get(feature, CATEGORY);
		return category == null || category.isBlank() ? null : category.strip();
	}

	/**
	 * Sends the warnings about annotations under the presentation source
	 * somewhere else: by default they go to the EMF log.
	 */
	public static void setWarnings(Consumer<String> handler) {
		warnings = Objects.requireNonNull(handler, "handler");
	}

	private static String name(EModelElement element) {
		if (element instanceof EStructuralFeature feature && feature.getEContainingClass() != null) {
			return feature.getEContainingClass().getName() + "." + feature.getName();
		}
		return element instanceof ENamedElement named ? named.getName() : String.valueOf(element);
	}
}
