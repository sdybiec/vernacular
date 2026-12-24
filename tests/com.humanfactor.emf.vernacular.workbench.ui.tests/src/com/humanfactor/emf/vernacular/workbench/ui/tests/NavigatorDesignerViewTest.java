/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassifiedPartitions;
import com.humanfactor.emf.vernacular.model.FixedSizePartitions;
import com.humanfactor.emf.vernacular.model.NavigatorTab;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Place;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.NavigatorDesignerView;

/** Arranging Librarian's navigator. */
class NavigatorDesignerViewTest extends EditorTestCase {

	@TempDir
	static Path mouse;

	private final List<String> logged = new ArrayList<>();
	private final ILogListener log = (status, plugin) -> {
		if (status.getException() != null) {
			logged.add(status.toString());
		}
	};
	private NavigatorDesignerView view;
	private ModelFileEditor editor;

	@BeforeEach
	void showNavigator() throws Exception {
		Platform.addLogListener(log);
		view = (NavigatorDesignerView) page().showView(NavigatorDesignerView.ID);
		page().setEditorAreaVisible(false);
		settle();
	}

	@AfterEach
	void hideNavigator() {
		page().setEditorAreaVisible(true);
		page().hideView(view);
		settle();
		Platform.removeLogListener(log);
		assertEquals(List.of(), logged);
	}

	private void openLibrarian() throws Exception {
		editor = open(librarian());
		page().setEditorAreaVisible(false);
		page().activate(view);
		settle();
	}

	private VernacularModel file() {
		return (VernacularModel) editor.getDocument().getRoot();
	}

	private ClassNavigation navigation(String className) {
		return file().getNavigation().stream().filter(each -> className.equals(each.getName())).findFirst().orElse(null);
	}

	/** The library's tabs in the file, each its title and its lists. */
	private List<String> tabs() {
		return navigation("Library").getTabs().stream().map(tab -> tab.getTitle() + tab.getReferences()).toList();
	}

	private EReference list(String name) {
		return (EReference) view.getDesign().getRoot().getEStructuralFeature(name);
	}

	/** What the tree shows of the tabs and lists. */
	private List<String> tree() {
		List<String> lines = new ArrayList<>();
		for (TreeItem tab : view.getViewer().getTree().getItems()) {
			lines.add(tab.getText());
			for (TreeItem list : tab.getItems()) {
				if (list.getData() instanceof Place) {
					lines.add("  " + list.getText());
				}
			}
		}
		return lines;
	}

	private void select(Object element) {
		view.getViewer().setSelection(new StructuredSelection(element), true);
		settle();
	}

	private EObject first(String className) {
		EObject root = view.getPreview().getRoot();
		for (var all = root.eAllContents(); all.hasNext();) {
			EObject object = all.next();
			if (object.eClass().getName().equals(className)) {
				return object;
			}
		}
		throw new AssertionError(className);
	}

	private void run(String action) {
		view.run(action);
		settle();
	}

	private void undo() {
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		settle();
	}

	private static List<Control> controls(Composite parent, List<Control> found) {
		for (Control child : parent.getChildren()) {
			found.add(child);
			if (child instanceof Composite composite) {
				controls(composite, found);
			}
		}
		return found;
	}

	/** The control after a label among the settings that show. */
	private Control setting(String label) {
		List<Control> all = controls((Composite) view.getSettings(), new ArrayList<>());
		for (int i = 0; i < all.size() - 1; i++) {
			if (all.get(i) instanceof Label each && each.isVisible() && each.getText().equals(label)) {
				Control found = all.get(i + 1);
				// A text with a button beside it is in a composite with that.
				return found instanceof Composite both && both.getChildren().length == 2
						&& both.getChildren()[0] instanceof Text text ? text : found;
			}
		}
		throw new AssertionError(label + " in " + all.stream().filter(Label.class::isInstance).map(each -> ((Label) each).getText()).toList());
	}

	private void choose(String label, int index) {
		Combo combo = (Combo) setting(label);
		assertTrue(combo.isEnabled(), label);
		combo.select(index);
		combo.notifyListeners(SWT.Selection, new Event());
		settle();
	}

