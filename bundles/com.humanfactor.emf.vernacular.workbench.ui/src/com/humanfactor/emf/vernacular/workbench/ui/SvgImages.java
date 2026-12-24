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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import org.eclipse.swt.graphics.Device;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageDataProvider;

/** Images of icon drawings at any size, as sharp as the display can show them. */
final class SvgImages {

	/** More than any view shows at once, so an image being drawn stays. */
	private static final int MOST = 1500;

	private static final String SIZE = "width=\"16\" height=\"16\"";

	private record Key(String svg, int size) {
	}

	private final Device device;
	private final Map<Key, Image> images = new LinkedHashMap<>(16, 0.75f, true);

	SvgImages(Device device) {
		this.device = device;
	}

	/** The image of an icon that Vernacular drew, for drawing at once: it may be disposed of when others are got. */
	Image get(String svg, int size) {
		Image image = images.computeIfAbsent(new Key(svg, size), key -> new Image(device,
				(ImageDataProvider) zoom -> data(svg, Math.round(size * zoom / 100f))));
		if (images.size() > MOST) {
			Iterator<Image> oldest = images.values().iterator();
			oldest.next().dispose();
			oldest.remove();
		}
		return image;
	}

	private static ImageData data(String svg, int pixels) {
		String sized = svg.replace(SIZE, "width=\"" + pixels + "\" height=\"" + pixels + "\"");
		return new ImageData(new ByteArrayInputStream(sized.getBytes(StandardCharsets.UTF_8)));
	}

	void dispose() {
		images.values().forEach(Image::dispose);
		images.clear();
	}
}
