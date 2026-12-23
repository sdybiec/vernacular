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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.ui.provider.ExtendedImageRegistry;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.graphics.ImageData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Icons can be SVG files, as the ones made from icon designs are. */
class SvgImageTest {

	@Test
	void svgIconsAreSharpAtEveryZoom(@TempDir Path folder) throws Exception {
		Path file = Files.writeString(folder.resolve("Book.svg"), """
				<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 128 128">
				<defs><linearGradient id="fill" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5fbba0"/>\
				<stop offset="1" stop-color="#167e5f"/></linearGradient></defs>
				<circle cx="64" cy="64" r="52.8" fill="url(#fill)" stroke="#136f53" stroke-width="6.4"/>
				</svg>
				""");
		URI uri = URI.createFileURI(file.toString());
		assertEquals(16, ExtendedImageRegistry.INSTANCE.getImage(uri).getBounds().width);
		// What the registry makes the image from, which draws it for a display of each resolution; the test's has only one.
		ImageDescriptor descriptor = ImageDescriptor.createFromURL(file.toUri().toURL());
		ImageData normal = descriptor.getImageData(100), twice = descriptor.getImageData(200);
		assertEquals(16, normal.width);
		assertEquals(32, twice.width);
		assertEquals(0, twice.getAlpha(0, 0), "transparent around the circle");
		assertEquals(255, twice.getAlpha(16, 16));
		var middle = twice.palette.getRGB(twice.getPixel(16, 4));
		var below = twice.palette.getRGB(twice.getPixel(16, 27));
		assertTrue(middle.green > below.green, "the gradient is drawn");
		// An image made larger from 16 pixels has pairs of equal pixels.
		boolean finer = false;
		for (int y = 0; y < 32 && !finer; y += 2) {
			for (int x = 0; x < 32; x += 2) {
				finer |= twice.getAlpha(x, y) != twice.getAlpha(x + 1, y);
			}
		}
		assertTrue(finer, "drawn at 32 pixels, not made larger from 16");
	}
}
