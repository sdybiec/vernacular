/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.table;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.jface.viewers.TextCellEditor;
import com.humanfactor.emf.vernacular.edit.behavior.AssignCommand;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.expression.path.KnownValues;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Composite;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation.Grouping;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.ui.ModelImages;
import com.humanfactor.emf.vernacular.edit.ui.ModelItemLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.properties.ModelPropertySourceProvider.ModelPropertyDescriptor;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable.SortKey;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * What {@link ModelTable}, {@link ModelGrid} and {@link ModelTreeTable} share:
 * cells' text, icons, order and editing.
 */
final class Cells {

	private final EditingDomain domain;
	private final AdapterFactory adapterFactory;
	private final AdapterFactoryLabelProvider labels;
	private final Supplier<ValueEditors> editors;
	private final Collator collator = Collator.getInstance();

	Cells(EditingDomain domain, AdapterFactory adapterFactory, Supplier<ValueEditors> editors) {
		this.domain = domain;
		this.adapterFactory = adapterFactory;
		this.labels = new ModelItemLabelProvider(adapterFactory);
		this.editors = editors;
	}

	private ModelLabelProvider rowLabels;

	void dispose() {
		labels.dispose();
		if (rowLabels != null) {
			rowLabels.dispose();
		}
	}

	/**
	 * Gives the label column styled labels and every row tooltips, in the
	 * viewer's fonts and colors.
	 */
	void showIn(ColumnViewer viewer) {
		rowLabels = new ModelLabelProvider(adapterFactory, viewer);
		ColumnViewerToolTipSupport.enableFor(viewer);
	}

	/**
	 * The label column's styled text: the object's styled label, unless the
	 * table shows other text for it.
	 */
	StyledString getStyledText(Column column, Object row, String text) {
		if (column.isLabel() && rowLabels != null && row instanceof EObject) {
			StyledString styled = rowLabels.getStyledStringProvider().getStyledText(row);
			if (styled != null && styled.getString().equals(text)) {
				return styled;
			}
		}
		return new StyledString(text == null ? "" : text);
	}

	/**
	 * A cell's tooltip: the column's own, or over the label column the row's
	 * tooltip.
	 */
	String getToolTipText(Column column, Object row) {
		if (!(row instanceof EObject object)) {
			return null;
		}
		if (column.toolTip() != null) {
			return column.toolTip().apply(object);
		}
		return column.isLabel() && rowLabels != null ? rowLabels.getToolTipText(row) : null;
	}

	/** The object and feature a cell shows and edits. */
	record Target(EObject object, EStructuralFeature feature) {
	}

	/**
	 * The object and feature a feature or path column shows for a row: the
	 * row's own feature, or the last feature of a path from the object the rest
	 * of the path reaches. {@code null} for the label and computed columns, and
	 * where a path reaches no single object.
	 */
	static Target target(Column column, Object row) {
		if (column.isPath()) {
			ModelPath path = column.path();
			if (!(row instanceof EObject object) || !path.isSingleBeforeLast()) {
				return null;
			}
			List<ModelPath.Step> steps = path.steps();
			EObject owner = object;
			if (steps.size() > 1) {
				List<Object> reached = new ModelPath(steps.subList(0, steps.size() - 1)).reach(object);
				if (reached.size() != 1 || !(reached.get(0) instanceof EObject one)) {
					return null;
				}
				owner = one;
			}
			EStructuralFeature feature = column.feature();
			return owner.eClass().getEAllStructuralFeatures().contains(feature) ? new Target(owner, feature) : null;
		}
		EStructuralFeature feature = featureFor(column, row);
		return feature == null ? null : new Target((EObject) row, feature);
	}

	/**
	 * A cell's value: a computed column's value, the target feature's value,
	 * or every value a path reaches past a many-valued step.
	 */
	static Object value(Column column, Object row) {
		if (!(row instanceof EObject object) || column.isLabel()) {
			return null;
		}
		if (column.isComputed()) {
			return column.computed().value().apply(object);
		}
		Target target = target(column, row);
		if (target != null) {
			return KnownValues.get(target.object(), target.feature());
		}
		return column.isPath() && !column.path().isSingleBeforeLast() ? column.path().reach(object) : null;
	}

