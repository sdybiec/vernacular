/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import org.eclipse.jface.fieldassist.ControlDecoration;
import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.ColorDialog;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;
import org.vernacular.edit.ui.properties.ValueCellEditors;
import org.vernacular.edit.value.EditedValue;

/**
 * Shows a value editor as a form field, in wizards and dialogs: a text box,
 * several lines, text with suggestions, a check box, a drop-down, or a color
 * with a button that picks one. Each field shows its own problem beside it.
 */
public final class ValueFields {

	/** What a field edits: a form's field or an operation's argument. */
	public interface Binding {

		EditedValue getEditing();

		Object getValue();

		void setValue(Object value);

		String getText();

		/** Reads text; returns its problem, or {@code null} if it was set. */
		String setText(String text);

		/** For drop-downs: the values to pick from. */
		List<Object> getChoices();
	}

	/** A field on a form. */
	public static final class ValueField {

		private final Control control;
		private final Control layout;
		private final ControlDecoration marker;
		private String problem;

		ValueField(Control control, Control layout) {
			this.control = control;
			this.layout = layout;
			this.marker = new ControlDecoration(control, SWT.LEFT | SWT.TOP);
			marker.setImage(FieldDecorationRegistry.getDefault()
					.getFieldDecoration(FieldDecorationRegistry.DEC_ERROR).getImage());
			marker.hide();
		}

		/** The control that edits the value. */
		public Control getControl() {
			return control;
		}

		/** The control to lay out: the edit control, or the composite around it and its button. */
		public Control getLayoutControl() {
			return layout;
		}

		/** Shows a problem beside the field, or hides it for {@code null}. */
		public void showProblem(String problem) {
			this.problem = problem;
			if (problem == null) {
				marker.setDescriptionText(null);
				marker.hide();
			} else {
				marker.setDescriptionText(problem);
				marker.show();
			}
		}

		/** The problem shown beside the field, or {@code null}. */
		public String getProblem() {
			return problem;
		}

		public void setEnabled(boolean enabled) {
			layout.setEnabled(enabled);
			control.setEnabled(enabled);
		}
	}

	private ValueFields() {
	}

	/**
	 * Makes the field for a value.
	 *
	 * @param choiceText how a choice is shown in a drop-down
	 * @param changed    run after each change the user makes
	 */
	public static ValueField create(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		EditedValue editing = binding.getEditing();
		return switch (editing.getWidget()) {
		case CHECK_BOX -> checkBox(parent, binding, changed);
		case DROP_DOWN -> dropDown(parent, binding, choiceText, changed);
		case SUGGEST -> suggest(parent, binding, editing.getSuggestions(), changed);
		case MULTI_LINE -> text(parent, binding, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL, changed);
		case COLOR -> color(parent, binding, changed);
		case VALUES -> {
			Text text = new Text(parent, SWT.BORDER | SWT.READ_ONLY);
			text.setText(binding.getText());
			yield new ValueField(text, text);
		}
		case TEXT, CUSTOM -> text(parent, binding, SWT.BORDER, changed);
		};
	}

	private static ValueField text(Composite parent, Binding binding, int style, Runnable changed) {
		Text text = new Text(parent, style);
		text.setText(binding.getText());
		if ((style & SWT.MULTI) != 0) {
			GridDataFactory.fillDefaults().hint(SWT.DEFAULT, text.getLineHeight() * 4).applyTo(text);
		}
		text.addModifyListener(e -> {
			binding.setText(text.getText());
			changed.run();
		});
		return new ValueField(text, text);
	}

	private static ValueField suggest(Composite parent, Binding binding, Collection<String> suggestions,
			Runnable changed) {
		Combo combo = new Combo(parent, SWT.DROP_DOWN);
		combo.setItems(suggestions.toArray(String[]::new));
		combo.setText(binding.getText());
		combo.addModifyListener(e -> {
			binding.setText(combo.getText());
			changed.run();
		});
		return new ValueField(combo, combo);
	}

	private static ValueField checkBox(Composite parent, Binding binding, Runnable changed) {
		Button button = new Button(parent, SWT.CHECK);
		button.setSelection(Boolean.TRUE.equals(binding.getValue()));
		button.addListener(SWT.Selection, e -> {
			binding.setValue(button.getSelection());
			changed.run();
		});
		return new ValueField(button, button);
	}

	private static ValueField dropDown(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		Combo combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
		List<Object> choices = binding.getChoices();
		combo.setItems(choices.stream().map(choiceText).toArray(String[]::new));
		int current = choices.indexOf(binding.getValue());
		if (current >= 0) {
			combo.select(current);
		}
		combo.addListener(SWT.Selection, e -> {
			int index = combo.getSelectionIndex();
			binding.setValue(index < 0 ? null : choices.get(index));
			changed.run();
		});
		return new ValueField(combo, combo);
	}

	/** A color as {@code #RRGGBB} text, with a button that picks one. */
	private static ValueField color(Composite parent, Binding binding, Runnable changed) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Text text = new Text(composite, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
		boolean rgb = binding.getValue() instanceof RGB || binding.getEditing().getType().getInstanceClass() == RGB.class;
		text.setText(rgb ? nonNull(ValueCellEditors.toHex((RGB) binding.getValue())) : binding.getText());
		text.addModifyListener(e -> {
			if (rgb) {
				binding.setValue(ValueCellEditors.fromHex(text.getText()));
			} else {
				binding.setText(text.getText());
			}
			changed.run();
		});
		Button pick = new Button(composite, SWT.PUSH);
		pick.setText("...");
		pick.addListener(SWT.Selection, e -> {
			ColorDialog dialog = new ColorDialog(parent.getShell());
			RGB current = ValueCellEditors.fromHex(text.getText());
			if (current != null) {
				dialog.setRGB(current);
			}
			RGB picked = dialog.open();
			if (picked != null) {
				text.setText(ValueCellEditors.toHex(picked));
			}
		});
		return new ValueField(text, composite);
	}

	private static String nonNull(String text) {
		return text == null ? "" : text;
	}
}
