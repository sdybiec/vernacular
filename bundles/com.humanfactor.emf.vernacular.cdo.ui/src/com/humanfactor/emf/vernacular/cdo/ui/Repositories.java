/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.emf.common.util.URI;
import org.osgi.service.prefs.BackingStoreException;

/**
 * The CDO repositories {@link SharedModels} offers, kept in the workspace's
 * preferences as addresses with spaces between them. A product can name some
 * from the start in its {@code plugin_customization.ini}, as
 * {@code com.humanfactor.emf.vernacular.cdo.ui/repositories=cdo://models.example.com/library}.
 */
final class Repositories {

	static final String BUNDLE = "com.humanfactor.emf.vernacular.cdo.ui";
	static final String KEY = "repositories";

	private Repositories() {
	}

	static List<URI> get() {
		List<URI> repositories = new ArrayList<>();
		for (String address : Platform.getPreferencesService().getString(BUNDLE, KEY, "", null).split("\\s+")) {
			URI repository = parse(address);
			if (repository != null && !repositories.contains(repository)) {
				repositories.add(repository);
			}
		}
		return repositories;
	}

	static void add(URI repository) {
		List<URI> repositories = get();
		if (repositories.contains(repository)) {
			return;
		}
		repositories.add(repository);
		IEclipsePreferences preferences = InstanceScope.INSTANCE.getNode(BUNDLE);
		preferences.put(KEY, String.join(" ", repositories.stream().map(URI::toString).toList()));
		try {
			preferences.flush();
		} catch (BackingStoreException e) {
			// It is offered until the application closes.
		}
	}

	/** The repository that an address names or is in, {@code cdo://<server>/<repository>}, or {@code null} if none. */
	static URI parse(String address) {
		URI uri;
		try {
			uri = URI.createURI(address.strip());
		} catch (IllegalArgumentException e) {
			return null;
		}
		if (!"cdo".equalsIgnoreCase(uri.scheme()) || !uri.hasAuthority() || uri.authority().isBlank()
				|| uri.segmentCount() == 0 || uri.segment(0).isBlank() || uri.hasQuery() || uri.hasFragment()) {
			return null;
		}
		return uri.trimSegments(uri.segmentCount() - 1);
	}
}
