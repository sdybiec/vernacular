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

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.ecore.EObject;

/**
 * Finds the objects a search could match without loading the whole model,
 * such as a shared model's server does, for a {@link Finder} to check.
 * <p>
 * The candidates may include objects that don't match, but never leave out one
 * that does, unless a note says what was left out: the finder checks each
 * candidate as it would in a local search, and reports only those that match.
 */
@FunctionalInterface
public interface ServerSearch {

	/**
	 * Finds the candidates for a search of {@code scope} and everything it
	 * contains.
	 *
	 * @return the candidates, or {@code null} to search locally, loading
	 *         everything, as the finder does without a server search
	 */
	Candidates candidates(EObject scope, FindQuery query);

	/**
	 * Objects to check, and notes on how they were found, such as what was
	 * searched only in objects already loaded.
	 */
	record Candidates(Collection<? extends EObject> objects, List<String> notes) {

		public Candidates {
			objects = List.copyOf(Objects.requireNonNull(objects, "objects"));
			notes = List.copyOf(notes == null ? List.of() : notes);
		}
	}
}
