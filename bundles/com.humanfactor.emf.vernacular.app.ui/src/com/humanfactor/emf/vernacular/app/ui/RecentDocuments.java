/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.IDialogSettings;

/** The models opened most recently, newest first, kept in dialog settings. */
public final class RecentDocuments {

	private static final String KEY = "recentDocuments";

	private final IDialogSettings settings;
	private final int size;

	/** Keeps up to {@code size} models in the settings. */
	public RecentDocuments(IDialogSettings settings, int size) {
		if (size < 1) {
			throw new IllegalArgumentException("size " + size);
		}
		this.settings = settings;
		this.size = size;
	}

	/** The models, newest first. */
	public List<URI> get() {
		String[] stored = settings.getArray(KEY);
		List<URI> uris = new ArrayList<>();
		if (stored != null) {
			for (String uri : stored) {
				if (uris.size() < size) {
					uris.add(URI.createURI(uri));
				}
			}
		}
		return uris;
	}

	/** Puts a model first. */
	public void add(URI uri) {
		List<URI> uris = get();
		uris.remove(uri);
		uris.add(0, uri);
		store(uris.subList(0, Math.min(size, uris.size())));
	}

	/** Forgets a model, such as one that no longer exists. */
	public void remove(URI uri) {
		List<URI> uris = get();
		uris.remove(uri);
		store(uris);
	}

	private void store(List<URI> uris) {
		settings.put(KEY, uris.stream().map(URI::toString).toArray(String[]::new));
	}
}
