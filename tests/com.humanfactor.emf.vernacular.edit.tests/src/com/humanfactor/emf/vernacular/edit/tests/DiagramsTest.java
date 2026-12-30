/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.diagram.Arrow;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramLayout;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.LineStyle;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.NodeShape;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.PresentationMove;
import com.humanfactor.emf.vernacular.edit.file.VernacularFileException;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassDiagrams;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/** Diagrams declared headlessly: in code, by annotation and in the Vernacular model file. */
class DiagramsTest {

	private static final EcoreFactory F = EcoreFactory.eINSTANCE;
	private static final VernacularFactory FILES = VernacularFactory.eINSTANCE;

	private final EPackage shelf = F.createEPackage();
	private final EClass library = eClass("Library");
	private final EClass writer = eClass("Writer");
	private final EClass book = eClass("Book");
	private final EClass novel = eClass("Novel");
	private final EClass chapter = eClass("Chapter");
	private final EAttribute libraryName = attribute(library, "name", EcorePackage.Literals.ESTRING);
	private final EReference writers = reference(library, "writers", writer, true);
	private final EReference books = reference(library, "books", book, true);
	private final EAttribute writerName = attribute(writer, "name", EcorePackage.Literals.ESTRING);
	private final EAttribute title = attribute(book, "title", EcorePackage.Literals.ESTRING);
	private final EAttribute lost = attribute(book, "lost", EcorePackage.Literals.EBOOLEAN);
	private final EReference author = reference(book, "author", writer, false);
	private final EReference chapters = reference(book, "chapters", chapter, true);
	private final EAttribute chapterTitle = attribute(chapter, "title", EcorePackage.Literals.ESTRING);

	private final EObject root;
	private final EObject ann;
	private final EObject bob;
	private final EObject dune;
	private final EObject emma;
	private final EObject one;

	DiagramsTest() {
		shelf.setName("shelf");
		shelf.setNsPrefix("shelf");
		shelf.setNsURI("http://example.org/shelf");
		novel.getESuperTypes().add(book);
		author.setUpperBound(1);
		root = EcoreUtil.create(library);
		root.eSet(libraryName, "City");
		ann = named(writer, writerName, "Ann");
		bob = named(writer, writerName, "Bob");
		many(root, writers).addAll(List.of(ann, bob));
		dune = named(novel, title, "Dune");
		dune.eSet(author, ann);
		one = named(chapter, chapterTitle, "One");
		many(dune, chapters).add(one);
		emma = named(book, title, "Emma");
		emma.eSet(author, ann);
		emma.eSet(lost, true);
		many(root, books).addAll(List.of(dune, emma));
	}

	@AfterEach
	void unregister() {
		VernacularFiles.unregister(shelf);
	}

