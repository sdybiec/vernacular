/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.init;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.vernacular.edit.DisplayNames;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.file.FileSettings;
import org.vernacular.model.WizardPage;

/**
 * Which of a new object's features the user fills in when creating it, page
 * by page. Objects of classes without pages are created as usual.
 * <p>
 * Declare the pages with a {@code wizard} annotation on the EClass (source
 * {@link Presentation#SOURCE}), or in code, which wins. Pages are separated
 * by {@code |}, and each lists features by name, optionally after a title:
 *
 * <pre>
 * wizard = "Book: title, isbn | Details: pages, author"
 * </pre>
 *
 * Subclasses inherit their nearest supertype's pages. Only single-valued
 * attributes and non-containment references can be filled in; features with
 * a lower bound of at least one are required.
 */
public class Initialization {

	/** Annotation key for an EClass's wizard pages. */
	public static final String WIZARD = "wizard";

	/** One page: a title and the features on it. */
	public record Page(String title, List<EStructuralFeature> features) {
		public Page {
			features = List.copyOf(features);
		}
	}

	private final boolean useAnnotations;
	private final Map<EClass, String> specs = new HashMap<>();
	private final Map<EClass, List<Page>> resolved = new HashMap<>();
	private final Map<EClass, Initializer> initializers = new HashMap<>();

	/** Pages read from the model's Vernacular model files, then its annotations. */
	public static Initialization fromAnnotations() {
		return new Initialization(true);
	}

	/** Pages set up only in code. */
	public static Initialization empty() {
		return new Initialization(false);
	}

	protected Initialization(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/**
	 * Sets the pages for a class and its subclasses, in the annotation's
	 * syntax.
	 *
	 * @throws IllegalArgumentException if the pages are malformed
	 */
	public Initialization wizard(EClass eClass, String pages) {
		parse(pages, eClass); // fail early
		specs.put(Objects.requireNonNull(eClass), pages);
		resolved.clear();
		return this;
	}

	/** Provisions new objects of a class and its subclasses with code; see {@link Initializer}. */
	public Initialization initializer(EClass eClass, Initializer initializer) {
		initializers.put(Objects.requireNonNull(eClass), Objects.requireNonNull(initializer));
		return this;
	}

	/**
	 * The initializer for new objects of a class: its own, or the nearest
	 * superclass's; {@code null} if none.
	 */
	public Initializer getInitializer(EClass eClass) {
		Initializer own = initializers.get(eClass);
		if (own != null) {
			return own;
		}
		List<EClass> supertypes = eClass.getEAllSuperTypes();
		for (int i = supertypes.size() - 1; i >= 0; i--) {
			Initializer inherited = initializers.get(supertypes.get(i));
			if (inherited != null) {
				return inherited;
			}
		}
		return null;
	}

	/**
	 * Returns the pages for a new object of a class, or an empty list if it is
	 * created as usual.
	 *
	 * @throws IllegalArgumentException if a {@code wizard} annotation is
	 *                                  malformed
	 */
	public List<Page> getPages(EClass eClass) {
		List<Page> pages = resolved.get(eClass);
		if (pages == null) {
			pages = find(eClass);
			resolved.put(eClass, pages);
		}
		return pages;
	}

	private List<Page> find(EClass eClass) {
		List<EClass> classes = new ArrayList<>(eClass.getEAllSuperTypes());
		classes.add(eClass);
		for (int i = classes.size() - 1; i >= 0; i--) {
			List<Page> pages = own(classes.get(i), eClass);
			if (pages != null) {
				return pages;
			}
		}
		return List.of();
	}

	/** The pages a class sets itself, for a new object of a class: in code, in a file, or by annotation. */
	private List<Page> own(EClass owner, EClass eClass) {
		String spec = specs.get(owner);
		if (spec == null && useAnnotations) {
			FileSettings settings = FileSettings.of(owner);
			if (settings != null && !settings.getWizard(owner).isEmpty()) {
				return fromFile(settings.getWizard(owner), eClass);
			}
			spec = annotation(owner);
		}
		return spec == null ? null : parse(spec, eClass);
	}

	private static List<Page> fromFile(List<WizardPage> filePages, EClass eClass) {
		List<Page> pages = new ArrayList<>();
		for (int i = 0; i < filePages.size(); i++) {
			WizardPage filePage = filePages.get(i);
			String title = filePage.getTitle();
			if (title == null || title.isBlank()) {
				title = DisplayNames.name(eClass);
				if (filePages.size() > 1) {
					title = title + " (" + (i + 1) + " of " + filePages.size() + ")";
				}
			}
			pages.add(new Page(title, filePage.getFeatures().stream().map(eClass::getEStructuralFeature).toList()));
		}
		return List.copyOf(pages);
	}

	private static String annotation(EClass eClass) {
		EAnnotation annotation = eClass.getEAnnotation(Presentation.SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(WIZARD);
		return value == null || value.isBlank() ? null : value;
	}

	/**
	 * Parses pages for a class.
	 *
	 * @throws IllegalArgumentException naming the class and the problem
	 */
	public static List<Page> parse(String spec, EClass eClass) {
		List<Page> pages = new ArrayList<>();
		String[] parts = spec.split("\\|");
		for (int i = 0; i < parts.length; i++) {
			String part = parts[i].strip();
			String title = DisplayNames.name(eClass);
			int colon = part.indexOf(':');
			if (colon >= 0) {
				title = part.substring(0, colon).strip();
				part = part.substring(colon + 1);
			} else if (parts.length > 1) {
				title = title + " (" + (i + 1) + " of " + parts.length + ")";
			}
			List<EStructuralFeature> features = new ArrayList<>();
			for (String name : part.split(",")) {
				if (name.isBlank()) {
					continue;
				}
				features.add(feature(spec, eClass, name.strip()));
			}
			if (features.isEmpty()) {
				throw problem(spec, eClass, "page " + (i + 1) + " has no features");
			}
			pages.add(new Page(title, features));
		}
		return List.copyOf(pages);
	}

	private static EStructuralFeature feature(String spec, EClass eClass, String name) {
		EStructuralFeature feature = eClass.getEStructuralFeature(name);
		if (feature == null) {
			throw problem(spec, eClass, "no feature named '" + name + "'");
		}
		if (feature.isMany() || !feature.isChangeable() || feature.isDerived()
				|| feature instanceof EReference reference && (reference.isContainment() || reference.isContainer())) {
			throw problem(spec, eClass, "'" + name
					+ "' cannot be filled in: only changeable, single-valued attributes and references can");
		}
		return feature;
	}

	private static IllegalArgumentException problem(String spec, EClass eClass, String what) {
		return new IllegalArgumentException("Wizard \"" + spec + "\" for " + eClass.getName() + ": " + what);
	}
}
