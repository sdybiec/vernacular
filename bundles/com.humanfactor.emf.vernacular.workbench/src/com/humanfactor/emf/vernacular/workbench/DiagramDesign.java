/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.expression.path.ModelPackages;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.model.BadgeDesign;
import com.humanfactor.emf.vernacular.model.ClassDiagrams;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.DiagramLayout;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.ShapeDesign;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage.Literals;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;

/**
 * One of an application's diagrams, as its model files or the model's
 * annotations declare it now, and the commands that change what is on it.
 * <p>
 * A diagram's <i>parts</i> are the settings of its nodes, nested ones included,
 * its edges, and the styles that either have by condition. A diagram that an
 * annotation declares isn't in a file yet, and its parts are made from the
 * annotation: the first change writes them to the file, in the same command.
 * <p>
 * It isn't updated: ask for {@linkplain #of the diagrams} again after the file
 * changes. The result of a command is the part it was about.
 */
public final class DiagramDesign {

	/** Something that could be added to the diagram. */
	public sealed interface Choice permits NodeChoice, EdgeChoice {
	}

	/**
	 * The objects of a containment reference, which could be nodes.
	 *
	 * @param parent    the node they would be nested in, or {@code null} for the
	 *                  top of the diagram
	 * @param path      the path to them, from there
	 * @param reference the reference the path ends with
	 */
	public record NodeChoice(NodeSettings parent, String path, EReference reference) implements Choice {
	}

	/** A reference of a class shown to another, which could be edges. */
	public record EdgeChoice(EClass source, EReference reference) implements Choice {
	}

	private final Application application;
	private final EClass owner;
	private DiagramSettings diagram;
	private boolean written;

	private DiagramDesign(Application application, EClass owner, DiagramSettings diagram, boolean written) {
		this.application = application;
		this.owner = owner;
		this.diagram = diagram;
		this.written = written;
	}

	/** Every diagram of an application, a class's own from its file before those from its annotation. */
	public static List<DiagramDesign> of(Application application) {
		Objects.requireNonNull(application, "application");
		List<DiagramDesign> designs = new ArrayList<>();
		for (DomainPackage each : ApplicationDesign.packagesOf(application)) {
			for (EClass owner : ModelPackages.classes(each.getDescribed())) {
				if (owner.getEPackage() != each.getDescribed()) {
					continue;
				}
				Set<String> names = new HashSet<>();
				if (each.getFile() != null) {
					for (ClassDiagrams entry : each.getFile().getDiagrams()) {
						if (owner.getName().equals(entry.getName())) {
							for (DiagramSettings settings : entry.getDiagrams()) {
								designs.add(new DiagramDesign(application, owner, settings, true));
								names.add(settings.getName() == null ? "" : settings.getName().strip());
							}
						}
					}
				}
				for (DiagramDefinition annotated : annotated(owner)) {
					if (names.add(annotated.name())) {
						designs.add(new DiagramDesign(application, owner, settings(annotated), false));
					}
				}
			}
		}
		return designs;
	}

	private static List<DiagramDefinition> annotated(EClass owner) {
		String value = EcoreUtil.getAnnotation(owner, Presentation.SOURCE, Diagrams.KEY);
		try {
			return value == null ? List.of() : Diagrams.parse(owner, value);
		} catch (IllegalArgumentException e) {
			// The model's own checks tell of it.
			return List.of();
		}
	}

	private static DiagramSettings settings(DiagramDefinition definition) {
		EPackage from = definition.rootClass().getEPackage();
		DiagramSettings settings = VernacularFactory.eINSTANCE.createDiagramSettings();
		settings.setName(definition.name());
		settings.setLayout(DiagramLayout.getByName(definition.layout().name().toLowerCase(java.util.Locale.ROOT)));
		definition.nodes().forEach(node -> settings.getNodes().add(settings(from, node)));
		for (EdgeDefinition edge : definition.edges()) {
			settings.getEdges().add(edge(from, edge.source(), edge.reference()));
		}
		return settings;
	}

	private static NodeSettings settings(EPackage from, NodeDefinition definition) {
		NodeSettings settings = node(definition.path().toString());
		if (definition.objectClass() != NodeDefinition.reached(definition.path())) {
			settings.setType(ModelPackages.nameOf(from, definition.objectClass()));
		}
		definition.nodes().forEach(node -> settings.getNodes().add(settings(from, node)));
		return settings;
	}

