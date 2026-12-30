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
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * A diagram that any object of a class, or of a subclass, can be opened as:
 * which objects it shows as nodes, which references as edges, and how it's laid
 * out. It's declared in code, in the Vernacular model file, or by a
 * {@code diagram} presentation annotation, and {@link Diagrams} finds it.
 *
 * <pre>
 * DiagramDefinition.on(library, "Writers and books")
 *         .layout(DiagramLayout.SPRING)
 *         .node("writers")
 *         .node("books", book -&gt; book.when("lost", Style.of().foreground("#c00000")))
 *         .edge(book, "author")
 *         .build();
 * </pre>
 *
 * @param name      the name shown to users, unique among the class's diagrams
 * @param rootClass the class of the objects it can be opened on
 * @param layout    how it places its nodes
 * @param nodes     the nodes, with paths from the root object
 * @param edges     the references shown as lines
 */
public record DiagramDefinition(String name, EClass rootClass, DiagramLayout layout, List<NodeDefinition> nodes,
		List<EdgeDefinition> edges) {

	public DiagramDefinition {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("a diagram needs a name");
		}
		name = name.strip();
		Objects.requireNonNull(rootClass, "rootClass");
		layout = layout == null ? DiagramLayout.TREE : layout;
		nodes = List.copyOf(nodes);
		edges = List.copyOf(edges);
	}

	/** Starts declaring a diagram that objects of a class can be opened as. */
	public static Builder on(EClass rootClass, String name) {
		return new Builder(rootClass, name);
	}

	/** What the diagram shows for a root object, as the model is now. */
	public DiagramContent content(EObject root) {
		if (!rootClass.isInstance(root)) {
			throw new IllegalArgumentException("'" + name + "' is a diagram of " + rootClass.getName() + ", not of "
					+ root.eClass().getName());
		}
		return DiagramContent.of(this, root);
	}

	/** Every node, nested ones included, in declaration order. */
	public List<NodeDefinition> allNodes() {
		List<NodeDefinition> all = new ArrayList<>();
		collect(nodes, all);
		return all;
	}

	private static void collect(List<NodeDefinition> nodes, List<NodeDefinition> all) {
		for (NodeDefinition node : nodes) {
			all.add(node);
			collect(node.nodes(), all);
		}
	}

	/**
	 * Whether the diagram can be shown on a dark canvas: every color its nodes and
	 * edges declare, conditional ones included, has a value for the dark theme. One
	 * that can't keeps its light canvas in the dark theme.
	 */
	public boolean isForDarkTheme() {
		return allNodes().stream().allMatch(node -> isForDarkTheme(node.style(), node.styles()))
				&& edges.stream().allMatch(edge -> isForDarkTheme(edge.style(), edge.styles()));
	}

	private static boolean isForDarkTheme(Style style, List<ConditionalStyle> styles) {
		return style.isForDarkTheme() && styles.stream().allMatch(each -> each.style().isForDarkTheme());
	}

	/** The nodes the palette has a creation tool for. */
	public List<NodeDefinition> creationTools() {
		return allNodes().stream().filter(node -> node.creationReference() != null).toList();
	}

	/** The edges the palette has a connection tool for. */
	public List<EdgeDefinition> connectionTools() {
		return edges.stream().filter(EdgeDefinition::canConnect).toList();
	}

	@Override
	public String toString() {
		return name;
	}

	/** Declares a diagram's nodes, edges and layout. */
	public static final class Builder {

		private final EClass rootClass;
		private final String name;
		private DiagramLayout layout = DiagramLayout.TREE;
		private final List<NodeDefinition> nodes = new ArrayList<>();
		private final List<EdgeDefinition> edges = new ArrayList<>();

		private Builder(EClass rootClass, String name) {
			this.rootClass = Objects.requireNonNull(rootClass, "rootClass");
			this.name = name;
		}

		public Builder layout(DiagramLayout value) {
			this.layout = Objects.requireNonNull(value, "layout");
			return this;
		}

		/** Shows the objects a path from the root reaches as nodes. */
		public Builder node(String path) {
			return node(path, node -> {
			});
		}

		/** Shows the objects a path from the root reaches as nodes, as {@code configure} sets them up. */
		public Builder node(String path, Consumer<NodeBuilder> configure) {
			nodes.add(NodeBuilder.build(rootClass, path, configure));
			return this;
		}

		/** Shows a reference of a class as lines. */
		public Builder edge(EClass source, String reference) {
			return edge(source, reference, edge -> {
			});
		}

		/** Shows a reference of a class as lines, as {@code configure} sets them up. */
		public Builder edge(EClass source, String reference, Consumer<EdgeBuilder> configure) {
			EdgeBuilder edge = new EdgeBuilder(source, reference);
			configure.accept(edge);
			edges.add(edge.build());
			return this;
		}

		/**
		 * The diagram.
		 *
		 * @throws IllegalArgumentException if it has no nodes, or an edge starts or
		 *                                  ends at a class no node shows
		 */
		public DiagramDefinition build() {
			DiagramDefinition diagram = new DiagramDefinition(name, rootClass, layout, nodes, edges);
			if (nodes.isEmpty()) {
				throw new IllegalArgumentException("the diagram '" + diagram.name() + "' has no nodes");
			}
			List<EClass> shown = diagram.allNodes().stream().map(NodeDefinition::objectClass).toList();
			for (EdgeDefinition edge : edges) {
				String what = edge.source().getName() + "." + edge.reference().getName();
				if (!related(edge.source(), shown)) {
					throw new IllegalArgumentException(what + " starts at " + edge.source().getName()
							+ ", which no node of the diagram '" + diagram.name() + "' shows");
				}
				if (!related(edge.target(), shown)) {
					throw new IllegalArgumentException(what + " ends at " + edge.target().getName()
							+ ", which no node of the diagram '" + diagram.name() + "' shows");
				}
			}
			return diagram;
		}

		private static boolean related(EClass eClass, List<EClass> shown) {
			return shown.stream().anyMatch(node -> node.isSuperTypeOf(eClass) || eClass.isSuperTypeOf(node));
		}
	}

	/** Sets up a node: the class shown, its tool, its style and the nodes nested in it. */
	public static final class NodeBuilder {

		private final EClass from;
		private final ModelPath path;
		private EClass type;
		private Boolean tool;
		private String toolLabel;
		private Object toolImage;
		private Style style = Style.NONE;
		private final List<String> conditions = new ArrayList<>();
		private final List<Style> conditionStyles = new ArrayList<>();
		private final List<NodeDefinition> nodes = new ArrayList<>();

		private NodeBuilder(EClass from, String path) {
			this.from = from;
			if (path == null || path.isBlank()) {
				throw new IllegalArgumentException("a node has no path");
			}
			this.path = ModelPath.parse(from, path.strip());
			NodeDefinition.reached(this.path);
		}

		static NodeDefinition build(EClass from, String path, Consumer<NodeBuilder> configure) {
			NodeBuilder node = new NodeBuilder(from, path);
			configure.accept(node);
			return node.build();
		}

		/** Shows only objects of a class, or a subclass, that the path reaches. */
		public NodeBuilder type(EClass value) {
			EClass reached = NodeDefinition.reached(path);
			if (value != null && !reached.isSuperTypeOf(value)) {
				throw new IllegalArgumentException("'" + path + "' reaches " + reached.getName() + ", and "
						+ value.getName() + " is not one");
			}
			this.type = value;
			return this;
		}

		/** Whether the palette has a tool for creating these objects; by default, when it can. */
		public NodeBuilder tool(boolean value) {
			this.tool = value;
			return this;
		}

		/** The name of the palette's tool, or {@code null} for the objects' class's name. */
		public NodeBuilder toolLabel(String label) {
			this.toolLabel = label;
			return this;
		}

		/** The icon of the palette's tool: anything EMF's image registry accepts, or {@code null} for the objects' class's icon. */
		public NodeBuilder toolImage(Object image) {
			this.toolImage = image;
			return this;
		}

		public NodeBuilder style(Style value) {
			this.style = Objects.requireNonNull(value, "style");
			return this;
		}

		/** Changes the style while a condition, as decorators write it, holds; later ones win. */
		public NodeBuilder when(String condition, Style value) {
			conditions.add(Objects.requireNonNull(condition, "condition"));
			conditionStyles.add(Objects.requireNonNull(value, "style"));
			return this;
		}

		/** Nests the objects a path from each of these objects reaches inside its box. */
		public NodeBuilder node(String nestedPath) {
			return node(nestedPath, node -> {
			});
		}

		/** Nests the objects a path from each of these objects reaches inside its box, as set up. */
		public NodeBuilder node(String nestedPath, Consumer<NodeBuilder> configure) {
			nodes.add(build(objectClass(), nestedPath, configure));
			return this;
		}

		private EClass objectClass() {
			return type != null ? type : NodeDefinition.reached(path);
		}

		private NodeDefinition build() {
			EClass objectClass = objectClass();
			List<ConditionalStyle> styles = new ArrayList<>();
			for (int i = 0; i < conditions.size(); i++) {
				styles.add(new ConditionalStyle(Preferences.condition(objectClass, conditions.get(i)), conditionStyles.get(i)));
			}
			return new NodeDefinition(path, objectClass, tool, toolLabel, toolImage, style, styles, nodes);
		}

		@Override
		public String toString() {
			return from.getName() + ": " + path;
		}
	}

	/** Sets up an edge: its tool and style. */
	public static final class EdgeBuilder {

		private final EClass source;
		private final EReference reference;
		private Boolean tool;
		private String toolLabel;
		private Object toolImage;
		private Style style = Style.NONE;
		private final List<ConditionalStyle> styles = new ArrayList<>();

		private EdgeBuilder(EClass source, String reference) {
			this.source = Objects.requireNonNull(source, "source");
			if (reference == null || reference.isBlank()) {
				throw new IllegalArgumentException("an edge of " + source.getName() + " names no reference");
			}
			EStructuralFeature feature = source.getEStructuralFeature(reference.strip());
			if (!(feature instanceof EReference found)) {
				throw new IllegalArgumentException(source.getName() + " has no reference '" + reference + "'");
			}
			this.reference = found;
		}

		/** Whether the palette has a tool for connecting nodes with this reference; by default, when it can. */
		public EdgeBuilder tool(boolean value) {
			this.tool = value;
			return this;
		}

		/** The name of the palette's tool, or {@code null} for the reference's name. */
		public EdgeBuilder toolLabel(String label) {
			this.toolLabel = label;
			return this;
		}

		/** The icon of the palette's tool: anything EMF's image registry accepts, or {@code null} for none. */
		public EdgeBuilder toolImage(Object image) {
			this.toolImage = image;
			return this;
		}

		public EdgeBuilder style(Style value) {
			this.style = Objects.requireNonNull(value, "style");
			return this;
		}

		/** Changes the style while a condition, read on the source object, holds; later ones win. */
		public EdgeBuilder when(String condition, Style value) {
			styles.add(new ConditionalStyle(Preferences.condition(source, condition), value));
			return this;
		}

		private EdgeDefinition build() {
			return new EdgeDefinition(source, reference, tool, toolLabel, toolImage, style, styles);
		}
	}
}
