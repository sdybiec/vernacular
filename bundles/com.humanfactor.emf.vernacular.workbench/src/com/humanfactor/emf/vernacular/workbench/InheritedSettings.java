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
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/**
 * The settings in a file that apply to a class's subclasses too: by class
 * name, each setting's value, or {@code null} for one that isn't text.
 */
record InheritedSettings(Map<String, Map<EStructuralFeature, String>> settings) {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	/** What a subclass takes over unless it, or a class between them, has its own. */
	private static final List<EStructuralFeature> REPLACED = List.of(P.getClassLanguage_Label(),
			P.getClassLanguage_Tooltip(), P.getClassIcons_Image(), P.getClassForms_Wizard(), P.getClassForms_Form(),
			P.getClassTables_Columns(), P.getClassTables_TreeColumns());

	/** What a subclass has beside its own. */
	private static final List<EStructuralFeature> ADDED = List.of(P.getClassIcons_Decorators(),
			P.getClassNavigation_Hidden(), P.getClassNavigation_Filters(), P.getClassDiagrams_Diagrams(),
			P.getClassActions_Actions());

	static InheritedSettings of(VernacularModel file) {
		return file == null ? new InheritedSettings(Map.of())
				: FileCache.get(file, InheritedSettings.class, InheritedSettings::compute);
	}

	private static InheritedSettings compute(VernacularModel file) {
		Map<String, Map<EStructuralFeature, String>> settings = new LinkedHashMap<>();
		for (EReference context : SettingsIndex.CONTEXTS) {
			for (EObject entry : SettingsIndex.list(file, context)) {
				for (EStructuralFeature feature : entry.eClass().getEAllStructuralFeatures()) {
					if ((REPLACED.contains(feature) || ADDED.contains(feature)) && entry.eIsSet(feature)
							&& !Boolean.FALSE.equals(entry.eGet(feature))) {
						settings.computeIfAbsent(SettingsIndex.keyOf(entry), key -> new LinkedHashMap<>()).put(feature,
								entry.eGet(feature) instanceof String text ? text : null);
					}
				}
			}
		}
		return new InheritedSettings(settings);
	}

	/** The paths from the file that the settings are read from. */
	static String dependencies(String file) {
		List<EStructuralFeature> all = new ArrayList<>(REPLACED);
		all.addAll(ADDED);
		return SettingsIndex.CONTEXTS.stream()
				.flatMap(context -> context.getEReferenceType().getEAllStructuralFeatures().stream()
						.filter(feature -> all.contains(feature) || feature.getName().equals("name")
								&& context.getEReferenceType() != P.getEnumLanguage())
						.map(feature -> file + "." + context.getName() + "." + feature.getName()))
				.collect(Collectors.joining(", "));
	}

	/**
	 * What a class inherits, one line for each setting, such as "Label from
	 * Publication: {title}", from the settings of each package's file.
	 */
	static List<String> describe(EClass eClass, Map<EPackage, InheritedSettings> files) {
		List<EClass> superTypes = new ArrayList<>(eClass.getEAllSuperTypes()).reversed();
		List<String> lines = new ArrayList<>();
		for (EStructuralFeature feature : REPLACED) {
			// A form also stands in for a wizard's pages, so the nearest class with either decides.
			List<EStructuralFeature> replacing = feature == P.getClassForms_Form()
					? Arrays.asList(P.getClassForms_Form(), P.getClassForms_Wizard()) : List.of(feature);
			if (replacing.stream().anyMatch(f -> has(files, eClass, f))) {
				continue;
			}
			for (EClass superType : superTypes) {
				if (has(files, superType, feature)) {
					lines.add(line(files, feature, superType));
				}
				if (replacing.stream().anyMatch(f -> has(files, superType, f))) {
					break;
				}
			}
		}
		for (EStructuralFeature feature : ADDED) {
			superTypes.stream().filter(superType -> has(files, superType, feature))
					.forEach(superType -> lines.add(line(files, feature, superType)));
		}
		return lines;
	}

	private static boolean has(Map<EPackage, InheritedSettings> files, EClass eClass, EStructuralFeature feature) {
		return of(files, eClass).containsKey(feature);
	}

	private static Map<EStructuralFeature, String> of(Map<EPackage, InheritedSettings> files, EClass eClass) {
		InheritedSettings file = files.get(eClass.getEPackage());
		return file == null ? Map.of() : file.settings.getOrDefault("class " + eClass.getName(), Map.of());
	}

	private static String line(Map<EPackage, InheritedSettings> files, EStructuralFeature feature, EClass superType) {
		String value = of(files, superType).get(feature);
		return DisplayNames.name(feature) + " from " + superType.getName() + (value == null ? "" : ": " + value);
	}
}
