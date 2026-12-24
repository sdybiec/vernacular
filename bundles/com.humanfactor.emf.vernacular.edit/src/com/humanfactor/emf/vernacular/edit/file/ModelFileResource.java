/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.file;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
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

import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * A model file that, while its changes are tracked, is written only if it was
 * changed. A document can hold several files, and saving it saves them all: one
 * nobody edited keeps its comments and layout. A file that is written keeps how
 * its lines end, and how each tag that didn't change is laid out and
 * which defaults it states.
 */
public final class ModelFileResource extends XMIResourceImpl {

	/** How wide a tag gets before its attributes go on to the next line, in tags that changed. */
	private static final int LINE_WIDTH = 100;

	/** Makes these resources for {@code .vernacular} files. */
	public static final class Factory extends XMIResourceFactoryImpl {

		@Override
		public Resource createResource(URI uri) {
			return new ModelFileResource(uri);
		}
	}

	public ModelFileResource(URI uri) {
		super(uri);
	}

	/** What is in the file now, a character for each byte, while it is being written; {@code null} for a new file. */
	private String before;

	@Override
	public void save(Map<?, ?> options) throws IOException {
		if (isTrackingModification() && !isModified() && exists()) {
			return;
		}
		Map<Object, Object> asBefore = options == null ? new HashMap<>() : new HashMap<>(options);
		asBefore.putIfAbsent(OPTION_LINE_WIDTH, LINE_WIDTH);
		before = read();
		int end = before == null ? -1 : before.indexOf('\n');
		if (end >= 0) {
			asBefore.put(OPTION_LINE_DELIMITER, end > 0 && before.charAt(end - 1) == '\r' ? "\r\n" : "\n");
		}
		try {
			super.save(asBefore);
		} finally {
			before = null;
		}
	}

	@Override
	public void doSave(OutputStream out, Map<?, ?> options) throws IOException {
		if (before == null) {
			super.doSave(out, options);
			return;
		}
		ByteArrayOutputStream written = new ByteArrayOutputStream();
		super.doSave(written, options);
		out.write(TagLayout.of(before, TagLayout.defaults(VernacularPackage.eINSTANCE))
				.apply(written.toString(StandardCharsets.ISO_8859_1))
				.getBytes(StandardCharsets.ISO_8859_1));
	}

	private String read() {
		if (!exists()) {
			return null;
		}
		try (InputStream in = getURIConverter().createInputStream(getURI())) {
			return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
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
