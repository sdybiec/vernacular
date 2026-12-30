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

import java.util.List;

import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.StyledString.Styler;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Control;

/**
 * The colors that Vernacular's views choose themselves, by name. Each is in
 * Eclipse's color registry with a value for light themes and one for dark ones,
 * so users change them under <b>Colors and Fonts</b> and an application in its
 * theme's style sheet. Everything else in a view has its theme's colors.
 */
public final class ModelColors {

	/** The part of a label in {@code <qualifier>}, and other text that matters less. */
	public static final String QUALIFIER = "com.humanfactor.emf.vernacular.qualifier";
	/** The part of a label in {@code <counter>}, and other counts. */
	public static final String COUNTER = "com.humanfactor.emf.vernacular.counter";
	/** The part of a label in {@code <decorations>}. */
	public static final String DECORATIONS = "com.humanfactor.emf.vernacular.decorations";
	/** What is wrong with something typed. */
	public static final String ERROR = "com.humanfactor.emf.vernacular.error";

	/** A diagram's canvas. */
	public static final String DIAGRAM_BACKGROUND = "com.humanfactor.emf.vernacular.diagram.background";
	/** What fills a node without a color of its own. */
	public static final String DIAGRAM_NODE = "com.humanfactor.emf.vernacular.diagram.node";
	/** A node's name and outline, without a color of its own. */
	public static final String DIAGRAM_TEXT = "com.humanfactor.emf.vernacular.diagram.text";
	/** A line without a color of its own. */
	public static final String DIAGRAM_LINE = "com.humanfactor.emf.vernacular.diagram.line";
	/** The name and outline of a node that can't be changed now. */
	public static final String DIAGRAM_READ_ONLY = "com.humanfactor.emf.vernacular.diagram.readonly";

	/** All the names. */
	public static final List<String> ALL = List.of(QUALIFIER, COUNTER, DECORATIONS, ERROR, DIAGRAM_BACKGROUND,
			DIAGRAM_NODE, DIAGRAM_TEXT, DIAGRAM_LINE, DIAGRAM_READ_ONLY);

	public static final Styler QUALIFIER_STYLER = StyledString.createColorRegistryStyler(QUALIFIER, null);
	public static final Styler COUNTER_STYLER = StyledString.createColorRegistryStyler(COUNTER, null);
	public static final Styler DECORATIONS_STYLER = StyledString.createColorRegistryStyler(DECORATIONS, null);

	private ModelColors() {
	}

	/** A color in the current theme, or {@code null}, a control's own, where no workbench runs. */
	public static Color get(String name) {
		return JFaceResources.getColorRegistry().get(name);
	}

	/** Has a viewer draw its labels again when one of the colors changes, as with another theme. */
	static void followIn(ColumnViewer viewer) {
		follow(viewer.getControl(), viewer::refresh);
	}

	/** Runs something once after the colors change, as with another theme, until a control is disposed of. */
	public static void follow(Control control, Runnable changed) {
		boolean[] asked = new boolean[1];
		IPropertyChangeListener listener = event -> {
			if (ALL.contains(event.getProperty()) && !asked[0] && !control.isDisposed()) {
				asked[0] = true; // once for all the colors of a theme
				control.getDisplay().asyncExec(() -> {
					asked[0] = false;
					if (!control.isDisposed()) {
						changed.run();
					}
				});
			}
		};
		JFaceResources.getColorRegistry().addListener(listener);
		control.addDisposeListener(e -> JFaceResources.getColorRegistry().removeListener(listener));
	}
}
