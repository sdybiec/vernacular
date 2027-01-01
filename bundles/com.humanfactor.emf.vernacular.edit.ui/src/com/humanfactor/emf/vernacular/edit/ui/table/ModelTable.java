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
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationListener;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
import org.eclipse.jface.viewers.ColumnViewerEditorDeactivationEvent;
import org.eclipse.jface.viewers.FocusCellOwnerDrawHighlighter;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TableViewerEditor;
import org.eclipse.jface.viewers.TableViewerFocusCellManager;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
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
	private List<Column> columns;
	private final TableViewer viewer;
	private final List<TableColumn> tableColumns = new ArrayList<>();
	private final List<SortKey> sortOrder = new ArrayList<>();
	private final ListRows rows;
	private ValueEditors editors;

	/**
	 * Creates the table, with no rows until {@link #setInput} is called.
	 *
	 * @param adapterFactory the item providers for labels, icons and cell editors,
	 *                       usually the editing domain's
	 */
	public ModelTable(Composite parent, EditingDomain domain, AdapterFactory adapterFactory, List<Column> columns) {
		this.editors = ValueEditors.of(domain);
		this.cells = new Cells(domain, adapterFactory, this::getValueEditors);
		this.columns = List.copyOf(columns);
		this.rows = new ListRows(this.columns, new ListRows.Changes() {
			@Override
			public void rowsChanged() {
				ListRows.show(viewer.getControl(), viewer::refresh);
			}

			@Override
			public void rowChanged(EObject row) {
				ListRows.show(viewer.getControl(), () -> ModelTable.this.rowChanged(row));
			}
		});
		viewer = new TableViewer(parent, SWT.BORDER | SWT.MULTI | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL
				| SWT.VIRTUAL);
		viewer.setUseHashlookup(true);
		Table table = viewer.getTable();
		table.addListener(SWT.KeyDown, e -> makeRowsAroundFocus()); // before the focus cell's own
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		cells.showIn(viewer);
		for (Column column : this.columns) {
			createColumn(column);
		}
		createEditor();
		Cells.name(table, rows::getName);
		table.addDisposeListener(e -> {
			rows.dispose();
			cells.dispose();
		});
	}

	/**
	 * Sets how cells are edited; by default as the
	 * {@linkplain ValueEditors#of domain's} editors choose, the same as the property sheet.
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
		tableColumn.setWidth(column.width() > 0 ? column.width() : column.isLabel() ? 200 : 120);
		tableColumn.setData(WIDTHS, tableColumn.getWidth());
		tableColumn.setMoveable(true);
		tableColumn.setAlignment(column.alignment());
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
		viewer.getColumnViewerEditor().addEditorActivationListener(new ColumnViewerEditorActivationListener() {
			@Override
			public void beforeEditorActivated(ColumnViewerEditorActivationEvent event) {
				// Only once the cell has the focus.
			}

			@Override
			public void afterEditorActivated(ColumnViewerEditorActivationEvent event) {
				makeRowsAroundFocus();
			}

			@Override
			public void beforeEditorDeactivated(ColumnViewerEditorDeactivationEvent event) {
				// Nothing to do.
			}

			@Override
			public void afterEditorDeactivated(ColumnViewerEditorDeactivationEvent event) {
				// Nothing to do.
			}
		});
	}

	/**
	 * Has the rows above and below the cell with the focus made. Rows are otherwise
	 * made as they are drawn, and JFace moves to one, by an arrow or Tab, without
	 * that: past the last drawn it would find a row with no object.
	 */
	private void makeRowsAroundFocus() {
		ViewerCell focus = viewer.getColumnViewerEditor().getFocusCell();
		if (focus != null && focus.getItem() instanceof TableItem item && !item.isDisposed()) {
			Table table = viewer.getTable();
			int row = table.indexOf(item);
			for (int near : new int[] { row - 1, row + 1 }) {
				if (near >= 0 && near < table.getItemCount()) {
					table.getItem(near).getText();
				}
			}
		}
	}

	/**
	 * Shows the objects in an owner's list, or nothing if the owner is
	 * {@code null}. Headers name the reference's type's features.
	 */
	public void setInput(EObject owner, EReference reference) {
		rows.setInput(owner, reference);
		setHeaders();
		viewer.setInput(rows.getViewerInput());
	}

	private void setHeaders() {
		if (rows.getOwner() != null) {
			for (int i = 0; i < columns.size(); i++) {
				tableColumns.get(i).setText(getHeader(columns.get(i), rows.getReference().getEReferenceType()));
			}
		}
	}

	/** The list's owner, or {@code null}. */
	public EObject getOwner() {
		return rows.getOwner();
	}

	/** The list shown, or {@code null}. */
	public EReference getReference() {
		return rows.getReference();
	}

	public TableViewer getViewer() {
		return viewer;
	}

	/**
	 * Shows other columns from now on, such as after the model's files changed.
	 * Columns with the same ids keep the sort order, and any widths and order that
	 * the user gave them.
	 */
	public void setColumns(List<Column> newColumns) {
		DialogSettings state = new DialogSettings("columns");
		saveState(state);
		boolean moved = false;
		int[] shown = viewer.getTable().getColumnOrder();
		for (int i = 0; i < shown.length; i++) {
			moved |= shown[i] != i;
		}
		if (!moved) {
			state.put(ORDER, (String[]) null);
		}
		viewer.cancelEditing();
		viewer.getControl().setRedraw(false);
		try {
			setSortOrder(List.of());
			new ArrayList<>(tableColumns).forEach(TableColumn::dispose);
			tableColumns.clear();
			columns = List.copyOf(newColumns);
			columns.forEach(this::createColumn);
			rows.setColumns(columns);
			setHeaders();
			restoreState(state);
			viewer.refresh();
		} finally {
			viewer.getControl().setRedraw(true);
		}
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
		menu.setEmptySelectionTarget(() -> cells.getListNode(rows.getOwner(), rows.getReference()))
				.setChildFilter(parameter -> parameter.getFeature() == rows.getReference());
		return ColumnMenu.addTo(menu.hook(viewer), viewer, new ColumnMenu.Headers() {
			@Override
			public String getText(int column) {
				return tableColumns.get(column).getText();
			}

			@Override
			public int[] getOrder() {
				return viewer.getTable().getColumnOrder();
			}

			@Override
			public void setOrder(int[] order) {
				viewer.getTable().setColumnOrder(order);
			}

			@Override
			public int getWidth(int column) {
				return tableColumns.get(column).getWidth();
			}

			@Override
			public void setWidth(int column, int width) {
				tableColumns.get(column).setWidth(width);
			}

			@Override
			public void sort(int column) {
				sortBy(columns.get(column));
			}
		});
	}

	/** A column's header; by default the feature's display name, or the row type's for the label. */
	protected String getHeader(Column column, EClass rowType) {
		if (column.isLabel()) {
			return DisplayNames.name(rowType);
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

	private void rowChanged(EObject row) {
		if (sortOrder.isEmpty()) {
			viewer.update(row, null);
		} else {
			viewer.refresh();
		}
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
		viewer.setComparator(Cells.comparator(sortOrder, this::compare));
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

	/**
	 * Saves the widths that the user gave columns, the columns' order and the sort
	 * order. A column whose width is as declared goes on having the declared one.
	 */
	public void saveState(IDialogSettings settings) {
		Table table = viewer.getTable();
		List<String> widths = new ArrayList<>();
		for (int i = 0; i < columns.size(); i++) {
			int width = tableColumns.get(i).getWidth();
			if (!Integer.valueOf(width).equals(tableColumns.get(i).getData(WIDTHS)) && !StretchedColumn.is(table, i)) {
				widths.add(columns.get(i).id() + ":" + width);
			}
		}
		settings.put(WIDTHS, widths.toArray(String[]::new));
		int[] order = table.getColumnOrder();
		String[] ids = new String[order.length];
		for (int i = 0; i < order.length; i++) {
			ids[i] = columns.get(order[i]).id();
		}
		settings.put(ORDER, ids);
		settings.put(SORT, Cells.sortState(sortOrder));
	}

	/** Restores what {@link #saveState} saved, ignoring columns the table no longer has. */
	public void restoreState(IDialogSettings settings) {
		String[] widths = settings.getArray(WIDTHS);
		if (widths != null) {
			Cells.parseWidths(widths, this::byId).forEach((column, width) -> getTableColumn(column).setWidth(width));
		}
		String[] ids = settings.getArray(ORDER);
		if (ids != null) {
			viewer.getTable().setColumnOrder(Cells.parseOrder(ids, columns, this::byId));
		}
		String[] sort = settings.getArray(SORT);
		if (sort != null) {
			setSortOrder(Cells.parseSortState(sort, this::byId));
		}
	}

	private Column byId(String id) {
		return columns.stream().filter(column -> column.id().equals(id)).findFirst().orElse(null);
	}
}
