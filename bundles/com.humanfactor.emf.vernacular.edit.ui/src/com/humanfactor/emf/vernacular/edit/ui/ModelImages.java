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

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.provider.ComposedImage;
import org.eclipse.emf.edit.ui.provider.ExtendedImageRegistry;
import org.eclipse.jface.resource.CompositeImageDescriptor;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Display;

/**
 * SWT images of what item providers give as images, such as a URI or a decorated
 * icon, as sharp as the display can show them.
 * <p>
 * They come from EMF's image registry, which shares and disposes of them. By
 * itself the registry puts a composed image together at 100%, and its image
 * descriptors have only that, so a high-resolution display enlarges both. Here
 * each part is drawn at the display's own resolution.
 */
public final class ModelImages {

	private ModelImages() {
	}

	/** The image, which belongs to EMF's image registry; {@code null} for {@code null}. */
	public static Image image(Object image) {
		return image == null ? null
				: ExtendedImageRegistry.INSTANCE.getImage(image instanceof ComposedImage composed ? new Composed(composed) : image);
	}

	/** The image's descriptor; {@code null} for {@code null}, and for what the registry has no image of. */
	public static ImageDescriptor descriptor(Object image) {
		if (image == null || image instanceof ImageDescriptor) {
			return (ImageDescriptor) image;
		}
		if (image instanceof ComposedImage composed) {
			return new Composed(composed);
		}
		ImageDescriptor file = file(image);
		if (file != null) {
			return file;
		}
		if (Display.getCurrent() == null) {
			return ExtendedImageRegistry.INSTANCE.getImageDescriptor(image);
		}
		Image created = image(image);
		return created == null ? null : ImageDescriptor.createFromImage(created);
	}

	/**
	 * What reads an image's file for the zoom asked for, or {@code null} if it has
	 * none. SWT's own image of an SVG file has it only at the zoom of the display.
	 */
	@SuppressWarnings("deprecation") // the platform's URLs, such as platform:/plugin, can hold what java.net.URI refuses
	private static ImageDescriptor file(Object image) {
		String location = image instanceof URI || image instanceof URL ? image.toString() : null;
		if (location == null || location.indexOf('#') >= 0) {
			return null; // with a fragment it's one of the icons that the registry makes, such as a resource's
		}
		try {
			return ImageDescriptor.createFromURL(new URL(location));
		} catch (MalformedURLException e) {
			return null;
		}
	}

	/** A composed image at any zoom. Equal ones share an image in the registry, which is keyed by the descriptor. */
	private static final class Composed extends CompositeImageDescriptor {

		private final ComposedImage composed;
		private List<Image> parts = List.of();

		Composed(ComposedImage composed) {
			this.composed = composed;
		}

		@Override
		protected boolean supportsZoomLevel(int zoom) {
			return zoom > 0; // also 125% and 150%, at which an SVG is drawn as well as at 200%
		}

		@Override
		protected Point getSize() {
			parts = new ArrayList<>();
			List<ComposedImage.Size> sizes = new ArrayList<>();
			for (Object part : composed.getImages()) {
				Image image = image(part);
				Rectangle bounds = image.getBounds();
				ComposedImage.Size size = new ComposedImage.Size();
				size.width = bounds.width;
				size.height = bounds.height;
				parts.add(image);
				sizes.add(size);
			}
			ComposedImage.Size size = composed.getSize(sizes);
			return new Point(size.width, size.height);
		}

		@Override
		protected void drawCompositeImage(int width, int height) {
			ComposedImage.Size size = new ComposedImage.Size();
			size.width = width;
			size.height = height;
			List<ComposedImage.Point> points = composed.getDrawPoints(size);
			for (int i = 0; i < points.size(); i++) {
				ImageDescriptor file = file(composed.getImages().get(i));
				Image image = parts.get(i);
				drawImage(zoom -> {
					ImageData data = file == null ? null : file.getImageData(zoom);
					return data != null ? data : image.getImageData(zoom); // a PNG or GIF file, which SWT scales
				}, points.get(i).x, points.get(i).y);
			}
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Composed that && that.composed.equals(composed);
		}

		@Override
		public int hashCode() {
			return composed.hashCode();
		}
	}
}
