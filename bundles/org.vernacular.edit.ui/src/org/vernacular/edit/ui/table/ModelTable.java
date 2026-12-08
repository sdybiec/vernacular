/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui.table;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.DecoratorAdapterFactory;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.FocusCellOwnerDrawHighlighter;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TableViewerEditor;
import org.eclipse.jface.viewers.TableViewerFocusCellManager;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.vernacular.edit.Presentation.Grouping;
import org.vernacular.edit.PresentationAdapterFactory;
import org.vernacular.edit.ui.EditorContextMenu;
import org.vernacular.edit.ui.properties.ModelPropertySourceProvider.ModelPropertyDescriptor;
import org.vernacular.edit.ui.properties.PropertyEditors;

/**
 * A table of the objects in one list of a model, such as a library's books:
 * one row per object, one column per {@link Column}.
 * <ul>
 * <li>Cells are edited with the editors the property sheet would use, and each
 * change is an undoable command on the editing domain.</li>
 * <li>Enter or F2 edits the focused cell, Tab moves to the next, and the arrow
 * keys move between cells. A double click edits too.</li>
 * <li>Clicking a header sorts by that column, clicking it again reverses it,
 * and earlier sort columns break ties.</li>
 * <li>The table follows the model: added, removed and changed objects show at
 * once.</li>
 * </ul>
 */
public class ModelTable {

	/** How many columns sorting looks at, from the last clicked. */
	public static final int SORT_DEPTH = 4;

	/** One level of the sort order. */
	public record SortKey(Column column, boolean ascending) {
	}

	private static final String WIDTHS = "widths";
	private static final String SORT = "sort";
	private static final String ORDER = "order";

	private final EditingDomain domain;
	private final AdapterFactory adapterFactory;
	private final AdapterFactoryLabelProvider labels;
	private final List<Column> columns;
	private final TableViewer viewer;
	private final List<TableColumn> tableColumns = new ArrayList<>();
	private final List<SortKey> sortOrder = new ArrayList<>();
	private final Collator collator = Collator.getInstance();
	private final Set<EObject> watched = new HashSet<>();
	private EObject owner;
	private EReference reference;
	private PropertyEditors editors = PropertyEditors.fromAnnotations();

	private final AdapterImpl ownerListener = new AdapterImpl() {
		@Override
		public void notifyChanged(Notification notification) {
			if (notification.getFeature() == reference && !notification.isTouch()) {
				rowsChanged();
			}
		}
	};

	private final AdapterImpl rowListener = new AdapterImpl() {
		@Override
		public void notifyChanged(Notification notification) {
			if (!notification.isTouch() && notification.getNotifier() instanceof EObject row) {
				rowChanged(row);
			}
		}
	};

