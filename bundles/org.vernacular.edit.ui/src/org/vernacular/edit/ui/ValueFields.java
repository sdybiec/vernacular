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

import java.util.ArrayList;
import java.util.Arrays;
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
import org.eclipse.swt.widgets.Event;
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
		private Runnable refresher = () -> {
		};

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

		/**
		 * Shows the value as it stands, for a value changed elsewhere; text the
		 * user is typing in a field that commits on leaving is kept.
		 */
		public void refresh() {
			if (!control.isDisposed()) {
				refresher.run();
			}
		}

		/** A read-only text field that shows a value read afresh on each refresh. */
		static ValueField readOnly(Text text, java.util.function.Supplier<String> value) {
			return new ValueField(text, text).onRefresh(() -> show(text, value.get()));
		}

		ValueField onRefresh(Runnable refresher) {
			this.refresher = refresher;
			return this;
		}
	}

	/** When a field hands typed text to its binding. */
	public enum Commit {
		/** On every keystroke, as wizards and dialogs do, which set values on a new object. */
		EACH_CHANGE,
		/**
		 * When the user presses Enter or leaves the field, as a form over an
		 * existing object does, so each edit is one change to the model.
		 * Check boxes, drop-downs and picked colors still commit at once.
		 */
		ON_LEAVE
	}

	private ValueFields() {
	}

	/**
	 * Makes the field for a value, handing each change to it as the user types.
	 *
	 * @param choiceText how a choice is shown in a drop-down
	 * @param changed    run after each change the user makes
	 */
	public static ValueField create(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		return create(parent, binding, choiceText, changed, Commit.EACH_CHANGE);
	}

	/**
	 * Makes the field for a value.
	 *
	 * @param choiceText how a choice is shown in a drop-down
	 * @param changed    run after each change handed to the binding
	 * @param commit     when typed text is handed to the binding
	 */
	public static ValueField create(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed, Commit commit) {
		EditedValue editing = binding.getEditing();
		return switch (editing.getWidget()) {
		case CHECK_BOX -> checkBox(parent, binding, changed);
		case DROP_DOWN -> dropDown(parent, binding, choiceText, changed);
		case SUGGEST -> suggest(parent, binding, editing.getSuggestions(), changed, commit);
		case MULTI_LINE -> text(parent, binding, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL, changed, commit);
		case COLOR -> color(parent, binding, changed, commit);
		case VALUES -> {
			Text text = new Text(parent, SWT.BORDER | SWT.READ_ONLY);
			text.setText(binding.getText());
			yield new ValueField(text, text).onRefresh(() -> show(text, binding.getText()));
		}
		case TEXT, CUSTOM -> text(parent, binding, SWT.BORDER, changed, commit);
		};
	}

	/** Text the field shows and its binding can read and set. */
	private interface TextAccess {
		String get();

		void set(String text);
	}

	/**
	 * Wires a text control: hands its text to the binding as the user types,
	 * or on Enter and on leaving it; refreshes it from the binding unless the
	 * user is typing text not yet handed over.
	 */
	private static ValueField textual(ValueField field, Control control, TextAccess shown, TextAccess bound,
			Runnable changed, Commit commit) {
		String[] last = { shown.get() };
		if (commit == Commit.EACH_CHANGE) {
			control.addListener(SWT.Modify, e -> {
				bound.set(shown.get());
				changed.run();
			});
		} else {
			Runnable hand = () -> {
				String text = shown.get();
				if (!text.equals(last[0])) {
					last[0] = text;
					bound.set(text);
					changed.run();
				}
			};
			control.addListener(SWT.DefaultSelection, e -> hand.run());
			control.addListener(SWT.FocusOut, e -> hand.run());
		}
		return field.onRefresh(() -> {
			boolean typing = commit == Commit.ON_LEAVE && control.isFocusControl() && !shown.get().equals(last[0]);
			if (!typing) {
				String text = bound.get();
				last[0] = text;
				if (!text.equals(shown.get())) {
					shown.set(text);
				}
			}
		});
	}

	private static ValueField text(Composite parent, Binding binding, int style, Runnable changed, Commit commit) {
		Text text = new Text(parent, style);
		text.setText(binding.getText());
		if ((style & SWT.MULTI) != 0) {
			GridDataFactory.fillDefaults().hint(SWT.DEFAULT, text.getLineHeight() * 4).applyTo(text);
		}
		return textual(new ValueField(text, text), text, access(text), access(binding), changed, commit);
	}

	private static ValueField suggest(Composite parent, Binding binding, Collection<String> suggestions,
			Runnable changed, Commit commit) {
		Combo combo = new Combo(parent, SWT.DROP_DOWN);
		combo.setItems(suggestions.toArray(String[]::new));
		combo.setText(binding.getText());
		TextAccess shown = new TextAccess() {
			@Override
			public String get() {
				return combo.getText();
			}

			@Override
			public void set(String text) {
				combo.setText(text);
			}
		};
		ValueField field = textual(new ValueField(combo, combo), combo, shown, access(binding), changed, commit);
		if (commit == Commit.ON_LEAVE) {
			// Picking a suggestion is a choice made, like a drop-down's.
			combo.addListener(SWT.Selection, e -> combo.notifyListeners(SWT.DefaultSelection, e));
		}
		return field;
	}

	private static ValueField checkBox(Composite parent, Binding binding, Runnable changed) {
		Button button = new Button(parent, SWT.CHECK);
		button.setSelection(Boolean.TRUE.equals(binding.getValue()));
		button.addListener(SWT.Selection, e -> {
			binding.setValue(button.getSelection());
			changed.run();
		});
		return new ValueField(button, button)
				.onRefresh(() -> button.setSelection(Boolean.TRUE.equals(binding.getValue())));
	}

	private static ValueField dropDown(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		Combo combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
		List<List<Object>> choices = new ArrayList<>(List.of(List.of()));
		Runnable fill = () -> {
			List<Object> current = binding.getChoices();
			choices.set(0, current);
			String[] items = current.stream().map(choiceText).toArray(String[]::new);
			if (!Arrays.equals(items, combo.getItems())) {
				combo.setItems(items);
			}
			int index = current.indexOf(binding.getValue());
			if (index >= 0) {
				combo.select(index);
			} else {
				combo.deselectAll();
			}
		};
		fill.run();
		combo.addListener(SWT.Selection, e -> {
			int index = combo.getSelectionIndex();
			binding.setValue(index < 0 ? null : choices.get(0).get(index));
			changed.run();
		});
		return new ValueField(combo, combo).onRefresh(fill);
	}

	/** A color as {@code #RRGGBB} text, with a button that picks one. */
	private static ValueField color(Composite parent, Binding binding, Runnable changed, Commit commit) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Text text = new Text(composite, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
		boolean rgb = binding.getValue() instanceof RGB || binding.getEditing().getType().getInstanceClass() == RGB.class;
		TextAccess bound = rgb ? new TextAccess() {
			@Override
			public String get() {
				return nonNull(ValueCellEditors.toHex((RGB) binding.getValue()));
			}

			@Override
			public void set(String hex) {
				binding.setValue(ValueCellEditors.fromHex(hex));
			}
		} : access(binding);
		text.setText(bound.get());
		ValueField field = textual(new ValueField(text, composite), text, access(text), bound, changed, commit);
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
				// A picked color is a choice made: hand it over at once.
				text.notifyListeners(SWT.DefaultSelection, new Event());
			}
		});
		return field;
	}

	private static TextAccess access(Text text) {
		return new TextAccess() {
			@Override
			public String get() {
				return text.getText();
			}

			@Override
			public void set(String value) {
				text.setText(value);
			}
		};
	}

	private static TextAccess access(Binding binding) {
		return new TextAccess() {
			@Override
			public String get() {
				return nonNull(binding.getText());
			}

			@Override
			public void set(String text) {
				binding.setText(text);
			}
		};
	}

	private static void show(Text text, String value) {
		String shown = nonNull(value);
		if (!shown.equals(text.getText())) {
			text.setText(shown);
		}
	}

	private static String nonNull(String text) {
		return text == null ? "" : text;
	}
}
