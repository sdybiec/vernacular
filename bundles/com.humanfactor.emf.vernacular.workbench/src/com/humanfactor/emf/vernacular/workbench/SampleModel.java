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
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;

/**
 * Objects made up from a model, to preview an application with before it has
 * any: a few in every list, of every class it can hold, with values that vary
 * from one to the next so that conditions hold for some and not for others.
 * The same model always gives the same objects.
 */
final class SampleModel {

	private static final int MOST_OBJECTS = 200;
	private static final int DEEPEST = 6;
	/** 15 January 2026, noon UTC, a day before the first made-up date. */
	private static final long FIRST_DAY = 1768478400000L;
	private static final long DAY = 24L * 60 * 60 * 1000;

	private final List<EClass> classes;
	/** Features whose values are computed elsewhere. */
	private final Predicate<EStructuralFeature> computed;
	/** The objects made so far, by class, each at its number less one. */
	private final Map<EClass, List<EObject>> made = new LinkedHashMap<>();
	private int count;

	private SampleModel(EClass root, Predicate<EStructuralFeature> computed) {
		this.classes = ModelPackages.classes(root.getEPackage());
		this.computed = computed;
	}

	static EObject create(EClass root, Predicate<EStructuralFeature> computed) {
		SampleModel sample = new SampleModel(root, computed);
		EObject object = sample.object(root);
		// Level by level, so a deep branch doesn't use up what others need.
		List<EObject> level = List.of(object);
		for (int depth = 0; depth < DEEPEST && !level.isEmpty(); depth++) {
			List<EObject> next = new ArrayList<>();
			for (EObject parent : level) {
				next.addAll(sample.fill(parent, depth));
			}
			level = next;
		}
		sample.refer();
		return object;
	}

	/** Whether objects of a class can be made. */
	static boolean isConcrete(EClass eClass) {
		return !eClass.isAbstract() && !eClass.isInterface() && !isMapEntry(eClass);
	}

	private static boolean isMapEntry(EClass eClass) {
		return "java.util.Map$Entry".equals(eClass.getInstanceClassName());
	}

	private EObject object(EClass eClass) {
		EObject object = EcoreUtil.create(eClass);
		List<EObject> same = made.computeIfAbsent(eClass, c -> new ArrayList<>());
		same.add(object);
		count++;
		for (EAttribute attribute : eClass.getEAllAttributes()) {
			if (!isGiven(attribute) || FeatureMaps.isFeatureMap(attribute)) {
				continue;
			}
			Object value = value(attribute, eClass, same.size());
			if (value != null) {
				set(object, attribute, value);
			}
		}
		return object;
	}

	/** Whether a feature is one to give a value: one the model stores, or that puts it in a feature map. */
	private boolean isGiven(EStructuralFeature feature) {
		return feature.isChangeable() && !computed.test(feature)
				&& (!feature.isDerived() || FeatureMaps.isInFeatureMap(feature));
	}

	private List<EObject> fill(EObject parent, int depth) {
		List<EObject> children = new ArrayList<>();
		for (EReference reference : parent.eClass().getEAllContainments()) {
			if (!isGiven(reference)) {
				continue;
			}
			List<EClass> types = types(reference.getEReferenceType());
			if (types.isEmpty()) {
				continue;
			}
			int wanted = depth == 0 ? Math.max(5, types.size()) : 2;
			int most = reference.isMany() ? reference.getUpperBound() : 1;
			wanted = Math.max(reference.getLowerBound(), most < 0 ? wanted : Math.min(wanted, most));
			for (int i = 0; i < wanted && count < MOST_OBJECTS; i++) {
				// Offset by the parent, so single children differ in type too.
				EClass type = types.get((i + made.get(parent.eClass()).indexOf(parent)) % types.size());
				if (i >= reference.getLowerBound() && isWithinItself(parent, type)) {
					continue;
				}
				EObject child = object(type);
				if (set(parent, reference, child)) {
					children.add(child);
				} else {
					made.get(type).remove(child);
				}
			}
		}
		return children;
	}