	private EClass eClass(String name) {
		EClass eClass = F.createEClass();
		eClass.setName(name);
		shelf.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, org.eclipse.emf.ecore.EClassifier type) {
		EAttribute attribute = F.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment) {
		EReference reference = F.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(-1);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	private static EObject named(EClass eClass, EAttribute name, String value) {
		EObject object = EcoreUtil.create(eClass);
		object.eSet(name, value);
		return object;
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> many(EObject object, EReference reference) {
		return (List<EObject>) object.eGet(reference);
	}

	private String describe(DiagramContent content) {
		String nodes = content.nodes().stream()
				.map(node -> name(node.object()) + (node.parent() == null ? "" : " in " + name(node.parent())))
				.collect(Collectors.joining(", "));
		String edges = content.edges().stream()
				.map(edge -> name(edge.source()) + " -" + edge.definition().reference().getName() + "-> "
						+ name(edge.target()))
				.collect(Collectors.joining(", "));
		return nodes + " | " + edges;
	}

	private String name(EObject object) {
		for (EAttribute attribute : List.of(libraryName, writerName, title, chapterTitle)) {
			if (attribute.getEContainingClass().isInstance(object)) {
				return String.valueOf(object.eGet(attribute));
			}
		}
		return object.eClass().getName();
	}

	private DiagramDefinition writersAndBooks() {
		return DiagramDefinition.on(library, "Writers and books").layout(DiagramLayout.SPRING)
				.node("writers")
				.node("books", node -> node.style(Style.of().background("#FFF0C0"))
						.when("lost", Style.of().foreground("#c00000").shape(NodeShape.ELLIPSE))
						.node("chapters"))
				.edge(book, "author", edge -> edge.style(Style.of().lineStyle(LineStyle.DASHED))
						.when("lost", Style.of().lineWidth(3)))
				.build();
	}

	@Test
	void aDiagramShowsNodesNestingAndEdges() {
		DiagramContent content = writersAndBooks().content(root);

		assertEquals("Ann, Bob, Dune, One in Dune, Emma | Dune -author-> Ann, Emma -author-> Ann", describe(content));
		assertSame(dune, content.node(one).parent());
		assertEquals(List.of(one), content.children(dune).stream().map(DiagramContent.Node::object).toList());
		assertEquals(4, content.children(null).size());
	}

	@Test
	void stylesComeFromConditionsOverTheNodesStyleOverTheDefaults() {
		DiagramContent content = writersAndBooks().content(root);

		Style duneStyle = content.node(dune).style();
		assertEquals(NodeShape.RECTANGLE, duneStyle.shape());
		assertEquals("#fff0c0", duneStyle.background(), "colors are kept lower-case");
		assertNull(duneStyle.foreground());
		Style emmaStyle = content.node(emma).style();
		assertEquals(NodeShape.ELLIPSE, emmaStyle.shape());
		assertEquals("#c00000", emmaStyle.foreground());
		assertEquals("#fff0c0", emmaStyle.background());
		Style emmaEdge = content.edges().get(1).style();
		assertEquals(LineStyle.DASHED, emmaEdge.lineStyle());
		assertEquals(3, emmaEdge.lineWidth());
		assertEquals(Arrow.OPEN, emmaEdge.arrow());
		assertEquals(1, content.edges().get(0).style().lineWidth());
	}

	@Test
	void aColorAndItsValueForTheDarkThemeGoTogether() {
		Style books = Style.of().background("#fff0c0").darkBackground("#403000");
		assertEquals("#403000", Style.of().foreground("#c00000").over(books).darkBackground());
		assertNull(Style.of().background("#eeeeee").over(books).darkBackground(), "the other color's isn't taken");
		Style dark = Style.of().darkBackground("#222222").over(books);
		assertEquals("#fff0c0", dark.background());
		assertEquals("#222222", dark.darkBackground());
		assertEquals("the dark foreground 'red' is not a color written #rrggbb",
				message(() -> Style.of().darkForeground("red")));
	}

	@Test
	void aDiagramIsForTheDarkThemeOnlyIfAllItsColorsAre() {
		assertFalse(writersAndBooks().isForDarkTheme());
		assertTrue(DiagramDefinition.on(library, "Plain").node("writers").build().isForDarkTheme(), "no colors");
		Style books = Style.of().background("#fff0c0").darkBackground("#403000");
		assertTrue(DiagramDefinition.on(library, "D").node("books", node -> node.style(books)).build().isForDarkTheme());
		assertFalse(DiagramDefinition.on(library, "D")
				.node("books", node -> node.style(books).when("lost", Style.of().foreground("#c00000"))).build()
				.isForDarkTheme(), "a condition's color");
		assertFalse(DiagramDefinition.on(library, "D").node("books", node -> node.node("chapters", nested -> nested
				.style(Style.of().foreground("#c00000")))).build().isForDarkTheme(), "a nested node's");
		assertFalse(DiagramDefinition.on(library, "D").node("writers").node("books")
				.edge(book, "author", edge -> edge.style(Style.of().foreground("#c00000"))).build().isForDarkTheme(),
				"a line's");
	}

	@Test
	void aTypeShowsOnlyItsObjectsAndEachObjectOnce() {
		DiagramDefinition novels = DiagramDefinition.on(library, "Novels")
				.node("books", node -> node.type(novel))
				.node("books")
				.build();

		assertEquals("Dune, Emma | ", describe(novels.content(root)));
		assertSame(novel, novels.content(root).node(dune).definition().objectClass());
		assertSame(book, novels.content(root).node(emma).definition().objectClass());
	}

	@Test
	void toolsAreOfferedWhereTheyCanWork() {
		DiagramDefinition diagram = DiagramDefinition.on(library, "Tools")
				.node("writers", node -> node.tool(false))
				.node("books", node -> node.node("chapters"))
				.node("books.author")
				.edge(book, "author")
				.edge(book, "chapters")
				.build();

		assertEquals(List.of("books", "chapters"),
				diagram.creationTools().stream().map(node -> node.path().toString()).toList(),
				"not writers, turned off, nor books.author, which is no single containment reference");
		assertEquals(List.of(author), diagram.connectionTools().stream().map(edge -> edge.reference()).toList(),
				"a containment reference would move objects");
		assertSame(books, diagram.creationTools().get(0).creationReference());
	}

	@Test
	void mistakesAreReportedWhenDeclared() {
		assertEquals("Library has no feature 'wrters'", message(() -> DiagramDefinition.on(library, "D").node("wrters")));
		assertEquals("'name' reaches values, not objects to show as nodes",
				message(() -> DiagramDefinition.on(library, "D").node("name")));
		assertEquals("'books' reaches Book, and Writer is not one",
				message(() -> DiagramDefinition.on(library, "D").node("books", node -> node.type(writer))));
		assertEquals("Book has no reference 'title'",
				message(() -> DiagramDefinition.on(library, "D").node("books").edge(book, "title")));
		assertEquals("Book.author ends at Writer, which no node of the diagram 'D' shows",
				message(() -> DiagramDefinition.on(library, "D").node("books").edge(book, "author").build()));
		assertEquals("the diagram 'D' has no nodes", message(() -> DiagramDefinition.on(library, "D").build()));
		assertEquals("the background 'red' is not a color written #rrggbb", message(() -> Style.of().background("red")));
	}

	private static String message(org.junit.jupiter.api.function.Executable executable) {
		String text = assertThrows(IllegalArgumentException.class, executable).getMessage();
		return text.startsWith("Condition ") || !text.contains(": ") || text.startsWith("the ") ? text
				: text.substring(text.lastIndexOf(": ") + 2);
	}

	@Test
	void anAnnotationDeclaresSimpleDiagrams() {
		annotate(library, "Writers and books: nodes writers, books { chapters }; edges Book.author; layout spring\n"
				+ "Novels: nodes books as Novel");

		List<DiagramDefinition> diagrams = Diagrams.fromAnnotations().getDiagrams(library);

		assertEquals(List.of("Writers and books", "Novels"), diagrams.stream().map(DiagramDefinition::name).toList());
		assertEquals(DiagramLayout.SPRING, diagrams.get(0).layout());
		assertEquals("Ann, Bob, Dune, One in Dune, Emma | Dune -author-> Ann, Emma -author-> Ann",
				describe(diagrams.get(0).content(root)));
		assertEquals("Dune | ", describe(diagrams.get(1).content(root)));
		assertEquals(DiagramLayout.TREE, diagrams.get(1).layout());
	}

	@Test
	void aMalformedAnnotationNamesTheClassAndTheProblem() {
		assertEquals("Library's diagram 'Odd: nodes books; colour red': 'colour' is not nodes, edges or layout",
				assertThrows(IllegalArgumentException.class,
						() -> Diagrams.parse(library, "Odd: nodes books; colour red")).getMessage());
		assertTrue(assertThrows(IllegalArgumentException.class, () -> Diagrams.parse(library, "Odd: nodes books { chapters"))
				.getMessage().endsWith("'{' without '}' in the nodes"));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> Diagrams.parse(library, "nodes books"))
				.getMessage().contains("write the diagram's name, ':' and its nodes"));
	}

