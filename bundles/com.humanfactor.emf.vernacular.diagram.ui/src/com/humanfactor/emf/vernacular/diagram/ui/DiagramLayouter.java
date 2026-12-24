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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.swt.widgets.Item;
import org.eclipse.zest.layouts.LayoutAlgorithm;
import org.eclipse.zest.layouts.algorithms.GridLayoutAlgorithm;
import org.eclipse.zest.layouts.algorithms.RadialLayoutAlgorithm;
import org.eclipse.zest.layouts.algorithms.SpringLayoutAlgorithm;
import org.eclipse.zest.layouts.algorithms.TreeLayoutAlgorithm;
import org.eclipse.zest.layouts.dataStructures.DisplayIndependentDimension;
import org.eclipse.zest.layouts.dataStructures.DisplayIndependentPoint;
import org.eclipse.zest.layouts.dataStructures.DisplayIndependentRectangle;
import org.eclipse.zest.layouts.interfaces.ConnectionLayout;
import org.eclipse.zest.layouts.interfaces.ContextListener;
import org.eclipse.zest.layouts.interfaces.EntityLayout;
import org.eclipse.zest.layouts.interfaces.ExpandCollapseManager;
import org.eclipse.zest.layouts.interfaces.GraphStructureListener;
import org.eclipse.zest.layouts.interfaces.LayoutContext;
import org.eclipse.zest.layouts.interfaces.LayoutListener;
import org.eclipse.zest.layouts.interfaces.NodeLayout;
import org.eclipse.zest.layouts.interfaces.PruningListener;
import org.eclipse.zest.layouts.interfaces.SubgraphLayout;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramLayout;

/**
 * Places a diagram's top-level nodes with one of Zest's layout algorithms. It
 * needs no display: give it each node's size and the links between nodes, and
 * it answers each node's top left corner, all at or right and below
 * {@link #MARGIN}. A manual layout places nodes on a grid, for those not
 * moved by hand yet.
 *
 * @param <N> what identifies a node
 */
public final class DiagramLayouter<N> {

	/** The space left at the diagram's top and left. */
	public static final int MARGIN = 20;
	private static final int GAP = 40;
	private static final int MOST_PASSES = 200;

	private final Map<N, Dimension> sizes = new LinkedHashMap<>();
	private final List<Object[]> links = new ArrayList<>();

	/** Adds a node with its size. */
	public DiagramLayouter<N> node(N node, Dimension size) {
		sizes.put(node, size.getCopy());
		return this;
	}

	/** Adds a link from one node to another; links to nodes not added are ignored. */
	public DiagramLayouter<N> link(N source, N target) {
		if (sizes.containsKey(source) && sizes.containsKey(target) && source != target) {
			links.add(new Object[] { source, target });
		}
		return this;
	}

	/** Each node's top left corner, in the order the nodes were added. */
	public Map<N, Point> arrange(DiagramLayout layout) {
		Map<N, Point> result = new LinkedHashMap<>();
		if (sizes.isEmpty()) {
			return result;
		}
		Context context = new Context();
		context.algorithm = switch (layout) {
		case TREE -> new TreeLayoutAlgorithm(TreeLayoutAlgorithm.TOP_DOWN,
				new Dimension(context.cellWidth + GAP, context.cellHeight + GAP));
		case SPRING -> spring();
		case RADIAL -> new RadialLayoutAlgorithm();
		case GRID, MANUAL -> new GridLayoutAlgorithm();
		};
		context.algorithm.setLayoutContext(context);
		context.algorithm.applyLayout(true);
		separate(context.nodes);
		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		for (Node node : context.nodes) {
			minX = Math.min(minX, node.x - node.width / 2);
			minY = Math.min(minY, node.y - node.height / 2);
		}
		for (Node node : context.nodes) {
			@SuppressWarnings("unchecked")
			N key = (N) node.key;
			result.put(key, new Point((int) Math.round(node.x - node.width / 2 - minX) + MARGIN,
					(int) Math.round(node.y - node.height / 2 - minY) + MARGIN));
		}
		return result;
	}