	/**
	 * The feature a column shows for a row: the column's own if the row has it,
	 * or else the row's feature of the same name, so that one column can show
	 * the {@code name} of objects of unrelated classes. {@code null} for the
	 * label column, objects that are not {@link EObject}s, and rows with no such
	 * feature.
	 */
	static EStructuralFeature featureFor(Column column, Object row) {
		if (column.isLabel() || column.isComputed() || column.isPath() || !(row instanceof EObject object)) {
			return null;
		}
		EClass eClass = object.eClass();
		if (eClass.getEAllStructuralFeatures().contains(column.feature())) {
			return column.feature();
		}
		return eClass.getEStructuralFeature(column.id());
	}

	String getText(Column column, Object row) {
		if (column.isLabel()) {
			return labels.getText(row);
		}
		if (column.isComputed()) {
			Object value = value(column, row);
			if (column.computed().text() != null) {
				String text = column.computed().text().apply(value);
				return text == null ? "" : text;
			}
			return textOf(value);
		}
		Target target = target(column, row);
		if (target == null) {
			return column.isPath() ? textOf(value(column, row)) : "";
		}
		EObject object = target.object();
		EStructuralFeature feature = target.feature();
		Object value = KnownValues.get(object, feature);
		if (isYesOrNo(feature)) {
			return value == null ? UNKNOWN : textOf(value);
		}
		if (value == null) {
			return "";
		}
		// A dynamic model's enumeration values are EEnumLiterals, which are objects but shown by name.
		if (value instanceof EObject eObject && !(feature.getEType() instanceof EEnum)) {
			return labels.getText(eObject);
		}
		if (value instanceof Collection<?> values && feature instanceof EReference) {
			return String.join(", ", values.stream().map(labels::getText).toList());
		}
		if (feature.getEType() instanceof EEnum eEnum && !feature.isMany()) {
			String name = DisplayNames.explicitEnumerator(eEnum, value);
			if (name != null) {
				return name;
			}
		}
		String formatted = ModelPropertyDescriptor.formatted(editors.get(), object, feature, value);
		if (formatted != null) {
			return formatted;
		}
		IItemPropertyDescriptor descriptor = getDescriptor(object, feature);
		if (descriptor != null) {
			return descriptor.getLabelProvider(object).getText(value);
		}
		return value.toString();
	}

	/** What a table shows for a yes; a no is empty. */
	static final String YES = "\u2713";

	/** What a table shows where nobody knows whether it is yes or no. */
	static final String UNKNOWN = "\u2013";

	/** Whether a feature's cells show a check mark or nothing, rather than text. */
	static boolean isYesOrNo(EStructuralFeature feature) {
		if (!(feature instanceof EAttribute) || feature.isMany() || feature.getEType() == null) {
			return false;
		}
		Class<?> type = feature.getEType().getInstanceClass();
		return type == boolean.class || type == Boolean.class;
	}

	/**
	 * A value's text: objects' labels, lists' items separated by commas, a
	 * check mark or nothing for yes or no, or {@code toString}.
	 */
	private String textOf(Object value) {
		if (value == null) {
			return "";
		}
		if (value instanceof EObject object) {
			return labels.getText(object);
		}
		if (value instanceof Collection<?> values) {
			return String.join(", ",
					values.stream().map(each -> each instanceof Boolean ? each.toString() : textOf(each)).toList());
		}
		if (value instanceof Boolean yes) {
			return yes ? YES : "";
		}
		return value.toString();
	}

	Image getImage(Column column, Object row) {
		if (column.isLabel()) {
			return labels.getImage(row);
		}
		if (column.isComputed() && column.computed().image() != null) {
			Object image = row instanceof EObject object ? column.computed().image().apply(object) : null;
			return ModelImages.image(image);
		}
		return value(column, row) instanceof EObject value ? labels.getImage(value) : null;
	}

	/**
	 * A label provider for one column, asking the owner for text and icons; the
	 * label column also shows styled labels and tooltips.
	 */
	CellLabelProvider labelProvider(CellText text, Column column) {
		return labelProvider(text, column, true);
	}

