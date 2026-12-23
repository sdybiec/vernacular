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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class NavigatorTabsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	@Test
	void oneTabPerContainmentReferenceByDefault() {
		assertEquals(List.of(new Tab("Writers", List.of(m.libraryWriters)), new Tab("Books", List.of(m.libraryBooks))),
				NavigatorTabs.fromAnnotations().getTabs(m.library));
	}

	@Test
	void tabsCanShowSeveralReferences() {
		assertEquals(List.of(new Tab("Everything", List.of(m.libraryWriters, m.libraryBooks))),
				NavigatorTabs.parse("Everything: writers, books", m.library));
		assertEquals("Books", NavigatorTabs.parse("books", m.library).get(0).title(), "untitled: the first reference");
		assertEquals(List.of("People", "Holdings"),
				NavigatorTabs.empty().tabs(m.library, "People: writers | Holdings: books").getTabs(m.library)
						.stream().map(Tab::title).toList());
	}

	@Test
	void rejectsWhatIsNotAContainmentReference() {
		assertEquals("Navigator \"name\" for Library: 'name' is not a containment reference",
				assertThrows(IllegalArgumentException.class, () -> NavigatorTabs.parse("name", m.library))
						.getMessage());
		assertThrows(IllegalArgumentException.class, () -> NavigatorTabs.parse("A: writers | B:", m.library));
	}

	@Test
	void aFileGivesTheSameTabsAsTheEquivalentAnnotation() {
		VernacularFactory files = VernacularFactory.eINSTANCE;
		VernacularModel file = files.createVernacularModel();
		file.setPackageURI(m.library.getEPackage().getNsURI());
		ClassNavigation entry = files.createClassNavigation();
		entry.setName("Library");
		NavigatorTab all = files.createNavigatorTab();
		all.setTitle("All");
		all.getReferences().addAll(List.of("books", "writers"));
		NavigatorTab writers = files.createNavigatorTab();
		writers.getReferences().add("writers");
		entry.getTabs().addAll(List.of(all, writers));
		file.getNavigation().add(entry);
		VernacularFiles.register(m.library.getEPackage(), file);
		try {
			assertEquals(NavigatorTabs.parse("All: books, writers | writers", m.library),
					NavigatorTabs.fromAnnotations().getTabs(m.library));
			assertEquals(2, NavigatorTabs.empty().getTabs(m.library).size(), "files not read");
		} finally {
			VernacularFiles.unregister(m.library.getEPackage());
		}
	}

	@Test
	void readsTheRootClassAnnotation() {
		EClass root = EcoreUtil.copy(m.library);
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(NavigatorTabs.NAVIGATOR, "All: books, writers");
		root.getEAnnotations().add(annotation);
		assertEquals("All", NavigatorTabs.fromAnnotations().getTabs(root).get(0).title());
		assertEquals(2, NavigatorTabs.empty().getTabs(root).size(), "annotations not read");
	}

	@Test
	void theTabsShowTheRootIfAsked() {
		assertFalse(NavigatorTabs.empty().getTabs(m.library).stream().anyMatch(Tab::showsRoot), "not by default");
		assertTrue(NavigatorTabs.empty().showRoot(m.library, true).getTabs(m.library).stream().allMatch(Tab::showsRoot));
		assertTrue(NavigatorTabs.empty().tabs(m.library, "All: books, writers").showRoot(m.library, true)
				.getTabs(m.library).get(0).showsRoot());

		EClass root = EcoreUtil.copy(m.library);
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(NavigatorTabs.SHOW_ROOT, "true");
		root.getEAnnotations().add(annotation);
		assertTrue(NavigatorTabs.fromAnnotations().isShowingRoot(root));
		assertFalse(NavigatorTabs.empty().isShowingRoot(root), "annotations not read");
		assertFalse(NavigatorTabs.fromAnnotations().showRoot(root, false).isShowingRoot(root), "code wins");
	}

	@Test
	void aFileSaysWhetherTheTabsShowTheRoot() {
		VernacularFactory files = VernacularFactory.eINSTANCE;
		VernacularModel file = files.createVernacularModel();
		file.setPackageURI(m.library.getEPackage().getNsURI());
		ClassNavigation entry = files.createClassNavigation();
		entry.setName("Library");
		entry.setShowRoot(true);
		file.getNavigation().add(entry);
		VernacularFiles.register(m.library.getEPackage(), file);
		try {
			assertTrue(NavigatorTabs.fromAnnotations().getTabs(m.library).stream().allMatch(Tab::showsRoot),
					"also where the file declares no tabs");
		} finally {
			VernacularFiles.unregister(m.library.getEPackage());
		}
	}
}
