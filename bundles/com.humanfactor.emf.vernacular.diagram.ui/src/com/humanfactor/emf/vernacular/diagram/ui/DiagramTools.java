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

import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.requests.CreationFactory;
import org.eclipse.gef.tools.AbstractTool;
import org.eclipse.gef.tools.ConnectionCreationTool;
import org.eclipse.gef.tools.CreationTool;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.KeyEvent;

import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;

/**
 * The diagram's tools, each of which works with the keyboard as well as the
 * mouse: the arrow keys go from node to node, Enter uses the tool at the node
 * with the focus, and Escape puts the tool away. While one is in use, the
 * status line says what to do next. GEF's own keyboard support moves the mouse
 * pointer instead, which not every system lets an application do.
 */
final class DiagramTools {

	private DiagramTools() {
	}

	/** The start of a sentence: "An Author", "A Loan". */
	private static String article(String name) {
		String text = DiagramPalette.article(name);
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	private static boolean isEnter(KeyEvent event) {
		return event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR;
	}

	/** Has an arrow key go to another node, or a line, as it does with Select. */
	private static boolean goTo(DiagramPane pane, KeyEvent event) {
		boolean arrow = event.keyCode == SWT.ARROW_LEFT || event.keyCode == SWT.ARROW_RIGHT
				|| event.keyCode == SWT.ARROW_UP || event.keyCode == SWT.ARROW_DOWN;
		return arrow && pane.getViewer().getKeyHandler().keyPressed(event);
	}

	/** The node with the focus, or {@code null}. */
	private static DiagramContent.Node focused(DiagramPane pane) {
		return node(pane.getViewer().getFocusEditPart());
	}

	private static DiagramContent.Node node(EditPart part) {
		for (EditPart at = part; at != null; at = at.getParent()) {
			if (at.getModel() instanceof DiagramContent.Node node) {
				return node;
			}
		}
		return null;
	}

	/** Creates a node's objects. */
	static final class NodeTool extends CreationTool {
		private final DiagramPane pane;
		private final NodeDefinition definition;

		NodeTool(DiagramPane pane, NodeDefinition definition, CreationFactory factory) {
			super(factory);
			this.pane = pane;
			this.definition = definition;
		}

		private String guidance() {
			String name = DisplayNames.name(definition.objectClass());
			return pane.getDiagram().nodes().contains(definition)
					? "Click where the new " + name + " goes, or press Enter in the diagram. Escape cancels."
					: "Choose the " + DisplayNames.name(definition.creationReference().getEContainingClass())
							+ " to make the " + name + " in. Escape cancels.";
		}

		@Override
		public void activate() {
			super.activate();
			pane.say(guidance());
		}

		@Override
		public void deactivate() {
			super.deactivate();
			pane.say(null);
		}

		@Override
		protected boolean handleKeyDown(KeyEvent event) {
			if (isInState(STATE_INITIAL) && isEnter(event)) {
				DiagramContent.Node at = focused(pane);
				if (at != null && at.definition().nodes().contains(definition)) {
					getDomain().loadDefaultTool();
					pane.createAndShow(at.object(), definition);
				} else if (pane.getDiagram().nodes().contains(definition)) {
					getDomain().loadDefaultTool();
					pane.createAndShow(pane.getRoot(), definition);
				} else {
					pane.say(guidance());
				}
				return true;
			}
			return goTo(pane, event) || super.handleKeyDown(event);
		}
	}

	/** Draws an edge's lines. */
	static final class LineTool extends ConnectionCreationTool {
		private final DiagramPane pane;
		private final EdgeDefinition edge;
		private final String name;
		/** Where the line starts, once Enter chose it; the mouse's half-drawn line is GEF's to keep. */
		private EObject source;

		LineTool(DiagramPane pane, EdgeDefinition edge, String name, CreationFactory factory) {
			super(factory);
			this.pane = pane;
			this.edge = edge;
			this.name = name;
		}

		private String guidance() {
			return source == null
					? "Choose the " + DisplayNames.name(edge.source()) + " the line starts at. Escape cancels."
					: "Choose the " + DisplayNames.name(edge.target()) + " to connect " + pane.text(source)
							+ " to. Escape cancels.";
		}

		@Override
		public void activate() {
			source = null;
			super.activate();
			pane.say(guidance());
		}

		@Override
		public void deactivate() {
			super.deactivate();
			source = null;
			pane.say(null);
		}

		@Override
		protected boolean handleButtonDown(int button) {
			source = null; // starts over with the mouse
			return super.handleButtonDown(button);
		}

		@Override
		protected boolean handleKeyDown(KeyEvent event) {
			if (isInState(STATE_INITIAL) && isEnter(event)) {
				DiagramContent.Node at = focused(pane);
				if (at == null) {
					pane.say(guidance());
				} else if (source == null) {
					start(at.object());
				} else {
					end(at.object());
				}
				return true;
			}
			return isInState(STATE_INITIAL) && goTo(pane, event) || super.handleKeyDown(event);
		}

		private void start(EObject object) {
			if (edge.source().isInstance(object)) {
				source = object;
				pane.say(guidance());
			} else {
				pane.say(article(name) + " line can't start at " + pane.text(object) + ". " + guidance());
			}
		}

		private void end(EObject object) {
			Command command = DiagramCommands.connect(pane.getEditingDomain(), edge, source, object);
			if (command.canExecute()) {
				getDomain().loadDefaultTool();
				pane.getEditingDomain().getCommandStack().execute(command);
				return;
			}
			command.dispose();
			pane.say(edge.target().isInstance(object)
					? article(name) + " line can't go from " + pane.text(source) + " to " + pane.text(object) + ". " + guidance()
					: article(name) + " line can't end at " + pane.text(object) + ". " + guidance());
		}
	}

	/** Move Start… and Move End…: waits for the node a line's end moves to. */
	static final class LineEndTool extends AbstractTool {
		private final DiagramPane pane;
		private final DiagramContent.Edge edge;
		private final boolean start;

		LineEndTool(DiagramPane pane, DiagramContent.Edge edge, boolean start) {
			this.pane = pane;
			this.edge = edge;
			this.start = start;
		}

		private String guidance() {
			return "Choose the " + DisplayNames.name(start ? edge.definition().source() : edge.definition().target())
					+ " the line's " + (start ? "start" : "end") + " moves to. Escape cancels.";
		}

		@Override
		public void activate() {
			super.activate();
			pane.say(guidance());
		}

		@Override
		public void deactivate() {
			super.deactivate();
			pane.say(null);
		}

		@Override
		protected boolean handleKeyDown(KeyEvent event) {
			if (isEnter(event)) {
				moveTo(focused(pane));
				return true;
			}
			return goTo(pane, event) || super.handleKeyDown(event);
		}

		@Override
		protected boolean handleButtonDown(int button) {
			if (button == 1) {
				moveTo(node(pane.getViewer().findObjectAt(getLocation())));
			}
			return true;
		}

		private void moveTo(DiagramContent.Node at) {
			if (at == null) {
				pane.say(guidance());
				return;
			}
			Command command = start ? DiagramCommands.reconnectSource(pane.getEditingDomain(), edge, at.object())
					: DiagramCommands.reconnectTarget(pane.getEditingDomain(), edge, at.object());
			if (!command.canExecute()) {
				command.dispose();
				pane.say("The line can't be moved to " + pane.text(at.object()) + ". " + guidance());
				return;
			}
			getDomain().loadDefaultTool();
			pane.getEditingDomain().getCommandStack().execute(command);
		}

		@Override
		protected String getCommandName() {
			return "move line end";
		}
	}

	/** Move Node…: a top-level node follows the arrow keys until Enter, or goes where a click says. */
	static final class PlaceTool extends AbstractTool {
		/** How far an arrow key moves the node, and how far with Shift. */
		static final int STEP = 10;
		static final int SMALL_STEP = 1;

		private final DiagramPane pane;
		private final EObject object;
		private final Point from;
		private boolean placed;

		PlaceTool(DiagramPane pane, EObject object) {
			this.pane = pane;
			this.object = object;
			this.from = pane.getLocation(object).getCopy();
		}

		EObject getObject() {
			return object;
		}

		@Override
		public void activate() {
			super.activate();
			pane.say("Click where " + pane.text(object)
					+ " goes, or move it with the arrow keys and press Enter. Escape puts it back.");
		}

		@Override
		public void deactivate() {
			super.deactivate();
			pane.placed();
			if (!placed) {
				pane.show(object, from);
			}
			pane.say(null);
		}

		@Override
		protected boolean handleKeyDown(KeyEvent event) {
			int step = (event.stateMask & SWT.SHIFT) != 0 ? SMALL_STEP : STEP;
			switch (event.keyCode) {
			case SWT.ARROW_LEFT -> moveBy(-step, 0);
			case SWT.ARROW_RIGHT -> moveBy(step, 0);
			case SWT.ARROW_UP -> moveBy(0, -step);
			case SWT.ARROW_DOWN -> moveBy(0, step);
			case SWT.CR, SWT.KEYPAD_CR, ' ' -> placeAt(pane.getLocation(object));
			default -> {
				return super.handleKeyDown(event);
			}
			}
			return true;
		}

		private void moveBy(int x, int y) {
			Point at = pane.getLocation(object);
			if (at == null) {
				getDomain().loadDefaultTool(); // deleted meanwhile
				return;
			}
			pane.show(object, new Point(Math.max(0, at.x + x), Math.max(0, at.y + y)));
		}

		@Override
		protected boolean handleButtonDown(int button) {
			if (button == 1) {
				Point at = getLocation().getCopy();
				((GraphicalEditPart) pane.getViewer().getContents()).getContentPane().translateToRelative(at);
				placeAt(new Point(Math.max(0, at.x), Math.max(0, at.y)));
			}
			return true;
		}

		private void placeAt(Point at) {
			placed = true;
			getDomain().loadDefaultTool();
			if (at != null) {
				pane.move(object, at);
			}
		}

		@Override
		protected String getCommandName() {
			return "place node";
		}
	}
}
