/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation;

import java.util.Objects;
import java.util.function.BiConsumer;

import org.eclipse.emf.ecore.EObject;

/**
 * One validation check for objects of type {@code T}.
 * <p>
 * Rules report problems rather than return them, so one rule can report
 * several problems, or none. A rule should only read the model.
 *
 * @param <T> the type of object the rule checks
 */
public interface Rule<T extends EObject> {

	/**
	 * Returns a stable identifier, such as {@code "library.Book.isbnFormat"}.
	 * Identifiers let tools and tests refer to a rule and are recorded on every
	 * problem the rule reports.
	 */
	String getId();

	/**
	 * Returns a category used to group rules, for example in a preferences page.
	 */
	default String getCategory() {
		return "General";
	}

	/**
	 * Returns a sentence describing what the rule checks.
	 */
	default String getDescription() {
		return getId();
	}

	/**
	 * Checks one object and reports any problems found.
	 */
	void check(T object, ProblemReporter reporter);

	/**
	 * Creates a rule from a lambda.
	 */
	static <T extends EObject> Rule<T> of(String id, BiConsumer<? super T, ProblemReporter> check) {
		return of(id, "General", id, check);
	}

	/**
	 * Creates a rule from a lambda, with a category and description.
	 */
	static <T extends EObject> Rule<T> of(String id, String category, String description,
			BiConsumer<? super T, ProblemReporter> check) {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(category, "category");
		Objects.requireNonNull(description, "description");
		Objects.requireNonNull(check, "check");
		return new Rule<>() {
			@Override
			public String getId() {
				return id;
			}

			@Override
			public String getCategory() {
				return category;
			}

			@Override
			public String getDescription() {
				return description;
			}

			@Override
			public void check(T object, ProblemReporter reporter) {
				check.accept(object, reporter);
			}

			@Override
			public String toString() {
				return "Rule[" + id + "]";
			}
		};
	}
}
