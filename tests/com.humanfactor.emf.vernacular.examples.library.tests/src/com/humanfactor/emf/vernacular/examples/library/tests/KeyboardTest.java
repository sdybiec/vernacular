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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.jface.action.IStatusLineManager;
import org.eclipse.jface.action.SubStatusLineManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPane;
import com.humanfactor.emf.vernacular.edit.ui.MoveToAction;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/**
 * Does in Librarian what the browser's keyboard test does, without a pointer:
 * keys are pressed as a keyboard presses them, so they go to whatever has the
 * focus. Entries are chosen in menus by running them, since a menu that is open
 * takes the keys from the display.
 */
@ExtendWith(NamedControls.class)
class KeyboardTest {

	private final ModelDocument document = Library.getDocument();
	private EObject austen;
	private EObject darwin;
	private EObject emma;
	private EObject evolution;
	private LibraryNavigator navigator;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("keys.library").toString()));
		austen = add(Library.WRITER, Library.LIBRARY_WRITERS, "name", "Austen");
		darwin = add(Library.WRITER, Library.LIBRARY_WRITERS, "name", "Darwin");
		emma = add(Library.BOOK, Library.LIBRARY_BOOKS, "title", "Emma");
		evolution = add(Library.BOOK, Library.LIBRARY_BOOKS, "title", "Evolution");
		document.getEditingDomain().getCommandStack().execute(SetCommand.create(document.getEditingDomain(), emma,
				Library.BOOK.getEStructuralFeature("author"), austen));
		navigator = (LibraryNavigator) page().showView(LibraryNavigator.ID);
		PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().forceActive();
		settle();
	}

	@AfterEach
	void tearDown() {
		document.close();
		settle();
	}

	private EObject add(EClass eClass, EReference list, String name, String value) {
		EObject object = EcoreUtil.create(eClass);
		object.eSet(eClass.getEStructuralFeature(name), value);
		document.getEditingDomain().getCommandStack()
				.execute(AddCommand.create(document.getEditingDomain(), document.getRoot(), list, object));
		return object;
	}

	private static IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private static void settle() {
		Display display = Display.getCurrent();
		for (int i = 0; i < 5; i++) {
			while (display.readAndDispatch()) {
				// Keep going.
			}
			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
		while (display.readAndDispatch()) {
			// Nothing is left waiting.
		}
	}

	/** Another program on the same display, such as other tests, can take the focus from every window here. */
	private static void activate() {
		if (Display.getCurrent().getActiveShell() == null) {
			PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().forceActive();
			settle();
		}
	}

	private static boolean nudged;

	private static void pause() {
		try {
			Thread.sleep(2);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** Presses a key, with Shift, Ctrl or none, as a keyboard does. */
	private static void press(int key, int modifier) {
		Display display = Display.getCurrent();
		activate();
		// A key pressed this way has the time of the last event from outside, and Eclipse leaves out
		// a second one of the same time. Moving the pointer a little is such an event.
		Shell shell = display.getActiveShell();
		if (shell != null) {
			Event move = new Event();
			move.type = SWT.MouseMove;
			move.x = shell.toDisplay(2, 2).x + (nudged ? 1 : 0);
			move.y = shell.toDisplay(2, 2).y;
			nudged = !nudged;
			boolean[] moved = new boolean[1];
			Listener listener = event -> moved[0] = true;
			display.addFilter(SWT.MouseMove, listener);
			display.post(move);
			for (int i = 0; i < 50 && !moved[0]; i++) {
				if (!display.readAndDispatch()) {
					pause();
				}
			}
			display.removeFilter(SWT.MouseMove, listener);
		}
		if (modifier != 0) {
			post(display, SWT.KeyDown, modifier);
		}
		post(display, SWT.KeyDown, key);
		post(display, SWT.KeyUp, key);
		if (modifier != 0) {
			post(display, SWT.KeyUp, modifier);
		}
		settle();
	}

	private static void press(int key) {
		press(key, 0);
	}

	private static void post(Display display, int type, int key) {
		Event event = new Event();
		event.type = type;
		event.character = (char) (key < 128 && key >= ' ' && key != SWT.DEL ? key : 0);
		event.keyCode = event.character != 0 ? 0 : key; // arrows, Enter, Escape and Tab are all known by their code
		assertTrue(display.post(event), "a key can be pressed");
	}

	/** Presses a key until something is so. */
	private static void reach(int key, String what, BooleanSupplier reached) {
		for (int i = 0; i < 40; i++) {
			if (reached.getAsBoolean()) {
				return;
			}
			press(key);
		}
		fail("no way to " + what + "; the focus is on " + Display.getCurrent().getFocusControl());
	}

	private static Control focus() {
		return Display.getCurrent().getFocusControl();
	}

	private Tree tree() {
		return navigator.getViewer().getTree();
	}

	private Object selected() {
		return navigator.getViewer().getStructuredSelection().getFirstElement();
	}

	/** Goes to a tab of the navigator and to an object in it. */
	private void row(int tab, EObject object) {
		activate();
		page().activate(navigator);
		navigator.showTab(navigator.getTabs().get(tab));
		navigator.getViewer().expandAll();
		navigator.setFocus();
		settle();
		assertSame(tree(), focus());
		press(SWT.HOME);
		reach(SWT.ARROW_DOWN, "reach " + object, () -> selected() == object);
	}

	/** Runs an entry of a menu, opening it as the user does so its entries are as they are now. */
	private static void choose(Menu menu, String text) {
		menu.notifyListeners(SWT.Show, new Event());
		MenuItem item = Arrays.stream(menu.getItems()).filter(each -> each.getText().equals(text)).findFirst()
				.orElseThrow(() -> new AssertionError(text + " isn't in " + texts(menu)));
		assertTrue(item.isEnabled(), text + " is enabled");
		item.notifyListeners(SWT.Selection, new Event());
		menu.notifyListeners(SWT.Hide, new Event());
		settle();
	}

	private static List<String> texts(Menu menu) {
		return Arrays.stream(menu.getItems()).map(MenuItem::getText).toList();
	}

	private static String status(IStatusLineManager manager) {
		assertNotNull(manager);
		org.eclipse.jface.action.StatusLineManager line = (org.eclipse.jface.action.StatusLineManager)
				((SubStatusLineManager) manager).getParent();
		for (Control part : ((org.eclipse.swt.widgets.Composite) line.getControl()).getChildren()) {
			if (part instanceof org.eclipse.swt.custom.CLabel label) {
				return label.getText() == null ? "" : label.getText();
			}
		}
		return null;
	}

	private String said(IViewPart view) {
		return status(view.getViewSite().getActionBars().getStatusLineManager());
	}

	@Test
	void moveToDoesWhatDraggingDoes() {
		MoveToAction moveTo = navigator.getMoveToAction();
		// Librarian's drop policy: a book moved onto a writer becomes theirs. The writer is on another tab.
		row(1, evolution);
		choose(tree().getMenu(), "&Move To...");
		assertEquals("Choose where to put Evolution: press Enter on a row, or click it. Escape cancels.", said(navigator));
		press(SWT.PAGE_UP, SWT.CTRL);
		assertEquals("People", navigator.getShowingTab().title(), "Ctrl+Page Up goes to the other tab");
		navigator.getViewer().expandAll();
		reach(SWT.TAB, "reach the tree", () -> focus() == tree());
		press(SWT.HOME);
		reach(SWT.ARROW_DOWN, "reach Darwin", () -> selected() == darwin);
		press(SWT.CR);
		assertNotNull(moveTo.getChoicesMenu(), said(navigator));
		String link = texts(moveTo.getChoicesMenu()).get(0);
		choose(moveTo.getChoicesMenu(), link);
		assertSame(darwin, evolution.eGet(Library.BOOK.getEStructuralFeature("author")), link);
		assertEquals("", said(navigator));
		assertFalse(moveTo.isWaiting());
		assertSame(evolution, selected());
		assertSame(tree(), focus());

		row(0, austen);
		choose(tree().getMenu(), "&Move To...");
		reach(SWT.ARROW_DOWN, "reach Darwin", () -> selected() == darwin);
		press(SWT.CR);
		choose(moveTo.getChoicesMenu(), "Move After Darwin");
		assertEquals(List.of(darwin, austen), document.getRoot().eGet(Library.LIBRARY_WRITERS));
		assertSame(austen, emma.eGet(Library.BOOK.getEStructuralFeature("author")), "the same object");
		assertSame(austen, selected());

		choose(tree().getMenu(), "&Move To...");
		press(SWT.CR);
		assertNull(moveTo.getChoicesMenu(), "not onto, before or after itself");
		assertEquals("Can't drop here: Austen can't go inside itself.", said(navigator));
		assertTrue(moveTo.isWaiting(), "another row can be chosen");
		press(SWT.ARROW_UP);
		press(SWT.ESC);
		assertFalse(moveTo.isWaiting());
		assertEquals("", said(navigator));
		assertSame(austen, selected(), "back where it started");
	}

	@Test
	void aClickChoosesTheRowToo() {
		row(1, evolution);
		choose(tree().getMenu(), "&Move To...");
		org.eclipse.swt.graphics.Rectangle bounds = ((org.eclipse.swt.widgets.TreeItem) navigator.getViewer()
				.testFindItem(emma)).getBounds();
		Event click = new Event();
		click.button = 1;
		click.x = bounds.x + bounds.width / 2;
		click.y = bounds.y + bounds.height / 2;
		tree().notifyListeners(SWT.MouseUp, click);
		Menu choices = navigator.getMoveToAction().getChoicesMenu();
		assertNotNull(choices);
		choose(choices, "Cancel");
		assertFalse(navigator.getMoveToAction().isWaiting());
		assertEquals(List.of(emma, evolution), document.getRoot().eGet(Library.LIBRARY_BOOKS));
	}

	/** Does something that opens a dialog, and presses keys in the dialog. */
	private static void inDialog(Runnable open, Consumer<Shell> keys) {
		Display display = Display.getCurrent();
		Shell before = display.getActiveShell();
		Throwable[] failure = new Throwable[1];
		boolean[] shown = new boolean[1];
		display.timerExec(300, () -> {
			Shell dialog = display.getActiveShell();
			shown[0] = dialog != null && dialog != before;
			if (shown[0]) {
				try {
					keys.accept(dialog);
				} catch (Throwable e) {
					failure[0] = e;
				}
				if (!dialog.isDisposed()) {
					failure[0] = failure[0] != null ? failure[0] : new AssertionError(dialog.getText() + " is still open");
					dialog.close();
				}
			}
		});
		open.run();
		settle();
		// Without a window manager, no window becomes active when the dialog closes.
		before.forceActive();
		settle();
		if (failure[0] != null) {
			throw new AssertionError(failure[0]);
		}
		assertTrue(shown[0], "a dialog opened");
	}

	/** Goes to a wizard's Finish, and presses it. */
	private static void finish() {
		reach(SWT.TAB, "reach Finish", () -> focus() instanceof org.eclipse.swt.widgets.Button button
				&& button.getText().replace("&", "").equals("Finish"));
		press(' ');
	}

	/** Types over what the field with the focus holds. */
	private static void type(String text) {
		press('a', SWT.CTRL);
		for (char c : text.toCharArray()) {
			press(c);
		}
	}

	@Test
	void aDoubleClickOpensNothingWhileARowIsChosen() {
		row(1, evolution);
		org.eclipse.swt.widgets.TreeItem partition = tree().getItem(0);
		Event twice = new Event();
		twice.item = partition;
		navigator.getMoveToAction().run();
		navigator.getViewer().setSelection(new org.eclipse.jface.viewers.StructuredSelection(partition.getData()));
		tree().notifyListeners(SWT.DefaultSelection, twice);
		assertTrue(partition.getExpanded(), "only chosen");
		navigator.getMoveToAction().cancel();
		tree().notifyListeners(SWT.DefaultSelection, twice);
		assertFalse(partition.getExpanded(), "closed, as usual");
	}

	@Test
	void aBookIsMadeInTheWizardWhichGivesTheFocusBack() {
		row(1, evolution);
		inDialog(() -> choose(newMenu(tree().getMenu(), "N&ew Sibling"), "Books Book"), dialog -> {
			assertTrue(focus() instanceof org.eclipse.swt.widgets.Text, "the first field: " + focus());
			type("middlemarch");
			finish();
		});
		List<?> books = (List<?>) document.getRoot().eGet(Library.LIBRARY_BOOKS);
		assertEquals(3, books.size());
		assertEquals("middlemarch", ((EObject) books.get(2)).eGet(Library.BOOK.getEStructuralFeature("title")));
		assertSame(tree(), focus(), "the focus is back in the navigator");
	}

	private static Menu newMenu(Menu menu, String text) {
		menu.notifyListeners(SWT.Show, new Event());
		Menu found = Arrays.stream(menu.getItems()).filter(each -> each.getText().equals(text)).findFirst()
				.orElseThrow(() -> new AssertionError(text + " isn't in " + texts(menu))).getMenu();
		found.notifyListeners(SWT.Show, new Event());
		return found;
	}

	@Test
	void aBookIsDeletedAndARefusedDeletionsDialogCloses() {
		row(1, evolution);
		press(SWT.DEL);
		assertNull(evolution.eContainer());
		press('z', SWT.CTRL);
		assertSame(document.getRoot(), evolution.eContainer(), "Ctrl+Z undoes it");
		row(0, austen);
		inDialog(() -> press(SWT.DEL), dialog -> press(SWT.ESC));
		assertSame(document.getRoot(), austen.eContainer());
		assertSame(tree(), focus());
	}

	@Test
	void theFirstNodeOfAnEmptyDiagramIsMade() throws Exception {
		document.close();
		document.createNew(URI.createFileURI(folder.resolve("empty.library").toString()));
		DiagramEditor editor = DiagramEditor.open(page(), document, document.getRoot(),
				document.getDiagrams().getDiagrams(Library.LIBRARY).get(0));
		DiagramPane pane = editor.getPane();
		tool(pane, "Writer");
		IStatusLineManager line = editor.getEditorSite().getActionBars().getStatusLineManager();
		assertEquals("Click where the new Writer goes, or press Enter in the diagram. Escape cancels.", status(line));
		inDialog(() -> press(SWT.CR), dialog -> {
			type("eliot");
			finish();
		});
		EObject writer = (EObject) ((List<?>) document.getRoot().eGet(Library.LIBRARY_WRITERS)).get(0);
		assertEquals("eliot", writer.eGet(Library.WRITER.getEStructuralFeature("name")));
		assertNotNull(pane.getLocation(writer));
		assertSame(pane.getViewer().getControl(), focus());
		assertEquals(List.of(writer), ((org.eclipse.jface.viewers.IStructuredSelection) pane.getSelectionProvider()
				.getSelection()).toList());
	}

	/** Chooses a tool of the palette with the arrow keys and Enter, then goes to the diagram with Tab. */
	private static void tool(DiagramPane pane, String label) {
		pane.getPaletteViewer().getControl().setFocus();
		settle();
		reach(SWT.ARROW_DOWN, "reach the tool " + label, () -> pane.getPaletteViewer().getFocusEditPart()
				.getModel() instanceof org.eclipse.gef.palette.ToolEntry tool && label.equals(tool.getLabel()));
		press(SWT.CR);
		reach(SWT.TAB, "reach the diagram", () -> focus() == pane.getViewer().getControl());
	}

	/** Has tables open as at first, whatever column order and widths another test's table left saved when it closed. */
	private static void forgetTableLayouts() {
		org.eclipse.jface.dialogs.DialogSettings all = (org.eclipse.jface.dialogs.DialogSettings) PlatformUI
				.getDialogSettingsProvider(org.osgi.framework.FrameworkUtil.getBundle(ModelTableEditor.class))
				.getDialogSettings();
		for (org.eclipse.jface.dialogs.IDialogSettings section : all.getSections()) {
			all.removeSection(section);
		}
	}

	@Test
	void aTableIsEditedSortedAndItsColumnsArranged() throws Exception {
		forgetTableLayouts();
		ModelTableEditor editor = ModelTableEditor.open(page(), document, document.getRoot(), Library.LIBRARY_BOOKS);
		org.eclipse.swt.widgets.Table table = editor.getTable().getViewer().getTable();
		table.setFocus();
		settle();
		assertSame(table, focus());
		press(SWT.HOME);
		press(SWT.ARROW_RIGHT);
		assertEquals("Colu&mn ISBN", columnMenu(table).getText(), "the column with the focus: ISBN");
		press(SWT.CR);
		assertTrue(focus() instanceof org.eclipse.swt.widgets.Text, "Enter edits the cell: " + focus());
		type("9780441013593");
		press(SWT.CR);
		assertEquals("9780441013593", emma.eGet(Library.BOOK.getEStructuralFeature("isbn")));
		press('z', SWT.CTRL);
		assertNull(emma.eGet(Library.BOOK.getEStructuralFeature("isbn")), "undone");
		int[] before = table.getColumnOrder();
		choose(columnMenu(table).getMenu(), "Move &Right");
		assertEquals(before[1], table.getColumnOrder()[2]);
		choose(columnMenu(table).getMenu(), "Move &Left");
		assertEquals(before[1], table.getColumnOrder()[1]);
		int width = table.getColumn(1).getWidth();
		choose(columnMenu(table).getMenu(), "&Widen");
		assertEquals(width + 20, table.getColumn(1).getWidth());
		choose(columnMenu(table).getMenu(), "&Sort by ISBN");
		assertEquals("isbn", editor.getTable().getSortOrder().get(0).column().id());
	}

	private static MenuItem columnMenu(org.eclipse.swt.widgets.Table table) {
		table.getMenu().notifyListeners(SWT.Show, new Event());
		return Arrays.stream(table.getMenu().getItems()).filter(each -> each.getText().startsWith("Colu&mn")).findFirst()
				.orElseThrow();
	}

	@Test
	void aLineIsDrawnAndMovedAndANodeIsPutElsewhere() throws Exception {
		DiagramEditor editor = DiagramEditor.open(page(), document, document.getRoot(),
				document.getDiagrams().getDiagrams(Library.LIBRARY).get(0));
		DiagramPane pane = editor.getPane();
		Control canvas = pane.getViewer().getControl();
		IStatusLineManager line = editor.getEditorSite().getActionBars().getStatusLineManager();
		settle();
		org.eclipse.emf.ecore.EStructuralFeature author = Library.BOOK.getEStructuralFeature("author");

		// The palette's Author tool, with the arrow keys and Enter, then Tab to the diagram.
		tool(pane, "Author");
		assertEquals("Choose the Book the line starts at. Escape cancels.", status(line));
		node(pane, darwin);
		press(SWT.CR);
		assertTrue(status(line).startsWith("The Author line can't start at Darwin."), status(line));
		node(pane, evolution);
		press(SWT.CR);
		assertEquals("Choose the Writer to connect Evolution to. Escape cancels.", status(line));
		node(pane, darwin);
		press(SWT.CR);
		assertSame(darwin, evolution.eGet(author));
		assertEquals("", status(line));

		pane.selectEdges(pane.getContent().edges().stream().filter(edge -> edge.source() == evolution).toList());
		choose(canvas.getMenu(), "Move &End...");
		assertEquals("Choose the Writer the line's end moves to. Escape cancels.", status(line));
		node(pane, austen);
		press(SWT.CR);
		assertSame(austen, evolution.eGet(author));

		node(pane, darwin);
		Point from = pane.getLocation(darwin).getCopy();
		choose(canvas.getMenu(), "Mo&ve Node...");
		assertTrue(status(line).startsWith("Click where Darwin goes, or move it with the arrow keys"), status(line));
		press(SWT.ARROW_RIGHT);
		press(SWT.ARROW_RIGHT);
		press(SWT.ARROW_DOWN, SWT.SHIFT);
		assertEquals(from.getTranslated(20, 1), pane.getLocation(darwin));
		press(SWT.ESC);
		assertEquals(from, pane.getLocation(darwin), "Escape puts it back");
		assertNull(pane.getPositions().get(pane.getDiagram(), pane.getRoot(), darwin), "and keeps nothing");
		choose(canvas.getMenu(), "Mo&ve Node...");
		press(SWT.ARROW_DOWN);
		press(SWT.CR);
		assertEquals(from.getTranslated(0, 10), pane.getLocation(darwin));
		assertEquals(from.getTranslated(0, 10), pane.getPositions().get(pane.getDiagram(), pane.getRoot(), darwin));
		press(SWT.ARROW_DOWN);
		press(SWT.ARROW_UP);
		assertEquals(from.getTranslated(0, 10), pane.getLocation(darwin), "the arrows go from node to node again");
	}

	/** Goes to a node of the diagram with the arrow keys. */
	private static void node(DiagramPane pane, EObject object) {
		int[] keys = { SWT.ARROW_DOWN, SWT.ARROW_RIGHT, SWT.ARROW_UP, SWT.ARROW_LEFT, SWT.ARROW_DOWN };
		for (int i = 0; i < 60; i++) {
			if (pane.getSelectionProvider().getSelection() instanceof org.eclipse.jface.viewers.IStructuredSelection now
					&& now.toList().equals(List.of(object))
					|| pane.getViewer().getFocusEditPart().getModel() instanceof com.humanfactor.emf.vernacular.edit.diagram.DiagramContent.Node node
							&& node.object() == object) {
				return;
			}
			press(keys[i / 3 % keys.length]);
		}
		fail("no way to the node of " + object);
	}
}
