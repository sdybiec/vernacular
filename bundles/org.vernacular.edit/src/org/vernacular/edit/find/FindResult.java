/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.find;

import java.util.List;
import java.util.Objects;

import org.eclipse.emf.ecore.EObject;

/**
 * What a search found: its matches in order, and a problem to show when it
 * could not search as asked, such as a condition that applies to nothing.
 */
public record FindResult(FindQuery query, EObject scope, List<FindMatch> matches, String problem) {

	public FindResult {
		Objects.requireNonNull(query, "query");
		Objects.requireNonNull(scope, "scope");
		matches = List.copyOf(matches);
	}

	/** A summary such as {@code 2 matches for "dune"}. */
	public String describe() {
		int count = matches.size();
		return (count == 0 ? "No matches" : count == 1 ? "1 match" : count + " matches") + " for \"" + query + "\"";
	}
}
