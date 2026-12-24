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
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;

import com.humanfactor.emf.vernacular.edit.assist.TextAssist;

/**
 * How one kind of value is edited, independent of any user interface: the
 * widget that edits it and, for text, the format it is shown and typed in.
 * The property sheet and tables show a value editor as a cell editor, and
 * wizards and dialogs as a form field.
 *
 * <p>
 * {@link ValueEditors} chooses the editor for each feature.
 */
public final class ValueEditor {

	/** The widget that edits a value. */
	public enum Widget {
		/** One line of text, converted with the display format. */
		TEXT,
		/** Several lines of text. */
		MULTI_LINE,
		/** Text, with values to pick from. */
		SUGGEST,
		/** A check box, for booleans. */
		CHECK_BOX,
		/** A list to pick one of: enumeration literals or model objects. */
		DROP_DOWN,
		/** A color, picked in a dialog; stored as an SWT color or as {@code #RRGGBB} text. */
		COLOR,
		/** The values of a many-valued feature, edited in a dialog. */
		VALUES,
		/**
		 * A date as text in the display format, with a button that picks one from
		 * a calendar; empty text is no value. For other types, text.
		 */
		DATE,
		/**
		 * A whole number with arrows that step it, within its facet bounds; only
		 * for a number that always has a value, a primitive or a required feature.
		 * Otherwise text, which can be empty.
		 */
		SPINNER,
		/**
		 * A whole number picked on a scale between its facet bounds, under the
		 * same rule as the spinner; a spinner where the type has no upper and
		 * lower bound.
		 */
		SLIDER,
		/**
		 * A path to a file as text, with a Browse button that picks one; stored
		 * as a string or a file URI. For other types, text.
		 */
		FILE,
		/** A path to a folder, as {@link #FILE} is to a file. */
		FOLDER,
		/**
		 * A check box for each choice of a many-valued enumeration or
		 * non-containment reference. For other features, the values dialog, or
		 * the single value's own widget.
		 */
		CHECKLIST,
		/** Text that is never shown: masked as it is typed, and in labels. Only for strings. */
		PASSWORD,
		/** An editor the user interface supplies itself; see {@link #getCustom()}. */
		CUSTOM
	}

	private final Widget widget;
	private final DisplayFormat format;
	private final Function<EObject, ? extends Collection<String>> suggestions;
	private final Object custom;
	private final List<String> patterns;
	private final TextAssist assist;

	private ValueEditor(Widget widget, DisplayFormat format, Function<EObject, ? extends Collection<String>> suggestions,
			Object custom) {
		this(widget, format, suggestions, custom, List.of(), null);
	}

	private ValueEditor(Widget widget, DisplayFormat format, Function<EObject, ? extends Collection<String>> suggestions,
			Object custom, List<String> patterns, TextAssist assist) {
		this.widget = Objects.requireNonNull(widget);
		this.format = format;
		this.suggestions = suggestions;
		this.custom = custom;
		this.patterns = List.copyOf(patterns);
		this.assist = assist;
	}

	/** One line of text in the value's display format. */
	public static ValueEditor text() {
		return new ValueEditor(Widget.TEXT, null, null, null);
	}

	/** Several lines of text. */
	public static ValueEditor multiLine() {
		return new ValueEditor(Widget.MULTI_LINE, null, null, null);
	}

	/** Text, offering the values a function gives for the object being edited. */
	public static ValueEditor suggest(Function<EObject, ? extends Collection<String>> suggestions) {
		return new ValueEditor(Widget.SUGGEST, null, Objects.requireNonNull(suggestions), null);
	}

	/** Text, offering the values other objects of the model have for the same feature. */
	public static ValueEditor usedValues() {
		return new ValueEditor(Widget.SUGGEST, null, null, null);
	}

	/** A check box. */
	public static ValueEditor checkBox() {
		return new ValueEditor(Widget.CHECK_BOX, null, null, null);
	}

	/** A drop-down list of enumeration literals or model objects. */
	public static ValueEditor dropDown() {
		return new ValueEditor(Widget.DROP_DOWN, null, null, null);
	}

	/** A color dialog. */
	public static ValueEditor color() {
		return new ValueEditor(Widget.COLOR, null, null, null);
	}

	/** Text with a button that picks a date from a calendar. */
	public static ValueEditor date() {
		return new ValueEditor(Widget.DATE, null, null, null);
	}

	/** A spinner, for a whole number that always has a value. */
	public static ValueEditor spinner() {
		return new ValueEditor(Widget.SPINNER, null, null, null);
	}

	/** A slider, for a bounded whole number that always has a value. */
	public static ValueEditor slider() {
		return new ValueEditor(Widget.SLIDER, null, null, null);
	}

	/**
	 * A file chooser.
	 *
	 * @param patterns the file name patterns to offer, such as {@code "*.csv"};
	 *                 none offers every file
	 */
	public static ValueEditor file(String... patterns) {
		return new ValueEditor(Widget.FILE, null, null, null, List.of(patterns), null);
	}

	public static ValueEditor folder() {
		return new ValueEditor(Widget.FOLDER, null, null, null);
	}

	public static ValueEditor checklist() {
		return new ValueEditor(Widget.CHECKLIST, null, null, null);
	}

	public static ValueEditor password() {
		return new ValueEditor(Widget.PASSWORD, null, null, null);
	}

	/** A dialog for the values of a many-valued feature. */
	public static ValueEditor values() {
		return new ValueEditor(Widget.VALUES, null, null, null);
	}

	/**
	 * An editor the user interface supplies: for example, the property sheet
	 * takes an {@code com.humanfactor.emf.vernacular.edit.ui.properties.CellEditorFactory},
	 * and forms an {@code com.humanfactor.emf.vernacular.edit.ui.TextComposer}.
	 * Where the user interface cannot show it, the value is edited as text.
	 */
	public static ValueEditor custom(Object editor) {
		return new ValueEditor(Widget.CUSTOM, null, null, Objects.requireNonNull(editor));
	}

	/** The same editor, showing and reading text in the given format in place of the data type's. */
	public ValueEditor withFormat(DisplayFormat format) {
		return new ValueEditor(widget, Objects.requireNonNull(format), suggestions, custom, patterns, assist);
	}

	/**
	 * The same editor, completing text as it is typed. It is for
	 * {@link Widget#TEXT}, {@link Widget#MULTI_LINE}, {@link Widget#CUSTOM} where
	 * it is edited as text and, for colors with names, {@link Widget#COLOR};
	 * others don't use it.
	 */
	public ValueEditor withAssist(TextAssist assist) {
		return new ValueEditor(widget, format, suggestions, custom, patterns, Objects.requireNonNull(assist));
	}

	public Widget getWidget() {
		return widget;
	}

	/** The format this editor sets, or {@code null} to use the data type's. */
	public DisplayFormat getFormat() {
		return format;
	}

	/**
	 * For {@link Widget#SUGGEST}: the values offered for an object, or
	 * {@code null} for the values other objects have.
	 */
	public Function<EObject, ? extends Collection<String>> getSuggestions() {
		return suggestions;
	}

	/** What completes text as it is typed, or {@code null}. */
	public TextAssist getAssist() {
		return assist;
	}

	/** For {@link Widget#CUSTOM}: what the user interface supplies. */
	public Object getCustom() {
		return custom;
	}

	/** For {@link Widget#FILE}: the file name patterns to offer; empty for every file. */
	public List<String> getPatterns() {
		return patterns;
	}

	@Override
	public String toString() {
		return "ValueEditor[" + widget + "]";
	}
}
