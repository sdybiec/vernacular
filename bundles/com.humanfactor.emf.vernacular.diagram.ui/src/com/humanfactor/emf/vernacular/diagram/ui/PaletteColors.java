/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui;

import org.eclipse.gef.GEFColorProvider;
import org.eclipse.gef.ui.palette.PaletteColorProvider;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

/**
 * The palette's colors as the theme has them now. GEF's own provider keeps the
 * ones of the theme that was shown when the first palette opened. It mixes some
 * colors and keeps the mixes, so each theme needs a provider of its own.
 */
final class PaletteColors extends PaletteColorProvider {

	private final GEFColorProvider theme = new GEFColorProvider();

	@Override
	public Color getButton() {
		return theme.getButton();
	}

	@Override
	public Color getButtonDarker() {
		return theme.getButtonDarker();
	}

	@Override
	public Color getButtonDarkest() {
		return theme.getButtonDarkest();
	}

	@Override
	public Color getListBackground() {
		return theme.getListBackground();
	}

	@Override
	public Color getListForeground() {
		return theme.getListForeground();
	}

	@Override
	public Color getListHoverBackgroundColor() {
		return isHighContrast() ? super.getListHoverBackgroundColor() : theme.getListHoverBackgroundColor();
	}

	@Override
	public Color getListSelectedBackgroundColor() {
		return isHighContrast() ? super.getListSelectedBackgroundColor() : theme.getListSelectedBackgroundColor();
	}

	private static boolean isHighContrast() {
		Display display = Display.getCurrent();
		return display != null && display.getHighContrast();
	}
}
