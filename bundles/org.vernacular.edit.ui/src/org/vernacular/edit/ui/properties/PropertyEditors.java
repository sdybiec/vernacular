/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui.properties;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Function;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColorCellEditor;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.file.FileSettings;

/**
 * Chooses the cell editor for a property, in the property sheet and in table
 * cells, so both edit a value the same way. For a property it asks, in order:
 * <ol>
 * <li>the item property descriptor, if it is a {@link PropertyEditorFactory};</li>
 * <li>a factory registered for the feature;</li>
 * <li>a factory named by the feature's {@code editor} annotation (source
 * {@link Presentation#SOURCE}), when reading annotations;</li>
 * <li>a factory registered for the feature's type;</li>
 * <li>for a multi-valued feature that is not a containment, a
 * {@link FeatureValuesDialog} in a cell;</li>
 * <li>EMF's editor.</li>
 * </ol>
 * Read-only properties get no editor. The names known to annotations are
 * {@code color}, for a string such as {@code #1E90FF}; {@code suggest},
 * for a string with the values used elsewhere in the model offered in a drop
 * down; and {@code values}, the multi-valued features' dialog. {@link #named(String, PropertyEditorFactory)} adds more.
 */
public final class PropertyEditors {

	/** The annotation key that names a feature's editor. */
	public static final String EDITOR = "editor";

	private final boolean annotations;
	private final Map<EStructuralFeature, PropertyEditorFactory> byFeature = new HashMap<>();
	private final Map<Class<?>, PropertyEditorFactory> byType = new LinkedHashMap<>();
	private final Map<String, PropertyEditorFactory> byName = new HashMap<>();

	private PropertyEditors(boolean annotations) {
		this.annotations = annotations;
		byName.put("color", color());
		byName.put("suggest", usedValues());
		byName.put("values", values());
		byType.put(RGB.class, color());
	}

	/** Editors chosen by the model's Vernacular model files, then its annotations, and by type. */
	public static PropertyEditors fromAnnotations() {
		return new PropertyEditors(true);
	}

	/** Editors chosen in code and by type only. */
	public static PropertyEditors empty() {
		return new PropertyEditors(false);
	}

	/** Uses a factory for one feature, wherever it is edited. */
	public PropertyEditors feature(EStructuralFeature feature, PropertyEditorFactory factory) {
		byFeature.put(Objects.requireNonNull(feature), Objects.requireNonNull(factory));
		return this;
	}

	/** Uses a factory for every feature whose values are of this class. */
	public PropertyEditors type(Class<?> type, PropertyEditorFactory factory) {
		byType.put(Objects.requireNonNull(type), Objects.requireNonNull(factory));
		return this;
	}

	/** Lets {@code editor} annotations name a factory. */
	public PropertyEditors named(String name, PropertyEditorFactory factory) {
		byName.put(Objects.requireNonNull(name), Objects.requireNonNull(factory));
		return this;
	}

	/**
	 * Returns a new cell editor for the property, or {@code null} for EMF's
	 * editor.
	 *
	 * @throws IllegalArgumentException if an {@code editor} annotation names
	 *                                  no known factory
	 */
	public CellEditor createEditor(Composite parent, EObject object, IItemPropertyDescriptor descriptor) {
		if (descriptor == null || !descriptor.canSetProperty(object)) {
			return null;
		}
		if (descriptor instanceof PropertyEditorFactory own) {
			CellEditor editor = own.createEditor(parent, object, descriptor);
			if (editor != null) {
				return editor;
			}
		}
		if (!(descriptor.getFeature(object) instanceof EStructuralFeature feature)) {
			return null;
		}
		PropertyEditorFactory factory = factory(feature);
		return factory == null ? null : factory.createEditor(parent, object, descriptor);
	}

	private PropertyEditorFactory factory(EStructuralFeature feature) {
		PropertyEditorFactory factory = byFeature.get(feature);
		if (factory != null) {
			return factory;
		}
		String name = annotations ? annotation(feature) : null;
		if (name != null) {
			factory = byName.get(name);
			if (factory == null) {
				throw new IllegalArgumentException("No property editor '" + name + "' for " + feature.getName()
						+ "; known editors are " + new TreeSet<>(byName.keySet()));
			}
			return factory;
		}
		Class<?> type = feature.getEType().getInstanceClass();
		if (type != null && !feature.isMany()) {
			for (Map.Entry<Class<?>, PropertyEditorFactory> entry : byType.entrySet()) {
				if (entry.getKey().isAssignableFrom(type)) {
					return entry.getValue();
				}
			}
		}
		if (feature.isMany() && !(feature instanceof EReference reference && reference.isContainment())) {
			return byName.get("values");
		}
		return null;
	}

