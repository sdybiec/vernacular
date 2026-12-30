/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.PartitionClassifier;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ModelTreeTableTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private EditingDomain domain;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject emma;
	private EObject solaris;

	@BeforeEach
	void setUp() {
		setUp(Presentation.empty());
	}

	private void setUp(Presentation presentation) {
		if (factory != null) {
			tearDown();
		}
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				presentation.label(m.writer, "{name}").label(m.book, "{title}"));
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		Resource resource = new ResourceImpl(URI.createURI("test:library"));
		domain.getResourceSet().getResources().add(resource);
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 412);
		dune.eSet(m.bookAuthor, herbert);
		emma = m.newBook("Emma");
		emma.eSet(m.bookPages, 474);
		solaris = m.newNovel("Solaris");
		solaris.eSet(m.bookPages, 204);
		solaris.eSet(m.novelGenre, "Science fiction");
		m.writers(library).add(herbert);
		m.books(library).addAll(List.of(dune, emma, solaris));
		resource.getContents().add(library);
		shell = new Shell(Display.getDefault());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	private ModelTreeTable tree() {
		ModelTreeTable tree = new ModelTreeTable(shell, domain, factory,
				TableColumns.empty().getTreeColumns(m.library));
		tree.setInput(library);
		tree.getViewer().expandAll();
		return tree;
	}

	/** Every row's text in a column, depth first, indented two spaces a level unless empty. */
	private static List<String> column(ModelTreeTable tree, String id) {
		int index = tree.getColumns().indexOf(column(tree.getColumns(), id));
		List<String> texts = new ArrayList<>();
		collect(tree.getViewer().getTree().getItems(), index, "", texts);
		return texts;
	}

	private static void collect(TreeItem[] items, int index, String indent, List<String> texts) {
		for (TreeItem item : items) {
			String text = item.getText(index);
			texts.add(text.isEmpty() ? text : indent + text);
			collect(item.getItems(), index, indent + "  ", texts);
		}
	}

	private static Column column(List<Column> columns, String id) {
		return columns.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
	}

	@Test
	void treeColumnsDefaultToEveryNameBelowTheRoot() {
		assertEquals(List.of("label", "name", "title", "isbn", "pages", "author", "genre"),
				TableColumns.treeDefaults(m.library).stream().map(Column::id).toList());
		assertEquals(List.of(Column.label(), Column.of(m.writerName), Column.of(m.novelGenre)),
				TableColumns.parseTree(m.library, "label, name, genre"));
		assertThrows(IllegalArgumentException.class, () -> TableColumns.parseTree(m.library, "name, colour"));
		assertThrows(IllegalArgumentException.class, () -> TableColumns.parseTree(m.library, " , "));
	}

	@Test
	void treeColumnsFromCodeOrAnnotations() {
		assertEquals(List.of(Column.label(), Column.of(m.bookPages)),
				TableColumns.empty().treeColumns(m.library, "label, pages").getTreeColumns(m.library));
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(TableColumns.TREE_COLUMNS, "label, title");
		m.library.getEAnnotations().add(annotation);
		try {
			assertEquals(List.of(Column.label(), Column.of(m.bookTitle)),
					TableColumns.fromAnnotations().getTreeColumns(m.library));
			assertEquals(TableColumns.treeDefaults(m.library), TableColumns.empty().getTreeColumns(m.library),
					"annotations ignored");
		} finally {
			m.library.getEAnnotations().remove(annotation);
		}
	}

	@Test
	void showsEachRowsFeaturesUnderOneHeader() {
		ModelTreeTable tree = tree();
		Tree control = tree.getViewer().getTree();
		List<String> headers = new ArrayList<>();
		for (int i = 0; i < control.getColumnCount(); i++) {
			headers.add(control.getColumn(i).getText());
		}
		assertEquals(List.of("Element", "Name", "Title", "Isbn", "Pages", "Author", "Genre"), headers);
		assertEquals(List.of("Writers", "  Frank Herbert", "Books", "  Dune", "  Emma", "  Solaris"),
				column(tree, "label"), "the root's lists in group nodes, as the navigator shows them");
		assertEquals(List.of("", "  Frank Herbert", "", "", "", ""), column(tree, "name"));
		assertEquals(List.of("", "", "", "  412", "  474", "  204"), column(tree, "pages"));
		assertEquals(List.of("", "", "", "  Frank Herbert", "", ""), column(tree, "author"));
		assertEquals(List.of("", "", "", "", "", "  Science fiction"), column(tree, "genre"));
	}

	@Test
	void showsWhatTheNavigatorShows() {
		setUp(Presentation.empty().groupReferences(m.library, false));
		ModelTreeTable tree = tree();
		assertEquals(List.of("Frank Herbert", "Dune", "Emma", "Solaris"), column(tree, "label"));
		assertEquals(List.of("", "412", "474", "204"), column(tree, "pages"));
	}

	@Test
	void followsTheModelAndKeepsRowsExpanded() {
		ModelTreeTable tree = tree();
		EObject persuasion = m.newBook("Persuasion");
		domain.getCommandStack().execute(AddCommand.create(domain, library, m.libraryBooks, persuasion));
		assertEquals(List.of("Writers", "  Frank Herbert", "Books", "  Dune", "  Emma", "  Solaris", "  Persuasion"),
				column(tree, "label"), "the new row shows in its expanded group");
		domain.getCommandStack().execute(SetCommand.create(domain, herbert, m.writerName, "F. Herbert"));
		assertEquals(List.of("", "", "", "  F. Herbert", "", "", ""), column(tree, "author"),
				"a renamed writer shows renamed where books refer to it");
		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		assertEquals(List.of("Writers", "  Frank Herbert", "Books", "  Dune", "  Emma", "  Solaris"),
				column(tree, "label"));
		tree.setInput(null);
		assertEquals(0, tree.getViewer().getTree().getItemCount());
		assertTrue(library.eAdapters().stream().noneMatch(a -> a.getClass().getName().contains("ModelTreeTable")));
		assertTrue(dune.eAdapters().stream().noneMatch(a -> a.getClass().getName().contains("ModelTreeTable")),
				"stops watching the contents too");
	}

	@Test
	void headerClicksSortEachObjectsChildren() {
		ModelTreeTable tree = tree();
		Column pages = column(tree.getColumns(), "pages");
		tree.getTreeColumn(pages).notifyListeners(SWT.Selection, new Event());
		tree.getTreeColumn(pages).notifyListeners(SWT.Selection, new Event());
		assertEquals(SWT.DOWN, tree.getViewer().getTree().getSortDirection());
		assertEquals(List.of("Writers", "  Frank Herbert", "Books", "  Emma", "  Dune", "  Solaris"), column(tree, "label"),
				"siblings sorted, rows without pages left in place");
		domain.getCommandStack().execute(SetCommand.create(domain, solaris, m.bookPages, 900));
		assertEquals(List.of("Writers", "  Frank Herbert", "Books", "  Solaris", "  Emma", "  Dune"), column(tree, "label"),
				"re-sorted after an edit");
	}

	@Test
	void editsEachRowsOwnFeatureAsUndoableCommands() {
		ModelTreeTable tree = tree();
		int name = tree.getColumns().indexOf(column(tree.getColumns(), "name"));
		int title = tree.getColumns().indexOf(column(tree.getColumns(), "title"));
		tree.getViewer().editElement(dune, name);
		assertFalse(tree.getViewer().isCellEditorActive(), "books have no name");
		tree.getViewer().editElement(herbert, 0);
		assertFalse(tree.getViewer().isCellEditorActive(), "labels are not edited");

		tree.getViewer().editElement(dune, title);
		assertTrue(tree.getViewer().isCellEditorActive());
		type("Dune Messiah");
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		tree.getViewer().editElement(herbert, name);
		type("F. Herbert");
		assertEquals("F. Herbert", herbert.eGet(m.writerName));

		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		assertEquals("Dune", dune.eGet(m.bookTitle));
		assertEquals("Frank Herbert", herbert.eGet(m.writerName));
	}

	private void type(String value) {
		Text text = null;
		for (Control child : shell.getChildren()) {
			if (child instanceof Tree control) {
				for (Control editor : control.getChildren()) {
					if (editor instanceof Text t) {
						text = t;
					}
				}
			}
		}
		assertNotNull(text, "a text editor");
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
	}

	@Test
	void aDeclaredWidthHoldsUntilTheUserGivesTheColumnAnother() {
		ModelTreeTable table = new ModelTreeTable(shell, domain, factory, List.of(Column.label(), Column.of(m.bookPages).withWidth(60).withAlignment(SWT.RIGHT)));
		assertEquals(60, table.getTreeColumn(table.getColumns().get(1)).getWidth());
		assertEquals(SWT.RIGHT, table.getTreeColumn(table.getColumns().get(1)).getAlignment());
		DialogSettings untouched = new DialogSettings("table");
		table.saveState(untouched);
		assertEquals(0, untouched.getArray("widths").length, "nothing the user did");

		List<Column> wider = List.of(Column.label().withWidth(300), Column.of(m.bookPages).withWidth(90));
		table.setColumns(wider);
		assertEquals(90, table.getTreeColumn(wider.get(1)).getWidth(), "the file changed");
		table.getTreeColumn(wider.get(1)).setWidth(77);
		DialogSettings settings = new DialogSettings("table");
		table.saveState(settings);
		assertEquals(List.of("pages:77"), List.of(settings.getArray("widths")));
		List<Column> again = List.of(Column.label().withWidth(320), Column.of(m.bookPages).withWidth(100));
		table.setColumns(again);
		assertEquals(320, table.getTreeColumn(again.get(0)).getWidth());
		assertEquals(77, table.getTreeColumn(again.get(1)).getWidth(), "the user's comes first");
	}

	@Test
	void sortingKeepsGroupsAndPartitionsExpanded() {
		setUp(Presentation.empty().ungroup(m.libraryWriters).group(m.libraryBooks, "Books").partition(m.libraryBooks,
				PartitionClassifier.byFirstLetter(0)));
		ModelTreeTable tree = tree();
		assertEquals(List.of("Frank Herbert", "Books", "  D", "    Dune", "  E", "    Emma", "  S", "    Solaris"),
				column(tree, "label"));
		tree.sortBy(Column.label());
		assertEquals(List.of("Books", "  D", "    Dune", "  E", "    Emma", "  S", "    Solaris", "Frank Herbert"),
				column(tree, "label"));
		// A change that moves the group's sibling past it leaves them expanded too, and a collapsed one collapsed.
		Object partition = tree.getViewer().getTree().getItem(0).getItem(0).getData();
		tree.getViewer().setExpandedState(partition, false);
		domain.getCommandStack().execute(SetCommand.create(domain, herbert, m.writerName, "Arthur"));
		assertEquals(List.of("Arthur", "Books", "  D", "  E", "    Emma", "  S", "    Solaris"),
				column(tree, "label").stream().filter(text -> !text.isEmpty()).toList());
	}

	private static Enumerator literal(String name, int value) {
		EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
		literal.setName(name);
		literal.setValue(value);
		return literal;
	}

	@Test
	void enumerationValuesSortByTheirNumber() {
		Column kind = Column.computed(m.book, "kind", "Kind",
				book -> book == dune ? literal("Antique", 7) : book == emma ? literal("Zoology", 1) : null);
		ModelTreeTable tree = new ModelTreeTable(shell, domain, factory, List.of(Column.label(), kind));
		assertTrue(tree.compare(kind, emma, dune) < 0, "though its text comes later");
		assertTrue(tree.compare(kind, solaris, emma) < 0, "an empty cell comes first");
		dune.eSet(m.bookTitle, "  Zadig");
		assertTrue(tree.compare(Column.label(), emma, dune) < 0, "spaces at the start don't count");
	}

	@Test
	void savesAndRestoresTheLayout() {
		ModelTreeTable tree = tree();
		Column pages = column(tree.getColumns(), "pages");
		tree.getTreeColumn(pages).setWidth(77);
		tree.sortBy(pages);
		DialogSettings settings = new DialogSettings("tree");
		tree.saveState(settings);

		ModelTreeTable other = new ModelTreeTable(shell, domain, factory,
				TableColumns.parseTree(m.library, "label, pages"));
		other.restoreState(settings);
		assertEquals(77, other.getTreeColumn(Column.of(m.bookPages)).getWidth());
		assertEquals(List.of(new ModelTable.SortKey(Column.of(m.bookPages), true)), other.getSortOrder());
	}

	@Test
	void theContextMenuArrangesColumns() {
		ModelTreeTable tree = tree();
		tree.hookContextMenu(new EditorContextMenu(domain, Initialization.empty()));
		Tree control = tree.getViewer().getTree();
		Menu menu = control.getMenu();
		assertEquals(List.of("&Sort by " + control.getColumn(0).getText(), "Move &Right", "&Widen", "&Narrow"),
				offered(menu));
		int width = control.getColumn(0).getWidth();
		choose(menu, "&Widen");
		assertEquals(width + ColumnMenu.STEP, control.getColumn(0).getWidth());
		choose(menu, "Move &Right");
		assertEquals(List.of(1, 0), Arrays.stream(control.getColumnOrder()).limit(2).boxed().toList());
		choose(menu, "&Sort by " + control.getColumn(control.getColumnOrder()[0]).getText());
		assertEquals(1, tree.getSortOrder().size());
	}

	/** The submenu for the column with the focus, as its texts, without what is disabled. */
	private static List<String> offered(Menu menu) {
		return Arrays.stream(columnMenu(menu).getItems()).filter(MenuItem::isEnabled).map(MenuItem::getText).toList();
	}

	private static void choose(Menu menu, String text) {
		Arrays.stream(columnMenu(menu).getItems()).filter(item -> item.getText().equals(text)).findFirst()
				.orElseThrow().notifyListeners(SWT.Selection, new Event());
	}

	private static Menu columnMenu(Menu menu) {
		menu.notifyListeners(SWT.Show, new Event());
		Menu column = Arrays.stream(menu.getItems()).filter(item -> item.getText().startsWith("Colu&mn "))
				.findFirst().orElseThrow().getMenu();
		column.notifyListeners(SWT.Show, new Event());
		return column;
	}
}
