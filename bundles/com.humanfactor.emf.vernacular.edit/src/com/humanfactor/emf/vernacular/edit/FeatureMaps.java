/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.eclipse.emf.ecore.util.FeatureMapUtil;
import org.eclipse.emf.edit.provider.FeatureMapEntryWrapperItemProvider;
import org.eclipse.emf.edit.provider.IWrapperItemProvider;

/**
 * Feature maps: one list, such as a library's {@code books}, that keeps the
 * values of several features in one order. Ecore marks those features, such as
 * {@code borrowedBooks} and {@code returnedBooks}, derived, though they are
 * where users see and change the values. The list itself is only storage.
 */
public final class FeatureMaps {

	private FeatureMaps() {
	}

	/** Whether a feature is a feature map, which users see only where a form names it. */
	public static boolean isFeatureMap(EStructuralFeature feature) {
		return FeatureMapUtil.isFeatureMap(feature);
	}

	/** Whether a feature's values are kept in a feature map. */
	public static boolean isInFeatureMap(EStructuralFeature feature) {
		return feature.isDerived() && ExtendedMetaData.INSTANCE.getGroup(feature) != null;
	}

	/** Whether a feature's value is computed: it is derived, and not one whose values a feature map keeps. */
	public static boolean isComputed(EStructuralFeature feature) {
		return feature.isDerived() && !isInFeatureMap(feature);
	}

	/** The features of a class whose values a feature map keeps, in the class's order. */
	public static List<EStructuralFeature> listsOf(EClass eClass, EStructuralFeature map) {
		return eClass.getEAllStructuralFeatures().stream()
				.filter(each -> isInFeatureMap(each) && ExtendedMetaData.INSTANCE.getGroup(each) == map).toList();
	}

	/**
	 * Whether a form can show a feature map of a class as one list: all that it
	 * keeps is chosen from what there is, objects that it refers to or
	 * enumeration values, and is neither contained nor typed.
	 */
	public static boolean isChosen(EClass eClass, EStructuralFeature map) {
		List<EStructuralFeature> lists = listsOf(eClass, map);
		return isFeatureMap(map) && !lists.isEmpty() && lists.stream().allMatch(each -> each.getEType() instanceof EEnum
				|| each instanceof EReference reference && !reference.isContainment() && !reference.isContainer());
	}

	/** The value of a feature map's entry, or any other value as it is. */
	public static Object valueOf(Object value) {
		return value instanceof org.eclipse.emf.ecore.util.FeatureMap.Entry entry ? entry.getValue() : value;
	}

	/**
	 * Returns children with those from a feature map as the objects they are.
	 * EMF's item providers wrap them, which would hide them from labels, icons
	 * and tree settings. An object that the map only refers to isn't a child, so
	 * it is left out, as those of other references are.
	 */
	static List<Object> unwrap(Collection<?> children) {
		List<Object> unwrapped = new ArrayList<>(children.size());
		for (Object child : children) {
			if (isReferredTo(child)) {
				continue;
			}
			Object value = child instanceof FeatureMapEntryWrapperItemProvider wrapper
					? ((IWrapperItemProvider) wrapper).getValue() : null;
			Object object = value instanceof org.eclipse.emf.ecore.util.FeatureMap.Entry entry ? entry.getValue() : value;
			unwrapped.add(object instanceof EObject ? object : child);
		}
		return unwrapped;
	}

	/** Whether a child, or a new child's value, is in a feature map that refers to it without containing it. */
	static boolean isReferredTo(Object child) {
		Object value = child instanceof FeatureMapEntryWrapperItemProvider wrapper
				? ((IWrapperItemProvider) wrapper).getValue() : child;
		return value instanceof org.eclipse.emf.ecore.util.FeatureMap.Entry entry
				&& entry.getEStructuralFeature() instanceof EReference reference && !reference.isContainment();
	}

	/** Whether objects of a class have a feature map that refers to objects without containing them. */
	static boolean refersInMap(EClass eClass) {
		return eClass.getEAllReferences().stream().anyMatch(each -> !each.isContainment() && isInFeatureMap(each));
	}
}
