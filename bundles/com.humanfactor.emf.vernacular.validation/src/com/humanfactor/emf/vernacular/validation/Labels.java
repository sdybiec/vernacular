/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation;

import java.util.Locale;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * Supplies the words used for objects and features in problem messages, so that
 * messages speak the user's language rather than the metamodel's.
 * <p>
 * The edit layer provides an implementation backed by item providers; the
 * {@link #DEFAULT} implementation derives readable text from model names.
 */
public interface Labels {

	/**
	 * Returns the label of an object, for example {@code "Book 'Dune'"}.
	 */
	String objectLabel(EObject object);

	/**
	 * Returns the label of a feature, for example {@code "Title"}.
	 *
	 * @param owner   the object whose feature is described; may be {@code null}
	 *                when no instance is at hand
	 * @param feature the feature
	 */
	String featureLabel(EObject owner, EStructuralFeature feature);

	/**
	 * Labels derived from model names: {@code firstName} becomes
	 * {@code "First name"}, and objects are shown by class label plus their
	 * {@code name} attribute when they have one.
	 */
	Labels DEFAULT = new Labels() {

		@Override
		public String objectLabel(EObject object) {
			if (object == null) {
				return "";
			}
			String classLabel = humanize(object.eClass().getName());
			EStructuralFeature nameFeature = object.eClass().getEStructuralFeature("name");
			if (nameFeature != null && !nameFeature.isMany()) {
				Object name = object.eGet(nameFeature, false);
				if (name != null && !name.toString().isBlank()) {
					return classLabel + " '" + name + "'";
				}
			}
			return classLabel;
		}

		@Override
		public String featureLabel(EObject owner, EStructuralFeature feature) {
			return humanize(feature.getName());
		}
	};

	/**
	 * Turns a camel-case model name into sentence case: {@code "publishedOn"}
	 * becomes {@code "Published on"} and {@code "ISBNCode"} becomes
	 * {@code "ISBN code"}.
	 */
	static String humanize(String name) {
		if (name == null || name.isEmpty()) {
			return "";
		}
		StringBuilder words = new StringBuilder(name.length() + 8);
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			if (c == '_') {
				words.append(' ');
				continue;
			}
			boolean boundary = i > 0 && Character.isUpperCase(c)
					&& (Character.isLowerCase(name.charAt(i - 1))
							|| (i + 1 < name.length() && Character.isLowerCase(name.charAt(i + 1))
									&& Character.isUpperCase(name.charAt(i - 1))));
			if (boundary) {
				words.append(' ');
			}
			words.append(c);
		}
		String[] parts = words.toString().trim().split("\\s+");
		StringBuilder result = new StringBuilder();
		for (int i = 0; i < parts.length; i++) {
			String part = parts[i];
			boolean acronym = part.length() > 1 && part.equals(part.toUpperCase(Locale.ROOT));
			if (i > 0) {
				result.append(' ');
				result.append(acronym ? part : part.toLowerCase(Locale.ROOT));
			} else {
				result.append(acronym ? part : Character.toUpperCase(part.charAt(0)) + part.substring(1).toLowerCase(Locale.ROOT));
			}
		}
		return result.toString();
	}
}
