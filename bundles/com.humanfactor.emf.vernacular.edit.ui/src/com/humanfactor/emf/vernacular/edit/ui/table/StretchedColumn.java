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

import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;

/**
 * Tells of a last column that the platform made wider. GTK has it fill the rest
 * of the table, which looks the same as the user giving it a width.
 */
public final class StretchedColumn {

	/** Rounding, and a border that some themes count in. */
	private static final int NEARLY = 2;

	private StretchedColumn() {
	}

	/** Whether a column is the last one shown, and reaches just to the table's edge. */
	public static boolean is(Table table, int index) {
		int total = 0;
		for (TableColumn column : table.getColumns()) {
			total += column.getWidth();
		}
		return is(table.getColumnOrder(), index, total, table.getClientArea().width);
	}

	/** Whether a column is the last one shown, and reaches just to the tree's edge. */
	public static boolean is(Tree tree, int index) {
		int total = 0;
		for (TreeColumn column : tree.getColumns()) {
			total += column.getWidth();
		}
		return is(tree.getColumnOrder(), index, total, tree.getClientArea().width);
	}

	private static boolean is(int[] order, int index, int total, int available) {
		return order.length > 0 && order[order.length - 1] == index && Math.abs(total - available) <= NEARLY;
	}
}
