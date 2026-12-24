/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainEnum;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;

/**
 * A file's entries by what they are about. The application computes it once
 * for a change, and each design-time object looks its own entries up, so a
 * change costs in proportion to the model, not to the model times the file.
 */
record SettingsIndex(Map<String, List<EObject>> entries) {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	/** The file's lists of entries for classes and enumerations: one for each context, in the file's order. */
	static final List<EReference> CONTEXTS = P.getVernacularModel().getEAllContainments().stream()
			.filter(reference -> P.getClassEntry().isSuperTypeOf(reference.getEReferenceType())
					|| reference.getEReferenceType() == P.getEnumLanguage())
			.toList();

	static SettingsIndex of(VernacularModel file) {
		return file == null ? new SettingsIndex(Map.of()) : FileCache.get(file, SettingsIndex.class, SettingsIndex::compute);
	}

	private static SettingsIndex compute(VernacularModel file) {
		Map<String, List<EObject>> entries = new LinkedHashMap<>();
		for (EReference context : CONTEXTS) {
			EReference features = featuresOf(context);
			for (EObject entry : list(file, context)) {
				add(entries, entry);
				if (features != null) {
					list(entry, features).forEach(feature -> add(entries, feature));
				}
			}
		}
		return new SettingsIndex(entries);
	}

	private static void add(Map<String, List<EObject>> entries, EObject entry) {
		entries.computeIfAbsent(keyOf(entry), key -> new ArrayList<>()).add(entry);
	}

	/** The paths from the file that the index is computed from. */
	static String dependencies(String file) {
		StringJoiner paths = new StringJoiner(", ");
		for (EReference context : CONTEXTS) {
			paths.add(file + "." + context.getName() + ".name");
			EReference features = featuresOf(context);
			if (features != null) {
				paths.add(file + "." + context.getName() + "." + features.getName() + ".name");
			}
		}
		return paths.toString();
	}

	List<EObject> get(DomainElement element) {
		return entries.getOrDefault(keyOf(element), List.of());
	}

	/** The entries for classes and enumerations with none of these keys. */
	List<EObject> typesNotIn(Set<String> keys) {
		return entries.entrySet().stream().filter(entry -> !keys.contains(entry.getKey()))
				.flatMap(entry -> entry.getValue().stream()).filter(entry -> !P.getFeatureEntry().isInstance(entry)).toList();
	}

	/** What an entry is about, or {@code null} if it isn't an entry. */
	static String keyOf(EObject entry) {
		if (P.getFeatureEntry().isInstance(entry)) {
			return keyOf(entry.eContainer()) + "." + name(entry);
		}
		return P.getClassEntry().isInstance(entry) ? "class " + name(entry)
				: P.getEnumLanguage().isInstance(entry) ? "enum " + name(entry) : null;
	}

	static String keyOf(DomainElement element) {
		if (element instanceof DomainFeature) {
			return keyOf((DomainElement) element.eContainer()) + "." + element.getElement().getName();
		}
		return (element instanceof DomainEnum ? "enum " : "class ") + element.getElement().getName();
	}

	private static String name(EObject entry) {
		Object name = entry.eGet(entry.eClass().getEStructuralFeature("name"));
		return name == null ? "" : ((String) name).strip();
	}

	/** The contexts that can have an entry for a part of the model. */
	static List<EReference> contextsFor(DomainElement element) {
		return CONTEXTS.stream().filter(context -> element instanceof DomainFeature
				? featuresOf(context) != null && (context != P.getVernacularModel_Icons() || hasGroups(element))
				: (context.getEReferenceType() == P.getEnumLanguage()) == element instanceof DomainEnum).toList();
	}

	/** Whether a feature is one whose values can be in groups and partitions, which have the only icons it can have. */
	private static boolean hasGroups(DomainElement element) {
		return element.getElement() instanceof EReference reference && reference.isContainment() && reference.isMany();
	}

	/** The list of features' entries in a context's class entries, or {@code null} if it has none. */
	static EReference featuresOf(EReference context) {
		return context.getEReferenceType().getEAllContainments().stream()
				.filter(reference -> P.getFeatureEntry().isSuperTypeOf(reference.getEReferenceType())).findFirst()
				.orElse(null);
	}

	static EObject newEntry(EClass type, DomainElement element) {
		EObject entry = EcoreUtil.create(type);
		entry.eSet(type.getEStructuralFeature("name"), element.getElement().getName());
		return entry;
	}

	/** Whether an entry says nothing but what it is about. */
	static boolean isEmpty(EObject entry) {
		for (EStructuralFeature feature : entry.eClass().getEAllStructuralFeatures()) {
			if (!feature.isDerived() && !feature.getName().equals("name") && entry.eIsSet(feature)) {
				return false;
			}
		}
		return true;
	}

	@SuppressWarnings("unchecked")
	static List<EObject> list(EObject owner, EReference reference) {
		return (List<EObject>) owner.eGet(reference);
	}
}
