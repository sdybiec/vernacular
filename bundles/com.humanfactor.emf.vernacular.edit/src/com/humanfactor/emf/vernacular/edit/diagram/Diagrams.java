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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;

/**
 * The diagrams objects can be opened as. Each is declared on the class of its
 * root object and applies to subclasses too; a document can have several.
 * <p>
 * A class's diagrams come from code first, then from the Vernacular model
 * file, then from its {@code diagram} presentation annotation, then from its
 * supertypes; where two have the same name, the first found wins.
 * <p>
 * The annotation is a shortcut for the simple cases, one diagram a line:
 *
 * <pre>
 * Writers and books: nodes writers, books { chapters }; edges Book.author; layout spring
 * Shelves: nodes shelves { books as Novel }
 * </pre>
 *
 * {@code nodes} lists paths from the root, each optionally {@code as} a class
 * and with nested nodes in braces; {@code edges} lists references as
 * {@code Class.reference}; {@code layout} is {@code tree}, {@code spring},
 * {@code grid}, {@code radial} or {@code manual}. Styles and tools need the file
 * or code.
 */
public final class Diagrams {

	/** The presentation annotation key holding a class's diagrams. */
	public static final String KEY = "diagram";

	private final boolean useAnnotations;
	private final Map<EClass, List<DiagramDefinition>> declared = new ConcurrentHashMap<>();

	private Diagrams(boolean useAnnotations) {
		this.useAnnotations = useAnnotations;
	}

	/** Diagrams declared in code, in Vernacular model files and by annotations. */
	public static Diagrams fromAnnotations() {
		return new Diagrams(true);
	}

	/** Diagrams declared in code only. */
	public static Diagrams none() {
		return new Diagrams(false);
	}

	/** Adds a diagram declared in code, replacing one of the same class and name. */
	public Diagrams add(DiagramDefinition diagram) {
		Objects.requireNonNull(diagram, "diagram");
		List<DiagramDefinition> list = declared.computeIfAbsent(diagram.rootClass(), c -> new CopyOnWriteArrayList<>());
		list.removeIf(existing -> existing.name().equals(diagram.name()));
		list.add(diagram);
		return this;
	}

	/**
	 * The diagrams an object of a class can be opened as, its own first.
	 *
	 * @throws IllegalArgumentException if a {@code diagram} annotation is
	 *                                  malformed
	 */
	public List<DiagramDefinition> getDiagrams(EClass eClass) {
		Map<String, DiagramDefinition> found = new LinkedHashMap<>();
		List<EClass> classes = new ArrayList<>();
		classes.add(eClass);
		classes.addAll(eClass.getEAllSuperTypes());
		for (EClass owner : classes) {
			for (DiagramDefinition diagram : own(owner)) {
				found.putIfAbsent(diagram.name(), diagram);
			}
		}
		return List.copyOf(found.values());
	}

	/** The diagram of a class with a name, or {@code null}. */
	public DiagramDefinition getDiagram(EClass eClass, String name) {
		for (DiagramDefinition diagram : getDiagrams(eClass)) {
			if (diagram.name().equals(name)) {
				return diagram;
			}
		}
		return null;
	}

	private List<DiagramDefinition> own(EClass owner) {
		List<DiagramDefinition> own = new ArrayList<>(declared.getOrDefault(owner, List.of()));
		if (useAnnotations) {
			FileSettings settings = FileSettings.of(owner);
			if (settings != null) {
				own.addAll(settings.getDiagrams(owner));
			}
			EAnnotation annotation = owner.getEAnnotation(Presentation.SOURCE);
			String value = annotation == null ? null : annotation.getDetails().get(KEY);
			if (value != null && !value.isBlank()) {
				own.addAll(parse(owner, value));
			}
		}
		return own;
	}

	/**
	 * Parses a {@code diagram} annotation's value: one diagram a line.
	 *
	 * @throws IllegalArgumentException naming the class and the problem
	 */
	public static List<DiagramDefinition> parse(EClass rootClass, String value) {
		List<DiagramDefinition> diagrams = new ArrayList<>();
		for (String line : value.split("\\R")) {
			if (line.isBlank()) {
				continue;
			}
			try {
				diagrams.add(parseLine(rootClass, line.strip()));
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException(rootClass.getName() + "'s diagram '" + line.strip() + "': "
						+ e.getMessage(), e);
			}
		}
		return diagrams;
	}

