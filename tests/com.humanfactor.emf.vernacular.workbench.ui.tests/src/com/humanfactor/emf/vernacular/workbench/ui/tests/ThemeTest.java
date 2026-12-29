/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.e4.ui.css.swt.theme.IThemeEngine;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.workbench.ui.IconLibraryView;

/** The workbench in Eclipse's dark theme: what it paints itself has the theme's colors. */
class ThemeTest extends EditorTestCase {

	private static final String LIGHT = "org.eclipse.e4.ui.css.theme.e4_default";
	private static final String DARK = "org.eclipse.e4.ui.css.theme.e4_dark";

	private IThemeEngine themes;

	@BeforeEach
	void darken() {
		themes = page().getWorkbenchWindow().getService(IThemeEngine.class);
		assertNotNull(themes, "runs with -cssTheme " + LIGHT);
		themes.setTheme(DARK, false);
		settle();
	}

	@AfterEach
	void lighten() {
		themes.setTheme(LIGHT, false);
		settle();
	}

	@Test
	void iconsAreOnTheThemesBackground() throws Exception {
		IconLibraryView view = (IconLibraryView) page().showView(IconLibraryView.ID);
		settle();
		Composite content = page().getWorkbenchWindow().getShell();
		Canvas gallery = all(content, Canvas.class).stream()
				.filter(each -> each.isVisible() && each.getClass() == Canvas.class && each.getVerticalBar() != null)
				.findFirst().orElseThrow();
		Point size = gallery.getSize();
		Image image = new Image(gallery.getDisplay(), size.x, size.y);
		GC gc = new GC(gallery);
		try {
			gc.copyArea(image, 0, 0);
			ImageData data = image.getImageData();
			RGB painted = data.palette.getRGB(data.getPixel(size.x / 2, size.y / 2));
			assertEquals(gallery.getBackground().getRGB(), painted);
			assertTrue(painted.red < 80, painted.toString());
		} finally {
			gc.dispose();
			image.dispose();
			page().hideView(view);
		}
	}
}
