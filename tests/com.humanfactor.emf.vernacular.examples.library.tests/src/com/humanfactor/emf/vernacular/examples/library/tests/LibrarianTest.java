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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.views.IViewDescriptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.NavigatorTabs.Tab;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.examples.library.BooksCsv;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryApplication;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.examples.library.LibraryPerspective;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/** Runs inside Librarian itself: its own advisor, window, menus and perspective. */
@ExtendWith(NamedControls.class)
class LibrarianTest {

	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	@AfterEach
	void tearDown() {
		// Leave nothing unsaved, so exiting asks nothing.
		document.close();
	}

	/** Runs pending UI work, such as the Problems view's refresh. */
	private static void settle() {
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// Keep going.
		}
	}

	private IWorkbenchWindow window() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow();
	}

	private IWorkbenchPage page() {
		return window().getActivePage();
	}

	@Test
	void startsWithItsWindowMenusAndPerspective() {
		assertEquals(LibraryApplication.NAME, window().getShell().getText());
		assertEquals(LibraryPerspective.ID, page().getPerspective().getId());
		assertNotNull(page().findView(LibraryNavigator.ID));
		assertNotNull(page().findView(FormView.ID), "the Form view beside the Properties view");
		List<String> menus = new ArrayList<>();
		for (MenuItem item : window().getShell().getMenuBar().getItems()) {
			menus.add(item.getText());
		}
		assertEquals(List.of("&File", "&Edit", "&Window", "&Help"), menus);
	}

	/** {@link NamedControls} then checks what each view shows. */
	@Test
	void everyViewOpens() throws Exception {
		// What was open before the test isn't checked.
		for (IViewReference view : page().getViewReferences()) {
			if (view.getId().startsWith("com.humanfactor.emf.vernacular.")) {
				page().hideView(view);
			}
		}
		settle();
		List<String> opened = new ArrayList<>();
		for (IViewDescriptor view : PlatformUI.getWorkbench().getViewRegistry().getViews()) {
			if (view.getId().startsWith("com.humanfactor.emf.vernacular.")) {
				assertNotNull(page().showView(view.getId()), view.getId());
				settle();
				opened.add(view.getId());
			}
		}
		assertFalse(opened.isEmpty());
	}

	@Test
	void editsALibraryFromTheNavigatorAndATable() throws Exception {
		URI uri = URI.createFileURI(folder.resolve("city.library").toString());
		document.createNew(uri);
		assertEquals("city.library - Librarian", window().getShell().getText(), "stored at once");

		LibraryNavigator navigator = (LibraryNavigator) page().findView(LibraryNavigator.ID);
		assertEquals(List.of("People", "Holdings"), navigator.getTabs().stream().map(Tab::title).toList());
		assertNull(Library.BOOK.getEAnnotation(com.humanfactor.emf.vernacular.edit.Presentation.SOURCE),
				"the presentation is in model/library.vernacular, not annotations");
		assertEquals(List.of(), com.humanfactor.emf.vernacular.edit.file.FileSettings.of(Library.PACKAGE).getWarnings());
		List<com.humanfactor.emf.vernacular.edit.decorate.Decorator> decorators = com.humanfactor.emf.vernacular.edit.Presentation.fromAnnotations()
				.getDecorators(Library.BOOK);
		assertEquals(1, decorators.size(), "the no-author decorator in model/library.vernacular");
		EObject anonymous = EcoreUtil.create(Library.BOOK);
		assertNotNull(decorators.get(0).apply(anonymous), "a book without an author is marked");
		assertTrue(org.eclipse.emf.ecore.resource.URIConverter.INSTANCE.exists(
				(URI) decorators.get(0).decoration().image(), null), "the image is packaged");
		List<com.humanfactor.emf.vernacular.edit.action.ObjectAction> actions = com.humanfactor.emf.vernacular.edit.Interaction.fromAnnotations()
				.getActions(List.of(anonymous));
		assertEquals(List.of("File Under Science"),
				actions.stream().map(com.humanfactor.emf.vernacular.edit.action.ObjectAction::getLabel).toList());
		assertEquals(null, actions.get(0).whyDisabled(List.of(anonymous)), "a new book is fiction");

		EditingDomain domain = document.getEditingDomain();
		EObject library = document.getRoot();
		EObject herbert = EcoreUtil.create(Library.WRITER);
		herbert.eSet(Library.WRITER.getEStructuralFeature("name"), "Frank Herbert");
		EObject dune = EcoreUtil.create(Library.BOOK);
		dune.eSet(Library.BOOK.getEStructuralFeature("title"), "Dune");
		domain.getCommandStack().execute(AddCommand.create(domain, library, Library.LIBRARY_WRITERS, herbert));
		domain.getCommandStack().execute(AddCommand.create(domain, library, Library.LIBRARY_BOOKS, dune));
		domain.getCommandStack().execute(
				SetCommand.create(domain, dune, Library.BOOK.getEStructuralFeature("author"), herbert));
		assertEquals("*city.library - Librarian", window().getShell().getText());
		assertEquals(1, herbert.eGet(Library.WRITER_BOOK_COUNT), "computed by Librarian's behavior");
		com.humanfactor.emf.vernacular.edit.action.ObjectAction addBook = document.getInteraction().getAction(
				"operation:Writer.addBook", List.of(herbert));
		assertEquals("Add book", addBook.getLabel(), "the behavior's operation, offered as an action");
		assertTrue(document.getModelAccess()
				.execute(addBook.createCommand(domain, List.of(herbert), List.of("Children of Dune"))));
		assertEquals(2, herbert.eGet(Library.WRITER_BOOK_COUNT));
		domain.getCommandStack().undo();
		assertEquals(1, herbert.eGet(Library.WRITER_BOOK_COUNT), "undo removes the book it added");
		domain.getCommandStack().execute(
				SetCommand.create(domain, dune, Library.BOOK.getEStructuralFeature("title"), "  Dune Messiah "));
		assertEquals("Dune Messiah", dune.eGet(Library.BOOK.getEStructuralFeature("title")),
				"Librarian's reaction trims a title");
		domain.getCommandStack().undo();
		assertEquals("Dune", dune.eGet(Library.BOOK.getEStructuralFeature("title")), "one Undo reverts both");
		com.humanfactor.emf.vernacular.edit.behavior.Behavior behavior = com.humanfactor.emf.vernacular.edit.behavior.Behavior.of(dune);
		EObject untitled = EcoreUtil.create(Library.BOOK);
		behavior.initialize(untitled, library);
		assertEquals("Untitled", untitled.eGet(Library.BOOK.getEStructuralFeature("title")), "an initial value");
		EObject elsewhere = EcoreUtil.create(Library.WRITER);
		EcoreUtil.create(Library.LIBRARY).eSet(Library.LIBRARY_WRITERS, List.of(elsewhere));
		assertEquals(List.of(herbert), List.copyOf(behavior.getChoices(dune, Library.BOOK.getEStructuralFeature("author"),
				List.of(herbert, elsewhere))), "authors are chosen from the book's own library");

		assertEquals(List.of("Hide Books Without an Author"),
				navigator.getFilterActions().stream().map(org.eclipse.jface.action.IAction::getText).toList(),
				"the filter in model/library.vernacular, in the navigator's view menu");
		EObject unattributed = EcoreUtil.create(Library.BOOK);
		unattributed.eSet(Library.BOOK.getEStructuralFeature("title"), "Anonymous");
		domain.getCommandStack().execute(AddCommand.create(domain, library, Library.LIBRARY_BOOKS, unattributed));
		navigator.showTab(navigator.getTabs().get(1));
		assertTrue(treeTexts(navigator).contains("Anonymous"), treeTexts(navigator).toString());
		navigator.setFilterOn("Hide Books Without an Author", true);
		assertFalse(treeTexts(navigator).contains("Anonymous"), treeTexts(navigator).toString());
		assertTrue(treeTexts(navigator).contains("Dune by Frank Herbert"), treeTexts(navigator).toString());
		assertTrue(navigator.getFilterActions().get(0).isChecked());
		navigator.setFilterOn("Hide Books Without an Author", false);
		domain.getCommandStack().undo();

		String fileUnderScience = "com.humanfactor.emf.vernacular.examples.library.fileUnderScience";
		assertNotNull(window().getService(org.eclipse.ui.keys.IBindingService.class)
				.getBestActiveBindingFormattedFor(fileUnderScience), "the action's key binding");
		org.eclipse.emf.ecore.EStructuralFeature category = Library.BOOK.getEStructuralFeature("category");
		page().activate(navigator);
		navigator.showTab(navigator.getTabs().get(1));
		navigator.getViewer().setSelection(new StructuredSelection(dune));
		settle();
		window().getService(org.eclipse.ui.handlers.IHandlerService.class).executeCommand(fileUnderScience, null);
		assertEquals("Science", ((org.eclipse.emf.common.util.Enumerator) dune.eGet(category)).getName(),
				"the command ran the object action on the selected book");
		assertEquals("File Under Science", domain.getCommandStack().getUndoCommand().getLabel());
		domain.getCommandStack().undo();
		assertEquals("Fiction", ((org.eclipse.emf.common.util.Enumerator) dune.eGet(category)).getName());

		navigator.showTab(navigator.getTabs().get(1));
		navigator.getOpenInTableAction().run();
		IEditorReference[] editors = page().getEditorReferences();
		assertEquals(1, editors.length);
		ModelTableEditor table = (ModelTableEditor) editors[0].getEditor(true);
		assertEquals("Books", table.getPartName());
		assertEquals("Dune by Frank Herbert", table.getTable().getViewer().getTable().getItem(0).getText(0));
		assertEquals("Dune by Frank Herbert (Fiction)", table.getTable().getViewer().getLabelProvider(0).getToolTipText(dune),
				"the tooltip in model/library.vernacular");
		assertEquals("ISBN", table.getTable().getViewer().getTable().getColumn(1).getText(),
				"named in model/library.properties");
		assertEquals("Frank Herbert", table.getTable().getText(
				com.humanfactor.emf.vernacular.edit.ui.table.Column.label(), herbert));

		table.doSave(null);
		assertFalse(document.isDirty());
		assertEquals("city.library - Librarian", window().getShell().getText());
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Dune"));

		document.close();
		assertEquals(0, page().getEditorReferences().length);
		assertEquals(LibraryApplication.NAME, window().getShell().getText());
	}

	@Test
	void problemsAreListedAndOpenInTheNavigator() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("problems.library").toString()));
		ProblemsView problems = (ProblemsView) page().findView(ProblemsView.ID);
		assertNotNull(problems, "the perspective shows Problems");
		LibraryNavigator navigator = (LibraryNavigator) page().findView(LibraryNavigator.ID);
		page().activate(navigator);
		navigator.showTab(navigator.getTabs().get(0));

		EditingDomain domain = document.getEditingDomain();
		EObject untitled = EcoreUtil.create(Library.BOOK);
		untitled.eSet(Library.BOOK.getEStructuralFeature("isbn"), "12");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_BOOKS, untitled));

		settle();
		List<String> messages = problems.getTable().getShownProblems().stream().map(p -> p.message()).sorted().toList();
		assertEquals(List.of("Choose who wrote Book, or file it under another category.", "ISBN should be 13 digits.",
				"Title must not be blank."), messages,
				"the file names the ISBN");

		TreeViewer table = problems.getTable().getViewer();
		table.setSelection(new StructuredSelection(problems.getTable().getShownProblems().get(0)));
		table.getTree().notifyListeners(SWT.DefaultSelection, new Event());
		assertEquals("Holdings", navigator.getShowingTab().title(), "switched to the book's tab");
		assertEquals(List.of(untitled), ((IStructuredSelection) navigator.getViewer().getSelection()).toList());

		domain.getCommandStack().undo();
		settle();
		assertTrue(problems.getTable().getShownProblems().isEmpty());
	}
	@Test
	void fictionNeedsAnAuthorUntilItIsFiledElsewhere() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("fiction.library").toString()));
		ProblemsView problems = (ProblemsView) page().findView(ProblemsView.ID);
		page().activate(page().findView(LibraryNavigator.ID));
		EditingDomain domain = document.getEditingDomain();
		EObject beowulf = EcoreUtil.create(Library.BOOK);
		beowulf.eSet(Library.BOOK.getEStructuralFeature("title"), "Beowulf");
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_BOOKS, beowulf));
		settle();
		var problem = problems.getTable().getShownProblems().get(0);
		assertEquals("Choose who wrote Beowulf, or file it under another category.", problem.message());
		assertEquals("author", problem.feature().getName());
		assertEquals(1, problems.getTable().getShownProblems().size());

		EStructuralFeature category = Library.BOOK.getEStructuralFeature("category");
		domain.getCommandStack().execute(SetCommand.create(domain, beowulf, category,
				((EEnum) category.getEType()).getEEnumLiteral("History").getInstance()));
		settle();
		assertEquals(List.of(), problems.getTable().getShownProblems());
		domain.getCommandStack().undo();
		settle();
		assertEquals(1, problems.getTable().getShownProblems().size());
	}

	@Test
	void opensALibrarySavedWithTheFirstVersionUpgraded() throws Exception {
		Path file = folder.resolve("old.library");
		Files.writeString(file, """
				<?xml version="1.0" encoding="UTF-8"?>
				<library:Library xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:library="%s" name="Old Town">
				  <writers fullName="Ursula K. Le Guin"/>
				  <books title="The Dispossessed" pageCount="387" author="//@writers.0"/>
				</library:Library>
				""".formatted(Library.VERSION_1));
		List<String> asked = new ArrayList<>();
		EDocumentWarningHandler handler = (EDocumentWarningHandler) document.getOptions()
				.get(EDocument.OPTION_WARNING_HANDLER);
		document.setWarningHandler(warning -> {
			asked.add(warning.getError().getCode());
			return Decision.CONTINUE;
		});
		try {
			Diagnostic result = document.open(URI.createFileURI(file.toString()));
			assertTrue(result.getSeverity() < Diagnostic.ERROR, result::getMessage);
		} finally {
			document.setWarningHandler(handler);
		}
		assertEquals(List.of("EDOC-202"), asked);
		assertTrue(document.isDirty(), "the upgrade is not saved yet");
		assertEquals("*old.library - Librarian", window().getShell().getText());

		EObject library = document.getRoot();
		EObject writer = (EObject) ((List<?>) library.eGet(Library.LIBRARY_WRITERS)).get(0);
		EObject book = (EObject) ((List<?>) library.eGet(Library.LIBRARY_BOOKS)).get(0);
		assertEquals("Ursula K. Le Guin", writer.eGet(Library.WRITER.getEStructuralFeature("name")));
		assertEquals(387, book.eGet(Library.BOOK.getEStructuralFeature("pages")));
		assertSame(writer, book.eGet(Library.BOOK.getEStructuralFeature("author")));

		document.save();
		assertTrue(Files.readString(file).contains(Library.VERSION_2));
	}

	/** The tests are started as the IDE starts an application, so Librarian watches its model file. */
	@Test
	void showsItsModelFileAsItIsSaved() throws Exception {
		Path model = Files.createDirectories(folder.resolve("model"));
		Files.createDirectories(model.resolve("icons"));
		List<String> names = new ArrayList<>(List.of("library.vernacular", "library.properties"));
		for (java.net.URL icon : java.util.Collections.list(org.eclipse.core.runtime.Platform
				.getBundle("com.humanfactor.emf.vernacular.examples.library").findEntries("model/icons", "*.svg", false))) {
			names.add("icons/" + icon.getPath().substring(icon.getPath().lastIndexOf('/') + 1));
		}
		for (String name : names) {
			try (java.io.InputStream in = org.eclipse.emf.ecore.resource.URIConverter.INSTANCE.createInputStream(
					URI.createPlatformPluginURI("/com.humanfactor.emf.vernacular.examples.library/model/" + name, true))) {
				Files.copy(in, model.resolve(name));
			}
		}
		Path file = model.resolve("library.vernacular");
		List<URI> own = List.of(URI.createPlatformPluginURI(
				"/com.humanfactor.emf.vernacular.examples.library/model/library.vernacular", true));
		com.humanfactor.emf.vernacular.edit.file.VernacularFiles.load(Library.PACKAGE, URI.createFileURI(file.toString()));
		try {
			document.createNew(URI.createFileURI(folder.resolve("city.library").toString()));
			EditingDomain domain = document.getEditingDomain();
			EObject writer = EcoreUtil.create(Library.WRITER);
			writer.eSet(Library.WRITER.getEStructuralFeature("name"), "Frank Herbert");
			domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_WRITERS, writer));
			LibraryNavigator navigator = (LibraryNavigator) page().findView(LibraryNavigator.ID);
			navigator.showTab(navigator.getTabs().get(0));
			navigator.getViewer().setSelection(new StructuredSelection(writer));
			// Long enough for the application to have seen the file as it is.
			waitFor(1500, () -> false);

			Files.writeString(file, Files.readString(file).replace("title=\"%people\"", "title=\"Authors\""));
			assertTrue(waitFor(20_000, () -> "Authors".equals(navigator.getTabs().get(0).title())), "loaded again");
			assertTrue(document.isDirty(), "the unsaved change is still there");
			assertSame(writer, navigator.getViewer().getStructuredSelection().getFirstElement());
		} finally {
			com.humanfactor.emf.vernacular.edit.file.VernacularFiles.load(Library.PACKAGE, own.toArray(URI[]::new));
			settle();
		}
	}

	/** A name in a plugin.xml that is a key without a text is shown as the key. */
	@Test
	void everyViewAndEditorHasAName() {
		List<String> names = new ArrayList<>();
		for (var view : PlatformUI.getWorkbench().getViewRegistry().getViews()) {
			names.add(view.getLabel());
		}
		for (String point : List.of("org.eclipse.ui.views", "org.eclipse.ui.editors", "org.eclipse.ui.commands",
				"org.eclipse.ui.perspectives")) {
			for (var element : org.eclipse.core.runtime.Platform.getExtensionRegistry().getConfigurationElementsFor(point)) {
				if (element.getContributor().getName().startsWith("com.humanfactor.") && element.getAttribute("name") != null) {
					names.add(element.getAttribute("name"));
				}
			}
		}
		assertTrue(names.contains("Model Problems"), names.toString());
		assertEquals(List.of(), names.stream().filter(name -> name.startsWith("%")).toList());
	}

	private static boolean waitFor(long most, java.util.function.BooleanSupplier condition) throws InterruptedException {
		long end = System.currentTimeMillis() + most;
		while (!condition.getAsBoolean()) {
			if (System.currentTimeMillis() > end) {
				return false;
			}
			settle();
			Thread.sleep(20);
		}
		return true;
	}

	/** The texts of every item in the navigator's showing tree, fully expanded. */
	private static List<String> treeTexts(LibraryNavigator navigator) {
		TreeViewer viewer = navigator.getViewer();
		viewer.expandAll();
		List<String> texts = new ArrayList<>();
		collect(viewer.getTree().getItems(), texts);
		return texts;
	}

	private static void collect(org.eclipse.swt.widgets.TreeItem[] items, List<String> texts) {
		for (org.eclipse.swt.widgets.TreeItem item : items) {
			texts.add(item.getText());
			collect(item.getItems(), texts);
		}
	}

	@Test
	void laysOutItsBooksDetailsInSections() {
		List<Initialization.Page> pages = Initialization.fromAnnotations().getPages(Library.BOOK);
		assertEquals(List.of("Book", "Details"), pages.stream().map(Initialization.Page::title).toList());
		List<Initialization.Section> sections = pages.get(1).sections();
		assertEquals(List.of("Catalog", "Author"), sections.stream().map(Initialization.Section::title).toList());
		assertEquals(2, sections.get(0).columns());

		EObject book = EcoreUtil.create(Library.BOOK);
		EObject herbert = EcoreUtil.create(Library.WRITER);
		herbert.eSet(Library.WRITER.getEStructuralFeature("name"), "Frank Herbert");
		EObject library = EcoreUtil.create(Library.LIBRARY);
		library.eSet(Library.LIBRARY_WRITERS, List.of(herbert));
		InitializationForm form = new InitializationForm(book, library, pages, null);
		Field count = form.getPages().get(1).fields().get(3);
		assertEquals("Books by them", count.getLabel());
		assertNull(count.getFeature());
		assertFalse(count.isShown(), "shown only once an author is chosen");
		assertFalse(count.isEditable());
		form.getPages().get(1).fields().get(2).setValue(herbert);
		assertTrue(count.isShown());
		assertEquals("1", count.getText(), "choosing the author makes the new book one of theirs");
	}

	@Test
	void drawsItsWritersAndTheirBooks() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("drawn.library").toString()));
		EditingDomain domain = document.getEditingDomain();
		EObject library = document.getRoot();
		EObject herbert = EcoreUtil.create(Library.WRITER);
		herbert.eSet(Library.WRITER.getEStructuralFeature("name"), "Frank Herbert");
		EObject dune = EcoreUtil.create(Library.BOOK);
		dune.eSet(Library.BOOK.getEStructuralFeature("title"), "Dune");
		dune.eSet(Library.BOOK.getEStructuralFeature("author"), herbert);
		EObject anonymous = EcoreUtil.create(Library.BOOK);
		anonymous.eSet(Library.BOOK.getEStructuralFeature("title"), "Beowulf");
		domain.getCommandStack().execute(AddCommand.create(domain, library, Library.LIBRARY_WRITERS, herbert));
		domain.getCommandStack()
				.execute(AddCommand.create(domain, library, Library.LIBRARY_BOOKS, List.of(dune, anonymous)));

		// Open Diagram on the Window menu offers the diagram in model/library.vernacular.
		org.eclipse.jface.action.MenuManager open = com.humanfactor.emf.vernacular.diagram.ui.OpenDiagramItems.items(page(),
				document, library);
		assertNotNull(open);
		org.eclipse.jface.action.IAction writersAndBooks = ((org.eclipse.jface.action.ActionContributionItem) open
				.getItems()[0]).getAction();
		assertEquals("Writers and books", writersAndBooks.getText());
		writersAndBooks.run();
		settle();
		com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor editor = (com.humanfactor.emf.vernacular.diagram.ui.DiagramEditor) page()
				.getActiveEditor();
		assertEquals(3, editor.getContent().nodes().size(), "a writer and two books");
		assertEquals(1, editor.getContent().edges().size(), "Dune to its author");
		assertEquals(com.humanfactor.emf.vernacular.edit.diagram.NodeShape.ELLIPSE,
				editor.getContent().nodes().stream().filter(node -> node.object() == herbert).findFirst()
						.orElseThrow().style().shape());
		org.eclipse.swt.graphics.RGB red = new org.eclipse.swt.graphics.RGB(0xb4, 0x23, 0x18);
		assertEquals(red, editor.getFigure(anonymous).getForegroundColor().getRGB(), "a book without an author");
		assertFalse(red.equals(editor.getFigure(dune).getForegroundColor().getRGB()));

		List<String> tools = new ArrayList<>();
		for (Object drawer : editor.getPalette().getChildren()) {
			if (drawer instanceof org.eclipse.gef.palette.PaletteDrawer entries) {
				for (Object entry : entries.getChildren()) {
					tools.add(((org.eclipse.gef.palette.PaletteEntry) entry).getLabel());
				}
			}
		}
		assertEquals(List.of("Writer", "Book", "Author"), tools);

		// Drawing a line from Beowulf to Frank Herbert makes him its author, as the palette's Author tool does.
		domain.getCommandStack().execute(com.humanfactor.emf.vernacular.diagram.ui.DiagramCommands.connect(domain,
				editor.getDiagram().edges().get(0), anonymous, herbert));
		settle();
		assertSame(herbert, anonymous.eGet(Library.BOOK.getEStructuralFeature("author")));
		assertEquals(2, editor.getContent().edges().size());
		assertFalse(red.equals(editor.getFigure(anonymous).getForegroundColor().getRGB()), "attributed now");
		assertEquals(2, herbert.eGet(Library.WRITER_BOOK_COUNT));
		page().closeEditor(editor, false);
	}

	@Test
	void flagsBooksWithoutAnAuthorUnlessThePreferenceIsOff() {
		Preferences preferences = Preferences.getDefault();
		assertTrue(preferences.getBoolean("flagUnattributed"), "declared in model/library.vernacular");
		com.humanfactor.emf.vernacular.edit.decorate.Decorator decorator = com.humanfactor.emf.vernacular.edit.Presentation.fromAnnotations()
				.getDecorators(Library.BOOK).get(0);
		EObject anonymous = EcoreUtil.create(Library.BOOK);
		assertNotNull(decorator.apply(anonymous));
		try {
			preferences.set("flagUnattributed", false);
			assertNull(decorator.apply(anonymous), "the preference turns the mark off");
		} finally {
			preferences.reset("flagUnattributed");
		}
	}

	@Test
	void warnsBeforeSavingBooksWithoutAnAuthor() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("warn.library").toString()));
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(AddCommand.create(domain, document.getRoot(), Library.LIBRARY_BOOKS,
				List.of(EcoreUtil.create(Library.BOOK), EcoreUtil.create(Library.BOOK))));
		List<List<String>> asked = new ArrayList<>();
		document.setSaveConfirmer(warnings -> {
			asked.add(warnings);
			return false;
		});
		try {
			Diagnostic result = document.save();
			assertEquals(Diagnostic.CANCEL, result.getSeverity());
			assertEquals(List.of(List.of("2 books have no author.")), asked);
			assertTrue(document.isDirty());
		} finally {
			document.setSaveConfirmer(warnings -> true);
		}
	}

	@Test
	void importsAndExportsBooksAsCsv() throws Exception {
		document.createNew(URI.createFileURI(folder.resolve("csv.library").toString()));
		assertEquals(List.of(BooksCsv.IMPORTER), document.getImporters());
		assertEquals(List.of(BooksCsv.EXPORTER), document.getExporters());
		Path in = folder.resolve("in.csv");
		Files.writeString(in, """
				title,isbn,pages,category,author
				Dune,9780441013593,412,Fiction,Frank Herbert
				"Children of Dune, the Third",,444,,Frank Herbert
				""");
		Diagnostic imported = document.importFrom(BooksCsv.IMPORTER, URI.createFileURI(in.toString()));
		assertTrue(imported.getSeverity() < Diagnostic.ERROR, imported::getMessage);
		EObject library = document.getRoot();
		assertEquals(1, ((List<?>) library.eGet(Library.LIBRARY_WRITERS)).size(), "one new writer for both");
		List<?> books = (List<?>) library.eGet(Library.LIBRARY_BOOKS);
		assertEquals(2, books.size());
		assertEquals("Children of Dune, the Third",
				((EObject) books.get(1)).eGet(Library.BOOK.getEStructuralFeature("title")));
		document.getEditingDomain().getCommandStack().undo();
		assertEquals(0, ((List<?>) library.eGet(Library.LIBRARY_BOOKS)).size(), "one Undo reverses the import");
		document.getEditingDomain().getCommandStack().redo();

		Path out = folder.resolve("out.csv");
		Diagnostic exported = document.exportTo(BooksCsv.EXPORTER, URI.createFileURI(out.toString()));
		assertTrue(exported.getSeverity() < Diagnostic.ERROR, exported::getMessage);
		assertEquals("""
				title,isbn,pages,category,author
				Dune,9780441013593,412,Fiction,Frank Herbert
				"Children of Dune, the Third",,444,Fiction,Frank Herbert
				""", Files.readString(out), "a category not given is Fiction, the first");
	}
}