	/**
	 * Pushes nodes that cover each other apart, each pair the shorter way: a spring
	 * layout draws linked nodes together whatever their size. Others stay.
	 */
	private void separate(List<Node> nodes) {
		boolean moved = true;
		for (int pass = 0; moved && pass < MOST_PASSES; pass++) {
			moved = false;
			for (int i = 0; i < nodes.size(); i++) {
				for (int j = i + 1; j < nodes.size(); j++) {
					Node one = nodes.get(i);
					Node other = nodes.get(j);
					double dx = other.x - one.x;
					double dy = other.y - one.y;
					double width = (one.width + other.width) / 2;
					double height = (one.height + other.height) / 2;
					if (Math.abs(dx) >= width || Math.abs(dy) >= height) {
						continue;
					}
					moved = true;
					double across = width + GAP - Math.abs(dx);
					double down = height + GAP - Math.abs(dy);
					if (across < down) {
						double by = (dx < 0 ? -across : across) / 2;
						one.x -= by;
						other.x += by;
					} else {
						double by = (dy < 0 ? -down : down) / 2;
						one.y -= by;
						other.y += by;
					}
				}
			}
		}
	}

	private static SpringLayoutAlgorithm spring() {
		SpringLayoutAlgorithm spring = new SpringLayoutAlgorithm();
		spring.setIterations(300);
		spring.setSpringTimeout(2000);
		spring.setRandom(false);
		return spring;
	}

	private final class Context implements LayoutContext {
		final List<Node> nodes = new ArrayList<>();
		final List<Link> connections = new ArrayList<>();
		final int cellWidth;
		final int cellHeight;
		LayoutAlgorithm algorithm;

		Context() {
			int width = 0;
			int height = 0;
			for (Dimension size : sizes.values()) {
				width = Math.max(width, size.width);
				height = Math.max(height, size.height);
			}
			cellWidth = width;
			cellHeight = height;
			Map<N, Node> byKey = new LinkedHashMap<>();
			int columns = (int) Math.ceil(Math.sqrt(sizes.size()));
			int i = 0;
			for (Map.Entry<N, Dimension> entry : sizes.entrySet()) {
				Node node = new Node(entry.getKey(), entry.getValue());
				// A starting grid, so algorithms that move nodes from where they are start apart.
				node.x = (i % columns) * (cellWidth + GAP) + cellWidth / 2.0;
				node.y = (i / columns) * (cellHeight + GAP) + cellHeight / 2.0;
				i++;
				nodes.add(node);
				byKey.put(entry.getKey(), node);
			}
			for (Object[] link : links) {
				Link connection = new Link(byKey.get(link[0]), byKey.get(link[1]));
				connections.add(connection);
				connection.source.outgoing.add(connection);
				connection.target.incoming.add(connection);
			}
		}

		@Override
		public NodeLayout[] getNodes() {
			return nodes.toArray(NodeLayout[]::new);
		}

		@Override
		public ConnectionLayout[] getConnections() {
			return connections.toArray(ConnectionLayout[]::new);
		}

		@Override
		public EntityLayout[] getEntities() {
			return getNodes();
		}

		@Override
		public ConnectionLayout[] getConnections(EntityLayout source, EntityLayout target) {
			return connections.stream()
					.filter(c -> c.source == source && c.target == target
							|| c.source == target && c.target == source)
					.toArray(ConnectionLayout[]::new);
		}

		@Override
		public DisplayIndependentRectangle getBounds() {
			int columns = (int) Math.ceil(Math.sqrt(nodes.size()));
			double side = Math.max(columns, 2) * (Math.max(cellWidth, cellHeight) + GAP) * 1.5;
			return new DisplayIndependentRectangle(0, 0, side, side);
		}

		@Override
		public boolean isBoundsExpandable() {
			return true;
		}

		@Override
		public SubgraphLayout[] getSubgraphs() {
			return new SubgraphLayout[0];
		}

		@Override
		public SubgraphLayout createSubgraph(NodeLayout[] subgraphNodes) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean isPruningEnabled() {
			return false;
		}

		@Override
		public boolean isBackgroundLayoutEnabled() {
			return false;
		}

