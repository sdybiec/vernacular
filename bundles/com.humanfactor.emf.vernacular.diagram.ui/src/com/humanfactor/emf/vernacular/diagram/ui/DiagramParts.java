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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.draw2d.ChopboxAnchor;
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
import org.eclipse.gef.AccessibleEditPart;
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
import org.eclipse.gef.RequestConstants;
import org.eclipse.gef.editpolicies.ConnectionEditPolicy;
import org.eclipse.gef.editpolicies.ConnectionEndpointEditPolicy;
import org.eclipse.gef.editpolicies.DirectEditPolicy;
import org.eclipse.gef.editpolicies.GraphicalNodeEditPolicy;
import org.eclipse.gef.editpolicies.LayoutEditPolicy;
import org.eclipse.gef.editpolicies.NonResizableEditPolicy;
import org.eclipse.gef.editpolicies.XYLayoutEditPolicy;
import org.eclipse.gef.requests.ChangeBoundsRequest;
import org.eclipse.gef.requests.CreateConnectionRequest;
import org.eclipse.gef.requests.CreateRequest;
import org.eclipse.gef.requests.DirectEditRequest;
import org.eclipse.gef.requests.GroupRequest;
import org.eclipse.gef.requests.ReconnectRequest;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleControlEvent;
import org.eclipse.swt.accessibility.AccessibleEvent;
import com.humanfactor.emf.vernacular.diagram.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.diagram.Arrow;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.LineStyle;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.NodeShape;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.edit.ui.ModelColors;

/** A diagram's edit parts: the diagram, its nodes and its edges. */
final class DiagramParts implements EditPartFactory {

	private final DiagramPane pane;

	DiagramParts(DiagramPane pane) {
		this.pane = pane;
	}

	/** A model command as a diagram command, or {@code null} when it can't run. */
	Command model(org.eclipse.emf.common.command.Command command) {
		return command != null && command.canExecute() ? new ModelCommand(command) : null;
	}

	/** Runs a model command on the document's command stack, so its Undo is the document's. */
	final class ModelCommand extends Command {
		private final org.eclipse.emf.common.command.Command command;

		ModelCommand(org.eclipse.emf.common.command.Command command) {
			super(command.getLabel());
			this.command = command;
		}

		@Override
		public boolean canExecute() {
			return command.canExecute();
		}

		@Override
		public void execute() {
			pane.getEditingDomain().getCommandStack().execute(command);
		}

		@Override
		public boolean canUndo() {
			return false;
		}
	}

	/** Creates an object of a node, through the new-object wizard where its class has one. */
	final class CreateCommand extends Command {
		private final EObject owner;
		private final NodeDefinition definition;
		private final Point location;

		CreateCommand(EObject owner, NodeDefinition definition, Point location) {
			super(Messages.DiagramParts_create);
			this.owner = owner;
			this.definition = definition;
			this.location = location == null ? null : location.getCopy();
		}

		@Override
		public void execute() {
			pane.createNode(owner, definition, location);
		}

		@Override
		public boolean canUndo() {
			return false;
		}
	}

	/** The first half of connecting: the edge and the object the line starts at. */
	static final class StartCommand extends Command {
		final EdgeDefinition edge;
		final EObject source;

