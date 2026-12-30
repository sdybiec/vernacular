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

import java.util.function.Consumer;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Scale;

import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.icons.Hsl;

/**
 * Changes a color by its hue, saturation and lightness. The swatch follows a
 * slider as it moves, and the color is given once it rests, so that a drag is
 * one change to undo.
 */
final class HslSliders {

	/** How long a slider rests before the change is made, in milliseconds. */
	private static final int REST = 400;

	private final Composite area;
	private final Canvas swatch;
	private final Slider hue;
	private final Slider saturation;
	private final Slider lightness;
	private final Consumer<String> changed;
	private final Runnable give = this::give;
	private Object of;
	private String value;
	private boolean moving;

	/** @param changed given the new color, as {@code #rrggbb} */
	HslSliders(Composite parent, Consumer<String> changed) {
		this.changed = changed;
		area = new Composite(parent, SWT.NONE);
		GridLayoutFactory.swtDefaults().margins(8, 6).numColumns(4).applyTo(area);
		swatch = new Canvas(area, SWT.BORDER);
		ControlNames.set(swatch, () -> value == null ? "Color" : "Color " + (moving ? chosen().toColor() : value));
		GridDataFactory.fillDefaults().hint(56, 56).span(1, 3).align(SWT.CENTER, SWT.CENTER).applyTo(swatch);
		hue = new Slider("Hue:", 360, "°");
		saturation = new Slider("Saturation:", 100, "%");
		lightness = new Slider("Lightness:", 100, "%");
	}

	Control getControl() {
		return area;
	}

	/**
	 * Shows a color, or nothing for {@code null}.
	 *
	 * @param newOf what it is the color of: while a slider moves, that keeps the color it has
	 */
	void show(String newValue, Object newOf) {
		if (moving && newOf == of) {
			return;
		}
		if (moving) {
			// The color it was of is no longer selected, so the change can't be given anymore.
			stop();
		}
		of = newOf;
		value = newValue;
		// A gray has no hue, and a color has many places that round to it, so sliders that show it already stay.
		if (value != null && !value.equalsIgnoreCase(chosen().toColor())) {
			Hsl hsl = Hsl.of(value);
			if (hsl.saturation() > 0) {
				hue.set(hsl.hue());
			}
			saturation.set(100 * hsl.saturation());
			lightness.set(100 * hsl.lightness());
		}
		for (Slider slider : new Slider[] { hue, saturation, lightness }) {
			slider.scale.setEnabled(value != null);
			slider.showValue();
		}
		paint(value);
	}

	private Hsl chosen() {
		return new Hsl(hue.get(), saturation.get() / 100.0, lightness.get() / 100.0);
	}

	private void moved() {
		moving = true;
		paint(chosen().toColor());
		area.getDisplay().timerExec(REST, give);
	}

	private void stop() {
		moving = false;
		area.getDisplay().timerExec(-1, give);
	}

	private void give() {
		if (area.isDisposed() || !moving) {
			return;
		}
		stop();
		String color = chosen().toColor();
		if (!color.equalsIgnoreCase(value)) {
			value = color;
			changed.accept(color);
		}
	}

	private void paint(String color) {
		swatch.setBackground(color == null ? null : new Color(Swatches.rgb(color)));
		swatch.setToolTipText(color);
	}

	private final class Slider {

		private final Scale scale;
		private final Label number;
		private final String unit;

		Slider(String text, int most, String unit) {
			this.unit = unit;
			new Label(area, SWT.NONE).setText(text);
			scale = new Scale(area, SWT.HORIZONTAL);
			scale.setMaximum(most);
			scale.setPageIncrement(most / 10);
			GridDataFactory.fillDefaults().grab(true, false).hint(120, SWT.DEFAULT).applyTo(scale);
			number = new Label(area, SWT.RIGHT);
			GridDataFactory.fillDefaults().hint(40, SWT.DEFAULT).align(SWT.FILL, SWT.CENTER).applyTo(number);
			scale.addListener(SWT.Selection, e -> {
				showValue();
				moved();
			});
			scale.addListener(SWT.FocusOut, e -> give());
		}

		int get() {
			return scale.getSelection();
		}

		void set(double value) {
			scale.setSelection((int) Math.round(value));
		}

		void showValue() {
			number.setText(value == null ? "" : get() + unit);
		}
	}
}
