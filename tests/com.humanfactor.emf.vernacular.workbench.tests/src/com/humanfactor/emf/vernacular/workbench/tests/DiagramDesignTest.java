/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.DiagramLayout;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.Choice;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.EdgeChoice;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.NodeChoice;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/** Changing what is on the diagram of a shop's stores, shelves and articles, some of which are books. */
class DiagramDesignTest {

	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
	private final EClass store = eClass("Store");
	private final EClass shelf = eClass("Shelf");
	private final EClass article = eClass("Article");
	private final EClass book = eClass("Book");
	private final EClass maker = eClass("Maker");
	private final VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
	private final BasicCommandStack stack = new BasicCommandStack();
	private Application application;

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		var feature = EcoreFactory.eINSTANCE.createEAttribute();
		feature.setName("name");
		feature.setEType(EcorePackage.Literals.ESTRING);
		if (!name.equals("Book")) {
			eClass.getEStructuralFeatures().add(feature);
		}
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EReference reference(EClass from, String name, EClass to, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(to);
		reference.setContainment(containment);
		reference.setUpperBound(-1);
		from.getEStructuralFeatures().add(reference);
		return reference;
	}

	@BeforeEach
	void open() {
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("http://example.org/shop");
		book.getESuperTypes().add(article);
		reference(store, "shelves", shelf, true);
		reference(store, "makers", maker, true);
		reference(shelf, "articles", article, true);
		reference(shelf, "shelves", shelf, true);
		EReference madeBy = reference(article, "madeBy", maker, false);
		EReference makes = reference(maker, "makes", article, false);
		madeBy.setEOpposite(makes);
		makes.setEOpposite(madeBy);
		reference(book, "sequels", book, false);
		file.setPackageURI("http://example.org/shop");
		var domain = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(), stack);
		Resource resource = new ResourceImpl(URI.createURI("shop.vernacular"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(file);
		application = ApplicationDesign.open(file, shop);
	}

	@AfterEach
	void close() {
		ApplicationDesign.close(file);
		VernacularFiles.unregister(shop);
	}

	private void write() {
		var entry = VernacularFactory.eINSTANCE.createClassDiagrams();
		entry.setName("Store");
		DiagramSettings diagram = VernacularFactory.eINSTANCE.createDiagramSettings();
		diagram.setName("Map");
		NodeSettings node = VernacularFactory.eINSTANCE.createNodeSettings();
		node.setPath("shelves");
		diagram.getNodes().add(node);
		entry.getDiagrams().add(diagram);
		file.getDiagrams().add(entry);
	}

	private void annotate(String text) {
		EcoreUtil.setAnnotation(store, Presentation.SOURCE, Diagrams.KEY, text);
	}

	private DiagramDesign design() {
		return DiagramDesign.of(application).get(0);
	}

	private static String text(DiagramDesign design) {
		return nodes(design.getDiagram().getNodes()) + " | " + design.getDiagram().getEdges().stream()
				.map(each -> each.getSource() + "." + each.getReference() + styles(each.getStyles())).collect(Collectors.joining(" "));
	}

	private static String nodes(List<NodeSettings> nodes) {
		return nodes.stream()
				.map(each -> each.getPath() + (each.getType() == null ? "" : ":" + each.getType()) + styles(each.getStyles())
						+ (each.getNodes().isEmpty() ? "" : "{" + nodes(each.getNodes()) + "}"))
				.collect(Collectors.joining(" "));
	}

	private static String styles(List<StyleSettings> styles) {
		return styles.isEmpty() ? "" : styles.stream().map(StyleSettings::getCondition).toList().toString();
	}

	private static String text(Choice choice) {
		return switch (choice) {
		case NodeChoice node -> (node.parent() == null ? "" : node.parent().getPath() + "/") + node.path();
		case EdgeChoice edge -> edge.source().getName() + "." + edge.reference().getName();
		};
	}

	private static List<String> choices(DiagramDesign design) {
		return design.getChoices().stream().map(DiagramDesignTest::text).toList();
	}

	private static Choice choice(DiagramDesign design, String text) {
		return design.getChoices().stream().filter(each -> text(each).equals(text)).findFirst().orElseThrow();
	}

	private EObject execute(Command command) {
		assertTrue(command.canExecute());
		stack.execute(command);
		return command.getResult().isEmpty() ? null : (EObject) command.getResult().iterator().next();
	}

	private EObject place(String choice) {
		DiagramDesign design = design();
		return execute(design.place(choice(design, choice), null));
	}

	/** Undoes the last command, does it again, and checks that each time the file is as it was. */
	private void undoes(String before) {
		EObject changed = EcoreUtil.copy(file);
		stack.undo();
		assertEquals(before, text(design()));
		stack.redo();
		assertTrue(EcoreUtil.equals(changed, file));
	}

	/** Reads the settings as an application does, which finds any mistake in them. */
	private DiagramDefinition read() {
		var problems = VernacularFiles.registerValid(shop, List.of(EcoreUtil.copy(file))).getProblems();
		assertEquals(List.of(), problems.stream().filter(each -> each.isError()).toList());
		return Diagrams.fromAnnotations().getDiagram(store, design().getName());
	}

	@Test
	void offersWhatCanBeReachedAndWhatIsBetweenTheClassesShown() {
		write();
		assertEquals(List.of("makers", "shelves.articles", "shelves.shelves", "shelves/articles", "shelves/shelves"), choices(design()),
				"each reference once from the top, however deep shelves in shelves go");
		place("makers");
		assertEquals(List.of("shelves.articles", "shelves.shelves", "shelves/articles", "shelves/shelves"), choices(design()));
		NodeSettings nested = (NodeSettings) place("shelves/articles");
		assertEquals("articles", nested.getPath());
		assertEquals("shelves{articles} makers | ", text(design()));
		assertEquals(List.of("shelves.articles", "shelves.shelves", "shelves/shelves", "Maker.makes", "Article.madeBy", "Book.sequels").stream().sorted()
				.toList(), choices(design()).stream().sorted().toList());
		place("Article.madeBy");
		assertFalse(choices(design()).contains("Maker.makes"), "the same line from its other end");
		place("Book.sequels");
		assertEquals("shelves{articles} makers | Article.madeBy Book.sequels", text(design()));
		undoes("shelves{articles} makers | Article.madeBy");
		assertEquals(4, read().allNodes().size() + 1);
		assertEquals(2, read().edges().size());
	}

	@Test
	void goesAfterThePartSelected() {
		write();
		place("makers");
		DiagramDesign design = design();
		execute(design.place(choice(design, "shelves.articles"), design.getDiagram().getNodes().get(0)));
		assertEquals("shelves shelves.articles makers | ", text(design()));
		DiagramDesign other = design();
		assertFalse(other.place(new NodeChoice(null, "makers", null), null).canExecute());
		execute(other.shift(other.getDiagram().getNodes().get(2), true));
		assertEquals("shelves makers shelves.articles | ", text(design()));
		undoes("shelves shelves.articles makers | ");
		DiagramDesign last = design();
		assertFalse(last.shift(last.getDiagram().getNodes().get(0), true).canExecute());
		assertFalse(last.shift(last.getDiagram().getNodes().get(2), false).canExecute());
		assertFalse(last.shift(last.getDiagram(), false).canExecute());
	}

	@Test
	void stylesGoToANodeOrEdge() {
		write();
		place("shelves/articles");
		DiagramDesign design = design();
		NodeSettings articles = design.getDiagram().getNodes().get(0).getNodes().get(0);
		assertSame(article, design.classOf(articles));
		StyleSettings style = (StyleSettings) execute(design.newStyle(articles, " no name "));
		execute(design().newStyle(style, "name"));
		assertEquals("shelves{articles[no name, name]} | ", text(design()));
		assertSame(article, design().classOf(style));
		execute(design().shift(style, false));
		assertEquals("shelves{articles[name, no name]} | ", text(design()));
		assertSame(articles.getStyles().get(0), execute(design().delete(style)));
		assertSame(articles, execute(design().delete(articles.getStyles().get(0))));
		assertFalse(design().newStyle(articles, "").canExecute());
		assertFalse(design().newStyle(design().getDiagram(), "name").canExecute());
	}

	@Test
	void deletingANodeTakesTheLinesThatNeedIt() {
		write();
		place("makers");
		place("shelves/articles");
		place("Article.madeBy");
		place("Book.sequels");
		DiagramDesign design = design();
		NodeSettings makers = design.getDiagram().getNodes().get(1);
		assertEquals(List.of("madeBy"), design.getStranded(makers).stream().map(EdgeSettings::getReference).toList());
		Command delete = design.delete(makers);
		assertEquals("Delete Node and Its Lines", delete.getLabel());
		execute(delete);
		assertEquals("shelves{articles} | Book.sequels", text(design()));
		undoes("shelves{articles} makers | Article.madeBy Book.sequels");
		read();
		assertFalse(design().delete(design().getDiagram().getNodes().get(0)).canExecute(), "a diagram has a node");
		assertFalse(design().delete(design().getDiagram()).canExecute());

		NodeSettings articles = design().getDiagram().getNodes().get(0).getNodes().get(0);
		assertSame(articles.eContainer(), execute(design().delete(articles)));
		assertEquals("shelves | ", text(design()));
		read();
	}

	@Test
	void theFirstChangeWritesAnAnnotatedDiagram() {
		annotate("Map: nodes shelves{articles as Book}, makers; edges Book.madeBy; layout grid");
		DiagramDesign design = design();
		assertFalse(design.isWritten());
		assertEquals("shelves{articles:Book} makers | Book.madeBy", text(design));
		assertEquals(DiagramLayout.GRID, design.getDiagram().getLayout());
		NodeSettings books = design.getDiagram().getNodes().get(0).getNodes().get(0);
		assertSame(book, design.classOf(books));
		StyleSettings style = (StyleSettings) execute(design.newStyle(books, "name"));
		assertSame(file, EcoreUtil.getRootContainer(style));
		assertEquals("shelves{articles:Book[name]} makers | Book.madeBy", text(design()));
		assertTrue(design().isWritten());
		assertEquals(1, DiagramDesign.of(application).size(), "the file's is instead of the annotation's");
		assertEquals(1, read().nodes().get(0).nodes().get(0).styles().size());
		undoes("shelves{articles:Book} makers | Book.madeBy");
		stack.undo();
		assertTrue(file.getDiagrams().isEmpty());

		DiagramDesign again = design();
		EObject written = execute(again.customize(again.getDiagram().getEdges().get(0)));
		assertSame(design().getDiagram().getEdges().get(0), written);
		assertFalse(design().customize(written).canExecute());
	}

	@Test
	void choicesOfAnAnnotatedDiagramCanBeNested() {
		annotate("Map: nodes shelves, makers");
		place("shelves/articles");
		assertEquals("shelves{articles} makers | ", text(design()));
	}

	@Test
	void findsWhatDeclaresAFigure() {
		write();
		place("makers");
		place("shelves/articles");
		place("Article.madeBy");
		DiagramDefinition drawn = read();
		DiagramSettings diagram = design().getDiagram();
		assertSame(diagram.getNodes().get(1), design().getPart(drawn, drawn.nodes().get(1)));
		assertSame(diagram.getNodes().get(0).getNodes().get(0), design().getPart(drawn, drawn.nodes().get(0).nodes().get(0)));
		assertSame(diagram.getEdges().get(0), design().getPart(drawn, drawn.edges().get(0)));
		place("Book.sequels");
		assertNull(design().getPart(drawn, drawn.edges().get(0)), "it was drawn before that");
	}

	@Test
	void partsWithMistakesCanStillBeChanged() {
		write();
		place("makers");
		DiagramDesign design = design();
		design.getDiagram().getNodes().get(0).setPath("shelfs");
		assertNull(design.classOf(design.getDiagram().getNodes().get(0)));
		assertTrue(choices(design()).contains("shelves"));
		execute(design().delete(design().getDiagram().getNodes().get(0)));
		assertEquals("makers | ", text(design()));
	}
}
