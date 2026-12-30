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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.FindDialog;
import com.humanfactor.emf.vernacular.app.ui.FindView;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.find.FindMatch;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/** Edit > Find, the Find view, and opening a match in the navigator. */
@ExtendWith(NamedControls.class)
class FindViewTest {

	private static final String NAVIGATOR = "com.humanfactor.emf.vernacular.app.ui.tests.navigator";

	/** Answers Find with the request a test sets, and records what it offered. */
	private static final class Script implements Interaction {
		FindDialog.Request request;
		final List<String> offered = new ArrayList<>();

		@Override
		public URI chooseToOpen(Shell shell, List<String> extensions) {
			return null;
		}

		@Override
		public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
			return null;
		}

		@Override
		public Answer askToSave(Shell shell, String name) {
			return Answer.CANCEL;
		}

		@Override
		public void showError(Shell shell, String title, Diagnostic diagnostic) {
			throw new AssertionError(title + ": " + diagnostic.getMessage());
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			return Decision.CANCEL;
		}

		@Override
		public FindDialog.Request askFind(Shell shell, String selectionLabel) {
			offered.add(String.valueOf(selectionLabel));
			return request;
		}
	}

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private TestNavigator navigator;
	private DocumentActions actions;
	private Script script;
	private EObject herbert;
	private EObject dune;
	private EObject children;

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
		children = m.newBook("Children of Dune");
		children.eSet(m.bookAuthor, herbert);
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryWriters, herbert));
		domain.getCommandStack().execute(
				AddCommand.create(domain, document.getRoot(), m.libraryBooks, List.of(dune, children)));
		TestNavigator.document = document;
		TestNavigator.tabs = NavigatorTabs.empty();
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		navigator = (TestNavigator) page.showView(NAVIGATOR);
		script = new Script();
		actions = new DocumentActions(document, () -> page.getWorkbenchWindow().getShell(), List.of("library"), null)
				.setInteraction(script);
	}

	@AfterEach
	void tearDown() {
		for (String id : List.of(FindView.ID, NAVIGATOR)) {
			IViewPart view = page.findView(id);
			if (view != null) {
				page.hideView(view);
			}
		}
		actions.dispose();
		document.close();
		factory.dispose();
		itemProviders.dispose();
	}

	private static void settle() {
		while (Display.getCurrent().readAndDispatch()) {
			// Run pending UI work.
		}
	}

	/**
	 * Waits for the menu's search to show its result: with transactions it runs
	 * in a job, and the result reaches the view through the display.
	 */
	private void awaitResult() {
		long end = System.currentTimeMillis() + 30_000;
		while (true) {
			settle();
			if (page.findView(FindView.ID) instanceof FindView view && view.getResult() != null) {
				return;
			}
			assertTrue(System.currentTimeMillis() < end, "the search shows its result");
			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}

	private void select(EObject object) {
		page.activate(navigator);
		navigator.selectReveal(new StructuredSelection(object));
		settle();
	}

	private static List<String> rows(FindView view) {
		List<String> rows = new ArrayList<>();
		for (TableItem item : view.getViewer().getTable().getItems()) {
			rows.add(item.getText(0) + " | " + item.getText(1));
		}
		return rows;
	}

	@Test
	void findListsMatchesInTheFindView() {
		assertTrue(actions.getFindAction().isEnabled());
		select(dune);
		script.request = new FindDialog.Request(FindQuery.text("dune"), false);
		actions.getFindAction().run();
		awaitResult();

		assertEquals(List.of("Dune"), script.offered, "the selection is offered as the place to search");
		FindView view = (FindView) page.findView(FindView.ID);
		assertEquals(List.of("Dune | Label", "Children of Dune | Label"), rows(view));
		assertTrue(!view.getViewer().getTable().getItem(0).getText(2).isEmpty(), "the library they are in");
		assertEquals("2 matches for \"dune\"", view.getContentDescription());
	}

	@Test
	void findCanSearchOnlyTheSelectedObject() {
		select(herbert);
		script.request = new FindDialog.Request(FindQuery.text("dune"), true);
		actions.getFindAction().run();
		awaitResult();
		FindView view = (FindView) page.findView(FindView.ID);
		assertEquals(List.of("Frank Herbert"), script.offered);
		assertEquals(List.of(), view.getResult().matches(), "the writer contains no books");
		assertEquals("No matches for \"dune\"", view.getContentDescription());
	}

	@Test
	void openingAMatchRevealsItInTheNavigator() {
		actions.find(FindQuery.condition("author"), document.getRoot());
		settle();
		FindView view = (FindView) page.findView(FindView.ID);
		assertEquals(List.of(children), view.getResult().matches().stream().map(FindMatch::object).toList());
		assertEquals(1, view.getViewer().getTable().getItemCount());

		view.open(view.getResult().matches().get(0));
		settle();
		assertSame(navigator, page.getActivePart());
		assertEquals(List.of(children),
				((IStructuredSelection) navigator.getViewer().getSelection()).toList());
	}

	@Test
	void aConditionThatAppliesToNothingSaysSo() {
		actions.find(FindQuery.condition("shelved"), document.getRoot());
		settle();
		FindView view = (FindView) page.findView(FindView.ID);
		assertTrue(view.getContentDescription().startsWith("The condition \"shelved\" doesn't apply"),
				view.getContentDescription());
	}

	@Test
	void closingTheDocumentClearsTheResults() {
		actions.find(FindQuery.text("dune"), document.getRoot());
		settle();
		FindView view = (FindView) page.findView(FindView.ID);
		assertEquals(2, view.getViewer().getTable().getItemCount());
		document.close();
		settle();
		assertNull(view.getResult());
		assertEquals(0, view.getViewer().getTable().getItemCount());
		assertTrue(!actions.getFindAction().isEnabled());
	}
}
