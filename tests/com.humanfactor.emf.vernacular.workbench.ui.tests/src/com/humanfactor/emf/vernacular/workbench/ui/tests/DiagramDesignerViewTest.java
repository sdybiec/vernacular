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
import java.util.List;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.Platform;
import org.eclipse.draw2d.IFigure;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.palette.PaletteContainer;
import org.eclipse.gef.palette.PaletteEntry;
import org.eclipse.gef.palette.ToolEntry;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.diagram.ui.DiagramPane;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.NodeShape;
import com.humanfactor.emf.vernacular.model.DiagramLayout;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.NodeSettings;
import com.humanfactor.emf.vernacular.model.StyleSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage.Literals;
import com.humanfactor.emf.vernacular.workbench.DiagramDesign.Choice;
import com.humanfactor.emf.vernacular.workbench.ui.DiagramDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.IconDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;

/** Arranging Librarian's diagram where it is drawn. */
class DiagramDesignerViewTest extends EditorTestCase {

	@TempDir
	static Path mouse;

	private final List<String> logged = new ArrayList<>();
	private final ILogListener log = (status, plugin) -> {
		if (status.getException() != null) {
			logged.add(status.toString());
		}
	};
	private DiagramDesignerView view;
	private ModelFileEditor editor;

	@BeforeEach
	void showDiagrams() throws Exception {
		Platform.addLogListener(log);
		view = (DiagramDesignerView) page().showView(DiagramDesignerView.ID);
		maximize();
	}

