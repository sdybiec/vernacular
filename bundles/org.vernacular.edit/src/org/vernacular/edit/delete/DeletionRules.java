/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.delete;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EReference;
import org.vernacular.edit.Presentation;

/**
 * What happens to an object when an object it refers to is deleted. The rule
 * belongs to the referring reference: for a book's {@code author}, it says
 * what happens to the book when its author is deleted.
 * <p>
 * Declare rules with an {@code onDelete} annotation on the EReference (source
 * {@link Presentation#SOURCE}), whose value is {@code clear}, {@code cascade}
 * or {@code restrict}, or in code, which wins. References without a rule are
 * cleared. Containment references have no rule: an object's contents are
 * always deleted with it.
 */
public class DeletionRules {

	/** Annotation key for a reference's deletion rule. */
	public static final String ON_DELETE = "onDelete";

	/** What happens to a referring object when an object it refers to is deleted. */
	public enum Action {
		/** The reference is cleared, and the referring object stays. */
		CLEAR,
		/** The referring object is deleted too. */
		CASCADE,
		/** The deletion is refused while the referring object stays. */
		RESTRICT
	}

	private final boolean useAnnotations;
	private final Map<EReference, Action> actions = new HashMap<>();

	/** Rules read from the model's annotations. */
	public static DeletionRules fromAnnotations() {
		return new DeletionRules(true);
	}

	/** Rules set up only in code: every reference is cleared unless set otherwise. */
	public static DeletionRules clearAll() {
		return new DeletionRules(false);
	}

	protected DeletionRules(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/** Sets the rule for a non-containment reference. */
	public DeletionRules onDelete(EReference reference, Action action) {
		if (reference.isContainment() || reference.isContainer()) {
			throw new IllegalArgumentException(
					"Containment references have no deletion rule: " + reference.getName());
		}
		actions.put(reference, Objects.requireNonNull(action));
		return this;
	}

	/**
	 * Returns the rule for a reference.
	 *
	 * @throws IllegalArgumentException if its {@code onDelete} annotation is
	 *                                  not {@code clear}, {@code cascade} or
	 *                                  {@code restrict}
	 */
	public Action getAction(EReference reference) {
		Action action = actions.get(reference);
		if (action != null) {
			return action;
		}
		if (!useAnnotations || reference.isContainment() || reference.isContainer()) {
			return Action.CLEAR;
		}
		EAnnotation annotation = reference.getEAnnotation(Presentation.SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(ON_DELETE);
		if (value == null || value.isBlank()) {
			return Action.CLEAR;
		}
		try {
			return Action.valueOf(value.strip().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("onDelete of " + reference.getEContainingClass().getName() + "."
					+ reference.getName() + " must be clear, cascade or restrict, not '" + value + "'", e);
		}
	}
}
