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

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

import com.humanfactor.emf.vernacular.expression.path.ModelPath;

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
	 * Returns the paths the rule reads, each starting at the class it is for. An
	 * object's rules are checked again when the object or anything in it
	 * changes; name the paths that lead further, such as {@code author.name}, so
	 * that they are also checked when what is there changes.
	 */
	default List<ModelPath> getPaths() {
		return List.of();
	}

	/**
	 * Returns this rule with the paths it reads, as in
	 * {@code reading(LibraryPackage.Literals.BOOK, "author.name")}.
	 *
	 * @throws IllegalArgumentException if a path is not one from the class
	 */
	default Rule<T> reading(EClass eClass, String... paths) {
		return reading(Stream.of(paths).map(path -> ModelPath.parse(eClass, path)).toList());
	}

	/**
	 * Returns whether the rule reports two objects in one list that have equal
	 * values of these attributes, as {@link Rules#uniqueBy} does. Its problem then
	 * takes the place of the one from the reference's key policy.
	 */
	default boolean checksKey(EReference reference, List<EAttribute> keys) {
		return false;
	}

	/** Returns this rule with the {@linkplain #getPaths() paths} it reads. */
	default Rule<T> reading(List<ModelPath> paths) {
		Rule<T> rule = this;
		List<ModelPath> read = List.copyOf(paths);
		return new Rule<>() {
			@Override
			public String getId() {
				return rule.getId();
			}

			@Override
			public String getCategory() {
				return rule.getCategory();
			}

			@Override
			public String getDescription() {
				return rule.getDescription();
			}

			@Override
			public List<ModelPath> getPaths() {
				return read;
			}

			@Override
			public boolean checksKey(EReference reference, List<EAttribute> keys) {
				return rule.checksKey(reference, keys);
			}

			@Override
			public void check(T object, ProblemReporter reporter) {
				rule.check(object, reporter);
			}

			@Override
			public String toString() {
				return rule.toString();
			}
		};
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
