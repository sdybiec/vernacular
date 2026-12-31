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

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.osgi.framework.Bundle;

/**
 * A language made up for tests: English with an accent on every letter, and a
 * third longer, as other languages tend to be. A text on the screen with
 * letters without accents wasn't taken from a properties file, or is the
 * model's. The workbench's own texts are in it too, so that they aren't mistaken
 * for ones that were missed.
 */
final class MadeUpLanguage {

	private static final String PREFIX = "com.humanfactor.emf.vernacular.";
	/** Not for an application's users, so in English: what only developers see. */
	private static final List<String> IN_ENGLISH = List.of("expression", "model", "model.edit", "validation.edit",
			"transaction", "icons");
	private static final String PLAIN = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
	private static final String ACCENTED = "\u00e1\u0180\u00e7\u0111\u00e9\u0192\u011f\u0125\u00ed\u0135\u0137\u0142\u1e3f\u00f1\u00f6\u00fe\u024b\u0159\u0161\u0167\u00fc\u1e7d\u0175\u1e8b\u00fd\u017e"
			+ "\u00c1\u0181\u00c7\u0110\u00c9\u0191\u011e\u0124\u00cd\u0134\u0136\u0141\u1e3e\u00d1\u00d6\u00de\u024a\u0158\u0160\u0166\u00dc\u1e7c\u0174\u1e8a\u00dd\u017d";

	private MadeUpLanguage() {
	}

	/** Puts every text into the language. Call it before anything is shown. */
	static void speak() throws ReflectiveOperationException {
		for (Bundle bundle : translated()) {
			translate(messages(bundle));
		}
		for (String[] eclipses : new String[][] { { "org.eclipse.ui.workbench", "org.eclipse.ui.internal.WorkbenchMessages" },
				{ "org.eclipse.ui.views", "org.eclipse.ui.internal.views.properties.PropertiesMessages" },
				{ "org.eclipse.gef", "org.eclipse.gef.internal.GEFMessages" },
				{ "org.eclipse.gef", "org.eclipse.gef.internal.ui.palette.PaletteMessages" } }) {
			Bundle bundle = Platform.getBundle(eclipses[0]);
			if (bundle != null) {
				try {
					translate(bundle.loadClass(eclipses[1]));
				} catch (ClassNotFoundException e) {
					// It has none of that name in this version.
				}
			}
		}
	}

	/** Vernacular's bundles whose texts users see: all that this application has, but for those in English. */
	static List<Bundle> translated() {
		List<Bundle> bundles = new ArrayList<>();
		for (Bundle bundle : Platform.getBundle("org.eclipse.osgi").getBundleContext().getBundles()) {
			String name = bundle.getSymbolicName();
			if (name != null && name.startsWith(PREFIX) && !name.contains(".examples.") && !name.endsWith(".tests") && !name.endsWith(".source")
					&& !IN_ENGLISH.contains(name.substring(PREFIX.length()))) {
				bundles.add(bundle);
			}
		}
		return bundles;
	}

	/** A bundle's texts, which every one of {@link #translated()} has. */
	static Class<?> messages(Bundle bundle) throws ClassNotFoundException {
		return bundle.loadClass(bundle.getSymbolicName() + ".messages.Messages");
	}

	/** The fields of a class of messages that hold its texts. */
	static List<Field> texts(Class<?> messages) {
		List<Field> texts = new ArrayList<>();
		for (Field field : messages.getDeclaredFields()) {
			if (field.getType() == String.class && Modifier.isPublic(field.getModifiers())
					&& Modifier.isStatic(field.getModifiers()) && !Modifier.isFinal(field.getModifiers())) {
				texts.add(field);
			}
		}
		return texts;
	}

	private static void translate(Class<?> messages) throws IllegalAccessException {
		for (Field field : texts(messages)) {
			field.set(null, say((String) field.get(null)));
		}
	}

	/** A text in the language, with its places, mnemonic, links and shortcut as they were. */
	static String say(String text) {
		StringBuilder said = new StringBuilder();
		int letters = 0;
		int end = text.indexOf('\t') < 0 ? text.length() : text.indexOf('\t');
		for (int i = 0; i < end; i++) {
			char c = text.charAt(i);
			char close = c == '{' ? '}' : c == '<' ? '>' : 0;
			int to = close == 0 ? -1 : text.indexOf(close, i);
			if (to > i && (c == '{' || text.startsWith("<a>", i) || text.startsWith("</a>", i))) {
				said.append(text, i, to + 1);
				i = to;
				continue;
			}
			int at = PLAIN.indexOf(c);
			said.append(at < 0 ? c : ACCENTED.charAt(at));
			letters += at < 0 ? 0 : 1;
		}
		if (letters > 0) {
			said.append(" ").append("~".repeat(Math.max(1, letters / 3 - 1)));
		}
		return said.append(text, end, text.length()).toString();
	}
}
