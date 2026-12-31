/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.find;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;

/**
 * What to search for: text, found case-insensitively in labels and attribute
 * values, or a condition that objects must meet.
 * <ul>
 * <li>{@link #text(String)}: {@code dune} finds "Dune" and "Children of
 * Dune".</li>
 * <li>{@link #condition(String)}: a condition as decorators write it, such as
 * {@code not lost} or {@code any books: overdue}. It is read against each
 * object's class, and objects of classes it does not apply to are
 * skipped.</li>
 * <li>{@link #matching(Predicate)}: a condition in code.</li>
 * </ul>
 */
public final class FindQuery {

	private final String text;
	private final String conditionText;
	private final Predicate<EObject> predicate;
	// In the order the classes were tried, so the reason a condition applies to nothing names the first.
	private final Map<EClass, Optional<Condition>> conditions = new LinkedHashMap<>();

	private FindQuery(String text, String conditionText, Predicate<EObject> predicate) {
		this.text = text;
		this.conditionText = conditionText;
		this.predicate = predicate;
	}

	/** Objects whose label or an attribute value contains the text, ignoring case. */
	public static FindQuery text(String text) {
		if (Objects.requireNonNull(text, "text").isBlank()) {
			throw new IllegalArgumentException(Messages.FindQuery_nothing);
		}
		return new FindQuery(text.strip().toLowerCase(Locale.ROOT), null, null);
	}

	/**
	 * Objects that meet a condition written as decorators write it.
	 *
	 * @throws IllegalArgumentException if the condition is blank
	 */
	public static FindQuery condition(String condition) {
		if (Objects.requireNonNull(condition, "condition").isBlank()) {
			throw new IllegalArgumentException(Messages.FindQuery_noCondition);
		}
		return new FindQuery(null, condition.strip(), null);
	}

	/** Objects that meet a condition in code. */
	public static FindQuery matching(Predicate<EObject> predicate) {
		return new FindQuery(null, null, Objects.requireNonNull(predicate, "predicate"));
	}

	/** The text to find, in lower case, or {@code null} for a condition. */
	public String getText() {
		return text;
	}

	/** The condition as written, or {@code null}. */
	public String getConditionText() {
		return conditionText;
	}

	/** Whether this query is a condition, written or in code, rather than text. */
	public boolean isCondition() {
		return text == null;
	}

	/** Whether a string contains the text to find; {@code false} for a condition. */
	public boolean matchesText(String candidate) {
		return text != null && candidate != null && candidate.toLowerCase(Locale.ROOT).contains(text);
	}

	/**
	 * Whether an object meets the condition; {@code false} for text, or when a
	 * written condition does not apply to the object's class.
	 */
	public boolean meetsCondition(EObject object) {
		if (predicate != null) {
			return predicate.test(object);
		}
		if (conditionText == null) {
			return false;
		}
		return conditions.computeIfAbsent(object.eClass(), this::parse).map(c -> c.test(object)).orElse(false);
	}

	/**
	 * Whether a written condition applies to at least one class it was tried
	 * on; {@code true} for text and conditions in code.
	 */
	public boolean appliedToAny() {
		return conditionText == null || conditions.values().stream().anyMatch(Optional::isPresent);
	}

	/** Why the written condition did not apply, from the first class tried that it does not apply to, or {@code null}. */
	String whyNotApplied() {
		for (EClass eClass : conditions.keySet()) {
			try {
				Preferences.condition(eClass, conditionText);
			} catch (IllegalArgumentException e) {
				return e.getMessage();
			}
		}
		return null;
	}

	private Optional<Condition> parse(EClass eClass) {
		try {
			return Optional.of(Preferences.condition(eClass, conditionText));
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
	}

	@Override
	public String toString() {
		return text != null ? text : conditionText != null ? conditionText : Messages.FindQuery_aCondition;
	}
}
