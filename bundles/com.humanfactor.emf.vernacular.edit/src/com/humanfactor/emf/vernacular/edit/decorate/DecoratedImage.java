/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.decorate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.edit.provider.ComposedImage;

/**
 * An icon with decorations in its corners: at most one per corner, the one with
 * the highest priority. EMF's image registry draws it like any composed image,
 * and caches it by its base and decorations, so equal decorated icons share one
 * image.
 * <p>
 * Decorating an icon that is already decorated keeps one decoration per corner
 * across both, so that decorators in different layers, such as the
 * presentation's and validation's, share the corners instead of covering each
 * other.
 */
public final class DecoratedImage extends ComposedImage {

	private final Object base;
	private final Map<Corner, Decoration> decorations;
	private final List<Corner> corners;

	private DecoratedImage(Object base, Map<Corner, Decoration> decorations) {
		super(images(base, decorations));
		this.base = base;
		this.decorations = decorations;
		this.corners = List.copyOf(decorations.keySet());
	}

	private static List<Object> images(Object base, Map<Corner, Decoration> decorations) {
		List<Object> images = new ArrayList<>();
		images.add(base);
		for (Decoration decoration : decorations.values()) {
			images.add(decoration.image());
		}
		return images;
	}

	/**
	 * Returns an icon with decorations added: the icon itself if none applies,
	 * else a decorated image. A {@code null} icon stays {@code null}.
	 */
	public static Object decorate(Object image, Collection<Decoration> added) {
		if (image == null || added.isEmpty()) {
			return image;
		}
		Object base = image;
		List<Decoration> all = new ArrayList<>();
		if (image instanceof DecoratedImage decorated) {
			base = decorated.base;
			all.addAll(decorated.decorations.values());
		}
		all.addAll(added);
		Map<Corner, Decoration> chosen = new EnumMap<>(Corner.class);
		for (Decoration decoration : all) {
			Decoration current = chosen.get(decoration.corner());
			if (current == null || decoration.priority() > current.priority()) {
				chosen.put(decoration.corner(), decoration);
			}
		}
		return new DecoratedImage(base, chosen);
	}

	/** The undecorated icon. */
	public Object getBase() {
		return base;
	}

	/** The decorations drawn, by corner. */
	public Map<Corner, Decoration> getDecorations() {
		return Map.copyOf(decorations);
	}

	/** The size of the undecorated icon: decorations are drawn inside it. */
	@Override
	public Size getSize(Collection<? extends Size> imageSizes) {
		this.imageSizes = new ArrayList<>(imageSizes);
		Size first = this.imageSizes.get(0);
		Size size = new Size();
		size.width = first.width;
		size.height = first.height;
		return size;
	}

	@Override
	public List<Point> getDrawPoints(Size size) {
		List<Point> points = new ArrayList<>();
		points.add(new Point());
		for (int i = 0; i < corners.size(); i++) {
			Size decoration = imageSizes.get(i + 1);
			Point point = new Point();
			Corner corner = corners.get(i);
			if (corner == Corner.TOP_RIGHT || corner == Corner.BOTTOM_RIGHT) {
				point.x = Math.max(0, size.width - decoration.width);
			}
			if (corner == Corner.BOTTOM_LEFT || corner == Corner.BOTTOM_RIGHT) {
				point.y = Math.max(0, size.height - decoration.height);
			}
			points.add(point);
		}
		return points;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof DecoratedImage that && that.base.equals(base) && that.decorations.equals(decorations);
	}

	@Override
	public int hashCode() {
		return base.hashCode() * 31 + decorations.hashCode();
	}
}
