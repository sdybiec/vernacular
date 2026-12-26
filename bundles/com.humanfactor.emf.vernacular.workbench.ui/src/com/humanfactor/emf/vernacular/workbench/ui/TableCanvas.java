/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.List;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;

import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTreeTable;
import com.humanfactor.emf.vernacular.edit.ui.table.StretchedColumn;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;

/**
 * The table or tree-table being arranged: the application's own, with its headers
 * telling which column was clicked, moved or made wider.
 */
final class TableCanvas {

	/** What the user did to the table. */
	interface Changes {

		void selected(Column column);

		void moved(Column column, Column beside, boolean before);

		void resized(Column column, int width);
	}

	/** A list to show, and its owner. */
	record Rows(EObject owner, EReference list) {
	}

	/** Where something dropped goes. */
	record Gap(Column beside, boolean before) {
	}

	/** How long a header keeps still before what was done to it counts, in milliseconds: each step of a drag tells. */
	private static final int STILL = 250;

	private final Composite area;
	private final Changes changes;
	private final Consumer<Composite> created;
	private final Runnable reader = this::readHeaders;

	private Composite control;
	/** What the table shows, to tell whether it still does. */
	private List<Object> about = List.of();
	private boolean empty;
	/** The file's columns, in the order of the table's own. */
	private List<Column> columns = List.of();
	private List<com.humanfactor.emf.vernacular.edit.ui.table.Column> live = List.of();
	private int[] widths = new int[0];
	/** Whether the table was laid out since its headers were read, which may change how wide the last one is. */
	private boolean laidOut;
	private Column selected;
	private Column insertion;
	private boolean insertBefore;

	/** @param created given each table made, such as to let things be dropped on it */
	TableCanvas(Composite area, Changes changes, Consumer<Composite> created) {
		this.area = area;
		this.changes = changes;
		this.created = created;
	}

	/** Shows a table of a list, or only its headers if that is {@code null}. */
	void showTable(ApplicationPreview preview, EClass rowType, Rows rows, List<Column> newColumns,
			List<com.humanfactor.emf.vernacular.edit.ui.table.Column> newLive) {
		empty = rows == null;
		if (shows(List.of(preview, rowType, rows == null ? "" : rows), newColumns, newLive)) {
			return;
		}
		ModelTable table = new ModelTable(area, preview.getEditingDomain(), preview.getLabelAdapterFactory(), newLive) {
			@Override
			public void sortBy(com.humanfactor.emf.vernacular.edit.ui.table.Column column) {
				clicked(getColumns().indexOf(column));
			}

			@Override
			public void setInput(EObject owner, EReference reference) {
				super.setInput(owner, reference);
				if (owner == null) {
					getColumns().forEach(column -> getTableColumn(column).setText(getHeader(column, rowType)));
				}
			}
		};
		table.setInput(rows == null ? null : rows.owner(), rows == null ? null : rows.list());
		show(table.getViewer().getTable());
	}

	/** Shows a tree-table of what is below an object, or only its headers if that is {@code null}. */
	void showTree(ApplicationPreview preview, EObject root, List<Column> newColumns,
			List<com.humanfactor.emf.vernacular.edit.ui.table.Column> newLive) {
		empty = root == null;
		if (newLive.isEmpty()) {
			clear();
			return;
		}
		if (shows(List.of(preview, root == null ? "" : root), newColumns, newLive)) {
			return;
		}
		ModelTreeTable tree = new ModelTreeTable(area, preview.getEditingDomain(), preview.getLabelAdapterFactory(), newLive) {
			@Override
			public void sortBy(com.humanfactor.emf.vernacular.edit.ui.table.Column column) {
				clicked(getColumns().indexOf(column));
			}
		};
		tree.setInput(root);
		tree.getViewer().expandToLevel(2);
		show(tree.getViewer().getTree());
	}

	/**
	 * Whether the table shows this as it is, which it does after the user has moved
	 * or widened a header. If not, clears it.
	 */
	private boolean shows(List<Object> newAbout, List<Column> newColumns,
			List<com.humanfactor.emf.vernacular.edit.ui.table.Column> newLive) {
		boolean same = control != null && newAbout.equals(about) && newColumns.equals(columns) && isInOrder();
		if (same) {
			for (int i = 0; i < newLive.size(); i++) {
				var each = newLive.get(i);
				boolean onlyWider = each.withWidth(0).equals(live.get(i).withWidth(0)) && each.width() == width(i);
				same &= each.equals(live.get(i)) && width(i) == widths[i] || onlyWider;
			}
		}
		if (!same) {
			clear();
		}
		about = newAbout;
		columns = newColumns;
		live = newLive;
		readWidths();
		return same;
	}

	private void show(Composite newControl) {
		control = newControl;
		readWidths();
		for (Item header : headers()) {
			header.addListener(SWT.Move, this::headerChanged);
			header.addListener(SWT.Resize, this::headerChanged);
		}
		control.addListener(SWT.Resize, event -> laidOut = true);
		control.addListener(SWT.MouseDown, event -> {
			Gap at = gapAt(event.x);
			if (at != null) {
				changes.selected(at.beside());
			}
		});
		control.addListener(SWT.EraseItem, this::erase);
		control.addListener(SWT.PaintItem, this::paint);
		created.accept(control);
		area.layout(true, true);
	}

