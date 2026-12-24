/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tree;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * A filter the user can switch on and off in the navigator: while it is on,
 * objects of its class that meet its condition are not shown. Filters only
 * change what the tree shows: counts, deletion and the model still see every
 * object. Filters with the same name, on several classes, are switched
 * together.
 *
 * @param name      the name shown in the navigator's menu, such as
 *                  "Hide Returned Loans"
 * @param eClass    the class whose objects, and its subclasses', it hides
 * @param condition when an object is hidden
 * @param paths     the paths the condition reads; the tree is refreshed when a
 *                  value on one changes
 * @param on        whether it is on when the application starts
 */
public record TreeFilter(String name, EClass eClass, Predicate<? super EObject> condition, List<ModelPath> paths,
		boolean on) {

	public TreeFilter {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("A filter needs a name");
		}
		Objects.requireNonNull(eClass, "eClass");
		Objects.requireNonNull(condition, "condition");
		paths = List.copyOf(paths);
	}

	/** A filter whose condition is written without code, such as {@code "status = returned"}. */
	public static TreeFilter when(String name, EClass eClass, String condition, boolean on) {
		Condition parsed = Preferences.condition(eClass, condition);
		return new TreeFilter(name, eClass, parsed, parsed.getPaths(), on);
	}

	/** A filter whose condition is code, reading the paths named. */
	public static TreeFilter when(String name, EClass eClass, Predicate<? super EObject> condition, boolean on,
			String... paths) {
		List<ModelPath> parsed = new ArrayList<>();
		for (String path : paths) {
			parsed.add(ModelPath.parse(eClass, path));
		}
		return new TreeFilter(name, eClass, condition, parsed, on);
	}

	/**
	 * Reads filters written as in a {@code filters} annotation: entries
	 * separated by {@code ;}, each {@code NAME when CONDITION [on]}, such as
	 * {@code Hide Returned when status = returned on}.
	 *
	 * @throws IllegalArgumentException naming the entry and its problem
	 */
	public static List<TreeFilter> parseList(EClass eClass, String spec) {
		List<TreeFilter> filters = new ArrayList<>();
		for (String entry : spec.split(";")) {
			entry = entry.strip();
			if (entry.isEmpty()) {
				continue;
			}
			int when = entry.indexOf(" when ");
			if (when < 0) {
				throw new IllegalArgumentException("In '" + entry + "', expected NAME when CONDITION [on]");
			}
			String condition = entry.substring(when + " when ".length()).strip();
			boolean on = condition.endsWith(" on") || condition.equals("on");
			if (on) {
				condition = condition.substring(0, condition.length() - 2).strip();
			}
			try {
				filters.add(when(entry.substring(0, when).strip(), eClass, condition, on));
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("In '" + entry + "', " + e.getMessage(), e);
			}
		}
		return List.copyOf(filters);
	}

	/** Whether this filter hides an object, when it is on. */
	public boolean hides(EObject object) {
		return eClass.isSuperTypeOf(object.eClass()) && condition.test(object);
	}
}
