/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.app.ui.ModelTreeTableEditor;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/** Changes Librarian's model file while its views are open, and looks at the views. */
@ExtendWith(NamedControls.class)
class LiveSettingsTest {

	private static final URI FILE = URI.createPlatformPluginURI(
			"/com.humanfactor.emf.vernacular.examples.library/model/library.vernacular", true);

	private final ModelDocument document = Library.getDocument();
	private VernacularModel model;
	private LibraryNavigator navigator;
	private EObject library;
	private EObject dune;
	private EObject emma;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		model = (VernacularModel) VernacularFiles.newResourceSet().getResource(FILE, true).getContents().get(0);
		library = EcoreUtil.create(Library.LIBRARY);
		dune = book("Dune", 412);
		emma = book("Emma", 100);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()), library);
		navigator = (LibraryNavigator) page().findView(LibraryNavigator.ID);
		navigator.showTab(navigator.getTabs().get(1));
		settle();
	}

	@AfterEach
	void tearDown() {
		page().closeAllEditors(false);
		document.close();
		VernacularFiles.load(Library.PACKAGE, FILE);
		settle();
	}

	@SuppressWarnings("unchecked")
	private EObject book(String title, int pages) {
		EObject book = EcoreUtil.create(Library.BOOK);
		book.eSet(Library.BOOK.getEStructuralFeature("title"), title);
		book.eSet(Library.BOOK.getEStructuralFeature("pages"), pages);
		((List<EObject>) library.eGet(Library.LIBRARY_BOOKS)).add(book);
		return book;
	}

	private void set(EObject object, String feature, Object value) {
		var domain = document.getEditingDomain();
		domain.getCommandStack().execute(org.eclipse.emf.edit.command.SetCommand.create(domain, object,
				object.eClass().getEStructuralFeature(feature), value));
	}

	private static IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private static void settle() {
		while (Display.getCurrent().readAndDispatch()) {
			// Keep going.
		}
	}

	/** Shows the file as it is now, as a live preview does after each change. */
	private FileSettings apply() {
		FileSettings settings = VernacularFiles.registerValid(Library.PACKAGE, List.of(model));
		settle();
		return settings;
	}

	private void label(String template) {
		model.getLanguage().stream().filter(entry -> "Book".equals(entry.getName())).findFirst().orElseThrow()
				.setLabel(template);
	}

	private ClassNavigation navigation(String className) {
		return model.getNavigation().stream().filter(entry -> className.equals(entry.getName())).findFirst()
				.orElseThrow();
	}

	private List<String> tree() {
		TreeViewer viewer = navigator.getViewer();
		viewer.expandAll();
		List<String> texts = new ArrayList<>();
		collect(viewer.getTree().getItems(), texts);
		return texts;
	}

	/**
	 * Checks what the navigator shows, waiting for it. EMF holds a viewer's
	 * refresh for 200 ms when a change came from another thread, as from a CDO
	 * session an earlier test used, and what changes meanwhile waits with it.
	 */
	private static void assertShows(List<String> expected, Supplier<List<String>> shown) {
		long until = System.nanoTime() + 5_000_000_000L;
		while (!expected.equals(shown.get()) && System.nanoTime() < until) {
			settle();
			Thread.onSpinWait();
		}
		assertEquals(expected, shown.get());
	}

	private static void collect(TreeItem[] items, List<String> texts) {
		for (TreeItem item : items) {
			if (item.getItemCount() == 0) {
				texts.add(item.getText());
			} else {
				collect(item.getItems(), texts);
			}
		}
	}

	@Test
	void theNavigatorShowsLabelsOrderAndPartitionsAtOnce() {
		assertShows(List.of("Dune", "Emma"), this::tree);
		navigator.getViewer().setSelection(new StructuredSelection(dune), true);
		label("{title} ({pages})");
		apply();
		assertShows(List.of("Dune (412)", "Emma (100)"), this::tree);
		assertEquals(dune, ((IStructuredSelection) navigator.getViewer().getSelection()).getFirstElement());

		// The label follows what it now shows.
		set(dune, "pages", 500);
		settle();
		assertShows(List.of("Dune (500)", "Emma (100)"), this::tree);

		navigation("Library").getFeatures().get(0).setOrder("pages");
		navigation("Library").getFeatures().get(0).setPartitioning(null);
		apply();
		assertShows(List.of("Emma (100)", "Dune (500)"),
				() -> Arrays.stream(navigator.getViewer().getTree().getItems()).map(TreeItem::getText).toList());

		// A half-typed label costs only the label.
		label("{title} ({pag");
		assertEquals(1, apply().getProblems().size());
		assertEquals(2, navigator.getViewer().getTree().getItemCount(), "still in order, without partitions");
	}

	@Test
	void theNavigatorsTabsAndFiltersFollow() {
		TreeViewer before = navigator.getViewer();
		navigator.getViewer().setSelection(new StructuredSelection(dune), true);
		navigation("Library").getTabs().get(0).setTitle("Authors");
		navigation("Library").getTabs().move(0, 1);
		navigation("Book").getFilters().get(0).setName("Only Attributed");
		apply();
		assertNotSame(before, navigator.getViewer());
		assertEquals(List.of("Holdings", "Authors"), navigator.getTabs().stream().map(Tab::title).toList());
		assertEquals("Holdings", navigator.getShowingTab().title());
		assertSame(dune, ((IStructuredSelection) navigator.getSite().getSelectionProvider().getSelection())
				.getFirstElement());
		assertEquals(List.of("Only Attributed"), navigator.getFilterActions().stream().map(IAction::getText).toList());
		navigator.setFilterOn("Only Attributed", true);
		assertShows(List.of(), this::tree);
		navigator.setFilterOn("Only Attributed", false);

		TreeViewer kept = navigator.getViewer();
		label("{title}!");
		apply();
		assertSame(kept, navigator.getViewer(), "tabs that didn't change are kept");
		assertShows(List.of("Dune!", "Emma!"), this::tree);
	}

	@Test
	void theNavigatorsTabsFollowWithoutAModel() {
		document.close();
		navigation("Library").getTabs().get(0).setTitle("Authors");
		apply();
		assertEquals(List.of("Authors", "Holdings"), navigator.getTabs().stream().map(Tab::title).toList());
		assertEquals("Holdings", navigator.getShowingTab().title(), "the tab that was showing");
	}

	@Test
	void anOpenTableFollows() throws Exception {
		ModelTableEditor editor = ModelTableEditor.open(page(), document, library, Library.LIBRARY_BOOKS);
		var table = editor.getTable();
		table.getTableColumn(table.getColumns().get(2)).setWidth(77);
		table.sortBy(table.getColumns().get(2));
		FeatureColumn title = VernacularFactory.eINSTANCE.createFeatureColumn();
		title.setFeature("title");
		var columns = model.getTables().get(0).getColumns();
		columns.remove(1);
		columns.add(1, title);
		label("<{title}>");
		apply();
		assertEquals(List.of("Book", "Title", "Pages", "Category", "Author"),
				Arrays.stream(table.getViewer().getTable().getColumns()).map(TableColumn::getText).toList());
		assertEquals(77, table.getTableColumn(table.getColumns().get(2)).getWidth());
		assertEquals("Emma", table.getViewer().getTable().getItem(0).getText(1), "still sorted by pages");
		set(dune, "title", "Dune Messiah");
		settle();
		assertEquals("Dune Messiah", table.getViewer().getTable().getItem(1).getText(1));

		ModelTreeTableEditor treeEditor = ModelTreeTableEditor.open(page(), document);
		assertTrue(treeEditor.getTreeTable().getColumns().size() > 2);
		var treeColumns = VernacularFactory.eINSTANCE.createClassTables();
		treeColumns.setName("Library");
		treeColumns.getTreeColumns().add(VernacularFactory.eINSTANCE.createLabelColumn());
		FeatureColumn pages = VernacularFactory.eINSTANCE.createFeatureColumn();
		pages.setFeature("pages");
		treeColumns.getTreeColumns().add(pages);
		model.getTables().add(treeColumns);
		apply();
		assertEquals(2, treeEditor.getTreeTable().getViewer().getTree().getColumnCount());
	}

	@Test
	void theFormFollows() throws Exception {
		FormView form = (FormView) page().showView(FormView.ID);
		form.show(document, dune);
		settle();
		assertEquals(2, form.getFormControl().getTabFolder().getItemCount());
		form.getFormControl().getTabFolder().setSelection(1);
		var book = model.getForms().stream().filter(entry -> "Book".equals(entry.getName())).findFirst().orElseThrow();
		book.getWizard().get(0).setTitle("Title and ISBN");
		var extra = VernacularFactory.eINSTANCE.createWizardPage();
		extra.setTitle("Size");
		extra.getFeatures().add("pages");
		book.getWizard().add(extra);
		apply();
		assertEquals(List.of("Title and ISBN", "Details", "Size"), Arrays
				.stream(form.getFormControl().getTabFolder().getItems()).map(item -> item.getText()).toList());
		assertEquals(1, form.getFormControl().getTabFolder().getSelectionIndex(), "the page that was showing");
		assertSame(dune, form.getInput());
	}

	@Test
	void anOpenDiagramFollows() throws Exception {
		DiagramEditor editor = DiagramEditor.open(page(), document, library,
				document.getDiagrams().getDiagrams(Library.LIBRARY).get(0));
		settle();
		assertEquals(2, editor.getContent().children(null).size());
		var diagram = model.getDiagrams().get(0).getDiagrams().get(0);
		diagram.getNodes().removeIf(node -> "books".equals(node.getPath()));
		diagram.getEdges().clear();
		apply();
		assertEquals(0, editor.getContent().children(null).size());
		model.getDiagrams().clear();
		apply();
		assertTrue(page().isPartVisible(editor), "a diagram no longer declared stays as it was");
	}
}
