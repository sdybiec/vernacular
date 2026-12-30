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

import org.eclipse.draw2d.ColorConstants;
import org.eclipse.draw2d.Figure;
import org.eclipse.draw2d.Graphics;
import org.eclipse.draw2d.IFigure;
import org.eclipse.draw2d.Label;
import org.eclipse.draw2d.MarginBorder;
import org.eclipse.draw2d.PositionConstants;
import org.eclipse.draw2d.ToolbarLayout;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import com.humanfactor.emf.vernacular.edit.diagram.NodeShape;

/**
 * A node: its object's icon and label on top, and a compartment below for
 * the nodes nested in it, drawn as a rectangle, rounded rectangle or ellipse.
 */
public final class NodeFigure extends Figure {

	private final Label label = new Label();
	private final Figure compartment = new Figure();
	private NodeShape shape = NodeShape.RECTANGLE;
	private int fixedWidth = -1;
	private int fixedHeight = -1;
	private boolean readOnly;
	private Color readOnlyColor = ColorConstants.gray;

	NodeFigure() {
		ToolbarLayout layout = new ToolbarLayout(false);
		layout.setStretchMinorAxis(true);
		layout.setSpacing(4);
		setLayoutManager(layout);
		setBorder(new MarginBorder(6, 10, 6, 10));
		setOpaque(false);
		label.setLabelAlignment(PositionConstants.LEFT);
		add(label);
		ToolbarLayout nested = new ToolbarLayout(false);
		nested.setStretchMinorAxis(true);
		nested.setSpacing(4);
		compartment.setLayoutManager(nested);
		compartment.setBorder(new MarginBorder(2, 6, 2, 0));
		compartment.setVisible(false);
		add(compartment);
		setBackgroundColor(ColorConstants.white);
		setForegroundColor(ColorConstants.darkGray);
	}

	/** The figure nested nodes go in. */
	public IFigure getCompartment() {
		return compartment;
	}

	public Label getLabel() {
		return label;
	}

	public NodeShape getShape() {
		return shape;
	}

	void show(String text, Image icon, String toolTip) {
		label.setText(text);
		label.setIcon(icon);
		setToolTip(toolTip == null || toolTip.isBlank() ? null : new Label(toolTip));
	}

	void style(NodeShape newShape, Integer width, Integer height, Color foreground, Color background,
			Color whenReadOnly) {
		shape = newShape == null ? NodeShape.RECTANGLE : newShape;
		fixedWidth = width == null ? -1 : width;
		fixedHeight = height == null ? -1 : height;
		setForegroundColor(foreground);
		readOnlyColor = whenReadOnly;
		label.setForegroundColor(readOnly ? readOnlyColor : foreground);
		setBackgroundColor(background);
		setBorder(shape == NodeShape.ELLIPSE ? new MarginBorder(12, 20, 12, 20) : new MarginBorder(6, 10, 6, 10));
		revalidate();
		repaint();
	}

	/**
	 * Whether the node's object can't be changed now, such as an object another
	 * user of a shared model has locked: its outline is dashed and its label gray.
	 */
	public boolean isReadOnly() {
		return readOnly;
	}

	void setReadOnly(boolean value) {
		readOnly = value;
		label.setForegroundColor(value ? readOnlyColor : getForegroundColor());
		repaint();
	}

	void compartmentChanged() {
		compartment.setVisible(!compartment.getChildren().isEmpty());
	}

	@Override
	public Dimension getPreferredSize(int wHint, int hHint) {
		Dimension size = super.getPreferredSize(wHint, hHint).getCopy();
		if (fixedWidth > 0) {
			size.width = fixedWidth;
		}
		if (fixedHeight > 0) {
			size.height = fixedHeight;
		}
		return size;
	}

	@Override
	protected void paintFigure(Graphics graphics) {
		Rectangle r = getBounds().getShrinked(1, 1);
		graphics.setAntialias(org.eclipse.swt.SWT.ON);
		graphics.setBackgroundColor(getBackgroundColor());
		graphics.setForegroundColor(readOnly ? readOnlyColor : getForegroundColor());
		graphics.setLineStyle(readOnly ? org.eclipse.swt.SWT.LINE_DASH : org.eclipse.swt.SWT.LINE_SOLID);
		switch (shape) {
		case ELLIPSE -> {
			graphics.fillOval(r);
			graphics.drawOval(r);
		}
		case ROUNDED -> {
			graphics.fillRoundRectangle(r, 16, 16);
			graphics.drawRoundRectangle(r, 16, 16);
		}
		case RECTANGLE -> {
			graphics.fillRectangle(r);
			graphics.drawRectangle(r);
		}
		}
	}
}
