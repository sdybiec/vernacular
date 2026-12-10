/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.value;

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.vernacular.edit.value.ValueEditor.Widget;

/**
 * How one value is edited: a feature of an object, or a value of a type
 * such as an operation's parameter. Converts between the value and its text
 * in the display format, and checks typed text against the type's facets.
 * {@link ValueEditors#edit} makes one.
 */
public final class EditedValue {

	private final EObject object;
	private final EStructuralFeature feature;
	private final EClassifier type;
	private final ValueEditor editor;
	private final DisplayFormat format;

	EditedValue(EObject object, EStructuralFeature feature, EClassifier type, ValueEditor editor, ValueEditors editors) {
		this.object = object;
		this.feature = feature;
		this.type = type;
		this.editor = editor;
		this.format = type instanceof EDataType dataType && !(type instanceof EEnum)
				? editor.getFormat() != null ? editor.getFormat() : editors.formatFor(dataType)
				: null;
	}

	/** The object whose feature is edited, or {@code null} for a value of a type. */
	public EObject getObject() {
		return object;
	}

	/** The edited feature, or {@code null} for a value of a type. */
	public EStructuralFeature getFeature() {
		return feature;
	}

	public EClassifier getType() {
		return type;
	}

	public ValueEditor getEditor() {
		return editor;
	}

	public Widget getWidget() {
		return editor.getWidget();
	}

	/** Whether the value is edited as text: by one of the text widgets, or a custom editor the user interface cannot show. */
	public boolean isText() {
		return format != null && switch (getWidget()) {
		case TEXT, MULTI_LINE, SUGGEST, CUSTOM -> true;
		default -> false;
		};
	}

	/** The format text is shown and typed in, or {@code null} for values that are not data. */
	public DisplayFormat getFormat() {
		return format;
	}

	/** Whether text is shown and typed as it is stored, as EMF's own editors do. */
	public boolean isStoredText() {
		return format == null || DisplayFormats.isStored(format);
	}

	/** A value as text in the display format; empty for {@code null}. */
	public String toText(Object value) {
		if (value == null) {
			return "";
		}
		if (format == null) {
			return String.valueOf(value);
		}
		try {
			return format.format(value);
		} catch (RuntimeException e) {
			return String.valueOf(value);
		}
	}

	/**
	 * The value typed as text: {@code null} for empty text.
	 *
	 * @throws IllegalArgumentException with a message for the user, such as
	 *                                  "Pages must be a whole number.", if the
	 *                                  text is not a valid value
	 */
	public Object parse(String text, String label) {
		if (text == null || text.isEmpty() || format == null) {
			return null;
		}
		Object value;
		try {
			value = format.parse(text);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException(label + " must be " + format.describe() + ".", e);
		}
		String problem = check(value, label);
		if (problem != null) {
			throw new IllegalArgumentException(problem);
		}
		return value;
	}

	/** What is wrong with a value, for the user, or {@code null} if it keeps its type's facets. */
	public String check(Object value, String label) {
		if (!(type instanceof EDataType dataType)) {
			return null;
		}
		String problem = Facets.check(dataType, value);
		return problem == null ? null : label + " must " + problem + ".";
	}

	/** For {@link Widget#SUGGEST}: the values offered. */
	public Collection<String> getSuggestions() {
		if (editor.getSuggestions() != null && object != null) {
			return editor.getSuggestions().apply(object);
		}
		if (object != null && feature instanceof EAttribute) {
			return ValueEditors.usedValues(object, feature);
		}
		return List.of();
	}

	@Override
	public String toString() {
		return "EditedValue[" + (feature != null ? feature.getName() : type.getName()) + ", " + getWidget() + "]";
	}
}
