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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.ui.provider.ExtendedImageRegistry;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;

/**
 * Edits the values of a multi-valued feature: a list to arrange on the right,
 * and on the left either the values to choose from or a field to type a new
 * one in.
 * <ul>
 * <li>Choices are filtered by what is typed above them, matching any part of
 * their labels. A unique feature's chosen values are not offered again.</li>
 * <li>A typed value is checked against the feature's type as it is typed, and
 * the dialog says what is wrong with it.</li>
 * <li>Add stops at the feature's upper bound, and OK waits until there are as
 * many values as its lower bound.</li>
 * <li>Double-clicking a choice adds it; double-clicking a value removes it.
 * Removing a typed value puts it back in the field, to correct it.</li>
 * </ul>
 * The values are not changed until the caller applies {@link #getResult()}:
 * the property sheet and table cells set them as one undoable command.
 */
public class FeatureValuesDialog extends TitleAreaDialog {

	private final ILabelProvider labels;
	private final EObject object;
	private final EStructuralFeature feature;
	private final String displayName;
	private final List<Object> values;
	private final List<?> choices;
	private List<Object> result;

	private TableViewer valuesViewer;
	private TableViewer choicesViewer;
	private Text filterText;
	private Text valueText;
	private Button addButton;
	private Button removeButton;
	private Button upButton;
	private Button downButton;

	/**
	 * @param labels        labels and icons for the object and the values
	 * @param currentValues the values to start from
	 * @param choices       the values to choose from, or {@code null} to type
	 *                      values of the feature's data type in
	 */
	public FeatureValuesDialog(Shell parent, ILabelProvider labels, EObject object, EStructuralFeature feature,
			String displayName, Collection<?> currentValues, List<?> choices) {
		super(parent);
		setShellStyle(getShellStyle() | SWT.RESIZE | SWT.MAX);
		this.labels = Objects.requireNonNull(labels);
		this.object = object;
		this.feature = Objects.requireNonNull(feature);
		this.displayName = displayName;
		this.values = new ArrayList<>(currentValues);
		this.choices = choices == null ? null : choices.stream().filter(Objects::nonNull).toList();
		if (choices == null && !(feature.getEType() instanceof EDataType)) {
			throw new IllegalArgumentException(feature.getName() + " needs values to choose from");
		}
	}

	/**
	 * A dialog for an object's property, with the property's labels, display
	 * name, current values and choices.
	 */
	public static FeatureValuesDialog forProperty(Shell parent, EObject object, IItemPropertyDescriptor descriptor) {
		EStructuralFeature feature = (EStructuralFeature) descriptor.getFeature(object);
		Collection<?> current = feature.isMany() && object.eGet(feature) instanceof Collection<?> list ? list
				: List.of();
		Collection<?> offered = descriptor.getChoiceOfValues(object);
		List<?> choices = offered == null && feature.getEType() instanceof EDataType ? null
				: new ArrayList<>(offered == null ? List.of() : offered);
		return new FeatureValuesDialog(parent, labelProvider(descriptor.getLabelProvider(object)), object, feature,
				descriptor.getDisplayName(object), current, choices);
	}

