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
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryContentProvider;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.FocusCellOwnerDrawHighlighter;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.jface.viewers.TreeViewerEditor;
import org.eclipse.jface.viewers.TreeViewerFocusCellManager;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.ModelTreeViewer;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable.SortKey;

/**
 * A tree with columns: everything below one object of a model, as the
 * navigator shows it, with a column per {@link Column} beside it.
 * <ul>
 * <li>Rows are objects of many classes, so a column shows each row's feature
 * of its name, and is blank for rows without one. Group nodes show only their
 * labels.</li>
 * <li>Cells are edited as in a {@link ModelTable}, with the property sheet's
 * editors, and each change is an undoable command.</li>
 * <li>Clicking a header sorts each object's children by that column.</li>
 * <li>The tree follows the model: added, removed and changed objects show at
 * once, and expanded rows stay expanded.</li>
 * </ul>
 * {@link TableColumns#getTreeColumns(EClass)} gives the columns for a root's
 * class.
 */
public class ModelTreeTable {

	/** The label column's header. */
	public static final String LABEL_HEADER = Messages.ModelTreeTable_element;

	private static final String WIDTHS = "widths";
	private static final String SORT = "sort";
	private static final String ORDER = "order";

	private final Cells cells;
	private List<Column> columns;
	private final TreeViewer viewer;
	private final List<TreeColumn> treeColumns = new ArrayList<>();
	private final List<SortKey> sortOrder = new ArrayList<>();
	private final AdapterFactoryContentProvider contentProvider;
	private EObject root;
	private ValueEditors editors;

	private final Cells.CellText cellText = new Cells.CellText() {
		@Override
		public String getText(Column column, Object row) {
			return ModelTreeTable.this.getText(column, row);
		}

		@Override
		public Image getImage(Column column, Object row) {
			return cells.getImage(column, row);
		}
	};

	/** Watches everything below the root. */
	private final EContentAdapter modelListener = new EContentAdapter() {
		@Override
		public void notifyChanged(Notification notification) {
			super.notifyChanged(notification);
			if (!notification.isTouch()) {
				modelChanged(notification);
			}
		}
	};

