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

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.FormDesign;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Item;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Kind;
import com.humanfactor.emf.vernacular.workbench.design.DomainPackage;
import com.humanfactor.emf.vernacular.workbench.ui.FormDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;

/** Arranging Librarian's forms and wizards. */
class FormDesignerViewTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	@TempDir
	static Path mouse;

	private final List<String> logged = new ArrayList<>();
	private final ILogListener log = (status, plugin) -> {
		if (status.getException() != null) {
			logged.add(status.toString());
		}
	};
	private FormDesignerView view;
	private ModelFileEditor editor;

	@BeforeEach
	void showForms() throws Exception {
		Platform.addLogListener(log);
		view = (FormDesignerView) page().showView(FormDesignerView.ID);
		maximize(true);
		settle();
	}

	@AfterEach
	void hideForms() {
		page().setEditorAreaVisible(true);
		page().hideView(view);
		settle();
		Platform.removeLogListener(log);
		assertEquals(List.of(), logged);
	}

	/** Gives the view all of the window, or lets the editor show too. */
	private void maximize(boolean all) {
		page().setEditorAreaVisible(!all);
		page().activate(view);
		settle();
	}

	private void openLibrarian() throws Exception {
		editor = open(librarian());
		maximize(true);
		settle();
	}

	private void show(String className, Kind kind) {
		view.show((EClass) application().getDescribed().getEClassifier(className), kind);
		settle();
	}

	private DomainPackage application() {
		return ApplicationDesign.of(file());
	}

	private VernacularModel file() {
		return (VernacularModel) editor.getDocument().getRoot();
	}

	private ClassForms forms(String className) {
		return file().getForms().stream().filter(each -> className.equals(each.getName())).findFirst().orElse(null);
	}

	/** The outline's texts, indented by two spaces for each level. */
	private List<String> outline() {
		List<String> lines = new ArrayList<>();
		for (TreeItem item : view.getOutline().getTree().getItems()) {
			add(item, "", lines);
		}
		return lines;
	}

	private static void add(TreeItem item, String indent, List<String> lines) {
		lines.add(indent + item.getText());
		for (TreeItem child : item.getItems()) {
			add(child, indent + "  ", lines);
		}
	}

	private Item field(String feature) {
		return view.getDesign().getFields().stream().filter(each -> feature.equals(each.getFeature())).findFirst()
				.orElseThrow(() -> new AssertionError(feature));
	}

	private void select(String feature) {
		view.select(field(feature));
		settle();
	}

	private void run(String action) {
		view.run(action);
		settle();
	}

	/** Has the next dialog answered with a button. */
	private static void answer(String button) {
		Display.getCurrent().timerExec(200, () -> {
			for (Shell shell : Display.getCurrent().getShells()) {
				if (shell.getText().equals("Shared Pages")) {
					controls(shell, new ArrayList<>()).stream().filter(Button.class::isInstance).map(Button.class::cast)
							.filter(each -> each.getText().replace("&", "").equals(button)).findFirst()
							.orElseThrow(() -> new AssertionError(button)).notifyListeners(SWT.Selection, new Event());
				}
			}
		});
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

	private void press(String text) {
		Button button = controls(page().getWorkbenchWindow().getShell(), new ArrayList<>()).stream()
				.filter(Button.class::isInstance).map(Button.class::cast)
				.filter(each -> each.isVisible() && each.getText().equals(text)).findFirst()
				.orElseThrow(() -> new AssertionError(text));
		assertTrue(button.isEnabled(), text);
		button.notifyListeners(SWT.Selection, new Event());
		settle();
	}

	private List<String> labels() {
		return controls((Composite) view.getForm().getControl(), new ArrayList<>()).stream()
				.map(each -> each instanceof Label label ? label.getText()
						: each instanceof Group group ? "[" + group.getText() + "]" : null)
				.filter(each -> each != null && !each.isEmpty()).toList();
	}

	private List<String> tabs() {
		return Arrays.stream(view.getForm().getTabFolder().getItems()).map(TabItem::getText).toList();
	}

	/**
	 * Clicks the middle of a place on the display, as a mouse does, so whatever is
	 * there gets it. GTK leaves out where a posted click was, so that is filled in.
	 */
	private void click(Rectangle at) {
		Display display = Display.getCurrent();
		Listener where = e -> {
			Point pointer = ((Control) e.widget).toControl(display.getCursorLocation());
			e.x = pointer.x;
			e.y = pointer.y;
		};
		display.addFilter(SWT.MouseDown, where);
		Event event = new Event();
		event.type = SWT.MouseMove;
		event.x = at.x + at.width / 2;
		event.y = at.y + at.height / 2;
		display.post(event);
		settle();
		event.type = SWT.MouseDown;
		event.button = 1;
		display.post(event);
		event.type = SWT.MouseUp;
		display.post(event);
		settle();
		display.removeFilter(SWT.MouseDown, where);
	}

	@Test
	void saysWhatToOpen() throws Exception {
		assertEquals(FormDesignerView.NO_FILE, view.getNote());
		openLibrarian();
		assertEquals("Writer", view.getDesign().getEClass().getName(), "the first with pages");
		page().closeEditor(editor, false);
		settle();
		assertEquals(FormDesignerView.NO_FILE, view.getNote());
		assertNull(view.getForm());
	}

	@Test
	void drawsEverythingWithItsConditions() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		assertEquals("Book's own wizard.", view.getNote());
		assertEquals(List.of("Book", "  title", "  isbn", "Details", "  Catalog", "    pages", "    category", "  Author",
				"    author", "    author.bookCount, \"Books by them\" [when author]"),
				outline().subList(0, 10));
		assertEquals(List.of("Book", "Details"), tabs());
		assertTrue(labels().contains("Books by them [when author]:"), labels().toString());
		assertTrue(labels().contains("[Catalog]"), labels().toString());
		view.setTrying(true);
		settle();
		assertFalse(labels().toString().contains("[when"), labels().toString());
	}

	@Test
	void aClickSelectsWhatIsDrawnThere() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		assertTrue(view.getItem().isPage());
		click(view.getBounds(field("isbn")));
		assertEquals(field("isbn"), view.getItem());
		assertEquals(view.getItem(), view.getOutline().getStructuredSelection().getFirstElement());
		assertEquals("", ((Text) view.getForm().getValueField(view.getForm().getForm().getFields().get(0)).getControl())
				.getSelectionText(), "nothing is typed into");

		select("pages");
		assertEquals(1, view.getForm().getTabFolder().getSelectionIndex(), "its page shows");
		click(view.getBounds(field("category")));
		assertEquals(field("category"), view.getItem());
		assertEquals(P.getField(), view.getSettings().getForm().getObject().eClass());
		assertEquals(view.getItem().setting(),
				((StructuredSelection) view.getSite().getSelectionProvider().getSelection()).getFirstElement());
	}

	@Test
	void changesAreCommandsInTheFile() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		select("isbn");
		run("Move Up");
		assertTrue(editor.isDirty());
		assertEquals(List.of("isbn", "title"), forms("Book").getWizard().get(0).getFeatures());
		assertEquals("isbn", view.getItem().getFeature(), "it stays selected");
		assertTrue(labels().get(1).startsWith("ISBN"), labels().toString());

		run("New Section");
		assertTrue(view.getNote().endsWith("What is empty or has a mistake is only in the outline."), view.getNote());
		Item section = view.getItem();
		select("title");
		view.cut();
		view.select(section);
		run("Paste");
		assertEquals(List.of("Book", "  isbn", "  New Section", "    title"), outline().subList(0, 4));
		assertEquals("Book's own wizard.", view.getNote());
		assertTrue(labels().contains("[New Section]"), labels().toString());
		for (int i = 0; i < 3; i++) {
			editor.getDocument().getEditingDomain().getCommandStack().undo();
		}
		settle();
		assertFalse(editor.isDirty());
		assertEquals(List.of("Book", "  title", "  isbn"), outline().subList(0, 3));
	}

	@Test
	void aSettingChangesTheForm() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		select("isbn");
		assertNull(view.getSettings().getForm(), "the page only lists it");
		press("Customize");
		var form = view.getSettings();
		Text label = (Text) form.getFormControl().getValueField(form.getForm().getField((EAttribute) P.getField_Label()))
				.getControl();
		label.setText("Number");
		label.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertTrue(labels().stream().anyMatch(each -> each.startsWith("Number")), labels().toString());
		assertEquals(form, view.getSettings());
		assertFalse(label.isDisposed(), "the settings stay as they were");
		assertTrue(outline().contains("    isbn, \"Number\""), outline().toString());
	}

	@Test
	void asksWhereToChangeSharedPages() throws Exception {
		openLibrarian();
		show("Book", Kind.FORM);
		assertEquals("These pages are the class's wizard's.", view.getNote());
		select("isbn");
		answer("Cancel");
		run("Move Up");
		assertFalse(editor.isDirty());

		answer("Change Book's Wizard");
		run("Move Up");
		assertEquals(List.of("isbn", "title"), forms("Book").getWizard().get(0).getFeatures());
		assertEquals(0, forms("Book").getForm().size());
		run("Move Down");
		assertEquals(List.of("title", "isbn"), forms("Book").getWizard().get(0).getFeatures(), "it asks once");

		show("Writer", Kind.FORM);
		show("Book", Kind.FORM);
		view.select(view.getDesign().getPages().get(0));
		answer("Give the Form Its Own");
		run("Delete");
		assertEquals(1, forms("Book").getForm().size());
		assertEquals(2, forms("Book").getWizard().size());
		run("Reset to Default");
		assertEquals(0, forms("Book").getForm().size());
		assertEquals("These pages are the class's wizard's.", view.getNote());
	}

	@Test
	void aFeatureNotPlacedIsAdded() throws Exception {
		openLibrarian();
		show("Library", Kind.FORM);
		assertTrue(view.getNote().startsWith("These pages are made from the model."), view.getNote());
		show("Book", Kind.WIZARD);
		select("isbn");
		run("Delete");
		int unplaced = outline().indexOf(FormDesignerView.NOT_PLACED);
		assertTrue(outline().subList(unplaced, outline().size()).contains("  isbn"), outline().toString());
		select("title");
		view.getOutline().setSelection(new StructuredSelection(view.getDesign().getUnplaced().stream()
				.filter(each -> each.getName().equals("isbn")).findFirst().orElseThrow()));
		press("Add");
		assertEquals(List.of("title", "isbn"), forms("Book").getWizard().get(0).getFeatures());
	}

	@Test
	void followsWhatIsSelectedInTheEditor() throws Exception {
		openLibrarian();
		maximize(false);
		page().activate(editor);
		settle();
		var catalog = forms("Book").getWizard().get(1).getSections().get(0);
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(catalog));
		settle();
		assertEquals("Book", view.getDesign().getEClass().getName());
		assertEquals(Kind.WIZARD, view.getDesign().getKind());
		show("Book", Kind.FORM);
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(catalog.getFields().get(1)));
		settle();
		assertEquals(Kind.FORM, view.getDesign().getKind(), "the form shows these pages too");
		assertEquals("category", view.getItem().getFeature());
		show("Writer", Kind.WIZARD);
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(catalog.getFields().get(0)));
		settle();
		assertEquals(Kind.WIZARD, view.getDesign().getKind());
		assertEquals("pages", view.getItem().getFeature());
		assertNotNull(view.getSettings().getForm());
	}

	/** A point of what is drawn, as parts of its width and height. */
	private static Point in(Rectangle bounds, double across, double down) {
		return new Point(bounds.x + (int) (bounds.width * across), bounds.y + (int) (bounds.height * down));
	}

	private Rectangle inOutline(String text) {
		Tree tree = view.getOutline().getTree();
		return Display.getCurrent().map(tree, null, find(tree.getItems(), text).getBounds());
	}

	private static TreeItem find(TreeItem[] items, String text) {
		for (TreeItem item : items) {
			TreeItem found = item.getText().equals(text) ? item : find(item.getItems(), text);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/** Drags in the window, once it is above others: the mouse goes to whichever window is on top. */
	private void drag(Point... points) throws Exception {
		page().getWorkbenchWindow().getShell().moveAbove(null);
		settle();
		Mouse.drag(mouse, EditorTestCase::settle, points);
	}

	@Test
	void fieldsAreDraggedOnTheForm() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		drag(in(view.getBounds(field("isbn")), 0.5, 0.5), in(view.getBounds(field("title")), 0.6, 0.3));
		assertEquals(List.of("isbn", "title"), forms("Book").getWizard().get(0).getFeatures(), "over text boxes");
		assertEquals("isbn", view.getItem().getFeature());

		// Staying on a tab shows its page.
		TabFolder tabs = view.getForm().getTabFolder();
		Rectangle details = Display.getCurrent().map(tabs, null, tabs.getItem(1).getBounds());
		view.select(field("category"));
		settle();
		Point besideCategory = in(view.getBounds(field("category")), 0.2, 0.5);
		select("title");
		drag(in(view.getBounds(field("title")), 0.1, 0.5), in(details, 0.5, 0.5), besideCategory);
		assertEquals(List.of("Book", "  isbn", "Details", "  Catalog", "    pages", "    title", "    category"),
				outline().subList(0, 7));

		editor.getDocument().getEditingDomain().getCommandStack().undo();
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		settle();
		assertFalse(editor.isDirty(), "each drop is one command");
	}

	@Test
	void sectionsAndFeaturesAreDragged() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		select("author");
		Item catalog = FormDesign.getChildren(view.getDesign().getPages().get(1)).get(0);
		Item author = FormDesign.getChildren(view.getDesign().getPages().get(1)).get(1);
		Rectangle title = view.getBounds(author);
		drag(new Point(title.x + title.width / 2, title.y + 4), in(view.getBounds(catalog), 0.5, 0.2));
		assertEquals(author, FormDesign.getChildren(view.getDesign().getPages().get(1)).get(0));

		select("isbn");
		run("Delete");
		drag(in(inOutline("isbn"), 0.5, 0.5), in(view.getBounds(field("title")), 0.5, 0.8));
		assertEquals(List.of("title", "isbn"), forms("Book").getWizard().get(0).getFeatures());
	}

	@Test
	void theOutlineIsDraggedToo() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		drag(in(inOutline("isbn"), 0.5, 0.5), in(inOutline("title"), 0.5, 0.05));
		assertEquals(List.of("isbn", "title"), forms("Book").getWizard().get(0).getFeatures());
		drag(in(inOutline("Details"), 0.5, 0.5), in(inOutline("Book"), 0.5, 0.05));
		assertEquals("Details", forms("Book").getWizard().get(0).getTitle());
		select("pages");
		run("Delete");
		drag(in(inOutline("isbn"), 0.5, 0.5), in(inOutline(FormDesignerView.NOT_PLACED), 0.5, 0.5));
		assertEquals(List.of("title"), forms("Book").getWizard().get(1).getFeatures(), "it is taken off");
	}

	@Test
	void whatDoesNotFitIsNotDropped() throws Exception {
		openLibrarian();
		show("Book", Kind.WIZARD);
		Rectangle isbn = view.getBounds(field("isbn"));
		drag(in(isbn, 0.5, 0.5), in(isbn, 0.7, 0.6));
		drag(in(isbn, 0.5, 0.5), in(Display.getCurrent().map(view.getSettings().getControl(), null,
				view.getSettings().getControl().getClientArea()), 0.5, 0.5));
		assertFalse(editor.isDirty());
	}
}
