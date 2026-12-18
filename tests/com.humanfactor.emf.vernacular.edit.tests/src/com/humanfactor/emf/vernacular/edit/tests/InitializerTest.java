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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.command.UnexecutableCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.init.Creation;
import com.humanfactor.emf.vernacular.edit.init.CreationCommand;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.Initializer;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class InitializerTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private AdapterFactoryEditingDomain domain;
	private EObject library;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		library = m.newLibrary("City");
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	/** Checks that a book has enough pages, and that Dune has its author. */
	private final Initializer checking = new Initializer() {
		@Override
		public List<Problem> check(Creation creation) {
			EObject book = creation.object();
			List<Problem> problems = new ArrayList<>();
			if (book.eGet(m.bookPages) instanceof Integer pages && pages > 0 && pages < 10) {
				problems.add(new Problem(m.bookPages, "A book has at least 10 pages."));
			}
			if ("Dune".equals(book.eGet(m.bookTitle)) && book.eGet(m.bookAuthor) == null) {
				problems.add(new Problem(null, "Dune needs its author."));
			}
			return problems;
		}
	};

	/** Gives a book without an author a new writer, Anonymous. */
	private final Initializer anonymous = new Initializer() {
		@Override
		public Command relate(Creation creation) {
			EObject book = creation.object();
			if (book.eGet(m.bookAuthor) != null) {
				return null;
			}
			EObject writer = m.newWriter("Anonymous");
			CompoundCommand related = new CompoundCommand();
			related.append(AddCommand.create(creation.domain(), library, m.libraryWriters, writer));
			related.append(SetCommand.create(creation.domain(), book, m.bookAuthor, writer));
			return related;
		}
	};

	@Test
	void subclassesUseTheNearestInitializer() {
		Initializer own = new Initializer() {
		};
		Initialization initialization = Initialization.empty().initializer(m.book, checking);
		assertSame(checking, initialization.getInitializer(m.book));
		assertSame(checking, initialization.getInitializer(m.novel), "inherited");
		assertSame(own, initialization.initializer(m.novel, own).getInitializer(m.novel));
		assertNull(initialization.getInitializer(m.writer));
	}

	@Test
	void theFormIsCheckedAsAWhole() {
		EObject book = m.newBook(null);
		InitializationForm form = new InitializationForm(book, library,
				Initialization.parse("Book: title, pages | Author: author", m.book), null);
		form.setInitializer(checking, new Creation(book, library, domain));
		Field title = form.getPages().get(0).fields().get(0);
		Field pages = form.getPages().get(0).fields().get(1);
		title.setText("Dune");
		pages.setText("5");
		assertEquals("A book has at least 10 pages.", form.getProblem(form.getPages().get(0)),
				"beside its field, on its page");
		assertEquals("A book has at least 10 pages.", form.getCheckProblem(pages));
		assertNull(form.getCheckProblem(title));
		assertEquals("Dune needs its author.", form.getProblem(form.getPages().get(1)),
				"a problem with the form goes on the last page");
		pages.setText("412");
		assertNull(form.getProblem(form.getPages().get(0)));
		assertFalse(form.isComplete());
		form.getPages().get(1).fields().get(0).setValue(m.newWriter("Frank Herbert"));
		assertTrue(form.isComplete());
	}

	@Test
	void relatedObjectsAreCreatedInTheSameUndo() {
		EObject book = m.newBook("Beowulf");
		Command create = AddCommand.create(domain, library, m.libraryBooks, book);
		CreationCommand command = new CreationCommand(create, anonymous, new Creation(book, library, domain));
		assertEquals(create.getLabel(), command.getLabel());
		domain.getCommandStack().execute(command);
		assertEquals(List.of(book), m.books(library));
		assertEquals(1, m.writers(library).size());
		assertSame(m.writers(library).get(0), book.eGet(m.bookAuthor));
		assertEquals(List.of(book), List.copyOf(command.getAffectedObjects()), "the new object is selected");

		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty());
		assertTrue(m.writers(library).isEmpty(), "one undo reverses both");
		domain.getCommandStack().redo();
		assertEquals(List.of(book), m.books(library));
		assertEquals(1, m.writers(library).size());
	}

	@Test
	void relatedCommandsThatCannotRunAreLeftOut() {
		EObject book = m.newBook("Beowulf");
		Initializer refused = new Initializer() {
			@Override
			public Command relate(Creation creation) {
				return UnexecutableCommand.INSTANCE;
			}
		};
		domain.getCommandStack().execute(new CreationCommand(
				AddCommand.create(domain, library, m.libraryBooks, book), refused, new Creation(book, library, domain)));
		assertEquals(List.of(book), m.books(library));
		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty());
	}
}
