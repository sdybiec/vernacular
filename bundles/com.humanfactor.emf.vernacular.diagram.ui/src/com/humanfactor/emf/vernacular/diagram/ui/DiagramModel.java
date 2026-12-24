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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.ui.provider.ExtendedImageRegistry;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.resource.ResourceManager;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.RGB;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;

/**
 * What a diagram shows: the diagram's content now, where its top-level
 * nodes are, and its labels, icons, tooltips and colors. The root edit part's
 * model; one per {@link DiagramPane}.
 */
final class DiagramModel {

	private DiagramDefinition diagram;
	final EObject root;
	private final AdapterFactory labels;
	private final ResourceManager resources = new LocalResourceManager(JFaceResources.getResources());
	final Map<EObject, Point> locations = new HashMap<>();
	DiagramContent content;

	DiagramModel(DiagramDefinition diagram, EObject root, AdapterFactory labels) {
		this.diagram = diagram;
		this.root = root;
		this.labels = labels;
		this.content = diagram.content(root);
	}

	/** Shows another version of the diagram's declaration from the next {@link #recompute()}. */
	void setDiagram(DiagramDefinition diagram) {
		this.diagram = diagram;
	}

	void recompute() {
		content = diagram.content(root);
	}

	List<DiagramContent.Node> topLevel() {
		return content.children(null);
	}

	String text(EObject object) {
		String text = text(labels, object);
		return text == null ? "" : text;
	}

	static String text(AdapterFactory labels, Object object) {
		return labels.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider provider
				? provider.getText(object)
				: null;
	}

	Image image(EObject object) {
		Object image = labels.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider provider
				? provider.getImage(object)
				: null;
		return image == null ? null : ExtendedImageRegistry.getInstance().getImage(image);
	}

	String toolTip(EObject object) {
		return labels.adapt(object, IItemToolTipProvider.class) instanceof IItemToolTipProvider provider
				? provider.getToolTipText(object)
				: null;
	}

	/** A color written #rrggbb, or the default when there is none. */
	Color color(String hex, Color otherwise) {
		if (hex == null) {
			return otherwise;
		}
		int value = Integer.parseInt(hex.substring(1), 16);
		return resources.create(org.eclipse.jface.resource.ColorDescriptor
				.createFrom(new RGB(value >> 16 & 0xff, value >> 8 & 0xff, value & 0xff)));
	}

	void dispose() {
		resources.dispose();
	}
}
