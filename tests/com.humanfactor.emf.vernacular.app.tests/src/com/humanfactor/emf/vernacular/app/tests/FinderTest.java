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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.find.FindMatch;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.FindResult;
import com.humanfactor.emf.vernacular.edit.find.Finder;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** The headless search behind Edit > Find. */
class FinderTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory labels;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject children;
	private EObject solaris;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		labels = new PresentationAdapterFactory(itemProviders, Presentation.empty()
				.label(m.library, "The {name} Library").label(m.book, "{title}").label(m.writer, "{name}"));
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		dune.eSet(m.bookIsbn, "978-0441013593");
		children = m.newBook("Children of Dune");
		solaris = m.newBook("Solaris");
		m.writers(library).add(herbert);
		m.books(library).addAll(List.of(dune, children, solaris));
	}

	@AfterEach
	void tearDown() {
		labels.dispose();
		itemProviders.dispose();
	}

	private static List<EObject> objects(FindResult result) {
		return result.matches().stream().map(FindMatch::object).toList();
	}

	@Test
	void findsTextInLabelsAndValuesIgnoringCaseInTreeOrder() {
		Finder finder = new Finder();
		FindResult result = finder.find(library, FindQuery.text("DUNE"), labels);
		assertEquals(List.of(dune, children), objects(result));
		assertEquals("Label", result.matches().get(0).where());
		assertEquals("2 matches for \"dune\"", result.describe());
		assertNull(result.problem());

		assertEquals(List.of(library), objects(finder.find(library, FindQuery.text("library"), labels)),
				"only the library's label says Library");

		FindResult byValue = finder.find(library, FindQuery.text("0441"), labels);
		assertEquals(List.of(dune), objects(byValue));
		assertEquals("Isbn", byValue.matches().get(0).where(), "the attribute whose value matched");
	}

	@Test
	void searchesOnlyTheScopeAndWhatItContains() {
		FindResult result = new Finder().find(dune, FindQuery.text("dune"), labels);
		assertEquals(List.of(dune), objects(result));
		assertEquals("1 match for \"dune\"", result.describe());
	}

	@Test
	void conditionsApplyToTheClassesTheyCanBeReadFor() {
		Finder finder = new Finder();
		assertEquals(List.of(dune), objects(finder.find(library, FindQuery.condition("isbn"), labels)),
				"a book with an ISBN; the library and writer are skipped");
		assertEquals(List.of(children, solaris),
				objects(finder.find(library, FindQuery.condition("no isbn"), labels)));
		assertEquals(List.of(library), objects(finder.find(library, FindQuery.condition("any books: isbn"), labels)));
		assertEquals(List.of(herbert, children, solaris), objects(finder.find(library,
				FindQuery.matching(o -> String.valueOf(o.eGet(o.eClass().getEAllAttributes().get(0))).contains("r")),
				labels)));

		FindResult nothing = finder.find(library, FindQuery.condition("shelved"), labels);
		assertEquals(List.of(), nothing.matches());
		assertTrue(nothing.problem().startsWith("The condition \"shelved\" doesn't apply to anything here: "),
				nothing.problem());
		assertEquals("No matches for \"shelved\"", nothing.describe());
	}

	@Test
	void searchProvidersAddWhatTheBuiltInSearchMissesOncePerObject() {
		Finder finder = new Finder().addProvider((scope, query) -> List.of(new FindMatch(dune, "Elsewhere"),
				new FindMatch(herbert, "Elsewhere")));
		FindResult result = finder.find(library, FindQuery.text("solaris"), labels);
		assertEquals(List.of(solaris, dune, herbert), objects(result));
		assertEquals(List.of("Label", "Elsewhere", "Elsewhere"),
				result.matches().stream().map(FindMatch::where).toList());

		FindResult already = finder.find(library, FindQuery.text("dune"), labels);
		assertEquals(List.of(dune, children, herbert), objects(already));
		assertEquals("Label", already.matches().get(0).where(), "the built-in match is kept");
	}

	@Test
	void refusesAnEmptyQuery() {
		assertThrows(IllegalArgumentException.class, () -> FindQuery.text(" "));
		assertThrows(IllegalArgumentException.class, () -> FindQuery.condition(""));
	}
}
