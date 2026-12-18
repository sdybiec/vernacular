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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.core.commands.operations.AbstractOperation;
import org.eclipse.core.commands.operations.DefaultOperationHistory;
import org.eclipse.core.commands.operations.IOperationHistory;
import org.eclipse.core.commands.operations.IUndoContext;
import org.eclipse.core.commands.operations.OperationHistoryFactory;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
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
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.transaction.DocumentCommandStack;
import com.humanfactor.emf.vernacular.transaction.DocumentWorkspaceCommandStack;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.engine.xmi.XmiDocumentEngine;
import com.humanfactor.emf.bindery.engine.xmi.XmiPartitioning;

/** Documents whose commands go into an Eclipse operation history. */
class WorkbenchUndoTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private IOperationHistory history;
	private final List<ModelDocument> documents = new ArrayList<>();

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		history = new DefaultOperationHistory();
	}

	@AfterEach
	void tearDown() {
		documents.forEach(ModelDocument::close);
		itemProviders.dispose();
	}

	private ModelDocument document(EClass rootClass) {
		ModelDocument document = new ModelDocument(rootClass, itemProviders, DeletionRules.clearAll());
		document.setDomains(new TransactionalDomains().setOperationHistory(history));
		documents.add(document);
		return document;
	}

	private URI file(String name) {
		return URI.createFileURI(folder.resolve(name).toString());
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.toString());
	}

	private static void set(ModelDocument document, EObject object, Object feature, Object value) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, object, feature, value));
	}

	@Test
	void workbenchUndoIsOffByDefault() {
		TransactionalDomains domains = new TransactionalDomains();
		assertFalse(domains.isWorkbenchUndo());
		ModelDocument document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		document.setDomains(domains);
		documents.add(document);
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		assertInstanceOf(DocumentCommandStack.class, document.getEditingDomain().getCommandStack());
		assertNull(TransactionalDomains.getUndoContext(document));
		assertTrue(domains.setWorkbenchUndo(true).isWorkbenchUndo());
		assertFalse(domains.setWorkbenchUndo(false).isWorkbenchUndo());
	}

	@Test
	void theWorkbenchHistoryIsTheDefault() {
		ModelDocument document = new ModelDocument(m.library, itemProviders, DeletionRules.clearAll());
		document.setDomains(new TransactionalDomains().setWorkbenchUndo(true));
		documents.add(document);
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		DocumentWorkspaceCommandStack stack = assertInstanceOf(DocumentWorkspaceCommandStack.class,
				document.getEditingDomain().getCommandStack());
		assertSame(OperationHistoryFactory.getOperationHistory(), stack.getOperationHistory());
	}

	@Test
	void commandsGoIntoTheHistoryUnderTheDocumentsContext() throws Exception {
		ModelDocument document = document(m.library);
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		IUndoContext context = TransactionalDomains.getUndoContext(document);
		EObject library = document.getRoot();
		set(document, library, m.libraryName, "Town");
		assertTrue(history.canUndo(context));
		CommandStack stack = document.getEditingDomain().getCommandStack();
		assertEquals(stack.getUndoCommand().getLabel(), history.getUndoOperation(context).getLabel(),
				"the operation keeps the command's label");
		assertEquals(List.of(context), List.of(history.getUndoOperation(context).getContexts()),
				"one context per document, none per resource");

		List<Object> heard = new ArrayList<>();
		stack.addCommandStackListener(heard::add);
		history.undo(context, new NullProgressMonitor(), null);
		assertEquals("City", library.eGet(m.libraryName), "the workbench's Undo undoes the change");
		assertEquals(1, heard.size(), "the stack's listeners hear an undo made through the history");
		assertFalse(document.isDirty(), "Bindery's save tracking follows the history");
		assertTrue(stack.canRedo());
		stack.redo();
		assertEquals("Town", library.eGet(m.libraryName));
		assertEquals(2, heard.size(), "an undo or redo through the stack is heard once");
		assertTrue(document.isDirty());
		ok(document.save());
		assertFalse(document.isDirty());
		history.undo(context, new NullProgressMonitor(), null);
		assertTrue(document.isDirty(), "undoing past the save needs a save");
		history.redo(context, new NullProgressMonitor(), null);
		assertFalse(document.isDirty());
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Town"));
	}

	@Test
	void eachDocumentHasItsOwnContextAndKeepsItsWholeHistory() {
		ModelDocument city = document(m.library);
		ok(city.createNew(file("city.library"), m.newLibrary("City")));
		ModelDocument town = document(m.library);
		ok(town.createNew(file("town.library"), m.newLibrary("Town")));
		for (int i = 1; i <= 30; i++) {
			set(city, city.getRoot(), m.libraryName, "City " + i);
		}
		set(town, town.getRoot(), m.libraryName, "Village");
		CommandStack cityStack = city.getEditingDomain().getCommandStack();
		cityStack.undo();
		assertEquals("City 29", city.getRoot().eGet(m.libraryName));
		assertEquals("Village", town.getRoot().eGet(m.libraryName), "Undo in one document leaves the other");
		while (cityStack.canUndo()) {
			cityStack.undo();
		}
		assertEquals("City", city.getRoot().eGet(m.libraryName), "no limit on the history, as without it");
		town.getEditingDomain().getCommandStack().undo();
		assertEquals("Town", town.getRoot().eGet(m.libraryName));
	}

	@Test
	void reactionsUndoWithTheChangeThroughTheHistory() {
		TeamModel t = TeamModel.INSTANCE;
		ModelDocument document = document(t.team);
		document.setBehavior(Behavior.create().react(t.personFirst,
				(domain, person, change) -> SetCommand.create(domain, person, t.personLast, "Changed")));
		EObject team = t.newTeam("Crew");
		EObject ann = t.newPerson("Ann", "Lee", 30);
		t.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		set(document, ann, t.personFirst, "Amy");
		assertEquals("Changed", ann.eGet(t.personLast));
		CommandStack stack = document.getEditingDomain().getCommandStack();
		assertTrue(stack.getUndoCommand().getLabel().contains("First"),
				"Undo names the user's change: " + stack.getUndoCommand().getLabel());
		stack.undo();
		assertEquals(List.of("Ann", "Lee"), List.of(ann.eGet(t.personFirst), ann.eGet(t.personLast)),
				"one Undo reverts both");
		stack.redo();
		assertEquals(List.of("Amy", "Changed"), List.of(ann.eGet(t.personFirst), ann.eGet(t.personLast)));
	}

	@Test
	void partitionedModelsWorkWithWorkbenchUndo() throws Exception {
		EDocumentEngines engines = new EDocumentEngines();
		XmiPartitioning partitioning = new XmiPartitioning();
		partitioning.register(m.ePackage.getNsURI(), m.libraryBooks);
		engines.register(new XmiDocumentEngine(() -> engines, () -> partitioning), "file");
		ModelDocument document = document(m.library);
		document.setEngines(engines);
		EObject city = m.newLibrary("City");
		m.books(city).add(m.newBook("Dune"));
		ok(document.createNew(file("city.library"), city));
		EObject library = document.getRoot();
		EditingDomain domain = document.getEditingDomain();
		IUndoContext context = TransactionalDomains.getUndoContext(document);
		domain.getCommandStack().execute(AddCommand.create(domain, library, m.libraryBooks, m.newBook("Emma")));
		set(document, m.books(library).get(0), m.bookTitle, "Dune Messiah");
		history.undo(context, new NullProgressMonitor(), null);
		history.redo(context, new NullProgressMonitor(), null);
		ok(document.save());
		try (Stream<Path> partitions = Files.list(folder.resolve("city.library.partitions").resolve("partitions"))) {
			assertEquals(3, partitions.count(), "the root partition and one per book");
		}
		document.close();
		ModelDocument reopened = document(m.library);
		reopened.setEngines(engines);
		ok(reopened.open(file("city.library")));
		assertEquals(List.of("Dune Messiah", "Emma"),
				m.books(reopened.getRoot()).stream().map(book -> book.eGet(m.bookTitle)).toList());
	}
	@Test
	void anotherKindOfOperationInTheDocumentsContextIsUndoneLikeAChange() throws Exception {
		ModelDocument document = document(m.library);
		ok(document.createNew(file("city.library"), m.newLibrary("City")));
		IUndoContext context = TransactionalDomains.getUndoContext(document);
		CommandStack stack = document.getEditingDomain().getCommandStack();
		List<Object> heard = new ArrayList<>();
		stack.addCommandStackListener(heard::add);
		List<String> done = new ArrayList<>();
		AbstractOperation layout = new AbstractOperation("Move Shape") {
			@Override
			public IStatus execute(IProgressMonitor monitor, IAdaptable info) {
				done.add("execute");
				return Status.OK_STATUS;
			}

			@Override
			public IStatus undo(IProgressMonitor monitor, IAdaptable info) {
				done.add("undo");
				return Status.OK_STATUS;
			}

			@Override
			public IStatus redo(IProgressMonitor monitor, IAdaptable info) {
				done.add("redo");
				return Status.OK_STATUS;
			}
		};
		layout.addContext(context);
		history.execute(layout, new NullProgressMonitor(), null);
		assertEquals(1, heard.size(), "the stack's listeners hear of it, so Undo updates");
		assertTrue(stack.canUndo());
		stack.undo();
		assertEquals(List.of("execute", "undo"), done, "Undo takes back the top operation, whatever its kind");
	}

}
