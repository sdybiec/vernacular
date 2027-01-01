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

import static org.junit.jupiter.api.Assertions.assertThrows;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationListener;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

class ValidationTrackerTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private final AtomicInteger validations = new AtomicInteger();
	private final List<String> events = new ArrayList<>();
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
		tracker = new ValidationTracker(object -> {
			validations.incrementAndGet();
			return validator.validate(object);
		});
		tracker.addListener(new ValidationListener() {
			@Override
			public void diagnosticChanged(EObject object, Diagnostic oldDiagnostic, Diagnostic newDiagnostic) {
				events.add("diagnostic " + name(object) + " " + oldDiagnostic.getSeverity() + "->"
						+ newDiagnostic.getSeverity());
			}

			@Override
			public void severityChanged(EObject object, int oldSeverity, int newSeverity) {
				events.add("severity " + name(object) + " " + oldSeverity + "->" + newSeverity);
			}
		});
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		emma = m.newBook("Emma");
		m.books(library).add(dune);
		m.books(library).add(emma);
	}

	private String name(EObject object) {
		if (object.eClass() == m.library) {
			return "library";
		}
		Object title = object.eGet(m.bookTitle);
		return title == null ? "book" : title.toString().isBlank() ? "blank" : title.toString();
	}

	@Test
	void trackingValidatesEverythingAndRollsSeverityUp() {
		emma.eSet(m.bookTitle, " ");
		tracker.track(library);

		assertEquals(Diagnostic.ERROR, tracker.getDiagnostic(emma).getSeverity());
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(emma));
		assertSame(Diagnostic.OK_INSTANCE, tracker.getDiagnostic(library), "library itself is fine");
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library), "but contains an error");
		assertEquals(Diagnostic.OK, tracker.getSeverity(dune));
		assertEquals(List.of(emma), tracker.getObjectsWithProblems());
	}

	@Test
	void fixingAProblemClearsItAllTheWayUp() {
		emma.eSet(m.bookTitle, " ");
		tracker.track(library);
		events.clear();

		emma.eSet(m.bookTitle, "Emma");

		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
		assertEquals(List.of("diagnostic Emma 4->0", "severity Emma 4->0", "severity library 4->0"), events);
	}

	@Test
	void worstSeverityWinsAmongChildren() {
		dune.eSet(m.bookPages, 2000); // warning
		emma.eSet(m.bookTitle, ""); // error
		tracker.track(library);
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));

		emma.eSet(m.bookTitle, "Emma");
		assertEquals(Diagnostic.WARNING, tracker.getSeverity(library), "the warning remains");
	}

	@Test
	void unchangedResultsRaiseNoEvents() {
		emma.eSet(m.bookTitle, "");
		tracker.track(library);
		events.clear();

		emma.eSet(m.bookTitle, " "); // still blank: same problem
		dune.eSet(m.bookPages, 10); // still fine
		assertEquals(List.of(), events);
	}

	@Test
	void addingAndRemovingSubtreesUpdatesState() {
		tracker.track(library);
		events.clear();

		EObject blank = m.newBook("");
		m.books(library).add(blank);
		assertTrue(tracker.isTracked(blank));
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));

		m.books(library).remove(blank);
		assertFalse(tracker.isTracked(blank));
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
		assertEquals(List.of(
				"diagnostic blank 0->4", "severity blank 0->4", "severity library 0->4",
				"diagnostic blank 4->0", "severity blank 4->0", "severity library 4->0"), events);
	}

	/** As a shared model's objects do when it moves to another branch. */
	@Test
	void untrackingForgetsWhatLeftWithoutSayingSo() {
		EObject blank = m.newBook("");
		m.books(library).add(blank);
		tracker.track(library);
		library.eSetDeliver(false);
		m.books(library).remove(blank);
		library.eSetDeliver(true);
		assertEquals(List.of(blank), tracker.getObjectsWithProblems());

		tracker.untrack(library);

		assertEquals(List.of(), tracker.getObjectsWithProblems());
		assertFalse(tracker.isTracked(blank));
	}

	@Test
	void siblingRulesOnTheContainerFollowChildChanges() {
		tracker.track(library);
		emma.eSet(m.bookTitle, "Dune");
		assertEquals(Diagnostic.ERROR, tracker.getDiagnostic(library).getSeverity(), "duplicate title");

		emma.eSet(m.bookTitle, "Emma");
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
	}

	@Test
	void deferredChangesValidateEachObjectOnce() {
		tracker.track(library);
		validations.set(0);
		events.clear();

		tracker.runDeferred(() -> {
			emma.eSet(m.bookTitle, "");
			emma.eSet(m.bookTitle, "  ");
			emma.eSet(m.bookPages, 5);
			assertEquals(Diagnostic.OK, tracker.getSeverity(library), "nothing validated yet");
		});

		assertEquals(2, validations.get(), "Emma and its container, once each");
		assertEquals(List.of("diagnostic blank 0->4", "severity blank 0->4", "severity library 0->4"), events);
	}

	@Test
	void undoAndRedoThroughEmfCommandsKeepStateCurrent() {
		AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(
				new ReflectiveItemProviderAdapterFactory(), new BasicCommandStack());
		Resource resource = new XMIResourceImpl(URI.createURI("mem:/library.xmi"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(library);
		emma.eSet(m.bookTitle, "");
		tracker.track(domain.getResourceSet());
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));

		domain.getCommandStack().execute(RemoveCommand.create(domain, library, m.libraryBooks, emma));
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
		assertFalse(tracker.isTracked(emma));

		domain.getCommandStack().undo();
		assertTrue(tracker.isTracked(emma));
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));

		domain.getCommandStack().execute(SetCommand.create(domain, emma, m.bookTitle, "Emma"));
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
		domain.getCommandStack().undo();
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));
		domain.getCommandStack().redo();
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
	}

	@Test
	void movingABookBetweenLibrariesUpdatesBoth() {
		EObject other = m.newLibrary("Other");
		Resource resource = new XMIResourceImpl(URI.createURI("mem:/two.xmi"));
		resource.getContents().add(library);
		resource.getContents().add(other);
		emma.eSet(m.bookTitle, "");
		tracker.track(resource);
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));

		m.books(other).add(emma); // moves it

		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(other));
		assertTrue(tracker.isTracked(emma));
	}

	@Test
	void resourceRootsAndResourceSetsAreFollowed() {
		ResourceSetImpl resourceSet = new ResourceSetImpl();
		tracker.track(resourceSet);
		Resource resource = new XMIResourceImpl(URI.createURI("mem:/later.xmi"));
		resourceSet.getResources().add(resource);
		resource.getContents().add(library);
		assertTrue(tracker.isTracked(dune));

		resource.getContents().remove(library);
		assertFalse(tracker.isTracked(dune));

		resource.getContents().add(library);
		resourceSet.getResources().remove(resource);
		assertFalse(tracker.isTracked(dune));
	}

	@Test
	void untrackForgetsStateAndStopsListening() {
		emma.eSet(m.bookTitle, "");
		tracker.track(library);
		events.clear();

		tracker.untrack(library);
		assertFalse(tracker.isTracked(emma));
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
		assertTrue(events.contains("diagnostic blank 4->0"));

		events.clear();
		dune.eSet(m.bookTitle, "");
		assertEquals(List.of(), events);
		assertTrue(library.eAdapters().isEmpty());
		assertTrue(dune.eAdapters().isEmpty());
	}

	@Test
	void revalidateAllPicksUpRuleChanges() {
		AtomicInteger limit = new AtomicInteger(1000);
		ValidatorRegistry registry = new ValidatorRegistry().register(ClassValidator.of(m.book,
				com.humanfactor.emf.vernacular.validation.Rule.of("limit", (book, r) -> {
					if (((Integer) book.eGet(m.bookPages)) > limit.get()) {
						r.warning("too long");
					}
				})));
		VernacularValidator validator = new VernacularValidator(registry);
		ValidationTracker local = new ValidationTracker(validator::validate);
		dune.eSet(m.bookPages, 500);
		local.track(library);
		assertEquals(Diagnostic.OK, local.getSeverity(library));

		limit.set(100);
		local.revalidateAll();
		assertEquals(Diagnostic.WARNING, local.getSeverity(library));
	}

	/** Every title needs its first book to have as many pages as the last: nothing one object's rule can see. */
	private List<RuleDiagnostic> lastIsLongest(EObject root) {
		validations.incrementAndGet();
		if (root.eClass() != m.library || m.books(root).size() < 2) {
			return List.of();
		}
		EObject first = m.books(root).get(0);
		EObject last = m.books(root).get(m.books(root).size() - 1);
		return (Integer) first.eGet(m.bookPages) <= (Integer) last.eGet(m.bookPages) ? List.of()
				: List.of(new RuleDiagnostic(Diagnostic.WARNING, "longest", "Longer than the last", first, m.bookPages));
	}

	@Test
	void aModelChecksProblemsAreOnTheObjectsTheyName() {
		tracker.setModelCheck(this::lastIsLongest);
		dune.eSet(m.bookPages, 412);
		tracker.track(library);
		assertEquals(List.of(dune), tracker.getObjectsWithProblems());
		assertEquals(Diagnostic.WARNING, tracker.getSeverity(library));

		dune.eSet(m.bookTitle, " ");
		assertEquals(2, tracker.getDiagnostic(dune).getChildren().size(), "with the rules' problems");
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(library));
		dune.eSet(m.bookTitle, "Dune");

		emma.eSet(m.bookPages, 474);
		assertEquals(List.of(), tracker.getObjectsWithProblems(), "a change to another object cleared it");
		assertEquals(Diagnostic.OK, tracker.getSeverity(library));
	}

	@Test
	void aModelIsCheckedOnceForACompoundChange() {
		tracker.track(library);
		tracker.setModelCheck(this::lastIsLongest);
		validations.set(0);
		tracker.beginChanges();
		for (int pages = 0; pages < 10; pages++) {
			dune.eSet(m.bookPages, pages);
		}
		assertEquals(0, validations.get());
		tracker.endChanges();
		assertEquals(3, validations.get(), "the book, its library and the model");
		assertEquals(List.of(dune), tracker.getObjectsWithProblems());
		assertThrows(IllegalStateException.class, tracker::endChanges);
	}

	@Test
	void validatingATreeChecksTheModelToo() {
		VernacularValidator validator = new VernacularValidator(
				new ValidatorRegistry().registerModelCheck(this::lastIsLongest));
		assertEquals(Diagnostic.OK, validator.validateTree(library).getSeverity());
		dune.eSet(m.bookPages, 412);
		assertEquals(List.of("longest"),
				RuleDiagnostic.collect(validator.validateTree(library)).stream().map(RuleDiagnostic::getRuleId).toList());
	}
}
