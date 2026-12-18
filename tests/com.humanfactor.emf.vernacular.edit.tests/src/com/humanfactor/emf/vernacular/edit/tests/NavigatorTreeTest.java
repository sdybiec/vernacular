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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.tree.TreeFilter;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** The navigator's order, filters and hidden classes. */
class NavigatorTreeTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private final List<Object> refreshed = new ArrayList<>();
	private EObject library;
	private EObject emma;
	private EObject dune;
	private EObject zen;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		library = m.newLibrary("City");
		emma = m.newBook("Emma");
		dune = m.newBook("dune");
		zen = m.newNovel("Zen");
		m.books(library).addAll(List.of(emma, zen, dune));
	}

	private void use(Presentation presentation) {
		factory = new PresentationAdapterFactory(itemProviders, presentation);
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isContentRefresh()) {
				refreshed.add(viewer.getElement());
			}
		});
	}

	@AfterEach
	void tearDown() {
		if (factory != null) {
			factory.dispose();
		}
		itemProviders.dispose();
	}

	private List<Object> children(Object object) {
		return new ArrayList<>(((ITreeItemContentProvider) factory.adapt(object, ITreeItemContentProvider.class))
				.getChildren(object));
	}

	private List<String> titles(Object object) {
		List<String> titles = new ArrayList<>();
		for (Object child : children(object)) {
			titles.add(((IItemLabelProvider) factory.adapt(child, IItemLabelProvider.class)).getText(child));
		}
		return titles;
	}

	/** The titles shown for the library's books, under its Books node: libraries group their lists. */
	private List<String> bookTitles() {
		return titles(factory.getGroup(library, m.libraryBooks));
	}

	@Test
	void referencesAreOrderedByAPathTheLabelOrCodeWhileTheModelKeepsItsOrder() {
		use(Presentation.empty().label(m.book, "{title}").order(m.libraryBooks, "title"));
		assertEquals(List.of("dune", "Emma", "Zen"), bookTitles(), "text ignores case");
		assertEquals(List.of(emma, zen, dune), m.books(library), "the model keeps its order");

		use(Presentation.empty().label(m.book, "{title}").order(m.libraryBooks, "label descending"));
		assertEquals(List.of("Zen", "Emma", "dune"), bookTitles());

		m.books(library).get(0).eSet(m.bookPages, 300);
		zen.eSet(m.bookPages, 100);
		use(Presentation.empty().label(m.book, "{title}").order(m.libraryBooks,
				Comparator.comparing((EObject book) -> (Integer) book.eGet(m.bookPages)), "pages"));
		assertEquals(List.of("dune", "Zen", "Emma"), bookTitles());
	}

	@Test
	void changesToWhatAnOrderReadsRefreshTheTree() {
		use(Presentation.empty().label(m.book, "{title}").order(m.libraryBooks, "title"));
		bookTitles();
		refreshed.clear();
		emma.eSet(m.bookTitle, "Anna");
		assertTrue(refreshed.contains(library), String.valueOf(refreshed));
		assertEquals(List.of("Anna", "dune", "Zen"), bookTitles());

		use(Presentation.empty().label(m.book, "{title}[ by {author}]").order(m.libraryBooks, "label"));
		EObject austen = m.newWriter("Austen");
		m.writers(library).add(austen);
		bookTitles();
		refreshed.clear();
		zen.eSet(m.bookAuthor, austen);
		assertTrue(refreshed.contains(library), "a label change reorders: " + refreshed);
	}

	@Test
	void hiddenClassesAndFiltersLeaveObjectsOutOfTheTreeOnly() {
		use(Presentation.empty().label(m.book, "{title}").label(m.library, "{name} ({books#})")
				.hide(m.novel, true));
		assertEquals(List.of("Emma", "dune"), bookTitles());
		assertEquals("City (3)", ((IItemLabelProvider) factory.adapt(library, IItemLabelProvider.class))
				.getText(library), "counts see every object");

		use(Presentation.empty().label(m.book, "{title}").filter(m.book, "Hide Untitled", "no title", false)
				.filter(m.book, "Hide Short", book -> ((Integer) book.eGet(m.bookPages)) < 100, true, "pages"));
		emma.eSet(m.bookPages, 400);
		dune.eSet(m.bookPages, 600);
		zen.eSet(m.bookTitle, "");
		zen.eSet(m.bookPages, 200);
		assertEquals(List.of("Emma", "", "dune"), bookTitles());
		TreeFilter untitled = factory.getPresentation().getFilters(m.ePackage).get(0);
		assertEquals("Hide Untitled", untitled.name());
		assertFalse(factory.isFilterOn(untitled));
		factory.setFilterOn("Hide Untitled", true);
		assertEquals(List.of("Emma", "dune"), bookTitles());

		refreshed.clear();
		dune.eSet(m.bookPages, 50);
		assertTrue(refreshed.contains(library), "the filter's paths are watched: " + refreshed);
		assertEquals(List.of("Emma"), bookTitles());
		assertEquals(3, m.books(library).size());
	}

	@Test
	void groupsAndPartitionsShowTheOrderedShownValues() {
		use(Presentation.empty().label(m.book, "{title}").group(m.libraryBooks, "Books").partition(m.libraryBooks, 2)
				.order(m.libraryBooks, "title").hide(m.novel, true));
		m.books(library).add(m.newBook("Anna"));
		FeatureGroup books = children(library).stream().filter(FeatureGroup.class::isInstance)
				.map(FeatureGroup.class::cast).filter(g -> g.getReference() == m.libraryBooks).findFirst()
				.orElseThrow();
		List<Object> partitions = children(books);
		assertEquals(2, partitions.size(), "three shown books in runs of two");
		assertEquals(List.of("Anna", "dune"), titles(partitions.get(0)));
		assertEquals(List.of("Emma"), titles(partitions.get(1)));
		assertEquals(4, books.getValues().size(), "deleting the group still sees every book");
	}

	@Test
	void orderedReferencesCannotBeReorderedByMoving() {
		use(Presentation.empty().order(m.libraryBooks, "title"));
		AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		assertFalse(MoveCommand.create(domain, library, m.libraryBooks, dune, 0).canExecute());
		use(Presentation.empty());
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		assertTrue(MoveCommand.create(domain, library, m.libraryBooks, dune, 0).canExecute());
	}

	@Test
	void ordersAndFiltersAreReadFromAnnotationsAndCheckedWhenRead() {
		assertEquals("title descending", TreeOrder.parse(m.book, "title descending").getSource());
		assertTrue(assertThrows(IllegalArgumentException.class, () -> TreeOrder.parse(m.book, "titel")).getMessage()
				.startsWith("Order for Book: "));
		assertThrows(IllegalArgumentException.class, () -> TreeOrder.parse(m.book, " descending"));

		List<TreeFilter> filters = TreeFilter.parseList(m.book, "Hide Untitled when no title on; Long when pages");
		assertEquals(List.of("Hide Untitled", "Long"), filters.stream().map(TreeFilter::name).toList());
		assertEquals(List.of(true, false), filters.stream().map(TreeFilter::on).toList());
		assertTrue(assertThrows(IllegalArgumentException.class, () -> TreeFilter.parseList(m.book, "Hide untitled"))
				.getMessage().contains("expected NAME when CONDITION [on]"));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> TreeFilter.parseList(m.book, "X when titel"))
				.getMessage().startsWith("In 'X when titel', "));

		annotate(m.libraryBooks, Presentation.ORDER, "title");
		annotate(m.novel, Presentation.HIDDEN, "true");
		annotate(m.book, Presentation.FILTERS, "Hide Untitled when no title on");
		try {
			use(Presentation.fromAnnotations().label(m.book, "{title}"));
			zen.eSet(m.bookTitle, "Anna");
			emma.eSet(m.bookTitle, "");
			assertEquals(List.of("dune"), bookTitles(), "Zen is a novel; Emma has no title");
			assertInstanceOf(TreeOrder.class, factory.getPresentation().getOrder(m.libraryBooks));
		} finally {
			unannotate(m.libraryBooks, Presentation.ORDER);
			unannotate(m.novel, Presentation.HIDDEN);
			unannotate(m.book, Presentation.FILTERS);
		}
	}

	private static void unannotate(EModelElement element, String key) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		annotation.getDetails().removeKey(key);
		if (annotation.getDetails().isEmpty()) {
			element.getEAnnotations().remove(annotation);
		}
	}

	private static void annotate(EModelElement element, String key, String value) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(Presentation.SOURCE);
			element.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(key, value);
	}
}
