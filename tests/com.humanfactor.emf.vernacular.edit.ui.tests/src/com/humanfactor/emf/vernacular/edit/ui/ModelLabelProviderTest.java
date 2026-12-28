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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreePath;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.ViewerRow;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Widget;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModelLabelProviderTest {

	private static final Color RED = new Color(255, 0, 0);

	private Shell shell;
	private TreeViewer viewer;
	private Color color;

	@BeforeEach
	void open() {
		shell = new Shell(Display.getDefault());
		viewer = new TreeViewer(shell, SWT.NONE);
	}

	@AfterEach
	void close() {
		shell.dispose();
	}

	@Test
	void onlyColorsThatChangedAreSet() {
		ModelLabelProvider labels = new ModelLabelProvider(new ReflectiveItemProviderAdapterFactory(), viewer) {
			@Override
			public StyledString getStyledText(Object element) {
				return new StyledString("a row");
			}

			@Override
			public Color getForeground(Object element) {
				return color;
			}

			@Override
			public Color getBackground(Object element) {
				return color;
			}
		};
		Row row = new Row();
		labels.update(row.getCell(0));
		assertEquals("a row", row.text);
		assertEquals(List.of(), row.set, "it has no colors, and is given none");

		color = RED;
		labels.update(row.getCell(0));
		assertEquals(List.of("foreground " + RED, "background " + RED), row.set);
		labels.update(row.getCell(0));
		assertEquals(2, row.set.size(), "they are the same");

		row.set.clear();
		color = null;
		labels.update(row.getCell(0));
		assertEquals(List.of("foreground null", "background null"), row.set, "back to the tree's own");
		labels.update(row.getCell(0));
		assertEquals(2, row.set.size());
	}

	/** A row that remembers which colors it was given. */
	private class Row extends ViewerRow {

		private final List<String> set = new ArrayList<>();
		private String text = "";
		private Color foreground;
		private Color background;

		@Override
		public Rectangle getBounds(int column) {
			return getBounds();
		}

		@Override
		public Rectangle getBounds() {
			return new Rectangle(0, 0, 0, 0);
		}

		@Override
		public Widget getItem() {
			return viewer.getTree();
		}

		@Override
		public int getColumnCount() {
			return 0;
		}

		@Override
		public Image getImage(int column) {
			return null;
		}

		@Override
		public void setImage(int column, Image image) {
			// Not looked at.
		}

		@Override
		public String getText(int column) {
			return text;
		}

		@Override
		public void setText(int column, String value) {
			text = value;
		}

		@Override
		public Color getBackground(int column) {
			return background != null ? background : getControl().getBackground();
		}

		@Override
		public void setBackground(int column, Color value) {
			background = value;
			set.add("background " + value);
		}

		@Override
		public Color getForeground(int column) {
			return foreground != null ? foreground : getControl().getForeground();
		}

		@Override
		public void setForeground(int column, Color value) {
			foreground = value;
			set.add("foreground " + value);
		}

		@Override
		public Font getFont(int column) {
			return null;
		}

		@Override
		public void setFont(int column, Font font) {
			// Not looked at.
		}

		@Override
		public Control getControl() {
			return viewer.getTree();
		}

		@Override
		public ViewerRow getNeighbor(int direction, boolean sameLevel) {
			return null;
		}

		@Override
		public TreePath getTreePath() {
			return TreePath.EMPTY;
		}

		@Override
		public Object clone() {
			return this;
		}

		@Override
		public Object getElement() {
			return EcorePackage.Literals.EOBJECT;
		}
	}
}