	/** An SWT label provider over an item label provider. */
	public static ILabelProvider labelProvider(IItemLabelProvider itemLabels) {
		return new LabelProvider() {
			@Override
			public String getText(Object element) {
				return itemLabels.getText(element);
			}

			@Override
			public Image getImage(Object element) {
				Object image = itemLabels.getImage(element);
				return image == null ? null : ExtendedImageRegistry.getInstance().getImage(image);
			}
		};
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(displayName + (object == null ? "" : " of " + labels.getText(object)));
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(displayName);
		Composite contents = new Composite(area, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(contents);
		GridLayoutFactory.swtDefaults().numColumns(3).applyTo(contents);

		Composite left = column(contents, choices == null ? "&Value:" : "&Choices:");
		if (choices != null) {
			filterText = new Text(left, SWT.BORDER | SWT.SEARCH | SWT.ICON_SEARCH | SWT.ICON_CANCEL);
			filterText.setMessage("Type to filter");
			GridDataFactory.fillDefaults().grab(true, false).applyTo(filterText);
			choicesViewer = list(left);
			choicesViewer.addFilter(new ViewerFilter() {
				@Override
				public boolean select(Viewer viewer, Object parentElement, Object element) {
					String pattern = filterText.getText().strip().toLowerCase(Locale.ROOT);
					return (!feature.isUnique() || !values.contains(element)) && (pattern.isEmpty()
							|| labels.getText(element).toLowerCase(Locale.ROOT).contains(pattern));
				}
			});
			choicesViewer.setInput(choices);
			filterText.addModifyListener(e -> choicesViewer.refresh());
			choicesViewer.addSelectionChangedListener(e -> update());
			choicesViewer.addDoubleClickListener(e -> {
				if (addButton.isEnabled()) {
					add();
				}
			});
		} else {
			valueText = new Text(left, SWT.BORDER);
			GridDataFactory.fillDefaults().grab(true, false).applyTo(valueText);
			valueText.addModifyListener(e -> update());
			valueText.addListener(SWT.DefaultSelection, e -> {
				if (addButton.isEnabled()) {
					add();
				}
			});
		}

		Composite buttons = new Composite(contents, SWT.NONE);
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.CENTER).applyTo(buttons);
		GridLayoutFactory.fillDefaults().applyTo(buttons);
		addButton = button(buttons, "&Add >", this::add);
		removeButton = button(buttons, "< &Remove", this::remove);
		upButton = button(buttons, "&Up", () -> move(-1));
		downButton = button(buttons, "&Down", () -> move(1));

		Composite right = column(contents, displayName + ":");
		valuesViewer = list(right);
		valuesViewer.setInput(values);
		valuesViewer.addSelectionChangedListener(e -> update());
		valuesViewer.addDoubleClickListener(e -> remove());
		if (!values.isEmpty()) {
			valuesViewer.setSelection(new StructuredSelection(values.get(0)));
		}
		return area;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		super.createButtonsForButtonBar(parent);
		update();
	}

	private static Composite column(Composite parent, String title) {
		Composite column = new Composite(parent, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).hint(220, 260).applyTo(column);
		GridLayoutFactory.fillDefaults().applyTo(column);
		new Label(column, SWT.NONE).setText(title);
		return column;
	}

	private TableViewer list(Composite parent) {
		TableViewer viewer = new TableViewer(parent, SWT.MULTI | SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setLabelProvider(labels);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(viewer.getControl());
		return viewer;
	}

	private static Button button(Composite parent, String text, Runnable action) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(text);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(button);
		button.addListener(SWT.Selection, e -> action.run());
		return button;
	}

	// Actions

	/** Adds the selected choices, or the typed value, after the selected values or at the end. */
	public void add() {
		List<Object> adding = new ArrayList<>();
		if (choicesViewer != null) {
			for (Object choice : choicesViewer.getStructuredSelection()) {
				if (!feature.isUnique() || !values.contains(choice) && !adding.contains(choice)) {
					adding.add(choice);
				}
			}
		} else {
			Object value = parse();
			if (value == null || feature.isUnique() && values.contains(value)) {
				return;
			}
			adding.add(value);
			valueText.setText("");
		}
		int room = room();
		if (room >= 0 && adding.size() > room) {
			adding = new ArrayList<>(adding.subList(0, room));
		}
		if (adding.isEmpty()) {
			return;
		}
		int index = insertionIndex();
		values.addAll(index, adding);
		valuesViewer.refresh();
		valuesViewer.setSelection(new StructuredSelection(adding));
		if (choicesViewer != null) {
			choicesViewer.refresh();
		}
		update();
	}

	/** Removes the selected values. */
	public void remove() {
		List<?> removing = valuesViewer.getStructuredSelection().toList();
		if (removing.isEmpty()) {
			return;
		}
		int first = values.indexOf(removing.get(0));
		values.removeAll(removing);
		valuesViewer.refresh();
		if (!values.isEmpty()) {
			valuesViewer.setSelection(new StructuredSelection(values.get(Math.min(first, values.size() - 1))));
		}
		if (choicesViewer != null) {
			choicesViewer.refresh();
			choicesViewer.setSelection(new StructuredSelection(removing));
		} else {
			valueText.setText(EcoreUtil.convertToString((EDataType) feature.getEType(), removing.get(0)));
		}
		update();
	}

