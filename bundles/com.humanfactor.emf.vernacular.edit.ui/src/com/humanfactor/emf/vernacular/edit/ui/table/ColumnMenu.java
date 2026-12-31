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

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.osgi.util.NLS;

import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

/**
 * The Column submenu of a table's context menu: does for the column of the cell
 * with the focus what clicking and dragging its header does, since keys don't
 * reach a table's headers.
 */
final class ColumnMenu {

	/** How much Widen and Narrow change a column's width, and the least that is left. */
	static final int STEP = 20;

	/** A table's columns, by their index as they were made. */
	interface Headers {
		String getText(int column);

		/** The columns' indexes from left to right. */
		int[] getOrder();

		void setOrder(int[] order);

		int getWidth(int column);

		void setWidth(int column, int width);

		void sort(int column);

		/** Whether two columns next to each other can change places. */
		default boolean canSwap(int column, int other) {
			return true;
		}

		default boolean isShown(int column) {
			return true;
		}
	}

	private ColumnMenu() {
	}

	/** Adds the submenu whenever a context menu shows, after {@link EditorContextMenu}'s own entries. */
	static MenuManager addTo(MenuManager manager, ColumnViewer viewer, Headers headers) {
		manager.addMenuListener(menu -> {
			int[] order = headers.getOrder();
			if (order.length > 0) {
				menu.appendToGroup(EditorContextMenu.GROUP_ADDITIONS, create(headers, focused(viewer, order)));
			}
		});
		return manager;
	}

	/** The column of the cell with the focus, or else the first. */
	private static int focused(ColumnViewer viewer, int[] order) {
		ViewerCell cell = viewer.getColumnViewerEditor() == null ? null
				: viewer.getColumnViewerEditor().getFocusCell();
		return cell == null || cell.getColumnIndex() >= order.length ? order[0] : cell.getColumnIndex();
	}

	private static MenuManager create(Headers headers, int column) {
		String name = headers.getText(column).replace("&", "&&");
		MenuManager menu = new MenuManager(NLS.bind(Messages.ColumnMenu_column, name));
		menu.add(action(NLS.bind(Messages.ColumnMenu_sortBy, name), true, () -> headers.sort(column)));
		int left = neighbor(headers, column, -1);
		int right = neighbor(headers, column, 1);
		menu.add(action(Messages.ColumnMenu_moveLeft, left >= 0, () -> swap(headers, column, left)));
		menu.add(action(Messages.ColumnMenu_moveRight, right >= 0, () -> swap(headers, column, right)));
		int width = headers.getWidth(column);
		menu.add(action(Messages.ColumnMenu_widen, true, () -> headers.setWidth(column, width + STEP)));
		menu.add(action(Messages.ColumnMenu_narrow, width > STEP, () -> headers.setWidth(column, Math.max(STEP,
				width - STEP))));
		return menu;
	}

	private static Action action(String text, boolean enabled, Runnable run) {
		Action action = new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
		action.setEnabled(enabled);
		return action;
	}

	/** The next column shown to the left (-1) or right (1) that a column can change places with, or -1. */
	private static int neighbor(Headers headers, int column, int by) {
		int[] order = headers.getOrder();
		for (int i = indexOf(order, column) + by; i >= 0 && i < order.length; i += by) {
			if (headers.isShown(order[i])) {
				return headers.canSwap(column, order[i]) ? order[i] : -1;
			}
		}
		return -1;
	}

	private static void swap(Headers headers, int column, int other) {
		int[] order = headers.getOrder();
		int from = indexOf(order, column);
		int to = indexOf(order, other);
		order[from] = other;
		order[to] = column;
		headers.setOrder(order);
	}

	private static int indexOf(int[] order, int column) {
		for (int i = 0; i < order.length; i++) {
			if (order[i] == column) {
				return i;
			}
		}
		return -1;
	}
}
