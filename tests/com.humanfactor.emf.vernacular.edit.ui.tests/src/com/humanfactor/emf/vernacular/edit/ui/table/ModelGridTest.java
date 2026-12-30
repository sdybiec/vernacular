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
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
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
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationListener;
import org.eclipse.jface.viewers.ColumnViewerEditorDeactivationEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.nebula.widgets.grid.Grid;
import org.eclipse.nebula.widgets.grid.GridColumn;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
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
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelGrid.ColumnGroup;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ModelGridTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private EditingDomain domain;
	private Shell shell;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject emma;

	private final Column label = Column.label();
	private final Column title = Column.of(m.bookTitle);
	private final Column isbn = Column.of(m.bookIsbn).withAlignment(SWT.CENTER);
	private final Column pages = Column.of(m.bookPages).withAlignment(SWT.CENTER);
	private final Column author = Column.of(m.bookAuthor);
	private final ColumnGroup details = ColumnGroup.of("Details", isbn, pages, author).withSummary(pages);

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
		shell.setLayout(new FillLayout());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		factory.dispose();
		itemProviders.dispose();
	}

	private ModelGrid grid(List<ColumnGroup> groups) {
		ModelGrid grid = new ModelGrid(shell, domain, factory, List.of(label, title, isbn, pages, author), groups);
		grid.setInput(library, m.libraryBooks);
		return grid;
	}

	private ModelGrid grid() {
		return grid(List.of(details));
	}

	private static List<String> column(ModelGrid grid, int index) {
		Grid control = grid.getGrid();
		List<String> texts = new ArrayList<>();
		for (int i = 0; i < control.getItemCount(); i++) {
			texts.add(control.getItem(i).getText(index));
		}
		return texts;
	}

	@Test
	void showsTheListWithHeadersAndValues() {
		ModelGrid grid = grid();
		Grid control = grid.getGrid();
		List<String> headers = new ArrayList<>();
		for (GridColumn column : control.getColumns()) {
			headers.add(column.getText());
		}
		assertEquals(List.of("Book", "Title", "Isbn", "Pages", "Author"), headers);
		assertEquals(List.of("Dune", "Emma"), column(grid, 0));
		assertEquals(List.of("412", "474"), column(grid, 3));
		assertEquals(List.of("Frank Herbert", ""), column(grid, 4));
		assertNotNull(dune.eAdapters().stream().filter(ModelTableTest::isTables).findAny().orElse(null));
		assertThrows(IllegalArgumentException.class, () -> grid.setInput(library, m.bookAuthor));
	}

	@Test
	void followsTheModel() {
		ModelGrid grid = grid();
		EObject persuasion = m.newBook("Persuasion");
		domain.getCommandStack().execute(AddCommand.create(domain, library, m.libraryBooks, persuasion));
		assertEquals(List.of("Dune", "Emma", "Persuasion"), column(grid, 1));
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "Dune Messiah"));
		assertEquals(List.of("Dune Messiah", "Emma", "Persuasion"), column(grid, 0));
		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		assertEquals(List.of("Dune", "Emma"), column(grid, 0));
		assertTrue(persuasion.eAdapters().stream().noneMatch(ModelTableTest::isTables), "stops watching removed rows");
		grid.setInput(null, null);
		assertEquals(0, grid.getGrid().getItemCount());
		assertTrue(library.eAdapters().stream().noneMatch(ModelTableTest::isTables));
		assertTrue(dune.eAdapters().stream().noneMatch(ModelTableTest::isTables));
	}

	@Test
	void editsCellsAsUndoableCommands() {
		ModelGrid grid = grid();
		shell.open();
		grid.getViewer().editElement(dune, 1);
		assertTrue(grid.getViewer().isCellEditorActive());
		Text text = null;
		for (Control child : grid.getGrid().getChildren()) {
			if (child instanceof Text t && t.isVisible()) {
				text = t;
			}
		}
		assertNotNull(text, "a text editor in the cell");
		text.setText("Dune Messiah");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		assertFalse(grid.getViewer().isCellEditorActive());
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		assertEquals(List.of("Dune Messiah", "Emma"), column(grid, 1));
		assertTrue(domain.getCommandStack().canUndo());
		domain.getCommandStack().undo();
		assertEquals("Dune", dune.eGet(m.bookTitle));
		assertEquals(List.of("Dune", "Emma"), column(grid, 1));

		grid.getViewer().editElement(dune, 0);
		assertFalse(grid.getViewer().isCellEditorActive(), "the label column is not edited");
	}

	@Test
	void theKeyboardEditsTheFocusCell() {
		ModelGrid grid = grid();
		shell.open();
		Grid control = grid.getGrid();
		control.setFocus();
		control.setFocusItem(control.getItem(1));
		control.setFocusColumn(control.getColumn(3));
		assertEquals(3, grid.getViewer().getColumnViewerEditor().getFocusCell().getColumnIndex());
		List<String> edited = new ArrayList<>();
		grid.getViewer().getColumnViewerEditor().addEditorActivationListener(new ColumnViewerEditorActivationListener() {
			@Override
			public void beforeEditorActivated(ColumnViewerEditorActivationEvent event) {
			}

			@Override
			public void afterEditorActivated(ColumnViewerEditorActivationEvent event) {
				ViewerCell cell = (ViewerCell) event.getSource();
				edited.add(((EObject) cell.getElement()).eGet(m.bookTitle) + " " + cell.getColumnIndex());
			}

			@Override
			public void beforeEditorDeactivated(ColumnViewerEditorDeactivationEvent event) {
			}

			@Override
			public void afterEditorDeactivated(ColumnViewerEditorDeactivationEvent event) {
			}
		});
		// Not F2, which the workbench running the tests takes for Rename before the grid sees it.
		for (int key : new int[] { SWT.CR, 'x', SWT.KEYPAD_CR }) {
			Event event = new Event();
			event.keyCode = key;
			event.character = key == 'x' ? 'x' : '\r';
			control.notifyListeners(SWT.KeyDown, event);
			grid.getViewer().cancelEditing();
		}
		assertEquals(List.of("Emma 3", "Emma 3"), edited, "Enter edits the focus cell, other keys don't");
	}

	@Test
	void editsCellsOfACollapsedGroupOnceItIsExpanded() {
		ModelGrid grid = grid(List.of(details.withExpanded(false)));
		shell.open();
		grid.setExpanded(details, true);
		grid.getViewer().editElement(dune, 2);
		assertTrue(grid.getViewer().isCellEditorActive(), "isbn, hidden when its editing was set up");
		grid.getViewer().cancelEditing();
	}

	@Test
	void headerClicksSortAndReverse() {
		ModelGrid grid = grid();
		grid.getGridColumn(pages).notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("Dune", "Emma"), column(grid, 0));
		assertEquals(SWT.UP, grid.getGridColumn(pages).getSort());
		grid.getGridColumn(pages).notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("Emma", "Dune"), column(grid, 0));
		assertEquals(SWT.DOWN, grid.getGridColumn(pages).getSort());
		assertEquals(List.of(new ModelTable.SortKey(pages, false)), grid.getSortOrder());

		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookPages, 900));
		assertEquals(List.of("Dune", "Emma"), column(grid, 0), "re-sorted after an edit");
		domain.getCommandStack().execute(SetCommand.create(domain, emma, m.bookPages, 900));
		grid.sortBy(title);
		assertEquals(SWT.NONE, grid.getGridColumn(pages).getSort());
		grid.sortBy(pages);
		assertEquals(List.of("Dune", "Emma"), column(grid, 0), "ties broken by title");
		grid.setSortOrder(List.of());
		assertEquals(SWT.NONE, grid.getGridColumn(pages).getSort());
	}

	@Test
	void groupsCollapseToTheirSummaryColumns() {
		ModelGrid grid = grid();
		assertEquals("Details", grid.getGridColumnGroup(details).getText());
		assertTrue(grid.isExpanded(details));
		assertTrue(grid.getGridColumn(isbn).isVisible());
		assertTrue(grid.getGridColumn(pages).isVisible());
		assertTrue(grid.getGridColumn(author).isVisible());
		assertTrue(grid.getGridColumn(title).getColumnGroup() == null, "title is not grouped");

		grid.setExpanded(details, false);
		assertFalse(grid.isExpanded(details));
		assertFalse(grid.getGridColumn(isbn).isVisible());
		assertTrue(grid.getGridColumn(pages).isVisible(), "the summary column");
		assertFalse(grid.getGridColumn(author).isVisible());
		assertTrue(grid.getGridColumn(title).isVisible());

		grid.setExpanded(details, true);
		assertTrue(grid.getGridColumn(author).isVisible());

		ModelGrid collapsed = grid(List.of(ColumnGroup.of("Details", isbn, pages, author).withExpanded(false)));
		assertFalse(collapsed.getGridColumn(pages).isVisible(), "the last column is the summary by default");
		assertTrue(collapsed.getGridColumn(author).isVisible());
	}

	@Test
	void groupsAreOfConsecutiveColumns() {
		List<Column> columns = List.of(label, title, isbn, pages, author);
		assertThrows(IllegalArgumentException.class, () -> new ModelGrid(shell, domain, factory, columns,
				List.of(ColumnGroup.of("Gap", title, pages))));
		assertThrows(IllegalArgumentException.class, () -> new ModelGrid(shell, domain, factory, columns,
				List.of(ColumnGroup.of("A", title, isbn), ColumnGroup.of("B", isbn, pages))));
		assertThrows(IllegalArgumentException.class, () -> new ModelGrid(shell, domain, factory, columns,
				List.of(ColumnGroup.of("A", title), ColumnGroup.of("A", pages))));
		assertThrows(IllegalArgumentException.class, () -> ColumnGroup.of("Details", isbn).withSummary(pages));
	}

	@Test
	void cellsAndHeadersAreAlignedAsTheirColumns() {
		ModelGrid grid = grid();
		assertEquals(SWT.CENTER, grid.getGridColumn(pages).getAlignment());
		assertEquals(SWT.CENTER, grid.getGridColumn(isbn).getAlignment());
		assertEquals(SWT.LEFT, grid.getGridColumn(title).getAlignment());
	}

	@Test
	void columnsFitTheirContentUntilTheUserResizesThem() {
		ModelGrid grid = grid();
		GridColumn titleColumn = grid.getGridColumn(title);
		int before = titleColumn.getWidth();
		String longTitle = "Dune Messiah, Children of Dune and God Emperor of Dune";
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, longTitle));
		GC gc = new GC(grid.getGrid());
		int textWidth = gc.textExtent(longTitle).x;
		gc.dispose();
		assertTrue(titleColumn.getWidth() > before, "widened for the long title");
		assertTrue(titleColumn.getWidth() >= textWidth, titleColumn.getWidth() + " fits " + textWidth);
		domain.getCommandStack().undo();
		assertEquals(before, titleColumn.getWidth(), "narrowed again");

		// The user's resizing.
		titleColumn.setWidth(300);
		titleColumn.notifyListeners(SWT.Resize, new Event());
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "D"));
		assertEquals(300, titleColumn.getWidth(), "kept as the user left it");
		grid.packColumns();
		assertTrue(titleColumn.getWidth() < 300, "fitted again on request");
	}

	@Test
	void aCollapsedGroupsHeaderFits() {
		ModelGrid grid = new ModelGrid(shell, domain, factory, List.of(label, title, isbn, pages, author),
				List.of(ColumnGroup.of("A group header much wider than any page count", isbn, pages, author)
						.withSummary(pages).withExpanded(false)));
		grid.setInput(library, m.libraryBooks);
		GC gc = new GC(grid.getGrid());
		int textWidth = gc.textExtent("A group header much wider than any page count").x;
		gc.dispose();
		assertTrue(grid.getGridColumn(pages).getWidth() > textWidth, "the summary column makes room for the header");
	}

	@Test
	void savesAndRestoresTheLayout() {
		ModelGrid grid = grid();
		grid.getGridColumn(title).setWidth(77);
		grid.getGridColumn(title).notifyListeners(SWT.Resize, new Event());
		grid.getGrid().setColumnOrder(new int[] { 1, 0, 2, 3, 4 });
		grid.sortBy(pages);
		grid.sortBy(pages);
		grid.setExpanded(details, false);
		DialogSettings settings = new DialogSettings("grid");
		grid.saveState(settings);
		assertEquals(1, settings.getArray("widths").length, "only the width the user chose");

		ModelGrid other = grid();
		other.restoreState(settings);
		assertEquals(77, other.getGridColumn(title).getWidth());
		assertFalse(other.isExpanded(details));
		assertEquals(List.of(new ModelTable.SortKey(pages, false)), other.getSortOrder());
		assertEquals(1, other.getGrid().getColumnOrder()[0], "title first");
		domain.getCommandStack().execute(SetCommand.create(domain, dune, m.bookTitle, "A much longer title"));
		assertEquals(77, other.getGridColumn(title).getWidth(), "a restored width is kept");

		ModelGrid fewer = new ModelGrid(shell, domain, factory, List.of(label, pages));
		fewer.setInput(library, m.libraryBooks);
		fewer.restoreState(settings);
		assertEquals(List.of(new ModelTable.SortKey(pages, false)), fewer.getSortOrder(),
				"columns and groups it no longer has are skipped");
	}

	@Test
	void contextMenuAddsToTheList() {
		ModelGrid grid = grid();
		EditorContextMenu menu = new EditorContextMenu(domain, Initialization.empty());
		grid.hookContextMenu(menu);
		grid.getViewer().setSelection(StructuredSelection.EMPTY);
		MenuManager manager = new MenuManager();
		menu.menuAboutToShow(manager);
		ActionContributionItem first = null;
		for (IContributionItem item : manager.getItems()) {
			if (item instanceof MenuManager submenu && submenu.getMenuText().equals("&New Child")) {
				first = (ActionContributionItem) submenu.getItems()[0];
			}
		}
		first.getAction().run();
		assertEquals(3, grid.getGrid().getItemCount());
	}

	@Test
	void theSelectedRowsLabelStaysReadableWhileAnotherCellHasTheFocus() {
		ModelGrid grid = grid();
		Grid control = grid.getGrid();
		shell.setSize(600, 200);
		shell.open();
		control.setFocus();
		grid.getViewer().setSelection(new StructuredSelection(emma));
		control.setFocusItem(control.getItem(1));
		control.setFocusColumn(control.getColumn(1));
		control.redraw();
		drain();

		// The grid paints each cell's text in the colors of its own selection state, unlike SWT's tables (see
		// ModelTableTest): the label's text differs from its cell's background.
		Rectangle cell = control.getItem(1).getBounds(0);
		Image image = new Image(control.getDisplay(), control.getBounds().width, control.getBounds().height);
		GC gc = new GC(control);
		gc.copyArea(image, 0, 0);
		gc.dispose();
		ImageData data = image.getImageData();
		image.dispose();
		RGB background = data.palette.getRGB(data.getPixel(cell.x + cell.width - 3, cell.y + cell.height / 2));
		int text = 0;
		// Past the icon, inside the cell.
		for (int x = cell.x + 22; x < cell.x + cell.width - 4 && x < data.width; x++) {
			for (int y = cell.y + 2; y < cell.y + cell.height - 2 && y < data.height; y++) {
				RGB rgb = data.palette.getRGB(data.getPixel(x, y));
				if (Math.abs(rgb.red - background.red) + Math.abs(rgb.green - background.green)
						+ Math.abs(rgb.blue - background.blue) > 200) {
					text++;
				}
			}
		}
		assertTrue(text > 10, "the label's text stands out from its background: " + text + " pixels");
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

	@Test
	void aColumnWithAWidthIsNotFitted() {
		ModelGrid grid = new ModelGrid(shell, domain, factory, List.of(Column.label(), Column.of(m.bookPages).withWidth(222)));
		grid.setInput(library, m.libraryBooks);
		Column pages = grid.getColumns().get(1);
		assertEquals(222, grid.getGridColumn(pages).getWidth());
		grid.getGridColumn(pages).setWidth(50);
		grid.packColumns();
		assertEquals(222, grid.getGridColumn(pages).getWidth());
		DialogSettings settings = new DialogSettings("grid");
		grid.saveState(settings);
		assertEquals(0, settings.getArray("widths").length, "the user gave it none");
	}

	@Test
	void selectingARowSelectsItsObject() {
		ModelGrid grid = grid();
		shell.open();
		grid.getViewer().setSelection(new StructuredSelection(emma));
		assertEquals(List.of(emma), grid.getViewer().getStructuredSelection().toList());
	}

	@Test
	void theContextMenuArrangesColumnsInsideTheirGroup() {
		ModelGrid grid = grid();
		grid.hookContextMenu(new EditorContextMenu(domain, Initialization.empty()));
		Grid control = grid.getGrid();
		Menu menu = control.getMenu();
		String first = control.getColumn(0).getText();
		assertEquals(List.of("&Sort by " + first, "Move &Right", "&Widen", "&Narrow"), offered(menu));
		int width = control.getColumn(0).getWidth();
		choose(menu, "&Widen");
		assertEquals(width + ColumnMenu.STEP, control.getColumn(0).getWidth());
		choose(menu, "&Narrow");
		assertEquals(width, control.getColumn(0).getWidth());

		control.setFocusItem(control.getItem(0));
		control.setFocusColumn(control.getColumn(1));
		assertFalse(offered(menu).contains("Move &Right"), "the next column is in a group");
		control.setFocusColumn(control.getColumn(2));
		assertFalse(offered(menu).contains("Move &Left"), "the column before is outside the group");
		choose(menu, "Move &Right");
		assertEquals(List.of(0, 1, 3, 2, 4), Arrays.stream(control.getColumnOrder()).boxed().toList());
		choose(menu, "&Sort by " + control.getColumn(2).getText());
		assertEquals(isbn, grid.getSortOrder().get(0).column());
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