	/** Moves the selected values up ({@code -1}) or down ({@code 1}) one place, keeping their order. */
	public void move(int direction) {
		List<?> moving = valuesViewer.getStructuredSelection().toList();
		if (moving.isEmpty()) {
			return;
		}
		List<Integer> indexes = moving.stream().map(values::indexOf).sorted().toList();
		if (direction < 0 && indexes.get(0) == 0 || direction > 0 && indexes.get(indexes.size() - 1) == values.size() - 1) {
			return;
		}
		List<Integer> order = new ArrayList<>(indexes);
		if (direction > 0) {
			Collections.reverse(order);
		}
		for (int index : order) {
			values.add(index + direction, values.remove(index));
		}
		valuesViewer.refresh();
		valuesViewer.setSelection(new StructuredSelection(moving));
		update();
	}

	/** The typed value, or {@code null} with the problem shown if it is no value of the type. */
	private Object parse() {
		String text = valueText.getText();
		if (text.isEmpty()) {
			return null;
		}
		try {
			return EcoreUtil.createFromString((EDataType) feature.getEType(), text);
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** How many more values fit, or {@code -1} for no limit. */
	private int room() {
		int upper = feature.getUpperBound();
		return upper == ETypedElement.UNBOUNDED_MULTIPLICITY || upper == ETypedElement.UNSPECIFIED_MULTIPLICITY ? -1
				: Math.max(upper - values.size(), 0);
	}

	private int insertionIndex() {
		IStructuredSelection selection = valuesViewer.getStructuredSelection();
		int last = -1;
		for (Object selected : selection) {
			last = Math.max(last, values.indexOf(selected));
		}
		return last < 0 ? values.size() : last + 1;
	}

	/** Enables the buttons, and says what keeps the values from being added or accepted. */
	private void update() {
		if (addButton == null || addButton.isDisposed()) {
			return;
		}
		String error = null;
		boolean full = room() == 0;
		boolean canAdd;
		if (choicesViewer != null) {
			canAdd = !choicesViewer.getStructuredSelection().isEmpty();
		} else {
			String text = valueText.getText();
			Object value = parse();
			canAdd = value != null && !(feature.isUnique() && values.contains(value));
			if (!text.isEmpty() && value == null) {
				error = "'" + text + "' is not a valid " + typeName() + ".";
			} else if (value != null && !canAdd) {
				error = "'" + text + "' is already a value.";
			}
		}
		addButton.setEnabled(canAdd && !full);
		int selected = valuesViewer.getStructuredSelection().size();
		removeButton.setEnabled(selected > 0);
		upButton.setEnabled(selected > 0 && !valuesViewer.getStructuredSelection().toList().contains(values.get(0)));
		downButton.setEnabled(selected > 0
				&& !valuesViewer.getStructuredSelection().toList().contains(values.get(values.size() - 1)));
		int lower = object == null ? feature.getLowerBound()
				: Behavior.storedIn(object, feature).stream().mapToInt(EStructuralFeature::getLowerBound).max()
						.orElse(feature.getLowerBound());
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(values.size() >= lower);
		}
		if (error == null && values.size() < lower) {
			error = displayName + " needs at least " + lower + (lower == 1 ? " value." : " values.");
		}
		setErrorMessage(error);
		if (error == null) {
			setMessage(full ? displayName + " has as many values as it can hold (" + feature.getUpperBound() + ")."
					: choicesViewer != null ? "Choose values to add, and arrange them."
							: "Type a value to add, and arrange the values.");
		}
	}

	private String typeName() {
		Class<?> type = feature.getEType().getInstanceClass();
		return type != null ? type.getSimpleName() : feature.getEType().getName();
	}

	@Override
	protected void okPressed() {
		result = List.copyOf(values);
		super.okPressed();
	}

	/** The values as arranged, once OK is pressed; {@code null} if the dialog was cancelled. */
	public List<Object> getResult() {
		return result;
	}

	/** The values as they stand while the dialog is open. */
	public List<Object> getValues() {
		return List.copyOf(values);
	}

	/** Whether Add would add something now. */
	public boolean canAdd() {
		return addButton.isEnabled();
	}

	/** Whether OK can be pressed now. */
	public boolean canFinish() {
		Button ok = getButton(IDialogConstants.OK_ID);
		return ok != null && ok.isEnabled();
	}

	/** The list of values. */
	public TableViewer getValuesViewer() {
		return valuesViewer;
	}

	/** The list of choices, or {@code null} if values are typed in. */
	public TableViewer getChoicesViewer() {
		return choicesViewer;
	}

	/** The field filtering the choices, or {@code null} if values are typed in. */
	public Text getFilterText() {
		return filterText;
	}

	/** The field values are typed in, or {@code null} if they are chosen. */
	public Text getValueText() {
		return valueText;
	}
}
