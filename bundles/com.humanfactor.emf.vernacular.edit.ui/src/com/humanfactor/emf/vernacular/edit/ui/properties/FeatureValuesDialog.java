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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;

import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.util.FeatureMap;
import org.eclipse.emf.ecore.util.FeatureMapUtil;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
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
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.FeatureMaps;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.ModelImages;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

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
 * For a feature map, the values are those of all its lists in their one order,
 * and the choices those of every list. A value that fits several lists is
 * added to the one that the user picks, and shown with its list's name.
 * <p>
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
	/** For a feature map, whose values are entries: what each of its lists can hold; {@code null} for a feature. */
	private final Map<EStructuralFeature, Set<Object>> lists;
	private BiFunction<Object, List<EStructuralFeature>, EStructuralFeature> listChooser = this::askForList;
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
		this(parent, labels, object, feature, displayName, currentValues, choices, null);
	}

	private FeatureValuesDialog(Shell parent, ILabelProvider labels, EObject object, EStructuralFeature feature,
			String displayName, Collection<?> currentValues, List<?> choices,
			Map<EStructuralFeature, Set<Object>> lists) {
		super(parent);
		this.lists = lists;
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
	 * A dialog for a feature map: the lists that it keeps, in one order.
	 *
	 * @param entries what the map holds, as {@link FeatureMap.Entry entries};
	 *                the {@linkplain #getResult() result} is entries too
	 * @param choices the values to choose from for each of its lists
	 */
	public static FeatureValuesDialog forLists(Shell parent, ILabelProvider labels, EObject object,
			EStructuralFeature map, String displayName, Collection<?> entries,
			Map<EStructuralFeature, List<Object>> choices) {
		Map<EStructuralFeature, Set<Object>> lists = new LinkedHashMap<>();
		choices.forEach((list, offered) -> lists.put(list, new HashSet<>(offered)));
		return new FeatureValuesDialog(parent, new LabelProvider() {
			@Override
			public String getText(Object element) {
				String text = labels.getText(FeatureMaps.valueOf(element));
				return element instanceof FeatureMap.Entry entry
						&& choices.keySet().stream().filter(list -> list.getEType().isInstance(entry.getValue())).count() > 1
								? text + " (" + DisplayNames.name(entry.getEStructuralFeature()) + ")"
								: text;
			}

			@Override
			public Image getImage(Object element) {
				return labels.getImage(FeatureMaps.valueOf(element));
			}
		}, object, map, displayName, entries,
				choices.values().stream().flatMap(List::stream).filter(Objects::nonNull).distinct().toList(),
				lists);
	}

	/**
	 * How a list is picked for a value that fits several: given the value and
	 * the lists, returns one, or {@code null} to add nothing. By default the
	 * user is asked.
	 */
	public void setListChooser(BiFunction<Object, List<EStructuralFeature>, EStructuralFeature> listChooser) {
		this.listChooser = Objects.requireNonNull(listChooser);
	}

	private EStructuralFeature askForList(Object value, List<EStructuralFeature> fitting) {
		List<String> buttons = new ArrayList<>(fitting.stream().map(DisplayNames::name).toList());
		buttons.add(IDialogConstants.CANCEL_LABEL);
		int picked = new MessageDialog(getShell(), displayName, null,
				NLS.bind(Messages.FeatureValuesDialog_whichList, labels.getText(value)), MessageDialog.QUESTION, 0,
				buttons.toArray(String[]::new)).open();
		return picked >= 0 && picked < fitting.size() ? fitting.get(picked) : null;
	}

	/** The lists of a feature map that can take a value beside those held. */
	private List<EStructuralFeature> listsFor(Object value, List<Object> held) {
		return lists.entrySet().stream().filter(each -> each.getValue().contains(value)).map(Map.Entry::getKey)
				.filter(list -> !(list.isUnique() && held.contains(FeatureMapUtil.createEntry(list, value))))
				.filter(list -> list.getUpperBound() < 0 || countOf(list, held) < list.getUpperBound()).toList();
	}

	private static long countOf(EStructuralFeature list, List<Object> held) {
		return held.stream().filter(each -> ((FeatureMap.Entry) each).getEStructuralFeature() == list).count();
	}

	/** Whether a choice can be added to what there is. */
	private boolean isOffered(Object choice) {
		return lists != null ? !listsFor(choice, values).isEmpty() : !feature.isUnique() || !values.contains(choice);
	}

	/** The entries that add chosen values to the feature map; empty if the user picks no list for one. */
	private List<Object> entriesFor(List<?> chosen) {
		List<Object> held = new ArrayList<>(values);
		List<Object> adding = new ArrayList<>();
		// Several values that fit the same lists go in the same one: the user is asked once.
		Map<List<EStructuralFeature>, EStructuralFeature> answers = new HashMap<>();
		for (Object value : chosen) {
			List<EStructuralFeature> fitting = listsFor(value, held);
			if (fitting.isEmpty()) {
				continue;
			}
			EStructuralFeature list = fitting.size() == 1 ? fitting.get(0) : answers.get(fitting);
			if (list == null) {
				list = listChooser.apply(value, fitting);
				if (list == null) {
					return List.of();
				}
				answers.put(fitting, list);
			}
			Object entry = FeatureMapUtil.createEntry(list, value);
			held.add(entry);
			adding.add(entry);
		}
		return adding;
	}

	/** What the values are too few of, or {@code null} if there are enough. */
	private String shortage() {
		int lower = object == null ? feature.getLowerBound()
				: Behavior.storedIn(object, feature).stream().mapToInt(EStructuralFeature::getLowerBound).max()
						.orElse(feature.getLowerBound());
		if (values.size() < lower) {
			return needs(displayName, lower);
		}
		for (EStructuralFeature list : lists == null ? List.<EStructuralFeature>of() : lists.keySet()) {
			if (countOf(list, values) < list.getLowerBound()) {
				return needs(DisplayNames.name(list), list.getLowerBound());
			}
		}
		return null;
	}

	private static String needs(String name, int lower) {
		return lower == 1 ? NLS.bind(Messages.FeatureValuesDialog_needsOne, name)
				: NLS.bind(Messages.FeatureValuesDialog_needsSeveral, name, lower);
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
				return ModelImages.image(image);
			}
		};
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(object == null ? displayName : NLS.bind(Messages.FeatureValuesDialog_title, displayName,
				labels.getText(object)));
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(displayName);
		Composite contents = new Composite(area, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(contents);
		GridLayoutFactory.swtDefaults().numColumns(3).applyTo(contents);

		Composite left = column(contents, choices == null ? Messages.FeatureValuesDialog_value
				: Messages.FeatureValuesDialog_choices);
		if (choices != null) {
			filterText = new Text(left, SWT.BORDER | SWT.SEARCH | SWT.ICON_SEARCH | SWT.ICON_CANCEL);
			filterText.setMessage(Messages.FeatureValuesDialog_typeToFilter);
			ControlNames.set(filterText, Messages.FeatureValuesDialog_filterChoices);
			GridDataFactory.fillDefaults().grab(true, false).applyTo(filterText);
			choicesViewer = list(left, Messages.FeatureValuesDialog_choices2);
			choicesViewer.addFilter(new ViewerFilter() {
				@Override
				public boolean select(Viewer viewer, Object parentElement, Object element) {
					String pattern = filterText.getText().strip().toLowerCase(Locale.ROOT);
					return isOffered(element) && (pattern.isEmpty()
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
		addButton = button(buttons, Messages.FeatureValuesDialog_add, this::add);
		removeButton = button(buttons, Messages.FeatureValuesDialog_remove, this::remove);
		upButton = button(buttons, Messages.FeatureValuesDialog_up, () -> move(-1));
		downButton = button(buttons, Messages.FeatureValuesDialog_down, () -> move(1));

		Composite right = column(contents, displayName + ":");
		valuesViewer = list(right, displayName);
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

	private TableViewer list(Composite parent, String name) {
		TableViewer viewer = new TableViewer(parent, SWT.MULTI | SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setLabelProvider(labels);
		ControlNames.set(viewer.getControl(), name);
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
			if (lists != null) {
				adding.addAll(entriesFor(choicesViewer.getStructuredSelection().toList()));
			}
			for (Object choice : lists != null ? List.of() : choicesViewer.getStructuredSelection().toList()) {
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
			choicesViewer.setSelection(new StructuredSelection(removing.stream().map(FeatureMaps::valueOf).toList()));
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
				error = NLS.bind(Messages.FeatureValuesDialog_notValid, text, typeName());
			} else if (value != null && !canAdd) {
				error = NLS.bind(Messages.FeatureValuesDialog_already, text);
			}
		}
		addButton.setEnabled(canAdd && !full);
		int selected = valuesViewer.getStructuredSelection().size();
		removeButton.setEnabled(selected > 0);
		upButton.setEnabled(selected > 0 && !valuesViewer.getStructuredSelection().toList().contains(values.get(0)));
		downButton.setEnabled(selected > 0
				&& !valuesViewer.getStructuredSelection().toList().contains(values.get(values.size() - 1)));
		String shortage = shortage();
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(shortage == null);
		}
		if (error == null) {
			error = shortage;
		}
		setErrorMessage(error);
		if (error == null) {
			setMessage(full ? NLS.bind(Messages.FeatureValuesDialog_full, displayName, feature.getUpperBound())
					: choicesViewer != null ? Messages.FeatureValuesDialog_chooseValuesToAddAndArrange
							: Messages.FeatureValuesDialog_typeAValueToAddAnd);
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