	private void type(Text text, String value) {
		assertTrue(text.isEnabled());
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	private void press(String button) {
		controls((Composite) view.getSettings(), new ArrayList<>()).stream().filter(Button.class::isInstance)
				.map(Button.class::cast).filter(each -> each.getText().equals(button) && each.isEnabled()).findFirst()
				.orElseThrow(() -> new AssertionError(button)).notifyListeners(SWT.Selection, new Event());
		settle();
	}

	private String shownNote() {
		return ((Label) controls((Composite) view.getSettings(), new ArrayList<>()).stream()
				.filter(Label.class::isInstance).findFirst().orElseThrow()).getText();
	}

	private TreeItem item(Object element) {
		view.getViewer().reveal(element);
		return find(view.getViewer().getTree().getItems(), element);
	}

	private static TreeItem find(TreeItem[] items, Object element) {
		for (TreeItem item : items) {
			TreeItem found = element.equals(item.getData()) ? item : find(item.getItems(), element);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private boolean isGray(Object element) {
		return !item(element).getForeground(0).equals(view.getViewer().getTree().getForeground());
	}

	@Test
	void saysThatNoFileIsOpen() {
		assertEquals(NavigatorDesignerView.NO_FILE, view.getNote());
	}

	@Test
	void showsTheNavigatorAndItsSettings() throws Exception {
		openLibrarian();
		assertEquals(List.of("People", "  Writers", "Holdings", "  Books"), tree());
		assertTrue(view.getNote().startsWith("Library's own tabs."), view.getNote());

		select(new Place(0));
		assertEquals("People", ((Text) setting("Title")).getText());
		assertTrue(((Combo) setting("On every tab")).isEnabled());
		type((Text) setting("Title"), "Staff");
		assertEquals("Staff[writers]", tabs().get(0));
		undo();
		assertEquals("People", ((Text) setting("Title")).getText());
		assertFalse(editor.isDirty());

		EObject book = first("Book");
		select(book);
		assertEquals("Book", ((Combo) setting("Class")).getText());
		assertEquals("title", ((Text) setting("Order")).getText());
	}

	@Test
	void tabsAreArranged() throws Exception {
		openLibrarian();
		select(new Place(0));
		run("New Tab");
		assertEquals(List.of("People", "  Writers", "New Tab  (empty)", "Holdings", "  Books"), tree());
		assertEquals(new Place(1), view.getViewer().getStructuredSelection().getFirstElement());
		select(new Place(2, list("books")));
		run("Cut");
		select(new Place(1));
		run("Paste");
		assertEquals(List.of("People[writers]", "New Tab[books]"), tabs());
		assertEquals(new Place(1, list("books")), view.getViewer().getStructuredSelection().getFirstElement());
		select(new Place(1));
		run("Move Up");
		assertEquals(List.of("New Tab[books]", "People[writers]"), tabs());
		run("Delete");
		assertEquals(List.of("People[writers]"), tabs());
		assertEquals(List.of("People", "  Writers", NavigatorDesignerView.NOT_IN_A_TAB, "  Books"), tree());
		assertTrue(isGray(new Place(NavigatorDesign.NO_TAB)));
		assertTrue(isGray(new Place(NavigatorDesign.NO_TAB, list("books"))));
		assertFalse(isGray(new Place(0, list("writers"))));

		run("Reset to Default");
		assertEquals(List.of("Writers", "  Writers", "Books", "  Books"), tree());
		assertTrue(view.getNote().startsWith("There is a tab for each of Library's lists."), view.getNote());
		for (int i = 0; i < 5; i++) {
			undo();
		}
		assertFalse(editor.isDirty(), "each was one command");
		assertEquals(List.of("People", "  Writers", "Holdings", "  Books"), tree());
	}

	@Test
	void aTabIsNamedWhereItIs() throws Exception {
		openLibrarian();
		select(new Place(1));
		run("Rename");
		Text text = Arrays.stream(view.getViewer().getTree().getChildren()).filter(Text.class::isInstance)
				.map(Text.class::cast).findFirst().orElseThrow();
		assertEquals("Holdings", text.getText());
		text.setText("Shelves");
		Event enter = new Event();
		enter.detail = SWT.TRAVERSE_RETURN;
		text.notifyListeners(SWT.Traverse, enter);
		settle();
		assertTrue(text.isDisposed());
		assertEquals("Shelves[books]", tabs().get(1));

		run("Rename");
		text = Arrays.stream(view.getViewer().getTree().getChildren()).filter(Text.class::isInstance)
				.map(Text.class::cast).findFirst().orElseThrow();
		text.setText("Something");
		Event escape = new Event();
		escape.detail = SWT.TRAVERSE_ESCAPE;
		text.notifyListeners(SWT.Traverse, escape);
		settle();
		assertEquals("Shelves[books]", tabs().get(1));
	}

	@Test
	void aListIsArrangedFromAnObjectInIt() throws Exception {
		openLibrarian();
		select(first("Book"));
		choose("Partitions", 2);
		assertEquals(NavigatorDesign.USUAL_SIZE,
				((FixedSizePartitions) navigation("Library").getFeatures().get(0).getPartitioning()).getSize());
		assertEquals("100", ((Text) setting("By")).getText());
		type((Text) setting("By"), "2");
		assertEquals(2, ((FixedSizePartitions) navigation("Library").getFeatures().get(0).getPartitioning()).getSize());
		type((Text) setting("By"), "many");
		assertEquals("2", ((Text) setting("By")).getText(), "it isn't a number");
		choose("Partitions", 3);
		assertEquals("firstLetter",
				((ClassifiedPartitions) navigation("Library").getFeatures().get(0).getPartitioning()).getClassifier());

		type((Text) setting("Order"), "title descending");
		assertEquals("title descending", navigation("Library").getFeatures().get(0).getOrder());
		type((Text) setting("Label"), "Titles ({books#})");
		assertTrue(tree().get(3).startsWith("  Titles ("), tree().toString());
		choose("Group", 2);
		assertEquals("  Books  (no group)", tree().get(3));
		assertFalse(setting("Label").isEnabled());
	}

	@Test
	void whatTheApplicationLeavesOutIsGrayAndCanBeBroughtBack() throws Exception {
		openLibrarian();
		EObject book = first("Book");
		select(book);
		assertFalse(isGray(book));
		choose("Hidden", 1);
		assertEquals(true, navigation("Book").getHidden());
		assertTrue(isGray(book));
		assertTrue(item(book).getText().endsWith("  (hidden)"));
		assertFalse(isGray(new Place(1, list("books"))), "its group still shows");
		assertEquals("The application leaves this out. Book is hidden.", shownNote());
		assertEquals("Book is hidden.",
				((CellLabelProvider) view.getViewer().getLabelProvider()).getToolTipText(book));

		select(new Place(1));
		choose("Hide empty groups", 1);
		assertTrue(isGray(new Place(1, list("books"))));
		undo();

		select(book);
		choose("Hidden", 0);
		assertNull(navigation("Book").getHidden());
		assertFalse(isGray(book));
		assertFalse(item(book).getText().contains("hidden"));
	}

	@Test
	void filtersAreAddedAndShowWhatTheyHide() throws Exception {
		openLibrarian();
		EObject writer = first("Writer");
		select(writer);
		press("New");
		assertEquals("New Filter", navigation("Writer").getFilters().get(0).getName());
		type((Text) setting("Condition *:"), "name");
		Button on = (Button) controls((Composite) view.getSettings(), new ArrayList<>()).stream()
				.filter(each -> each instanceof Button button && (button.getStyle() & SWT.CHECK) != 0 && each.isVisible())
				.findFirst().orElseThrow();
		on.setSelection(true);
		on.notifyListeners(SWT.Selection, new Event());
		settle();
		assertTrue(navigation("Writer").getFilters().get(0).isOn());
		assertTrue(isGray(writer));
		assertEquals("The application leaves this out. The filter New Filter is on.", shownNote());
		press("Delete");
		assertNull(navigation("Writer"));
		assertFalse(isGray(writer));
	}

	@Test
	void followsTheEditor() throws Exception {
		openLibrarian();
		page().setEditorAreaVisible(true);
		page().activate(editor);
		NavigatorTab holdings = navigation("Library").getTabs().get(1);
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(holdings));
		settle();
		assertEquals(new Place(1), view.getViewer().getStructuredSelection().getFirstElement());
		editor.getSite().getSelectionProvider()
				.setSelection(new StructuredSelection(navigation("Book").getFilters().get(0)));
		settle();
		assertEquals("Book", ((EObject) view.getViewer().getStructuredSelection().getFirstElement()).eClass().getName());
		assertEquals("Hide Books Without an Author", ((org.eclipse.swt.widgets.List) setting("Filters")).getSelection()[0]);
	}

	@Test
	void aDocumentCanBeShown() throws Exception {
		openLibrarian();
		EClass library = view.getPreview().getRoot().eClass();
		IFile document = file("mine.xmi", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<l:Library xmi:version=\"2.0\""
				+ " xmlns:xmi=\"http://www.omg.org/XMI\" xmlns:l=\"" + library.getEPackage().getNsURI()
				+ "\"><writers name=\"Ann\"/></l:Library>");
		view.showDocument(org.eclipse.emf.common.util.URI.createFileURI(document.getLocation().toOSString()));
		settle();
		assertEquals(List.of("People", "  Writers", "Holdings", "  Books"), tree(), "an empty list too");
		assertNotNull(item(first("Writer")));
		view.showDocument(org.eclipse.emf.common.util.URI.createFileURI("/nowhere.xmi"));
		assertTrue(view.getNote().startsWith("nowhere.xmi can't be shown."), view.getNote());
	}

	// --- dragging

	private static Point in(Rectangle bounds, double across, double down) {
		return new Point(bounds.x + (int) (bounds.width * across), bounds.y + (int) (bounds.height * down));
	}

	private Rectangle inTree(Object element) {
		Tree tree = view.getViewer().getTree();
		return Display.getCurrent().map(tree, null, item(element).getBounds());
	}

	private void drag(Point... points) throws Exception {
		page().getWorkbenchWindow().getShell().moveAbove(null);
		settle();
		Mouse.drag(mouse, EditorTestCase::settle, points);
	}

	@Test
	void listsAndTabsAreDragged() throws Exception {
		openLibrarian();
		view.getViewer().collapseAll();
		view.getViewer().expandToLevel(2);
		settle();
		drag(in(inTree(new Place(0, list("writers"))), 0.5, 0.5), in(inTree(new Place(1)), 0.5, 0.5));
		assertEquals(List.of("Holdings[books, writers]"), tabs());
		drag(in(inTree(new Place(0, list("writers"))), 0.5, 0.5), in(inTree(new Place(0, list("books"))), 0.5, 0.05));
		assertEquals(List.of("Holdings[writers, books]"), tabs());
		undo();
		undo();
		drag(in(inTree(new Place(1)), 0.5, 0.5), in(inTree(new Place(0)), 0.5, 0.05));
		assertEquals(List.of("Holdings[books]", "People[writers]"), tabs());
		undo();
		assertFalse(editor.isDirty(), "each drop is one command");
	}
}
