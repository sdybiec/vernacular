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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.CutToClipboardCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.PasteFromClipboardCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class CommandLabelsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ComposedAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private VernacularEditingDomain domain;
	private EObject library;
	private EObject herbert;
	private EObject austen;
	private EObject dune;
	private EObject emma;

	@BeforeEach
	void setUp() {
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty().label(m.library, "{name}")
				.label(m.writer, "{name}").label(m.book, "{title}"));
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), DeletionRules.clearAll());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/city.xmi"));
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		austen = m.newWriter("Jane Austen");
		dune = m.newBook("Dune");
		emma = m.newNovel("Emma");
		m.writers(library).addAll(List.of(herbert, austen));
		m.books(library).addAll(List.of(dune, emma));
		resource.getContents().add(library);
	}

	@AfterEach
	void tearDown() {
		factory.dispose();
		itemProviders.dispose();
	}

	private String undoLabel(Command command) {
		assertTrue(command.canExecute(), command.toString());
		domain.getCommandStack().execute(command);
		String label = domain.getCommandStack().getUndoCommand().getLabel();
		domain.getCommandStack().undo();
		return label;
	}

	@Test
	void emfsCommandsAreNamedFromDisplayNamesAndLabels() {
		assertEquals("Change Pages of Dune", undoLabel(SetCommand.create(domain, dune, m.bookPages, 7)));
		assertEquals("Change Author of Dune", undoLabel(SetCommand.create(domain, dune, m.bookAuthor, herbert)));
		assertEquals("Add Book to City",
				undoLabel(AddCommand.create(domain, library, m.libraryBooks, m.newBook(""))));
		assertEquals("Add 2 Books to City", undoLabel(AddCommand.create(domain, library, m.libraryBooks,
				List.of(m.newBook("Kim"), m.newNovel("Persuasion")))));
		assertEquals("Remove Dune from City", undoLabel(RemoveCommand.create(domain, library, m.libraryBooks, dune)));
		Command removeBoth = RemoveCommand.create(domain, List.of(herbert, austen));
		assertEquals("Remove 2 Writers", undoLabel(removeBoth), "through the writers' group node");
		assertEquals("Move Emma", undoLabel(MoveCommand.create(domain, library, m.libraryBooks, emma, 0)));
		assertEquals("Delete Frank Herbert", undoLabel(DeleteCommand.create(domain, herbert)));
		assertEquals("Delete 2 Books", undoLabel(DeleteCommand.create(domain, List.of(dune, emma))),
				"a novel is a book");
		assertEquals("Delete 3 Objects", undoLabel(DeleteCommand.create(domain, List.of(dune, emma, herbert))));

		dune.eSet(m.bookTitle, "");
		assertEquals("Change Pages of Book", undoLabel(SetCommand.create(domain, dune, m.bookPages, 7)),
				"an object without a label is named by its class");
	}

	@Test
	void cutAndPasteStillWork() {
		Command cut = CutToClipboardCommand.create(domain, library, m.libraryBooks, List.of(dune));
		assertTrue(cut.canExecute());
		domain.getCommandStack().execute(cut);
		assertEquals(List.of(emma), m.books(library));
		assertEquals(List.of(dune), List.copyOf(domain.getClipboard()));
		Command paste = PasteFromClipboardCommand.create(domain, library, m.libraryBooks);
		assertTrue(paste.canExecute());
		domain.getCommandStack().execute(paste);
		assertEquals(2, m.books(library).size());
		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		assertEquals(List.of(dune, emma), m.books(library));
	}

	@Test
	void objectActionsNameTheirCommandsWithATemplate() {
		ObjectAction checkOut = ObjectAction.on(m.book, "check-out", "Check Out")
				.command((d, book) -> SetCommand.create(d, book, m.bookIsbn, "out"))
				.withUndoLabel("Check Out {title}");
		assertEquals("Check Out Dune", undoLabel(checkOut.createCommand(domain, List.of(dune))));
		assertEquals("Check Out 2 Books", undoLabel(checkOut.createCommand(domain, List.of(dune, emma))));
		ObjectAction plain = ObjectAction.on(m.book, "weigh", "Weigh")
				.command((d, book) -> SetCommand.create(d, book, m.bookPages, 1));
		assertEquals("Weigh", undoLabel(plain.createCommand(domain, List.of(dune))));
		assertThrows(IllegalArgumentException.class, () -> plain.withUndoLabel("Weigh {weight}"));
	}
}
