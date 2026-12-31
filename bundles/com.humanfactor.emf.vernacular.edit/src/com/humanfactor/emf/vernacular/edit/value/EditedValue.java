/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.value;

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.osgi.util.NLS;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist;
import com.humanfactor.emf.vernacular.edit.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;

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

	/**
	 * The widget that edits the value: the editor's, except that a date
	 * editor on a value that isn't a date, and a spinner or slider on a value
	 * that isn't a whole number that always has a value, are text; and a
	 * slider without both bounds is a spinner.
	 */
	public Widget getWidget() {
		if (feature != null && FeatureMaps.isFeatureMap(feature)) {
			return Widget.VALUES;
		}
		Widget widget = editor.getWidget();
		return switch (widget) {
		case DATE -> format != null && isDate(type.getInstanceClass()) ? Widget.DATE : Widget.TEXT;
		case SPINNER, SLIDER -> {
			Facets.Range range = getRange();
			if (range == null || !alwaysHasValue()) {
				yield Widget.TEXT;
			}
			yield widget == Widget.SLIDER && range.bounded() ? Widget.SLIDER : Widget.SPINNER;
		}
		case FILE, FOLDER -> format != null && isPath(type.getInstanceClass()) ? widget : Widget.TEXT;
		case PASSWORD -> type.getInstanceClass() == String.class && (feature == null || !feature.isMany())
				? Widget.PASSWORD
				: Widget.TEXT;
		case CHECKLIST -> {
			boolean choices = type instanceof EEnum
					|| feature instanceof EReference reference && !reference.isContainment();
			if (feature != null && feature.isMany()) {
				yield choices ? Widget.CHECKLIST : Widget.VALUES;
			}
			yield choices ? Widget.DROP_DOWN : Widget.TEXT;
		}
		default -> widget;
		};
	}

	/** Whether a Java type holds a path a file or folder chooser can give: a string or a URI. */
	public static boolean isPath(Class<?> type) {
		return type == String.class || type == org.eclipse.emf.common.util.URI.class || type == java.net.URI.class;
	}

	/** A file or folder picked in a chooser, as a value of the edited type. */
	public Object fromPath(String path) {
		Class<?> instance = type.getInstanceClass();
		if (instance == org.eclipse.emf.common.util.URI.class) {
			return org.eclipse.emf.common.util.URI.createFileURI(path);
		}
		if (instance == java.net.URI.class) {
			return java.nio.file.Path.of(path).toUri();
		}
		return path;
	}

	/** The file system path of a value, for starting a chooser; {@code null} if there is none. */
	public static String toPath(Object value) {
		if (value instanceof org.eclipse.emf.common.util.URI uri) {
			return uri.isFile() ? uri.toFileString() : null;
		}
		if (value instanceof java.net.URI uri) {
			try {
				return java.nio.file.Path.of(uri).toString();
			} catch (RuntimeException e) {
				return null;
			}
		}
		return value instanceof String path && !path.isEmpty() ? path : null;
	}

	/** The whole numbers the value may be, or {@code null} if it isn't a whole number. */
	public Facets.Range getRange() {
		return type instanceof EDataType dataType && !(type instanceof EEnum) ? Facets.range(dataType) : null;
	}

	/**
	 * Whether the value always has one: a primitive, or a required feature, but
	 * not an unsettable attribute, whose value can be unknown. Such a value
	 * can't be emptied, so it can be edited without text.
	 */
	public boolean alwaysHasValue() {
		if (KnownValues.canBeUnknown(feature)) {
			return false;
		}
		Class<?> instance = type.getInstanceClass();
		return instance != null && instance.isPrimitive() || feature != null && feature.getLowerBound() >= 1;
	}

	/** Whether a Java type holds a date a calendar can pick: a {@code LocalDate}, {@code LocalDateTime} or {@code Date}. */
	public static boolean isDate(Class<?> type) {
		return type == java.time.LocalDate.class || type == java.time.LocalDateTime.class
				|| type == java.util.Date.class;
	}

	/** The day of a date value, for a calendar; {@code null} if there is none. */
	public static java.time.LocalDate toDay(Object value) {
		if (value instanceof java.time.LocalDate day) {
			return day;
		}
		if (value instanceof java.time.LocalDateTime time) {
			return time.toLocalDate();
		}
		if (value instanceof java.util.Date date) {
			return java.time.LocalDate.ofInstant(date.toInstant(), java.time.ZoneId.systemDefault());
		}
		return null;
	}

	/**
	 * A value of the edited type on a day picked from a calendar, keeping the
	 * time of day of the current value, if any.
	 */
	public Object withDay(Object current, java.time.LocalDate day) {
		Class<?> instance = type.getInstanceClass();
		if (instance == java.time.LocalDateTime.class) {
			java.time.LocalTime time = current instanceof java.time.LocalDateTime old ? old.toLocalTime()
					: java.time.LocalTime.MIDNIGHT;
			return day.atTime(time);
		}
		if (instance == java.util.Date.class) {
			java.time.ZoneId zone = java.time.ZoneId.systemDefault();
			java.time.LocalTime time = current instanceof java.util.Date old
					? java.time.LocalDateTime.ofInstant(old.toInstant(), zone).toLocalTime()
					: java.time.LocalTime.MIDNIGHT;
			return java.util.Date.from(day.atTime(time).atZone(zone).toInstant());
		}
		return day;
	}

	/** A whole number as a value of the edited type. */
	public Object fromWhole(long number) {
		Class<?> instance = type.getInstanceClass();
		if (instance == long.class || instance == Long.class) {
			return number;
		}
		if (instance == short.class || instance == Short.class) {
			return (short) number;
		}
		if (instance == byte.class || instance == Byte.class) {
			return (byte) number;
		}
		if (instance == java.math.BigInteger.class) {
			return java.math.BigInteger.valueOf(number);
		}
		return (int) number;
	}

	/** Whether the value is edited as text: by one of the text widgets, or a custom editor the user interface cannot show. */
	public boolean isText() {
		return format != null && switch (getWidget()) {
		case TEXT, MULTI_LINE, SUGGEST, CUSTOM, DATE, FILE, FOLDER, PASSWORD -> true;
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
			throw new IllegalArgumentException(NLS.bind(Messages.EditedValue_mustBe, label, format.describe()), e);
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
		return problem == null ? null : NLS.bind(Messages.EditedValue_must, label, problem);
	}

	/** Whether text is {@linkplain ValueEditor#withAssist completed} as it is typed. */
	public boolean hasAssist() {
		return editor.getAssist() != null && object != null
				&& (getWidget() == Widget.TEXT || getWidget() == Widget.MULTI_LINE || getWidget() == Widget.COLOR
						|| getWidget() == Widget.CUSTOM);
	}

	/** What can be typed at the caret of text being edited. */
	public List<TextAssist.Proposal> propose(String text, int caret) {
		return hasAssist() ? editor.getAssist().propose(object, text, caret) : List.of();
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
