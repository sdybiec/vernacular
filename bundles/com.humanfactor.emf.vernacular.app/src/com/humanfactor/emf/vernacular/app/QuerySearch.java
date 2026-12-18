/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.BasicMonitor;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.OclSearch;
import com.humanfactor.emf.vernacular.edit.find.ServerSearch;

import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentQueries;

/**
 * Finds a shared model's candidates on its server (Bindery's ON-05), so Find
 * loads only the objects that could match instead of the whole model.
 * <p>
 * A {@link ModelDocument} sets one on its {@linkplain ModelDocument#getFinder
 * finder}; it searches on the server only while the document's engine runs
 * queries, as Bindery's CDO engine does, and locally otherwise. A text search
 * on the server sees only text attributes, so labels and other values are also
 * searched in the objects already loaded, which a shared model's support, such
 * as {@code SharedModels}, supplies with {@link #setLoaded}.
 */
public final class QuerySearch implements ServerSearch {

	/** The note on a text search run on the server. */
	public static final String TEXT_NOTE = "The server searched text attributes; labels and other values were "
			+ "searched only in objects already loaded.";

	/** The note on a condition that the server couldn't check in full. */
	public static final String PARTIAL_NOTE = "Part of the condition couldn't run on the server, so it was checked "
			+ "here on the objects the server found.";

	private final Supplier<EDocumentQueries> queries;
	private volatile Function<EObject, Collection<? extends EObject>> loaded = scope -> List.of();

	/**
	 * @param queries the document's queries, or {@code null} while it has none
	 */
	public QuerySearch(Supplier<EDocumentQueries> queries) {
		this.queries = Objects.requireNonNull(queries, "queries");
	}

	/**
	 * Sets what gives the objects of a scope's model already loaded, which a
	 * text search also checks.
	 */
	public QuerySearch setLoaded(Function<EObject, Collection<? extends EObject>> loaded) {
		this.loaded = Objects.requireNonNull(loaded, "loaded");
		return this;
	}

	@Override
	public Candidates candidates(EObject scope, FindQuery query) {
		EDocumentQueries server = queries.get();
		OclSearch search = server == null ? null : OclSearch.of(scope, query);
		if (search == null) {
			return null;
		}
		Set<EObject> found = new LinkedHashSet<>();
		found.add(scope);
		try {
			found.addAll(server.query(search.expression(), scope, search.parameters(), new BasicMonitor()));
		} catch (EDocumentException e) {
			found.clear();
			TreeIterator<EObject> all = EcoreUtil.getAllProperContents(List.of(scope), false);
			all.forEachRemaining(found::add);
			return new Candidates(found, List.of("The server couldn't run the search, so it was searched here: "
					+ e.getMessage()));
		}
		List<String> notes = new ArrayList<>();
		if (search.text()) {
			found.addAll(loaded.apply(scope));
			notes.add(TEXT_NOTE);
		} else if (!search.exact()) {
			notes.add(PARTIAL_NOTE);
		}
		return new Candidates(found, notes);
	}
}
