/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.diagram.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.draw2d.ChopboxAnchor;
import org.eclipse.draw2d.ColorConstants;
import org.eclipse.draw2d.ConnectionAnchor;
import org.eclipse.draw2d.ConnectionLayer;
import org.eclipse.draw2d.EllipseAnchor;
import org.eclipse.draw2d.FreeformLayer;
import org.eclipse.draw2d.FreeformLayout;
import org.eclipse.draw2d.IFigure;
import org.eclipse.draw2d.Label;
import org.eclipse.draw2d.PolygonDecoration;
import org.eclipse.draw2d.PolylineConnection;
import org.eclipse.draw2d.PolylineDecoration;
import org.eclipse.draw2d.ShortestPathConnectionRouter;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.draw2d.geometry.PointList;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.gef.ConnectionEditPart;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.EditPartFactory;
import org.eclipse.gef.EditPolicy;
import org.eclipse.gef.LayerConstants;
import org.eclipse.gef.NodeEditPart;
import org.eclipse.gef.Request;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.editparts.AbstractConnectionEditPart;
import org.eclipse.gef.editparts.AbstractGraphicalEditPart;
import org.eclipse.gef.editpolicies.ConnectionEndpointEditPolicy;
import org.eclipse.gef.editpolicies.NonResizableEditPolicy;
import org.eclipse.gef.editpolicies.XYLayoutEditPolicy;
import org.eclipse.gef.requests.ChangeBoundsRequest;
import org.eclipse.gef.requests.CreateRequest;
import org.eclipse.swt.SWT;
import org.vernacular.edit.diagram.Arrow;
import org.vernacular.edit.diagram.DiagramContent;
import org.vernacular.edit.diagram.LineStyle;
import org.vernacular.edit.diagram.NodeShape;
import org.vernacular.edit.diagram.Style;

/** The diagram editor's edit parts: the diagram, its nodes and its edges. */
final class DiagramParts implements EditPartFactory {

	/** Moves a top-level node; the editor keeps where it went. Moves are layout only, not undone. */
	interface Mover {
		void moved(DiagramContent.Node node, Point location);
	}

	private final Mover mover;

	DiagramParts(Mover mover) {
		this.mover = mover;
	}

	@Override
	public EditPart createEditPart(EditPart context, Object model) {
		EditPart part;
		if (model instanceof DiagramModel) {
			part = new DiagramPart();
		} else if (model instanceof DiagramContent.Node) {
			part = new NodePart();
		} else if (model instanceof DiagramContent.Edge) {
			part = new EdgePart();
		} else {
			throw new IllegalArgumentException("Not part of a diagram: " + model);
		}
		part.setModel(model);
		return part;
	}

	static DiagramModel diagram(EditPart part) {
		EditPart contents = part.getViewer().getContents();
		return (DiagramModel) contents.getModel();
	}

	/** Refreshes a part and every part below it, and their visuals. */
	static void refreshAll(EditPart part) {
		part.refresh();
		for (EditPart child : new ArrayList<>(part.getChildren())) {
			refreshAll(child);
		}
		if (part instanceof AbstractGraphicalEditPart graphical) {
			for (Object connection : graphical.getSourceConnections()) {
				((EditPart) connection).refresh();
			}
		}
	}

	/** The whole diagram: top-level nodes on a free-form layer, moved by hand. */
	final class DiagramPart extends AbstractGraphicalEditPart {

		@Override
		protected IFigure createFigure() {
			FreeformLayer layer = new FreeformLayer();
			layer.setLayoutManager(new FreeformLayout());
			layer.setBorder(new org.eclipse.draw2d.MarginBorder(DiagramLayouter.MARGIN));
			return layer;
		}

		@Override
		protected void createEditPolicies() {
			installEditPolicy(EditPolicy.LAYOUT_ROLE, new XYLayoutEditPolicy() {
				@Override
				protected EditPolicy createChildEditPolicy(EditPart child) {
					return new NonResizableEditPolicy();
				}

				@Override
				protected Command createChangeConstraintCommand(ChangeBoundsRequest request, EditPart child,
						Object constraint) {
					if (!(child.getModel() instanceof DiagramContent.Node node) || !(constraint instanceof Rectangle r)) {
						return null;
					}
					return new MoveCommand(node, r.getLocation());
				}

				@Override
				protected Command getCreateCommand(CreateRequest request) {
					return null;
				}
			});
		}

		@Override
		protected void refreshVisuals() {
			ConnectionLayer connections = (ConnectionLayer) getLayer(LayerConstants.CONNECTION_LAYER);
			if (connections != null && !(connections.getConnectionRouter() instanceof ShortestPathConnectionRouter)) {
				connections.setConnectionRouter(new ShortestPathConnectionRouter(getFigure()));
			}
		}

		@Override
		protected List<DiagramContent.Node> getModelChildren() {
			return ((DiagramModel) getModel()).topLevel();
		}
	}

	private final class MoveCommand extends Command {
		private final DiagramContent.Node node;
		private final Point to;

		MoveCommand(DiagramContent.Node node, Point to) {
			super("Move");
			this.node = node;
			this.to = to.getCopy();
		}

		@Override
		public void execute() {
			redo();
		}

