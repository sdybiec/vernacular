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
import java.util.Locale;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;

import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.icons.Vision;

/** A palette's colors as people see them, in a row for each way of seeing. */
final class VisionChart {

	private static final int ROW = 24;
	private static final int GAP = 6;

	private final Canvas canvas;
	private List<String> colors = List.of();

	VisionChart(Composite parent) {
		canvas = new Canvas(parent, SWT.DOUBLE_BUFFERED) {
			@Override
			public Point computeSize(int width, int height, boolean changed) {
				return new Point(width == SWT.DEFAULT ? 240 : width, Vision.values().length * ROW + 2 * GAP);
			}
		};
		ControlNames.set(canvas, "The palette's colors as people with each kind of color blindness see them");
		canvas.setToolTipText("The colors as people with each kind of color blindness see them, and in grays");
		canvas.addListener(SWT.Paint, this::paint);
	}

	Control getControl() {
		return canvas;
	}

	/** @param newColors as {@code #rrggbb} */
	void show(List<String> newColors) {
		colors = List.copyOf(newColors);
		canvas.redraw();
	}

	private void paint(Event e) {
		GC gc = e.gc;
		int left = 0;
		for (Vision vision : Vision.values()) {
			left = Math.max(left, gc.textExtent(label(vision)).x);
		}
		left += 2 * GAP;
		int width = canvas.getClientArea().width - left - GAP;
		int text = gc.getFontMetrics().getHeight();
		int y = GAP;
		for (Vision vision : Vision.values()) {
			gc.drawText(label(vision), GAP, y + (ROW - text) / 2, true);
			for (int i = 0; i < colors.size(); i++) {
				int start = left + width * i / colors.size(), end = left + width * (i + 1) / colors.size();
				gc.setBackground(new Color(Swatches.rgb(vision.see(colors.get(i)))));
				gc.fillRectangle(start, y + 2, end - start, ROW - 4);
			}
			y += ROW;
		}
	}

	private static String label(Vision vision) {
		return vision.getLabel().substring(0, 1).toUpperCase(Locale.ROOT) + vision.getLabel().substring(1);
	}
}