	@AfterEach
	void hideDiagrams() {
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

	private VernacularModel file() {
		return (VernacularModel) editor.getDocument().getRoot();
	}

	private DiagramSettings diagram() {
		return file().getDiagrams().get(0).getDiagrams().get(0);
	}

	private NodeSettings node(String path) {
		return diagram().getNodes().stream().filter(each -> path.equals(each.getPath())).findFirst().orElseThrow();
	}

	private void select(EObject part) {
		view.selectPart(part);
		settle();
	}

	private void run(String action) {
		view.run(action);
		settle();
	}

	/** Changes a setting, as its form does. */
	private void set(EObject part, EStructuralFeature setting, Object value) {
		EditingDomain domain = editor.getDocument().getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, part, setting, value));
		settle();
	}

	private void undo() {
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		settle();
	}

	private List<String> outline() {
		List<String> lines = new ArrayList<>();
		add(view.getOutline().getTree().getItems(), "", lines);
		return lines;
	}

	private static void add(TreeItem[] items, String indent, List<String> lines) {
		for (TreeItem item : items) {
			lines.add(indent + item.getText());
			add(item.getItems(), indent + "  ", lines);
		}
	}

	private void choose(String text) {
		Choice choice = view.getDesign().getChoices().stream().filter(each -> each.toString().contains(text)).findFirst()
				.orElseThrow();
		view.getOutline().setSelection(new StructuredSelection(choice));
		settle();
	}

	private List<DiagramContent.Node> shown(String path) {
		return view.getPane().getContent().nodes().stream()
				.filter(each -> each.definition().path().toString().equals(path)).toList();
	}

	/** What is selected on the diagram. */
	private List<Object> figures() {
		return view.getPane().getViewer().getSelectedEditParts().stream().map(EditPart::getModel).map(Object.class::cast).toList();
	}

	/** Clicks on a figure with a real mouse, scrolled to if need be. */
	private void click(DiagramContent.Node node) throws Exception {
		var viewer = view.getPane().getViewer();
		viewer.reveal((EditPart) viewer.getEditPartRegistry().get(node));
		page().getWorkbenchWindow().getShell().moveAbove(null);
		settle();
		settle();
		IFigure figure = view.getPane().getFigure(node.object());
		Rectangle bounds = figure.getBounds().getCopy();
		figure.translateToAbsolute(bounds);
		Mouse.drag(mouse, EditorTestCase::settle,
				viewer.getControl().toDisplay(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2));
		settle();
	}

	@Test
	void saysWhatToOpen() throws Exception {
		assertEquals(DiagramDesignerView.NO_FILE, view.getNote());
		assertNull(view.getPane());
		openLibrarian();
		assertNotNull(view.getPane());
		page().closeEditor(editor, false);
		settle();
		assertEquals(DiagramDesignerView.NO_FILE, view.getNote());
		assertNull(view.getPane());
	}

	@Test
	void showsTheDiagramAndWhatIsNotOnIt() throws Exception {
		openLibrarian();
		assertFalse(shown("writers").isEmpty());
		assertFalse(shown("books").isEmpty());
		assertFalse(view.getPane().getContent().edges().isEmpty());
		assertEquals(List.of("Writers and books", "  writers", "  books", "    when no author", "  Book.author"), outline(),
				"there is nothing else to show");
		assertSame(diagram(), view.getSelected());
		assertSame(diagram(), view.getSettings().getForm().getObject());
		assertTrue(view.getNote().startsWith("Any Library can be opened as this diagram."), view.getNote());
		assertFalse(editor.isDirty());
	}

	@Test
	void aClickOnAFigureSelectsWhatDeclaresIt() throws Exception {
		openLibrarian();
		assertTrue(shown("writers").size() > 1);
		click(shown("writers").get(1));
		assertSame(node("writers"), view.getSelected());
		assertEquals(List.copyOf(shown("writers")), figures(), "every figure of that kind");
		assertSame(node("writers"), view.getSettings().getForm().getObject());
		assertSame(node("writers"), view.getOutline().getStructuredSelection().getFirstElement());
		assertSame(node("writers"),
				((StructuredSelection) view.getSite().getSelectionProvider().getSelection()).getFirstElement());
		click(shown("writers").get(1));
		assertSame(node("writers"), view.getSelected());
		assertTrue(all(view.getPane().getControl(), Text.class).isEmpty(), "a second click doesn't rename the object");
		click(shown("books").get(0));
		assertSame(node("books"), view.getSelected());
		assertFalse(editor.isDirty());
	}

	@Test
	void movingAFigureChangesNothingInTheFile() throws Exception {
		openLibrarian();
		EObject writer = shown("writers").get(0).object();
		view.getPane().move(writer, new org.eclipse.draw2d.geometry.Point(300, 200));
		settle();
		assertFalse(editor.isDirty());
		select(node("books"));
		run("Move Up");
		assertEquals(new org.eclipse.draw2d.geometry.Point(300, 200), view.getPane().getLocation(writer), "it stays there");
	}

	@Test
	void aSettingChangesEveryFigure() throws Exception {
		openLibrarian();
		var pane = view.getPane();
		select(node("writers"));
		set(node("writers"), Literals.NODE_SETTINGS__SHAPE, com.humanfactor.emf.vernacular.model.NodeShape.ROUNDED);
		assertSame(pane, view.getPane(), "it isn't laid out again");
		for (DiagramContent.Node each : shown("writers")) {
			assertEquals(NodeShape.ROUNDED, view.getPane().getFigure(each.object()).getShape());
		}
		assertSame(node("writers"), view.getSelected());
		assertEquals(List.copyOf(shown("writers")), figures());
		set(diagram(), Literals.DIAGRAM_SETTINGS__LAYOUT, DiagramLayout.GRID);
		assertEquals(com.humanfactor.emf.vernacular.edit.diagram.DiagramLayout.GRID, view.getPane().getDiagram().layout());
	}

	@Test
	void changesAreCommandsInTheFile() throws Exception {
		openLibrarian();
		select(node("books"));
		run("Move Up");
		assertEquals("books", diagram().getNodes().get(0).getPath());
		assertSame(node("books"), view.getSelected(), "it stays selected");
		undo();
		assertFalse(editor.isDirty());

		select(node("writers"));
		run("Delete");
		assertTrue(diagram().getEdges().isEmpty(), "the line needs it");
		assertTrue(view.getPane().getContent().edges().isEmpty());
		assertTrue(shown("writers").isEmpty());
		assertEquals(List.of("Writers and books", "  books", "    when no author", DiagramDesignerView.NOT_SHOWN, "  writers"),
				outline());
		choose("writers");
		run("Add");
		assertSame(node("writers"), view.getSelected());
		assertFalse(shown("writers").isEmpty());
		assertTrue(outline().contains("  Book.author"), outline().toString());
		undo();
		undo();
		assertEquals(1, diagram().getEdges().size());
		assertFalse(view.getPane().getContent().edges().isEmpty());
	}

	@Test
	void aLineIsAddedFromWhatIsNotShown() throws Exception {
		openLibrarian();
		select(diagram().getEdges().get(0));
		assertEquals(List.copyOf(view.getPane().getContent().edges()), figures());
		run("Delete");
		choose("name: author");
		run("Add");
		assertEquals("author", diagram().getEdges().get(0).getReference());
		assertFalse(view.getPane().getContent().edges().isEmpty());
	}

	@Test
	void aNewStyleIsComposedWithTheObjectsThatMeetIt() throws Exception {
		openLibrarian();
		select(node("books"));
		compose(() -> view.run("New Style..."), dialog -> {
			assertEquals("Compose Condition", dialog.getText());
			Text condition = all(dialog, Text.class).get(0);
			condition.setText("author");
			assertTrue(results(dialog).contains("Yes") && results(dialog).contains("No"), results(dialog).toString());
			pressIn(dialog, "OK");
		});
		settle();
		StyleSettings style = node("books").getStyles().get(1);
		assertEquals("author", style.getCondition());
		assertSame(style, view.getSelected());
		assertTrue(outline().contains("    when author"), outline().toString());
		List<DiagramContent.Node> met = shown("books").stream()
				.filter(each -> each.object().eGet(each.object().eClass().getEStructuralFeature("author")) != null).toList();
		assertFalse(met.isEmpty());
		assertEquals(List.copyOf(met), figures(), "those that it changes");
		undo();
		assertEquals(1, node("books").getStyles().size());
	}

	@Test
	void aMistakeIsSaidInsteadOfTheDiagram() throws Exception {
		openLibrarian();
		set(node("books"), Literals.NODE_SETTINGS__PATH, "boks");
		assertNull(view.getPane());
		assertTrue(view.getWhyNotDrawn().contains("boks"), view.getWhyNotDrawn());
		assertTrue(outline().contains("  boks (mistake)"), outline().toString());
		undo();
		assertNotNull(view.getPane());
		assertEquals("", view.getWhyNotDrawn());
	}

	@Test
	void followsTheEditor() throws Exception {
		openLibrarian();
		page().setEditorAreaVisible(true);
		page().activate(editor);
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(node("books").getStyles().get(0)));
		settle();
		assertSame(node("books").getStyles().get(0), view.getSelected());
	}

	@Test
	void theFirstChangeWritesADiagramOfTheAnnotations() throws Exception {
		file("model/shop.ecore", ecore("shop", "Article",
				"<eStructuralFeatures xsi:type=\"ecore:EReference\" name=\"parts\" upperBound=\"-1\" eType=\"#//Article\" containment=\"true\"/>")
				.replace("<eClassifiers xsi:type=\"ecore:EClass\" name=\"Article\">",
						"<eClassifiers xsi:type=\"ecore:EClass\" name=\"Article\"><eAnnotations source=\""
								+ Presentation.SOURCE
								+ "\"><details key=\"diagram\" value=\"Parts: nodes parts\"/></eAnnotations>"));
		editor = open(file("model/shop.vernacular", settings("shop", "")));
		maximize();
		assertNotNull(view.getPane(), view.getNote() + view.getWhyNotDrawn());
		assertTrue(view.getNote().contains("It is declared in the model's annotations."), view.getNote());
		assertNull(view.getSettings().getForm());
		Button customize = all(view.getOutline().getControl().getParent().getParent(), Button.class).stream()
				.filter(each -> each.getText().equals("Customize")).findFirst().orElseThrow();
		customize.notifyListeners(SWT.Selection, new Event());
		settle();
		assertEquals("Parts", diagram().getName());
		assertSame(diagram(), view.getSettings().getForm().getObject());
	}

	@Test
	void saysThatThereIsNoDiagram() throws Exception {
		openLibrarian();
		page().closeEditor(editor, false);
		file("model/shop.ecore", ecore("shop", "Article", ""));
		editor = open(file("model/shop.vernacular", settings("shop", "")));
		maximize();
		assertEquals(DiagramDesignerView.NO_DIAGRAM, view.getNote());
		assertNull(view.getPane());
	}

	/** The names of the palette's tools, less Select and Marquee. */
	private List<String> tools() {
		return entries().stream().map(PaletteEntry::getLabel).toList();
	}

	private List<ToolEntry> entries() {
		List<ToolEntry> found = new ArrayList<>();
		for (Object drawer : view.getPane().getPalette().getChildren()) {
			for (Object each : ((PaletteContainer) drawer).getChildren()) {
				if (each instanceof ToolEntry tool && DiagramPane.getDefinition(tool) != null) {
					found.add(tool);
				}
			}
		}
		return found;
	}

	/** Clicks a tool of the palette with a real mouse. */
	private void clickTool(String name) throws Exception {
		ToolEntry tool = entries().stream().filter(each -> each.getLabel().equals(name)).findFirst().orElseThrow();
		page().getWorkbenchWindow().getShell().moveAbove(null);
		settle();
		var palette = view.getPane().getPaletteViewer();
		IFigure figure = ((GraphicalEditPart) palette.getEditPartRegistry().get(tool)).getFigure();
		Rectangle bounds = figure.getBounds().getCopy();
		figure.translateToAbsolute(bounds);
		Mouse.drag(mouse, EditorTestCase::settle,
				palette.getControl().toDisplay(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2));
		settle();
	}

	@Test
	void aToolIsNamedWhereItShows() throws Exception {
		openLibrarian();
		assertEquals(List.of("Writer", "Book", "Author"), tools());
		clickTool("Book");
		assertSame(node("books"), view.getSelected());
		assertSame(node("books"), view.getSettings().getForm().getObject());
		assertFalse(editor.isDirty());
		set(node("books"), Literals.NODE_SETTINGS__TOOL_LABEL, "New Book");
		assertEquals(List.of("Writer", "New Book", "Author"), tools());
		assertSame(node("books"), view.getSelected());
		// The tool isn't in use any more, so a click on a figure selects it.
		click(shown("writers").get(0));
		assertSame(node("writers"), view.getSelected());
		clickTool("Author");
		assertSame(diagram().getEdges().get(0), view.getSelected());
		set(diagram().getEdges().get(0), Literals.EDGE_SETTINGS__TOOL_LABEL, "%nothing");
		assertNotNull(view.getPane(), "a mistake there costs only the name");
		assertEquals(List.of("Writer", "New Book", "Author"), tools());
		assertTrue(outline().contains("  Book.author (mistake)"), outline().toString());
	}

	@Test
	void aToolIsHiddenAndShown() throws Exception {
		openLibrarian();
		select(node("writers"));
		run("Show Tool");
		assertFalse(editor.isDirty(), "it shows already");
		run("Hide Tool");
		assertEquals(List.of("Book", "Author"), tools());
		assertFalse(shown("writers").isEmpty(), "the figures stay");
		run("Show Tool");
		assertEquals(List.of("Writer", "Book", "Author"), tools());
	}

	@Test
	void aToolsIconIsDesignedInTheIconDesigner() throws Exception {
		openLibrarian();
		select(node("books"));
		var before = entries().get(1).getSmallIcon();
		run("Tool Icon...");
		settle();
		IconDesignerView icons = (IconDesignerView) page().findView(IconDesignerView.ID);
		try {
			assertSame(node("books").getToolIcon(), icons.getIcon().getDesign());
			assertEquals("icons/Library-books-tool.svg", node("books").getToolImage());
			assertFalse(before.equals(entries().get(1).getSmallIcon()), "the palette shows it, though it isn't saved");
			undo();
			assertNull(node("books").getToolIcon());
			select(diagram().getEdges().get(0));
			run("Tool Icon...");
			settle();
			assertSame(diagram().getEdges().get(0).getToolIcon(), icons.getIcon().getDesign());
			assertFalse(editor.isDirty(), "it had one");
		} finally {
			page().hideView(icons);
			settle();
		}
	}

	@Test
	void aNewDiagramStartsFromAClass() throws Exception {
		openLibrarian();
		inDialog("New Diagram", () -> view.run("New Diagram..."), dialog -> {
			assertEquals(List.of("Library"),
					java.util.Arrays.stream(all(dialog, org.eclipse.swt.widgets.Table.class).get(0).getItems()).map(each -> each.getText()).toList());
			pressIn(dialog, "OK");
		});
		settle();
		DiagramSettings made = file().getDiagrams().get(0).getDiagrams().get(1);
		assertEquals("Library Diagram", made.getName());
		assertSame(made, view.getDesign().getDiagram());
		assertSame(made, view.getSelected());
		assertEquals("Library Diagram", view.getPane().getDiagram().name());
		assertFalse(shown("books").isEmpty());
		assertEquals(List.of("author"), made.getEdges().stream().map(each -> each.getReference()).toList());
		run("Delete");
		assertEquals(2, file().getDiagrams().get(0).getDiagrams().size(), "Delete is about what is on it");
		run("Delete Diagram");
		assertEquals(1, file().getDiagrams().get(0).getDiagrams().size());
		assertSame(diagram(), view.getDesign().getDiagram());
		undo();
		undo();
		assertFalse(editor.isDirty());
		assertSame(diagram(), view.getDesign().getDiagram());
	}

	@Test
	void theFirstDiagramCanBeMade() throws Exception {
		file("model/shop.ecore", ecore("shop", "Article",
				"<eStructuralFeatures xsi:type=\"ecore:EReference\" name=\"parts\" upperBound=\"-1\" eType=\"#//Article\" containment=\"true\"/>"));
		editor = open(file("model/shop.vernacular", settings("shop", "")));
		maximize();
		assertEquals(DiagramDesignerView.NO_DIAGRAM, view.getNote());
		inDialog("New Diagram", () -> view.run("New Diagram..."), dialog -> pressIn(dialog, "Cancel"));
		assertFalse(editor.isDirty());
		inDialog("New Diagram", () -> view.run("New Diagram..."), dialog -> pressIn(dialog, "OK"));
		settle();
		assertEquals("Article Diagram", view.getDesign().getName());
		assertNotNull(view.getPane(), view.getWhyNotDrawn());
		assertFalse(shown("parts").isEmpty());
		undo();
		assertEquals(DiagramDesignerView.NO_DIAGRAM, view.getNote());
		assertNull(view.getPane());
	}
}
