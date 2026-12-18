/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.diagram;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.ecore.EObject;

/**
 * What a diagram shows for a root object, as the model was when it was
 * computed: its nodes, outer ones first and each object once, and the edges
 * between them.
 *
 * @param diagram the diagram
 * @param root    the object it's opened on
 * @param nodes   the nodes, in the order their definitions and paths give them
 * @param edges   the edges, from nodes to nodes
 */
public record DiagramContent(DiagramDefinition diagram, EObject root, List<Node> nodes, List<Edge> edges) {

	public DiagramContent {
		Objects.requireNonNull(diagram, "diagram");
		Objects.requireNonNull(root, "root");
		nodes = List.copyOf(nodes);
		edges = List.copyOf(edges);
	}

	/**
	 * An object shown as a box.
	 *
	 * @param object     the object
	 * @param definition the node definition that shows it
	 * @param parent     the object of the node it's nested in, or {@code null} for
	 *                   one at the top
	 */
	public record Node(EObject object, NodeDefinition definition, EObject parent) {

		/** Its style now. */
		public Style style() {
			return definition.styleOf(object);
		}
	}

	/**
	 * A reference shown as a line.
	 *
	 * @param source     the object it starts at
	 * @param target     the object it ends at
	 * @param definition the edge definition that shows it
	 */
	public record Edge(EObject source, EObject target, EdgeDefinition definition) {

		/** Its style now. */
		public Style style() {
			return definition.styleOf(source);
		}
	}

	static DiagramContent of(DiagramDefinition diagram, EObject root) {
		Map<EObject, Node> shown = new LinkedHashMap<>();
		add(diagram.nodes(), root, null, shown);
		List<Edge> edges = new ArrayList<>();
		Map<EObject, Boolean> seen = new IdentityHashMap<>();
		for (Node node : shown.values()) {
			for (EdgeDefinition edge : diagram.edges()) {
				if (!edge.source().isInstance(node.object())) {
					continue;
				}
				Object value = node.object().eGet(edge.reference());
				Collection<?> targets = value instanceof Collection<?> many ? many
						: value == null ? List.of() : List.of(value);
				seen.clear();
				for (Object target : targets) {
					if (target instanceof EObject object && shown.containsKey(object) && seen.put(object, true) == null) {
						edges.add(new Edge(node.object(), object, edge));
					}
				}
			}
		}
		return new DiagramContent(diagram, root, new ArrayList<>(shown.values()), edges);
	}

	private static void add(List<NodeDefinition> definitions, EObject from, EObject parent, Map<EObject, Node> shown) {
		for (NodeDefinition definition : definitions) {
			for (Object value : definition.path().reach(from)) {
				if (definition.shows(value) && !shown.containsKey(value)) {
					EObject object = (EObject) value;
					shown.put(object, new Node(object, definition, parent));
					add(definition.nodes(), object, object, shown);
				}
			}
		}
	}

	/** The node showing an object, or {@code null}. */
	public Node node(EObject object) {
		for (Node node : nodes) {
			if (node.object() == object) {
				return node;
			}
		}
		return null;
	}

	/** The nodes nested directly in an object's node, or at the top for {@code null}. */
	public List<Node> children(EObject parent) {
		return nodes.stream().filter(node -> node.parent() == parent).toList();
	}
}
