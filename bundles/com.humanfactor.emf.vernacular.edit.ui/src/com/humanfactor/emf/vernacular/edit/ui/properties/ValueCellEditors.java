/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.properties;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

import org.eclipse.emf.common.ui.celleditor.ExtendedComboBoxCellEditor;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColorCellEditor;
import org.eclipse.jface.viewers.DialogCellEditor;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Text;
import com.humanfactor.emf.vernacular.edit.ui.AssistedText;
import com.humanfactor.emf.vernacular.edit.ui.ChoiceText;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;

/**
 * Shows {@link ValueEditors}' choices as cell editors, in the property sheet
 * and table cells.
 */
public final class ValueCellEditors {

	private ValueCellEditors() {
	}

	/**
	 * Returns a new cell editor for one property of one object, or
	 * {@code null} for the editor EMF would use: for check boxes,
	 * drop-downs that aren't too long, and text shown as it is stored.
	 *
	 * @throws IllegalArgumentException if a model file or annotation names an
	 *                                  editor nobody registered
	 */
	public static CellEditor create(Composite parent, ValueEditors editors, EObject object,
			IItemPropertyDescriptor descriptor) {
		CellEditor editor = make(parent, editors, object, descriptor);
		if (editor != null && editor.getControl() != null) {
			ControlNames.setAll(editor.getControl(), descriptor.getDisplayName(object));
		}
		return editor;
	}

