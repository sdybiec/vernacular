/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.codegen.ecore.genmodel.GenFeature;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.codegen.ecore.genmodel.GenPropertyKind;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;

/**
 * What a generated application's starter Vernacular model file says about
 * each class, written out from the GenModel: its label template from the
 * label feature, its table columns from the features that have properties,
 * and its wizard pages from their property categories.
 */
public final class StarterFile {

	/** A class's entry: its label template, columns and wizard pages; each may be empty. */
	public record ClassEntry(String name, String label, List<String> columns, List<Page> pages) {
	}

	/** A wizard page: its title and the features filled in on it. */
	public record Page(String title, List<String> features) {
	}

	private StarterFile() {
	}

	/** The entries for a package's classes that have anything to say, in the GenModel's order. */
	public static List<ClassEntry> entries(GenPackage genPackage) {
		List<ClassEntry> entries = new ArrayList<>();
		for (GenClass genClass : genPackage.getGenClasses()) {
			if (genClass.isInterface() || genClass.isAbstract()) {
				continue;
			}
			ClassEntry entry = entry(genClass);
			if (entry.label() != null || !entry.columns().isEmpty() || !entry.pages().isEmpty()) {
				entries.add(entry);
			}
		}
		return entries;
	}

	private static ClassEntry entry(GenClass genClass) {
		GenFeature labelFeature = genClass.getLabelFeature();
		String label = labelFeature == null ? null : "{" + labelFeature.getEcoreFeature().getName() + "}";
		List<String> columns = new ArrayList<>();
		List<String> uncategorized = new ArrayList<>();
		Map<String, List<String>> byCategory = new LinkedHashMap<>();
		for (GenFeature genFeature : genClass.getAllGenFeatures()) {
			EStructuralFeature feature = genFeature.getEcoreFeature();
			if (genFeature.getProperty() == GenPropertyKind.NONE_LITERAL || !stored(feature)
					|| feature.getEContainingClass() == EcorePackage.Literals.EOBJECT) {
				continue;
			}
			columns.add(feature.getName());
			String category = genFeature.getPropertyCategory();
			if (category == null || category.isBlank()) {
				uncategorized.add(feature.getName());
			} else {
				byCategory.computeIfAbsent(category.strip(), key -> new ArrayList<>()).add(feature.getName());
			}
		}
		List<Page> pages = new ArrayList<>();
		if (!byCategory.isEmpty()) {
			if (!uncategorized.isEmpty()) {
				pages.add(new Page(genClass.getFormattedName(), uncategorized));
			}
			byCategory.forEach((category, features) -> pages.add(new Page(category, features)));
		}
		return new ClassEntry(genClass.getEcoreClass().getName(), label, columns, pages);
	}

	/**
	 * Whether a feature is stored with the object and can be shown in a
	 * column and filled in: changeable, not derived, transient or volatile,
	 * single-valued, and not a containment or container.
	 */
	private static boolean stored(EStructuralFeature feature) {
		return feature.isChangeable() && !feature.isDerived() && !feature.isTransient() && !feature.isVolatile()
				&& !feature.isMany() && (feature instanceof EAttribute
						|| feature instanceof EReference reference && !reference.isContainment()
								&& !reference.isContainer());
	}
}