	/**
	 * A label provider for one column, asking the owner for text and icons;
	 * every column shows tooltips, and the label column shows styled labels if
	 * the viewer paints them, as SWT's tables and trees do.
	 */
	CellLabelProvider labelProvider(CellText text, Column column, boolean styled) {
		if (!column.isLabel() || !styled) {
			return new ColumnLabelProvider() {
				@Override
				public String getText(Object element) {
					return text.getText(column, element);
				}

				@Override
				public Image getImage(Object element) {
					return text.getImage(column, element);
				}

				@Override
				public String getToolTipText(Object element) {
					return Cells.this.getToolTipText(column, element);
				}
			};
		}
		return new DelegatingStyledCellLabelProvider(new DelegatingStyledCellLabelProvider.IStyledLabelProvider() {
			@Override
			public StyledString getStyledText(Object element) {
				return Cells.this.getStyledText(column, element, text.getText(column, element));
			}

			@Override
			public Image getImage(Object element) {
				return text.getImage(column, element);
			}

			@Override
			public void addListener(ILabelProviderListener listener) {
				// Cells are refreshed by the table.
			}

			@Override
			public void removeListener(ILabelProviderListener listener) {
				// Cells are refreshed by the table.
			}

			@Override
			public boolean isLabelProperty(Object element, String property) {
				return false;
			}

			@Override
			public void dispose() {
				// The row labels are disposed of with the cells.
			}
		}) {
			@Override
			public String getToolTipText(Object element) {
				return Cells.this.getToolTipText(column, element);
			}

			@Override
			protected void paint(Event event, Object element) {
				unselectOutsideFocusCell(getViewer(), event);
				super.paint(event, element);
			}
		};
	}

	/**
	 * Paints a cell of a selected row as unselected when another cell of the row has the focus. The focus cell
	 * highlighter clears the selection from the row's other cells while they are erased, but a styled label is
	 * painted afterwards, in a paint event still marked selected: on GTK its text came out in the selection's text
	 * color on the unselected background, white on white.
	 */
	static void unselectOutsideFocusCell(ColumnViewer viewer, Event event) {
		if ((event.detail & SWT.SELECTED) == 0) {
			return;
		}
		ColumnViewerEditor editor = viewer.getColumnViewerEditor();
		ViewerCell focus = editor == null ? null : editor.getFocusCell();
		if (focus == null || focus.getItem() != event.item || focus.getColumnIndex() == event.index) {
			return;
		}
		event.detail &= ~SWT.SELECTED;
		Color foreground = null;
		if (event.item instanceof TableItem item) {
			foreground = item.getForeground(event.index);
		} else if (event.item instanceof TreeItem item) {
			foreground = item.getForeground(event.index);
		}
		event.gc.setForeground(foreground != null ? foreground
				: event.display.getSystemColor(SWT.COLOR_LIST_FOREGROUND));
	}

	/** Where a column's label provider gets its cells from. */
	interface CellText {
		String getText(Column column, Object row);

		Image getImage(Column column, Object row);
	}

	IItemPropertyDescriptor getDescriptor(EObject object, EStructuralFeature feature) {
		if (adapterFactory.adapt(object, IItemPropertySource.class) instanceof IItemPropertySource source) {
			List<IItemPropertyDescriptor> descriptors = source.getPropertyDescriptors(object);
			if (descriptors != null) {
				for (IItemPropertyDescriptor descriptor : descriptors) {
					if (descriptor.getFeature(object) == feature) {
						return descriptor;
					}
				}
			}
		}
		return null;
	}

	/**
	 * A feature's display name: from code or a Vernacular model file, else
	 * from a sample of a class that has it, else from {@link DisplayNames}.
	 */
	/**
	 * A column's header, for rows of a class: a computed column's own, a
	 * path's display names one after another, or the feature's display name.
	 */
	/**
	 * Names a table for screen readers. JFace gives the text of the cell that has
	 * the focus as its name, so the table's own is for when there is none, or it is
	 * empty or a mark such as a check mark; this comes after the table's editor is
	 * made.
	 */
	static void name(Control table, Supplier<String> name) {
		table.getAccessible().addAccessibleListener(new AccessibleAdapter() {
			@Override
			public void getName(AccessibleEvent e) {
				if (e.childID == ACC.CHILDID_SELF) {
					e.result = e.result == null || e.result.isBlank() ? name.get()
							: e.result.codePoints().anyMatch(Character::isLetterOrDigit) ? e.result
							: name.get() + ": " + e.result;
				}
			}
		});
	}

	String getHeader(Column column, EClass rowType) {
		if (column.isComputed()) {
			return column.computed().header();
		}
		if (column.isPath()) {
			List<String> names = new java.util.ArrayList<>();
			for (ModelPath.Step step : column.path().steps()) {
				if (step instanceof ModelPath.FeatureStep featureStep) {
					names.add(DisplayNames.name(featureStep.feature()));
				} else if (step instanceof ModelPath.ContainerStep container && container.type() != null) {
					names.add(DisplayNames.name(container.type()));
				} else if (step instanceof ModelPath.IncomingStep incoming) {
					names.add(DisplayNames.name(incoming.reached()));
				}
			}
			return String.join(" ", names);
		}
		return getHeader(column.feature(), rowType);
	}

