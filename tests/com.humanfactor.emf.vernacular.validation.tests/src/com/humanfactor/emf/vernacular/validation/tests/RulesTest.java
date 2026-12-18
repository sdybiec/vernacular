/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.regex.Pattern;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Labels;
import com.humanfactor.emf.vernacular.validation.Rule;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

class RulesTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	private List<RuleDiagnostic> problems(EObject object, Rule<EObject> rule) {
		ValidatorRegistry registry = new ValidatorRegistry().register(ClassValidator.of(object.eClass(), rule));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		return RuleDiagnostic.collect(validator.validate(object));
	}

	@Test
	void notBlankRejectsMissingEmptyAndWhitespace() {
		Rule<EObject> rule = Rules.notBlank("title", m.bookTitle);
		for (String title : new String[] { null, "", "   " }) {
			List<RuleDiagnostic> problems = problems(m.newBook(title), rule);
			assertEquals(1, problems.size(), () -> "title=" + title);
			RuleDiagnostic problem = problems.get(0);
			assertEquals("Title must not be blank.", problem.getMessage());
			assertEquals(Diagnostic.ERROR, problem.getSeverity());
			assertEquals("title", problem.getRuleId());
			assertSame(m.bookTitle, problem.getFeature());
		}
		assertTrue(problems(m.newBook("Dune"), rule).isEmpty());
	}

	@Test
	void notBlankRequiresSingleValuedAttribute() {
		org.eclipse.emf.ecore.EAttribute many = org.eclipse.emf.ecore.EcoreFactory.eINSTANCE.createEAttribute();
		many.setName("tags");
		many.setUpperBound(-1);
		assertThrows(IllegalArgumentException.class, () -> Rules.notBlank("tags", many));
	}

	@Test
	void matchesChecksFormatAndIgnoresMissingValues() {
		Rule<EObject> rule = Rules.matches("isbn", m.bookIsbn, Pattern.compile("\\d{13}"), Diagnostic.WARNING, null);
		EObject book = m.newBook("Dune");
		assertTrue(problems(book, rule).isEmpty(), "missing value passes");

		book.eSet(m.bookIsbn, "978-0441");
		List<RuleDiagnostic> problems = problems(book, rule);
		assertEquals(1, problems.size());
		assertEquals("Isbn '978-0441' is not in the expected format.", problems.get(0).getMessage());
		assertEquals(Diagnostic.WARNING, problems.get(0).getSeverity());

		book.eSet(m.bookIsbn, "9780441013593");
		assertTrue(problems(book, rule).isEmpty());
	}

	@Test
	void inRangeChecksBothBounds() {
		Rule<EObject> rule = Rules.inRange("pages", m.bookPages, 1, 900, Diagnostic.ERROR, null);
		EObject book = m.newBook("Dune");
		book.eSet(m.bookPages, 0);
		assertEquals("Pages must be between 1 and 900; it is 0.", problems(book, rule).get(0).getMessage());
		book.eSet(m.bookPages, 901);
		assertEquals(1, problems(book, rule).size());
		book.eSet(m.bookPages, 412);
		assertTrue(problems(book, rule).isEmpty());
	}

	@Test
	void inRangeWithOneOpenEnd() {
		Rule<EObject> rule = Rules.inRange("pages", m.bookPages, 1, null, Diagnostic.ERROR, null);
		EObject book = m.newBook("Dune");
		book.eSet(m.bookPages, -3);
		assertEquals("Pages must be at least 1; it is -3.", problems(book, rule).get(0).getMessage());
		book.eSet(m.bookPages, 100000);
		assertTrue(problems(book, rule).isEmpty());
	}

	@Test
	void inRangeRejectsBadBounds() {
		assertThrows(IllegalArgumentException.class,
				() -> Rules.inRange("p", m.bookPages, null, null, Diagnostic.ERROR, null));
		assertThrows(IllegalArgumentException.class,
				() -> Rules.inRange("p", m.bookPages, 10, 1, Diagnostic.ERROR, null));
	}

	@Test
	void uniqueByReportsEachDuplicatedKeyOnceOnTheOwner() {
		Rule<EObject> rule = Rules.uniqueBy("uniqueTitles", m.libraryBooks, m.bookTitle, Diagnostic.ERROR, null);
		EObject library = m.newLibrary("City");
		m.books(library).add(m.newBook("Dune"));
		m.books(library).add(m.newBook("Emma"));
		m.books(library).add(m.newBook("Dune"));
		m.books(library).add(m.newBook("Dune"));
		m.books(library).add(m.newBook(null));
		m.books(library).add(m.newBook(null));

		List<RuleDiagnostic> problems = problems(library, rule);
		assertEquals(1, problems.size(), "null keys are ignored and each key is reported once");
		assertEquals("Books: 'Dune' is used 3 times; it must be unique.", problems.get(0).getMessage());
		assertSame(library, problems.get(0).getObject());
		assertSame(m.libraryBooks, problems.get(0).getFeature());
	}

	@Test
	void uniqueByRequiresManyValuedReference() {
		assertThrows(IllegalArgumentException.class,
				() -> Rules.uniqueBy("x", m.bookAuthor, m.writerName, Diagnostic.ERROR, null));
	}

	@Test
	void customMessagesAreMessageFormatPatterns() {
		Rule<EObject> rule = Rules.notBlank("title", m.bookTitle, Diagnostic.WARNING, "Every book needs a {0}.");
		assertEquals("Every book needs a Title.", problems(m.newBook(""), rule).get(0).getMessage());
	}

	@Test
	void humanizeTurnsModelNamesIntoWords() {
		assertEquals("First name", Labels.humanize("firstName"));
		assertEquals("ISBN code", Labels.humanize("ISBNCode"));
		assertEquals("Published on", Labels.humanize("published_on"));
		assertEquals("Title", Labels.humanize("title"));
		assertEquals("", Labels.humanize(""));
	}

	@Test
	void defaultObjectLabelUsesNameAttribute() {
		assertEquals("Writer 'Herbert'", Labels.DEFAULT.objectLabel(m.newWriter("Herbert")));
		assertEquals("Book", Labels.DEFAULT.objectLabel(m.newBook("Dune")), "Book has no 'name' feature");
	}
}
