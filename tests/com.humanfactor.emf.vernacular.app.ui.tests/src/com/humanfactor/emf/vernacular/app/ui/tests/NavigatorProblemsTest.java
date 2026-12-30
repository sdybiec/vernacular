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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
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
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

@ExtendWith(NamedControls.class)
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
		for (String id : List.of(ProblemsView.ID, "com.humanfactor.emf.vernacular.app.ui.tests.navigator")) {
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
		TestNavigator navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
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

	@Test
	void theNavigatorOffersAPropertySheetThatShowsProblems() throws Exception {
		TestNavigator navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
		EditingDomain domain = document.getEditingDomain();
		EObject untitled = m.newBook("");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, untitled));
		settle();

		IPropertySheetPage offered = navigator.getAdapter(IPropertySheetPage.class);
		DocumentPropertySheetPage properties = assertInstanceOf(DocumentPropertySheetPage.class, offered);
		Shell shell = new Shell(Display.getCurrent());
		try {
			properties.createControl(shell);
			properties.selectionChanged(navigator, new StructuredSelection(untitled));
			Tree tree = (Tree) properties.getControl();
			assertEquals(List.of("Title", "Isbn", "Pages", "Author"),
					Arrays.stream(tree.getItems()).map(item -> item.getText(0)).toList(), "model order");
			Image isbn = tree.getItem(1).getImage(1);
			assertNotSame(isbn, tree.getItem(0).getImage(1), "the title's problem is marked");

			domain.getCommandStack().execute(SetCommand.create(domain, untitled, m.bookTitle, "Dune"));
			settle();
			assertSame(isbn, tree.getItem(0).getImage(1), "refreshed when the problem went away");
		} finally {
			properties.dispose();
			shell.dispose();
		}
	}

	@Test
	void theNavigatorShowsStyledLabelsAndTooltipsThroughTheProblemOverlays() throws Exception {
		factory.getPresentation().label(m.book, "<bold>{title}</bold>").tooltip(m.book, "{title}, {pages} pages");
		TestNavigator navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
		EditingDomain domain = document.getEditingDomain();
		EObject dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 412);
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), m.libraryBooks, dune));
		settle();

		com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider labels = assertInstanceOf(
				com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider.class, navigator.getViewer().getLabelProvider());
		assertEquals("Dune", labels.getText(dune));
		assertEquals("Dune, 412 pages", labels.getToolTipText(dune));
		org.eclipse.jface.viewers.StyledString styled = labels.getStyledStringProvider().getStyledText(dune);
		assertEquals(1, styled.getStyleRanges().length, "the title is bold");
	}
}