	private static DiagramDefinition parseLine(EClass rootClass, String line) {
		int colon = line.indexOf(':');
		if (colon <= 0) {
			throw new IllegalArgumentException("write the diagram's name, ':' and its nodes, as in "
					+ "'Writers and books: nodes writers, books'");
		}
		DiagramDefinition.Builder builder = DiagramDefinition.on(rootClass, line.substring(0, colon));
		for (String clause : split(line.substring(colon + 1), ';')) {
			String text = clause.strip();
			if (text.isEmpty()) {
				continue;
			}
			int space = text.indexOf(' ');
			String keyword = space < 0 ? text : text.substring(0, space);
			String rest = space < 0 ? "" : text.substring(space + 1).strip();
			switch (keyword) {
			case "nodes" -> {
				for (NodeSpec node : nodes(rest)) {
					builder.node(node.path, configure -> node.apply(configure, rootClass.getEPackage()));
				}
			}
			case "edges" -> {
				for (String edge : split(rest, ',')) {
					String name = edge.strip();
					int dot = name.lastIndexOf('.');
					if (dot <= 0) {
						throw new IllegalArgumentException("write an edge as Class.reference, not '" + name + "'");
					}
					builder.edge(eClass(rootClass.getEPackage(), name.substring(0, dot).strip()),
							name.substring(dot + 1).strip());
				}
			}
			case "layout" -> builder.layout(layout(rest));
			default -> throw new IllegalArgumentException("'" + keyword + "' is not nodes, edges or layout");
			}
		}
		return builder.build();
	}

	/** A layout's name, as the file and annotations write it. */
	public static DiagramLayout layout(String name) {
		for (DiagramLayout layout : DiagramLayout.values()) {
			if (layout.name().toLowerCase(Locale.ROOT).equals(name.strip().toLowerCase(Locale.ROOT))) {
				return layout;
			}
		}
		throw new IllegalArgumentException("'" + name + "' is not a layout: tree, spring, grid, radial or manual");
	}

	/** A class named in a package, or in a package its classes refer to. */
	static EClass eClass(EPackage ePackage, String name) {
		EClass eClass = ModelPackages.find(ePackage, name);
		if (eClass != null) {
			return eClass;
		}
		throw new IllegalArgumentException(ePackage.getName() + " has no class '" + name + "'");
	}

	/** A node of an annotation: a path, a class and nested nodes. */
	private record NodeSpec(String path, String type, List<NodeSpec> nested) {

		void apply(DiagramDefinition.NodeBuilder node, EPackage ePackage) {
			if (type != null) {
				node.type(eClass(ePackage, type));
			}
			for (NodeSpec child : nested) {
				node.node(child.path, configure -> child.apply(configure, ePackage));
			}
		}
	}

	private static List<NodeSpec> nodes(String text) {
		int[] at = { 0 };
		List<NodeSpec> nodes = nodes(text, at);
		if (at[0] < text.length()) {
			throw new IllegalArgumentException("'}' without '{' in the nodes");
		}
		return nodes;
	}

	private static List<NodeSpec> nodes(String text, int[] at) {
		List<NodeSpec> nodes = new ArrayList<>();
		StringBuilder item = new StringBuilder();
		List<NodeSpec> nested = List.of();
		while (at[0] < text.length()) {
			char c = text.charAt(at[0]);
			if (c == '{') {
				at[0]++;
				nested = nodes(text, at);
				if (at[0] >= text.length() || text.charAt(at[0]) != '}') {
					throw new IllegalArgumentException("'{' without '}' in the nodes");
				}
				at[0]++;
			} else if (c == '}') {
				break;
			} else if (c == ',') {
				nodes.add(node(item.toString(), nested));
				item.setLength(0);
				nested = List.of();
				at[0]++;
			} else {
				item.append(c);
				at[0]++;
			}
		}
		if (!item.toString().isBlank() || !nested.isEmpty()) {
			nodes.add(node(item.toString(), nested));
		}
		return nodes;
	}

	private static NodeSpec node(String item, List<NodeSpec> nested) {
		String text = item.strip();
		if (text.isEmpty()) {
			throw new IllegalArgumentException("a node has no path");
		}
		int as = text.indexOf(" as ");
		return as < 0 ? new NodeSpec(text, null, nested)
				: new NodeSpec(text.substring(0, as).strip(), text.substring(as + 4).strip(), nested);
	}

	/** Splits on a separator outside braces. */
	private static List<String> split(String text, char separator) {
		List<String> parts = new ArrayList<>();
		int depth = 0;
		int start = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '{') {
				depth++;
			} else if (c == '}') {
				depth--;
			} else if (c == separator && depth == 0) {
				parts.add(text.substring(start, i));
				start = i + 1;
			}
		}
		parts.add(text.substring(start));
		return parts;
	}
}