	void clear() {
		if (control != null && !control.isDisposed()) {
			control.getDisplay().timerExec(-1, reader);
			control.dispose();
		}
		control = null;
		about = List.of();
		columns = List.of();
		live = List.of();
		insertion = null;
	}

	/** The table or tree, or {@code null}. */
	Composite getControl() {
		return control;
	}

	/** Whether there are no rows because there is nothing to list. */
	boolean isEmpty() {
		return empty;
	}

	boolean draws(Column column) {
		return columns.contains(column);
	}

	// --- headers

	private Item[] headers() {
		return control instanceof Table table ? table.getColumns() : ((Tree) control).getColumns();
	}

	private int[] order() {
		return control instanceof Table table ? table.getColumnOrder() : ((Tree) control).getColumnOrder();
	}

	private int width(int index) {
		Item header = headers()[index];
		return header instanceof TableColumn column ? column.getWidth() : ((TreeColumn) header).getWidth();
	}

	private boolean isStretched(int index) {
		return control instanceof Table table ? StretchedColumn.is(table, index) : StretchedColumn.is((Tree) control, index);
	}

	private boolean isInOrder() {
		int[] order = order();
		for (int i = 0; i < order.length; i++) {
			if (order[i] != i) {
				return false;
			}
		}
		return true;
	}

	private void readWidths() {
		widths = new int[control == null ? 0 : columns.size()];
		for (int i = 0; i < widths.length; i++) {
			widths[i] = width(i);
		}
	}

	private void clicked(int index) {
		changes.selected(columns.get(index));
	}

	private void headerChanged(Event event) {
		event.display.timerExec(STILL, reader);
	}

	/** Tells of a header that the user moved or made wider. */
	private void readHeaders() {
		if (control == null || control.isDisposed()) {
			return;
		}
		int[] order = order();
		for (int i = 0; i < order.length; i++) {
			if (order[i] != i) {
				// Everything before is where it was: either this one came here, or the one that was here left.
				boolean came = i + 1 < order.length && order[i + 1] == i;
				if (came) {
					changes.moved(columns.get(order[i]), columns.get(i), true);
				} else {
					int to = i;
					while (order[to] != i) {
						to++;
					}
					changes.moved(columns.get(i), columns.get(order[to - 1]), false);
				}
				return;
			}
		}
		int last = order.length - 1;
		if (last >= 0 && (laidOut || isStretched(last))) {
			widths[last] = width(last);
		}
		laidOut = false;
		for (int i = 0; i < widths.length; i++) {
			if (width(i) != widths[i]) {
				changes.resized(columns.get(i), width(i));
				return;
			}
		}
	}

	// --- where columns are

	/** Where a column starts, in the control, scrolled as it is. */
	private int left(Column column) {
		ScrollBar bar = control.getHorizontalBar();
		int x = bar == null || !bar.isVisible() ? 0 : -bar.getSelection();
		for (int each : order()) {
			if (columns.get(each) == column) {
				return x;
			}
			x += width(each);
		}
		return x;
	}

	/** The column at a point, and whether that is nearer to its left; beyond the last, it is the last. */
	Gap gapAt(int x) {
		if (control == null || columns.isEmpty()) {
			return null;
		}
		Column last = null;
		for (int each : order()) {
			last = columns.get(each);
			int left = left(last);
			if (x < left + width(each)) {
				return new Gap(last, x < left + width(each) / 2);
			}
		}
		return new Gap(last, false);
	}

	void select(Column column) {
		selected = column;
		redraw();
	}

	/** Shows where something dragged would go, or nowhere for {@code null}. */
	void showInsertion(Column beside, boolean before) {
		if (beside != insertion || before != insertBefore) {
			insertion = beside;
			insertBefore = before;
			redraw();
		}
	}

	private void redraw() {
		if (control != null && !control.isDisposed()) {
			control.redraw();
		}
	}

	/** Tints the cells of the column selected. */
	private void erase(Event event) {
		if (columns.get(event.index) == selected) {
			Color before = event.gc.getBackground();
			event.gc.setBackground(control.getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION));
			event.gc.setAlpha(40);
			event.gc.fillRectangle(event.x, event.y, event.width, event.height);
			event.gc.setAlpha(255);
			event.gc.setBackground(before);
		}
	}

	/** Draws a line in the cells beside which something dragged would go. */
	private void paint(Event event) {
		if (columns.get(event.index) == insertion) {
			Rectangle cell = event.item instanceof TableItem item ? item.getBounds(event.index)
					: ((TreeItem) event.item).getBounds(event.index);
			int x = left(insertion) + (insertBefore ? 0 : width(event.index) - 3);
			event.gc.setBackground(control.getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION));
			event.gc.fillRectangle(x, cell.y, 3, cell.height);
		}
	}
}
