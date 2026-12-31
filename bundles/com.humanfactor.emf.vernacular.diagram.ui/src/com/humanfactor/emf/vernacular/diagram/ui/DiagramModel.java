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

import org.eclipse.draw2d.ColorConstants;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.resource.ResourceManager;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.RGB;
import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;
import com.humanfactor.emf.vernacular.edit.ui.ModelImages;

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

	/** The diagram's name. */
	String name() {
		return diagram.name();
	}

	/** A line as screen readers say it, such as {@code Author: Emma to Jane Austen}. */
	String describe(DiagramContent.Edge edge) {
		return NLS.bind(Messages.DiagramModel_edge, new Object[] { DisplayNames.name(edge.definition().reference()),
				text(edge.source()), text(edge.target()) });
	}

	Image image(EObject object) {
		Object image = labels.adapt(object, IItemLabelProvider.class) instanceof IItemLabelProvider provider
				? provider.getImage(object)
				: null;
		return ModelImages.image(image);
	}

	String toolTip(EObject object) {
		return labels.adapt(object, IItemToolTipProvider.class) instanceof IItemToolTipProvider provider
				? provider.getToolTipText(object)
				: null;
	}

	/**
	 * Whether the diagram is dark now: the theme is, and the diagram's own colors
	 * all have a value for it.
	 */
	boolean isDark() {
		Color canvas = ModelColors.get(ModelColors.DIAGRAM_BACKGROUND);
		return canvas != null && isDark(canvas) && diagram.isForDarkTheme();
	}

	private static boolean isDark(Color color) {
		return color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114 < 128_000;
	}

	/**
	 * One of a diagram's {@link ModelColors}: the theme's, or the one here for a
	 * diagram that stays light in a dark theme.
	 */
	Color color(String name) {
		Color canvas = ModelColors.get(ModelColors.DIAGRAM_BACKGROUND);
		Color color = ModelColors.get(name);
		if (color != null && canvas != null && isDark(canvas) == isDark()) {
			return color;
		}
		return switch (name) {
		case ModelColors.DIAGRAM_BACKGROUND, ModelColors.DIAGRAM_NODE -> ColorConstants.white;
		case ModelColors.DIAGRAM_TEXT -> ColorConstants.darkGray;
		default -> ColorConstants.gray;
		};
	}

	/** The color of a node's text and outline, or of a line: its own, or the named one. */
	Color foreground(Style style, String name) {
		return color(isDark() && style.darkForeground() != null ? style.darkForeground() : style.foreground(), color(name));
	}

	/** What fills a node: its own color, or the theme's. */
	Color background(Style style) {
		return color(isDark() && style.darkBackground() != null ? style.darkBackground() : style.background(),
				color(ModelColors.DIAGRAM_NODE));
	}

	/** A color written #rrggbb, or the default when there is none. */
	private Color color(String hex, Color otherwise) {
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
