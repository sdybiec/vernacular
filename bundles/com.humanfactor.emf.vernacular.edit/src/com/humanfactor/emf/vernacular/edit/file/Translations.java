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
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.URIConverter;

/**
 * The translations for one Vernacular model file: the properties files beside
 * it with the file's name, such as {@code library.properties} and
 * {@code library_de.properties} beside {@code library.vernacular}. A key is
 * looked up as a resource bundle would: the most specific locale first.
 * Properties files are read as UTF-8.
 */
final class Translations {

	private final URI base;
	private final List<Properties> chain = new ArrayList<>();
	private boolean found;

	private Translations(URI base) {
		this.base = base;
	}

	/** The translations beside a file, for a locale; none for a file with no URI. */
	static Translations beside(URI file, URIConverter converter, Locale locale) {
		Translations translations = new Translations(file == null ? null : file.trimFileExtension());
		if (file == null) {
			return translations;
		}
		List<String> suffixes = new ArrayList<>();
		if (!locale.getLanguage().isEmpty()) {
			if (!locale.getCountry().isEmpty()) {
				if (!locale.getVariant().isEmpty()) {
					suffixes.add("_" + locale.getLanguage() + "_" + locale.getCountry() + "_" + locale.getVariant());
				}
				suffixes.add("_" + locale.getLanguage() + "_" + locale.getCountry());
			}
			suffixes.add("_" + locale.getLanguage());
		}
		suffixes.add("");
		for (String suffix : suffixes) {
			URI uri = translations.base.trimSegments(1)
					.appendSegment(translations.base.lastSegment() + suffix + ".properties");
			if (converter.exists(uri, null)) {
				Properties properties = new Properties();
				try (InputStream in = converter.createInputStream(uri)) {
					properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
					translations.chain.add(properties);
					translations.found = true;
				} catch (IOException e) {
					// An unreadable file is treated as missing: its keys are reported as such.
				}
			}
		}
		return translations;
	}

	/** Whether any properties file was found beside the Vernacular model file. */
	boolean found() {
		return found;
	}

	/** The name of the properties file translations are looked up in, for messages. */
	String fileName() {
		return base == null ? "a properties file" : base.lastSegment() + ".properties";
	}

	/** The text for a key in the first of these that has it, or {@code null}. */
	static String get(List<Translations> all, String key) {
		return all.stream().map(each -> each.get(key)).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/** The text for a key, or {@code null} if no properties file has it. */
	String get(String key) {
		for (Properties properties : chain) {
			String text = properties.getProperty(key);
			if (text != null) {
				return text;
			}
		}
		return null;
	}
}