		@Override
		public void setMainLayoutAlgorithm(LayoutAlgorithm main) {
			algorithm = main;
		}

		@Override
		public LayoutAlgorithm getMainLayoutAlgorithm() {
			return algorithm;
		}

		@Override
		public void setExpandCollapseManager(ExpandCollapseManager manager) {
		}

		@Override
		public ExpandCollapseManager getExpandCollapseManager() {
			return null;
		}

		@Override
		public void addLayoutListener(LayoutListener listener) {
		}

		@Override
		public void removeLayoutListener(LayoutListener listener) {
		}

		@Override
		public void addGraphStructureListener(GraphStructureListener listener) {
		}

		@Override
		public void removeGraphStructureListener(GraphStructureListener listener) {
		}

		@Override
		public void addContextListener(ContextListener listener) {
		}

		@Override
		public void removeContextListener(ContextListener listener) {
		}

		@Override
		public void addPruningListener(PruningListener listener) {
		}

		@Override
		public void removePruningListener(PruningListener listener) {
		}

		@Override
		public void flushChanges(boolean animate) {
		}
	}

	// Zest's locations are a node's center.
	private static final class Node implements NodeLayout {
		final Object key;
		final double width;
		final double height;
		double x;
		double y;
		final List<Link> incoming = new ArrayList<>();
		final List<Link> outgoing = new ArrayList<>();

		Node(Object key, Dimension size) {
			this.key = key;
			this.width = size.width;
			this.height = size.height;
		}

		@Override
		public DisplayIndependentPoint getLocation() {
			return new DisplayIndependentPoint(x, y);
		}

		@Override
		public void setLocation(double newX, double newY) {
			if (!Double.isNaN(newX) && !Double.isNaN(newY)) {
				x = newX;
				y = newY;
			}
		}

		@Override
		public DisplayIndependentDimension getSize() {
			return new DisplayIndependentDimension(width, height);
		}

		@Override
		public void setSize(double newWidth, double newHeight) {
			// Sizes come from the nodes' figures.
		}

		@Override
		public double getPreferredAspectRatio() {
			return 0;
		}

		@Override
		public boolean isResizable() {
			return false;
		}

		@Override
		public boolean isMovable() {
			return true;
		}

		@Override
		public EntityLayout[] getSuccessingEntities() {
			return getSuccessingNodes();
		}

		@Override
		public EntityLayout[] getPredecessingEntities() {
			return getPredecessingNodes();
		}

		@Override
		public Item[] getItems() {
			return new Item[0];
		}

		@Override
		public boolean isPrunable() {
			return false;
		}

		@Override
		public boolean isPruned() {
			return false;
		}

		@Override
		public SubgraphLayout getSubgraph() {
			return null;
		}

		@Override
		public void prune(SubgraphLayout subgraph) {
		}

		@Override
		public NodeLayout[] getSuccessingNodes() {
			return outgoing.stream().map(link -> link.target).distinct().toArray(NodeLayout[]::new);
		}

		@Override
		public NodeLayout[] getPredecessingNodes() {
			return incoming.stream().map(link -> link.source).distinct().toArray(NodeLayout[]::new);
		}

		@Override
		public ConnectionLayout[] getIncomingConnections() {
			return incoming.toArray(ConnectionLayout[]::new);
		}

		@Override
		public ConnectionLayout[] getOutgoingConnections() {
			return outgoing.toArray(ConnectionLayout[]::new);
		}

		@Override
		public void setMinimized(boolean minimized) {
		}

		@Override
		public boolean isMinimized() {
			return false;
		}
	}

	private static final class Link implements ConnectionLayout {
		final Node source;
		final Node target;

		Link(Node source, Node target) {
			this.source = source;
			this.target = target;
		}

		@Override
		public NodeLayout getSource() {
			return source;
		}

		@Override
		public NodeLayout getTarget() {
			return target;
		}

		@Override
		public double getWeight() {
			return 1;
		}

		@Override
		public boolean isDirected() {
			return true;
		}

		@Override
		public void setVisible(boolean visible) {
		}

		@Override
		public boolean isVisible() {
			return true;
		}
	}
}