	@Test
	void codeWinsOverAnnotationsAndSubclassesInheritDiagrams() {
		EClass branch = eClass("Branch");
		branch.getESuperTypes().add(library);
		annotate(library, "Shelf: nodes books\nWriters: nodes writers");
		Diagrams diagrams = Diagrams.fromAnnotations()
				.add(DiagramDefinition.on(library, "Shelf").node("books", node -> node.type(novel)).build());

		List<DiagramDefinition> found = diagrams.getDiagrams(branch);

		assertEquals(List.of("Shelf", "Writers"), found.stream().map(DiagramDefinition::name).toList());
		assertSame(novel, found.get(0).nodes().get(0).objectClass(), "code's Shelf, not the annotation's");
		assertEquals(List.of(), Diagrams.none().getDiagrams(library), "none reads only code");
		assertNull(diagrams.getDiagram(library, "Nothing"));
	}

	private static void annotate(EClass eClass, String value) {
		EcoreUtil.setAnnotation(eClass, Presentation.SOURCE, Diagrams.KEY, value);
	}

	private VernacularModel file() {
		VernacularModel model = FILES.createVernacularModel();
		model.setPackageURI(shelf.getNsURI());
		return model;
	}

	private static ClassDiagrams diagrams(VernacularModel model, String className) {
		return entry(model.getDiagrams(), className, FILES::createClassDiagrams);
	}

