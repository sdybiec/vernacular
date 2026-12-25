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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.xmi.XMLResource;

/**
 * What an XML file held before it is written again, so that it keeps how its
 * lines end, and how each tag that didn't change is laid out and which defaults
 * it states. Comments aren't kept.
 */
public final class WrittenBefore {

	/** A character for each byte, whatever the encoding. */
	private final String text;

	private WrittenBefore(String text) {
		this.text = text;
	}

	/** What a file held, which has been read already. */
	public static WrittenBefore of(byte[] content) {
		return new WrittenBefore(new String(content, StandardCharsets.ISO_8859_1));
	}

	/** Reads what is there now, or returns {@code null} if there is no file or it can't be read. */
	public static WrittenBefore read(URIConverter converter, URI uri) {
		if (!converter.exists(uri, null)) {
			return null;
		}
		try (InputStream in = converter.createInputStream(uri)) {
			return of(in.readAllBytes());
		} catch (IOException e) {
			return null;
		}
	}

	/** Adds the save option that ends lines as the file did. */
	public void addOptions(Map<Object, Object> options) {
		int end = text.indexOf('\n');
		if (end >= 0) {
			options.put(XMLResource.OPTION_LINE_DELIMITER, end > 0 && text.charAt(end - 1) == '\r' ? "\r\n" : "\n");
		}
	}

	/**
	 * What to write, with the tags that say the same as before as they were.
	 *
	 * @param metamodel the package of the file's objects, for the defaults
	 */
	public byte[] keepIn(byte[] written, EPackage metamodel) {
		return TagLayout.of(text, TagLayout.defaults(metamodel)).apply(new String(written, StandardCharsets.ISO_8859_1))
				.getBytes(StandardCharsets.ISO_8859_1);
	}
}
