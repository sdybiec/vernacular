/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.transaction.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.transaction.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ModelJobs;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.access.ModelAccess;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.transaction.TransactionalAccess;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.transaction.TransactionalVernacularDomain;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentCommandStack;
import com.humanfactor.emf.bindery.core.EDocumentCommandStack.Execution;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.engine.xmi.XmiDocumentEngine;
import com.humanfactor.emf.bindery.engine.xmi.XmiPartitioning;

/** Documents whose models live in transactional editing domains. */
class TransactionalDocumentTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private final List<ModelDocument> documents = new ArrayList<>();

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
	}

	@AfterEach
	void tearDown() {
		documents.forEach(ModelDocument::close);
		itemProviders.dispose();
	}

	private ModelDocument document(org.eclipse.emf.ecore.EClass rootClass, TransactionalDomains domains) {
		ModelDocument document = new ModelDocument(rootClass, itemProviders, DeletionRules.clearAll());
		document.setDomains(domains);
		documents.add(document);
		return document;
	}

	private URI file(String name) {
		return URI.createFileURI(folder.resolve(name).toString());
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.toString());
	}

	private static void set(ModelDocument document, EObject object, EStructuralFeature feature, Object value) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, object, feature, value));
	}

	@Test
	void eachModelIsInATransactionalVernacularDomain() {
		ModelDocument document = document(m.library, new TransactionalDomains());
		assertInstanceOf(TransactionalVernacularDomain.class, document.getEditingDomain(), "before a model opens");
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		TransactionalVernacularDomain domain = assertInstanceOf(TransactionalVernacularDomain.class,
				document.getEditingDomain());
		assertEquals(domain.getCommands(), VernacularCommands.of(domain), "Vernacular makes its commands");
		assertInstanceOf(TransactionalAccess.class, document.getModelAccess());
		assertTrue(document.getModelAccess().isThreadSafe());
		EObject library = document.getRoot();
		assertThrows(IllegalStateException.class, () -> library.eSet(m.libraryName, "Town"),
				"a change outside a transaction is refused");
	}

	@Test
	void aCommandThatThrowsIsReportedToTheExecutionListeners() {
		for (boolean workbenchUndo : new boolean[] { false, true }) {
			ModelDocument document = document(m.library, new TransactionalDomains().setWorkbenchUndo(workbenchUndo));
			ok(document.createNew(file("failing-" + workbenchUndo + ".library"), m.newLibrary("City")));
			EDocumentCommandStack stack = assertInstanceOf(EDocumentCommandStack.class,
					document.getEditingDomain().getCommandStack());
			List<String> heard = new ArrayList<>();
			IllegalStateException thrown = new IllegalStateException("broken");
			stack.addExecutionListener(new EDocumentCommandStack.ExecutionListener() {
				@Override
				public void started(EDocumentCommandStack s, Execution execution, Command command) {
					heard.add("started " + execution);
				}

				@Override
				public void failed(EDocumentCommandStack s, Execution execution, Command command,
						Exception failure) {
					heard.add("failed " + execution);
					assertTrue(failure == thrown || failure.getCause() == thrown, "the command's own failure");
				}

				@Override
				public void ended(EDocumentCommandStack s, Execution execution, Command command) {
					heard.add("ended " + execution);
				}
			});
			Command failing = new AbstractCommand("Break") {
				@Override
				protected boolean prepare() {
					return true;
				}

				@Override
				public void execute() {
					throw thrown;
				}

				@Override
				public void redo() {
					execute();
				}
			};
			try {
				stack.execute(failing);
			} catch (RuntimeException e) {
				// The workbench's operation history may pass it on; what matters is what the listeners heard.
			}
			assertEquals(List.of("started EXECUTE", "failed EXECUTE", "ended EXECUTE"), heard,
					"workbench undo " + workbenchUndo);
		}
	}

	@Test
	void editsUndoRedoAndSaveAsWithoutTransactions() throws Exception {
		ModelDocument document = document(m.library, new TransactionalDomains());
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		EObject library = document.getRoot();
		set(document, library, m.libraryName, "Town");
		assertEquals("Town", library.eGet(m.libraryName));
		assertTrue(document.isDirty());
		CommandStack stack = document.getEditingDomain().getCommandStack();
		stack.undo();
		assertEquals("City", library.eGet(m.libraryName));
		assertFalse(document.isDirty(), "Bindery's save tracking follows the stack");
		stack.redo();
		assertTrue(document.isDirty());
		ok(document.save());
		assertFalse(document.isDirty());
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Town"));
		document.close();

		ModelDocument reopened = document(m.library, new TransactionalDomains());
		ok(reopened.open(file("city.library")));
		assertEquals("Town", reopened.getRoot().eGet(m.libraryName));
	}

	@Test
	void modelAccessWorksFromAnyThread() throws Exception {
		ModelDocument document = document(m.library, new TransactionalDomains());
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		ModelAccess access = document.getModelAccess();
		EditingDomain domain = document.getEditingDomain();
		EObject library = document.getRoot();
		EObject book = m.newBook("Dune");
		boolean added = CompletableFuture
				.supplyAsync(() -> access.execute(AddCommand.create(domain, library, m.libraryBooks, book)))
				.get(30, TimeUnit.SECONDS);
		assertTrue(added);
		assertEquals(List.of(book), m.books(library));
		assertEquals("Dune", CompletableFuture.supplyAsync(() -> access.read(() -> book.eGet(m.bookTitle)))
				.get(30, TimeUnit.SECONDS));
		CompletableFuture.runAsync(() -> access.change(() -> book.eSet(m.bookPages, 412))).get(30,
				TimeUnit.SECONDS);
		assertEquals(412, book.eGet(m.bookPages));
		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty(), "a change without undo isn't on the stack");
	}

	@Test
	void jobsReadAndChangeTheModelInTheBackground() throws Exception {
		ModelDocument document = document(m.library, new TransactionalDomains());
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		EObject library = document.getRoot();
		EditingDomain domain = document.getEditingDomain();
		List<Object> heard = new CopyOnWriteArrayList<>();
		Job added = ModelJobs.execute(document, "Add",
				() -> AddCommand.create(domain, library, m.libraryBooks, m.newBook("Dune")), Runnable::run, heard::add);
		assertNotNull(added, "a thread-safe access runs it as a job");
		added.join();
		Job counted = ModelJobs.read(document, "Count", () -> m.books(library).size(), Runnable::run, heard::add);
		assertNotNull(counted);
		counted.join();
		assertEquals(List.of(true, 1), heard);
		domain.getCommandStack().undo();
		assertTrue(m.books(library).isEmpty(), "the job's change is undone like any other");
	}

	@Test
	void withoutTransactionsJobsRunOnTheCallingThread() {
		ModelDocument document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		documents.add(document);
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		assertFalse(document.getModelAccess().isThreadSafe());
		List<Object> heard = new ArrayList<>();
		assertNull(ModelJobs.read(document, "Name", () -> document.getRoot().eGet(m.libraryName), Runnable::run,
				heard::add));
		assertEquals(List.of("City"), heard);
	}

	@Test
	void validationOnCommitIsOffUnlessTurnedOn() {
		ModelDocument plain = document(m.library, new TransactionalDomains());
		assertEquals(Boolean.TRUE, ((TransactionalVernacularDomain) plain.getEditingDomain())
				.getDefaultTransactionOptions().get(Transaction.OPTION_NO_VALIDATION));
		ModelDocument validating = document(m.library, new TransactionalDomains().setValidateOnCommit(true));
		assertEquals(Boolean.FALSE, ((TransactionalVernacularDomain) validating.getEditingDomain())
				.getDefaultTransactionOptions().get(Transaction.OPTION_NO_VALIDATION));
	}

	@Test
	void reactionsJoinTheTransactionAndUndoWithTheChange() {
		TeamModel t = TeamModel.INSTANCE;
		ModelDocument document = document(t.team, new TransactionalDomains());
		document.setBehavior(Behavior.create().react(t.personFirst,
				(domain, person, change) -> SetCommand.create(domain, person, t.personLast, "Changed")));
		EObject team = t.newTeam("Crew");
		EObject ann = t.newPerson("Ann", "Lee", 30);
		t.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		List<Object> fullNames = new ArrayList<>();
		ann.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getFeature() == t.personFullName) {
					fullNames.add(notification.getNewValue());
				}
			}
		});
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, ann, t.personFirst, "Amy"));
		assertEquals("Changed", ann.eGet(t.personLast));
		assertEquals("Amy Changed", fullNames.get(fullNames.size() - 1));
		assertTrue(domain.getCommandStack().getUndoCommand().getLabel().contains("First"),
				"Undo names the user's change: " + domain.getCommandStack().getUndoCommand().getLabel());
		domain.getCommandStack().undo();
		assertEquals(List.of("Ann", "Lee"), List.of(ann.eGet(t.personFirst), ann.eGet(t.personLast)),
				"one Undo reverts both");
		assertEquals("Ann Lee", fullNames.get(fullNames.size() - 1));
		domain.getCommandStack().redo();
		assertEquals(List.of("Amy", "Changed"), List.of(ann.eGet(t.personFirst), ann.eGet(t.personLast)));
	}

	@Test
	void partitionedModelsWorkInTransactions() throws Exception {
		EDocumentEngines engines = new EDocumentEngines();
		XmiPartitioning partitioning = new XmiPartitioning();
		partitioning.register(m.ePackage.getNsURI(), m.libraryBooks);
		engines.register(new XmiDocumentEngine(() -> engines, () -> partitioning), "file");
		ModelDocument document = document(m.library, new TransactionalDomains());
		document.setEngines(engines);
		EObject city = m.newLibrary("City");
		m.books(city).add(m.newBook("Dune"));
		ok(document.createNew(file("city.library"), city));
		EObject library = document.getRoot();
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(AddCommand.create(domain, library, m.libraryBooks, m.newBook("Emma")));
		set(document, m.books(library).get(0), m.bookTitle, "Dune Messiah");
		domain.getCommandStack().undo();
		domain.getCommandStack().redo();
		ok(document.save());
		try (Stream<Path> partitions = Files.list(folder.resolve("city.library.partitions").resolve("partitions"))) {
			assertEquals(3, partitions.count(), "the root partition and one per book");
		}
		document.close();
		ModelDocument reopened = document(m.library, new TransactionalDomains());
		reopened.setEngines(engines);
		ok(reopened.open(file("city.library")));
		assertEquals(List.of("Dune Messiah", "Emma"),
				m.books(reopened.getRoot()).stream().map(book -> book.eGet(m.bookTitle)).toList());
	}
	@Test
	void aSystemPropertyNamesTheDomains() {
		assertNull(TransactionalDomains.fromProperty(null));
		assertNull(TransactionalDomains.fromProperty(" "));
		assertNull(TransactionalDomains.fromProperty("standard"));
		assertFalse(TransactionalDomains.fromProperty("transactional").isWorkbenchUndo());
		assertTrue(TransactionalDomains.fromProperty(" Workbench ").isWorkbenchUndo());
		assertThrows(IllegalArgumentException.class, () -> TransactionalDomains.fromProperty("cdo"));
	}

}
