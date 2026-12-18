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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class DocumentValidationTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
	}

	@AfterEach
	void tearDown() {
		document.close();
		if (document.getValidation() != null) {
			document.getValidation().dispose();
		}
		itemProviders.dispose();
	}

	private URI file(String name) {
		return URI.createFileURI(folder.resolve(name).toString());
	}

	private void enable() {
		document.enableValidation(new VernacularValidator(
				new ValidatorRegistry().register(ClassValidator.of(m.book, Rules.notBlank("book.title", m.bookTitle)))));
	}

	@Test
	void isOffUntilEnabled() {
		assertNull(document.getValidation());
		assertSame(document.getEditingDomain().getAdapterFactory(), document.getLabelAdapterFactory());
		enable();
		assertNotSame(document.getEditingDomain().getAdapterFactory(), document.getLabelAdapterFactory());
		assertThrows(IllegalStateException.class, this::enable);
	}

	@Test
	void followsEveryModelTheDocumentOpens() {
		enable();
		ValidationTracker tracker = document.getValidation().getTracker();
		document.createNew(file("a.library"));
		EditingDomain domain = document.getEditingDomain();
		EObject book = m.newBook(" ");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, book));
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(book));
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(document.getRoot()), "rolled up to the root");
		domain.getCommandStack().execute(SetCommand.create(domain, book, m.bookTitle, "Dune"));
		assertEquals(Diagnostic.OK, tracker.getSeverity(document.getRoot()));
		domain.getCommandStack().execute(SetCommand.create(domain, book, m.bookTitle, ""));
		document.save();

		document.close();
		assertEquals(0, tracker.getObjectsWithProblems().size(), "nothing left from the closed model");
		document.open(file("a.library"));
		EObject reopened = m.books(document.getRoot()).get(0);
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(reopened), "the reopened model is validated too");
	}
}
