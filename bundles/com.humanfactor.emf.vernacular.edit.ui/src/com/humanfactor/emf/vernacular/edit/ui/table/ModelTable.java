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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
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
import com.humanfactor.emf.vernacular.edit.Presentation.Grouping;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.dependency.Dependencies;
import com.humanfactor.emf.vernacular.edit.path.ModelPath;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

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

	private final Cells cells;
	private final List<Column> columns;
	private final TableViewer viewer;
	private final List<TableColumn> tableColumns = new ArrayList<>();
	private final List<SortKey> sortOrder = new ArrayList<>();
	private final Set<EObject> watched = new HashSet<>();
	private final Dependencies dependencies = new Dependencies();
	private final Map<EObject, Dependencies.Watch> pathWatches = new HashMap<>();
	private final List<ModelPath> columnPaths;
	private EObject owner;
	private EReference reference;
	private ValueEditors editors = ValueEditors.fromAnnotations();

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
		this.cells = new Cells(domain, adapterFactory, this::getValueEditors);
		this.columns = List.copyOf(columns);
		this.columnPaths = this.columns.stream().flatMap(c -> c.getPaths().stream()).distinct().toList();
		viewer = new TableViewer(parent, SWT.BORDER | SWT.MULTI | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		Table table = viewer.getTable();
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		cells.showIn(viewer);
		for (Column column : this.columns) {
			createColumn(column);
		}
		createEditor();
		table.addDisposeListener(e -> {
			unwatch();
			cells.dispose();
		});
	}

	/**
	 * Sets how cells are edited; by default as {@link ValueEditors#fromAnnotations()}
	 * chooses, the same as the property sheet.
	 */
	public void setValueEditors(ValueEditors editors) {
		this.editors = Objects.requireNonNull(editors);
	}

	public ValueEditors getValueEditors() {
		return editors;
	}

	private void createColumn(Column column) {
		TableViewerColumn viewerColumn = new TableViewerColumn(viewer, SWT.NONE);
		TableColumn tableColumn = viewerColumn.getColumn();
		tableColumn.setWidth(column.isLabel() ? 200 : 120);
		tableColumn.setMoveable(true);
		tableColumn.addListener(SWT.Selection, e -> sortBy(column));
		tableColumns.add(tableColumn);
		viewerColumn.setLabelProvider(cells.labelProvider(cellText, column));
		if (!column.isLabel()) {
			viewerColumn.setEditingSupport(cells.editing(viewer, column));
		}
	}

	private void createEditor() {
		TableViewerFocusCellManager focus = new TableViewerFocusCellManager(viewer,
				new FocusCellOwnerDrawHighlighter(viewer));
		ColumnViewerEditorActivationStrategy activation = Cells.activation(viewer);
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
		PresentationAdapterFactory presentation = cells.presentation();
		if (presentation != null) {
			Grouping grouping = presentation.getPresentation().getGrouping(owner.eClass(), reference);
			if (grouping != null && grouping.isGrouped()) {
				return presentation.getGroup(owner, reference);
			}
		}
		return owner;
	}

	/** A column's header; by default the feature's display name, or the row type's for the label. */
	protected String getHeader(Column column, EClass rowType) {
		if (column.isLabel()) {
			return rowType.getName();
		}
		return cells.getHeader(column, rowType);
	}

	/** A cell's text: the label, or the feature's value as the property sheet shows it. */
	public String getText(Column column, Object row) {
		return cells.getText(column, row);
	}

	private final Cells.CellText cellText = new Cells.CellText() {
		@Override
		public String getText(Column column, Object row) {
			return ModelTable.this.getText(column, row);
		}

		@Override
		public Image getImage(Column column, Object row) {
			return cells.getImage(column, row);
		}
	};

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
				Dependencies.Watch watch = pathWatches.remove(gone);
				if (watch != null) {
					watch.stop();
				}
			}
		}
		for (EObject row : rows) {
			if (watched.add(row)) {
				row.eAdapters().add(rowListener);
				watchPaths(row);
			}
		}
	}

	/** Refreshes a row when anything its columns' paths reach changes. */
	private void watchPaths(EObject row) {
		List<ModelPath> paths = columnPaths.stream()
				.filter(path -> startsFrom(path, row.eClass())).toList();
		if (!paths.isEmpty()) {
			pathWatches.put(row, dependencies.watch(row, paths, () -> rowChanged(row)));
		}
	}

	/** Whether a path's first step applies to objects of a class. */
	private static boolean startsFrom(ModelPath path, EClass eClass) {
		return !(path.steps().get(0) instanceof ModelPath.FeatureStep first)
				|| eClass.getEAllStructuralFeatures().contains(first.feature());
	}

	private void unwatch() {
		if (owner != null) {
			owner.eAdapters().remove(ownerListener);
		}
		for (EObject row : watched) {
			row.eAdapters().remove(rowListener);
		}
		watched.clear();
		pathWatches.values().forEach(Dependencies.Watch::stop);
		pathWatches.clear();
	}

	// Sorting

	/** Sorts by a column first, or reverses it if it already comes first, as a header click does. */
	public void sortBy(Column column) {
		indexOf(column);
		Cells.sortBy(sortOrder, column);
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
	protected int compare(Column column, Object a, Object b) {
		return cells.compare(column, a, b, cellText);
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