	/**
	 * Creates the table, with no rows until {@link #setInput} is called.
	 *
	 * @param adapterFactory the item providers for labels, icons and cell editors,
	 *                       usually the editing domain's
	 */
	public ModelTable(Composite parent, EditingDomain domain, AdapterFactory adapterFactory, List<Column> columns) {
		this.domain = domain;
		this.adapterFactory = adapterFactory;
		this.labels = new AdapterFactoryLabelProvider(adapterFactory);
		this.columns = List.copyOf(columns);
		viewer = new TableViewer(parent, SWT.BORDER | SWT.MULTI | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		Table table = viewer.getTable();
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		for (Column column : this.columns) {
			createColumn(column);
		}
		createEditor();
		table.addDisposeListener(e -> {
			unwatch();
			labels.dispose();
		});
	}

	/**
	 * Sets how cells are edited; by default as {@link PropertyEditors#fromAnnotations()}
	 * chooses, the same as the property sheet.
	 */
	public void setPropertyEditors(PropertyEditors editors) {
		this.editors = Objects.requireNonNull(editors);
	}

	public PropertyEditors getPropertyEditors() {
		return editors;
	}

	private void createColumn(Column column) {
		TableViewerColumn viewerColumn = new TableViewerColumn(viewer, SWT.NONE);
		TableColumn tableColumn = viewerColumn.getColumn();
		tableColumn.setWidth(column.isLabel() ? 200 : 120);
		tableColumn.setMoveable(true);
		tableColumn.addListener(SWT.Selection, e -> sortBy(column));
		tableColumns.add(tableColumn);
		viewerColumn.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return ModelTable.this.getText(column, element);
			}

			@Override
			public Image getImage(Object element) {
				return ModelTable.this.getImage(column, element);
			}
		});
		if (!column.isLabel()) {
			viewerColumn.setEditingSupport(new FeatureEditing(column.feature()));
		}
	}

	private void createEditor() {
		TableViewerFocusCellManager focus = new TableViewerFocusCellManager(viewer,
				new FocusCellOwnerDrawHighlighter(viewer));
		ColumnViewerEditorActivationStrategy activation = new ColumnViewerEditorActivationStrategy(viewer) {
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
		TableViewerEditor.create(viewer, focus, activation,
				ColumnViewerEditor.TABBING_HORIZONTAL | ColumnViewerEditor.TABBING_MOVE_TO_ROW_NEIGHBOR
						| ColumnViewerEditor.TABBING_VERTICAL | ColumnViewerEditor.KEYBOARD_ACTIVATION);
	}

	/**
	 * Shows the objects in an owner's list, or nothing if the owner is
	 * {@code null}. Headers name the reference's type's features.
	 */
	public void setInput(EObject owner, EReference reference) {
		unwatch();
		this.owner = owner;
		this.reference = owner == null ? null : reference;
		if (owner != null) {
			if (!reference.isMany() || !owner.eClass().getEAllReferences().contains(reference)) {
				throw new IllegalArgumentException(reference.getName() + " is not a list of " + owner.eClass().getName());
			}
			owner.eAdapters().add(ownerListener);
			for (int i = 0; i < columns.size(); i++) {
				tableColumns.get(i).setText(getHeader(columns.get(i), reference.getEReferenceType()));
			}
		}
		watchRows();
		viewer.setInput(owner == null ? List.of() : owner.eGet(reference));
	}

	/** The list's owner, or {@code null}. */
	public EObject getOwner() {
		return owner;
	}

	/** The list shown, or {@code null}. */
	public EReference getReference() {
		return reference;
	}

	public TableViewer getViewer() {
		return viewer;
	}

	public List<Column> getColumns() {
		return columns;
	}

	/** The header widget of a column. */
	public TableColumn getTableColumn(Column column) {
		return tableColumns.get(indexOf(column));
	}

	/**
	 * Gives the table a context menu whose New Child adds to the list when
	 * nothing is selected, and whose New Sibling adds next to a selected row.
	 */
	public MenuManager hookContextMenu(EditorContextMenu menu) {
		menu.setEmptySelectionTarget(this::getListNode)
				.setChildFilter(parameter -> parameter.getFeature() == reference);
		return menu.hook(viewer);
	}

	/**
	 * What new objects are added to: the list's group node if the presentation
	 * groups it, which is where New Child offers it, or else its owner.
	 */
	private Object getListNode() {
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
	private PresentationAdapterFactory presentation() {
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

	/** A column's header; by default the feature's display name, or the row type's for the label. */
	protected String getHeader(Column column, EClass rowType) {
		if (column.isLabel()) {
			return rowType.getName();
		}
		EStructuralFeature feature = column.feature();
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
		String name = feature.getName();
		return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
	}

	/** A cell's text: the label, or the feature's value as the property sheet shows it. */
	public String getText(Column column, Object row) {
		if (column.isLabel()) {
			return labels.getText(row);
		}
		if (!(row instanceof EObject object) || !has(object, column.feature())) {
			return "";
		}
		Object value = object.eGet(column.feature());
		if (value instanceof EObject eObject) {
			return labels.getText(eObject);
		}
		if (value instanceof Collection<?> values && column.feature() instanceof EReference) {
			return String.join(", ", values.stream().map(labels::getText).toList());
		}
		IItemPropertyDescriptor descriptor = getDescriptor(object, column.feature());
		if (descriptor != null) {
			return descriptor.getLabelProvider(object).getText(value);
		}
		return value instanceof EObject eObject ? labels.getText(eObject) : value == null ? "" : value.toString();
	}

	private Image getImage(Column column, Object row) {
		if (column.isLabel()) {
			return labels.getImage(row);
		}
		if (!(row instanceof EObject object) || !has(object, column.feature())) {
			return null;
		}
		return object.eGet(column.feature()) instanceof EObject value ? labels.getImage(value) : null;
	}

	private static boolean has(EObject object, EStructuralFeature feature) {
		return object.eClass().getEAllStructuralFeatures().contains(feature);
	}

	private IItemPropertyDescriptor getDescriptor(EObject object, EStructuralFeature feature) {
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

	private final class FeatureEditing extends EditingSupport {

		private final EStructuralFeature feature;
		private CellEditor editor;

		FeatureEditing(EStructuralFeature feature) {
			super(viewer);
			this.feature = feature;
		}

		@Override
		protected boolean canEdit(Object element) {
			if (!(element instanceof EObject object) || !has(object, feature)
					|| object.eResource() != null && domain.isReadOnly(object.eResource())) {
				return false;
			}
			IItemPropertyDescriptor descriptor = getDescriptor(object, feature);
			return descriptor != null && descriptor.canSetProperty(object);
		}

		@Override
		protected CellEditor getCellEditor(Object element) {
			if (editor != null) {
				editor.dispose();
			}
			EObject object = (EObject) element;
			editor = new ModelPropertyDescriptor(object, getDescriptor(object, feature), editors)
					.createPropertyEditor(viewer.getTable());
			return editor;
		}

		@Override
		protected Object getValue(Object element) {
			return ((EObject) element).eGet(feature);
		}

		@Override
		protected void setValue(Object element, Object value) {
			EObject object = (EObject) element;
			if (!Objects.equals(object.eGet(feature), value)) {
				Command command = SetCommand.create(domain, object, feature, value);
				if (command.canExecute()) {
					domain.getCommandStack().execute(command);
				}
			}
		}
	}

	// Following the model

	private void rowsChanged() {
		watchRows();
		viewer.refresh();
	}

	private void rowChanged(EObject row) {
		if (viewer.getControl().isDisposed()) {
			return;
		}
		if (sortOrder.isEmpty()) {
			viewer.update(row, null);
		} else {
			viewer.refresh();
		}
	}

	private void watchRows() {
		Set<EObject> rows = new HashSet<>();
		if (owner != null) {
			for (Object row : (Collection<?>) owner.eGet(reference)) {
				rows.add((EObject) row);
			}
		}
		for (EObject gone : new ArrayList<>(watched)) {
			if (!rows.contains(gone)) {
				gone.eAdapters().remove(rowListener);
				watched.remove(gone);
			}
		}
		for (EObject row : rows) {
			if (watched.add(row)) {
				row.eAdapters().add(rowListener);
			}
		}
	}

	private void unwatch() {
		if (owner != null) {
			owner.eAdapters().remove(ownerListener);
		}
		for (EObject row : watched) {
			row.eAdapters().remove(rowListener);
		}
		watched.clear();
	}

	// Sorting

	/** Sorts by a column first, or reverses it if it already comes first, as a header click does. */
	public void sortBy(Column column) {
		if (!sortOrder.isEmpty() && sortOrder.get(0).column().equals(column)) {
			sortOrder.set(0, new SortKey(column, !sortOrder.get(0).ascending()));
		} else {
			sortOrder.removeIf(key -> key.column().equals(column));
			sortOrder.add(0, new SortKey(column, true));
			while (sortOrder.size() > SORT_DEPTH) {
				sortOrder.remove(sortOrder.size() - 1);
			}
		}
		applySort();
	}

	/** Sets the sort order, most significant first; empty for the list's own order. */
	public void setSortOrder(List<SortKey> order) {
		sortOrder.clear();
		for (SortKey key : order) {
			indexOf(key.column());
			if (sortOrder.size() < SORT_DEPTH) {
				sortOrder.add(key);
			}
		}
		applySort();
	}

	/** The sort order, most significant first; empty if the rows are in the list's order. */
	public List<SortKey> getSortOrder() {
		return List.copyOf(sortOrder);
	}

	private void applySort() {
		Table table = viewer.getTable();
		if (sortOrder.isEmpty()) {
			viewer.setComparator(null);
			table.setSortColumn(null);
			table.setSortDirection(SWT.NONE);
			return;
		}
		SortKey top = sortOrder.get(0);
		table.setSortColumn(getTableColumn(top.column()));
		table.setSortDirection(top.ascending() ? SWT.UP : SWT.DOWN);
		viewer.setComparator(new ViewerComparator() {
			@Override
			public int compare(Viewer v, Object a, Object b) {
				for (SortKey key : sortOrder) {
					int result = ModelTable.this.compare(key.column(), a, b);
					if (result != 0) {
						return key.ascending() ? result : -result;
					}
				}
				return 0;
			}
		});
	}

	/**
	 * Compares two rows by a column: values of the same comparable type by
	 * value, anything else by text. Empty values come first.
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	protected int compare(Column column, Object a, Object b) {
		if (!column.isLabel() && a instanceof EObject first && b instanceof EObject second
				&& has(first, column.feature()) && has(second, column.feature())) {
			Object x = first.eGet(column.feature());
			Object y = second.eGet(column.feature());
			if (x == null || y == null) {
				return x == y ? 0 : x == null ? -1 : 1;
			}
			if (x instanceof Comparable comparable && !(x instanceof String) && x.getClass() == y.getClass()) {
				return comparable.compareTo(y);
			}
		}
		return collator.compare(getText(column, a), getText(column, b));
	}

	private int indexOf(Column column) {
		int index = columns.indexOf(column);
		if (index < 0) {
			throw new IllegalArgumentException("Not a column of this table: " + column.id());
		}
		return index;
	}

	// Saving the layout

	/** Saves the column widths, their order and the sort order. */
	public void saveState(IDialogSettings settings) {
		Table table = viewer.getTable();
		String[] widths = new String[columns.size()];
		for (int i = 0; i < columns.size(); i++) {
			widths[i] = columns.get(i).id() + ":" + tableColumns.get(i).getWidth();
		}
		settings.put(WIDTHS, widths);
		int[] order = table.getColumnOrder();
		String[] ids = new String[order.length];
		for (int i = 0; i < order.length; i++) {
			ids[i] = columns.get(order[i]).id();
		}
		settings.put(ORDER, ids);
		settings.put(SORT, sortOrder.stream().map(key -> key.column().id() + (key.ascending() ? ":up" : ":down"))
				.toArray(String[]::new));
	}

	/** Restores what {@link #saveState} saved, ignoring columns the table no longer has. */
	public void restoreState(IDialogSettings settings) {
		String[] widths = settings.getArray(WIDTHS);
		if (widths != null) {
			for (String entry : widths) {
				int colon = entry.lastIndexOf(':');
				Column column = byId(entry.substring(0, Math.max(colon, 0)));
				if (column != null) {
					try {
						getTableColumn(column).setWidth(Integer.parseInt(entry.substring(colon + 1)));
					} catch (NumberFormatException e) {
						// Keep the default width.
					}
				}
			}
		}
		String[] ids = settings.getArray(ORDER);
		if (ids != null) {
			List<Integer> order = new ArrayList<>();
			for (String id : ids) {
				Column column = byId(id);
				if (column != null && !order.contains(columns.indexOf(column))) {
					order.add(columns.indexOf(column));
				}
			}
			for (int i = 0; i < columns.size(); i++) {
				if (!order.contains(i)) {
					order.add(i);
				}
			}
			viewer.getTable().setColumnOrder(order.stream().mapToInt(Integer::intValue).toArray());
		}
		String[] sort = settings.getArray(SORT);
		if (sort != null) {
			List<SortKey> order = new ArrayList<>();
			for (String entry : sort) {
				int colon = entry.lastIndexOf(':');
				Column column = byId(entry.substring(0, Math.max(colon, 0)));
				if (column != null) {
					order.add(new SortKey(column, !entry.endsWith(":down")));
				}
			}
			setSortOrder(order);
		}
	}

	private Column byId(String id) {
		return columns.stream().filter(column -> column.id().equals(id)).findFirst().orElse(null);
	}
}
