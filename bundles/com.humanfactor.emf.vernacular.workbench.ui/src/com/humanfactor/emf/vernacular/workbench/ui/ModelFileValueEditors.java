/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;

/** The editors that offer the model's names for text that can also be a path; other names have references to pick. */
final class ModelFileValueEditors {

	private ModelFileValueEditors() {
	}

	static ValueEditors create() {
		VernacularPackage p = VernacularPackage.eINSTANCE;
		ValueEditor features = ValueEditor.suggest(namesFrom(EClass::getEAllStructuralFeatures));
		return ValueEditors.fromAnnotations()
				.feature(p.getFeatureColumn_Feature(), features)
				.feature(p.getField_Feature(), features)
				.feature(p.getFeatureNavigation_Order(), ValueEditor.suggest(ModelFileValueEditors::orderedBy));
	}

	private static Function<EObject, List<String>> namesFrom(
			Function<EClass, ? extends List<? extends ENamedElement>> elements) {
		return setting -> {
			EClass eClass = classOf(setting);
			return eClass == null ? List.of() : elements.apply(eClass).stream().map(ENamedElement::getName).toList();
		};
	}

	/** The class a setting is about: that of the class entry it is in. */
	private static EClass classOf(EObject setting) {
		EPackage described = ApplicationDesign.describedBy(setting);
		for (EObject o = setting; o != null && described != null; o = Behavior.parentOf(o)) {
			if (o instanceof ClassEntry entry) {
				return entry.getName() != null && described.getEClassifier(entry.getName()) instanceof EClass c ? c : null;
			}
		}
		return null;
	}

	private static List<String> orderedBy(EObject setting) {
		EClass owner = classOf(setting);
		String name = ((FeatureEntry) setting).getName();
		EStructuralFeature feature = owner == null || name == null ? null : owner.getEStructuralFeature(name);
		List<String> names = new ArrayList<>(List.of("label"));
		if (feature != null && feature.getEType() instanceof EClass type) {
			type.getEAllAttributes().forEach(attribute -> names.add(attribute.getName()));
		}
		return names;
	}
}
