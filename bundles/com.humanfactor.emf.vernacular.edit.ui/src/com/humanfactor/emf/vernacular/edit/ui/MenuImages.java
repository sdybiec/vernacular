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

import java.net.URL;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.edit.ui.provider.ExtendedImageRegistry;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.resource.ImageDescriptor;

/**
 * Images beside menu items and palette tools: one shown disabled has the image
 * that was made for it, {@code NAME-disabled.svg} beside {@code NAME.svg}, if
 * there is one, and otherwise the same image, which the platform grays.
 */
public final class MenuImages {

	private static final String DISABLED = "-disabled";

	private MenuImages() {
	}

	/** Gives an action an image, as it is enabled or disabled now; none for {@code null}. */
	static void set(IAction action, Object image) {
		if (image != null) {
			// A menu item shows an action's image, never its disabled image, so it gets the one that applies.
			action.setImageDescriptor(descriptor(action.isEnabled() ? image : disabled(image)));
			action.setDisabledImageDescriptor(descriptor(disabled(image)));
		}
	}

	/** An image's descriptor, or {@code null} for no image. */
	public static ImageDescriptor descriptor(Object image) {
		return image == null ? null : ExtendedImageRegistry.INSTANCE.getImageDescriptor(image);
	}

	/** The image to show for something disabled: the one made for it if there is one, else the image itself. */
	public static Object disabled(Object image) {
		URI uri = image instanceof URI given ? given : image instanceof URL url ? URI.createURI(url.toString()) : null;
		if (uri == null || !uri.isHierarchical() || uri.fileExtension() == null
				|| uri.scheme() != null && uri.scheme().startsWith("http")) {
			return image;
		}
		URI disabled = uri.trimSegments(1).appendSegment(
				uri.trimFileExtension().lastSegment() + DISABLED + "." + uri.fileExtension());
		return URIConverter.INSTANCE.exists(disabled, null) ? disabled : image;
	}
}
