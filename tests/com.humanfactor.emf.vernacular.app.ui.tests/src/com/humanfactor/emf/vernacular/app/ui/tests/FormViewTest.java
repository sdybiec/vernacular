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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.swt.widgets.Text;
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
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.ModelSelectionView;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class FormViewTest {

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
		for (String id : List.of(FormView.ID, NAVIGATOR)) {
			IViewPart view = page.findView(id);
			if (view != null) {
				page.hideView(view);
			}
		}
		document.close();
		factory.dispose();
		itemProviders.dispose();
	}

	private FormView showView() throws Exception {
		return (FormView) page.showView(FormView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
	}

	@Test
	void showsTheSelectedObjectLaidOut() throws Exception {
		FormView view = showView();
		assertNull(view.getInput());
		assertEquals(ModelSelectionView.NOTHING_SELECTED, view.getContentDescription());

		select(dune);
		assertSame(dune, view.getInput());
		assertEquals("Dune", view.getContentDescription());
		assertNotNull(view.getFormControl());
		assertEquals(List.of("Book"), tabs(view), "one page of the features a user fills in");
		assertEquals("Dune", text(view, m.bookTitle).getText());

		select(herbert);
		assertSame(herbert, view.getInput());
		assertEquals("Frank Herbert", text(view, m.writerName).getText());
	}

	@Test
	void editsAreCommandsOnTheDocumentsStack() throws Exception {
		FormView view = showView();
		select(dune);
		Text title = text(view, m.bookTitle);
		title.setText("Dune Messiah");
		title.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		assertTrue(document.isDirty());
		assertEquals("Dune Messiah", view.getContentDescription(), "its label follows");

		document.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals("Dune", title.getText());
	}

	@Test
	void followsChangesAndClearsWhenItsObjectIsDeleted() throws Exception {
		FormView view = showView();
		select(dune);
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookPages, 412));
		settle();
		assertEquals("412", text(view, m.bookPages).getText());

		domain.getCommandStack().execute(RemoveCommand.create(domain, document.getRoot(), m.libraryBooks, dune));
		settle();
		assertNull(view.getInput());
		assertNull(view.getForm());
		assertEquals(ModelSelectionView.NOTHING_SELECTED, view.getContentDescription());
	}

	@Test
	void canBePinned() throws Exception {
		FormView view = showView();
		select(dune);
		view.setPinned(true);
		select(herbert);
		assertSame(dune, view.getInput(), "pinned");
		view.setPinned(false);
		page.activate(navigator);
		select(herbert);
		assertSame(herbert, view.getInput(), "following again");
	}

	@Test
	void clearsWhenTheDocumentCloses() throws Exception {
		FormView view = showView();
		select(dune);
		document.close();
		settle();
		assertNull(view.getInput());
		assertNull(view.getFormControl());
	}

	private void select(EObject object) {
		page.activate(navigator);
		navigator.selectReveal(new StructuredSelection(object));
		settle();
	}

	private static Text text(FormView view, Object feature) {
		Field field = view.getForm().getFields().stream().filter(f -> f.getFeature() == feature).findFirst()
				.orElseThrow();
		return (Text) view.getFormControl().getValueField(field).getControl();
	}

	private static List<String> tabs(FormView view) {
		List<String> titles = new ArrayList<>();
		for (TabItem item : view.getFormControl().getTabFolder().getItems()) {
			titles.add(item.getText());
		}
		return titles;
	}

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