	String getHeader(EStructuralFeature feature, EClass rowType) {
		String explicit = DisplayNames.explicitName(feature);
		if (explicit != null) {
			return explicit;
		}
		if (!rowType.isAbstract() && !rowType.isInterface()) {
			EObject sample = EcoreUtil.create(rowType);
			try {
				IItemPropertyDescriptor descriptor = getDescriptor(sample, feature);
				if (descriptor != null) {
					return descriptor.getDisplayName(sample);
				}
			} finally {
				sample.eAdapters().clear();
			}
		}
		return DisplayNames.name(feature);
	}

	/**
	 * Compares two rows by a column: enumeration values by their number and
	 * others of the same comparable type by value, anything else by text, whose
	 * first and last spaces don't count. Empty values come first.
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	int compare(Column column, Object a, Object b, CellText text) {
		if (!column.isLabel()) {
			Object x = value(column, a);
			Object y = value(column, b);
			if (x == null || y == null) {
				return x == y ? 0 : x == null ? -1 : 1;
			}
			if (x instanceof Enumerator first && y instanceof Enumerator second) {
				return Integer.compare(first.getValue(), second.getValue());
			}
			if (x instanceof Comparable comparable && !(x instanceof String) && x.getClass() == y.getClass()) {
				return comparable.compareTo(y);
			}
		}
		return collator.compare(text.getText(column, a).strip(), text.getText(column, b).strip());
	}

	/** Moves a column to the front of a sort order, or reverses it if it is already there. */
	static void sortBy(List<SortKey> sortOrder, Column column) {
		if (!sortOrder.isEmpty() && sortOrder.get(0).column().equals(column)) {
			sortOrder.set(0, new SortKey(column, !sortOrder.get(0).ascending()));
		} else {
			sortOrder.removeIf(key -> key.column().equals(column));
			sortOrder.add(0, new SortKey(column, true));
			while (sortOrder.size() > ModelTable.SORT_DEPTH) {
				sortOrder.remove(sortOrder.size() - 1);
			}
		}
	}

	/** How a table compares two rows by one column. */
	interface Comparison {
		int compare(Column column, Object a, Object b);
	}

	/** Orders rows by a sort order, most significant column first. */
	static ViewerComparator comparator(List<SortKey> sortOrder, Comparison comparison) {
		return new ViewerComparator() {
			@Override
			public int compare(Viewer v, Object a, Object b) {
				for (SortKey key : sortOrder) {
					int result = comparison.compare(key.column(), a, b);
					if (result != 0) {
						return key.ascending() ? result : -result;
					}
				}
				return 0;
			}
		};
	}

	/** A sort order as saved: each column's id, then {@code :up} or {@code :down}. */
	static String[] sortState(List<SortKey> sortOrder) {
		return sortOrder.stream().map(key -> key.column().id() + (key.ascending() ? ":up" : ":down"))
				.toArray(String[]::new);
	}

	/** A sort order as {@link #sortState} saved it, without the columns a table no longer has. */
	static List<SortKey> parseSortState(String[] entries, Function<String, Column> byId) {
		List<SortKey> order = new ArrayList<>();
		for (String entry : entries) {
			int colon = entry.lastIndexOf(':');
			Column column = byId.apply(entry.substring(0, Math.max(colon, 0)));
			if (column != null) {
				order.add(new SortKey(column, !entry.endsWith(":down")));
			}
		}
		return order;
	}

	/** Column widths as saved: each column's id, a colon, and its width. */
	static Map<Column, Integer> parseWidths(String[] entries, Function<String, Column> byId) {
		Map<Column, Integer> widths = new LinkedHashMap<>();
		for (String entry : entries) {
			int colon = entry.lastIndexOf(':');
			Column column = byId.apply(entry.substring(0, Math.max(colon, 0)));
			if (column != null) {
				try {
					widths.put(column, Integer.parseInt(entry.substring(colon + 1)));
				} catch (NumberFormatException e) {
					// Keep the default width.
				}
			}
		}
		return widths;
	}

