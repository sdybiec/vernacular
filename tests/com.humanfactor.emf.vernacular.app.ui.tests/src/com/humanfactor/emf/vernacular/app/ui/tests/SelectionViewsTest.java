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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IViewPart;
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
import com.humanfactor.emf.vernacular.app.ui.ContentsView;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.ModelSelectionView;
import com.humanfactor.emf.vernacular.app.ui.ReferencesView;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** The Contents and References views following the navigator in a workbench. */
@ExtendWith(NamedControls.class)
class SelectionViewsTest {

	private static final String NAVIGATOR = "com.humanfactor.emf.vernacular.app.ui.tests.navigator";

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private TestNavigator navigator;
	private EObject herbert;
	private EObject dune;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() throws Exception {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title}").label(m.writer, "{name}"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		EditingDomain domain = document.getEditingDomain();
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		dune.eSet(m.bookAuthor, herbert);
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryWriters, herbert));
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, dune));
		TestNavigator.document = document;
		TestNavigator.tabs = NavigatorTabs.empty();
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		navigator = (TestNavigator) page.showView(NAVIGATOR);
	}

	@AfterEach
	void tearDown() {
		for (String id : List.of(ContentsView.ID, ReferencesView.ID, NAVIGATOR)) {
			IViewPart view = page.findView(id);
			if (view != null) {
				page.hideView(view);
			}
		}
		document.close();
		factory.dispose();
		itemProviders.dispose();
	}

	@Test
	void theReferencesViewFollowsTheNavigatorSelection() throws Exception {
		ReferencesView references = (ReferencesView) page.showView(ReferencesView.ID, null,
				IWorkbenchPage.VIEW_VISIBLE);
		assertSame(navigator, page.getActivePart());
		assertNull(references.getInput());
		assertEquals(ModelSelectionView.NOTHING_SELECTED, references.getContentDescription());

		select(herbert);
		assertSame(herbert, references.getInput());
		assertSame(document, references.getDocument());
		assertEquals("Frank Herbert", references.getContentDescription());
		assertEquals(List.of("Author (1)"), texts(references));
		references.getTreeViewer().expandAll();
		assertEquals(List.of("Dune"), texts(references.getTreeViewer().getTree().getItem(0)));

		select(dune);
		assertSame(dune, references.getInput());
		assertEquals(List.of(), texts(references), "nothing refers to the book");
	}

	@Test
	void recomputesAfterChangesAndClearsWhenItsObjectIsDeleted() throws Exception {
		ReferencesView references = (ReferencesView) page.showView(ReferencesView.ID, null,
				IWorkbenchPage.VIEW_VISIBLE);
		select(herbert);
		EditingDomain domain = document.getEditingDomain();
		EObject emma = m.newBook("Children of Dune");
		emma.eSet(m.bookAuthor, herbert);
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, emma));
		domain.getCommandStack().execute(SetCommand.create(domain, herbert, m.writerName, "F. Herbert"));
		settle();
		assertEquals(List.of("Author (2)"), texts(references), "a new referrer");
		assertEquals("F. Herbert", references.getContentDescription(), "its own label");

		domain.getCommandStack().execute(RemoveCommand.create(domain, document.getRoot(), m.libraryWriters, herbert));
		settle();
		assertNull(references.getInput());
		assertEquals(ModelSelectionView.NOTHING_SELECTED, references.getContentDescription());
	}

	@Test
	void canBePinnedAndOpensElementsInTheNavigator() throws Exception {
		ReferencesView references = (ReferencesView) page.showView(ReferencesView.ID, null,
				IWorkbenchPage.VIEW_VISIBLE);
		select(herbert);
		references.setPinned(true);
		select(dune);
		assertSame(herbert, references.getInput(), "pinned");

		references.getTreeViewer().expandAll();
		references.getTreeViewer().setSelection(new StructuredSelection(dune));
		navigator.selectReveal(new StructuredSelection(herbert));
		settle();
		references.getTreeViewer().getTree().notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals(List.of(dune), ((IStructuredSelection) navigator.getViewer().getSelection()).toList(),
				"opened in the navigator");

		references.setPinned(false);
		page.activate(navigator);
		select(dune);
		assertSame(dune, references.getInput(), "following again");
	}

	@Test
	void theContentsViewShowsTheSelectedObjectsChildren() throws Exception {
		ContentsView contents = (ContentsView) page.showView(ContentsView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
		contents.show(document, navigator, document.getRoot());
		assertEquals(List.of("Writers", "Books"), texts(contents), "the presentation's groups");
		contents.getTreeViewer().expandAll();
		assertEquals(List.of("Frank Herbert"), texts(contents.getTreeViewer().getTree().getItem(0)));
		assertEquals(List.of("Dune"), texts(contents.getTreeViewer().getTree().getItem(1)));

		assertInstanceOf(DocumentPropertySheetPage.class, contents.getAdapter(IPropertySheetPage.class),
				"the Properties view follows the view's own selection");
		assertSame(document, contents.getAdapter(ModelDocument.class));

		document.close();
		settle();
		assertNull(contents.getInput(), "cleared when the model closes");
	}

	private void select(EObject object) {
		page.activate(navigator);
		navigator.selectReveal(new StructuredSelection(object));
		settle();
	}

	private static List<String> texts(ModelSelectionView view) {
		List<String> texts = new ArrayList<>();
		for (TreeItem item : view.getTreeViewer().getTree().getItems()) {
			texts.add(item.getText());
		}
		return texts;
	}

	private static List<String> texts(TreeItem parent) {
		List<String> texts = new ArrayList<>();
		for (TreeItem item : parent.getItems()) {
			texts.add(item.getText());
		}
		return texts;
	}

	/** Runs pending events for a moment, long enough for delayed post-selection events. */
	private static void settle() {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 300;
		while (System.currentTimeMillis() < end) {
			if (!display.readAndDispatch()) {
				try {
					Thread.sleep(10);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					return;
				}
			}
		}
	}
}