		@Override
		public void redo() {
			mover.moved(node, to);
		}

		@Override
		public boolean canUndo() {
			return false;
		}
	}

	/** One object: its figure is a {@link NodeFigure}; nested nodes go in its compartment. */
	static final class NodePart extends AbstractGraphicalEditPart implements NodeEditPart {

		DiagramContent.Node node() {
			return (DiagramContent.Node) getModel();
		}

		@Override
		protected IFigure createFigure() {
			return new NodeFigure();
		}

		@Override
		public IFigure getContentPane() {
			return ((NodeFigure) getFigure()).getCompartment();
		}

		@Override
		protected void createEditPolicies() {
			if (node().parent() != null) {
				NonResizableEditPolicy selection = new NonResizableEditPolicy();
				selection.setDragAllowed(false);
				installEditPolicy(EditPolicy.PRIMARY_DRAG_ROLE, selection);
			}
		}

		@Override
		protected List<DiagramContent.Node> getModelChildren() {
			return diagram(this).content.children(node().object());
		}

		@Override
		protected List<DiagramContent.Edge> getModelSourceConnections() {
			return diagram(this).content.edges().stream().filter(edge -> edge.source() == node().object()).toList();
		}

		@Override
		protected List<DiagramContent.Edge> getModelTargetConnections() {
			return diagram(this).content.edges().stream().filter(edge -> edge.target() == node().object()).toList();
		}

		@Override
		protected void addChildVisual(EditPart childEditPart, int index) {
			super.addChildVisual(childEditPart, index);
			((NodeFigure) getFigure()).compartmentChanged();
		}

		@Override
		protected void removeChildVisual(EditPart childEditPart) {
			super.removeChildVisual(childEditPart);
			((NodeFigure) getFigure()).compartmentChanged();
		}

		@Override
		protected void refreshVisuals() {
			DiagramModel model = diagram(this);
			EObject object = node().object();
			NodeFigure figure = (NodeFigure) getFigure();
			Style style = node().style();
			figure.style(style.shape(), style.width(), style.height(),
					model.color(style.foreground(), ColorConstants.darkGray),
					model.color(style.background(), ColorConstants.white));
			figure.show(model.text(object), model.image(object), model.toolTip(object));
			if (node().parent() == null) {
				Point location = model.locations.get(object);
				((AbstractGraphicalEditPart) getParent()).setLayoutConstraint(this, figure,
						new Rectangle(location == null ? new Point(DiagramLayouter.MARGIN, DiagramLayouter.MARGIN)
								: location, figure.getPreferredSize()));
			}
		}

		ConnectionAnchor anchor() {
			NodeFigure figure = (NodeFigure) getFigure();
			return figure.getShape() == NodeShape.ELLIPSE ? new EllipseAnchor(figure) : new ChopboxAnchor(figure);
		}

		@Override
		public ConnectionAnchor getSourceConnectionAnchor(ConnectionEditPart connection) {
			return anchor();
		}

		@Override
		public ConnectionAnchor getTargetConnectionAnchor(ConnectionEditPart connection) {
			return anchor();
		}

		@Override
		public ConnectionAnchor getSourceConnectionAnchor(Request request) {
			return anchor();
		}

		@Override
		public ConnectionAnchor getTargetConnectionAnchor(Request request) {
			return anchor();
		}
	}

	/** One reference from one object to another, as a line. */
	static final class EdgePart extends AbstractConnectionEditPart {

		DiagramContent.Edge edge() {
			return (DiagramContent.Edge) getModel();
		}

		@Override
		protected IFigure createFigure() {
			return new PolylineConnection();
		}

		@Override
		protected void createEditPolicies() {
			installEditPolicy(EditPolicy.CONNECTION_ENDPOINTS_ROLE, new ConnectionEndpointEditPolicy());
		}

		@Override
		protected void refreshVisuals() {
			DiagramModel model = diagram(this);
			Style style = edge().style();
			PolylineConnection line = (PolylineConnection) getFigure();
			line.setLineStyle(switch (style.lineStyle() == null ? LineStyle.SOLID : style.lineStyle()) {
			case SOLID -> SWT.LINE_SOLID;
			case DASHED -> SWT.LINE_DASH;
			case DOTTED -> SWT.LINE_DOT;
			});
			line.setLineWidth(style.lineWidth() == null ? 1 : style.lineWidth());
			line.setForegroundColor(model.color(style.foreground(), ColorConstants.gray));
			line.setTargetDecoration(switch (style.arrow() == null ? Arrow.OPEN : style.arrow()) {
			case OPEN -> new PolylineDecoration();
			case CLOSED -> new PolygonDecoration();
			case DIAMOND -> diamond();
			case NONE -> null;
			});
			String name = edge().definition().reference().getName();
			line.setToolTip(new Label(model.text(edge().source()) + " " + name + " " + model.text(edge().target())));
		}

		private static PolygonDecoration diamond() {
			PolygonDecoration diamond = new PolygonDecoration();
			PointList points = new PointList();
			points.addPoint(0, 0);
			points.addPoint(-1, 1);
			points.addPoint(-2, 0);
			points.addPoint(-1, -1);
			diamond.setTemplate(points);
			diamond.setScale(7, 4);
			return diamond;
		}
	}
}
