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

import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.common.command.CompoundCommand;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;
import java.util.function.Function;
import org.eclipse.emf.ecore.EReference;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.app.VernacularFileCheck;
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
import com.humanfactor.emf.vernacular.validation.Rule;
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

	@Test
	void keysFollowTheDocumentsOptions() {
		document.getOptions().put(EDocumentKeyPolicies.OPTION_KEY_SETTINGS,
				(Function<EReference, EDocumentKeySettings>) reference -> reference == m.libraryBooks
						? new EDocumentKeySettings(List.of("title"), null, null, null, OnDuplicate.REJECT)
						: null);
		enable();
		document.createNew(file("a.library"));
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(
				AddCommand.create(domain, document.getRoot(), m.libraryBooks, List.of(m.newBook("Dune"), m.newBook("Dune"))));
		Diagnostic problems = document.getValidation().getTracker().getDiagnostic(document.getRoot());
		assertEquals(Diagnostic.ERROR, problems.getSeverity());
		assertEquals("Books: 'Dune' is used 2 times; it must be unique.", problems.getChildren().get(0).getMessage());
		assertEquals(OnDuplicate.REJECT,
				VernacularCommands.keyPoliciesOf(domain).getPolicy(m.libraryBooks).orElseThrow().onDuplicate(),
				"forms and wizards follow them too");
		assertSame(domain.getResourceSet(), VernacularCommands.documentOf(domain));
	}

	@Test
	void aCommandRechecksRulesThatReadWhatItChangedOnce() {
		AtomicInteger checks = new AtomicInteger();
		document.enableValidation(new VernacularValidator(new ValidatorRegistry().register(ClassValidator.of(m.book,
				Rule.<EObject>of("book.author", (book, problems) -> {
					checks.incrementAndGet();
					EObject author = (EObject) book.eGet(m.bookAuthor);
					if (author != null && " ".equals(author.eGet(m.writerName))) {
						problems.error("Name the author.", m.bookAuthor);
					}
				}).reading(m.book, "author.name")))));
		ValidationTracker tracker = document.getValidation().getTracker();
		document.createNew(file("a.library"));
		EditingDomain domain = document.getEditingDomain();
		EObject jane = m.newWriter("Jane");
		EObject emma = m.newBook("Emma");
		emma.eSet(m.bookAuthor, jane);
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryWriters, jane));
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, emma));
		checks.set(0);
		org.eclipse.emf.common.command.CompoundCommand twice = new org.eclipse.emf.common.command.CompoundCommand();
		twice.append(SetCommand.create(domain, jane, m.writerName, "J"));
		twice.append(SetCommand.create(domain, jane, m.writerName, " "));
		domain.getCommandStack().execute(twice);
		assertEquals(1, checks.get());
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(emma));
		domain.getCommandStack().undo();
		assertEquals(Diagnostic.OK, tracker.getSeverity(emma));
	}

	@Test
	void aCommandIsValidatedOnceAtItsEnd() {
		AtomicInteger checks = new AtomicInteger();
		document.enableValidation(new VernacularValidator(new ValidatorRegistry().registerModelCheck(root -> {
			checks.incrementAndGet();
			return List.of();
		})));
		document.createNew(file("a.library"));
		EditingDomain domain = document.getEditingDomain();
		checks.set(0);
		CompoundCommand command = new CompoundCommand();
		for (int i = 0; i < 5; i++) {
			command.append(AddCommand.create(domain, document.getRoot(), m.libraryBooks, m.newBook("Book " + i)));
		}
		domain.getCommandStack().execute(command);
		assertEquals(1, checks.get());
		domain.getCommandStack().undo();
		assertEquals(2, checks.get());
	}

	@Test
	void anOpenModelFilesMistakesAreOnItsSettings() {
		org.eclipse.emf.ecore.EPackage described = m.library.getEPackage();
		VernacularPackage p = VernacularPackage.eINSTANCE;
		EPackage[] target = { described };
		VernacularFileCheck check = new VernacularFileCheck(() -> target[0]);
		VernacularModel model = VernacularFactory.eINSTANCE.createVernacularModel();
		model.setPackageURI(com.humanfactor.emf.vernacular.edit.file.VernacularFiles.packageURI(described));
		ClassLanguage book = VernacularFactory.eINSTANCE.createClassLanguage();
		book.setName("Bok");
		model.getLanguage().add(book);
		List<RuleDiagnostic> problems = check.check(model);
		assertEquals(1, problems.size());
		assertSame(book, problems.get(0).getObject());
		assertSame(p.getClassEntry_Name(), problems.get(0).getFeature());
		assertEquals(Diagnostic.ERROR, problems.get(0).getSeverity());
		assertEquals(0, problems.get(0).getMessage().indexOf("There is no class 'Bok'"), problems.get(0).getMessage());

		book.setName("Book");
		assertEquals(List.of(), check.check(model));
		book.setName("Bok");
		target[0] = null;
		assertEquals(List.of(), check.check(model), "nothing to check against");
		assertEquals(List.of(), check.check(m.newLibrary("City")), "not a model file");
	}
}
