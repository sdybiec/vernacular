/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.expression;

import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EPackage;

/**
 * The translations of the texts in an Ecore model that are keys, such as the
 * message {@code %isbn.pattern} of a validation rule. A package doesn't know
 * where its {@code .ecore} file was, so its translations are registered here:
 * loading a Vernacular model file registers the properties files beside it, and
 * an application without one registers its own, as in
 * {@code ModelTexts.register(LibraryPackage.eINSTANCE, properties::getProperty)}.
 */
public final class ModelTexts {

	private static final Pattern KEY = Pattern.compile("%[^\\s%]+");
	private static final Pattern ARGUMENT = Pattern.compile("\\{\\s*\\d+\\s*[,}]");
	private static final Map<EPackage, UnaryOperator<String>> TEXTS = new WeakHashMap<>();

	private ModelTexts() {
	}

	/**
	 * Registers a package's translations, in place of those registered before.
	 *
	 * @param translations gives a key's text, or {@code null} if there is none;
	 *                     {@code null} for no translations. It should not refer
	 *                     to the package, which it would keep in memory.
	 */
	public static void register(EPackage ePackage, UnaryOperator<String> translations) {
		Objects.requireNonNull(ePackage);
		synchronized (TEXTS) {
			if (translations == null) {
				TEXTS.remove(ePackage);
			} else {
				TEXTS.put(ePackage, translations);
			}
		}
	}

	/** Whether a text is a key: {@code %} and the key's name, without spaces. */
	public static boolean isKey(String text) {
		return text != null && KEY.matcher(text.strip()).matches();
	}

	/** The name of a {@linkplain #isKey key}, without its {@code %}. */
	public static String keyOf(String text) {
		return text.strip().substring(1);
	}

	/**
	 * A text as it is shown: the text itself, or for a key its translation, which
	 * is {@code null} if the package has none.
	 */
	public static String get(EPackage ePackage, String text) {
		if (!isKey(text)) {
			return text;
		}
		UnaryOperator<String> translations;
		synchronized (TEXTS) {
			translations = TEXTS.get(ePackage);
		}
		return translations == null ? null : translations.apply(keyOf(text));
	}

	/**
	 * Whether a text can be a message, which {@link java.text.MessageFormat}
	 * formats: each brace that opens outside quotes starts a numbered argument,
	 * and ends.
	 */
	public static boolean isMessage(String text) {
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\'') {
				int end = text.indexOf('\'', i + 1);
				if (end < 0) {
					return true;
				}
				i = end;
			} else if (c == '{') {
				Matcher argument = ARGUMENT.matcher(text).region(i, text.length());
				int end = text.indexOf('}', i);
				if (!argument.lookingAt() || end < 0) {
					return false;
				}
				i = end;
			}
		}
		return true;
	}
}
