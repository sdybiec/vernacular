/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.vernacular.edit.label.LabelTemplate;

/**
 * How a model is shown to its users: label templates and, later, groups and
 * deletion rules. Declare it on the Ecore model with annotations whose source
 * is {@link #SOURCE}, or in code; code wins where both say something.
 * <p>
 * Annotation keys:
 * <ul>
 * <li>on an EClass, {@code label}: a {@link LabelTemplate}, such as
 * {@code "{title}[ ({pages} pages)]"}. Subclasses inherit it.</li>
 * </ul>
 * A presentation is read on the thread that builds labels; it is not thread
 * safe.
 */
public class Presentation {

	/** The annotation source for presentation settings. */
	public static final String SOURCE = "http://www.vernacular.org/presentation";

	/** Annotation key for an EClass's label template. */
	public static final String LABEL = "label";

	private static final LabelTemplate NONE = null;

	private final boolean useAnnotations;
	private final Map<EClass, String> labels = new HashMap<>();
	private final Map<EClass, java.util.Optional<LabelTemplate>> compiled = new HashMap<>();

	/** A presentation read from the model's annotations. */
	public static Presentation fromAnnotations() {
		return new Presentation(true);
	}

	/** A presentation set up only in code. */
	public static Presentation empty() {
		return new Presentation(false);
	}

	protected Presentation(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/** Sets the label template for a class and its subclasses. */
	public Presentation label(EClass eClass, String template) {
		LabelTemplate.compile(template, eClass); // fail early
		labels.put(Objects.requireNonNull(eClass), template);
		compiled.clear();
		return this;
	}

	/**
	 * Returns the label template for a class: its own, else the nearest
	 * inherited one, else {@code null}.
	 */
	public LabelTemplate getLabelTemplate(EClass eClass) {
		return compiled.computeIfAbsent(eClass, c -> java.util.Optional.ofNullable(findLabel(c))).orElse(NONE);
	}

	private LabelTemplate findLabel(EClass eClass) {
		String template = ownLabel(eClass);
		if (template != null) {
			return LabelTemplate.compile(template, eClass);
		}
		// Nearest supertypes come last in getEAllSuperTypes().
		java.util.List<EClass> superTypes = eClass.getEAllSuperTypes();
		for (int i = superTypes.size() - 1; i >= 0; i--) {
			template = ownLabel(superTypes.get(i));
			if (template != null) {
				return LabelTemplate.compile(template, eClass);
			}
		}
		return null;
	}

	private String ownLabel(EClass eClass) {
		String template = labels.get(eClass);
		return template != null ? template : annotation(eClass, LABEL);
	}

	/** Returns an annotation detail, or {@code null} if annotations are not used or absent. */
	protected String annotation(EModelElement element, String key) {
		if (!useAnnotations) {
			return null;
		}
		EAnnotation annotation = element.getEAnnotation(SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(key);
		return value == null || value.isBlank() ? null : value;
	}
}