	private static String annotation(EStructuralFeature feature) {
		FileSettings settings = FileSettings.of(feature);
		if (settings != null && settings.getEditor(feature) != null) {
			return settings.getEditor(feature);
		}
		EAnnotation annotation = feature.getEAnnotation(Presentation.SOURCE);
		String value = annotation == null ? null : annotation.getDetails().get(EDITOR);
		return value == null || value.isBlank() ? null : value.trim();
	}

	/** Edits a multi-valued feature's values in a {@link FeatureValuesDialog}. */
	public static PropertyEditorFactory values() {
		return FeatureValuesCellEditor::new;
	}

	/**
	 * A color chooser, for a feature of type {@link RGB} or a string holding a
	 * color as {@code #RRGGBB}.
	 */
	public static PropertyEditorFactory color() {
		return (parent, object, descriptor) -> {
			EStructuralFeature feature = (EStructuralFeature) descriptor.getFeature(object);
			return feature.getEType() == EcorePackage.Literals.ESTRING ? new HexColorCellEditor(parent)
					: new ColorCellEditor(parent);
		};
	}

	/**
	 * A text field with a drop down of suggested values, for a string feature.
	 * The user may pick a suggestion or type any other value.
	 */
	public static PropertyEditorFactory suggestions(Function<EObject, ? extends Collection<String>> suggestions) {
		Objects.requireNonNull(suggestions);
		return (parent, object, descriptor) -> new SuggestionCellEditor(parent, suggestions.apply(object));
	}

	/**
	 * Suggests the values the same feature has elsewhere in the model, such as
	 * the publishers already entered for other books.
	 */
	public static PropertyEditorFactory usedValues() {
		return (parent, object, descriptor) -> {
			EStructuralFeature feature = (EStructuralFeature) descriptor.getFeature(object);
			return new SuggestionCellEditor(parent, usedValues(object, feature));
		};
	}

	/**
	 * The distinct, non-blank values a single-valued string feature has on other
	 * objects of an object's resource (or, outside one, its containment tree),
	 * in alphabetical order.
	 */
	public static Collection<String> usedValues(EObject object, EStructuralFeature feature) {
		TreeSet<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		Iterator<? extends EObject> contents = object.eResource() != null ? object.eResource().getAllContents()
				: EcoreUtil.getAllContents(List.of(EcoreUtil.getRootContainer(object)));
		while (contents.hasNext()) {
			EObject each = contents.next();
			if (each != object && !feature.isMany() && feature.getEContainingClass().isSuperTypeOf(each.eClass())
					&& each.eGet(feature) instanceof String value && !value.isBlank()) {
				values.add(value);
			}
		}
		return values;
	}

	/** A color chooser whose value is a {@code #RRGGBB} string. */
	static final class HexColorCellEditor extends ColorCellEditor {

		HexColorCellEditor(Composite parent) {
			super(parent);
		}

		@Override
		protected Object doGetValue() {
			return toHex((RGB) super.doGetValue());
		}

		/** Takes a {@code #RRGGBB} string, or an {@link RGB} as the superclass sets at first. */
		@Override
		protected void doSetValue(Object value) {
			super.doSetValue(value instanceof String text ? fromHex(text) : value);
		}

		@Override
		protected Object openDialogBox(Control window) {
			Object rgb = super.openDialogBox(window);
			return rgb == null ? null : toHex((RGB) rgb);
		}

		@Override
		protected void updateContents(Object value) {
			super.updateContents(value instanceof String text ? fromHex(text) : value);
		}
	}

	/** Writes a color as {@code #RRGGBB}, or {@code null} for none. */
	public static String toHex(RGB rgb) {
		return rgb == null ? null : String.format("#%02X%02X%02X", rgb.red, rgb.green, rgb.blue);
	}

	/** Reads a {@code #RRGGBB} or {@code RRGGBB} color; {@code null} if the text is not one. */
	public static RGB fromHex(String text) {
		if (text == null) {
			return null;
		}
		String hex = text.trim().startsWith("#") ? text.trim().substring(1) : text.trim();
		if (!hex.matches("[0-9a-fA-F]{6}")) {
			return null;
		}
		int value = Integer.parseInt(hex, 16);
		return new RGB(value >> 16 & 0xFF, value >> 8 & 0xFF, value & 0xFF);
	}
}