	private static NodeSettings node(String path) {
		NodeSettings node = VernacularFactory.eINSTANCE.createNodeSettings();
		node.setPath(path);
		return node;
	}

	private static EdgeSettings edge(EPackage from, EClass source, EReference reference) {
		EdgeSettings edge = VernacularFactory.eINSTANCE.createEdgeSettings();
		edge.setSource(ModelPackages.nameOf(from, source));
		edge.setReference(reference.getName());
		return edge;
	}

	// --- new ones

	/** The classes that a {@linkplain #newDiagram new diagram} can be of: those that contain something, by name. */
	public static List<EClass> getPossibleOwners(Application application) {
		List<EClass> owners = new ArrayList<>();
		for (DomainPackage each : ApplicationDesign.packagesOf(application)) {
			if (ApplicationDesign.isEditable(each.getFile())) {
				for (EClass owner : ModelPackages.classes(each.getDescribed())) {
					if (owner.getEPackage() == each.getDescribed() && !owner.getEAllContainments().isEmpty()) {
						owners.add(owner);
					}
				}
			}
		}
		owners.sort(Comparator.comparing(EClass::getName));
		return owners;
	}

	/**
	 * Adds a diagram of a class: its containment references as nodes, and the
	 * references between their classes as edges. One that is derived isn't an
	 * edge, and of two that are opposites, the one that can be changed is.
	 *
	 * @param owner one of the {@linkplain #getPossibleOwners possible owners}
	 */
	public static Command newDiagram(Application application, EClass owner) {
		if (!getPossibleOwners(application).contains(owner)) {
			return UnexecutableCommand.INSTANCE;
		}
		Set<String> names = new HashSet<>();
		of(application).stream().filter(each -> each.owner == owner).forEach(each -> names.add(each.getName()));
		String name = owner.getName() + " Diagram";
		for (int i = 2; names.contains(name); i++) {
			name = owner.getName() + " Diagram " + i;
		}
		DiagramSettings made = VernacularFactory.eINSTANCE.createDiagramSettings();
		made.setName(name);
		DiagramDesign design = new DiagramDesign(application, owner, made, false);
		for (EReference list : owner.getEAllContainments()) {
			made.getNodes().add(node(list.getName()));
		}
		for (Optional<EdgeChoice> next = design.nextEdge(); next.isPresent(); next = design.nextEdge()) {
			made.getEdges().add(edge(owner.getEPackage(), next.get().source(), next.get().reference()));
		}
		return design.change("New Diagram", at -> design.diagram);
	}

	private Optional<EdgeChoice> nextEdge() {
		return getChoices().stream().filter(EdgeChoice.class::isInstance).map(EdgeChoice.class::cast)
				.filter(each -> !each.reference().isDerived()).max(Comparator.comparing(each -> each.reference().isChangeable()));
	}

