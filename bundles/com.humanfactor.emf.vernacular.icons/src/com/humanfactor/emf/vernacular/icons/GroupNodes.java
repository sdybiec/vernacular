/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.Grouping;
import com.humanfactor.emf.vernacular.model.NoPartitions;
import com.humanfactor.emf.vernacular.model.Partitioning;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/**
 * Which references the navigator shows under group nodes and in partitions, as
 * the model files and annotations say. What code sets isn't known here.
 */
final class GroupNodes {

	private final List<EPackage> packages;

	private final Presentation presentation = Presentation.fromAnnotations();

	private final Map<EStructuralFeature, Grouping> groupings = new HashMap<>();

	private final Map<EStructuralFeature, Partitioning> partitionings = new HashMap<>();

	GroupNodes(List<EPackage> packages, List<VernacularModel> files, Function<VernacularModel, EPackage> packageOf) {
		this.packages = packages;
		for (VernacularModel file : files) {
			EPackage ePackage = packageOf.apply(file);
			for (ClassNavigation entry : ePackage == null ? List.<ClassNavigation>of() : file.getNavigation()) {
				if (!(ePackage.getEClassifier(entry.getName()) instanceof EClass eClass)) {
					continue;
				}
				if (entry.getGroupReferences() != null) {
					presentation.groupReferences(eClass, entry.getGroupReferences());
				}
				for (FeatureNavigation feature : entry.getFeatures()) {
					EStructuralFeature named = eClass.getEStructuralFeature(feature.getName());
					if (named != null && feature.getGrouping() != null) {
						groupings.put(named, feature.getGrouping());
					}
					if (named != null && feature.getPartitioning() != null) {
						partitionings.put(named, feature.getPartitioning());
					}
				}
			}
		}
	}

	/** Whether some concrete class shows the reference's values under a group node. */
	boolean isGrouped(EReference reference) {
		if (!isGroupable(reference)) {
			return false;
		}
		Grouping grouping = groupings.get(reference);
		if (grouping != null) {
			return grouping.isGrouped();
		}
		String group = annotation(reference, Presentation.GROUP);
		if (group != null) {
			return !"false".equalsIgnoreCase(group);
		}
		return packages.stream().flatMap(each -> each.getEClassifiers().stream())
				.anyMatch(each -> each instanceof EClass eClass && !eClass.isAbstract() && !eClass.isInterface()
						&& reference.getEContainingClass().isSuperTypeOf(eClass)
						&& presentation.isGroupingReferences(eClass));
	}

	/** Whether the reference's values are split into partitions. */
	boolean isPartitioned(EReference reference) {
		if (!isGroupable(reference)) {
			return false;
		}
		Partitioning partitioning = partitionings.get(reference);
		if (partitioning != null) {
			return !(partitioning instanceof NoPartitions);
		}
		String partition = annotation(reference, Presentation.PARTITION);
		return partition != null && !"none".equalsIgnoreCase(partition);
	}

	private static boolean isGroupable(EReference reference) {
		return reference.isContainment() && reference.isMany();
	}

	private static String annotation(EReference reference, String key) {
		EAnnotation annotation = reference.getEAnnotation(Presentation.SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(key);
		return value == null || value.isBlank() ? null : value.strip();
	}
}
