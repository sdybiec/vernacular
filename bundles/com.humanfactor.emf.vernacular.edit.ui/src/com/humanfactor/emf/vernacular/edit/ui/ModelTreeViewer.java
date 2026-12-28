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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.TreeItem;

/**
 * A tree viewer for a model's objects that stays quick with thousands of rows
 * open: every row has the same height, so they aren't each measured, a row is
 * found by its element without going through them all, and only rows with
 * others below them are asked whether they are expanded.
 */
public class ModelTreeViewer extends TreeViewer {

	/** With more rows out of place than this, the rows are refreshed instead of moved. */
	private static final int MOVED = 10;

	private boolean keepingSelection;

	/** @param style the tree's style; {@link SWT#VIRTUAL} is added to it */
	public ModelTreeViewer(Composite parent, int style) {
		// Rows are still made when their parent is expanded; what this gives is one height for all of them.
		super(parent, style | SWT.VIRTUAL);
		setUseHashlookup(true);
	}

	/** Each question costs GTK time in proportion to how far down the row is. */
	@Override
	protected boolean getExpanded(Item item) {
		return ((TreeItem) item).getItemCount() > 0 && super.getExpanded(item);
	}

	/**
	 * Runs updates of the tree that belong together, keeping the same objects
	 * selected. An object that one update takes from its place and another puts
	 * elsewhere is out of the tree in between, which selection listeners aren't
	 * told of.
	 */
	public void keepingSelection(Runnable updates) {
		if (keepingSelection || getControl().isDisposed()) {
			updates.run();
			return;
		}
		ISelection before = getSelection();
		List<?> selected = getStructuredSelection().toList();
		keepingSelection = true;
		try {
			updates.run();
		} finally {
			keepingSelection = false;
			if (!getStructuredSelection().toList().equals(selected)) {
				setSelectionToWidget(new ArrayList<>(selected), false);
				if (!getStructuredSelection().toList().equals(selected)) {
					handleInvalidSelection(before, getSelection());
				}
			}
		}
	}

	@Override
	protected void handleInvalidSelection(ISelection invalidSelection, ISelection newSelection) {
		if (!keepingSelection) {
			super.handleInvalidSelection(invalidSelection, newSelection);
		}
	}

	/**
	 * Has the rows below an element follow its children where only a few came,
	 * went or moved, touching no other row. A {@link #refresh(Object) refresh}
	 * sets every row between the place a child left and the one it went to.
	 *
	 * @return {@code false} if nothing was done, since more differ, or a row to
	 *         move is expanded: refresh the element instead
	 */
	public boolean followChildren(Object parent) {
		if (!(findItem(parent) instanceof TreeItem item) || getFilters().length > 0 || getComparator() != null) {
			return false;
		}
		List<Object> shown = new ArrayList<>();
		for (TreeItem row : item.getItems()) {
			if (row.getData() == null) {
				return false; // not opened yet
			}
			shown.add(row.getData());
		}
		Object[] children = getRawChildren(parent);
		if (shown.isEmpty() || children.length == 0) {
			return false;
		}
		List<Object> leave = new ArrayList<>();
		List<Integer> come = new ArrayList<>();
		int row = 0;
		int child = 0;
		while (row < shown.size() || child < children.length) {
			if (row < shown.size() && child < children.length && shown.get(row) == children[child]) {
				row++;
				child++;
			} else if (row < shown.size()
					&& (child == children.length || row + 1 < shown.size() && shown.get(row + 1) == children[child])) {
				leave.add(shown.get(row++));
			} else {
				come.add(child++);
			}
			if (leave.size() + come.size() > MOVED) {
				return false;
			}
		}
		if (leave.stream().anyMatch(this::getExpandedState)) {
			return false;
		}
		preservingSelection(() -> {
			if (!leave.isEmpty()) {
				remove(parent, leave.toArray());
			}
			for (int position : come) {
				insert(parent, children[position], position);
			}
		});
		return true;
	}
}