	/** Removes the diagram from the file. One that the model's annotations declare by the same name shows again. */
	public Command deleteDiagram() {
		VernacularModel file = ApplicationDesign.fileOf(application, owner.getEPackage());
		if (!written || !ApplicationDesign.isEditable(file)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new Change("Delete Diagram", () -> {
			ClassDiagrams entry = (ClassDiagrams) diagram.eContainer();
			entry.getDiagrams().remove(diagram);
			if (entry.getDiagrams().isEmpty()) {
				file.getDiagrams().remove(entry);
			}
			return null;
		});
	}

	// --- what there is

	/** The class whose objects can be opened as this diagram. */
	public EClass getOwner() {
		return owner;
	}

	public Application getApplication() {
		return application;
	}

	/** The diagram's settings, which are in no file while an annotation declares it. */
	public DiagramSettings getDiagram() {
		return diagram;
	}

	/** Its name, or an empty text while it has none. */
	public String getName() {
		return diagram.getName() == null ? "" : diagram.getName().strip();
	}

	/** Whether the diagram is in a file, rather than in the model's annotations. */
	public boolean isWritten() {
		return written;
	}

	/** Whether an object is this diagram's settings or one of its parts. */
	public boolean has(EObject object) {
		return object == diagram || isPart(object) && EcoreUtil.isAncestor(diagram, object);
	}

	private static boolean isPart(EObject object) {
		return object instanceof NodeSettings || object instanceof EdgeSettings || object instanceof StyleSettings;
	}

	/**
	 * The class of the objects that a node shows or an edge starts from, or for a
	 * style those of the node or edge that has it; {@code null} if that has a
	 * mistake.
	 */
	public EClass classOf(EObject part) {
		if (part instanceof StyleSettings) {
			return classOf(part.eContainer());
		}
		if (part instanceof EdgeSettings edge) {
			return find(edge.getSource());
		}
		if (!(part instanceof NodeSettings node)) {
			return owner;
		}
		EClass from = classOf(node.eContainer());
		if (from == null || node.getPath() == null) {
			return null;
		}
		try {
			EClass reached = NodeDefinition.reached(ModelPath.parse(from, node.getPath().strip()));
			return node.getType() == null || node.getType().isBlank() ? reached : find(node.getType());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private EClass find(String name) {
		try {
			return name == null || name.isBlank() ? null : ModelPackages.find(owner.getEPackage(), name.strip());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private EReference referenceOf(EdgeSettings edge) {
		EClass source = classOf(edge);
		return source != null && edge.getReference() != null
				&& source.getEStructuralFeature(edge.getReference().strip()) instanceof EReference found ? found : null;
	}

	/** Every node, nested ones after the one around them. */
	private List<NodeSettings> allNodes() {
		List<NodeSettings> all = new ArrayList<>();
		diagram.eAllContents().forEachRemaining(each -> {
			if (each instanceof NodeSettings node) {
				all.add(node);
			}
		});
		return all;
	}

	/**
	 * What could be added: the containment references that can be reached from the
	 * diagram's object, those of the objects shown, to nest in them, and the other
	 * references between the classes shown, unless their opposites are.
	 */
	public List<Choice> getChoices() {
		List<Choice> choices = new ArrayList<>();
		addNodes(choices);
		for (NodeSettings node : allNodes()) {
			EClass eClass = classOf(node);
			if (eClass != null) {
				for (EReference list : eClass.getEAllContainments()) {
					if (node.getNodes().stream().noneMatch(each -> list.getName().equals(each.getPath()))) {
						choices.add(new NodeChoice(node, list.getName(), list));
					}
				}
			}
		}
		addEdges(choices);
		return choices;
	}

	private void addNodes(List<Choice> choices) {
		record Reached(String prefix, EClass eClass) {
		}
		Set<EReference> seen = new HashSet<>();
		Deque<Reached> todo = new ArrayDeque<>(List.of(new Reached("", owner)));
		while (!todo.isEmpty()) {
			Reached from = todo.remove();
			for (EReference list : from.eClass().getEAllContainments()) {
				if (seen.add(list)) {
					String path = from.prefix() + list.getName();
					if (diagram.getNodes().stream().noneMatch(each -> path.equals(each.getPath()))) {
						choices.add(new NodeChoice(null, path, list));
					}
					todo.add(new Reached(path + ".", list.getEReferenceType()));
				}
			}
		}
	}

	private void addEdges(List<Choice> choices) {
		List<EClass> shown = allNodes().stream().map(this::classOf).filter(Objects::nonNull).distinct().toList();
		for (EClass node : shown) {
			for (EClass each : ModelPackages.classes(owner.getEPackage())) {
				if (!node.isSuperTypeOf(each)) {
					continue;
				}
				for (EReference reference : each.getEAllReferences()) {
					// A subclass adds its own; what the class shown has starts from that.
					EClass source = reference.getEContainingClass().isSuperTypeOf(node) ? node : reference.getEContainingClass();
					EdgeChoice choice = new EdgeChoice(source, reference);
					if (!reference.isContainment() && !reference.isContainer() && node.isSuperTypeOf(source)
							&& isRelated(reference.getEReferenceType(), shown) && !isShown(choice)
							&& !choices.contains(choice)) {
						choices.add(choice);
					}
				}
			}
		}
	}

	private boolean isShown(EdgeChoice choice) {
		for (EdgeSettings edge : diagram.getEdges()) {
			EReference reference = referenceOf(edge);
			if (reference != null && (reference == choice.reference() && classOf(edge).isSuperTypeOf(choice.source())
					|| reference == choice.reference().getEOpposite())) {
				return true;
			}
		}
		return false;
	}

	/** As a diagram's own check has it. */
	private static boolean isRelated(EClass eClass, Collection<EClass> shown) {
		return shown.stream().anyMatch(node -> node.isSuperTypeOf(eClass) || eClass.isSuperTypeOf(node));
	}

	// --- its palette

	/** Whether the palette has a tool for a node or edge, or would if that weren't hidden. */
	public boolean canHaveTool(EObject part) {
		return has(part) && isTool(part, null);
	}

	/** Whether the palette has a tool for a node or edge: one that creates its objects, or connects them. */
	public boolean hasTool(EObject part) {
		return has(part) && isTool(part, part instanceof NodeSettings node ? node.getTool()
				: part instanceof EdgeSettings edge ? edge.getTool() : null);
	}

	private boolean isTool(EObject part, Boolean tool) {
		try {
			if (part instanceof NodeSettings node && classOf(node) != null) {
				return new NodeDefinition(ModelPath.parse(classOf(node.eContainer()), node.getPath().strip()), classOf(node), tool,
						null, null, null, List.of(), List.of()).creationReference() != null;
			}
			return part instanceof EdgeSettings edge && referenceOf(edge) != null
					&& new EdgeDefinition(classOf(edge), referenceOf(edge), tool, null, null, null, List.of()).canConnect();
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** Hides the tool of a node or edge from the palette, or shows it again. */
	public Command showTool(EObject part, boolean shown) {
		if (!canHaveTool(part) || hasTool(part) == shown) {
			return UnexecutableCommand.INSTANCE;
		}
		return change(shown ? "Show Tool" : "Hide Tool", at -> {
			EObject changed = at.apply(part);
			// It shows by itself when it can.
			Boolean tool = shown ? null : Boolean.FALSE;
			if (changed instanceof NodeSettings node) {
				node.setTool(tool);
			} else {
				((EdgeSettings) changed).setTool(tool);
			}
			return changed;
		});
	}

	/**
	 * Gives the tool of a node or edge an icon to design. It starts as the class's
	 * icon with a plus, if that has a design, and otherwise as a figure alone.
	 */
	public Command newToolIcon(EObject part) {
		if (!hasTool(part) || designOf(part) != null) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("New Tool Icon", at -> {
			EObject changed = at.apply(part);
			// The last color of the palette is the one that classes get last.
			String color = ApplicationIcons.of(application).colors().keySet().stream().reduce((a, b) -> b)
					.orElse("#808080");
			IconDesign design = changed instanceof NodeSettings node ? iconOf(classOf(node)) : null;
			if (design == null) {
				design = VernacularFactory.eINSTANCE.createIconDesign();
				FigureDesign figure = VernacularFactory.eINSTANCE.createFigureDesign();
				figure.setFigure(changed instanceof NodeSettings ? "fontawesome/plus" : "fontawesome/arrow-right");
				ShapeDesign shape = VernacularFactory.eINSTANCE.createShapeDesign();
				shape.setFill(color);
				design.setShape(shape);
				design.setFigure(figure);
			} else {
				BadgeDesign plus = VernacularFactory.eINSTANCE.createBadgeDesign();
				plus.setFigure("fontawesome/plus");
				plus.setColor(color);
				design.getBadges().removeIf(each -> each.getCorner() == plus.getCorner());
				design.getBadges().add(plus);
			}
			changed.eSet(changed instanceof NodeSettings ? Literals.NODE_SETTINGS__TOOL_ICON
					: Literals.EDGE_SETTINGS__TOOL_ICON, design);
			// Saving draws the design, which mustn't replace an image that somebody made.
			IconHolder holder = IconHolder.of(design);
			changed.eSet(holder.image(), ApplicationIcons.of(application).newImage(holder));
			return changed;
		});
	}

	private static IconDesign designOf(EObject part) {
		return part instanceof NodeSettings node ? node.getToolIcon()
				: part instanceof EdgeSettings edge ? edge.getToolIcon() : null;
	}

	/** A copy of the design of a class's icon, or {@code null} if it has none, or one from a library. */
	private IconDesign iconOf(EClass eClass) {
		VernacularModel file = ApplicationDesign.fileOf(application, eClass.getEPackage());
		if (file != null) {
			for (ClassIcons entry : file.getIcons()) {
				if (eClass.getName().equals(entry.getName()) && entry.getIcon() != null
						&& entry.getIcon().getLibrary() == null) {
					IconDesign copy = EcoreUtil.copy(entry.getIcon());
					copy.setGenerated(false);
					return copy;
				}
			}
		}
		return null;
	}

	// --- as it is drawn

	/**
	 * The part that a node or edge drawn is declared by, or {@code null} if this
	 * isn't the diagram drawn.
	 *
	 * @param drawn      the diagram that shows, read from these settings
	 * @param definition one of its {@link NodeDefinition}s or {@link EdgeDefinition}s,
	 *                   or an equal one: a figure that a change leaves as it was
	 *                   keeps the one it had
	 */
	public EObject getPart(DiagramDefinition drawn, Object definition) {
		EObject found = getPart(drawn, each -> each == definition);
		return found != null ? found : getPart(drawn, each -> each.equals(definition));
	}

	private EObject getPart(DiagramDefinition drawn, Predicate<Object> wanted) {
		EObject found = getPart(diagram.getNodes(), drawn.nodes(), wanted);
		if (found == null && diagram.getEdges().size() == drawn.edges().size()) {
			for (int i = 0; i < drawn.edges().size(); i++) {
				if (wanted.test(drawn.edges().get(i))) {
					return diagram.getEdges().get(i);
				}
			}
		}
		return found;
	}

	private static NodeSettings getPart(List<NodeSettings> nodes, List<NodeDefinition> drawn, Predicate<Object> wanted) {
		if (nodes.size() != drawn.size()) {
			return null;
		}
		for (int i = 0; i < nodes.size(); i++) {
			NodeSettings found = wanted.test(drawn.get(i)) ? nodes.get(i)
					: getPart(nodes.get(i).getNodes(), drawn.get(i).nodes(), wanted);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	// --- changing it

	/**
	 * Adds something.
	 *
	 * @param choice one of {@link #getChoices()}
	 * @param beside the part it goes after if that is of the same list, or else it
	 *               goes last
	 */
	public Command place(Choice choice, EObject beside) {
		if (!getChoices().contains(choice)) {
			return UnexecutableCommand.INSTANCE;
		}
		return change(choice instanceof NodeChoice ? "Add Node" : "Add Line", at -> {
			if (choice instanceof EdgeChoice edge) {
				return add(diagram.getEdges(), edge(owner.getEPackage(), edge.source(), edge.reference()), at.apply(beside));
			}
			NodeChoice node = (NodeChoice) choice;
			EList<NodeSettings> nodes = node.parent() == null ? diagram.getNodes()
					: ((NodeSettings) at.apply(node.parent())).getNodes();
			return add(nodes, node(node.path()), at.apply(beside));
		});
	}

	private static <T extends EObject> T add(EList<T> list, T added, EObject beside) {
		int index = list.indexOf(beside);
		list.add(index < 0 ? list.size() : index + 1, added);
		return added;
	}

	/**
	 * Adds a style that a node or edge has while a condition holds.
	 *
	 * @param part the node or edge, or a style of it that the new one goes after
	 */
	public Command newStyle(EObject part, String condition) {
		if (part == diagram || !has(part) || condition == null || condition.isBlank()) {
			return UnexecutableCommand.INSTANCE;
		}
		return change("New Style", at -> {
			EObject of = at.apply(part);
			EObject holder = of instanceof StyleSettings ? of.eContainer() : of;
			StyleSettings style = VernacularFactory.eINSTANCE.createStyleSettings();
			style.setCondition(condition.strip());
			return add(holder instanceof NodeSettings node ? node.getStyles() : ((EdgeSettings) holder).getStyles(), style, of);
		});
	}

	@SuppressWarnings("unchecked")
	private static EList<EObject> listOf(EObject part) {
		return (EList<EObject>) part.eContainer().eGet(part.eContainmentFeature());
	}

	/**
	 * Has a part change places with the one before or after it. The first node
	 * that reaches an object shows it, and the last style whose condition holds
	 * wins.
	 */
	public Command shift(EObject part, boolean up) {
		if (part == diagram || !has(part)) {
			return UnexecutableCommand.INSTANCE;
		}
		int to = listOf(part).indexOf(part) + (up ? -1 : 1);
		return to < 0 || to >= listOf(part).size() ? UnexecutableCommand.INSTANCE
				: change(up ? "Move Up" : "Move Down", at -> {
					EObject moved = at.apply(part);
					listOf(moved).move(to, moved);
					return moved;
				});
	}

	/** The edges that couldn't be drawn without a node, because no other shows the class at one of their ends. */
	public List<EdgeSettings> getStranded(NodeSettings node) {
		List<EClass> shown = new ArrayList<>();
		for (NodeSettings each : allNodes()) {
			if (!EcoreUtil.isAncestor(node, each)) {
				EClass eClass = classOf(each);
				if (eClass == null) {
					return List.of();
				}
				shown.add(eClass);
			}
		}
		return diagram.getEdges().stream().filter(edge -> {
			EReference reference = referenceOf(edge);
			return reference != null
					&& (!isRelated(classOf(edge), shown) || !isRelated(reference.getEReferenceType(), shown));
		}).toList();
	}

	/**
	 * Removes a part, and with a node those nested in it and the {@linkplain
	 * #getStranded edges} that need it. The last node at the top can't be: a
	 * diagram has some.
	 */
	public Command delete(EObject part) {
		if (part == diagram || !has(part) || part.eContainer() == diagram && part instanceof NodeSettings
				&& diagram.getNodes().size() == 1) {
			return UnexecutableCommand.INSTANCE;
		}
		List<EdgeSettings> stranded = part instanceof NodeSettings node ? getStranded(node) : List.of();
		return change(part instanceof StyleSettings ? "Delete Style" : part instanceof EdgeSettings ? "Delete Line"
				: stranded.isEmpty() ? "Delete Node" : "Delete Node and Its Lines", at -> {
					EObject removed = at.apply(part);
					List<EObject> lines = stranded.stream().map(at).toList();
					EObject holder = removed.eContainer();
					EList<EObject> list = listOf(removed);
					int index = list.indexOf(removed);
					list.remove(index);
					diagram.getEdges().removeAll(lines);
					return list.isEmpty() ? holder : list.get(Math.min(index, list.size() - 1));
				});
	}

	/** Writes a diagram that an annotation declares to the file as it is, so that its settings can be changed there. */
	public Command customize(EObject part) {
		return written || !has(part) ? UnexecutableCommand.INSTANCE : change("Customize", at -> at.apply(part));
	}

	/** Changes the diagram, given what finds in the file the parts that it is about. */
	private interface Edit {
		EObject apply(UnaryOperator<EObject> at);
	}

	private Command change(String text, Edit edit) {
		VernacularModel file = ApplicationDesign.fileOf(application, owner.getEPackage());
		if (!ApplicationDesign.isEditable(file)) {
			return UnexecutableCommand.INSTANCE;
		}
		return new Change(text, () -> {
			DiagramSettings before = diagram;
			if (!written) {
				diagram = EcoreUtil.copy(before);
				entryFor(file).getDiagrams().add(diagram);
				written = true;
			}
			return edit.apply(part -> before == diagram || part == null || !EcoreUtil.isAncestor(before, part) ? part
					: part == before ? diagram
							: EcoreUtil.getEObject(diagram, EcoreUtil.getRelativeURIFragmentPath(before, part)));
		});
	}

	private ClassDiagrams entryFor(VernacularModel file) {
		for (ClassDiagrams entry : file.getDiagrams()) {
			if (owner.getName().equals(entry.getName())) {
				return entry;
			}
		}
		ClassDiagrams entry = VernacularFactory.eINSTANCE.createClassDiagrams();
		entry.setName(owner.getName());
		file.getDiagrams().add(entry);
		return entry;
	}

	private final class Change extends FilesChange<EObject> {

		Change(String text, Supplier<EObject> change) {
			super(application, text, change);
		}

		@Override
		public Collection<?> getAffectedObjects() {
			return getResult();
		}
	}
}