	/**
	 * Creates the tree, empty until {@link #setInput} is called.
	 *
	 * @param adapterFactory the item providers for children, labels, icons and
	 *                       cell editors, usually the editing domain's
	 */
	public ModelTreeTable(Composite parent, EditingDomain domain, AdapterFactory adapterFactory, List<Column> columns) {
		this.editors = ValueEditors.of(domain);
		this.cells = new Cells(domain, adapterFactory, this::getValueEditors);
		this.columns = List.copyOf(columns);
		if (this.columns.isEmpty()) {
			throw new IllegalArgumentException("A tree table needs a column");
		}
		viewer = new ModelTreeViewer(parent, SWT.BORDER | SWT.MULTI | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		Tree tree = viewer.getTree();
		cells.showIn(viewer);
		tree.setHeaderVisible(true);
		tree.setLinesVisible(true);
		// The model listener refreshes the tree as soon as anything changes; the item providers need not.
		contentProvider = new AdapterFactoryContentProvider(adapterFactory) {
			@Override
			public void notifyChanged(Notification notification) {
			}
		};
		viewer.setContentProvider(contentProvider);
		for (Column column : this.columns) {
			createColumn(column);
		}
		TreeViewerFocusCellManager focus = new TreeViewerFocusCellManager(viewer,
				new FocusCellOwnerDrawHighlighter(viewer));
		TreeViewerEditor.create(viewer, focus, Cells.activation(viewer),
				ColumnViewerEditor.TABBING_HORIZONTAL | ColumnViewerEditor.TABBING_MOVE_TO_ROW_NEIGHBOR
						| ColumnViewerEditor.TABBING_VERTICAL | ColumnViewerEditor.KEYBOARD_ACTIVATION);
		Cells.name(tree, () -> root == null ? Messages.ModelTreeTable_contents : labels(adapterFactory, root));
		tree.addDisposeListener(e -> {
			unwatch();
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
		TreeViewerColumn viewerColumn = new TreeViewerColumn(viewer, SWT.NONE);
		TreeColumn treeColumn = viewerColumn.getColumn();
		treeColumn.setWidth(column.width() > 0 ? column.width() : column.isLabel() ? 240 : 120);
		treeColumn.setData(WIDTHS, treeColumn.getWidth());
		treeColumn.setMoveable(true);
		if (!treeColumns.isEmpty()) {
			// The first column holds the tree, which stays left-aligned.
			treeColumn.setAlignment(column.alignment());
		}
		treeColumn.setText(getHeader(column));
		treeColumn.addListener(SWT.Selection, e -> sortBy(column));
		treeColumns.add(treeColumn);
		viewerColumn.setLabelProvider(cells.labelProvider(cellText, column));
		if (!column.isLabel()) {
			viewerColumn.setEditingSupport(cells.editing(viewer, column));
		}
	}

	/** Shows everything below an object, or nothing if it is {@code null}. */
	public void setInput(EObject root) {
		unwatch();
		this.root = root;
		if (root != null) {
			root.eAdapters().add(modelListener);
		}
		viewer.setInput(root);
	}

	/** What screen readers call the table: the object's label. */
	private static String labels(AdapterFactory adapterFactory, EObject object) {
		return adapterFactory.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider labels
				? NLS.bind(Messages.ModelTreeTable_contentsOf, labels.getText(object))
				: Messages.ModelTreeTable_contents;
	}

	/** The object whose contents are shown, or {@code null}. */
	public EObject getRoot() {
		return root;
	}

	public TreeViewer getViewer() {
		return viewer;
	}

	/**
	 * Shows other columns from now on, such as after the model's files changed.
	 * Columns with the same ids keep the sort order, and any widths and order that
	 * the user gave them.
	 */
	public void setColumns(List<Column> newColumns) {
		if (newColumns.isEmpty()) {
			throw new IllegalArgumentException("A tree table needs a column");
		}
		DialogSettings state = new DialogSettings("columns");
		saveState(state);
		boolean moved = false;
		int[] shown = viewer.getTree().getColumnOrder();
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
			new ArrayList<>(treeColumns).forEach(TreeColumn::dispose);
			treeColumns.clear();
			columns = List.copyOf(newColumns);
			columns.forEach(this::createColumn);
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
	public TreeColumn getTreeColumn(Column column) {
		return treeColumns.get(indexOf(column));
	}

	/**
	 * Gives the tree a context menu whose New Child adds to the root when
	 * nothing is selected.
	 */
	public MenuManager hookContextMenu(EditorContextMenu menu) {
		menu.setEmptySelectionTarget(this::getRoot);
		return ColumnMenu.addTo(menu.hook(viewer), viewer, new ColumnMenu.Headers() {
			@Override
			public String getText(int column) {
				return treeColumns.get(column).getText();
			}

			@Override
			public int[] getOrder() {
				return viewer.getTree().getColumnOrder();
			}

			@Override
			public void setOrder(int[] order) {
				viewer.getTree().setColumnOrder(order);
			}

			@Override
			public int getWidth(int column) {
				return treeColumns.get(column).getWidth();
			}

			@Override
			public void setWidth(int column, int width) {
				treeColumns.get(column).setWidth(width);
			}

			@Override
			public void sort(int column) {
				sortBy(columns.get(column));
			}
		});
	}

	/**
	 * A column's header: {@link #LABEL_HEADER} for the label, or else the
	 * feature's display name.
	 */
	protected String getHeader(Column column) {
		if (column.isLabel()) {
			return LABEL_HEADER;
		}
		if (column.isComputed() || column.isPath()) {
			return cells.getHeader(column, null);
		}
		EStructuralFeature feature = column.feature();
		return cells.getHeader(feature, feature.getEContainingClass());
	}

	/**
	 * A cell's text: the label, or the row's feature of the column's name as
	 * the property sheet shows it, or nothing if it has none.
	 */
	public String getText(Column column, Object row) {
		return cells.getText(column, row);
	}

	// Following the model

	/**
	 * Refreshes the whole tree: an object's label can show in other rows'
	 * reference columns and in group nodes, and a change can move it among
	 * sorted siblings. Expanded rows stay expanded.
	 */
	private void modelChanged(Notification notification) {
		if (!viewer.getControl().isDisposed()) {
			keepingExpanded(viewer::refresh);
		}
	}

	/**
	 * Refreshes the tree and expands again what that collapsed: the viewer
	 * forgets which rows are expanded below one that moves among its siblings.
	 */
	private void keepingExpanded(Runnable refresh) {
		Object[] expanded = viewer.getExpandedElements();
		refresh.run();
		if (!new HashSet<>(Arrays.asList(viewer.getExpandedElements())).containsAll(Arrays.asList(expanded))) {
			viewer.setExpandedElements(expanded);
		}
	}

	private void unwatch() {
		if (root != null) {
			root.eAdapters().remove(modelListener);
		}
	}

	// Sorting

	/** Sorts by a column first, or reverses it if it already comes first, as a header click does. */
	public void sortBy(Column column) {
		indexOf(column);
		Cells.sortBy(sortOrder, column);
		applySort();
	}

	/** Sets the sort order, most significant first; empty for the model's own order. */
	public void setSortOrder(List<SortKey> order) {
		sortOrder.clear();
		for (SortKey key : order) {
			indexOf(key.column());
			if (sortOrder.size() < ModelTable.SORT_DEPTH) {
				sortOrder.add(key);
			}
		}
		applySort();
	}

	/** The sort order, most significant first; empty if rows are in the model's order. */
	public List<SortKey> getSortOrder() {
		return List.copyOf(sortOrder);
	}

	private void applySort() {
		keepingExpanded(this::sort);
	}

	private void sort() {
		Tree tree = viewer.getTree();
		if (sortOrder.isEmpty()) {
			viewer.setComparator(null);
			tree.setSortColumn(null);
			tree.setSortDirection(SWT.NONE);
			return;
		}
		SortKey top = sortOrder.get(0);
		tree.setSortColumn(getTreeColumn(top.column()));
		tree.setSortDirection(top.ascending() ? SWT.UP : SWT.DOWN);
		viewer.setComparator(new ViewerComparator() {
			@Override
			public int compare(Viewer v, Object a, Object b) {
				for (SortKey key : sortOrder) {
					int result = ModelTreeTable.this.compare(key.column(), a, b);
					if (result != 0) {
						return key.ascending() ? result : -result;
					}
				}
				return 0;
			}
		});
	}

	/**
	 * Compares two siblings by a column: values of the same comparable type by
	 * value, anything else by text. Empty values come first.
	 */
	protected int compare(Column column, Object a, Object b) {
		return cells.compare(column, a, b, cellText);
	}

	private int indexOf(Column column) {
		int index = columns.indexOf(column);
		if (index < 0) {
			throw new IllegalArgumentException("Not a column of this tree: " + column.id());
		}
		return index;
	}

	// Saving the layout

	/**
	 * Saves the widths that the user gave columns, the columns' order and the sort
	 * order. A column whose width is as declared goes on having the declared one.
	 */
	public void saveState(IDialogSettings settings) {
		List<String> widths = new ArrayList<>();
		for (int i = 0; i < columns.size(); i++) {
			int width = treeColumns.get(i).getWidth();
			if (!Integer.valueOf(width).equals(treeColumns.get(i).getData(WIDTHS))
					&& !StretchedColumn.is(viewer.getTree(), i)) {
				widths.add(columns.get(i).id() + ":" + width);
			}
		}
		settings.put(WIDTHS, widths.toArray(String[]::new));
		int[] order = viewer.getTree().getColumnOrder();
		String[] ids = new String[order.length];
		for (int i = 0; i < order.length; i++) {
			ids[i] = columns.get(order[i]).id();
		}
		settings.put(ORDER, ids);
		settings.put(SORT, sortOrder.stream().map(key -> key.column().id() + (key.ascending() ? ":up" : ":down"))
				.toArray(String[]::new));
	}

	/** Restores what {@link #saveState} saved, ignoring columns the tree no longer has. */
	public void restoreState(IDialogSettings settings) {
		String[] widths = settings.getArray(WIDTHS);
		if (widths != null) {
			for (String entry : widths) {
				int colon = entry.lastIndexOf(':');
				Column column = byId(entry.substring(0, Math.max(colon, 0)));
				if (column != null) {
					try {
						getTreeColumn(column).setWidth(Integer.parseInt(entry.substring(colon + 1)));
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
			viewer.getTree().setColumnOrder(order.stream().mapToInt(Integer::intValue).toArray());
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
