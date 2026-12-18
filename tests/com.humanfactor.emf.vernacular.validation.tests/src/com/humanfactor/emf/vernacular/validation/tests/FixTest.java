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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rule;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.FixCommands;
import com.humanfactor.emf.vernacular.validation.fix.Fix;
import com.humanfactor.emf.vernacular.validation.fix.ModelChanges;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

class FixTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	private static final Rule<EObject> NEEDS_AUTHOR = Rule.of("author", (book, problems) -> {
		if (book.eGet(LibraryModel.INSTANCE.bookAuthor) == null) {
			problems.error("Choose who wrote this book.", LibraryModel.INSTANCE.bookAuthor,
					Fix.set("Set the author to Anonymous", book, LibraryModel.INSTANCE.bookAuthor,
							anonymous(book)));
		}
	});

	private static EObject anonymous(EObject book) {
		EObject library = book.eContainer();
		for (EObject writer : LibraryModel.INSTANCE.writers(library)) {
			if ("Anonymous".equals(writer.eGet(LibraryModel.INSTANCE.writerName))) {
				return writer;
			}
		}
		return null;
	}

	private VernacularValidator validator(EObject sample, Rule<EObject> rule) {
		VernacularValidator validator = new VernacularValidator(
				new ValidatorRegistry().register(ClassValidator.of(sample.eClass(), rule)));
		validator.setStructuralChecks(false);
		return validator;
	}

	@Test
	void rulesAttachFixesToTheirDiagnostics() {
		EObject library = m.newLibrary("City");
		m.writers(library).add(m.newWriter("Anonymous"));
		EObject book = m.newBook("Beowulf");
		m.books(library).add(book);

		List<RuleDiagnostic> problems = RuleDiagnostic.collect(validator(book, NEEDS_AUTHOR).validate(book));
		assertEquals(1, problems.size());
		List<Fix> fixes = problems.get(0).getFixes();
		assertEquals(List.of("Set the author to Anonymous"), fixes.stream().map(Fix::getLabel).toList());

		fixes.get(0).apply(ModelChanges.direct());
		assertSame(m.writers(library).get(0), book.eGet(m.bookAuthor));
		assertEquals(Diagnostic.OK, validator(book, NEEDS_AUTHOR).validate(book).getSeverity());
	}

	@Test
	void inRangeOffersTheCrossedBound() {
		Rule<EObject> rule = Rules.inRange("pages", m.bookPages, 1, 900, Diagnostic.WARNING, null);
		EObject book = m.newBook("Dune");
		book.eSet(m.bookPages, 1200);
		Fix fix = single(book, rule);
		assertEquals("Set Pages to 900", fix.getLabel());
		fix.apply(ModelChanges.direct());
		assertEquals(900, book.eGet(m.bookPages));

		book.eSet(m.bookPages, -5);
		fix = single(book, rule);
		assertEquals("Set Pages to 1", fix.getLabel());
		fix.apply(ModelChanges.direct());
		assertEquals(1, book.eGet(m.bookPages));
	}

	@Test
	void inRangeOffersNothingWhenTheBoundDoesNotFit() {
		Rule<EObject> rule = Rules.inRange("pages", m.bookPages, 0.5, 900, Diagnostic.WARNING, null);
		EObject book = m.newBook("Dune");
		book.eSet(m.bookPages, 0);
		List<RuleDiagnostic> problems = RuleDiagnostic.collect(validator(book, rule).validate(book));
		assertEquals(1, problems.size());
		assertTrue(problems.get(0).getFixes().isEmpty(), "0.5 is not an int");
	}

	@Test
	void directChangesCoverEachKindOfChange() {
		EObject library = m.newLibrary("City");
		EObject dune = m.newBook("Dune");
		EObject writer = m.newWriter("Frank Herbert");
		ModelChanges changes = ModelChanges.direct();

		changes.add(library, m.libraryBooks, dune);
		changes.add(library, m.libraryWriters, writer);
		changes.set(dune, m.bookAuthor, writer);
		assertSame(writer, dune.eGet(m.bookAuthor));
		changes.unset(dune, m.bookTitle);
		assertNull(dune.eGet(m.bookTitle));
		changes.delete(writer);
		assertTrue(m.writers(library).isEmpty());
		assertNull(dune.eGet(m.bookAuthor), "references to a deleted object are removed");
		changes.remove(library, m.libraryBooks, dune);
		assertTrue(m.books(library).isEmpty());
		assertThrows(IllegalArgumentException.class, () -> changes.add(dune, m.bookTitle, "x"));
	}

	@Test
	void problemListCarriesFixes() {
		EObject library = m.newLibrary("City");
		EObject book = m.newBook("Dune");
		book.eSet(m.bookPages, 1000);
		m.books(library).add(book);
		VernacularValidator validator = validator(book,
				Rules.inRange("pages", m.bookPages, 1, 900, Diagnostic.WARNING, null));
		ValidationTracker tracker = new ValidationTracker(validator::validate);
		tracker.track(library);
		ProblemList problems = new ProblemList(tracker);
		assertTrue(problems.getProblems().get(0).hasFixes());

		problems.getProblems().get(0).fixes().get(0).apply(ModelChanges.direct());
		assertEquals(0, problems.size(), "the tracker sees the fix");
	}

	@Test
	void fixesRunAsOneUndoableCommand() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/library.xmi"));
		EObject library = m.newLibrary("City");
		EObject dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 2000);
		m.books(library).add(dune);
		resource.getContents().add(library);

		Fix fix = Fix.of("Tidy Dune", changes -> {
			changes.set(dune, m.bookPages, 900);
			changes.set(dune, m.bookTitle, "Dune (1965)");
		});
		assertTrue(FixCommands.execute(domain, fix));
		assertEquals(900, dune.eGet(m.bookPages));
		assertEquals("Dune (1965)", dune.eGet(m.bookTitle));
		assertEquals("Tidy Dune", domain.getCommandStack().getUndoCommand().getLabel());

		domain.getCommandStack().undo();
		assertEquals(2000, dune.eGet(m.bookPages));
		assertEquals("Dune", dune.eGet(m.bookTitle));
		itemProviders.dispose();
	}

	@Test
	void fixesThatCannotRunAreRefused() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		ResourceSetImpl resourceSet = (ResourceSetImpl) domain.getResourceSet();
		Resource resource = new XMIResourceImpl(URI.createURI("memory:/locked.xmi"));
		resourceSet.getResources().add(resource);
		EObject book = m.newBook("Dune");
		resource.getContents().add(book);
		domain.setResourceToReadOnlyMap(new java.util.HashMap<>(Map.of(resource, Boolean.TRUE)));

		assertFalse(FixCommands.execute(domain, Fix.set("Rename", book, m.bookTitle, "Emma")));
		assertEquals("Dune", book.eGet(m.bookTitle));
		assertFalse(FixCommands.execute(domain, Fix.of("Nothing", changes -> {
		})));
		Command command = FixCommands.create(domain, Fix.of("Nothing", changes -> {
		}));
		assertFalse(command.canExecute());
		assertFalse(domain.getCommandStack().canUndo());
		itemProviders.dispose();
	}

	private Fix single(EObject book, Rule<EObject> rule) {
		List<RuleDiagnostic> problems = RuleDiagnostic.collect(validator(book, rule).validate(book));
		assertEquals(1, problems.size());
		List<Fix> fixes = new ArrayList<>(problems.get(0).getFixes());
		assertEquals(1, fixes.size());
		return fixes.get(0);
	}
}
