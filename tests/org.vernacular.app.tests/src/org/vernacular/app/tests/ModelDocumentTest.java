/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.vernacular.app.DocumentListener;
import org.vernacular.app.ModelDocument;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.validation.tests.LibraryModel;

class ModelDocumentTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private final List<String> events = new ArrayList<>();
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		document.addListener(new DocumentListener() {
			@Override
			public void opened(ModelDocument d) {
				events.add("opened");
			}

			@Override
			public void saved(ModelDocument d) {
				events.add("saved");
			}

			@Override
			public void closing(ModelDocument d) {
				events.add("closing");
			}

			@Override
			public void closed(ModelDocument d) {
				events.add("closed");
			}

			@Override
			public void dirtyChanged(ModelDocument d, boolean dirty) {
				events.add(dirty ? "dirty" : "clean");
			}
		});
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	private URI file(String name) {
		return URI.createFileURI(folder.resolve(name).toString());
	}

	private void rename(EObject library, String name) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, library, m.libraryName, name));
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.toString());
	}

	@Test
	void newModelsAreDirtyUntilSaved() {
		assertFalse(document.isOpen());
		assertNull(document.getRoot());
		ok(document.createNew(file("city.library")));
		assertTrue(document.isOpen());
		assertSame(m.library, document.getRoot().eClass());
		assertTrue(document.isDirty());
		ok(document.save());
		assertFalse(document.isDirty());
		assertTrue(Files.exists(folder.resolve("city.library")));
		assertEquals(List.of("opened", "dirty", "saved", "clean"), events);
	}

	@Test
	void savesAndOpensWithTheSameDomain() {
		EditingDomain domain = document.getEditingDomain();
		EObject city = m.newLibrary("City");
		m.books(city).add(m.newBook("Dune"));
		ok(document.createNew(file("city.library"), city));
		ok(document.save());

		document.close();
		assertFalse(document.isOpen());
		ok(document.open(file("city.library")));
		assertSame(domain, document.getEditingDomain(), "editors and views keep the domain");
		EObject loaded = document.getRoot();
		assertNotSame(city, loaded);
		assertEquals("City", loaded.eGet(m.libraryName));
		assertEquals("Dune", m.books(loaded).get(0).eGet(m.bookTitle));
		assertEquals(1, domain.getResourceSet().getResources().size());
		assertFalse(document.isDirty());
	}

	@Test
	void editsMakeTheModelDirtyAndUndoMakesItClean() {
		ok(document.createNew(file("city.library")));
		ok(document.save());
		events.clear();
		rename(document.getRoot(), "Town");
		assertTrue(document.isDirty());
		document.getEditingDomain().getCommandStack().undo();
		assertFalse(document.isDirty());
		assertEquals(List.of("dirty", "clean"), events);
	}

	@Test
	void aFailedOpenKeepsTheOpenModel() throws IOException {
		ok(document.createNew(file("city.library")));
		EObject root = document.getRoot();
		rename(root, "Kept");

		Diagnostic missing = document.open(file("missing.library"));
		assertEquals(Diagnostic.ERROR, missing.getSeverity());
		assertTrue(missing.getChildren().get(0).getMessage().startsWith("Cannot open"), missing.toString());

		Files.writeString(folder.resolve("broken.library"), "<not xml", StandardCharsets.UTF_8);
		assertEquals(Diagnostic.ERROR, document.open(file("broken.library")).getSeverity());

		assertSame(root, document.getRoot());
		assertEquals("Kept", root.eGet(m.libraryName));
		assertTrue(document.getEditingDomain().getCommandStack().canUndo(), "undo history kept too");
		assertEquals(1, document.getEditingDomain().getResourceSet().getResources().size());
	}

	@Test
	void refusesARootOfAnotherClass() throws IOException {
		ModelDocument books = new ModelDocument(m.book, itemProviders, DeletionRules.clearAll());
		ok(books.createNew(file("dune.library"), m.newBook("Dune")));
		ok(books.save());
		Diagnostic wrong = document.open(file("dune.library"));
		assertEquals(Diagnostic.ERROR, wrong.getSeverity());
		assertTrue(wrong.getChildren().get(0).getMessage().endsWith("holds a Book, not a Library."),
				wrong.toString());
		assertFalse(document.isOpen());
		assertEquals(Diagnostic.ERROR, document.createNew(file("x.library"), m.newBook("x")).getSeverity());
	}

	@Test
	void saveAsMovesTheModel() {
		ok(document.createNew(file("city.library")));
		ok(document.save());
		rename(document.getRoot(), "Town");
		ok(document.saveAs(file("town.library")));
		assertEquals(file("town.library"), document.getURI());
		assertFalse(document.isDirty());
		assertTrue(Files.exists(folder.resolve("town.library")));

		Diagnostic failed = document.saveAs(URI.createFileURI(folder.resolve("no/such/dir/x.library").toString()
				.replace("no", "\0no")));
		assertEquals(Diagnostic.ERROR, failed.getSeverity());
		assertEquals(file("town.library"), document.getURI(), "stays where it was");
	}

	@Test
	void closeDiscardsChangesAndHistory() {
		ok(document.createNew(file("city.library")));
		rename(document.getRoot(), "Town");
		events.clear();
		document.close();
		assertFalse(document.isOpen());
		assertFalse(document.isDirty());
		assertFalse(document.getEditingDomain().getCommandStack().canUndo());
		assertEquals(List.of("closing", "closed", "clean"), events);
		assertEquals(Diagnostic.ERROR, document.save().getSeverity());
	}
}
