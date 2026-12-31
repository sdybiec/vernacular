/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.fieldassist.ControlDecoration;
import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.window.Window;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.ColorDialog;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.DateTime;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Text;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.properties.FeatureValuesDialog;
import com.humanfactor.emf.vernacular.edit.ui.properties.ValueCellEditors;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.Facets;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;

/**
 * Shows a value editor as a form field, in wizards and dialogs: a text box,
 * several lines, text with suggestions, a check box, a drop-down (or, for many
 * choices, {@link ChoiceText text that finds one}), or a color with a button
 * that picks one. Each field shows its own problem beside it.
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

		/**
		 * For a many-valued feature's field: the object whose values it shows,
		 * so its Edit button can open the values dialog; {@code null} by
		 * default, and then the field only shows the values.
		 */
		default EObject getOwner() {
			return null;
		}

		/** For a many-valued feature's field: the feature; {@code null} by default. */
		default EStructuralFeature getFeature() {
			return null;
		}

		/**
		 * For a feature map's field: the lists that it keeps in one order, each
		 * with the values to choose from; empty by default.
		 */
		default Map<EStructuralFeature, List<Object>> getListChoices() {
			return Map.of();
		}

		/**
		 * The field's label, which screen readers say and which is the title of a
		 * many-valued feature's values dialog; {@code null} by default, for the
		 * feature's own name.
		 */
		default String getLabel() {
			return null;
		}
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
			ControlNames.describe(control, () -> problem != null ? problem : control.getToolTipText());
		}

		/** Names the field for screen readers, with the button beside it. */
		void setName(String label) {
			ControlNames.setAll(layout, label);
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
			if (layout != control && layout instanceof Composite composite) {
				// A button in a disabled composite can't be pressed, but doesn't look it.
				for (Control child : composite.getChildren()) {
					child.setEnabled(enabled);
				}
			}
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
		ValueField field = make(parent, binding, choiceText, changed, commit);
		EStructuralFeature feature = binding.getEditing().getFeature();
		field.setName(binding.getLabel() != null ? binding.getLabel() : feature == null ? null : DisplayNames.name(feature));
		return field;
	}

	private static ValueField make(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed, Commit commit) {
		EditedValue editing = binding.getEditing();
		return switch (editing.getWidget()) {
		case CHECK_BOX -> checkBox(parent, binding, changed);
		case DROP_DOWN -> dropDown(parent, binding, choiceText, changed);
		case SUGGEST -> suggest(parent, binding, editing.getSuggestions(), changed, commit);
		case MULTI_LINE -> text(parent, binding, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL, changed, commit);
		case COLOR -> color(parent, binding, changed, commit);
		case DATE -> date(parent, binding, changed, commit);
		case SPINNER -> spinner(parent, binding, changed, commit);
		case SLIDER -> slider(parent, binding, changed, commit);
		case FILE, FOLDER -> path(parent, binding, changed, commit);
		case CHECKLIST -> checklist(parent, binding, choiceText, changed);
		case PASSWORD -> text(parent, binding, SWT.BORDER | SWT.PASSWORD, changed, commit);
		case VALUES -> values(parent, binding, choiceText, changed);
		case CUSTOM -> editing.getEditor().getCustom() instanceof TextComposer composer
				? composed(parent, binding, composer, changed, commit)
				: text(parent, binding, SWT.BORDER, changed, commit);
		case TEXT -> text(parent, binding, SWT.BORDER, changed, commit);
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
		return textual(field, control, shown, bound, changed, commit, null);
	}

	/** @param assisted the value whose completions a text field shows, or {@code null} */
	private static ValueField textual(ValueField field, Control control, TextAccess shown, TextAccess bound,
			Runnable changed, Commit commit, EditedValue assisted) {
		String[] last = { shown.get() };
		boolean assists = assisted != null && assisted.hasAssist() && control instanceof Text;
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
			AssistedText assist = assists ? AssistedText.on((Text) control, assisted, hand).withHint() : null;
			Runnable unlessListed = assist == null ? hand : () -> {
				if (!assist.isOpen()) {
					hand.run();
				}
			};
			control.addListener(SWT.DefaultSelection, e -> unlessListed.run());
			control.addListener(SWT.FocusOut, e -> unlessListed.run());
		}
		if (assists && commit == Commit.EACH_CHANGE) {
			AssistedText.on((Text) control, assisted, () -> {
			}).withHint();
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
		return textual(new ValueField(text, text), text, access(text), access(binding), changed, commit,
				binding.getEditing());
	}

	/** Text with a button that opens a dialog to make it in. */
	private static ValueField composed(Composite parent, Binding binding, TextComposer composer, Runnable changed,
			Commit commit) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Text text = new Text(composite, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
		text.setText(nonNull(binding.getText()));
		ValueField field = textual(new ValueField(text, composite), text, access(text), access(binding), changed, commit,
				binding.getEditing());
		Button compose = new Button(composite, SWT.PUSH);
		compose.setText("...");
		compose.setToolTipText(Messages.ValueFields_editItInADialog);
		compose.addListener(SWT.Selection, e -> {
			String made = composer.compose(parent.getShell(), binding.getEditing(), text.getText());
			if (made != null && !text.isDisposed()) {
				text.setText(made);
				// What the dialog gives is a choice made: hand it over at once.
				text.notifyListeners(SWT.DefaultSelection, new Event());
			}
		});
		return field;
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

	/** A check box; for a value that can be unknown, it goes from unknown to yes, to no and back to unknown. */
	private static ValueField checkBox(Composite parent, Binding binding, Runnable changed) {
		Button button = new Button(parent, SWT.CHECK);
		boolean canBeUnknown = binding.getEditing().getFeature() != null && !binding.getEditing().alwaysHasValue();
		Runnable show = () -> {
			Object value = binding.getValue();
			// A grayed check mark is one that is neither on nor off.
			button.setGrayed(canBeUnknown && value == null);
			button.setSelection(canBeUnknown && value == null || Boolean.TRUE.equals(value));
		};
		show.run();
		button.addListener(SWT.Selection, e -> {
			if (canBeUnknown) {
				Object value = binding.getValue();
				binding.setValue(value == null ? Boolean.TRUE : Boolean.TRUE.equals(value) ? Boolean.FALSE : null);
				show.run();
			} else {
				binding.setValue(button.getSelection());
			}
			changed.run();
		});
		return new ValueField(button, button).onRefresh(show);
	}

	private static ValueField dropDown(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		if (ChoiceSearch.isLong(binding.getChoices())) {
			return searched(parent, binding, choiceText, changed);
		}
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

	/** Text that finds one of many choices, where a drop-down would be too long. */
	private static ValueField searched(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		Text text = new Text(parent, SWT.BORDER);
		ChoiceText choice = ChoiceText.on(text, binding::getChoices, choiceText, binding::getValue, value -> {
			binding.setValue(value);
			changed.run();
		}, () -> {
		});
		Runnable settle = () -> {
			if (!choice.isOpen()) {
				choice.settle();
			}
		};
		text.addListener(SWT.DefaultSelection, e -> settle.run());
		text.addListener(SWT.FocusOut, e -> settle.run());
		return new ValueField(text, text).onRefresh(choice::refresh);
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
		ValueField field = textual(new ValueField(text, composite), text, access(text), bound, changed, commit,
				binding.getEditing());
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

	/**
	 * Picks a day from a calendar, starting at the given one (or today, if it
	 * is {@code null}); returns {@code null} if the user cancels. Tests replace it.
	 */
	static BiFunction<Shell, LocalDate, LocalDate> dayPicker = ValueFields::calendar;

	/** A date as text in its display format, with a button that picks a day from a calendar. */
	private static ValueField date(Composite parent, Binding binding, Runnable changed, Commit commit) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Text text = new Text(composite, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
		text.setText(nonNull(binding.getText()));
		ValueField field = textual(new ValueField(text, composite), text, access(text), access(binding), changed,
				commit);
		Button pick = new Button(composite, SWT.PUSH);
		pick.setText("...");
		pick.setToolTipText(Messages.ValueFields_pickADay);
		pick.addListener(SWT.Selection, e -> {
			EditedValue editing = binding.getEditing();
			Object current;
			try {
				current = editing.parse(text.getText(), Messages.ValueFields_date);
			} catch (IllegalArgumentException invalid) {
				current = binding.getValue();
			}
			LocalDate day = dayPicker.apply(parent.getShell(), EditedValue.toDay(current));
			if (day != null) {
				text.setText(nonNull(editing.toText(editing.withDay(current, day))));
				// A picked day is a choice made: hand it over at once.
				text.notifyListeners(SWT.DefaultSelection, new Event());
			}
		});
		return field;
	}

	/**
	 * Opens the calendar a date field's button opens, starting at the given day
	 * (or today, if it is {@code null}).
	 *
	 * @return the day picked, or {@code null} if the user cancelled
	 */
	public static LocalDate pickDay(Shell shell, LocalDate start) {
		return dayPicker.apply(shell, start);
	}

	private static LocalDate calendar(Shell shell, LocalDate start) {
		Shell dialog = new Shell(shell, SWT.DIALOG_TRIM | SWT.APPLICATION_MODAL);
		dialog.setText(Messages.ValueFields_pickADay2);
		GridLayoutFactory.swtDefaults().applyTo(dialog);
		DateTime calendar = new DateTime(dialog, SWT.CALENDAR);
		ControlNames.set(calendar, Messages.ValueFields_day);
		LocalDate shown = start != null ? start : LocalDate.now();
		calendar.setDate(shown.getYear(), shown.getMonthValue() - 1, shown.getDayOfMonth());
		Composite buttons = new Composite(dialog, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).equalWidth(true).applyTo(buttons);
		GridDataFactory.fillDefaults().align(SWT.END, SWT.CENTER).applyTo(buttons);
		LocalDate[] picked = { null };
		Button ok = new Button(buttons, SWT.PUSH);
		ok.setText(Messages.ValueFields_oK);
		Button cancel = new Button(buttons, SWT.PUSH);
		cancel.setText(Messages.ValueFields_cancel);
		Runnable accept = () -> {
			picked[0] = LocalDate.of(calendar.getYear(), calendar.getMonth() + 1, calendar.getDay());
			dialog.close();
		};
		ok.addListener(SWT.Selection, e -> accept.run());
		calendar.addListener(SWT.DefaultSelection, e -> accept.run());
		cancel.addListener(SWT.Selection, e -> dialog.close());
		dialog.setDefaultButton(ok);
		dialog.pack();
		dialog.open();
		Display display = dialog.getDisplay();
		while (!dialog.isDisposed()) {
			if (!display.readAndDispatch()) {
				display.sleep();
			}
		}
		return picked[0];
	}

	/**
	 * Picks a file or folder, starting at the given path (or {@code null});
	 * returns {@code null} if the user cancels. Tests replace it.
	 */
	static PathPicker pathPicker = ValueFields::pickPath;

	/** Picks a file or folder. */
	@FunctionalInterface
	interface PathPicker {
		String pick(Shell shell, boolean folder, List<String> patterns, String start);
	}

	/** A path to a file or folder as text, with a Browse button. */
	private static ValueField path(Composite parent, Binding binding, Runnable changed, Commit commit) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Text text = new Text(composite, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
		text.setText(nonNull(binding.getText()));
		ValueField field = textual(new ValueField(text, composite), text, access(text), access(binding), changed,
				commit);
		Button browse = new Button(composite, SWT.PUSH);
		browse.setText(Messages.ValueFields_browse);
		browse.addListener(SWT.Selection, e -> {
			EditedValue editing = binding.getEditing();
			boolean folder = editing.getWidget() == ValueEditor.Widget.FOLDER;
			String picked = pathPicker.pick(parent.getShell(), folder, editing.getEditor().getPatterns(),
					EditedValue.toPath(binding.getValue()));
			if (picked != null) {
				text.setText(nonNull(editing.toText(editing.fromPath(picked))));
				// A picked path is a choice made: hand it over at once.
				text.notifyListeners(SWT.DefaultSelection, new Event());
			}
		});
		return field;
	}

	/**
	 * Opens the platform's file or folder dialog.
	 *
	 * @param patterns the file name patterns to offer, such as {@code "*.csv"}
	 * @param start    the path to start at, or {@code null}
	 * @return the path picked, or {@code null} if the user cancelled
	 */
	public static String pickPath(Shell shell, boolean folder, List<String> patterns, String start) {
		if (folder) {
			DirectoryDialog dialog = new DirectoryDialog(shell);
			if (start != null) {
				dialog.setFilterPath(start);
			}
			return dialog.open();
		}
		FileDialog dialog = new FileDialog(shell, SWT.OPEN);
		if (!patterns.isEmpty()) {
			List<String> offered = new ArrayList<>(patterns);
			offered.add("*");
			dialog.setFilterExtensions(offered.toArray(String[]::new));
		}
		if (start != null) {
			java.io.File file = new java.io.File(start);
			dialog.setFilterPath(file.getParent());
			dialog.setFileName(file.getName());
		}
		return dialog.open();
	}

	/** A check box for each choice of a many-valued feature, in the order of the choices. */
	private static ValueField checklist(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(composite);
		List<Object> choices = new ArrayList<>();
		List<Button> boxes = new ArrayList<>();
		Runnable fill = () -> {
			List<Object> current = new ArrayList<>(binding.getChoices());
			current.remove(null);
			Collection<?> chosen = binding.getValue() instanceof Collection<?> values ? values : List.of();
			if (!current.equals(choices)) {
				boxes.forEach(Button::dispose);
				boxes.clear();
				choices.clear();
				choices.addAll(current);
				for (Object choice : current) {
					Button box = new Button(composite, SWT.CHECK);
					box.setText(nonNull(choiceText.apply(choice)));
					box.addListener(SWT.Selection, e -> {
						List<Object> values = new ArrayList<>();
						for (int i = 0; i < boxes.size(); i++) {
							if (boxes.get(i).getSelection()) {
								values.add(choices.get(i));
							}
						}
						binding.setValue(values);
						changed.run();
					});
					boxes.add(box);
				}
				composite.layout();
			}
			for (int i = 0; i < boxes.size(); i++) {
				boxes.get(i).setSelection(chosen.contains(choices.get(i)));
			}
		};
		fill.run();
		return new ValueField(composite, composite).onRefresh(fill);
	}

	/** The int range a spinner or scale can show of a whole-number range. */
	private static int[] intRange(EditedValue editing) {
		Facets.Range range = editing.getRange();
		int min = (int) Math.max(Integer.MIN_VALUE, range.min());
		int max = (int) Math.min(Integer.MAX_VALUE, range.max());
		return new int[] { min, max };
	}

	private static int whole(Object value, int min) {
		return value instanceof Number number ? (int) number.longValue() : Math.max(0, min);
	}

	/**
	 * Wires a control that shows a whole number: hands it to the binding as it
	 * changes, or on Enter and on leaving it; refreshes it from the binding
	 * unless the user is changing it.
	 */
	private static ValueField whole(ValueField field, Control control, IntSupplier shown, IntConsumer show,
			int changeEvent, Binding binding, Runnable changed, Commit commit) {
		int[] last = { shown.getAsInt() };
		Runnable hand = () -> {
			int number = shown.getAsInt();
			if (number != last[0]) {
				last[0] = number;
				binding.setValue(binding.getEditing().fromWhole(number));
				changed.run();
			}
		};
		if (commit == Commit.EACH_CHANGE) {
			control.addListener(changeEvent, e -> hand.run());
		} else {
			control.addListener(SWT.DefaultSelection, e -> hand.run());
			control.addListener(SWT.FocusOut, e -> hand.run());
			control.addListener(SWT.MouseUp, e -> hand.run());
			control.addListener(SWT.KeyUp, e -> {
				if (e.keyCode == SWT.CR || e.keyCode == SWT.KEYPAD_CR) {
					hand.run();
				}
			});
		}
		return field.onRefresh(() -> {
			boolean changing = commit == Commit.ON_LEAVE && control.isFocusControl() && shown.getAsInt() != last[0];
			if (!changing) {
				int number = whole(binding.getValue(), last[0]);
				last[0] = number;
				if (number != shown.getAsInt()) {
					show.accept(number);
				}
			}
		});
	}

	/** A whole number that always has a value, in a spinner within its range. */
	private static ValueField spinner(Composite parent, Binding binding, Runnable changed, Commit commit) {
		Spinner spinner = new Spinner(parent, SWT.BORDER);
		int[] range = intRange(binding.getEditing());
		spinner.setValues(Math.min(range[1], Math.max(range[0], whole(binding.getValue(), range[0]))), range[0],
				range[1], 0, 1, 10);
		return whole(new ValueField(spinner, spinner), spinner, spinner::getSelection, spinner::setSelection,
				SWT.Modify, binding, changed, commit);
	}

	/** A whole number with both bounds, on a scale with the number shown beside it. */
	private static ValueField slider(Composite parent, Binding binding, Runnable changed, Commit commit) {
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Scale scale = new Scale(composite, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(scale);
		Label shown = new Label(composite, SWT.NONE);
		int[] range = intRange(binding.getEditing());
		// A scale counts from 0, so it holds the distance from the minimum.
		int min = range[0];
		scale.setMinimum(0);
		scale.setMaximum((int) Math.min(Integer.MAX_VALUE, (long) range[1] - min));
		scale.setPageIncrement(Math.max(1, scale.getMaximum() / 10));
		IntSupplier value = () -> min + scale.getSelection();
		IntConsumer show = number -> {
			scale.setSelection(number - min);
			shown.setText(Integer.toString(number));
			composite.layout();
		};
		show.accept(Math.min(range[1], Math.max(min, whole(binding.getValue(), min))));
		scale.addListener(SWT.Selection, e -> {
			shown.setText(Integer.toString(value.getAsInt()));
			composite.layout();
		});
		GC gc = new GC(shown);
		int width = Math.max(gc.textExtent(Integer.toString(range[0])).x, gc.textExtent(Integer.toString(range[1])).x);
		gc.dispose();
		GridDataFactory.fillDefaults().hint(width, SWT.DEFAULT).applyTo(shown);
		return whole(new ValueField(scale, composite), scale, value, show, SWT.Selection, binding, changed, commit);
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

	/**
	 * A many-valued feature's values as read-only text, with Edit... beside
	 * them, which opens the {@link FeatureValuesDialog values dialog} and sets
	 * the values it gives as one change. Without an owner and feature from the
	 * binding, only the text.
	 */
	private static ValueField values(Composite parent, Binding binding, Function<Object, String> choiceText,
			Runnable changed) {
		EStructuralFeature feature = binding.getFeature();
		EObject owner = binding.getOwner();
		if (feature == null || owner == null || !feature.isMany()) {
			Text text = new Text(parent, SWT.BORDER | SWT.READ_ONLY);
			text.setText(nonNull(binding.getText()));
			return new ValueField(text, text).onRefresh(() -> show(text, binding.getText()));
		}
		Composite composite = new Composite(parent, SWT.NONE);
		GridLayoutFactory.fillDefaults().numColumns(2).applyTo(composite);
		Text text = new Text(composite, SWT.BORDER | SWT.READ_ONLY);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(text);
		text.setText(nonNull(binding.getText()));
		Button edit = new Button(composite, SWT.PUSH);
		edit.setText(Messages.ValueFields_edit2);
		String label = binding.getLabel() != null ? binding.getLabel() : feature.getName();
		edit.setToolTipText(NLS.bind(Messages.ValueFields_edit, label));
		edit.addListener(SWT.Selection, e -> {
			boolean choose = feature.getEType() instanceof EEnum
					|| feature instanceof EReference reference && !reference.isContainment();
			Collection<?> current = binding.getValue() instanceof Collection<?> values ? values : List.of();
			LabelProvider labels = new LabelProvider() {
				@Override
				public String getText(Object element) {
					return nonNull(choiceText.apply(element));
				}
			};
			FeatureValuesDialog dialog = FeatureMaps.isFeatureMap(feature)
					? FeatureValuesDialog.forLists(parent.getShell(), labels, owner, feature, label, current,
							binding.getListChoices())
					: new FeatureValuesDialog(parent.getShell(), labels, owner, feature, label, current,
							choose ? binding.getChoices() : null);
			if (dialog.open() == Window.OK) {
				binding.setValue(dialog.getValues());
				show(text, binding.getText());
				changed.run();
			}
		});
		return new ValueField(text, composite).onRefresh(() -> show(text, binding.getText()));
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
