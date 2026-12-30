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

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;

import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/** One icon at 16, 32 and 48 pixels, and disabled, on a light and on a dark background. */
final class IconSizes {

	private static final int[] SIZES = { 16, 32, 48 };
	private static final int GAP = 12;
	/** The backgrounds of trees in the light and dark themes. */
	private static final Color LIGHT = new Color(255, 255, 255);
	private static final Color DARK = new Color(47, 47, 47);

	private final Canvas canvas;
	private final SvgImages images;
	private String drawing;
	private String disabled;

	IconSizes(Composite parent, SvgImages images) {
		this.images = images;
		canvas = new Canvas(parent, SWT.BORDER | SWT.DOUBLE_BUFFERED);
		ControlNames.set(canvas, "The selected icon in each size, on light and dark");
		canvas.setToolTipText("At 16, 32 and 48 pixels, and disabled at 16");
		canvas.addListener(SWT.Paint, this::paint);
	}

	Canvas getControl() {
		return canvas;
	}

	/** Shows an icon, and how it looks disabled if there is a drawing for that, or nothing for {@code null}. */
	void show(String newDrawing, String newDisabled) {
		drawing = newDrawing;
		disabled = newDisabled;
		canvas.redraw();
	}

	private void paint(Event e) {
		Rectangle area = canvas.getClientArea();
		int half = area.height / 2;
		paint(e.gc, LIGHT, new Rectangle(0, 0, area.width, half));
		paint(e.gc, DARK, new Rectangle(0, half, area.width, area.height - half));
	}

	private void paint(GC gc, Color background, Rectangle area) {
		gc.setBackground(background);
		gc.fillRectangle(area);
		if (drawing == null) {
			return;
		}
		int x = GAP;
		int middle = area.y + area.height / 2;
		for (int size : SIZES) {
			draw(gc, images.get(drawing, size), x, middle - size / 2);
			x += size + GAP;
		}
		draw(gc, images.get(disabled, SIZES[0]), x, middle - SIZES[0] / 2);
	}

	private static void draw(GC gc, Image image, int x, int y) {
		if (image != null) {
			gc.drawImage(image, x, y);
		}
	}
}
