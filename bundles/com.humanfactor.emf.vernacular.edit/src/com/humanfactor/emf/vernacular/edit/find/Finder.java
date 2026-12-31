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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * Searches an object and everything it contains, headlessly.
 * <p>
 * Text is found in each object's label, as the item providers give it, and in
 * the values of its attributes; a condition is checked against each object.
 * Matches come in tree order, then whatever the {@linkplain SearchProvider
 * search providers} add, each object once.
 * <p>
 * With a {@linkplain #setServerSearch server search}, such as a shared model
 * has, the finder checks only the candidates it finds instead of loading
 * everything; matches then come in no particular order, and the result's notes
 * say what the server couldn't search.
 *
 * <pre>
 * FindResult result = finder.find(library, FindQuery.text("dune"), labels);
 * </pre>
 */
public final class Finder {

	/** Where a match in an object's label is. */
	public static final String LABEL = Messages.Finder_label;

	/** Where a match of a condition is. */
	public static final String CONDITION = Messages.Finder_condition;

	private final List<SearchProvider> providers = new CopyOnWriteArrayList<>();

	private volatile ServerSearch serverSearch;

	/**
	 * Sets what finds the candidates to check instead of loading everything, or
	 * {@code null} to search locally.
	 */
	public Finder setServerSearch(ServerSearch search) {
		this.serverSearch = search;
		return this;
	}

	/** What finds the candidates to check, or {@code null}. */
	public ServerSearch getServerSearch() {
		return serverSearch;
	}

	/** Adds a search provider, asked after the built-in search. */
	public Finder addProvider(SearchProvider provider) {
		providers.add(Objects.requireNonNull(provider, "provider"));
		return this;
	}

	/** Removes a search provider. */
	public Finder removeProvider(SearchProvider provider) {
		providers.remove(provider);
		return this;
	}

	/** The search providers, in the order they are asked. */
	public List<SearchProvider> getProviders() {
		return List.copyOf(providers);
	}

	/**
	 * Searches {@code scope} and everything it contains.
	 *
	 * @param labels the adapter factory whose item providers give labels, or
	 *               {@code null} to search attribute values only
	 */
	public FindResult find(EObject scope, FindQuery query, AdapterFactory labels) {
		Objects.requireNonNull(scope, "scope");
		Objects.requireNonNull(query, "query");
		Map<EObject, FindMatch> found = new LinkedHashMap<>();
		ServerSearch search = serverSearch;
		ServerSearch.Candidates candidates = search == null ? null : search.candidates(scope, query);
		Iterator<? extends EObject> objects = candidates == null
				? EcoreUtil.getAllProperContents(List.of(scope), false)
				: candidates.objects().iterator();
		while (objects.hasNext()) {
			EObject object = objects.next();
			if (candidates != null && (found.containsKey(object) || !EcoreUtil.isAncestor(scope, object))) {
				continue;
			}
			FindMatch match = query.isCondition() ? condition(object, query) : text(object, query, labels);
			if (match != null) {
				found.put(object, match);
			}
		}
		for (SearchProvider provider : providers) {
			for (FindMatch match : provider.find(scope, query)) {
				found.putIfAbsent(match.object(), match);
			}
		}
		String problem = null;
		if (found.isEmpty() && !query.appliedToAny()) {
			String why = query.whyNotApplied();
			problem = why == null ? NLS.bind(Messages.Finder_appliesToNothing, query.getConditionText())
					: NLS.bind(Messages.Finder_appliesToNothingBecause, query.getConditionText(), why);
		}
		return new FindResult(query, scope, new ArrayList<>(found.values()), problem,
				candidates == null ? List.of() : candidates.notes());
	}

	private static FindMatch condition(EObject object, FindQuery query) {
		return query.meetsCondition(object) ? new FindMatch(object, CONDITION) : null;
	}

	private static FindMatch text(EObject object, FindQuery query, AdapterFactory labels) {
		if (labels != null && labels.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider provider
				&& query.matchesText(provider.getText(object))) {
			return new FindMatch(object, LABEL);
		}
		for (EAttribute attribute : object.eClass().getEAllAttributes()) {
			if (!attribute.isDerived() && !object.eIsSet(attribute) || FeatureMaps.isFeatureMap(attribute)
					|| ValueEditors.isPassword(attribute)) {
				// A feature map's objects are searched themselves. A password's text is never
				// matched, so a search can't reveal it.
				continue;
			}
			Object value;
			try {
				value = object.eGet(attribute);
			} catch (RuntimeException e) {
				continue;
			}
			Collection<?> values = value instanceof Collection<?> many ? many : List.of(value == null ? "" : value);
			for (Object each : values) {
				if (query.matchesText(text(attribute, each))) {
					return new FindMatch(object, DisplayNames.name(attribute));
				}
			}
		}
		return null;
	}

	private static String text(EAttribute attribute, Object value) {
		if (value == null || "".equals(value)) {
			return null;
		}
		if (attribute.getEAttributeType() instanceof EEnum eEnum) {
			return DisplayNames.enumerator(eEnum, value);
		}
		try {
			return EcoreUtil.convertToString(attribute.getEAttributeType(), value);
		} catch (RuntimeException e) {
			return String.valueOf(value);
		}
	}
}
