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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.RequestConstants;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.palette.PaletteContainer;
import org.eclipse.gef.palette.ToolEntry;
import org.eclipse.gef.requests.CreateConnectionRequest;
import org.eclipse.gef.requests.CreateRequest;
import org.eclipse.gef.requests.CreationFactory;
import org.eclipse.gef.requests.GroupRequest;
import org.eclipse.gef.requests.ReconnectRequest;
import org.eclipse.gef.tools.CreationTool;
import org.eclipse.gef.ConnectionEditPart;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.Diagrams;
import com.humanfactor.emf.vernacular.edit.diagram.NodeDefinition;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class DiagramEditingTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private ModelDocument document;
	private IWorkbenchPage page;
	private EObject library;
	private EObject ann;
	private EObject bob;
	private EObject dune;
	private DiagramDefinition diagram;
	private DiagramEditor editor;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() throws Exception {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty().label(m.writer, "{name}")
				.label(m.book, "{title}").label(m.library, "{name}"));
		document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		diagram = DiagramDefinition.on(m.library, "Writers and books").node("writers")
				.node("books", node -> node.toolImage(svg("book.svg", "#ff0000")))
				.edge(m.book, "author", edge -> edge.toolImage(svg("author.svg", "#0000ff"))).build();
		document.setDiagrams(Diagrams.none().add(diagram));
		library = m.newLibrary("City");
		ann = m.newWriter("Ann");
		bob = m.newWriter("Bob");
		dune = m.newBook("Dune");
		dune.eSet(m.bookAuthor, ann);
		m.writers(library).add(ann);
		m.writers(library).add(bob);
		m.books(library).add(dune);
		document.createNew(URI.createFileURI(folder.resolve("city.library").toString()), library);
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		editor = DiagramEditor.open(page, document, library, diagram);
		editor.setNewObjectForm(form -> true);
		settle();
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

	private CommandStack stack() {
		return document.getEditingDomain().getCommandStack();
	}

	private EditPart part(Object shown) {
		Object key = shown instanceof EObject object ? editor.getContent().node(object) : shown;
		return (EditPart) editor.getViewer().getEditPartRegistry().get(key);
	}

	private ToolEntry tool(String drawer, String label) {
		for (Object child : editor.getPalette().getChildren()) {
			if (child instanceof PaletteContainer container && drawer.equals(container.getLabel())) {
				for (Object entry : container.getChildren()) {
					if (entry instanceof ToolEntry tool && label.equals(tool.getLabel())) {
						return tool;
					}
				}
			}
		}
		return null;
	}

	private IAction globalAction(ActionFactory action) {
		return editor.getEditorSite().getActionBars().getGlobalActionHandler(action.getId());
	}

	@Test
	void thePaletteHasAToolForEachNodeThatCanBeCreatedAndEachEdgeThatCanConnect() {
		assertNotNull(tool("Objects", "Writer"));
		assertNotNull(tool("Objects", "Book"));
		ToolEntry author = tool("Lines", "Author");
		assertNotNull(author);
		assertEquals("Connects a Book to its author", author.getDescription());
		assertEquals("Creates a Writer in a Library's writers", tool("Objects", "Writer").getDescription());
	}

	@Test
	void toolsHaveTheirOwnIcons() {
		assertEquals(new RGB(255, 0, 0), color(tool("Objects", "Book")));
		assertEquals(new RGB(0, 0, 255), color(tool("Lines", "Author")));
		assertNotNull(tool("Objects", "Writer").getSmallIcon(), "its class's icon");
	}

	private URI svg(String name, String color) {
		try {
			return URI.createFileURI(Files.writeString(folder.resolve(name),
					"<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\"><rect width=\"16\" height=\"16\" fill=\""
							+ color + "\"/></svg>").toString());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static RGB color(ToolEntry tool) {
		ImageData image = tool.getSmallIcon().getImageData(100);
		return image.palette.getRGB(image.getPixel(8, 8));
	}

	@Test
	void creatingFromThePaletteAddsTheObjectWhereItWasDroppedAndUndoes() {
		ToolEntry books = tool("Objects", "Book");
		CreateRequest request = new CreateRequest();
		request.setFactory((CreationFactory) books.getToolProperty(CreationTool.PROPERTY_CREATION_FACTORY));
		request.setLocation(new Point(400, 300));
		Command command = editor.getViewer().getContents().getCommand(request);
		assertNotNull(command);
		assertTrue(command.canExecute());
		command.execute();
		settle();

		assertEquals(2, m.books(library).size());
		EObject created = m.books(library).get(1);
		assertNotNull(editor.getContent().node(created));
		assertNotNull(editor.getLocation(created));
		assertTrue(stack().canUndo(), "one command on the document's stack");

		stack().undo();
		settle();
		assertEquals(1, m.books(library).size());
		assertNull(editor.getContent().node(created));
	}

	@Test
	void createsOnlyInAnOwnerThatHoldsTheNodesObjects() {
		NodeDefinition books = diagram.nodes().get(1);
		assertNull(editor.createNode(dune, books, null), "a book doesn't hold books");
		assertFalse(stack().canUndo());
		EObject created = editor.createNode(library, books, new Point(10, 10));
		settle();
		assertSame(library, created.eContainer());
		assertEquals(new Point(10, 10), editor.getLocation(created));
	}

	@Test
	void connectingNodesSetsTheReferenceAndMovingAnEndChangesIt() {
		ToolEntry author = tool("Lines", "Author");
		CreationFactory lines = (CreationFactory) author.getToolProperty(CreationTool.PROPERTY_CREATION_FACTORY);
		EObject neuromancer = m.newBook("Neuromancer");
		stack().execute(org.eclipse.emf.edit.command.AddCommand.create(document.getEditingDomain(), library,
				m.libraryBooks, neuromancer));
		settle();

		CreateConnectionRequest connect = new CreateConnectionRequest();
		connect.setFactory(lines);
		connect.setType(RequestConstants.REQ_CONNECTION_START);
		connect.setSourceEditPart(part(neuromancer));
		connect.setTargetEditPart(part(neuromancer));
		assertNotNull(part(neuromancer).getCommand(connect));
		assertNull(part(bob).getCommand(connect), "lines start at books");
		connect.setType(RequestConstants.REQ_CONNECTION_END);
		connect.setTargetEditPart(part(bob));
		assertNull(part(dune).getCommand(connect), "lines end at writers");
		Command complete = part(bob).getCommand(connect);
		assertNotNull(complete);
		complete.execute();
		settle();
		assertSame(bob, neuromancer.eGet(m.bookAuthor));
		assertEquals(2, editor.getContent().edges().size());

		DiagramContent.Edge duneAuthor = editor.getContent().edges().stream().filter(e -> e.source() == dune)
				.findFirst().orElseThrow();
		ReconnectRequest reconnect = new ReconnectRequest(RequestConstants.REQ_RECONNECT_TARGET);
		reconnect.setConnectionEditPart((ConnectionEditPart) part(duneAuthor));
		reconnect.setTargetEditPart(part(bob));
		part(bob).getCommand(reconnect).execute();
		settle();
		assertSame(bob, dune.eGet(m.bookAuthor));

		stack().undo();
		settle();
		assertSame(ann, dune.eGet(m.bookAuthor));
	}

	@Test
	void deleteRemovesSelectedLinesOrSelectedObjects() {
		DiagramContent.Edge duneAuthor = editor.getContent().edges().get(0);
		editor.selectEdges(List.of(duneAuthor));
		assertEquals(List.of(duneAuthor), editor.selectedEdges());
		IAction delete = globalAction(ActionFactory.DELETE);
		assertTrue(delete.isEnabled());
		delete.run();
		settle();
		assertNull(dune.eGet(m.bookAuthor));
		assertTrue(editor.getContent().edges().isEmpty());

		stack().undo();
		settle();
		assertSame(ann, dune.eGet(m.bookAuthor));
		Command viaRequest = part(editor.getContent().edges().get(0))
				.getCommand(new GroupRequest(RequestConstants.REQ_DELETE));
		assertNotNull(viaRequest, "a line can be deleted through GEF's request too");

		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(dune));
		settle();
		assertTrue(delete.isEnabled());
		delete.run();
		settle();
		assertFalse(m.books(library).contains(dune));
		assertNull(editor.getContent().node(dune));
		stack().undo();
		settle();
		assertTrue(m.books(library).contains(dune));
	}

	@Test
	void theSelectionIsTheModelsObjectsForTheOtherViews() {
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(List.of(ann, dune)));
		IStructuredSelection selection = (IStructuredSelection) editor.getSite().getSelectionProvider()
				.getSelection();
		assertEquals(List.of(ann, dune), selection.toList());
		assertEquals(2, editor.getViewer().getSelectedEditParts().size());

		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(library));
		assertEquals(List.of(editor.getViewer().getContents()), editor.getViewer().getSelectedEditParts(),
				"the root is the diagram itself");
		assertTrue(editor.getSite().getSelectionProvider().getSelection().isEmpty());

		assertNotNull(editor.getAdapter(IPropertySheetPage.class));
		assertNotNull(editor.getAdapter(Interaction.class));
		assertNotNull(editor.getMenu());
		assertNotNull(globalAction(ActionFactory.UNDO));
	}

	@Test
	void namesAreEditedInPlace() {
		assertTrue(editor.directEdit(dune));
		settle();
		assertFalse(editor.directEdit(m.newBook("Not shown")));

		Command rename = part(dune).getCommand(new RenameRequest(part(dune), "Dune Messiah"));
		assertNotNull(rename);
		rename.execute();
		settle();
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		assertEquals("Dune Messiah", editor.getFigure(dune).getLabel().getText());
		stack().undo();
		settle();
		assertEquals("Dune", dune.eGet(m.bookTitle));
	}

	@Test
	void zooms() {
		assertEquals(1.0, editor.getZoom());
		editor.setZoom(2.0);
		assertEquals(2.0, editor.getZoom());
		assertNotNull(editor.getEditorSite().getActionBars()
				.getGlobalActionHandler(org.eclipse.gef.ui.actions.GEFActionConstants.ZOOM_IN));
	}

	/** A direct edit request with a typed value, as the in-place text field sends when committed. */
	private static final class RenameRequest extends org.eclipse.gef.requests.DirectEditRequest {
		RenameRequest(EditPart part, String text) {
			org.eclipse.jface.viewers.TextCellEditor cellEditor = new org.eclipse.jface.viewers.TextCellEditor(
					((org.eclipse.gef.GraphicalViewer) part.getViewer()).getControl().getParent());
			cellEditor.setValue(text);
			ControlNames.set(cellEditor.getControl(), "Name");
			setCellEditor(cellEditor);
		}
	}
}
