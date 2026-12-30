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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.ModelTreeTableEditor;
import com.humanfactor.emf.vernacular.app.ui.ObjectEditorInput;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ModelTreeTableEditorTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private EObject library;
	private EObject herbert;
	private EObject dune;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.library, "{name}").label(m.writer, "{name}").label(m.book, "{title}"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 412);
		dune.eSet(m.bookAuthor, herbert);
		m.writers(library).add(herbert);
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

	private static List<String> rows(ModelTreeTableEditor editor, int column) {
		List<String> texts = new ArrayList<>();
		collect(editor.getTreeTable().getViewer().getTree().getItems(), column, "", texts);
		return texts;
	}

	private static void collect(TreeItem[] items, int column, String indent, List<String> texts) {
		for (TreeItem item : items) {
			texts.add(indent + item.getText(column));
			collect(item.getItems(), column, indent + "  ", texts);
		}
	}

	@Test
	void showsTheDocumentExpandedAndReusesItsEditor() throws Exception {
		ModelTreeTableEditor editor = ModelTreeTableEditor.open(page, document);
		assertEquals("City", editor.getPartName());
		assertEquals(List.of("Writers", "  Frank Herbert", "Books", "  Dune"), rows(editor, 0),
				"two levels expanded");
		assertEquals(List.of("", "  ", "", "  412"), rows(editor, 4));
		assertSame(editor, ModelTreeTableEditor.open(page, document, library), "the same object opens once");
		assertSame(editor.getTreeTable().getViewer(), editor.getSite().getSelectionProvider());
		assertInstanceOf(DocumentPropertySheetPage.class, editor.getAdapter(IPropertySheetPage.class));
	}

	@Test
	void editsTheSharedDocument() throws Exception {
		ModelTreeTableEditor editor = ModelTreeTableEditor.open(page, document);
		EditingDomain domain = editor.getEditingDomain();
		assertSame(document.getEditingDomain(), domain);
		domain.getCommandStack().execute(SetCommand.create(domain, herbert, m.writerName, "F. Herbert"));
		assertTrue(editor.isDirty());
		assertEquals(List.of("", "  ", "", "  F. Herbert"), rows(editor, 5), "the author column follows");
	}

	@Test
	void closesWhenItsObjectIsRemoved() throws Exception {
		ModelTreeTableEditor.open(page, document, dune);
		assertEquals(1, page.getEditorReferences().length);
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(RemoveCommand.create(domain, library, m.libraryBooks, dune));
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// Let the editor close.
		}
		assertEquals(0, page.getEditorReferences().length);
	}

	@Test
	void theNavigatorCanOpenObjectsInTreeTables() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().tabs(m.library, "Everything: writers, books");
		TestNavigator navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
		navigator.setOpener(m.writer, ModelTreeTableEditor.opener(page, document));
		TreeViewer viewer = (TreeViewer) navigator.getViewer();
		viewer.expandAll();
		viewer.setSelection(new StructuredSelection(herbert));
		viewer.getTree().notifyListeners(SWT.DefaultSelection, new Event());
		assertEquals(1, page.getEditorReferences().length);
		assertEquals(new ObjectEditorInput(document, herbert), page.getEditorReferences()[0].getEditorInput());
		assertEquals("Frank Herbert", page.getEditorReferences()[0].getPartName());
	}

	@Test
	void keepsItsLayout() throws Exception {
		ModelTreeTableEditor editor = ModelTreeTableEditor.open(page, document);
		editor.getTreeTable().getViewer().getTree().getColumn(0).setWidth(123);
		page.closeEditor(editor, false);
		editor = ModelTreeTableEditor.open(page, document);
		assertEquals(123, editor.getTreeTable().getViewer().getTree().getColumn(0).getWidth());
	}
}