	private static CellEditor make(Composite parent, ValueEditors editors, EObject object,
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
				: edited.hasAssist() && !feature.isMany()
						? new AssistedCellEditor(parent, edited, descriptor.getDisplayName(object))
				: text(parent, edited, descriptor.getDisplayName(object));
		case VALUES -> new FeatureValuesCellEditor(parent, object, descriptor);
		// A color that can also be a name is typed; the dialog would show none for it.
		case COLOR -> edited.hasAssist() ? new AssistedCellEditor(parent, edited, descriptor.getDisplayName(object))
				: feature.getEType() == EcorePackage.Literals.ESTRING ? new HexColorCellEditor(parent)
				: new ColorCellEditor(parent);
		case SUGGEST -> new SuggestionCellEditor(parent, edited.getSuggestions());
		// A slider is typed in its display format in a cell.
		case TEXT, MULTI_LINE, SLIDER -> edited.hasAssist() && !feature.isMany()
				? new AssistedCellEditor(parent, edited, descriptor.getDisplayName(object))
				: feature.isMany() || edited.isStoredText() && !KnownValues.canBeUnknown(feature) ? null
				: text(parent, edited, descriptor.getDisplayName(object));
		case DATE -> feature.isMany() || edited.isStoredText() && !KnownValues.canBeUnknown(feature) ? null
				: new DateCellEditor(parent, edited, descriptor.getDisplayName(object));
		case SPINNER -> feature.isMany() ? null : new SpinnerCellEditor(parent, edited);
		case CHECKLIST -> new FeatureValuesCellEditor(parent, object, descriptor);
		case PASSWORD -> new FormattedTextCellEditor(parent, edited, descriptor.getDisplayName(object),
				SWT.SINGLE | SWT.PASSWORD);
		case FILE, FOLDER -> new PathCellEditor(parent, edited);
		case DROP_DOWN -> {
			Collection<?> choices = feature.isMany() ? null : descriptor.getChoiceOfValues(object);
			yield choices == null || !ChoiceSearch.isLong(choices) ? null
					: new ChoiceCellEditor(parent, choices, descriptor.getLabelProvider(object)::getText);
		}
		// EMF's list has only true and false.
		case CHECK_BOX -> feature.isMany() || edited.alwaysHasValue() ? null
				: new ExtendedComboBoxCellEditor(parent, Arrays.asList(null, true, false), new LabelProvider() {
					@Override
					public String getText(Object element) {
						return element == null ? "" : element.toString();
					}
				}, false);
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

	/**
	 * A date typed in its display format, with a button that opens the same
	 * calendar as a date field.
	 */
	static final class DateCellEditor extends FormattedTextCellEditor {

		private final EditedValue edited;
		private final String label;
		private Button pick;

		DateCellEditor(Composite parent, EditedValue edited, String label) {
			super(parent, edited, label, SWT.SINGLE, true);
			this.edited = edited;
			this.label = label;
			create(parent);
		}

		@Override
		protected Control createControl(Composite parent) {
			Composite cell = new Composite(parent, SWT.NONE);
			Text typed = (Text) super.createControl(cell);
			pick = new Button(cell, SWT.PUSH);
			pick.setText("...");
			pick.setToolTipText(Messages.ValueCellEditors_pickADay);
			cell.setLayout(new Layout() {
				@Override
				protected Point computeSize(Composite composite, int wHint, int hHint, boolean flushCache) {
					Point text = typed.computeSize(SWT.DEFAULT, SWT.DEFAULT, flushCache);
					Point button = pick.computeSize(SWT.DEFAULT, SWT.DEFAULT, flushCache);
					return new Point(text.x + button.x, Math.max(text.y, button.y));
				}

				@Override
				protected void layout(Composite composite, boolean flushCache) {
					Rectangle area = composite.getClientArea();
					int width = Math.min(area.width, pick.computeSize(SWT.DEFAULT, area.height, flushCache).x);
					typed.setBounds(0, 0, area.width - width, area.height);
					pick.setBounds(area.width - width, 0, width, area.height);
				}
			});
			pick.addListener(SWT.Selection, e -> pick(typed));
			return cell;
		}

		private void pick(Text typed) {
			Object current;
			try {
				current = edited.parse(typed.getText(), label);
			} catch (IllegalArgumentException invalid) {
				current = null;
			}
			LocalDate day = ValueFields.pickDay(typed.getShell(), EditedValue.toDay(current));
			if (day != null) {
				String shown = edited.toText(edited.withDay(current, day));
				typed.setText(shown == null ? "" : shown);
				// A picked day is a choice made: apply it at once.
				markDirty();
				fireApplyEditorValue();
				deactivate();
			} else if (!typed.isDisposed()) {
				typed.setFocus();
			}
		}

		@Override
		protected void focusLost() {
			// Moving to the button keeps the cell open.
			if (pick != null && !pick.isDisposed() && pick.getDisplay().getCursorControl() == pick) {
				return;
			}
			super.focusLost();
		}
	}

	/** A whole number that always has a value, in a spinner within its range; it can also be typed. */
	static final class SpinnerCellEditor extends CellEditor {

		private final EditedValue edited;
		private Spinner spinner;

		SpinnerCellEditor(Composite parent, EditedValue edited) {
			super(parent, SWT.NONE);
			this.edited = edited;
			int min = (int) Math.max(Integer.MIN_VALUE, edited.getRange().min());
			int max = (int) Math.min(Integer.MAX_VALUE, edited.getRange().max());
			spinner.setValues(min, min, max, 0, 1, 10);
		}

		@Override
		protected Control createControl(Composite parent) {
			spinner = new Spinner(parent, SWT.NONE);
			spinner.addListener(SWT.DefaultSelection, e -> apply());
			spinner.addListener(SWT.FocusOut, e -> apply());
			spinner.addListener(SWT.Traverse, e -> {
				if (e.detail == SWT.TRAVERSE_ESCAPE) {
					e.doit = false;
					fireCancelEditor();
				}
			});
			spinner.addListener(SWT.Modify, e -> valueChanged(true, true));
			return spinner;
		}

		private void apply() {
			if (isActivated()) {
				fireApplyEditorValue();
				deactivate();
			}
		}

		@Override
		protected Object doGetValue() {
			return edited.fromWhole(spinner.getSelection());
		}

		@Override
		protected void doSetFocus() {
			spinner.setFocus();
		}

		@Override
		protected void doSetValue(Object value) {
			int number = value instanceof Number whole ? (int) whole.longValue() : spinner.getMinimum();
			spinner.setSelection(Math.min(spinner.getMaximum(), Math.max(spinner.getMinimum(), number)));
		}
	}

	/** Text that shows what can go where the caret is, as a form's field does. */
	static final class AssistedCellEditor extends FormattedTextCellEditor {

		private final EditedValue assisted;
		private AssistedText assist;

		AssistedCellEditor(Composite parent, EditedValue edited, String label) {
			super(parent, edited, label, SWT.SINGLE, true);
			this.assisted = edited;
			create(parent);
		}

		@Override
		protected Control createControl(Composite parent) {
			Control control = super.createControl(parent);
			assist = AssistedText.on(text, assisted, () -> {
				if (isActivated()) {
					super.focusLost();
				}
			});
			return control;
		}

		AssistedText getAssist() {
			return assist;
		}

		/** The list takes the focus when it is clicked. */
		@Override
		protected void focusLost() {
			if (!assist.isOpen()) {
				super.focusLost();
			}
		}

		/** Escape closes only the list. */
		@Override
		protected void keyReleaseOccured(KeyEvent event) {
			if (!assist.isOpen()) {
				super.keyReleaseOccured(event);
			}
		}

		@Override
		protected boolean dependsOnExternalFocusListener() {
			return false;
		}
	}

	/** Text that finds one of many choices; picking one applies it. */
	static final class ChoiceCellEditor extends TextCellEditor {

		private final Collection<?> choices;
		private final Function<Object, String> labels;
		private ChoiceText choice;
		private Object value;

		ChoiceCellEditor(Composite parent, Collection<?> choices, Function<Object, String> labels) {
			super();
			setStyle(SWT.SINGLE);
			this.choices = choices;
			this.labels = labels;
			create(parent);
		}

		@Override
		protected Control createControl(Composite parent) {
			Control control = super.createControl(parent);
			choice = ChoiceText.on(text, () -> choices, labels, () -> value, picked -> {
				value = picked;
				markDirty();
			}, () -> {
				if (isActivated()) {
					super.focusLost();
				}
			}).onPicked(() -> {
				if (isActivated()) {
					fireApplyEditorValue();
					deactivate();
				}
			});
			return control;
		}

		ChoiceText getChoice() {
			return choice;
		}

		@Override
		protected Object doGetValue() {
			return value;
		}

		@Override
		protected void doSetValue(Object newValue) {
			value = newValue;
			choice.show();
		}

		/** Enter and leaving the cell pick what the text says; the list takes the focus when it is clicked. */
		@Override
		protected void handleDefaultSelection(SelectionEvent event) {
			if (!choice.isOpen()) {
				choice.settle();
				super.handleDefaultSelection(event);
			}
		}

		@Override
		protected void focusLost() {
			if (!choice.isOpen()) {
				choice.settle();
				super.focusLost();
			}
		}

		/** Escape closes only the list. */
		@Override
		protected void keyReleaseOccured(KeyEvent event) {
			if (!choice.isOpen()) {
				super.keyReleaseOccured(event);
			}
		}

		@Override
		protected boolean dependsOnExternalFocusListener() {
			return false;
		}
	}

	/** Text in a display format; an invalid entry is not applied, and its problem is the error message. */
	static class FormattedTextCellEditor extends TextCellEditor {

		private final EditedValue edited;

		FormattedTextCellEditor(Composite parent, EditedValue edited, String label) {
			this(parent, edited, label, SWT.SINGLE);
		}

		FormattedTextCellEditor(Composite parent, EditedValue edited, String label, int style) {
			this(parent, edited, label, style, false);
			create(parent);
		}

		/**
		 * Doesn't create the control, so that a subclass can once its own fields
		 * are set.
		 */
		FormattedTextCellEditor(Composite parent, EditedValue edited, String label, int style,
				boolean createLater) {
			super();
			setStyle(style);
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
