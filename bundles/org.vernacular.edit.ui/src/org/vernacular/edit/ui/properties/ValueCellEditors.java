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

import java.util.Objects;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColorCellEditor;
import org.eclipse.jface.viewers.DialogCellEditor;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.vernacular.edit.ui.ValueFields;
import org.vernacular.edit.value.EditedValue;
import org.vernacular.edit.value.ValueEditor;
import org.vernacular.edit.value.ValueEditors;

/**
 * Shows {@link ValueEditors}' choices as cell editors, in the property sheet
 * and table cells.
 */
public final class ValueCellEditors {

	private ValueCellEditors() {
	}

	/**
	 * Returns a new cell editor for one property of one object, or
	 * {@code null} for the editor EMF would use: for check boxes and
	 * drop-downs, and for text shown as it is stored.
	 *
	 * @throws IllegalArgumentException if a model file or annotation names an
	 *                                  editor nobody registered
	 */
	public static CellEditor create(Composite parent, ValueEditors editors, EObject object,
			IItemPropertyDescriptor descriptor) {
		Objects.requireNonNull(editors);
		if (descriptor == null || !descriptor.canSetProperty(object)) {
			return null;
		}
		if (descriptor instanceof CellEditorFactory own) {
			CellEditor editor = own.createEditor(parent, object, descriptor);
			if (editor != null) {
				return editor;
			}
		}
		if (!(descriptor.getFeature(object) instanceof EStructuralFeature feature)) {
			return null;
		}
		EditedValue edited = editors.edit(object, feature);
		return switch (edited.getWidget()) {
		case CUSTOM -> edited.getEditor().getCustom() instanceof CellEditorFactory factory
				? factory.createEditor(parent, object, descriptor)
				: text(parent, edited, descriptor.getDisplayName(object));
		case VALUES -> new FeatureValuesCellEditor(parent, object, descriptor);
		case COLOR -> feature.getEType() == EcorePackage.Literals.ESTRING ? new HexColorCellEditor(parent)
				: new ColorCellEditor(parent);
		case SUGGEST -> new SuggestionCellEditor(parent, edited.getSuggestions());
		// A date, spinner or slider is typed in its display format in a cell.
		case TEXT, MULTI_LINE, DATE, SPINNER, SLIDER -> edited.isStoredText() || feature.isMany() ? null
				: text(parent, edited, descriptor.getDisplayName(object));
		case CHECKLIST -> new FeatureValuesCellEditor(parent, object, descriptor);
		case PASSWORD -> new FormattedTextCellEditor(parent, edited, descriptor.getDisplayName(object),
				SWT.SINGLE | SWT.PASSWORD);
		case FILE, FOLDER -> new PathCellEditor(parent, edited);
		case CHECK_BOX, DROP_DOWN -> null;
		};
	}

	/** A text cell editor that shows and reads values in the display format and checks the type's facets. */
	public static CellEditor text(Composite parent, EditedValue edited, String label) {
		return new FormattedTextCellEditor(parent, edited, label);
	}

	/** A path to a file or folder, picked in the platform's dialog. */
	static final class PathCellEditor extends DialogCellEditor {

		private final EditedValue edited;

		PathCellEditor(Composite parent, EditedValue edited) {
			super(parent);
			this.edited = edited;
		}

		@Override
		protected Object openDialogBox(Control cellEditorWindow) {
			String picked = ValueFields.pickPath(cellEditorWindow.getShell(),
					edited.getWidget() == ValueEditor.Widget.FOLDER, edited.getEditor().getPatterns(),
					EditedValue.toPath(getValue()));
			return picked == null ? null : edited.fromPath(picked);
		}

		@Override
		protected void updateContents(Object value) {
			super.updateContents(edited.toText(value));
		}
	}

	/** Text in a display format; an invalid entry is not applied, and its problem is the error message. */
	static final class FormattedTextCellEditor extends TextCellEditor {

		private final EditedValue edited;

		FormattedTextCellEditor(Composite parent, EditedValue edited, String label) {
			this(parent, edited, label, SWT.SINGLE);
		}

		FormattedTextCellEditor(Composite parent, EditedValue edited, String label, int style) {
			super(parent, style);
			this.edited = edited;
			// Asked with the value set, then with each text typed.
			setValidator(value -> {
				if (!(value instanceof String text)) {
					return edited.check(value, label);
				}
				try {
					edited.parse(text, label);
					return null;
				} catch (IllegalArgumentException e) {
					return e.getMessage();
				}
			});
		}

		@Override
		protected void doSetValue(Object value) {
			super.doSetValue(edited.toText(value));
		}

		@Override
		protected Object doGetValue() {
			String text = (String) super.doGetValue();
			try {
				return edited.parse(text, "");
			} catch (IllegalArgumentException e) {
				return null;
			}
		}
	}

	static final class HexColorCellEditor extends ColorCellEditor {

		HexColorCellEditor(Composite parent) {
			super(parent);
		}

		@Override
		protected Object doGetValue() {
			return toHex((RGB) super.doGetValue());
		}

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

	/** A color as {@code #RRGGBB}, or {@code null}. */
	public static String toHex(RGB rgb) {
		return rgb == null ? null : String.format("#%02X%02X%02X", rgb.red, rgb.green, rgb.blue);
	}

	/** The color {@code #RRGGBB} (the {@code #} optional) names, or {@code null} if it names none. */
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
