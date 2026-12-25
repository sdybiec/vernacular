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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * How the start tags of an XML text are laid out: where their attributes break
 * into lines, and their order. Applied to the same document written again, it
 * gives each tag that says the same its layout back, so only what changed
 * differs. An attribute that states its default says nothing, so a tag that had
 * one keeps it.
 */
final class TagLayout {

	private static final String ATTRIBUTE = "[\\w.:-]+\\s*=\\s*(?:\"[^\"]*+\"|'[^']*+')";
	private static final Pattern TAG = Pattern.compile("<([\\w.:-]++)((?:\\s++" + ATTRIBUTE + ")*+)\\s*+(/?)>");
	private static final Pattern EACH = Pattern.compile("([\\w.:-]+)\\s*=\\s*(?:\"([^\"]*+)\"|'([^']*+)')");

	private static final Pattern REFERENCE = Pattern.compile("&(apos|quot|gt|lt|amp|#\\d{1,7}|#x[0-9a-fA-F]{1,6});");

	/** The tags of each meaning, in the order they were in. */
	private final Map<List<String>, Deque<String>> tags = new HashMap<>();

	private final Set<String> defaults;

	private TagLayout(Set<String> defaults) {
		this.defaults = defaults;
	}

	/** @param defaults the attributes, as {@code tag name=value}, that say nothing: see {@link #defaults} */
	static TagLayout of(String text, Set<String> defaults) {
		TagLayout layout = new TagLayout(defaults);
		for (Matcher tag = TAG.matcher(text); tag.find();) {
			layout.tags.computeIfAbsent(layout.meaning(tag), key -> new ArrayDeque<>()).add(tag.group());
		}
		return layout;
	}

	/**
	 * The attributes that are the same as not being there, as {@code tag
	 * name=value}. A tag is named after the reference that contains the object,
	 * so these are the ones with the same default in every class it can hold.
	 */
	static Set<String> defaults(EPackage ePackage) {
		List<EClass> classes = ePackage.getEClassifiers().stream().filter(EClass.class::isInstance)
				.map(EClass.class::cast).toList();
		Map<String, Set<String>> values = new HashMap<>();
		for (EClass owner : classes) {
			for (EReference reference : owner.getEReferences()) {
				if (reference.isContainment()) {
					classes.stream().filter(reference.getEReferenceType()::isSuperTypeOf)
							.flatMap(held -> held.getEAllAttributes().stream())
							.forEach(attribute -> values.computeIfAbsent(reference.getName() + " " + attribute.getName(),
									key -> new HashSet<>()).add(defaultOf(attribute)));
				}
			}
		}
		Set<String> defaults = new HashSet<>();
		values.forEach((name, each) -> {
			if (each.size() == 1 && !each.contains(null)) {
				defaults.add(name + "=" + each.iterator().next());
			}
		});
		return defaults;
	}

	private static String defaultOf(EAttribute attribute) {
		Object value = attribute.isUnsettable() || attribute.isMany() ? null : attribute.getDefaultValue();
		return value == null ? null : EcoreUtil.convertToString(attribute.getEAttributeType(), value);
	}

	/** The text with these layouts. Uses each only once. */
	String apply(String text) {
		return TAG.matcher(text).replaceAll(tag -> {
			Deque<String> before = tags.get(meaning(tag));
			boolean same = before != null && !before.isEmpty() && namespaces(before.peek()).containsAll(namespaces(tag.group()));
			return Matcher.quoteReplacement(same ? before.poll() : tag.group());
		});
	}

	/** The namespaces a tag declares: one that nothing uses isn't written, and does no harm where it was. */
	private static Set<String> namespaces(String tag) {
		return EACH.matcher(tag).results().map(MatchResult::group).filter(each -> each.startsWith("xmlns:"))
				.collect(Collectors.toSet());
	}

	/**
	 * An attribute's value as XML reads it: a character can be written as itself
	 * or as a reference, but a line break only as a reference. Those past ASCII
	 * stay as they are, since the text has a character for each byte.
	 */
	private static String value(String written) {
		return REFERENCE.matcher(written.replaceAll("\\r\\n|[\\r\\n\\t]", " ")).replaceAll(reference -> {
			String name = reference.group(1);
			String known = switch (name) {
			case "apos" -> "'";
			case "quot" -> "\"";
			case "gt" -> ">";
			case "lt" -> "<";
			case "amp" -> "&";
			default -> {
				int code = name.charAt(1) == 'x' ? Integer.parseInt(name.substring(2), 16) : Integer.parseInt(name.substring(1));
				yield code < 128 ? String.valueOf((char) code) : reference.group();
			}
			};
			return Matcher.quoteReplacement(known);
		});
	}

	/** A tag's name and attributes, whatever the order, white space, quotes and references. */
	private List<String> meaning(MatchResult tag) {
		List<String> attributes = new ArrayList<>();
		for (Matcher each = EACH.matcher(tag.group(2)); each.find();) {
			String attribute = each.group(1) + "=" + value(each.group(2) != null ? each.group(2) : each.group(3));
			if (!attribute.startsWith("xmlns:") && !defaults.contains(tag.group(1) + " " + attribute)) {
				attributes.add(attribute);
			}
		}
		Collections.sort(attributes);
		attributes.add(tag.group(1) + tag.group(3));
		return attributes;
	}
}
