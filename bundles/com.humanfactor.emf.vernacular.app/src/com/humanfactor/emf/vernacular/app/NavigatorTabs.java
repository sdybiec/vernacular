/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;

/**
 * The model navigator's tabs: one per bounded context, each showing some of
 * the root object's containment references.
 * <p>
 * Declare them with a {@code navigator} annotation on the root EClass (source
 * {@link Presentation#SOURCE}), or in code, which wins. Tabs are separated by
 * {@code |}, and each lists references by name after an optional title:
 *
 * <pre>
 * navigator = "People: writers | Holdings: books, shelves"
 * </pre>
 *
 * Without either, there is one tab per containment reference of the root
 * class, named after it.
 */
public class NavigatorTabs {

	/** Annotation key for a root class's navigator tabs. */
	public static final String NAVIGATOR = "navigator";

	/** One tab: its title and the root's references it shows. */
	public record Tab(String title, List<EReference> references) {
		public Tab {
			references = List.copyOf(references);
		}
	}

	private final boolean useAnnotations;
	private final Map<EClass, String> specs = new HashMap<>();

	/** Tabs read from the model's Vernacular model files, then its annotations. */
	public static NavigatorTabs fromAnnotations() {
		return new NavigatorTabs(true);
	}

	/** Tabs set up only in code. */
	public static NavigatorTabs empty() {
		return new NavigatorTabs(false);
	}

	protected NavigatorTabs(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/**
	 * Sets the tabs for a root class, in the annotation's syntax.
	 *
	 * @throws IllegalArgumentException if they are malformed
	 */
	public NavigatorTabs tabs(EClass rootClass, String tabs) {
		parse(tabs, rootClass);
		specs.put(Objects.requireNonNull(rootClass), tabs);
		return this;
	}

	/**
	 * Returns the tabs for a root class.
	 *
	 * @throws IllegalArgumentException if its {@code navigator} annotation is
	 *                                  malformed
	 */
	public List<Tab> getTabs(EClass rootClass) {
		String spec = specs.get(rootClass);
		FileSettings settings = spec == null && useAnnotations ? FileSettings.of(rootClass) : null;
		if (settings != null && !settings.getNavigator(rootClass).isEmpty()) {
			List<Tab> tabs = new ArrayList<>();
			for (com.humanfactor.emf.vernacular.model.NavigatorTab tab : settings.getNavigator(rootClass)) {
				List<EReference> references = tab.getReferences().stream()
						.map(name -> (EReference) rootClass.getEStructuralFeature(name)).toList();
				String title = tab.getTitle();
				tabs.add(new Tab(title != null && !title.isBlank() ? title
						: DisplayNames.name(references.get(0)), references));
			}
			return List.copyOf(tabs);
		}
		if (spec == null && useAnnotations) {
			EAnnotation annotation = rootClass.getEAnnotation(Presentation.SOURCE);
			String value = annotation == null ? null : annotation.getDetails().get(NAVIGATOR);
			spec = value == null || value.isBlank() ? null : value;
		}
		if (spec != null) {
			return parse(spec, rootClass);
		}
		List<Tab> tabs = new ArrayList<>();
		for (EReference reference : rootClass.getEAllContainments()) {
			tabs.add(new Tab(DisplayNames.name(reference), List.of(reference)));
		}
		return tabs;
	}

	/**
	 * Parses tabs for a root class.
	 *
	 * @throws IllegalArgumentException naming the class and the problem
	 */
	public static List<Tab> parse(String spec, EClass rootClass) {
		List<Tab> tabs = new ArrayList<>();
		String[] parts = spec.split("\\|");
		for (int i = 0; i < parts.length; i++) {
			String part = parts[i].strip();
			String title = null;
			int colon = part.indexOf(':');
			if (colon >= 0) {
				title = part.substring(0, colon).strip();
				part = part.substring(colon + 1);
			}
			List<EReference> references = new ArrayList<>();
			for (String name : part.split(",")) {
				if (!name.isBlank()) {
					references.add(reference(spec, rootClass, name.strip()));
				}
			}
			if (references.isEmpty()) {
				throw problem(spec, rootClass, "tab " + (i + 1) + " shows no references");
			}
			tabs.add(new Tab(title != null && !title.isEmpty() ? title
					: DisplayNames.name(references.get(0)), references));
		}
		return List.copyOf(tabs);
	}

	private static EReference reference(String spec, EClass rootClass, String name) {
		EStructuralFeature feature = rootClass.getEStructuralFeature(name);
		if (!(feature instanceof EReference reference) || !reference.isContainment()) {
			throw problem(spec, rootClass, "'" + name + "' is not a containment reference");
		}
		return reference;
	}

	private static IllegalArgumentException problem(String spec, EClass rootClass, String what) {
		return new IllegalArgumentException("Navigator \"" + spec + "\" for " + rootClass.getName() + ": " + what);
	}
}
