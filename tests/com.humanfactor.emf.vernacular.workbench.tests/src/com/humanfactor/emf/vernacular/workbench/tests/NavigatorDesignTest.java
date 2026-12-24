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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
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

import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Inherited;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Place;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/** Arranging the navigator of a shop with books, staff and orders, in its model file. */
class NavigatorDesignTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final EAttribute HIDDEN = P.getClassNavigation_Hidden();
	private static final EAttribute GROUPS = P.getClassNavigation_GroupReferences();
	private static final EAttribute HIDE_EMPTY = P.getClassNavigation_HideEmptyGroups();

	private final EPackage model = EcoreFactory.eINSTANCE.createEPackage();
	private final EClass article = eClass("Article");
	private final EClass book = eClass("Book");
	private final EClass person = eClass("Person");
	private final EClass order = eClass("Order");
	private final EClass shop = eClass("Shop");
	private final EReference books = list("books", book);
	private final EReference staff = list("staff", person);
	private final EReference orders = list("orders", order);
	private final VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
	private final BasicCommandStack stack = new BasicCommandStack();
	private Resource resource;
	private Application application;

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		var attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName("name" + name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		eClass.getEStructuralFeatures().add(attribute);
		model.getEClassifiers().add(eClass);
		return eClass;
	}

	private EReference list(String name, EClass type) {
		EReference list = EcoreFactory.eINSTANCE.createEReference();
		list.setName(name);
		list.setEType(type);
		list.setContainment(true);
		list.setUpperBound(-1);
		shop.getEStructuralFeatures().add(list);
		return list;
	}

	@BeforeEach
	void open() {
		model.setName("shop");
		model.setNsPrefix("shop");
		model.setNsURI("http://example.org/shop");
		book.getESuperTypes().add(article);
		file.setPackageURI("http://example.org/shop");
		var domain = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(), stack);
		resource = new ResourceImpl(URI.createURI("shop.vernacular"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(file);
		application = ApplicationDesign.open(file, model);
	}

	@AfterEach
	void close() {
		ApplicationDesign.close(file);
	}

	private NavigatorDesign design() {
		return new NavigatorDesign(application, shop);
	}

	/** The tabs, each a title and its lists, and after a bar the lists on none. */
	private String text() {
		NavigatorDesign design = design();
		String tabs = design.getTabs().stream().map(tab -> design.getTitle(tab.tab()) + ": " + lists(design, tab.tab()))
				.collect(Collectors.joining("; "));
		String none = lists(design, NavigatorDesign.NO_TAB);
		return none.isEmpty() ? tabs : tabs + " | " + none;
	}

	private static String lists(NavigatorDesign design, int tab) {
		return design.getLists(tab).stream().map(place -> place.list().getName()).collect(Collectors.joining(", "));
	}

	private Object execute(Command command) {
		assertTrue(command.canExecute());
		EObject before = EcoreUtil.copy(file);
		stack.execute(command);
		Object result = command.getResult().isEmpty() ? null : command.getResult().iterator().next();
		EObject after = EcoreUtil.copy(file);
		stack.undo();
		assertTrue(EcoreUtil.equals(before, file), "undone");
		stack.redo();
		assertTrue(EcoreUtil.equals(after, file), "done again");
		return result;
	}

	private static Place place(int tab, EReference list) {
		return new Place(tab, list);
	}

	@Test
	void theFirstChangeWritesTheTabsAsTheyWere() {
		assertEquals("Books: books; Staff: staff; Orders: orders", text());
		assertFalse(design().isWritten());
		assertNull(design().getSetting(0));

		assertEquals(new Place(0, staff), execute(design().move(place(1, staff), new Place(0), false)));

		assertEquals("Books: books, staff; Orders: orders", text());
		assertTrue(design().isWritten());
		assertNull(file.getNavigation().get(0).getTabs().get(0).getTitle(), "it is still named after its first list");
		assertEquals(new Place(1), design().placeOf(design().getSetting(1)));
	}

	@Test
	void tabsAreAddedNamedMovedAndDeleted() {
		assertEquals(new Place(1), execute(design().newTab(place(0, books))));
		assertEquals("Books: books; New Tab: ; Staff: staff; Orders: orders", text());
		assertEquals(new Place(1), execute(design().rename(new Place(1), " People ")));
		assertFalse(design().rename(new Place(1), "People").canExecute(), "it is called that");
		assertEquals(new Place(1, staff), execute(design().move(place(2, staff), new Place(1), false)));
		assertEquals("Books: books; People: staff; Orders: orders", text(), "a tab whose last list goes is removed");

		assertEquals(new Place(0), execute(design().shift(new Place(1), true)));
		assertEquals("People: staff; Books: books; Orders: orders", text());
		assertFalse(design().shift(new Place(0), true).canExecute());
		assertEquals(new Place(1), execute(design().move(new Place(0), new Place(2), true)));
		assertEquals("Books: books; People: staff; Orders: orders", text());
		assertFalse(design().move(new Place(1), new Place(2), true).canExecute(), "it is there");
		assertFalse(design().move(new Place(1), new Place(NavigatorDesign.NO_TAB), false).canExecute());

		assertEquals(new Place(1), execute(design().delete(new Place(1))));
		assertEquals("Books: books; Orders: orders | staff", text());
		assertEquals(new Place(1, staff), execute(design().move(place(NavigatorDesign.NO_TAB, staff), place(1, orders), true)));
		assertEquals("Staff: staff, orders", text().split("; ")[1], "named after its first list, now another");

		execute(design().rename(new Place(1), "Work"));
		execute(design().rename(new Place(1), ""));
		assertNull(design().getOwnTitle(1));
		execute(design().reset());
		assertEquals("Books: books; Staff: staff; Orders: orders", text());
		assertEquals(List.of(), file.getNavigation());
		assertFalse(design().reset().canExecute());
	}

	@Test
	void listsAreOrderedAndTakenOff() {
		execute(design().move(place(1, staff), place(0, books), false));
		execute(design().move(place(1, orders), place(0, books), false));
		assertEquals("Books: books, orders, staff", text());
		assertEquals(place(0, staff), execute(design().shift(place(0, staff), true)));
		assertEquals("Books: books, staff, orders", text());
		assertFalse(design().shift(place(0, orders), false).canExecute());
		assertFalse(design().move(place(0, orders), new Place(0), false).canExecute(), "it is the last one");
		assertEquals(place(NavigatorDesign.NO_TAB, staff), execute(design().delete(place(0, staff))));
		assertEquals("Books: books, orders | staff", text());
		assertFalse(design().delete(place(NavigatorDesign.NO_TAB, staff)).canExecute());
		assertFalse(design().shift(place(NavigatorDesign.NO_TAB, staff), true).canExecute());
		execute(design().delete(place(0, books)));
		execute(design().delete(place(0, orders)));
		assertEquals("Books: books; Staff: staff; Orders: orders", text(), "without tabs there is one for each again");
	}

	@Test
	void tabsInAnAnnotationAreWrittenWithTheFirstChange() {
		EcoreUtil.setAnnotation(shop, Presentation.SOURCE, "navigator", "People: staff | Books: books");
		assertEquals("People: staff; Books: books | orders", text());
		assertTrue(design().isAnnotated());
		execute(design().newTab(null));
		assertEquals("People: staff; Books: books; New Tab:  | orders", text());

		execute(design().reset());
		EcoreUtil.setAnnotation(shop, Presentation.SOURCE, "navigator", "People: stuff");
		assertTrue(design().getMistake().contains("stuff"));
		assertEquals(" | books, staff, orders", text());
		assertFalse(design().has(new Place(0)));
	}

	@Test
	void aListIsArranged() {
		assertNull(design().getSettings(books));
		execute(design().setGrouped(books, false));
		assertFalse(design().getSettings(books).getGrouping().isGrouped());
		execute(design().setGroupLabel(books, "Titles ({books#})"));
		assertEquals("Titles ({books#})", design().getSettings(books).getGrouping().getLabel());
		execute(design().setPartitioning(books, NavigatorDesign.by(Presentation.FIRST_LETTER)));
		assertFalse(design().setPartitioning(books, NavigatorDesign.by(Presentation.FIRST_LETTER)).canExecute());
		assertEquals(Presentation.FIRST_LETTER,
				((ClassifiedPartitions) design().getSettings(books).getPartitioning()).getClassifier());
		execute(design().setOrder(books, "nameBook descending"));
		assertFalse(design().setOrder(books, " nameBook descending ").canExecute());

		execute(design().setOrder(books, " "));
		execute(design().setPartitioning(books, null));
		execute(design().setGrouped(books, null));
		assertEquals(List.of(), file.getNavigation(), "what says nothing is removed");
	}

	@Test
	void aClassSaysWhereItsSettingsComeFrom() {
		assertEquals(new Inherited(true, null), design().getInherited(shop, GROUPS), "it has several lists");
		assertEquals(new Inherited(false, null), design().getInherited(book, GROUPS));
		assertEquals(article, execute(design().set(article, HIDDEN, true)));
		assertEquals(new Inherited(true, "Article"), design().getInherited(book, HIDDEN));
		assertNull(design().get(book, HIDDEN));
		execute(design().set(article, HIDE_EMPTY, true));
		assertEquals(new Inherited(true, "Article"), design().getInherited(book, HIDE_EMPTY));
		EcoreUtil.setAnnotation(book, Presentation.SOURCE, "hideEmptyGroups", "false");
		assertEquals(new Inherited(false, "Book"), design().getInherited(book, HIDE_EMPTY));
		execute(design().set(article, HIDDEN, null));
		execute(design().set(article, HIDE_EMPTY, null));
		assertEquals(List.of(), file.getNavigation());
		assertFalse(design().set(article, HIDDEN, null).canExecute());
	}

	@Test
	void filtersAreAddedAndRemoved() {
		FilterSettings filter = (FilterSettings) execute(design().newFilter(article));
		assertNotNull(filter);
		assertEquals(1, design().getFilters(article).size());
		EcoreUtil.setAnnotation(book, Presentation.SOURCE, Presentation.FILTERS, "Hide Named when nameBook");
		assertEquals(List.of("Hide Named, from Book's annotations", "New Filter, from Article"),
				design().getInheritedFilters(book));
		execute(design().deleteFilter(design().getFilters(article).get(0)));
		assertEquals(List.of(), file.getNavigation());
	}

	@Test
	void aFileThatCannotBeChangedStaysAsItIs() {
		ApplicationDesign.close(file);
		ClassNavigation entry = VernacularFactory.eINSTANCE.createClassNavigation();
		entry.setName("Shop");
		file.getNavigation().add(entry);
		var domain = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(), stack) {
			@Override
			public boolean isReadOnly(Resource asked) {
				return true;
			}
		};
		domain.getResourceSet().getResources().add(resource);
		application = ApplicationDesign.open(file, model);
		assertFalse(design().isEditable(shop));
		for (Command command : List.of(design().newTab(null), design().move(place(1, staff), new Place(0), false),
				design().setOrder(books, "label"), design().set(book, HIDDEN, true), design().newFilter(book))) {
			assertFalse(command.canExecute());
		}
	}

	@Test
	void aPreviewCanShowWhatIsHiddenAndSayWhy() {
		execute(design().set(article, HIDDEN, true));
		execute(design().set(shop, HIDE_EMPTY, true));
		execute(design().newFilter(person));
		FilterSettings filter = design().getFilters(person).get(0);
		filter.setName("Hide Everyone");
		filter.setCondition("namePerson");
		ApplicationPreview preview = new ApplicationPreview(model, true);
		try {
			assertEquals(List.of(), preview.apply(application));
			preview.showSample(preview.getCopy(shop));
			EObject root = preview.getRoot();
			assertEquals(shop, preview.getDescribed(root.eClass()));
			assertEquals(books, preview.getDescribed(preview.getCopy(books)));
			FeatureGroup shownBooks = preview.getAdapterFactory().getGroup(root, preview.getCopy(books));
			FeatureGroup shownStaff = preview.getAdapterFactory().getGroup(root, preview.getCopy(staff));
			assertFalse(shownBooks.getNodes().isEmpty(), "they show");
			assertEquals("Article is hidden.", preview.whyHidden(shownBooks.getValues().get(0)));
			assertEquals("Shop hides its groups while they are empty.", preview.whyHidden(shownBooks));
			assertNull(preview.whyHidden(shownStaff.getValues().get(0)), "the filter is off");
			filter.setOn(true);
			preview.apply(application);
			assertEquals("The filter Hide Everyone is on.", preview.whyHidden(shownStaff.getValues().get(0)));
			assertNull(preview.whyHidden(preview.getAdapterFactory().getGroup(root, preview.getCopy(orders))));

			execute(design().setPartitioning(orders, NavigatorDesign.by("byTheApplication")));
			assertEquals(List.of(), preview.apply(application));
			FeatureGroup shownOrders = preview.getAdapterFactory().getGroup(root, preview.getCopy(orders));
			assertEquals(shownOrders.getValues(), shownOrders.getNodes(), "a classifier that only code has makes none here");
		} finally {
			preview.dispose();
		}
	}
}
