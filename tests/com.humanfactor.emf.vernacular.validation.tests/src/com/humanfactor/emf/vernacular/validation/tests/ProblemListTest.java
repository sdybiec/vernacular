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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

class ProblemListTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ValidationTracker tracker;
	private EObject library;
	private EObject dune;
	private EObject emma;

	@BeforeEach
	void setUp() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book,
						Rules.notBlank("title", m.bookTitle),
						Rules.inRange("pages", m.bookPages, 0, 900, Diagnostic.WARNING, null)))
				.register(ClassValidator.of(m.library,
						Rules.uniqueBy("uniqueTitles", m.libraryBooks, m.bookTitle, Diagnostic.ERROR, null)));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		tracker = new ValidationTracker(validator::validate);
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		emma = m.newBook("Emma");
		m.books(library).add(dune);
		m.books(library).add(emma);
	}

	@Test
	void startsWithTheTrackersProblems() {
		emma.eSet(m.bookPages, 1000);
		tracker.track(library);
		ProblemList problems = new ProblemList(tracker);
		assertEquals(1, problems.size());
		Problem problem = problems.getProblems().get(0);
		assertSame(emma, problem.object());
		assertSame(m.bookPages, problem.feature());
		assertEquals(Diagnostic.WARNING, problem.severity());
		assertEquals("pages", problem.ruleId());
		assertEquals(VernacularValidator.DIAGNOSTIC_SOURCE, problem.source());
	}

	@Test
	void followsChangesAndTellsListeners() {
		tracker.track(library);
		ProblemList problems = new ProblemList(tracker);
		AtomicInteger changes = new AtomicInteger();
		problems.addListener(list -> changes.incrementAndGet());
		assertEquals(0, problems.size());

		dune.eSet(m.bookTitle, " ");
		assertEquals(1, problems.count(Diagnostic.ERROR));
		assertTrue(changes.get() > 0);

		dune.eSet(m.bookTitle, "Dune");
		assertEquals(0, problems.size());
	}

	@Test
	void removedObjectsTakeTheirProblemsWithThem() {
		tracker.track(library);
		ProblemList problems = new ProblemList(tracker);
		emma.eSet(m.bookTitle, "");
		assertEquals(1, problems.size());
		m.books(library).remove(emma);
		assertEquals(0, problems.size());
	}

	@Test
	void worstFirstThenModelOrder() {
		tracker.track(library);
		ProblemList problems = new ProblemList(tracker);
		EObject third = m.newBook("Third");
		m.books(library).add(third);
		third.eSet(m.bookPages, 2000);
		dune.eSet(m.bookPages, 1000);
		emma.eSet(m.bookTitle, "Dune");

		List<String> order = problems.getProblems().stream()
				.map(p -> p.severity() + " " + p.ruleId() + " " + title(p.object())).toList();
		assertEquals(List.of("4 uniqueTitles library", "2 pages Dune", "2 pages Third"), order);
		assertEquals(1, problems.count(Diagnostic.ERROR));
		assertEquals(2, problems.count(Diagnostic.WARNING));
		assertEquals(0, problems.count(Diagnostic.INFO));
	}

	@Test
	void disposeStopsFollowing() {
		tracker.track(library);
		ProblemList problems = new ProblemList(tracker);
		problems.dispose();
		dune.eSet(m.bookTitle, "");
		assertEquals(0, problems.size());
	}

	@Test
	void breaksPlainDiagnosticsIntoProblems() {
		BasicDiagnostic root = new BasicDiagnostic("test", 0, "root", null);
		BasicDiagnostic group = new BasicDiagnostic("test", 0, "group", null);
		group.add(new BasicDiagnostic(Diagnostic.ERROR, "test", 1, "about pages", new Object[] { emma, m.bookPages }));
		group.add(new BasicDiagnostic(Diagnostic.OK, "test", 2, "fine", null));
		root.add(group);
		root.add(new BasicDiagnostic(Diagnostic.CANCEL, "test", 3, "cancelled", null));

		List<Problem> problems = ProblemList.problems(dune, root);
		assertEquals(2, problems.size());
		assertSame(emma, problems.get(0).object());
		assertSame(m.bookPages, problems.get(0).feature());
		assertNull(problems.get(0).ruleId());
		assertSame(dune, problems.get(1).object(), "falls back to the owner");
		assertEquals(Diagnostic.ERROR, problems.get(1).severity(), "cancel counts as an error");
	}

	private String title(EObject object) {
		return object.eClass() == m.library ? "library" : (String) object.eGet(m.bookTitle);
	}
}
