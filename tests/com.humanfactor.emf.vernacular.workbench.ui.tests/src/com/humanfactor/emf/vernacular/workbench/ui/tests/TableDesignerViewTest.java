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
import static org.junit.jupiter.api.Assertions.assertSame;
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
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.Column;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.TableDesign.Kind;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.TableDesignerView;

/** Arranging the columns of Librarian's tables. */
class TableDesignerViewTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	@TempDir
	static Path mouse;

	private final List<String> logged = new ArrayList<>();
	private final ILogListener log = (status, plugin) -> {
		if (status.getException() != null) {
			logged.add(status.toString());
		}
	};
	private TableDesignerView view;
	private ModelFileEditor editor;

	@BeforeEach
	void showTables() throws Exception {
		Platform.addLogListener(log);
		view = (TableDesignerView) page().showView(TableDesignerView.ID);
		maximize();
	}

	@AfterEach
	void hideTables() {
		page().setEditorAreaVisible(true);
		page().hideView(view);
		settle();
		Platform.removeLogListener(log);
		assertEquals(List.of(), logged);
	}

	private void maximize() {
		page().setEditorAreaVisible(false);
		page().activate(view);
		settle();
	}

	private void openLibrarian() throws Exception {
		editor = open(librarian());
		maximize();
	}

	private void show(String className, Kind kind) {
		view.show((EClass) ApplicationDesign.of(file()).getDescribed().getEClassifier(className), kind);
		settle();
	}

	private VernacularModel file() {
		return (VernacularModel) editor.getDocument().getRoot();
	}

	private ClassTables tables(String className) {
		return file().getTables().stream().filter(each -> className.equals(each.getName())).findFirst().orElse(null);
	}

	private static String name(Column column) {
		return column instanceof FeatureColumn feature ? feature.getFeature() : "label";
	}

	private static List<String> names(List<Column> columns) {
		return columns.stream().map(TableDesignerViewTest::name).toList();
	}

	private List<String> books() {
		return names(tables("Book").getColumns());
	}

	private Column column(String name) {
		return view.getDesign().getColumns().stream().filter(each -> name.equals(name(each))).findFirst().orElseThrow();
	}

	private void select(String name) {
		view.select(column(name));
		settle();
	}

	private void run(String action) {
		view.run(action);
		settle();
	}

	private void undo() {
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		settle();
	}

	private Table table() {
		return (Table) view.getTable();
	}

	/** The headers, as they show from left to right. */
	private List<String> headers() {
		return Arrays.stream(table().getColumnOrder()).mapToObj(each -> table().getColumn(each).getText()).toList();
	}

	private List<String> outline() {
		List<String> lines = new ArrayList<>();
		for (TreeItem item : view.getOutline().getTree().getItems()) {
			lines.add(item.getText());
			for (TreeItem child : item.getItems()) {
				lines.add("  " + child.getText());
			}
		}
		return lines;
	}

	/** Presses a button of the next question, whenever in the next two seconds that is asked. */
	private static void answer(String button) {
		answer(button, 20);
	}

	private static void answer(String button, int tries) {
		Display.getCurrent().timerExec(100, () -> {
			Shell question = Arrays.stream(Display.getCurrent().getShells())
					.filter(each -> each.getText().equals("Shared Columns")).findFirst().orElse(null);
			if (question != null) {
				pressIn(question, button);
			} else if (tries > 0) {
				answer(button, tries - 1);
			}
		});
	}

	/** Waits as long as a header must keep still. */
	private static void still() {
		settle();
		settle();
	}

	@Test
	void saysWhatToOpen() throws Exception {
		assertEquals(TableDesignerView.NO_FILE, view.getNote());
		assertNull(view.getTable());
		openLibrarian();
		assertEquals("Book", view.getDesign().getEClass().getName(), "the first with columns");
		page().closeEditor(editor, false);
		settle();
		assertEquals(TableDesignerView.NO_FILE, view.getNote());
		assertNull(view.getTable());
	}

	@Test
	void showsTheTableAndWhatHasNoColumn() throws Exception {
		openLibrarian();
		assertEquals(5, headers().size());
		assertTrue(headers().contains("ISBN"), headers().toString());
		assertTrue(table().getItemCount() > 0);
		assertTrue(view.getNote().startsWith("Book's own columns."), view.getNote());
		assertEquals(List.of("label", "isbn", "pages", "category", "author", TableDesignerView.NOT_SHOWN, "  title"),
				outline().subList(0, 7));
		assertFalse(editor.isDirty());
	}

	@Test
	void aClickOnAHeaderSelectsItsColumn() throws Exception {
		openLibrarian();
		List<String> before = Arrays.stream(table().getItems()).map(each -> each.getText(0)).toList();
		table().getColumn(2).notifyListeners(SWT.Selection, new Event());
		settle();
		assertEquals("pages", name(view.getColumn()));
		assertFalse(color(1).equals(color(2)), "it is tinted");
		assertEquals(before, Arrays.stream(table().getItems()).map(each -> each.getText(0)).toList(), "it doesn't sort");
		assertSame(view.getColumn(), view.getOutline().getStructuredSelection().getFirstElement());
		assertSame(view.getColumn(), view.getSettings().getForm().getObject());
		assertSame(view.getColumn(),
				((StructuredSelection) view.getSite().getSelectionProvider().getSelection()).getFirstElement());
	}

	/** What is drawn at the right of a cell, where there is no text. */
	private RGB color(int column) {
		Rectangle cell = table().getItem(1).getBounds(column);
		Image image = new Image(table().getDisplay(), 1, 1);
		GC gc = new GC(table());
		gc.copyArea(image, cell.x + cell.width - 4, cell.y + cell.height / 2);
		gc.dispose();
		ImageData data = image.getImageData();
		image.dispose();
		return data.palette.getRGB(data.getPixel(0, 0));
	}

	@Test
	void changesAreCommandsInTheFile() throws Exception {
		openLibrarian();
		select("pages");
		run("Move Left");
		assertEquals(List.of("label", "pages", "isbn", "category", "author"), books());
		assertEquals("ISBN", headers().get(2));
		assertEquals("pages", name(view.getColumn()), "it stays selected");
		run("Delete");
		assertEquals(List.of("label", "isbn", "category", "author"), books());
		assertEquals(4, headers().size());
		assertTrue(outline().contains("  pages"));
		view.getOutline().setSelection(new StructuredSelection(view.getDesign().getUnplaced().stream()
				.filter(each -> each.getName().equals("title")).findFirst().orElseThrow()));
		run("Add");
		assertEquals(List.of("label", "isbn", "title", "category", "author"), books(), "after the one selected");
		for (int i = 0; i < 3; i++) {
			undo();
		}
		assertFalse(editor.isDirty());
		assertEquals(List.of("label", "isbn", "pages", "category", "author"), books());
		assertEquals(5, headers().size());
	}

	@Test
	void aMovedOrWidenedHeaderChangesTheFile() throws Exception {
		openLibrarian();
		Table shown = table();
		shown.setColumnOrder(new int[] { 0, 2, 3, 1, 4 });
		still();
		assertEquals(List.of("label", "pages", "category", "isbn", "author"), books());
		assertEquals("isbn", name(view.getColumn()));
		undo();
		table().setColumnOrder(new int[] { 0, 4, 1, 2, 3 });
		still();
		assertEquals(List.of("label", "author", "isbn", "pages", "category"), books());
		undo();

		Table before = table();
		TableColumn isbn = before.getColumn(1);
		isbn.setWidth(150);
		isbn.setWidth(171);
		still();
		assertEquals(171, column("isbn").getWidth());
		assertSame(before, table(), "it stays as it is");
		assertTrue(outline().contains("isbn, 171 wide"), outline().toString());
		run("Usual Width");
		assertEquals(0, column("isbn").getWidth());
		undo();
		assertEquals(171, table().getColumn(1).getWidth());
		undo();
		assertFalse(editor.isDirty(), "one command, however many steps the drag had");
	}

	@Test
	void aSettingChangesTheTable() throws Exception {
		openLibrarian();
		select("author");
		var form = view.getSettings();
		Control path = form.getFormControl()
				.getValueField(form.getForm().getField((EAttribute) P.getFeatureColumn_Feature())).getControl();
		Text text = path instanceof Text it ? it : all((Composite) path, Text.class).get(0);
		text.setText("author.name");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals("author.name", books().get(4));
		assertEquals(5, headers().size());
		text.setText("author.nam");
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals(4, headers().size(), "the application leaves it out");
		assertTrue(outline().contains("author.nam (mistake)"), outline().toString());
		assertTrue(view.getNote().contains("What has a mistake is only in the outline."), view.getNote());
	}

	@Test
	void aNewColumnWaitsForItsPath() throws Exception {
		openLibrarian();
		select("isbn");
		run("New Column");
		assertEquals(6, tables("Book").getColumns().size());
		assertEquals("(no feature) (mistake)", outline().get(2));
		assertEquals(5, headers().size());
		assertSame(tables("Book").getColumns().get(2), view.getSettings().getForm().getObject());
	}

	@Test
	void theFirstChangeWritesColumnsMadeFromTheModel() throws Exception {
		openLibrarian();
		show("Writer", Kind.TABLE);
		still();
		assertFalse(editor.isDirty(), "the last column fills the table, which isn't a change");
		assertTrue(view.getNote().startsWith("These columns are made from the model."), view.getNote());
		assertNull(view.getSettings().getForm());
		int shown = headers().size();
		Button customize = all(view.getOutline().getControl().getParent().getParent(), Button.class).stream()
				.filter(each -> each.getText().equals("Customize")).findFirst().orElseThrow();
		customize.notifyListeners(SWT.Selection, new Event());
		settle();
		assertEquals(shown, tables("Writer").getColumns().size());
		assertNotNull(view.getSettings().getForm());
		run("Reset to Default");
		assertNull(tables("Writer"));
	}

	@Test
	void asksWhereToChangeASuperclasssColumns() throws Exception {
		editor = open(file("model/shop.vernacular", settings("shop", "<tables name=\"Article\">"
				+ "<columns xsi:type=\"vernacular:FeatureColumn\" feature=\"name\"/>"
				+ "<columns xsi:type=\"vernacular:FeatureColumn\" feature=\"price\"/></tables>"), true));
		maximize();
		show("Book", Kind.TABLE);
		assertTrue(view.getNote().startsWith("These columns are Article's."), view.getNote());
		select("name");
		answer("Cancel");
		run("Move Right");
		assertFalse(editor.isDirty());
		answer("Change Article's Columns");
		run("Move Right");
		assertEquals(List.of("price", "name"), names(tables("Article").getColumns()));
		run("Move Left");
		assertEquals(List.of("name", "price"), names(tables("Article").getColumns()), "it asks once");
		show("Article", Kind.TABLE);
		show("Book", Kind.TABLE);
		answer("Copy to Book");
		select("price");
		run("Delete");
		assertEquals(List.of("name"), names(tables("Book").getColumns()));
		assertEquals(List.of("name", "price"), names(tables("Article").getColumns()));

		run("Reset to Default");
		answer("Cancel");
		table().getColumn(0).setWidth(207);
		still();
		still();
		assertFalse(207 == table().getColumn(0).getWidth(), "a header goes back if the user cancels");
	}

	/** Creates a model of Articles and Books, which are Articles, for a model file beside it. */
	private org.eclipse.core.resources.IFile file(String path, String text, boolean shop) throws Exception {
		file("model/shop.ecore", ecore("shop", "Article",
				"<eStructuralFeatures xsi:type=\"ecore:EAttribute\" name=\"price\" "
						+ "eType=\"ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString\"/>")
				.replace("</ecore:EPackage>", "<eClassifiers xsi:type=\"ecore:EClass\" name=\"Book\" eSuperTypes=\"#//Article\"/>"
						+ "</ecore:EPackage>"));
		return file(path, text);
	}

	@Test
	void theTreeTableOfARoot() throws Exception {
		openLibrarian();
		show("Library", Kind.TREE);
		Tree tree = (Tree) view.getTable();
		assertTrue(tree.getItemCount() > 0);
		run("Move Right");
		assertEquals("label", names(tables("Library").getTreeColumns()).get(1));
		assertEquals(0, tables("Library").getColumns().size());
		((Tree) view.getTable()).getColumn(1).setWidth(99);
		still();
		assertEquals(99, tables("Library").getTreeColumns().get(1).getWidth());
		run("Reset to Default");
		assertTrue(tables("Library") == null || tables("Library").getTreeColumns().isEmpty());
	}

	@Test
	void followsTheEditorsSelection() throws Exception {
		openLibrarian();
		show("Writer", Kind.TABLE);
		page().setEditorAreaVisible(true);
		page().activate(editor);
		settle();
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(tables("Book").getColumns().get(3)));
		settle();
		assertEquals("Book", view.getDesign().getEClass().getName());
		assertEquals("category", name(view.getColumn()));
	}

	// --- dragging

	private static Point in(Rectangle bounds, double across, double down) {
		return new Point(bounds.x + (int) (bounds.width * across), bounds.y + (int) (bounds.height * down));
	}

	private Rectangle header(int index) {
		int x = 0;
		for (int i = 0; i < index; i++) {
			x += table().getColumn(i).getWidth();
		}
		Point at = table().toDisplay(x, 0);
		return new Rectangle(at.x, at.y - table().getHeaderHeight(), table().getColumn(index).getWidth(),
				table().getHeaderHeight());
	}

	private Rectangle inOutline(String text) {
		for (TreeItem item : view.getOutline().getTree().getItems()) {
			for (TreeItem each : item.getText().equals(text) ? new TreeItem[] { item } : item.getItems()) {
				if (each.getText().equals(text)) {
					return Display.getCurrent().map(view.getOutline().getTree(), null, each.getBounds());
				}
			}
		}
		throw new AssertionError(text + " in " + outline());
	}

	private void drag(Point... points) throws Exception {
		page().getWorkbenchWindow().getShell().moveAbove(null);
		settle();
		Mouse.drag(mouse, EditorTestCase::settle, points);
		still();
	}

	@Test
	void aFeatureIsDraggedOntoTheTable() throws Exception {
		openLibrarian();
		Rectangle isbn = header(1);
		drag(in(inOutline("title"), 0.5, 0.5), new Point(isbn.x + isbn.width / 4, isbn.y + isbn.height * 2));
		assertEquals(List.of("label", "title", "isbn", "pages", "category", "author"), books());
		assertEquals("title", name(view.getColumn()));
	}

	@Test
	void columnsAreDraggedInTheOutline() throws Exception {
		openLibrarian();
		drag(in(inOutline("author"), 0.5, 0.5), in(inOutline("isbn"), 0.5, 0.05));
		assertEquals(List.of("label", "author", "isbn", "pages", "category"), books());
		drag(in(inOutline("pages"), 0.5, 0.5), in(inOutline(TableDesignerView.NOT_SHOWN), 0.5, 0.5));
		assertEquals(List.of("label", "author", "isbn", "category"), books(), "dropped on what isn't shown");
	}

	@Test
	void aHeadersEdgeIsDragged() throws Exception {
		openLibrarian();
		Rectangle isbn = header(1);
		int y = isbn.y + isbn.height / 2;
		drag(new Point(isbn.x + isbn.width - 1, y), new Point(isbn.x + isbn.width + 59, y));
		assertEquals(isbn.width + 60, column("isbn").getWidth(), 4);
	}
}
