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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ModelNavigatorTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ComposedAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private TestNavigator navigator;
	private EObject library;
	private EObject herbert;
	private EObject dune;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() throws Exception {
		// As applications have them: the root can be selected, and its parent is the file.
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		m.writers(library).add(herbert);
		m.books(library).add(dune);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()), library);
		TestNavigator.document = document;
		TestNavigator.tabs = NavigatorTabs.empty();
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private TestNavigator show() throws Exception {
		navigator = (TestNavigator) page.showView("com.humanfactor.emf.vernacular.app.ui.tests.navigator");
		return navigator;
	}

	@AfterEach
	void tearDown() {
		if (navigator != null) {
			page.hideView(navigator);
		}
		factory.dispose();
		itemProviders.dispose();
		document.close();
	}

	private static List<Object> elements(TreeViewer viewer) {
		return List.of(((ITreeContentProvider) viewer.getContentProvider()).getElements(viewer.getInput()));
	}

	private Tab tab(String title) {
		return navigator.getTabs().stream().filter(t -> t.title().equals(title)).findFirst().orElseThrow();
	}

	@Test
	void oneTabPerBoundedContextShowingItsObjectsDirectly() throws Exception {
		show();
		assertEquals(List.of("Writers", "Books"), navigator.getTabs().stream().map(Tab::title).toList());
		assertEquals(List.of(herbert), elements(navigator.getViewer(tab("Writers"))));
		assertEquals(List.of(dune), elements(navigator.getViewer(tab("Books"))),
				"a single grouped reference: no group node");
		assertSame(library, ((ITreeContentProvider) navigator.getViewer(tab("Books")).getContentProvider())
				.getParent(dune), "the top level's parent is the root");
	}

	@Test
	void aTabWithSeveralReferencesShowsTheirGroups() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().tabs(m.library, "Everything: writers, books");
		show();
		List<Object> top = elements(navigator.getViewer(tab("Everything")));
		assertEquals(2, top.size());
		assertInstanceOf(FeatureGroup.class, top.get(0));
	}

	@Test
	void followsTheDocument() throws Exception {
		show();
		TreeViewer books = navigator.getViewer(tab("Books"));
		document.close();
		assertTrue(elements(books).isEmpty());
		document.createNew(URI.createFileURI(folder.resolve("other.library").toString()));
		assertSame(document.getRoot(), books.getInput());
		assertSame(document.getEditingDomain(), navigator.getEditingDomain());
		assertSame(document.getEditingDomain(), navigator.getMenu(tab("Books")).getEditingDomain(),
				"each model has its own domain, and the menus run commands in the open one's");
	}

	@Test
	void theSiteSelectionIsTheShowingTabs() throws Exception {
		show();
		Tab books = tab("Books");
		navigator.showTab(books);
		navigator.getViewer(books).setSelection(new StructuredSelection(dune), true);
		IStructuredSelection selection = (IStructuredSelection) navigator.getSite().getSelectionProvider()
				.getSelection();
		assertEquals(List.of(dune), selection.toList());
		navigator.showTab(tab("Writers"));
		assertTrue(navigator.getSite().getSelectionProvider().getSelection().isEmpty());
	}

	@Test
	void newChildOnAnEmptyTabAddsToItsList() throws Exception {
		show();
		Tab books = tab("Books");
		navigator.getViewer(books).setSelection(StructuredSelection.EMPTY);
		MenuManager menu = new MenuManager();
		navigator.getMenu(books).menuAboutToShow(menu);
		List<IAction> children = new ArrayList<>();
		for (IContributionItem item : menu.getItems()) {
			if (item instanceof MenuManager submenu && submenu.getMenuText().equals("&New Child")) {
				for (IContributionItem child : submenu.getItems()) {
					children.add(((ActionContributionItem) child).getAction());
				}
			}
		}
		assertEquals(2, children.size(), "Book and Novel, not writers");
		children.get(0).run();
		assertEquals(2, m.books(library).size());
		assertEquals(2, elements(navigator.getViewer(books)).size());
	}

	@Test
	void openersHandleDoubleClicks() throws Exception {
		show();
		List<EObject> opened = new ArrayList<>();
		navigator.setOpener(m.book, opened::add);
		TreeViewer books = navigator.getViewer(tab("Books"));
		books.setSelection(new StructuredSelection(dune));
		org.eclipse.swt.widgets.Tree tree = books.getTree();
		tree.notifyListeners(org.eclipse.swt.SWT.DefaultSelection, new org.eclipse.swt.widgets.Event());
		assertEquals(List.of(dune), opened);
	}

	@Test
	void showsAndSavesTheDocumentsDirtyState() throws Exception {
		show();
		List<Integer> properties = new ArrayList<>();
		navigator.addPropertyListener((source, property) -> properties.add(property));
		assertFalse(navigator.isDirty(), "Bindery stores a new model at once");
		assertTrue(Files.exists(folder.resolve("city.library")));
		EditingDomain domain = navigator.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "Dune Messiah"));
		assertTrue(navigator.isDirty());
		assertTrue(properties.contains(ISaveablePart.PROP_DIRTY));
		navigator.doSave(null);
		assertFalse(navigator.isDirty());
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Dune Messiah"));
		assertFalse(navigator.isSaveOnCloseNeeded(), "closing the view leaves the model open");
	}

	private List<IAction> newChildren(Tab tab) {
		MenuManager menu = new MenuManager();
		navigator.getMenu(tab).menuAboutToShow(menu);
		List<IAction> children = new ArrayList<>();
		for (IContributionItem item : menu.getItems()) {
			if (item instanceof MenuManager submenu && submenu.getMenuText().equals("&New Child")) {
				for (IContributionItem child : submenu.getItems()) {
					children.add(((ActionContributionItem) child).getAction());
				}
			}
		}
		return children;
	}

	/** The objects of the rows showing under a tree's first row. */
	private static List<Object> rowsBelowTheFirst(TreeViewer viewer) {
		List<Object> rows = new ArrayList<>();
		for (org.eclipse.swt.widgets.TreeItem item : viewer.getTree().getItem(0).getItems()) {
			rows.add(item.getData());
		}
		return rows;
	}

	@Test
	void everyTabCanShowTheRootAboveItsLists() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().showRoot(m.library, true);
		show();
		for (Tab tab : navigator.getTabs()) {
			TreeViewer viewer = navigator.getViewer(tab);
			assertEquals(List.of(library), elements(viewer), tab.title());
			assertTrue(viewer.getTree().getItem(0).getExpanded(), "open at first");
			assertNull(((ITreeContentProvider) viewer.getContentProvider()).getParent(library));
		}
		assertEquals(List.of(herbert), rowsBelowTheFirst(navigator.getViewer(tab("Writers"))), "only the tab's list");
		TreeViewer books = navigator.getViewer(tab("Books"));
		assertEquals(List.of(dune), rowsBelowTheFirst(books));
		assertSame(library, ((ITreeContentProvider) books.getContentProvider()).getParent(dune));
	}

	@Test
	void theShownRootOffersNewChildrenOfItsTab() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().showRoot(m.library, true);
		show();
		Tab books = tab("Books");
		TreeViewer viewer = navigator.getViewer(books);
		assertEquals(2, newChildren(books).size(), "with nothing selected");
		viewer.setSelection(new StructuredSelection(library));
		List<IAction> children = newChildren(books);
		assertEquals(2, children.size(), "Book and Novel, not writers");
		children.get(0).run();
		assertEquals(2, m.books(library).size());
		while (org.eclipse.swt.widgets.Display.getCurrent().readAndDispatch()) {
			// The tree refreshes in the next event.
		}
		assertEquals(m.books(library), rowsBelowTheFirst(viewer), "the new book shows");
	}

	@Test
	void aGroupsLabelFollowsItsOwnerWithItsStyles() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().tabs(m.library, "Everything: writers, books");
		show();
		TreeViewer viewer = navigator.getViewer(tab("Everything"));
		factory.getPresentation().group(m.libraryBooks, "Books <bold>({books#})</bold>");
		viewer.refresh();
		var row = viewer.getTree().getItem(1);
		assertEquals("Books (1)", row.getText());
		assertTrue(((org.eclipse.swt.custom.StyleRange[]) row.getData("org.eclipse.jfacestyled_label_key_0")).length > 0,
				"the count is bold");
		document.getEditingDomain().getCommandStack().execute(org.eclipse.emf.edit.command.AddCommand
				.create(document.getEditingDomain(), library, m.libraryBooks, m.newBook("Emma")));
		settle();
		assertEquals("Books (2)", viewer.getTree().getItem(1).getText());
	}

	@Test
	void aLeftOutGroupComesWithItsFirstObject() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().tabs(m.library, "Everything: writers, books").showRoot(m.library, true);
		show();
		TreeViewer viewer = navigator.getViewer(tab("Everything"));
		factory.getPresentation().hideEmptyGroups(m.library, true);
		document.getEditingDomain().getCommandStack().execute(org.eclipse.emf.edit.command.RemoveCommand
				.create(document.getEditingDomain(), library, m.libraryBooks, List.of(dune)));
		settle();
		assertEquals(1, rowsBelowTheFirst(viewer).size(), "only the writers");
		viewer.setSelection(new StructuredSelection(library));
		newChildren(tab("Everything")).stream().filter(each -> each.getText().contains("Novel")).findFirst().orElseThrow()
				.run();
		settle();
		assertEquals(2, rowsBelowTheFirst(viewer).size(), "the books are back");
		assertEquals(m.books(library), viewer.getStructuredSelection().toList(), "and the new one is selected");
	}

	private static List<String> rows(org.eclipse.swt.widgets.TreeItem item) {
		return java.util.Arrays.stream(item.getItems()).map(org.eclipse.swt.widgets.TreeItem::getText).toList();
	}

	@Test
	void aRetitledBookMovesAndStaysSelected() throws Exception {
		factory.getPresentation().group(m.libraryBooks, "Books").order(m.libraryBooks, "title").partition(m.libraryBooks,
				com.humanfactor.emf.vernacular.edit.PartitionClassifier.byFirstLetter(1));
		document.getEditingDomain().getCommandStack().execute(org.eclipse.emf.edit.command.AddCommand.create(
				document.getEditingDomain(), library, m.libraryBooks,
				List.of(m.newBook("Dawn"), m.newBook("Demian"), m.newBook("Emma"), m.newBook("Eden"))));
		show();
		Tab books = tab("Books");
		navigator.showTab(books);
		TreeViewer viewer = navigator.getViewer(books);
		viewer.expandAll();
		settle();
		org.eclipse.swt.widgets.Tree tree = viewer.getTree();
		assertEquals(List.of("Dawn", "Demian", "Dune"), rows(tree.getItem(0)));
		var demian = tree.getItem(0).getItem(1);
		viewer.setSelection(new StructuredSelection(dune), true);
		List<Object> selected = new ArrayList<>();
		viewer.addSelectionChangedListener(event -> selected.add(event.getStructuredSelection().toList()));
		retitle(dune, "Dame");
		assertEquals(List.of("Dame", "Dawn", "Demian"), rows(tree.getItem(0)));
		assertSame(demian, tree.getItem(0).getItem(2), "the others' rows stay");
		assertEquals(List.of(dune), viewer.getStructuredSelection().toList());

		// Back and forth, as the letters may be refreshed in any order.
		for (int i = 0; i < 3; i++) {
			retitle(dune, "Echo");
			assertEquals(List.of("Dawn", "Demian"), rows(tree.getItem(0)));
			assertEquals(List.of("Echo", "Eden", "Emma"), rows(tree.getItem(1)));
			assertEquals(List.of(dune), viewer.getStructuredSelection().toList(), "in its new place");
			retitle(dune, "Dame");
			assertEquals(List.of(dune), viewer.getStructuredSelection().toList(), "and back");
		}

		EObject dracula = m.newBook("Dracula");
		demian = tree.getItem(0).getItem(2);
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(org.eclipse.emf.edit.command.AddCommand.create(domain, library, m.libraryBooks, dracula));
		settle();
		assertEquals(List.of("Dame", "Dawn", "Demian", "Dracula"), rows(tree.getItem(0)));
		assertSame(demian, tree.getItem(0).getItem(2), "the others' rows stay");
		domain.getCommandStack().undo();
		settle();
		assertEquals(List.of("Dame", "Dawn", "Demian"), rows(tree.getItem(0)));

		retitle(dune, "Xanadu");
		assertEquals(List.of("Xanadu"), rows(tree.getItem(2)), "a new letter");
		assertEquals(List.of(dune), viewer.getStructuredSelection().toList());
		assertEquals(List.of(), selected.stream().filter(each -> !each.equals(List.of(dune))).toList(),
				"nothing that follows the selection sees it go");
	}

	private void retitle(EObject book, String title) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, book, m.bookTitle, title));
		settle();
	}

	private static void settle() {
		while (org.eclipse.swt.widgets.Display.getCurrent().readAndDispatch()) {
			// The tree refreshes in the next event.
		}
	}

	@Test
	void selectingTheShownRootStaysOnTheTab() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().showRoot(m.library, true);
		show();
		navigator.showTab(tab("Books"));
		navigator.selectReveal(new StructuredSelection(library));
		assertEquals(tab("Books"), navigator.getShowingTab());
		assertEquals(List.of(library), navigator.getViewer().getStructuredSelection().toList());
		navigator.selectReveal(new StructuredSelection(herbert));
		assertEquals(tab("Writers"), navigator.getShowingTab());
		assertEquals(List.of(herbert), navigator.getViewer().getStructuredSelection().toList());
	}

	@Test
	void theShownRootFollowsTheDocument() throws Exception {
		TestNavigator.tabs = NavigatorTabs.empty().tabs(m.library, "Everything: writers, books").showRoot(m.library, true);
		show();
		TreeViewer viewer = navigator.getViewer(tab("Everything"));
		assertEquals(2, rowsBelowTheFirst(viewer).size(), "the groups");
		document.close();
		assertTrue(elements(viewer).isEmpty());
		document.createNew(URI.createFileURI(folder.resolve("other.library").toString()));
		assertEquals(List.of(document.getRoot()), elements(viewer));
		assertTrue(viewer.getTree().getItem(0).getExpanded());
	}
}
