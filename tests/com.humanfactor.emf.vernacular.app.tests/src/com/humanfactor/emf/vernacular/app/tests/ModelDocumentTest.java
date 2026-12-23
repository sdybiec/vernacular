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

import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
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
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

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
		document.close();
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

	private static EDocumentError error(Diagnostic diagnostic) {
		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity(), diagnostic.toString());
		return ((EDocumentDiagnostic) diagnostic).getError();
	}

	private static EDocumentError cancelled(Diagnostic diagnostic) {
		assertEquals(Diagnostic.CANCEL, diagnostic.getSeverity(), diagnostic.toString());
		return ((EDocumentDiagnostic) diagnostic.getData().get(0)).getError();
	}

	@Test
	void newModelsAreStoredAtOnce() {
		assertFalse(document.isOpen());
		assertNull(document.getRoot());
		ok(document.createNew(file("city.library")));
		assertTrue(document.isOpen());
		assertSame(m.library, document.getRoot().eClass());
		assertTrue(Files.exists(folder.resolve("city.library")));
		assertFalse(document.isDirty());
		assertEquals("city", document.getDisplayName());
		assertEquals(List.of("opened"), events);
	}

	@Test
	void everyModelsDomainFollowsTheDocumentsInteraction() {
		com.humanfactor.emf.vernacular.edit.Interaction interaction = com.humanfactor.emf.vernacular.edit.Interaction.empty()
				.copy(m.book, com.humanfactor.emf.vernacular.edit.policy.CopyPolicy.clearing(m.bookIsbn));
		document.setInteraction(interaction);
		assertSame(interaction, document.getInteraction());
		assertSame(interaction,
				com.humanfactor.emf.vernacular.edit.VernacularCommands.of(document.getEditingDomain()).getInteraction());
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		assertSame(interaction,
				com.humanfactor.emf.vernacular.edit.VernacularCommands.of(document.getEditingDomain()).getInteraction(),
				"a model opened later too");
	}

	@Test
	void eachModelHasItsOwnDomain() {
		EditingDomain empty = document.getEditingDomain();
		EObject city = m.newLibrary("City");
		m.books(city).add(m.newBook("Dune"));
		ok(document.createNew(file("city.library"), city));
		EditingDomain created = document.getEditingDomain();
		assertNotSame(empty, created);
		assertSame(created, document.getEDocument().getEditingDomain(), "Bindery's document uses it");

		document.close();
		assertFalse(document.isOpen());
		assertTrue(document.getEditingDomain().getResourceSet().getResources().isEmpty());
		ok(document.open(file("city.library")));
		assertNotSame(created, document.getEditingDomain());
		EObject loaded = document.getRoot();
		assertNotSame(city, loaded);
		assertEquals("City", loaded.eGet(m.libraryName));
		assertEquals("Dune", m.books(loaded).get(0).eGet(m.bookTitle));
		assertEquals(1, document.getEditingDomain().getResourceSet().getResources().size());
		assertFalse(document.isDirty());
	}

	@Test
	void editsMakeTheModelDirtyAndUndoMakesItClean() {
		ok(document.createNew(file("city.library")));
		events.clear();
		rename(document.getRoot(), "Town");
		assertTrue(document.isDirty());
		document.getEditingDomain().getCommandStack().undo();
		assertFalse(document.isDirty());
		assertEquals(List.of("dirty", "clean"), events);
	}

	@Test
	void savesWhereTheModelIsStored() throws IOException {
		ok(document.createNew(file("city.library")));
		rename(document.getRoot(), "Town");
		events.clear();
		ok(document.save());
		assertFalse(document.isDirty());
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Town"));
		assertEquals(List.of("clean", "saved"), events);
	}

	@Test
	void aFailedOpenKeepsTheOpenModel() throws IOException {
		ok(document.createNew(file("city.library")));
		EObject root = document.getRoot();
		rename(root, "Kept");

		Diagnostic missing = document.open(file("missing.library"));
		assertSame(EDocumentError.NOT_FOUND, error(missing));
		assertEquals("missing was not found.", missing.getMessage());

		Files.writeString(folder.resolve("broken.library"), "<not xml", StandardCharsets.UTF_8);
		assertEquals(Diagnostic.ERROR, document.open(file("broken.library")).getSeverity());

		assertSame(root, document.getRoot());
		assertEquals("Kept", root.eGet(m.libraryName));
		assertTrue(document.getEditingDomain().getCommandStack().canUndo(), "undo history kept too");
		assertEquals(1, document.getEditingDomain().getResourceSet().getResources().size());
	}

	@Test
	void refusesARootOfAnotherClass() {
		ModelDocument books = new ModelDocument(m.book, itemProviders, DeletionRules.clearAll());
		ok(books.createNew(file("dune.library"), m.newBook("Dune")));
		books.close();
		Diagnostic wrong = document.open(file("dune.library"));
		assertEquals(Diagnostic.ERROR, wrong.getSeverity());
		assertEquals("dune holds a Book, not a Library.", wrong.getMessage());
		assertFalse(document.isOpen());
		assertEquals(Diagnostic.ERROR, document.createNew(file("x.library"), m.newBook("x")).getSeverity());
	}

	@Test
	void replacingAStoredModelIsAskedFirst() throws IOException {
		Files.writeString(folder.resolve("city.library"), "keep me", StandardCharsets.UTF_8);
		assertSame(EDocumentError.ALREADY_EXISTS, cancelled(document.createNew(file("city.library"))));
		assertEquals("keep me", Files.readString(folder.resolve("city.library")));
		assertFalse(document.isOpen());

		List<EDocumentError> asked = new ArrayList<>();
		document.setWarningHandler(warning -> {
			asked.add(warning.getError());
			return Decision.CONTINUE;
		});
		ok(document.createNew(file("city.library")));
		assertEquals(List.of(EDocumentError.ALREADY_EXISTS), asked);
		assertTrue(document.isOpen());
	}

	@Test
	void saveAsMovesTheModel() {
		ok(document.createNew(file("city.library")));
		rename(document.getRoot(), "Town");
		ok(document.saveAs(file("town.library")));
		assertEquals(file("town.library"), document.getURI());
		assertFalse(document.isDirty());
		assertTrue(Files.exists(folder.resolve("town.library")));

		Diagnostic failed = document.saveAs(URI.createURI("unknown://nowhere/x.library"));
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

	@Test
	void everyModelsDomainHasTheDocumentsValueEditors() {
		ValueEditors editors = ValueEditors.fromAnnotations();
		assertSame(document.getValueEditors(), ValueEditors.of(document.getEditingDomain()), "its own by default");
		document.setValueEditors(editors);
		assertSame(editors, ValueEditors.of(document.getEditingDomain()));
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		assertSame(editors, ValueEditors.of(document.getEditingDomain()), "a model opened later too");
		ModelDocument copy = document.newDocument();
		assertSame(editors, copy.getValueEditors());
		assertSame(editors, ValueEditors.of(copy.getEditingDomain()));
	}
}
