/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;

/**
 * A model file that, while its changes are tracked, is written only if it was
 * changed. A document can hold several files, and saving it saves them all: one
 * nobody edited keeps its comments and layout. A file that is written keeps how
 * its lines end.
 */
public final class ModelFileResource extends XMIResourceImpl {

	/** Makes these resources for {@code .vernacular} files. */
	public static final class Factory extends XMIResourceFactoryImpl {

		@Override
		public Resource createResource(URI uri) {
			return new ModelFileResource(uri);
		}
	}

	ModelFileResource(URI uri) {
		super(uri);
	}

	@Override
	public void save(Map<?, ?> options) throws IOException {
		if (isTrackingModification() && !isModified() && exists()) {
			return;
		}
		String delimiter = lineDelimiter();
		if (delimiter == null) {
			super.save(options);
			return;
		}
		Map<Object, Object> asBefore = options == null ? new HashMap<>() : new HashMap<>(options);
		asBefore.put(OPTION_LINE_DELIMITER, delimiter);
		super.save(asBefore);
	}

	/** How lines end in the file now, or {@code null} for a new file, which gets what the workspace's settings say. */
	private String lineDelimiter() {
		if (!exists()) {
			return null;
		}
		try (InputStream in = getURIConverter().createInputStream(getURI())) {
			String text = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
			int end = text.indexOf('\n');
			return end < 0 ? null : end > 0 && text.charAt(end - 1) == '\r' ? "\r\n" : "\n";
		} catch (IOException e) {
			return null;
		}
	}

	private boolean exists() {
		return getURIConverter().exists(getURI(), null);
	}

	/** Computed features, such as the class a name stands for, aren't in the file. */
	@Override
	protected Adapter createModificationTrackingAdapter() {
		return new ModificationTrackingAdapter() {
			@Override
			public void notifyChanged(Notification notification) {
				if (!(notification.getFeature() instanceof EStructuralFeature feature)
						|| !feature.isDerived() && !feature.isTransient()) {
					super.notifyChanged(notification);
				}
			}
		};
	}
}