	/**
	 * A column order as saved, as indexes into the columns: the saved ids a
	 * table still has, then the columns that weren't saved.
	 */
	static int[] parseOrder(String[] ids, List<Column> columns, Function<String, Column> byId) {
		List<Integer> order = new ArrayList<>();
		for (String id : ids) {
			Column column = byId.apply(id);
			if (column != null && !order.contains(columns.indexOf(column))) {
				order.add(columns.indexOf(column));
			}
		}
		for (int i = 0; i < columns.size(); i++) {
			if (!order.contains(i)) {
				order.add(i);
			}
		}
		return order.stream().mapToInt(Integer::intValue).toArray();
	}

	/** Edits with Enter, F2, a double click, or by tabbing into a cell. */
	static ColumnViewerEditorActivationStrategy activation(ColumnViewer viewer) {
		return new ColumnViewerEditorActivationStrategy(viewer) {
			@Override
			protected boolean isEditorActivationEvent(ColumnViewerEditorActivationEvent event) {
				return switch (event.eventType) {
				case ColumnViewerEditorActivationEvent.TRAVERSAL, ColumnViewerEditorActivationEvent.PROGRAMMATIC,
						ColumnViewerEditorActivationEvent.MOUSE_DOUBLE_CLICK_SELECTION ->
					true;
				case ColumnViewerEditorActivationEvent.KEY_PRESSED ->
					event.keyCode == SWT.F2 || event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR;
				default -> false;
				};
			}
		};
	}

	/**
	 * What new objects of a list are added to: the list's group node if the
	 * presentation groups it, which is where New Child offers it, or else its
	 * owner; {@code null} if there is no owner.
	 */
	Object getListNode(EObject owner, EReference reference) {
		if (owner == null) {
			return null;
		}
		PresentationAdapterFactory presentation = presentation();
		if (presentation != null) {
			Grouping grouping = presentation.getPresentation().getGrouping(owner.eClass(), reference);
			if (grouping != null && grouping.isGrouped()) {
				return presentation.getGroup(owner, reference);
			}
		}
		return owner;
	}

	/** The presentation among the item providers, found through any decorators over it. */
	PresentationAdapterFactory presentation() {
		AdapterFactory factory = adapterFactory;
		while (factory != null) {
			if (factory instanceof PresentationAdapterFactory presentation) {
				return presentation;
			}
			factory = factory instanceof DecoratorAdapterFactory decorator ? decorator.getDecoratedAdapterFactory()
					: null;
		}
		return null;
	}

	/** Edits one column's cells with the property sheet's editors, as undoable commands. */
	EditingSupport editing(ColumnViewer viewer, Column column) {
		return new EditingSupport(viewer) {

			private CellEditor editor;

			@Override
			protected boolean canEdit(Object element) {
				if (column.isComputed()) {
					return column.computed().edit() != null && element instanceof EObject object
							&& !readOnly(object);
				}
				Target target = target(column, element);
				if (target == null || readOnly(target.object())) {
					return false;
				}
				IItemPropertyDescriptor descriptor = getDescriptor(target.object(), target.feature());
				return descriptor != null && descriptor.canSetProperty(target.object());
			}

			private boolean readOnly(EObject object) {
				return object.eResource() != null && domain.isReadOnly(object.eResource());
			}

			@Override
			protected CellEditor getCellEditor(Object element) {
				if (editor != null) {
					editor.dispose();
				}
				if (column.isComputed()) {
					editor = new TextCellEditor((Composite) viewer.getControl());
					ControlNames.setAll(editor.getControl(), column.computed().header());
					return editor;
				}
				Target target = target(column, element);
				editor = new ModelPropertyDescriptor(target.object(),
						getDescriptor(target.object(), target.feature()), editors.get())
						.createPropertyEditor((Composite) viewer.getControl());
				return editor;
			}

			@Override
			protected Object getValue(Object element) {
				if (column.isComputed()) {
					return getText(column, element);
				}
				Target target = target(column, element);
				return KnownValues.get(target.object(), target.feature());
			}

			@Override
			protected void setValue(Object element, Object value) {
				if (column.isComputed()) {
					if (!Objects.equals(getText(column, element), value)) {
						Command command = column.computed().edit().apply((EObject) element, (String) value);
						if (command != null) {
							ModelAccess.of(domain).execute(command);
						}
					}
					return;
				}
				Target target = target(column, element);
				if (target != null && !Objects.equals(KnownValues.get(target.object(), target.feature()), value)) {
					ModelAccess.of(domain).execute(
							AssignCommand.create(domain, target.object(), target.feature(),
									value == null && KnownValues.canBeUnknown(target.feature())
											? SetCommand.UNSET_VALUE
											: value));
				}
			}
		};
	}
}
