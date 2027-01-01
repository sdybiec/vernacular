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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ModelTableTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private EditingDomain domain;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject emma;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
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
		m.writers(library).add(herbert);
		m.books(library).addAll(List.of(dune, emma));
		resource.getContents().add(library);
		shell = new Shell(Display.getDefault());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	private ModelTable table(List<Column> columns) {
		ModelTable table = new ModelTable(shell, domain, factory, columns);
		table.setInput(library, m.libraryBooks);
		return table;
	}

	private ModelTable table() {
		return table(TableColumns.empty().getColumns(m.book));
	}

	private static List<String> column(ModelTable table, int index) {
		Table control = table.getViewer().getTable();
		List<String> texts = new ArrayList<>();
		for (int i = 0; i < control.getItemCount(); i++) {
			texts.add(control.getItem(i).getText(index));
		}
		return texts;
	}

	private static Column column(ModelTable table, String id) {
		return table.getColumns().stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
	}

	/** As another user's do in a shared model. */
	@Test
	void changesOnAnotherThreadShowSoon() throws Exception {
		ModelTable table = table();
		Thread other = new Thread(() -> {
			emma.eSet(m.bookTitle, "Emma (1815)");
			m.books(library).add(m.newBook("Persuasion"));
		});
		other.start();
		other.join();
		while (Display.getCurrent().readAndDispatch()) {
			// Keep going.
		}
		assertEquals(List.of("Dune", "Emma (1815)", "Persuasion"), column(table, 1));
	}

	@Test
	void defaultColumnsAreTheLabelAndTheSimpleFeatures() {
		assertEquals(List.of("label", "title", "isbn", "pages", "author"),
				TableColumns.defaults(m.book).stream().map(Column::id).toList());
		assertEquals(List.of("label", "title", "isbn", "pages", "author", "genre"),
				TableColumns.defaults(m.novel).stream().map(Column::id).toList());
	}

	@Test
	void aFileGivesTheSameColumnsAsTheEquivalentAnnotations() {
		VernacularFactory files = VernacularFactory.eINSTANCE;
		VernacularModel file = files.createVernacularModel();
		file.setPackageURI(m.book.getEPackage().getNsURI());
		ClassTables bookEntry = files.createClassTables();
		bookEntry.setName("Book");
		bookEntry.getColumns().add(files.createLabelColumn());
		FeatureColumn pages = files.createFeatureColumn();
		pages.setFeature("pages");
		bookEntry.getColumns().add(pages);
		ClassTables libraryEntry = files.createClassTables();
		libraryEntry.setName("Library");
		FeatureColumn genre = files.createFeatureColumn();
		genre.setFeature("genre");
		libraryEntry.getTreeColumns().add(genre);
		libraryEntry.getTreeColumns().add(files.createLabelColumn());
		file.getTables().addAll(List.of(bookEntry, libraryEntry));
		VernacularFiles.register(m.book.getEPackage(), file);
		try {
			TableColumns columns = TableColumns.fromAnnotations();
			assertEquals(TableColumns.parse(m.book, "label, pages"), columns.getColumns(m.book));
			assertEquals(TableColumns.parse(m.book, "label, pages"), columns.getColumns(m.novel), "inherited");
			assertEquals(TableColumns.parseTree(m.library, "genre, label"), columns.getTreeColumns(m.library));
			assertEquals(TableColumns.defaults(m.book), TableColumns.empty().getColumns(m.book), "files ignored");
			assertEquals(List.of(Column.of(m.bookTitle)), columns.columns(m.book, "title").getColumns(m.book),
					"code wins");
		} finally {
			VernacularFiles.unregister(m.book.getEPackage());
		}
	}

	@Test
	void columnsFromCodeAnnotationsOrSuperclasses() {
		EClass shelfItem = EcoreFactory.eINSTANCE.createEClass();
		shelfItem.setName("ShelfItem");
		shelfItem.getESuperTypes().add(m.book);
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(TableColumns.COLUMNS, "label, pages");
		shelfItem.getEAnnotations().add(annotation);
		assertEquals(List.of(Column.label(), Column.of(m.bookPages)),
				TableColumns.fromAnnotations().getColumns(shelfItem));
		assertEquals(TableColumns.defaults(shelfItem), TableColumns.empty().getColumns(shelfItem),
				"annotations ignored");
		TableColumns columns = TableColumns.fromAnnotations().columns(m.book, "title");
		assertEquals(List.of(Column.of(m.bookTitle)), columns.getColumns(m.novel), "a superclass's columns");
		assertEquals(List.of(Column.of(m.bookTitle)), columns.getColumns(shelfItem), "code wins");
		assertThrows(IllegalArgumentException.class, () -> TableColumns.parse(m.book, "title, colour"));
		assertThrows(IllegalArgumentException.class, () -> TableColumns.parse(m.book, " , "));
	}

	@Test
	void showsTheListWithHeadersAndValues() {
		ModelTable table = table();
		Table control = table.getViewer().getTable();
		List<String> headers = new ArrayList<>();
		for (int i = 0; i < control.getColumnCount(); i++) {
			headers.add(control.getColumn(i).getText());
		}
		assertEquals(List.of("Book", "Title", "Isbn", "Pages", "Author"), headers);
		assertEquals(List.of("Dune", "Emma"), column(table, 0));
		assertEquals(List.of("412", "474"), column(table, 3));
		assertEquals(List.of("Frank Herbert", ""), column(table, 4));
		assertThrows(IllegalArgumentException.class, () -> table.setInput(library, m.bookAuthor));
	}

	@Test
	void headersUseDisplayNames() {
		try {
			DisplayNames.setName(m.bookIsbn, "ISBN");
			Table control = table().getViewer().getTable();
			assertEquals("ISBN", control.getColumn(2).getText());
		} finally {
			DisplayNames.setName(m.bookIsbn, null);
		}
	}

	@Test
	void followsTheModel() {
		ModelTable table = table();
		EObject persuasion = m.newBook("Persuasion");
		domain.getCommandStack().execute(AddCommand.create(domain, library, m.libraryBooks, persuasion));
		assertEquals(List.of("Dune", "Emma", "Persuasion"), column(table, 1));
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "Dune Messiah"));
		assertEquals(List.of("Dune Messiah", "Emma", "Persuasion"), column(table, 0));
		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		assertEquals(List.of("Dune", "Emma"), column(table, 0));
		assertTrue(persuasion.eAdapters().stream().noneMatch(ModelTableTest::isTables),
				"stops watching removed rows");
		assertTrue(dune.eAdapters().stream().anyMatch(ModelTableTest::isTables), "watches the rows shown");
		table.setInput(null, null);
		assertEquals(0, table.getViewer().getTable().getItemCount());
		assertTrue(library.eAdapters().stream().noneMatch(ModelTableTest::isTables));
		assertTrue(dune.eAdapters().stream().noneMatch(ModelTableTest::isTables));
	}

	/** Whether an adapter is one a table follows the model with. */
	static boolean isTables(Object adapter) {
		String name = adapter.getClass().getName();
		return name.contains("ModelTable") || name.contains("ModelGrid") || name.contains("ListRows");
	}

	@Test
	void theFocusMovesOntoRowsNotDrawnYet() {
		for (int i = 0; i < 300; i++) {
			m.books(library).add(m.newBook("Book " + i));
		}
		ModelTable table = table();
		Table control = table.getViewer().getTable();
		shell.setLayout(new org.eclipse.swt.layout.FillLayout());
		shell.setSize(600, 200);
		shell.open();
		while (shell.getDisplay().readAndDispatch()) {
			// draws the first rows
		}
		assertNull(itemData(control, 299), "made as it is drawn");
		int drawn = 0;
		while (itemData(control, drawn) != null) {
			drawn++;
		}
		table.getViewer().editElement(m.books(library).get(drawn - 1), 1);
		assertTrue(table.getViewer().isCellEditorActive());
		assertSame(m.books(library).get(drawn), itemData(control, drawn), "Tab finds a row with its object");
	}

	/** A row's object without having it made. */
	private static Object itemData(Table table, int row) {
		return table.getItem(row).getData();
	}

	@Test
	void columnsCanBeAligned() {
		Column pages = Column.of(m.bookPages).withAlignment(SWT.CENTER);
		ModelTable table = table(List.of(Column.label(), Column.of(m.bookTitle), pages));
		assertEquals(SWT.CENTER, table.getTableColumn(pages).getAlignment());
		assertEquals(SWT.LEFT, table.getTableColumn(Column.of(m.bookTitle)).getAlignment());
		assertEquals(Column.of(m.bookPages), pages.withAlignment(SWT.LEFT), "left by default");
		assertThrows(IllegalArgumentException.class, () -> pages.withAlignment(SWT.TOP));
	}

	@Test
	void headerClicksSortAndReverse() {
		ModelTable table = table();
		Column pages = column(table, "pages");
		table.getTableColumn(pages).notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("Dune", "Emma"), column(table, 0));
		assertEquals(SWT.UP, table.getViewer().getTable().getSortDirection());
		table.getTableColumn(pages).notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("Emma", "Dune"), column(table, 0));
		assertEquals(List.of(new ModelTable.SortKey(pages, false)), table.getSortOrder());

		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookPages, 900));
		assertEquals(List.of("Dune", "Emma"), column(table, 0), "re-sorted after an edit");
		domain.getCommandStack().execute(SetCommand.create(domain, emma, m.bookPages, 900));
		table.sortBy(column(table, "title"));
		table.sortBy(pages);
		assertEquals(List.of("Dune", "Emma"), column(table, 0), "ties broken by title");
	}

	@Test
	void editsCellsAsUndoableCommands() {
		ModelTable table = table();
		table.getViewer().editElement(dune, 1);
		assertTrue(table.getViewer().isCellEditorActive());
		Text text = null;
		for (Control child : table.getViewer().getTable().getChildren()) {
			if (child instanceof Text t) {
				text = t;
			}
		}
		text.setText("Dune Messiah");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		assertFalse(table.getViewer().isCellEditorActive());
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		assertTrue(domain.getCommandStack().canUndo());
		domain.getCommandStack().undo();
		assertEquals("Dune", dune.eGet(m.bookTitle));
		assertEquals(List.of("Dune", "Emma"), column(table, 1));
	}

	@Test
	void theLabelColumnIsNotEdited() {
		ModelTable table = table();
		table.getViewer().editElement(dune, 0);
		assertFalse(table.getViewer().isCellEditorActive());
	}

	@Test
	void aDeclaredWidthHoldsUntilTheUserGivesTheColumnAnother() {
		ModelTable table = table(List.of(Column.label(), Column.of(m.bookPages).withWidth(60).withAlignment(SWT.RIGHT)));
		assertEquals(60, table.getTableColumn(table.getColumns().get(1)).getWidth());
		assertEquals(SWT.RIGHT, table.getTableColumn(table.getColumns().get(1)).getAlignment());
		DialogSettings untouched = new DialogSettings("table");
		table.saveState(untouched);
		assertEquals(0, untouched.getArray("widths").length, "nothing the user did");

		List<Column> wider = List.of(Column.label().withWidth(300), Column.of(m.bookPages).withWidth(90));
		table.setColumns(wider);
		assertEquals(90, table.getTableColumn(wider.get(1)).getWidth(), "the file changed");
		table.getTableColumn(wider.get(1)).setWidth(77);
		DialogSettings settings = new DialogSettings("table");
		table.saveState(settings);
		assertEquals(List.of("pages:77"), List.of(settings.getArray("widths")));
		List<Column> again = List.of(Column.label().withWidth(320), Column.of(m.bookPages).withWidth(100));
		table.setColumns(again);
		assertEquals(320, table.getTableColumn(again.get(0)).getWidth());
		assertEquals(77, table.getTableColumn(again.get(1)).getWidth(), "the user's comes first");
	}

	@Test
	void aLastColumnThatFillsTheTableHasNoWidthOfItsOwn() {
		ModelTable table = table(List.of(Column.label(), Column.of(m.bookPages)));
		TableColumn pages = table.getTableColumn(table.getColumns().get(1));
		table.getViewer().getTable().setSize(500, 200);
		int available = table.getViewer().getTable().getClientArea().width;
		pages.setWidth(available - 200);
		DialogSettings settings = new DialogSettings("table");
		table.saveState(settings);
		assertEquals(0, settings.getArray("widths").length, "as GTK makes it");
		pages.setWidth(available - 220);
		table.saveState(settings);
		assertEquals(1, settings.getArray("widths").length);
	}

	@Test
	void savesAndRestoresTheLayout() {
		ModelTable table = table();
		Column pages = column(table, "pages");
		table.getTableColumn(pages).setWidth(77);
		table.getViewer().getTable().setColumnOrder(new int[] { 3, 0, 1, 2, 4 });
		table.sortBy(pages);
		table.sortBy(pages);
		DialogSettings settings = new DialogSettings("table");
		table.saveState(settings);

		ModelTable other = table(TableColumns.parse(m.book, "label, title, pages"));
		other.restoreState(settings);
		assertEquals(77, other.getTableColumn(Column.of(m.bookPages)).getWidth());
		assertEquals(List.of(new ModelTable.SortKey(Column.of(m.bookPages), false)), other.getSortOrder());
		int[] order = other.getViewer().getTable().getColumnOrder();
		assertEquals(2, order[0], "pages first; columns it no longer has are skipped");
	}

	@Test
	void contextMenuAddsToTheList() {
		ModelTable table = table();
		EditorContextMenu menu = new EditorContextMenu(domain, Initialization.empty());
		table.hookContextMenu(menu);
		table.getViewer().setSelection(StructuredSelection.EMPTY);
		MenuManager manager = new MenuManager();
		menu.menuAboutToShow(manager);
		List<String> children = new ArrayList<>();
		ActionContributionItem first = null;
		for (IContributionItem item : manager.getItems()) {
			if (item instanceof MenuManager submenu && submenu.getMenuText().equals("&New Child")) {
				for (IContributionItem child : submenu.getItems()) {
					ActionContributionItem action = (ActionContributionItem) child;
					children.add(action.getAction().getText());
					first = first == null ? action : first;
				}
			}
		}
		assertEquals(2, children.size(), "Book and Novel, not writers: " + children);
		first.getAction().run();
		assertEquals(3, table.getViewer().getTable().getItemCount());
	}

	@Test
	void theLabelColumnShowsStyledLabelsAndTooltips() {
		factory.getPresentation().label(m.book, "<bold>{title}</bold>[ <qualifier>{pages}</qualifier>]")
				.tooltip(m.book, "{title} by {author}");
		ModelTable table = table();
		assertEquals(List.of("Dune 412", "Emma 474"), column(table, 0), "the plain text of the styled label");
		org.eclipse.jface.viewers.CellLabelProvider labels = table.getViewer().getLabelProvider(0);
		assertEquals("Dune by Frank Herbert", labels.getToolTipText(dune));
		org.eclipse.jface.viewers.StyledString styled = ((org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider) labels)
				.getStyledStringProvider().getStyledText(dune);
		assertEquals("Dune 412", styled.getString());
		assertEquals(2, styled.getStyleRanges().length, "bold title, colored pages");
		assertEquals(null, table.getViewer().getLabelProvider(1).getToolTipText(dune),
				"other columns have no row tooltip");
	}

	@Test
	void theSelectedRowsLabelStaysReadableWhileAnotherCellHasTheFocus() {
		ModelTable table = table();
		Table control = table.getViewer().getTable();
		shell.setLayout(new FillLayout());
		shell.setSize(500, 200);
		shell.open();
		control.setFocus();
		table.getViewer().setSelection(new StructuredSelection(emma));
		drain();
		// Clicking a cell of the selected row other than its label moves the focus cell there.
		TableItem row = control.getItem(1);
		Rectangle other = row.getBounds(1);
		Event click = new Event();
		click.x = other.x + 3;
		click.y = other.y + 3;
		click.button = 1;
		control.notifyListeners(SWT.MouseDown, click);
		assertEquals(1, table.getViewer().getColumnViewerEditor().getFocusCell().getColumnIndex());
		control.redraw();
		drain();

		// The label's text, inside its cell: the icon beside it is dark either way.
		Rectangle label = row.getTextBounds(0);
		Image image = new Image(control.getDisplay(), control.getBounds().width, control.getBounds().height);
		GC gc = new GC(control);
		gc.copyArea(image, 0, 0);
		gc.dispose();
		ImageData data = image.getImageData();
		image.dispose();
		int dark = 0;
		for (int x = label.x + 1; x < label.x + label.width - 1 && x < data.width; x++) {
			for (int y = label.y + 1; y < label.y + label.height - 1 && y < data.height; y++) {
				RGB rgb = data.palette.getRGB(data.getPixel(x, y));
				if (rgb.red + rgb.green + rgb.blue < 3 * 128) {
					dark++;
				}
			}
		}
		assertTrue(dark > 10, "the label's text is drawn in the normal color, not the selection's: " + dark
				+ " dark pixels");
	}

	private static void drain() {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 500;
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
