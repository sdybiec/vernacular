/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.children;
import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.file;
import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.parent;
import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.texts;
import static com.humanfactor.emf.vernacular.app.tests.CambiumLibrary.values;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.Initialization;

/** A library whose books are a feature map, seen as its two lists: borrowed and returned books. */
class FeatureMapTest {

	private final CambiumLibrary m = new CambiumLibrary(CambiumLibrary.NESTED);
	private final EReference borrowed = m.reference("borrowedBooks");
	private final EReference returned = m.reference("returnedBooks");
	private PresentationAdapterFactory items;
	private ModelDocument document;
	private EditingDomain domain;
	private CommandStack stack;
	private EObject root;

	@TempDir
	Path folder;

	@BeforeEach
	void open() throws Exception {
		items = CambiumLibrary.presentation(Presentation.fromAnnotations().partition(returned, 50));
		document = m.open(folder, items);
		domain = document.getEditingDomain();
		stack = domain.getCommandStack();
		root = document.getRoot();
	}

	@AfterEach
	void close() {
		document.close();
	}

	private FeatureGroup group(EReference reference) {
		return children(items, root).stream().filter(FeatureGroup.class::isInstance).map(FeatureGroup.class::cast)
				.filter(group -> group.getReference() == reference).findFirst().orElseThrow();
	}

	private String sizes() {
		return values(root, borrowed).size() + " borrowed, " + values(root, returned).size() + " returned";
	}

	@Test
	void groupsAndPartitionsEachList() {
		assertEquals(List.of("Writers", "Borrowed books", "Returned books", "Patrons"),
				texts(items, children(items, root)));
		assertEquals(values(root, borrowed), children(items, group(borrowed)));
		List<?> partitions = children(items, group(returned));
		assertEquals(List.of("1\u201350", "51\u2013100", "101\u2013105"), texts(items, partitions));
		assertEquals(values(root, returned).subList(50, 100), children(items, partitions.get(1)));
		assertSame(partitions.get(1), parent(items, values(root, returned).get(60)));
	}

	/** As many books as Cambium's whole catalog. */
	@Test
	void groupsAndPartitionsALargeListQuickly() {
		EObject large = EcoreUtil.create(m.libraryClass);
		List<EObject> books = new java.util.ArrayList<>();
		for (int i = 0; i < 20_000; i++) {
			books.add(EcoreUtil.create(m.book));
		}
		org.eclipse.emf.ecore.util.FeatureMap map = (org.eclipse.emf.ecore.util.FeatureMap) large
				.eGet(m.libraryClass.getEStructuralFeature("books"));
		map.addAll(returned, books);
		org.junit.jupiter.api.Assertions.assertTimeout(java.time.Duration.ofSeconds(10), () -> {
			Object group = children(items, large).stream().filter(FeatureGroup.class::isInstance)
					.filter(each -> ((FeatureGroup) each).getReference() == returned).findFirst().orElseThrow();
			List<?> partitions = children(items, group);
			assertEquals(400, partitions.size());
			assertSame(partitions.get(399), parent(items, books.get(19_999)));
		});
	}

	@Test
	void ungroupedBooksAreShownAsThemselves() {
		PresentationAdapterFactory flat = CambiumLibrary.presentation(Presentation.fromAnnotations()
				.label(m.book, "{title}").groupReferences(m.libraryClass, false));
		List<?> children = children(flat, root);
		EObject book = values(root, borrowed).get(0);
		assertTrue(children.contains(book));
		assertEquals(book.eGet(m.book.getEStructuralFeature("title")), flat.getText(children.get(children.indexOf(book))));
		assertEquals(60 + 118 + 25, children.size());
	}

	@Test
	void addsAndDeletesInEitherList() {
		String before = sizes();
		stack.execute(AddCommand.create(domain, root, borrowed, EcoreUtil.create(m.book)));
		assertEquals("14 borrowed, 105 returned", sizes());
		stack.undo();
		assertEquals(before, sizes());
		EObject book = values(root, returned).get(70);
		Object author = book.eGet(m.book.getEStructuralFeature("author"));
		assertNotNull(author);
		stack.execute(domain.createCommand(DeleteCommand.class, new CommandParameter(null, null, List.of(book))));
		assertEquals("13 borrowed, 104 returned", sizes());
		stack.undo();
		assertEquals(70, values(root, returned).indexOf(book));
		assertSame(author, book.eGet(m.book.getEStructuralFeature("author")));
	}

	@Test
	void droppingABookOnTheOtherListMovesIt() {
		EObject book = values(root, returned).get(70);
		Command drop = DragAndDropCommand.create(domain, group(borrowed), 0.5f,
				DragAndDropFeedback.DROP_MOVE | DragAndDropFeedback.DROP_COPY | DragAndDropFeedback.DROP_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(book));
		assertTrue(drop.canExecute());
		stack.execute(drop);
		assertEquals("14 borrowed, 104 returned", sizes());
		assertTrue(values(root, borrowed).contains(book));
		stack.undo();
		assertEquals("13 borrowed, 105 returned", sizes());
		assertEquals(70, values(root, returned).indexOf(book));
		stack.redo();
		assertTrue(values(root, borrowed).contains(book));
		// And out of a list that isn't partitioned, into one that is.
		stack.execute(DragAndDropCommand.create(domain, group(returned), 0.5f, DragAndDropFeedback.DROP_MOVE,
				DragAndDropFeedback.DROP_MOVE, List.of(values(root, borrowed).get(0))));
		assertEquals("13 borrowed, 105 returned", sizes());
	}

	@Test
	void aMapOfContainedBooksIsNeverShown() {
		assertFalse(Initialization.shownOnForms(m.libraryClass.getEStructuralFeature("books")));
		assertEquals(List.of("Library's form: 'books' cannot be shown on a form: a feature map can only if its lists refer"
				+ " to objects without containing them, or hold enumeration values"),
				VernacularFiles.problems(m.library, List.of(file(m.library,
						"<forms name=\"Library\"><form><features>books</features></form></forms>"))).stream()
						.map(problem -> problem.message()).toList());
		assertEquals(List.of(), VernacularFiles.problems(m.library, List.of(file(m.library,
				"<navigation name=\"Library\"><tabs title=\"Catalog\" references=\"borrowedBooks returnedBooks\"/>"
						+ "<tabs title=\"People\" references=\"writers patrons\"/><features name=\"returnedBooks\">"
						+ "<partitioning xsi:type=\"vernacular:FixedSizePartitions\" size=\"50\"/></features></navigation>"))));
	}

	@Test
	void aDiagramCreatesInAList() {
		assertSame(returned, DiagramDefinition.on(m.libraryClass, "Books").node("returnedBooks").build().nodes().get(0)
				.creationReference());
	}

	@Test
	void savesAndReadsBothLists() {
		stack.execute(AddCommand.create(domain, root, borrowed, EcoreUtil.create(m.book)));
		assertTrue(document.save().getSeverity() < org.eclipse.emf.common.util.Diagnostic.ERROR);
		org.eclipse.emf.common.util.URI uri = root.eResource().getURI();
		document.close();
		assertTrue(document.open(uri).getSeverity() < org.eclipse.emf.common.util.Diagnostic.ERROR);
		root = document.getRoot();
		assertEquals("14 borrowed, 105 returned", sizes());
	}
}