	private List<EClass> types(EClass type) {
		return classes.stream().filter(each -> isConcrete(each) && type.isSuperTypeOf(each)).toList();
	}

	/** Whether an object already is in two others of a class, as sections in sections are. */
	private static boolean isWithinItself(EObject parent, EClass type) {
		int within = 0;
		for (EObject up = parent; up != null; up = up.eContainer()) {
			if (up.eClass() == type) {
				within++;
			}
		}
		return within > 1;
	}

	/** Makes the objects refer to each other. */
	private void refer() {
		List<EObject> all = made.values().stream().flatMap(List::stream).toList();
		Map<EClass, List<EObject>> targets = new HashMap<>();
		for (EObject object : all) {
			int number = made.get(object.eClass()).indexOf(object);
			for (EReference reference : object.eClass().getEAllReferences()) {
				if (reference.isContainment() || reference.isContainer() || !isGiven(reference)) {
					continue;
				}
				EReference opposite = reference.getEOpposite();
				if (reference.isMany() && opposite != null && !opposite.isMany() && isGiven(opposite)) {
					// Set from the other side, where each object has one.
					continue;
				}
				List<EObject> candidates = targets.computeIfAbsent(reference.getEReferenceType(),
						type -> all.stream().filter(type::isInstance).toList());
				// Some have none, where they needn't, so that shows too.
				if (candidates.isEmpty() || !reference.isRequired() && number % 4 == 3) {
					continue;
				}
				for (int i = 0; i < (reference.isMany() ? 2 : 1); i++) {
					EObject target = candidates.get((number + i) % candidates.size());
					boolean taken = opposite != null && !opposite.isMany() && target.eIsSet(opposite);
					if (target != object && !taken) {
						set(object, reference, target);
					}
				}
			}
		}
	}

	/** Sets or adds a value, unless the model doesn't take it. */
	@SuppressWarnings("unchecked")
	private static boolean set(EObject object, EStructuralFeature feature, Object value) {
		try {
			if (feature.isMany()) {
				Collection<Object> values = (Collection<Object>) object.eGet(feature);
				return values.contains(value) || values.add(value);
			}
			object.eSet(feature, value);
			return true;
		} catch (RuntimeException e) {
			// Such as a type that only the application's code can make values of.
			return false;
		}
	}

	/**
	 * A made-up value of an attribute, or {@code null} if its type is one that
	 * can't be made up.
	 *
	 * @param number which object of the class it is for, from 1
	 */
	static Object value(EAttribute attribute, EClass owner, int number) {
		EDataType type = attribute.getEAttributeType();
		Class<?> javaClass = type.getInstanceClass();
		if (type instanceof EEnum eEnum) {
			return eEnum.getELiterals().isEmpty() ? null
					: valueOf(eEnum, (number - 1) % eEnum.getELiterals().size());
		}
		if (javaClass == boolean.class || javaClass == Boolean.class) {
			return number % 2 == 0;
		}
		if (javaClass == Date.class) {
			return new Date(FIRST_DAY + number * DAY);
		}
		if (javaClass == String.class) {
			boolean names = "name".equalsIgnoreCase(attribute.getName());
			return DisplayNames.name(names ? owner : attribute) + " " + number;
		}
		if (javaClass == char.class || javaClass == Character.class) {
			return (char) ('A' + (number - 1) % 26);
		}
		for (String text : List.of(String.valueOf(number), "2026-01-%02d".formatted(number % 28 + 1))) {
			try {
				Object value = EcoreUtil.createFromString(type, text);
				if (value != null) {
					return value;
				}
			} catch (RuntimeException e) {
				// Another kind of value, perhaps.
			}
		}
		return null;
	}

	private static Object valueOf(EEnum eEnum, int index) {
		Enumerator instance = eEnum.getELiterals().get(index).getInstance();
		return instance != null ? instance : eEnum.getELiterals().get(index);
	}
}
