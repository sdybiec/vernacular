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

import java.util.List;
import java.util.Objects;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * What a search found: its matches in order, a problem to show when it could
 * not search as asked, such as a condition that applies to nothing, and notes
 * on how it searched, such as a shared model's server finding the candidates.
 */
public record FindResult(FindQuery query, EObject scope, List<FindMatch> matches, String problem,
		List<String> notes) {

	public FindResult {
		Objects.requireNonNull(query, "query");
		Objects.requireNonNull(scope, "scope");
		matches = List.copyOf(matches);
		notes = List.copyOf(notes == null ? List.of() : notes);
	}

	/** A result without notes. */
	public FindResult(FindQuery query, EObject scope, List<FindMatch> matches, String problem) {
		this(query, scope, matches, problem, List.of());
	}

	/** A summary such as {@code 2 matches for "dune"}. */
	public String describe() {
		int count = matches.size();
		return count == 0 ? NLS.bind(Messages.FindResult_none, query) : count == 1 ? NLS.bind(Messages.FindResult_one,
				query) : NLS.bind(Messages.FindResult_several, count, query);
	}
}
