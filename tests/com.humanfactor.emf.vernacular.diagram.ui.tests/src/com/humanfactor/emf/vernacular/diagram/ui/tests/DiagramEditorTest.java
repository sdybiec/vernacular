/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.Platform;
import org.eclipse.draw2d.ColorConstants;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.gef.AccessibleEditPart;
import org.eclipse.gef.EditPart;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.accessibility.AccessibleControlEvent;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditorInput;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramPositions;
import com.humanfactor.emf.vernacular.diagram.ui.NodeFigure;
import com.humanfactor.emf.vernacular.diagram.ui.OpenDiagramItems;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.NodeShape;
import com.humanfactor.emf.vernacular.edit.diagram.Style;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class DiagramEditorTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private EObject library;
	private EObject ann;
	private EObject dune;
	private DiagramDefinition diagram;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}").label(m.library, "{name}")
						.tooltip(m.book, "{title}, {pages} pages"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		diagram = DiagramDefinition.on(m.library, "Writers and books")
				.node("writers", node -> node.style(Style.of().shape(NodeShape.ELLIPSE)))
				.node("books", node -> node.when("pages", Style.of().background("#fff0c0")))
				.edge(m.book, "author")
				.build();
		document.setDiagrams(Diagrams.none().add(diagram));
		library = m.newLibrary("City");
		ann = m.newWriter("Ann");
		dune = m.newBook("Dune");
		dune.eSet(m.bookAuthor, ann);
		m.writers(library).add(ann);
		m.books(library).add(dune);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()), library);
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	@AfterEach
	void tearDown() {
		page.closeAllEditors(false);
		settle();
		factory.dispose();
		itemProviders.dispose();
		document.close();
	}

	private static void settle() {
		Display display = Display.getCurrent();
		for (int i = 0; i < 20; i++) {
			while (display.readAndDispatch()) {
				// run pending refreshes
			}
		}
	}

	private DiagramEditor open() throws Exception {
		DiagramEditor editor = DiagramEditor.open(page, document, library, diagram);
		settle();
		return editor;
	}

	private void execute(org.eclipse.emf.common.command.Command command) {
		document.getEditingDomain().getCommandStack().execute(command);
		settle();
	}

	@Test
	void showsTheDiagramsNodesAndEdgesWithTheDocumentsLabels() throws Exception {
		DiagramEditor editor = open();

		assertEquals("Writers and books (City)", editor.getPartName());
		assertSame(editor, open(), "one editor per diagram and object");
		assertEquals(2, editor.getContent().nodes().size());
		assertEquals(1, editor.getContent().edges().size());
		NodeFigure duneFigure = editor.getFigure(dune);
		assertEquals("Dune", duneFigure.getLabel().getText());
		assertEquals(NodeShape.ELLIPSE, editor.getFigure(ann).getShape());
		assertEquals(ColorConstants.white, duneFigure.getBackgroundColor(), "no pages yet");
		assertNotNull(duneFigure.getToolTip());
		assertNotEquals(editor.getLocation(ann), editor.getLocation(dune), "placed by the tree layout");
		assertSame(document, editor.getAdapter(ModelDocument.class));
		assertSame(document.getEditingDomain(), editor.getEditingDomain());
		assertThrows(IllegalArgumentException.class, () -> new DiagramEditorInput(document, ann, diagram));
	}

	private static String name(AccessibleEditPart part) {
		AccessibleEvent event = new AccessibleEvent(part);
		part.getName(event);
		return event.result;
	}

	@Test
	void screenReadersAreToldTheDiagramItsNodesAndItsLines() throws Exception {
		DiagramEditor editor = open();
		EditPart contents = editor.getViewer().getContents();
		AccessibleEditPart whole = contents.getAdapter(AccessibleEditPart.class);
		assertEquals("Writers and books", name(whole));
		AccessibleControlEvent children = new AccessibleControlEvent(whole);
		whole.getChildCount(children);
		assertEquals(3, children.detail, "two nodes and a line");
		whole.getChildren(children);
		assertEquals(3, children.children.length);

		EditPart book = contents.getChildren().stream()
				.filter(part -> ((DiagramContent.Node) part.getModel()).object() == dune).findFirst().orElseThrow();
		AccessibleEditPart node = book.getAdapter(AccessibleEditPart.class);
		assertEquals("Dune", name(node));
		AccessibleEvent event = new AccessibleEvent(this);
		node.getDescription(event);
		assertEquals("Author: Ann", event.result);
		EditPart line = (EditPart) editor.getViewer().getEditPartForModel(editor.getContent().edges().get(0));
		assertEquals("Author: Dune to Ann", name(line.getAdapter(AccessibleEditPart.class)));
	}

	@Test
	void followsEveryChangeAndUndo() throws Exception {
		DiagramEditor editor = open();
		EditingDomain domain = document.getEditingDomain();
		CommandStack stack = domain.getCommandStack();

		execute(SetCommand.create(domain, dune, m.bookTitle, "Dune Messiah"));
		assertEquals("Dune Messiah", editor.getFigure(dune).getLabel().getText());
		execute(SetCommand.create(domain, dune, m.bookPages, 300));
		assertNotEquals(ColorConstants.white, editor.getFigure(dune).getBackgroundColor(), "styled by condition");
		assertTrue(editor.isDirty());

		EObject emma = m.newBook("Emma");
		execute(AddCommand.create(domain, library, m.libraryBooks, emma));
		assertNotNull(editor.getFigure(emma));
		assertNotNull(editor.getLocation(emma), "a new node is placed");

		execute(SetCommand.create(domain, dune, m.bookAuthor, null));
		assertTrue(editor.getContent().edges().isEmpty());
		stack.undo();
		settle();
		assertEquals(1, editor.getContent().edges().size());

		execute(RemoveCommand.create(domain, library, m.libraryBooks, emma));
		assertNull(editor.getFigure(emma));
	}

	@Test
	void nodesMovedByHandStayThereForThisUserAndArrangeAllPlacesThemAgain() throws Exception {
		DiagramEditor editor = open();
		Path layout = folder.resolve("city.library.layout");
		Point arranged = editor.getLocation(ann);

		editor.move(ann, new Point(300, 200));
		assertEquals(new Point(300, 200), editor.getLocation(ann));
		assertEquals(new Point(300, 200), DiagramPositions.load(layout).get(diagram, library, ann));
		assertThrows(IllegalArgumentException.class, () -> editor.move(m.newWriter("Nobody"), new Point(1, 1)));

		page.closeEditor(editor, false);
		settle();
		DiagramEditor reopened = open();
		assertEquals(new Point(300, 200), reopened.getLocation(ann), "kept in the layout file");
		assertFalse(document.isDirty(), "moving changes the layout, not the model");

		reopened.arrangeAll();
		assertEquals(arranged, reopened.getLocation(ann));
		assertFalse(Files.exists(layout));
	}

	@Test
	void closesWhenTheDocumentCloses() throws Exception {
		open();
		document.close();
		settle();
		assertEquals(0, page.getEditorReferences().length);
	}

	/** Closing takes its turn on the display thread before a refresh that a change asked for after it. */
	@Test
	void aRefreshThatComesAfterClosingDoesNothing() throws Exception {
		DiagramEditor editor = open();
		List<String> logged = new ArrayList<>();
		ILogListener listener = (status, plugin) -> logged.add(status.toString());
		Platform.addLogListener(listener);
		try {
			page.getWorkbenchWindow().getShell().getDisplay().asyncExec(() -> page.closeEditor(editor, false));
			document.getEditingDomain().getCommandStack()
					.execute(SetCommand.create(document.getEditingDomain(), dune, m.bookTitle, "Dune Messiah"));
			settle();
			assertEquals(0, page.getEditorReferences().length);
			editor.refresh();
		} finally {
			Platform.removeLogListener(listener);
		}
		assertEquals(List.of(), logged);
	}

	@Test
	void openDiagramListsTheDiagramsOfAnObject() {
		MenuManager menu = OpenDiagramItems.items(page, document, library);
		List<String> names = Arrays.stream(menu.getItems())
				.map(item -> ((ActionContributionItem) item).getAction()).map(IAction::getText).toList();
		assertEquals(List.of("Writers and books"), names);
		assertNull(OpenDiagramItems.items(page, document, ann), "writers have no diagrams");

		((ActionContributionItem) menu.getItems()[0]).getAction().run();
		settle();
		assertTrue(page.getActiveEditor() instanceof DiagramEditor);
	}
}
