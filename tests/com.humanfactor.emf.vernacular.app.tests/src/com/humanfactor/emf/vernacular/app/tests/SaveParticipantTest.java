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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.SaveCheck;
import com.humanfactor.emf.vernacular.app.SaveParticipant;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class SaveParticipantTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		rename("Town");
	}

	@AfterEach
	void tearDown() {
		document.close();
		if (document.getValidation() != null) {
			document.getValidation().dispose();
		}
		itemProviders.dispose();
	}

	private void rename(String name) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, document.getRoot(), m.libraryName, name));
	}

	private String saved() throws IOException {
		return Files.readString(folder.resolve("city.library"));
	}

	@Test
	void aRefusalStopsTheSaveAndSaysWhy() throws IOException {
		document.addSaveParticipant(new SaveParticipant() {
			@Override
			public SaveCheck check(ModelDocument d) {
				return SaveCheck.refuse("The catalog is locked.");
			}
		});
		Diagnostic result = document.save();
		assertEquals(Diagnostic.ERROR, result.getSeverity());
		assertEquals("The model was not saved.", result.getMessage());
		assertEquals("The catalog is locked.", result.getChildren().get(0).getMessage());
		assertTrue(document.isDirty());
		assertFalse(saved().contains("Town"));
	}

	@Test
	void warningsSaveWhenConfirmedAndCancelWhenNot() throws IOException {
		document.addSaveParticipant(new SaveParticipant() {
			@Override
			public SaveCheck check(ModelDocument d) {
				return SaveCheck.warn("The library has no books.");
			}
		});
		List<List<String>> asked = new ArrayList<>();
		document.setSaveConfirmer(warnings -> {
			asked.add(warnings);
			return false;
		});
		Diagnostic declined = document.save();
		assertEquals(Diagnostic.CANCEL, declined.getSeverity());
		assertEquals(ModelDocument.SAVE_DECLINED, declined.getCode());
		assertEquals(List.of(List.of("The library has no books.")), asked);
		assertTrue(document.isDirty());

		document.setSaveConfirmer(warnings -> true);
		assertEquals(Diagnostic.WARNING, document.save().getSeverity());
		assertFalse(document.isDirty());
		assertTrue(saved().contains("Town"));
	}

	@Test
	void changesBeforeSavingAreOneCommandAndAreSaved() throws IOException {
		SaveParticipant stamp = new SaveParticipant() {
			@Override
			public Command beforeSave(ModelDocument d) {
				EditingDomain domain = d.getEditingDomain();
				return AddCommand.create(domain, d.getRoot(), m.libraryBooks, m.newBook("Stamped"));
			}
		};
		document.addSaveParticipant(stamp);
		document.addSaveParticipant(new SaveParticipant() {
			@Override
			public Command beforeSave(ModelDocument d) {
				EditingDomain domain = d.getEditingDomain();
				return SetCommand.create(domain, d.getRoot(), m.libraryName, "Saved Town");
			}
		});
		assertEquals(Diagnostic.OK, document.save().getSeverity());
		assertFalse(document.isDirty());
		String text = saved();
		assertTrue(text.contains("Stamped") && text.contains("Saved Town"), text);

		document.getEditingDomain().getCommandStack().undo();
		assertEquals("Town", document.getRoot().eGet(m.libraryName), "one undo reverses both changes");
		assertEquals(0, m.books(document.getRoot()).size());

		document.removeSaveParticipant(stamp);
		document.getEditingDomain().getCommandStack().redo();
		assertEquals(Diagnostic.OK, document.save().getSeverity());
		assertEquals(1, m.books(document.getRoot()).size(), "a removed participant changes nothing");
	}

	@Test
	void validationErrorsRefuseTheSaveOnlyWhenAsked() {
		document.enableValidation(new VernacularValidator(
				new ValidatorRegistry().register(ClassValidator.of(m.book, Rules.notBlank("book.title", m.bookTitle)))));
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, m.newBook(" ")));

		assertEquals(Diagnostic.OK, document.save().getSeverity(), "off by default");
		rename("Village");
		document.setRefuseSaveWithErrors(true);
		Diagnostic refused = document.save();
		assertEquals(Diagnostic.ERROR, refused.getSeverity());
		assertEquals("The model has a validation error; correct it before saving.",
				refused.getChildren().get(0).getMessage());
		assertTrue(document.isDirty());
	}
}
