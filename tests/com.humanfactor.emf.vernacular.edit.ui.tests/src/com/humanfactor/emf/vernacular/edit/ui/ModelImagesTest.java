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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.edit.provider.ItemProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.ui.provider.ExtendedImageRegistry;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;

/** Icons with decorators, and those of menus, are as sharp as the display can show them. */
class ModelImagesTest {

	private static final RGB BLUE = new RGB(0, 0, 255), RED = new RGB(255, 0, 0);

	@TempDir
	Path folder;
	private URI base, mark;

	/** A blue icon and a red mark, each with a line that is half a pixel wide at 16 pixels, and one pixel at 32. */
	@BeforeEach
	void icons() throws IOException {
		base = svg("Race", 16, "<rect width='16' height='16' fill='#00f'/><rect x='2' width='0.5' height='16' fill='#fff'/>");
		mark = svg("final", 8, "<rect width='8' height='8' fill='#f00'/><rect x='2' width='0.5' height='8' fill='#fff'/>");
	}

	private URI svg(String name, int size, String content) throws IOException {
		return URI.createFileURI(Files.writeString(folder.resolve(name + ".svg"), "<svg xmlns='http://www.w3.org/2000/svg' width='"
				+ size + "' height='" + size + "' viewBox='0 0 " + size + " " + size + "'>" + content + "</svg>").toString());
	}

	private Object decorated() {
		return DecoratedImage.decorate(base, List.of(new Decoration(mark, Corner.BOTTOM_RIGHT, 0)));
	}

	@Test
	void decoratedIconIsDrawnAtTheDisplaysResolution() {
		assertSharp(ModelImages.image(decorated()).getImageData(200));
		assertSharp(ModelImages.descriptor(decorated()).getImageData(200));
	}

	@Test
	void decoratedIconKeepsItsSizeAndPlaces() {
		assertEquals(16, ModelImages.image(decorated()).getBounds().width);
		for (int zoom : new int[] { 100, 125, 150, 175, 200, 300 }) {
			ImageData data = ModelImages.image(decorated()).getImageData(zoom);
			assertEquals(16 * zoom / 100, data.width, "width at " + zoom);
			assertEquals(16 * zoom / 100, data.height, "height at " + zoom);
			assertEquals(BLUE, color(data, data.width - 1, 0), "the icon at " + zoom);
			assertEquals(BLUE, color(data, 0, data.height - 1), "the icon at " + zoom);
			assertEquals(BLUE, color(data, data.width - 1, 8 * zoom / 100 - 1), "above the mark at " + zoom);
			assertEquals(RED, color(data, data.width - 1, 8 * zoom / 100), "the mark's first row at " + zoom);
			assertEquals(RED, color(data, data.width - 1, data.height - 1), "the mark at " + zoom);
		}
	}

	@Test
	void equalIconsShareAnImage() {
		assertSame(ModelImages.image(decorated()), ModelImages.image(decorated()));
		assertSame(ExtendedImageRegistry.INSTANCE.getImage(base), ModelImages.image(base), "a plain icon is EMF's own");
		assertNull(ModelImages.image(null));
		assertNull(ModelImages.descriptor(null));
	}

	@Test
	void pngMarkIsScaledOnASharpIcon() {
		ImageData red = new ImageData(8, 8, 24, new PaletteData(0xFF0000, 0xFF00, 0xFF));
		for (int i = 0; i < 64; i++) {
			red.setPixel(i % 8, i / 8, 0xFF0000);
		}
		ImageLoader loader = new ImageLoader();
		loader.data = new ImageData[] { red };
		loader.save(folder.resolve("old.png").toString(), SWT.IMAGE_PNG);
		Object image = DecoratedImage.decorate(base, List.of(
				new Decoration(URI.createFileURI(folder.resolve("old.png").toString()), Corner.BOTTOM_RIGHT, 0)));
		for (int zoom : new int[] { 100, 150, 200 }) {
			ImageData data = ModelImages.image(image).getImageData(zoom);
			assertEquals(BLUE, color(data, data.width - 1, 6 * zoom / 100));
			assertEquals(RED, color(data, data.width - 2, data.height - 2));
			assertEquals(RED, color(data, 9 * zoom / 100, data.height - 2));
		}
		assertLine(ModelImages.image(image).getImageData(200), 4, 0, BLUE);
	}

	@Test
	void menuIconIsDrawnAtTheDisplaysResolution() {
		ImageDescriptor descriptor = MenuImages.descriptor(base);
		assertLine(descriptor.getImageData(200), 4, 0, BLUE);
	}

	@Test
	void labelProvidersGiveSharpIcons() {
		var factory = new ReflectiveItemProviderAdapterFactory() {
			@Override
			public Object adapt(Object object, Object type) {
				return new ItemProvider("A", decorated());
			}
		};
		Object row = EcoreFactory.eINSTANCE.createEClass();
		assertSharp(new ModelItemLabelProvider(factory).getImage(row).getImageData(200));
		Shell shell = new Shell();
		try {
			assertSharp(new ModelStyledLabelProvider(factory, new TreeViewer(shell)).getImage(row).getImageData(200));
		} finally {
			shell.dispose();
		}
	}

	private static void assertSharp(ImageData twice) {
		assertEquals(32, twice.width);
		assertLine(twice, 4, 0, BLUE);
		assertLine(twice, 20, 31, RED);
	}

	/** One white column between two of the color. Enlarged from 16 pixels, there would be two that are neither. */
	private static void assertLine(ImageData data, int x, int y, RGB around) {
		assertEquals(new RGB(255, 255, 255), color(data, x, y));
		assertEquals(around, color(data, x - 1, y));
		assertEquals(around, color(data, x + 1, y));
		assertNotEquals(0, data.getAlpha(x, y));
	}

	private static RGB color(ImageData data, int x, int y) {
		return data.palette.getRGB(data.getPixel(x, y));
	}
}