		StartCommand(EdgeDefinition edge, EObject source) {
			super(Messages.DiagramParts_connect);
			this.edge = edge;
			this.source = source;
		}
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
			layer.setOpaque(true); // the canvas: light under a light diagram, whatever the theme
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
					if (!(request.getNewObject() instanceof NodeDefinition definition)
							|| !pane.getDiagram().nodes().contains(definition)
							|| definition.creationReference() == null
							|| VernacularCommands.refusalFor(pane.getRoot()) != null) {
						return null;
					}
					Object constraint = getConstraintFor(request);
					return new CreateCommand(pane.getRoot(), definition,
							constraint instanceof Rectangle r ? r.getLocation() : null);
				}
			});
		}

		@Override
		protected void refreshVisuals() {
			getFigure().setBackgroundColor(((DiagramModel) getModel()).color(ModelColors.DIAGRAM_BACKGROUND));
			ConnectionLayer connections = (ConnectionLayer) getLayer(LayerConstants.CONNECTION_LAYER);
			if (connections != null && !(connections.getConnectionRouter() instanceof ShortestPathConnectionRouter)) {
				connections.setConnectionRouter(new ShortestPathConnectionRouter(getFigure()));
			}
		}

		@Override
		protected List<DiagramContent.Node> getModelChildren() {
			return ((DiagramModel) getModel()).topLevel();
		}

		private final AccessibleEditPart accessible = new AccessibleGraphicalEditPart() {
			@Override
			public void getName(AccessibleEvent e) {
				e.result = ((DiagramModel) getModel()).name();
			}

			@Override
			public void getRole(AccessibleControlEvent e) {
				e.detail = ACC.ROLE_LIST;
			}

			/** The nodes and then the lines, which GEF leaves out. */
			@Override
			public void getChildren(AccessibleControlEvent e) {
				e.children = parts().stream().map(part -> part.getAdapter(AccessibleEditPart.class).getAccessibleID())
						.toArray();
			}

			@Override
			public void getChildCount(AccessibleControlEvent e) {
				e.detail = parts().size();
			}

			private List<EditPart> parts() {
				List<EditPart> parts = new ArrayList<>(DiagramPart.this.getChildren());
				for (DiagramContent.Edge edge : ((DiagramModel) getModel()).content.edges()) {
					if (getViewer().getEditPartForModel(edge) instanceof EdgePart line) {
						parts.add(line);
					}
				}
				return parts;
			}
		};

		@Override
		protected AccessibleEditPart getAccessibleEditPart() {
			return accessible;
		}
	}

	private final class MoveCommand extends Command {
		private final DiagramContent.Node node;
		private final Point to;

		MoveCommand(DiagramContent.Node node, Point to) {
			super(Messages.DiagramParts_move);
			this.node = node;
			this.to = to.getCopy();
		}

		@Override
		public void execute() {
			redo();
		}

		@Override
		public void redo() {
			pane.moved(node, to);
		}

		@Override
		public boolean canUndo() {
			return false;
		}
	}

	/** One object: its figure is a {@link NodeFigure}; nested nodes go in its compartment. */
	final class NodePart extends AbstractGraphicalEditPart implements NodeEditPart {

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
			installEditPolicy(EditPolicy.LAYOUT_ROLE, new NestedPolicy());
			installEditPolicy(EditPolicy.GRAPHICAL_NODE_ROLE, new ConnectPolicy());
			installEditPolicy(EditPolicy.DIRECT_EDIT_ROLE, new RenamePolicy());
		}

		@Override
		public void performRequest(Request request) {
			if (RequestConstants.REQ_DIRECT_EDIT.equals(request.getType())
					|| RequestConstants.REQ_OPEN.equals(request.getType())) {
				pane.directEdit(node().object());
			}
		}

		/** Creates nested objects inside this node; nested nodes aren't moved by hand. */
		private final class NestedPolicy extends LayoutEditPolicy {
			@Override
			protected EditPolicy createChildEditPolicy(EditPart child) {
				NonResizableEditPolicy selection = new NonResizableEditPolicy();
				selection.setDragAllowed(false);
				return selection;
			}

			@Override
			protected Command getCreateCommand(CreateRequest request) {
				if (!(request.getNewObject() instanceof NodeDefinition definition)
						|| !node().definition().nodes().contains(definition)
						|| definition.creationReference() == null
						|| VernacularCommands.refusalFor(node().object()) != null) {
					return null;
				}
				return new CreateCommand(node().object(), definition, null);
			}

			@Override
			public EditPart getTargetEditPart(Request request) {
				// Lets a tool for something this node doesn't hold pass through to the diagram.
				return RequestConstants.REQ_CREATE.equals(request.getType()) && getCreateCommand((CreateRequest) request) == null
						? null
						: super.getTargetEditPart(request);
			}

			@Override
			protected Command getMoveChildrenCommand(Request request) {
				return null;
			}
		}

		/** Connects this node to another, and moves either end of a line onto it. */
		private final class ConnectPolicy extends GraphicalNodeEditPolicy {
			@Override
			protected Command getConnectionCreateCommand(CreateConnectionRequest request) {
				if (request.getNewObject() instanceof EdgeDefinition edge
						&& pane.getDiagram().connectionTools().contains(edge)
						&& edge.source().isInstance(node().object())) {
					StartCommand start = new StartCommand(edge, node().object());
					request.setStartCommand(start);
					return start;
				}
				return null;
			}

			@Override
			protected Command getConnectionCompleteCommand(CreateConnectionRequest request) {
				return request.getStartCommand() instanceof StartCommand start
						? model(DiagramCommands.connect(pane.getEditingDomain(), start.edge, start.source,
								node().object()))
						: null;
			}

			@Override
			protected Command getReconnectSourceCommand(ReconnectRequest request) {
				return request.getConnectionEditPart().getModel() instanceof DiagramContent.Edge edge
						? model(DiagramCommands.reconnectSource(pane.getEditingDomain(), edge, node().object()))
						: null;
			}

			@Override
			protected Command getReconnectTargetCommand(ReconnectRequest request) {
				return request.getConnectionEditPart().getModel() instanceof DiagramContent.Edge edge
						? model(DiagramCommands.reconnectTarget(pane.getEditingDomain(), edge, node().object()))
						: null;
			}
		}

		/** Renames this node in place, as its label's first attribute. */
		private final class RenamePolicy extends DirectEditPolicy {
			@Override
			protected Command getDirectEditCommand(DirectEditRequest request) {
				Object value = request.getCellEditor().getValue();
				return model(DiagramCommands.rename(pane.getEditingDomain(), node().object(),
						value == null ? "" : value.toString()));
			}

			@Override
			protected void showCurrentEditValue(DirectEditRequest request) {
				// The cell editor shows what is typed.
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
					model.foreground(style, ModelColors.DIAGRAM_TEXT), model.background(style),
					model.color(ModelColors.DIAGRAM_READ_ONLY));
			String refusal = VernacularCommands.refusalFor(object);
			String toolTip = model.toolTip(object);
			if (refusal != null && (toolTip == null || !toolTip.toLowerCase().contains(refusal.toLowerCase()))) {
				toolTip = (toolTip == null || toolTip.isBlank() ? "" : toolTip + "\n")
						+ NLS.bind(Messages.DiagramParts_readOnly, refusal);
			}
			figure.show(model.text(object), model.image(object), toolTip);
			figure.setReadOnly(refusal != null);
			if (node().parent() == null) {
				Point location = model.locations.get(object);
				((AbstractGraphicalEditPart) getParent()).setLayoutConstraint(this, figure,
						new Rectangle(location == null ? new Point(DiagramLayouter.MARGIN, DiagramLayouter.MARGIN)
								: location, figure.getPreferredSize()));
			}
		}

		private final AccessibleEditPart accessible = new AccessibleGraphicalEditPart() {
			@Override
			public void getName(AccessibleEvent e) {
				e.result = diagram(NodePart.this).text(node().object());
			}

			/** The lines from it, and why it can't be changed. */
			@Override
			public void getDescription(AccessibleEvent e) {
				DiagramModel model = diagram(NodePart.this);
				List<String> said = new ArrayList<>(getModelSourceConnections().stream()
						.map(edge -> DisplayNames.name(edge.definition().reference()) + ": " + model.text(edge.target())).toList());
				String refusal = VernacularCommands.refusalFor(node().object());
				if (refusal != null) {
					said.add(NLS.bind(Messages.DiagramParts_readOnly, refusal));
				}
				e.result = said.isEmpty() ? null : String.join("; ", said);
			}
		};

		@Override
		protected AccessibleEditPart getAccessibleEditPart() {
			return accessible;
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
	final class EdgePart extends AbstractConnectionEditPart {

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
			installEditPolicy(EditPolicy.CONNECTION_ROLE, new ConnectionEditPolicy() {
				@Override
				protected Command getDeleteCommand(GroupRequest request) {
					return model(DiagramCommands.disconnect(pane.getEditingDomain(), edge()));
				}
			});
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
			line.setForegroundColor(model.foreground(style, ModelColors.DIAGRAM_LINE));
			line.setTargetDecoration(switch (style.arrow() == null ? Arrow.OPEN : style.arrow()) {
			case OPEN -> new PolylineDecoration();
			case CLOSED -> new PolygonDecoration();
			case DIAMOND -> diamond();
			case NONE -> null;
			});
			String name = edge().definition().reference().getName();
			line.setToolTip(new Label(model.text(edge().source()) + " " + name + " " + model.text(edge().target())));
		}

		private final AccessibleEditPart accessible = new AccessibleGraphicalEditPart() {
			@Override
			public void getName(AccessibleEvent e) {
				e.result = diagram(EdgePart.this).describe(edge());
			}
		};

		@Override
		protected AccessibleEditPart getAccessibleEditPart() {
			return accessible;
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
