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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.nebula.jface.gridviewer.GridTableViewer;
import org.eclipse.nebula.jface.gridviewer.GridViewerColumn;
import org.eclipse.nebula.jface.gridviewer.GridViewerEditor;
import org.eclipse.nebula.widgets.grid.Grid;
import org.eclipse.nebula.widgets.grid.GridColumn;
import org.eclipse.nebula.widgets.grid.GridColumnGroup;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable.SortKey;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/**
 * A {@link ModelTable} drawn by Nebula's {@link Grid}: the objects in one list
 * of a model, one row per object and one column per {@link Column}, with what
 * a grid adds.
 * <ul>
 * <li>Consecutive columns can be put under a {@link ColumnGroup}'s header,
 * whose toggle collapses the group to its summary columns.</li>
 * <li>Columns fit their headers and cells, and keep fitting them as the
 * model changes, until the user resizes them.</li>
 * <li>Cells are aligned as their columns say, headers too.</li>
 * </ul>
 * Otherwise it works as a {@link ModelTable} does: cells are edited with the
 * property sheet's editors as undoable commands; Enter, F2 or a double click
 * edits the focused cell, Tab moves to the next and the arrow keys move
 * between cells; header clicks sort; and the grid follows the model.
 *
 * <p>
 * Only this class needs Nebula's {@code org.eclipse.nebula.widgets.grid}
 * bundle, which this bundle requires optionally: an application that uses it
 * includes that bundle.
 */
public class ModelGrid {

	/** How many columns sorting looks at, from the last clicked. */
	public static final int SORT_DEPTH = ModelTable.SORT_DEPTH;

	/**
	 * Consecutive columns under one header, with a toggle that collapses them
	 * to their summary columns. A summary column shows whether the group is
	 * expanded or collapsed, the others only while it is expanded.
	 *
	 * @param header   the group's header, which names it: in a grid, in what
	 *                 {@link ModelGrid#saveState} saves, and to
	 *                 {@link ModelGrid#setExpanded}
	 * @param columns  the group's columns, consecutive among the grid's
	 * @param summary  the columns still shown when the group is collapsed,
	 *                 some of its columns; if none are given, its last
	 * @param expanded whether the group starts expanded
	 */
	public record ColumnGroup(String header, List<Column> columns, List<Column> summary, boolean expanded) {

		public ColumnGroup {
			Objects.requireNonNull(header, "header");
			columns = List.copyOf(columns);
			if (columns.isEmpty()) {
				throw new IllegalArgumentException("The group '" + header + "' has no columns");
			}
			summary = summary.isEmpty() ? List.of(columns.get(columns.size() - 1)) : List.copyOf(summary);
			for (Column column : summary) {
				if (!columns.contains(column)) {
					throw new IllegalArgumentException(
							"The summary column '" + column.id() + "' is not in the group '" + header + "'");
				}
			}
		}

		/** An expanded group of columns, whose last column is its summary. */
		public static ColumnGroup of(String header, Column... columns) {
			return new ColumnGroup(header, List.of(columns), List.of(), true);
		}

		/** An expanded group of columns, whose last column is its summary. */
		public static ColumnGroup of(String header, List<Column> columns) {
			return new ColumnGroup(header, columns, List.of(), true);
		}

		/** This group, showing these of its columns when collapsed. */
		public ColumnGroup withSummary(Column... summary) {
			return new ColumnGroup(header, columns, List.of(summary), expanded);
		}

		/** This group, starting expanded or collapsed. */
		public ColumnGroup withExpanded(boolean expanded) {
			return new ColumnGroup(header, columns, summary, expanded);
		}
	}

	private static final String WIDTHS = "widths";
	private static final String SORT = "sort";
	private static final String ORDER = "order";
	private static final String EXPANDED = "expanded";

	/** Room for a group header's toggle, which its renderer leaves out of its size. */
	private static final int TOGGLE_WIDTH = 20;

	private final Cells cells;
	private final List<Column> columns;
	private final List<ColumnGroup> groups;
	private final Viewer viewer;
	private final List<GridColumn> gridColumns = new ArrayList<>();
	/** Each group's header widget, by the group's header. */
	private final Map<String, GridColumnGroup> gridGroups = new HashMap<>();
	private final List<SortKey> sortOrder = new ArrayList<>();
	/** Columns the user or {@link #restoreState} gave a width, which are no longer packed. */
	private final Set<Column> sized = new HashSet<>();
	private final ListRows rows;
	private ValueEditors editors;

	/**
	 * Creates the grid, with no rows until {@link #setInput} is called and
	 * no column groups.
	 *
	 * @param adapterFactory the item providers for labels, icons and cell editors,
	 *                       usually the editing domain's
	 */
	public ModelGrid(Composite parent, EditingDomain domain, AdapterFactory adapterFactory, List<Column> columns) {
		this(parent, domain, adapterFactory, columns, List.of());
	}

