/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Table;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.Saveable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.ui.DocumentSaveable;
import com.humanfactor.emf.vernacular.app.ui.ListEditorInput;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ModelTableEditorTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private EObject library;
	private EObject dune;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		m.books(library).add(dune);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()), library);
		TestNavigator.document = document;
		TestNavigator.tabs = NavigatorTabs.empty();
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	@AfterEach
	void tearDown() {
		page.closeAllEditors(false);
		if (page.findView("com.humanfactor.emf.vernacular.app.ui.tests.navigator") != null) {
			page.hideView(page.findView("com.humanfactor.emf.vernacular.app.ui.tests.navigator"));
		}
		factory.dispose();
		itemProviders.dispose();
		document.close();
	}

	private ModelTableEditor open() throws Exception {
		return ModelTableEditor.open(page, document, library, m.libraryBooks);
	}

	@Test
	void showsTheListAndReusesItsEditor() throws Exception {
		ModelTableEditor editor = open();
		assertEquals("Books", editor.getPartName());
		Table table = editor.getTable().getViewer().getTable();
		assertEquals(1, table.getItemCount());
		assertEquals("Dune", table.getItem(0).getText(0));
		assertSame(editor, open(), "the same list opens once");
		assertSame(editor.getTable().getViewer(), editor.getSite().getSelectionProvider());
		assertThrows(IllegalArgumentException.class, () -> new ListEditorInput(document, library, m.bookAuthor));
	}

	@Test
	void sharesTheDocumentWithTheNavigator() throws Exception {
		TestNavigator navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
		ModelTableEditor editor = open();
		assertEquals(navigator.getEditingDomain(), editor.getEditingDomain());
		Saveable[] saveables = editor.getSaveables();
		assertArrayEquals(saveables, navigator.getSaveables(), "one document to save");
		assertNotEquals(new DocumentSaveable(new ModelDocument(m.library, factory, DeletionRules.clearAll())),
				saveables[0]);
		assertEquals("city.library", saveables[0].getName());

		List<String> dirtyParts = new ArrayList<>();
		editor.addPropertyListener((source, property) -> {
			if (property == ISaveablePart.PROP_DIRTY) {
				dirtyParts.add("editor");
			}
		});
		EditingDomain domain = editor.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "Dune Messiah"));
		assertTrue(editor.isDirty());
		assertTrue(navigator.isDirty());
		assertTrue(dirtyParts.contains("editor"));
		saveables[0].doSave(null);
		assertFalse(editor.isDirty());
		assertFalse(navigator.isDirty());
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Dune Messiah"));
	}

	@Test
	void aFailedSaveIsReported() throws Exception {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "Dune Messiah"));
		Files.delete(folder.resolve("city.library"));
		Files.createDirectory(folder.resolve("city.library"));
		assertThrows(CoreException.class, () -> new DocumentSaveable(document).doSave(null));
	}

	@Test
	void closesWithTheDocument() throws Exception {
		open();
		document.close();
		assertEquals(0, page.getEditorReferences().length);
		assertFalse(new DocumentSaveable(document).isDirty());
	}

	@Test
	void closesWhenAnotherModelOpens() throws Exception {
		document.save();
		open();
		document.createNew(URI.createFileURI(folder.resolve("other.library").toString()));
		assertEquals(0, page.getEditorReferences().length);
	}

	@Test
	void closesWhenTheOwnerIsRemoved() throws Exception {
		open();
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(new RemoveCommand(domain, library.eResource().getContents(), library));
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// Let the editor close.
		}
		assertEquals(0, page.getEditorReferences().length);
	}

	@Test
	void theNavigatorCanOpenListsInTables() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().tabs(m.library, "Everything: writers, books");
		TestNavigator navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
		navigator.setListsOpenInTables(true);
		TreeViewer viewer = (TreeViewer) navigator.getViewer();
		Object books = ((ITreeContentProvider) viewer.getContentProvider()).getElements(library)[1];
		viewer.setSelection(new StructuredSelection(books));
		viewer.getTree().notifyListeners(SWT.DefaultSelection, new Event());
		assertEquals(1, page.getEditorReferences().length);
		assertEquals(new ListEditorInput(document, library, m.libraryBooks),
				page.getEditorReferences()[0].getEditorInput());
	}

	@Test
	void keepsItsLayout() throws Exception {
		ModelTableEditor editor = open();
		editor.getTable().getViewer().getTable().getColumn(0).setWidth(123);
		page.closeEditor(editor, false);
		editor = open();
		assertEquals(123, editor.getTable().getViewer().getTable().getColumn(0).getWidth());
	}
}
