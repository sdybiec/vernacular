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

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.vernacular.edit.messages.Messages;

/**
 * Readable names for the commands that undo and redo show, made from
 * display names and objects' labels: "Change Pages of Dune", "Add Book to
 * City", "Add 3 Books to City", "Remove Dune from City", "Move Dune" and
 * "Delete Frank Herbert".
 */
public final class CommandLabels {

	private final AdapterFactory adapterFactory;

	/** @param adapterFactory the item providers that give objects' labels */
	public CommandLabels(AdapterFactory adapterFactory) {
		this.adapterFactory = adapterFactory;
	}

	/** "Change Pages of Dune". */
	public String set(EObject owner, EStructuralFeature feature) {
		return NLS.bind(Messages.CommandLabels_set, DisplayNames.name(feature), nameOf(owner));
	}

	/** "Add Book to City", or "Add 3 Books to City". */
	public String add(EObject owner, Collection<?> values) {
		return owner == null ? NLS.bind(Messages.CommandLabels_add, kinds(values))
				: NLS.bind(Messages.CommandLabels_addTo, kinds(values), nameOf(owner));
	}

	/** "Remove Dune from City", or "Remove 3 Books from City". */
	public String remove(EObject owner, Collection<?> values) {
		return owner == null ? NLS.bind(Messages.CommandLabels_remove, some(values))
				: NLS.bind(Messages.CommandLabels_removeFrom, some(values), nameOf(owner));
	}

	/** "Move Dune". */
	public String move(Object value) {
		return NLS.bind(Messages.CommandLabels_move, some(List.of(value)));
	}

	/** "Delete Frank Herbert", or "Delete 3 Writers". */
	public String delete(Collection<?> values) {
		return NLS.bind(Messages.CommandLabels_delete, some(values));
	}

	/**
	 * One object by its label, else several by count and plural class name:
	 * "Dune", "3 Books", "2 Objects".
	 */
	public String some(Collection<?> values) {
		List<EObject> objects = objects(values);
		if (objects.size() == 1) {
			return nameOf(objects.get(0));
		}
		return several(objects);
	}

	/** One object by its class, several by count and plural class name: "Book", "3 Books". */
	private String kinds(Collection<?> values) {
		List<EObject> objects = objects(values);
		if (objects.isEmpty()) {
			return values.size() == 1 ? valueText(values.iterator().next()) : NLS.bind(Messages.CommandLabels_values,
					values.size());
		}
		if (objects.size() == 1) {
			return DisplayNames.name(objects.get(0).eClass());
		}
		return several(objects);
	}

	private static List<EObject> objects(Collection<?> values) {
		List<EObject> objects = new ArrayList<>();
		for (Object value : values) {
			if (value instanceof EObject object) {
				objects.add(object);
			}
		}
		return objects;
	}

	private static String several(List<EObject> objects) {
		EClass common = objects.isEmpty() ? null : objects.get(0).eClass();
		for (EObject object : objects) {
			while (common != null && !common.isSuperTypeOf(object.eClass())) {
				common = common.getESuperTypes().isEmpty() ? null : common.getESuperTypes().get(0);
			}
		}
		if (common == null) {
			return NLS.bind(Messages.CommandLabels_objects, objects.size());
		}
		String plural = DisplayNames.plural(common);
		String name = DisplayNames.name(common);
		return plural.equals(name) ? NLS.bind(Messages.CommandLabels_severalWithoutPlural, new Object[] { objects.size(),
				english(name), name })
				: NLS.bind(Messages.CommandLabels_several, objects.size(), plural);
	}

	/**
	 * A plural made by English's regular rules, for a class without a plural
	 * of its own: "Books", "Libraries", "Boxes".
	 */
	static String english(String singular) {
		if (singular.isEmpty()) {
			return singular;
		}
		String lower = singular.toLowerCase(java.util.Locale.ROOT);
		if (lower.matches(".*[^aeiou]y")) {
			return singular.substring(0, singular.length() - 1) + "ies";
		}
		if (lower.matches(".*(s|x|z|ch|sh)")) {
			return singular + "es";
		}
		return singular + "s";
	}

	/** An object's label, or its class's name when the label is empty. */
	public String nameOf(EObject object) {
		IItemLabelProvider labels = (IItemLabelProvider) adapterFactory.adapt(object, IItemLabelProvider.class);
		String text = labels == null ? null : labels.getText(object);
		return text == null || text.isBlank() ? DisplayNames.name(object.eClass()) : text;
	}

	/** A value as labels show it. */
	public String valueText(Object value) {
		if (value instanceof EObject object) {
			return nameOf(object);
		}
		if (value instanceof EEnumLiteral literal) {
			return DisplayNames.enumerator(literal.getEEnum(), literal);
		}
		if (value instanceof Enumerator enumerator) {
			return enumerator.getLiteral();
		}
		return String.valueOf(value);
	}
}