	/**
	 * Creates the grid, with no rows until {@link #setInput} is called.
	 *
	 * @param adapterFactory the item providers for labels, icons and cell editors,
	 *                       usually the editing domain's
	 * @param groups         groups of consecutive columns, each column in one
	 *                       group at most
	 * @throws IllegalArgumentException if a group's columns aren't consecutive
	 *                                  columns of the grid, or are in another
	 *                                  group too, or two groups have the same
	 *                                  header
	 */
	public ModelGrid(Composite parent, EditingDomain domain, AdapterFactory adapterFactory, List<Column> columns,
			List<ColumnGroup> groups) {
		this.editors = ValueEditors.of(domain);
		this.cells = new Cells(domain, adapterFactory, this::getValueEditors);
		this.columns = List.copyOf(columns);
		this.groups = List.copyOf(groups);
		Map<Column, ColumnGroup> groupOf = groupsByColumn();
		this.rows = new ListRows(this.columns, new ListRows.Changes() {
			@Override
			public void rowsChanged() {
				ListRows.show(viewer.getControl(), viewer::refresh);
			}

			@Override
			public void rowChanged(EObject row) {
				ListRows.show(viewer.getControl(), () -> ModelGrid.this.rowChanged(row));
			}
		});
		viewer = new Viewer(parent);
		Grid grid = viewer.getGrid();
		grid.setHeaderVisible(true);
		grid.setLinesVisible(true);
		grid.setCellSelectionEnabled(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		cells.showIn(viewer);
		for (Column column : this.columns) {
			ColumnGroup group = groupOf.get(column);
			GridColumnGroup gridGroup = null;
			if (group != null) {
				gridGroup = gridGroups.get(group.header());
				if (gridGroup == null) {
					gridGroup = new GridColumnGroup(grid, SWT.TOGGLE);
					gridGroup.setText(group.header());
					gridGroups.put(group.header(), gridGroup);
				}
			}
			createColumn(column, gridGroup, group);
		}
		// Collapsed only now: a grid column ignores editing support given while it is hidden.
		for (ColumnGroup group : this.groups) {
			GridColumnGroup gridGroup = gridGroups.get(group.header());
			gridGroup.setExpanded(group.expanded());
			gridGroup.addListener(SWT.Expand, e -> autoPack());
			gridGroup.addListener(SWT.Collapse, e -> autoPack());
		}
		GridViewerEditor.create(viewer, Cells.activation(viewer),
				ColumnViewerEditor.TABBING_HORIZONTAL | ColumnViewerEditor.TABBING_MOVE_TO_ROW_NEIGHBOR
						| ColumnViewerEditor.TABBING_VERTICAL | ColumnViewerEditor.KEYBOARD_ACTIVATION
						| GridViewerEditor.SELECTION_FOLLOWS_EDITOR);
		Cells.name(grid, rows::getName);
		grid.addDisposeListener(e -> {
			rows.dispose();
			cells.dispose();
		});
		autoPack();
	}

	/** A grid viewer that fits the columns whenever it refreshes. */
	private final class Viewer extends GridTableViewer {

		Viewer(Composite parent) {
			super(parent, SWT.BORDER | SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
		}

		@Override
		protected void internalRefresh(Object element, boolean updateLabels) {
			super.internalRefresh(element, updateLabels);
			autoPack();
		}

		@Override
		public void update(Object[] elements, String[] properties) {
			super.update(elements, properties);
			autoPack();
		}

		@Override
		public void update(Object element, String[] properties) {
			super.update(element, properties);
			autoPack();
		}

		void activate(ColumnViewerEditorActivationEvent event) {
			triggerEditorActivationEvent(event);
		}
	}

	/** Each grouped column's group, checking that the groups' columns are consecutive and in one group. */
	private Map<Column, ColumnGroup> groupsByColumn() {
		Map<Column, ColumnGroup> groupOf = new HashMap<>();
		if (groups.stream().map(ColumnGroup::header).distinct().count() < groups.size()) {
			throw new IllegalArgumentException("Two groups have the same header");
		}
		for (ColumnGroup group : groups) {
			int first = columns.indexOf(group.columns().get(0));
			for (int i = 0; i < group.columns().size(); i++) {
				Column column = group.columns().get(i);
				if (first < 0 || first + i >= columns.size() || !columns.get(first + i).equals(column)) {
					throw new IllegalArgumentException(
							"The group '" + group.header() + "' is not of consecutive columns of the grid");
				}
				if (groupOf.put(column, group) != null) {
					throw new IllegalArgumentException("The column '" + column.id() + "' is in two groups");
				}
			}
		}
		return groupOf;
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

	private void createColumn(Column column, GridColumnGroup gridGroup, ColumnGroup group) {
		GridColumn gridColumn = gridGroup == null ? new GridColumn(viewer.getGrid(), SWT.NONE)
				: new GridColumn(gridGroup, SWT.NONE);
		gridColumn.setWidth(column.width() > 0 ? column.width() : column.isLabel() ? 200 : 120);
		gridColumn.setMoveable(true);
		gridColumn.setAlignment(column.alignment());
		if (group != null) {
			gridColumn.setDetail(true);
			gridColumn.setSummary(group.summary().contains(column));
		}
		gridColumn.addListener(SWT.Selection, e -> sortBy(column));
		// Only the user's resizing fires this; packing and restoring don't.
		gridColumn.addListener(SWT.Resize, e -> sized.add(column));
		gridColumns.add(gridColumn);
		GridViewerColumn viewerColumn = new GridViewerColumn(viewer, gridColumn);
		viewerColumn.setLabelProvider(cells.labelProvider(cellText, column, false));
		if (!column.isLabel()) {
			viewerColumn.setEditingSupport(cells.editing(viewer, column));
		}
	}

	/**
	 * Shows the objects in an owner's list, or nothing if the owner is
	 * {@code null}. Headers name the reference's type's features.
	 */
	public void setInput(EObject owner, EReference reference) {
		rows.setInput(owner, reference);
		if (owner != null) {
			for (int i = 0; i < columns.size(); i++) {
				gridColumns.get(i).setText(getHeader(columns.get(i), reference.getEReferenceType()));
			}
		}
		viewer.setInput(rows.getViewerInput());
	}

	/** The list's owner, or {@code null}. */
	public EObject getOwner() {
		return rows.getOwner();
	}

	/** The list shown, or {@code null}. */
	public EReference getReference() {
		return rows.getReference();
	}

	public GridTableViewer getViewer() {
		return viewer;
	}

	/** The grid widget. */
	public Grid getGrid() {
		return viewer.getGrid();
	}

	public List<Column> getColumns() {
		return columns;
	}

	public List<ColumnGroup> getGroups() {
		return groups;
	}

	/** The header widget of a column. */
	public GridColumn getGridColumn(Column column) {
		return gridColumns.get(indexOf(column));
	}

	/** The header widget of a group, or of the grid's group with the same header. */
	public GridColumnGroup getGridColumnGroup(ColumnGroup group) {
		GridColumnGroup gridGroup = gridGroups.get(group.header());
		if (gridGroup == null) {
			throw new IllegalArgumentException("Not a group of this grid: " + group.header());
		}
		return gridGroup;
	}

	/** Whether a group shows all its columns, rather than only its summary columns. */
	public boolean isExpanded(ColumnGroup group) {
		return getGridColumnGroup(group).getExpanded();
	}

	/** Shows all a group's columns, or only its summary columns, as its toggle does. */
	public void setExpanded(ColumnGroup group, boolean expanded) {
		GridColumnGroup gridGroup = getGridColumnGroup(group);
		if (gridGroup.getExpanded() != expanded) {
			gridGroup.setExpanded(expanded);
			autoPack();
			viewer.getGrid().redraw();
		}
	}

	/**
	 * Gives the grid a context menu whose New Child adds to the list when
	 * nothing is selected, and whose New Sibling adds next to a selected row.
	 */
	public MenuManager hookContextMenu(EditorContextMenu menu) {
		menu.setEmptySelectionTarget(() -> cells.getListNode(rows.getOwner(), rows.getReference()))
				.setChildFilter(parameter -> parameter.getFeature() == rows.getReference());
		return ColumnMenu.addTo(menu.hook(viewer), viewer, new ColumnMenu.Headers() {
			@Override
			public String getText(int column) {
				return gridColumns.get(column).getText();
			}

			@Override
			public int[] getOrder() {
				return viewer.getGrid().getColumnOrder();
			}

			@Override
			public void setOrder(int[] order) {
				viewer.getGrid().setColumnOrder(order);
			}

			@Override
			public int getWidth(int column) {
				return gridColumns.get(column).getWidth();
			}

			@Override
			public void setWidth(int column, int width) {
				gridColumns.get(column).setWidth(width);
			}

			@Override
			public void sort(int column) {
				sortBy(columns.get(column));
			}

			@Override
			public boolean canSwap(int column, int other) {
				return gridColumns.get(column).getColumnGroup() == gridColumns.get(other).getColumnGroup();
			}

			@Override
			public boolean isShown(int column) {
				return gridColumns.get(column).isVisible();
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
			return ModelGrid.this.getText(column, row);
		}

		@Override
		public Image getImage(Column column, Object row) {
			return cells.getImage(column, row);
		}
	};

	// Fitting the columns

	/**
	 * Fits every column to its header and cells, or gives it the width it declares,
	 * including those the user resized, and goes on fitting them as the model changes.
	 */
	public void packColumns() {
		sized.clear();
		autoPack();
	}

	/**
	 * Fits the columns the user hasn't resized to their headers and cells, or gives
	 * them the widths they declare, and
	 * widens a group's last shown column if its header needs more room.
	 */
	private void autoPack() {
		Grid grid = viewer.getGrid();
		if (grid.isDisposed() || gridColumns.size() < columns.size()) {
			return;
		}
		for (int i = 0; i < columns.size(); i++) {
			Column column = columns.get(i);
			if (!sized.contains(column)) {
				if (column.width() > 0) {
					gridColumns.get(i).setWidth(column.width());
				} else {
					gridColumns.get(i).pack();
				}
			}
		}
		GC gc = new GC(grid);
		try {
			for (GridColumnGroup gridGroup : gridGroups.values()) {
				fitHeader(gc, gridGroup);
			}
		} finally {
			gc.dispose();
		}
	}

	private void fitHeader(GC gc, GridColumnGroup gridGroup) {
		int needed = gridGroup.getHeaderRenderer().computeSize(gc, SWT.DEFAULT, SWT.DEFAULT, gridGroup).x
				+ TOGGLE_WIDTH;
		int width = 0;
		GridColumn last = null;
		for (GridColumn gridColumn : gridGroup.getColumns()) {
			if (gridColumn.isVisible()) {
				width += gridColumn.getWidth();
				last = gridColumn;
			}
		}
		if (last != null && width < needed && !sized.contains(columns.get(gridColumns.indexOf(last)))) {
			last.setWidth(last.getWidth() + needed - width);
		}
	}

	// Following the model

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
		for (GridColumn gridColumn : gridColumns) {
			gridColumn.setSort(SWT.NONE);
		}
		if (sortOrder.isEmpty()) {
			viewer.setComparator(null);
			return;
		}
		SortKey top = sortOrder.get(0);
		getGridColumn(top.column()).setSort(top.ascending() ? SWT.UP : SWT.DOWN);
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
			throw new IllegalArgumentException("Not a column of this grid: " + column.id());
		}
		return index;
	}

	// Saving the layout

	/**
	 * Saves the widths of the columns the user resized, the columns' order,
	 * the sort order and which groups are expanded.
	 */
	public void saveState(IDialogSettings settings) {
		List<String> widths = new ArrayList<>();
		for (int i = 0; i < columns.size(); i++) {
			if (sized.contains(columns.get(i))) {
				widths.add(columns.get(i).id() + ":" + gridColumns.get(i).getWidth());
			}
		}
		settings.put(WIDTHS, widths.toArray(String[]::new));
		settings.put(ORDER, Arrays.stream(viewer.getGrid().getColumnOrder()).mapToObj(i -> columns.get(i).id())
				.toArray(String[]::new));
		settings.put(SORT, Cells.sortState(sortOrder));
		settings.put(EXPANDED, groups.stream().map(group -> group.header() + ":" + isExpanded(group))
				.toArray(String[]::new));
	}

	/**
	 * Restores what {@link #saveState} saved, ignoring columns and groups the
	 * grid no longer has. Restored widths are kept rather than fitted.
	 */
	public void restoreState(IDialogSettings settings) {
		String[] expanded = settings.getArray(EXPANDED);
		if (expanded != null) {
			for (String entry : expanded) {
				int colon = entry.lastIndexOf(':');
				String header = entry.substring(0, Math.max(colon, 0));
				groups.stream().filter(group -> group.header().equals(header)).findFirst()
						.ifPresent(group -> setExpanded(group, entry.endsWith(":true")));
			}
		}
		String[] widths = settings.getArray(WIDTHS);
		if (widths != null) {
			Cells.parseWidths(widths, this::byId).forEach((column, width) -> {
				sized.add(column);
				getGridColumn(column).setWidth(width);
			});
		}
		String[] ids = settings.getArray(ORDER);
		if (ids != null) {
			try {
				viewer.getGrid().setColumnOrder(Cells.parseOrder(ids, columns, this::byId));
			} catch (IllegalArgumentException e) {
				// A group's columns are no longer together: keep the order they were created in.
			}
		}
		String[] sort = settings.getArray(SORT);
		if (sort != null) {
			setSortOrder(Cells.parseSortState(sort, this::byId));
		}
		viewer.getGrid().redraw();
	}

	private Column byId(String id) {
		return columns.stream().filter(column -> column.id().equals(id)).findFirst().orElse(null);
	}
}
