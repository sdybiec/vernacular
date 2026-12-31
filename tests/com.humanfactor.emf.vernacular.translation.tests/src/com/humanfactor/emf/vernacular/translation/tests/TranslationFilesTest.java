/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.translation.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.osgi.framework.Bundle;

/** Checks the files that hold the texts, and each language's against the English ones. */
class TranslationFilesTest {

	private static final Pattern PLACE = Pattern.compile("\\{\\d+\\}");
	/** An attribute of plugin.xml that users see. */
	private static final Pattern NAME = Pattern.compile("(?<!<extension-point id=\"\\w{1,40}\")\\s(name|label|description|tooltip)=\"([^\"]*)\"");

	private static Properties read(URL file) throws IOException {
		Properties texts = new Properties();
		try (InputStream in = file.openStream()) {
			// As Eclipse reads them.
			texts.load(new InputStreamReader(in, StandardCharsets.UTF_8));
		}
		return texts;
	}

	private static Set<String> places(String text) {
		return PLACE.matcher(text).results().map(java.util.regex.MatchResult::group).collect(Collectors.toCollection(TreeSet::new));
	}

	private static List<URL> files(Bundle bundle, String folder, String pattern) {
		var found = bundle.findEntries(folder, pattern, false);
		return found == null ? List.of() : Collections.list(found);
	}

	private static String folder(Bundle bundle) {
		return "/" + bundle.getSymbolicName().replace('.', '/') + "/messages";
	}

	@Test
	void everyTextIsInThePropertiesFileAndUsed() throws Exception {
		List<Bundle> bundles = MadeUpLanguage.translated();
		assertEquals(11, bundles.size(), bundles.toString());
		for (Bundle bundle : bundles) {
			Set<String> fields = MadeUpLanguage.texts(MadeUpLanguage.messages(bundle)).stream()
					.map(java.lang.reflect.Field::getName).collect(Collectors.toCollection(TreeSet::new));
			Properties english = read(bundle.getEntry(folder(bundle) + "/messages.properties"));
			assertEquals(fields, new TreeSet<>(english.stringPropertyNames()), bundle.getSymbolicName());
		}
	}

	/** In a text with places an apostrophe is written twice, and is lost if it isn't. */
	@Test
	void apostrophesAreDoubledWhereThereArePlaces() throws Exception {
		List<String> wrong = new ArrayList<>();
		for (Bundle bundle : MadeUpLanguage.translated()) {
			for (URL file : files(bundle, folder(bundle), "messages*.properties")) {
				Properties texts = read(file);
				for (String key : texts.stringPropertyNames()) {
					String text = texts.getProperty(key);
					boolean single = text.replace("''", "").contains("'");
					if (places(text).isEmpty() ? text.contains("''") : single) {
						wrong.add(file.getPath() + " " + key + ": " + text);
					}
				}
			}
		}
		assertEquals(List.of(), wrong);
	}

	/** Another language has the same texts, with the same places: one left out would show in English, or without its value. */
	@Test
	void everyLanguageHasTheSameTextsAndPlaces() throws Exception {
		List<String> wrong = new ArrayList<>();
		for (Bundle bundle : MadeUpLanguage.translated()) {
			compare(bundle, folder(bundle), "messages", wrong);
			compare(bundle, "/", "plugin", wrong);
		}
		assertEquals(List.of(), wrong);
	}

	/** German comes with Vernacular, in each bundle that has texts for users. */
	@Test
	void everyBundleIsInGerman() {
		List<String> missing = new ArrayList<>();
		for (Bundle bundle : MadeUpLanguage.translated()) {
			if (bundle.getEntry(folder(bundle) + "/messages_de.properties") == null) {
				missing.add(bundle.getSymbolicName() + " messages");
			}
			if (bundle.getEntry("plugin.properties") != null && bundle.getEntry("plugin_de.properties") == null) {
				missing.add(bundle.getSymbolicName() + " plugin");
			}
		}
		assertEquals(List.of(), missing);
	}

	/** Eclipse looks for a bundle's names elsewhere unless its manifest says where they are, and then shows the keys. */
	@Test
	void eachManifestSaysWhereTheNamesAre() {
		for (Bundle bundle : MadeUpLanguage.translated()) {
			if (bundle.getEntry("plugin.properties") != null) {
				assertEquals("plugin", bundle.getHeaders("").get("Bundle-Localization"), bundle.getSymbolicName());
			}
		}
	}

	private static void compare(Bundle bundle, String folder, String name, List<String> wrong) throws IOException {
		URL first = bundle.getEntry(folder + "/" + name + ".properties");
		if (first == null) {
			return;
		}
		Properties english = read(first);
		for (URL file : files(bundle, folder, name + "_*.properties")) {
			Properties other = read(file);
			for (String key : english.stringPropertyNames()) {
				if (!other.containsKey(key)) {
					wrong.add(file.getPath() + " has no " + key);
				} else if (!key.equals("CommandLabels_severalWithoutPlural") // which may say the name instead of an English plural
						&& !places(other.getProperty(key)).equals(places(english.getProperty(key)))) {
					wrong.add(file.getPath() + " has other places in " + key);
				}
			}
			for (String key : other.stringPropertyNames()) {
				if (!english.containsKey(key)) {
					wrong.add(file.getPath() + " has " + key + ", which isn't used");
				}
			}
		}
	}

	@Test
	void namesInPluginXmlAreInPluginProperties() throws Exception {
		int names = 0;
		for (Bundle bundle : MadeUpLanguage.translated()) {
			URL plugin = bundle.getEntry("plugin.xml");
			if (plugin == null) {
				continue;
			}
			String xml;
			try (InputStream in = plugin.openStream()) {
				xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
			Properties texts = bundle.getEntry("plugin.properties") == null ? new Properties()
					: read(bundle.getEntry("plugin.properties"));
			Matcher name = NAME.matcher(xml);
			while (name.find()) {
				String value = name.group(2);
				if (name.group(1).equals("name") && value.matches("[a-z][A-Za-z.]*")) {
					continue; // a parameter's or property's name
				}
				assertTrue(value.startsWith("%") && texts.containsKey(value.substring(1)),
						bundle.getSymbolicName() + " plugin.xml: " + value);
				names++;
			}
		}
		assertTrue(names > 10, "names in plugin.xml: " + names);
	}
}