	/** A context's entry for a class, added if the context has none. */
	private static <E extends ClassEntry> E entry(List<E> entries, String className, Supplier<E> create) {
		return entries.stream().filter(e -> className.equals(e.getName())).findFirst().orElseGet(() -> {
			E entry = create.get();
			entry.setName(className);
			entries.add(entry);
			return entry;
		});
	}

	private static NodeSettings node(String path) {
		NodeSettings node = FILES.createNodeSettings();
		node.setPath(path);
		return node;
	}

	@Test
	void theFileDeclaresDiagramsWithStylesAndTools() {
		VernacularModel model = file();
		DiagramSettings diagram = FILES.createDiagramSettings();
		diagram.setName("Writers and books");
		diagram.setLayout(com.humanfactor.emf.vernacular.model.DiagramLayout.RADIAL);
		NodeSettings writersNode = node("writers");
		writersNode.setTool(false);
		NodeSettings booksNode = node("books");
		booksNode.setShape(com.humanfactor.emf.vernacular.model.NodeShape.ROUNDED);
		booksNode.setWidth(120);
		booksNode.setBackground("#fff0c0");
		booksNode.setDarkBackground("#403000");
		StyleSettings lostStyle = FILES.createStyleSettings();
		lostStyle.setCondition("lost");
		lostStyle.setForeground("#c00000");
		lostStyle.setDarkForeground("#ff9090");
		lostStyle.setDarkBackground("#502020");
		lostStyle.setShape(com.humanfactor.emf.vernacular.model.NodeShape.ELLIPSE);
		booksNode.getStyles().add(lostStyle);
		booksNode.getNodes().add(node("chapters"));
		diagram.getNodes().addAll(List.of(writersNode, booksNode));
		EdgeSettings authorEdge = FILES.createEdgeSettings();
		authorEdge.setSource("Book");
		authorEdge.setReference("author");
		authorEdge.setForeground("#808080");
		authorEdge.setDarkForeground("#a0a0a0");
		authorEdge.setLineStyle(com.humanfactor.emf.vernacular.model.LineStyle.DOTTED);
		authorEdge.setArrow(com.humanfactor.emf.vernacular.model.ArrowStyle.NONE);
		diagram.getEdges().add(authorEdge);
		diagrams(model, "Library").getDiagrams().add(diagram);
		annotate(library, "Writers and books: nodes writers");

		VernacularFiles.register(shelf, model);
		DiagramDefinition found = Diagrams.fromAnnotations().getDiagram(library, "Writers and books");

		assertEquals(DiagramLayout.RADIAL, found.layout(), "the file wins over the annotation");
		DiagramContent content = found.content(root);
		assertEquals("Ann, Bob, Dune, One in Dune, Emma | Dune -author-> Ann, Emma -author-> Ann", describe(content));
		Style duneStyle = content.node(dune).style();
		assertEquals(NodeShape.ROUNDED, duneStyle.shape());
		assertEquals(120, duneStyle.width());
		assertEquals(NodeShape.ELLIPSE, content.node(emma).style().shape());
		assertEquals("#403000", duneStyle.darkBackground());
		assertEquals("#c00000", content.node(emma).style().foreground());
		assertEquals("#ff9090", content.node(emma).style().darkForeground());
		assertEquals("#502020", content.node(emma).style().darkBackground());
		assertEquals("#a0a0a0", content.edges().get(0).style().darkForeground());
		assertTrue(found.isForDarkTheme());
		assertEquals(LineStyle.DOTTED, content.edges().get(0).style().lineStyle());
		assertEquals(Arrow.NONE, content.edges().get(0).style().arrow());
		assertEquals(List.of("books", "chapters"),
				found.creationTools().stream().map(node -> node.path().toString()).toList());
	}

