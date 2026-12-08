/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.vernacular.app.ModelDocument;
import org.vernacular.app.NavigatorTabs;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.PresentationAdapterFactory;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.validation.ClassValidator;
import org.vernacular.validation.Rules;
import org.vernacular.validation.ValidatorRegistry;
import org.vernacular.validation.VernacularValidator;
import org.vernacular.validation.tests.LibraryModel;
import org.vernacular.validation.tracking.ValidationTracker;
import org.vernacular.validation.ui.ProblemsView;

class NavigatorProblemsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty().label(m.book, "{title}"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		document.enableValidation(new VernacularValidator(
				new ValidatorRegistry().register(ClassValidator.of(m.book, Rules.notBlank("book.title", m.bookTitle)))));
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
		TestNavigator.document = document;
		TestNavigator.tabs = NavigatorTabs.empty();
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	@AfterEach
	void tearDown() {
		for (String id : List.of(ProblemsView.ID, "org.vernacular.app.ui.tests.navigator")) {
			if (page.findView(id) != null) {
				page.hideView(page.findView(id));
			}
		}
		document.getValidation().dispose();
		factory.dispose();
		itemProviders.dispose();
		document.close();
	}

	private static void settle() {
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// Keep going.
		}
	}

	@Test
	void theProblemsViewFollowsTheNavigatorAndOpensProblemsInIt() throws Exception {
		TestNavigator navigator = (TestNavigator) page.showView("org.vernacular.app.ui.tests.navigator");
		assertSame(document.getValidation().getTracker(), navigator.getAdapter(ValidationTracker.class));
		ProblemsView problems = (ProblemsView) page.showView(ProblemsView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
		settle();

		EditingDomain domain = document.getEditingDomain();
		EObject untitled = m.newBook("");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, untitled));
		settle();
		assertNotNull(problems.getTable().getInput(), "following the navigator, a view");
		assertEquals(1, problems.getTable().getShownProblems().size());

		navigator.showTab(navigator.getTabs().get(0));
		navigator.selectReveal(new StructuredSelection(untitled));
		assertEquals("Books", navigator.getShowingTab().title());
		assertEquals(List.of(untitled), ((IStructuredSelection) navigator.getViewer().getSelection()).toList());
	}
}
