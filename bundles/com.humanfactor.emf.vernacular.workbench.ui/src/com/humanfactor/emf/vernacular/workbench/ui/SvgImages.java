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
import java.util.Optional;

import org.eclipse.swt.SWTException;
import org.eclipse.swt.graphics.Device;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageDataProvider;

import com.humanfactor.emf.vernacular.icons.SvgFile;

/** Images of icon drawings at any size, as sharp as the display can show them. */
final class SvgImages {

	/** More than any view shows at once, so an image being drawn stays. */
	private static final int MOST = 1500;

	private record Key(String svg, int size) {
	}

	private final Device device;
	private final Map<Key, Optional<Image>> images = new LinkedHashMap<>(16, 0.75f, true);

	SvgImages(Device device) {
		this.device = device;
	}

	/**
	 * The image of an icon, for drawing at once: it may be disposed of when others
	 * are got. It is {@code null} for {@code null} and for what can't be drawn.
	 */
	Image get(String svg, int size) {
		if (svg == null) {
			return null;
		}
		Image image = images.computeIfAbsent(new Key(svg, size), key -> Optional.ofNullable(create(svg, size))).orElse(null);
		if (images.size() > MOST) {
			Iterator<Optional<Image>> oldest = images.values().iterator();
			oldest.next().ifPresent(Image::dispose);
			oldest.remove();
		}
		return image;
	}

	private Image create(String svg, int size) {
		try {
			return new Image(device, (ImageDataProvider) zoom -> data(svg, Math.round(size * zoom / 100f)));
		} catch (SWTException | IllegalArgumentException e) {
			return null; // somebody else's drawing, that isn't right or has what this can't draw
		}
	}

	private static ImageData data(String svg, int pixels) {
		return new ImageData(new ByteArrayInputStream(SvgFile.sized(svg, pixels).getBytes(StandardCharsets.UTF_8)));
	}

	void dispose() {
		images.values().forEach(image -> image.ifPresent(Image::dispose));
		images.clear();
	}
}