	@Test
	void mistakesInTheFileAreReported() {
		VernacularModel model = file();
		DiagramSettings unnamed = FILES.createDiagramSettings();
		unnamed.getNodes().add(node("books"));
		DiagramSettings badPath = FILES.createDiagramSettings();
		badPath.setName("Bad path");
		badPath.getNodes().add(node("bokes"));
		DiagramSettings badEdge = FILES.createDiagramSettings();
		badEdge.setName("Bad edge");
		badEdge.getNodes().add(node("books"));
		EdgeSettings edge = FILES.createEdgeSettings();
		edge.setSource("Bok");
		edge.setReference("author");
		badEdge.getEdges().add(edge);
		DiagramSettings badStyle = FILES.createDiagramSettings();
		badStyle.setName("Bad style");
		NodeSettings styled = node("books");
		StyleSettings style = FILES.createStyleSettings();
		style.setCondition("lots");
		styled.getStyles().add(style);
		badStyle.getNodes().add(styled);
		diagrams(model, "Library").getDiagrams().addAll(List.of(unnamed, badPath, badEdge, badStyle));

		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shelf, model));

		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.contains("Library's diagram has no name"), messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Library's diagram 'Bad path': ") && m.contains("bokes")),
				messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Library's diagram 'Bad edge': shelf has no class 'Bok'")
				&& m.contains("Book")), messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Library's diagram 'Bad style': ") && m.contains("lots")),
				messages.toString());
	}

	@Test
	void theMoveToolMovesADiagramAnnotationIntoTheFile() {
		annotate(library, "Writers and books: nodes writers, books as Novel { chapters }; edges Book.author; "
				+ "layout grid");
		VernacularModel file = FILES.createVernacularModel();

		PresentationMove.Result result = PresentationMove.move(shelf, file);

		assertEquals(List.of("Library: diagram"), result.moved());
		assertNull(library.getEAnnotation(Presentation.SOURCE));
		DiagramSettings moved = file.getDiagrams().get(0).getDiagrams().get(0);
		assertEquals("Writers and books", moved.getName());
		assertEquals(com.humanfactor.emf.vernacular.model.DiagramLayout.GRID, moved.getLayout());
		assertEquals(List.of("writers", "books"), moved.getNodes().stream().map(NodeSettings::getPath).toList());
		assertNull(moved.getNodes().get(0).getType());
		assertEquals("Novel", moved.getNodes().get(1).getType());
		assertEquals("chapters", moved.getNodes().get(1).getNodes().get(0).getPath());
		assertEquals("Book.author",
				moved.getEdges().get(0).getSource() + "." + moved.getEdges().get(0).getReference());
		VernacularFiles.register(shelf, file);
		assertEquals("Ann, Bob, Dune, One in Dune | Dune -author-> Ann",
				describe(Diagrams.fromAnnotations().getDiagrams(library).get(0).content(root)));
	}
}
