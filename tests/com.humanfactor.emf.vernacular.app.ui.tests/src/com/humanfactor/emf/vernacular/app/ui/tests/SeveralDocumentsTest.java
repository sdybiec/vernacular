/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ContentsView;
import com.humanfactor.emf.vernacular.app.ui.DocumentHost;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import com.humanfactor.emf.vernacular.app.ui.FindView;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelNavigator;
import com.humanfactor.emf.vernacular.app.ui.ModelTreeTableEditor;
import com.humanfactor.emf.vernacular.app.ui.ShownDocument;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

/**
 * Several documents open in one window of a workbench that isn't a Vernacular
 * application, such as the Eclipse IDE: each has an editor, and one navigator
 * and the other views show the one the user works in.
 */
@ExtendWith(NamedControls.class)
class SeveralDocumentsTest {

	private static final String NAVIGATOR = "com.humanfactor.emf.vernacular.app.ui.tests.following";

	private final LibraryModel m = LibraryModel.INSTANCE;
	private final List<PresentationAdapterFactory> factories = new ArrayList<>();
	private final List<ModelDocument> documents = new ArrayList<>();
	private IWorkbenchPage page;
	private FollowingNavigator navigator;
	private ModelDocument city;
	private ModelDocument town;
	private EObject dune;
	private EObject emma;
	private IEditorPart cityEditor;
	private IEditorPart townEditor;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() throws Exception {
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		dune = m.newBook("Dune");
		emma = m.newBook("Emma");
		city = document("city", "Frank Herbert", dune);
		town = document("town", "Jane Austen", emma);
		navigator = (FollowingNavigator) page.showView(NAVIGATOR);
	}

	private ModelDocument document(String name, String writer, EObject book) {
		PresentationAdapterFactory factory = new PresentationAdapterFactory(new ReflectiveItemProviderAdapterFactory(),
				Presentation.empty().label(m.book, "{title}").label(m.writer, "{name}"));
		factories.add(factory);
		ModelDocument document = new ModelDocument(m.library, factory, DeletionRules.clearAll());
		documents.add(document);
		document.enableValidation(new VernacularValidator(new ValidatorRegistry()));
		EObject library = m.newLibrary(name);
		m.writers(library).add(m.newWriter(writer));
		m.books(library).add(book);
		document.createNew(URI.createFileURI(folder.resolve(name + ".library").toString()), library);
		document.save();
		return document;
	}

	private void openEditors() throws Exception {
		cityEditor = ModelTreeTableEditor.open(page, city);
		townEditor = ModelTreeTableEditor.open(page, town);
		settle();
	}

	@AfterEach
	void tearDown() {
		documents.forEach(ModelDocument::close);
		page.closeAllEditors(false);
		for (String id : List.of(FormView.ID, ContentsView.ID, FindView.ID, ProblemsView.ID, NAVIGATOR)) {
			IViewPart view = page.findView(id);
			if (view != null) {
				page.hideView(view);
			}
		}
		factories.forEach(PresentationAdapterFactory::dispose);
	}

	@Test
	void theNavigatorIsEmptyUntilAModelOpens() throws Exception {
		assertNull(navigator.getShownDocument());
		assertNull(ShownDocument.of(page));
		assertEquals(ModelNavigator.NO_DOCUMENT, navigator.getContentDescription());
		assertEquals(List.of(), navigator.getTabs());
		assertNull(navigator.getAdapter(ModelDocument.class));
		assertNull(navigator.getEditingDomain());
		assertFalse(navigator.isDirty());

		openEditors();
		assertSame(town, navigator.getShownDocument());
		assertEquals("", navigator.getContentDescription());
		assertEquals(2, navigator.getTabs().size());
	}

	@Test
	void theNavigatorShowsTheModelOfTheEditorUsedLastAsItWasLeft() throws Exception {
		openEditors();
		page.activate(cityEditor);
		assertSame(city, navigator.getShownDocument());
		page.activate(navigator);
		assertSame(city, navigator.getShownDocument(), "the navigator itself changes nothing");
		navigator.selectReveal(new StructuredSelection(dune));
		String books = navigator.getShowingTab().title();
		assertEquals("Books", books);

		page.activate(townEditor);
		assertSame(town, navigator.getShownDocument());
		assertSame(town.getRoot(), navigator.getViewer().getInput());
		assertEquals("Writers", navigator.getShowingTab().title(), "not looked at yet");
		assertTrue(navigator.getViewer().getSelection().isEmpty());

		page.activate(cityEditor);
		assertEquals(books, navigator.getShowingTab().title());
		assertEquals(List.of(dune), ((IStructuredSelection) navigator.getViewer().getSelection()).toList());
	}

	@Test
	void closingAnEditorShowsAnother() throws Exception {
		openEditors();
		assertSame(town, navigator.getShownDocument());
		page.activate(navigator);
		page.closeEditor(townEditor, false);
		assertSame(city, navigator.getShownDocument());
		assertSame(city, ShownDocument.of(page));
		page.closeEditor(cityEditor, false);
		assertNull(navigator.getShownDocument());
		assertEquals(ModelNavigator.NO_DOCUMENT, navigator.getContentDescription());
		settle();
	}

	@Test
	void saveAndUndoActInTheModelShown() throws Exception {
		openEditors();
		rename(dune, city, "Dune Messiah");
		rename(emma, town, "Persuasion");
		page.activate(cityEditor);
		page.activate(navigator);
		settle();
		assertTrue(navigator.isDirty());

		run("org.eclipse.ui.edit.undo");
		assertEquals("Dune", dune.eGet(m.bookTitle));
		assertEquals("Persuasion", emma.eGet(m.bookTitle), "the other model's own history");
		run("org.eclipse.ui.edit.redo");
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));

		run("org.eclipse.ui.file.save");
		assertFalse(city.isDirty());
		assertTrue(town.isDirty(), "only the model shown is saved");
		assertTrue(Files.readString(folder.resolve("city.library")).contains("Dune Messiah"));
	}

	@Test
	void closingAChangedModelsEditorAsksThoughTheNavigatorShowsIt() throws Exception {
		openEditors();
		rename(emma, town, "Persuasion");
		settle();
		assertSame(town, navigator.getShownDocument());
		List<String> asked = new ArrayList<>();
		cancelNextDialog(asked);
		assertFalse(page.closeEditor(townEditor, true), "cancelled");
		assertEquals(1, asked.size(), "asked about the unsaved changes");
		assertTrue(town.isDirty());
	}

	@Test
	void findSearchesTheModelShownAndOpensItsMatches() throws Exception {
		openEditors();
		FindView find = (FindView) page.showView(FindView.ID);
		find.show(town, town.getFinder().find(town.getRoot(), FindQuery.text("Emma"), town.getLabelAdapterFactory()));
		page.activate(cityEditor);
		assertSame(city, navigator.getShownDocument());

		find.open(find.getResult().matches().get(0));
		settle();
		assertSame(town, navigator.getShownDocument(), "the match's model is shown");
		assertSame(navigator, page.getActivePart());
		assertEquals(List.of(emma), ((IStructuredSelection) navigator.getViewer().getSelection()).toList());
	}

	@Test
	void theFindCommandAsksThroughTheDocumentsHost() throws Exception {
		openEditors();
		List<String> offered = new ArrayList<>();
		Interaction interaction = (Interaction) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { Interaction.class }, (proxy, method, arguments) -> {
					assertEquals("askFind", method.getName());
					offered.add((String) arguments[1]);
					return null;
				});
		DocumentHost.connect(city, () -> page.getWorkbenchWindow().getShell(), interaction);
		page.activate(cityEditor);
		page.activate(navigator);
		navigator.selectReveal(new StructuredSelection(dune));
		settle();
		run("org.eclipse.ui.edit.findReplace");
		assertEquals(List.of("Dune"), offered);
	}

	@Test
	void propertiesAreThoseOfTheModelShown() throws Exception {
		openEditors();
		page.activate(cityEditor);
		DocumentPropertySheetPage sheet = (DocumentPropertySheetPage) navigator.getAdapter(IPropertySheetPage.class);
		Shell shell = new Shell(Display.getCurrent());
		try {
			sheet.createControl(shell);
			Tree tree = (Tree) sheet.getControl();
			sheet.selectionChanged(navigator, new StructuredSelection(dune));
			assertSame(city, sheet.getDocument());
			assertTrue(values(tree).contains("Dune"), () -> values(tree).toString());

			// The Properties view keeps one page per part, so the navigator's page changes with it.
			page.activate(townEditor);
			sheet.selectionChanged(navigator, new StructuredSelection(emma));
			assertSame(town, sheet.getDocument());
			assertSame(town.getEditingDomain().getAdapterFactory(),
					sheet.getPropertySourceProvider().getAdapterFactory());
			assertTrue(values(tree).contains("Emma"), () -> values(tree).toString());
			rename(emma, town, "Persuasion");
			settle();
			assertTrue(values(tree).contains("Persuasion"), () -> values(tree).toString());
			town.close();
			settle();
			sheet.dispose();
		} finally {
			shell.dispose();
		}
	}

	private static List<String> values(Tree tree) {
		return Arrays.stream(tree.getItems()).map(item -> item.getText(1)).toList();
	}

	@Test
	void problemsAreThoseOfTheModelShown() throws Exception {
		openEditors();
		ProblemsView problems = (ProblemsView) page.showView(ProblemsView.ID);
		page.activate(navigator);
		settle();
		assertSame(town.getValidation().getTracker(), tracker(problems));
		page.closeEditor(townEditor, false);
		settle();
		assertSame(city.getValidation().getTracker(), tracker(problems), "though the navigator stayed active");
		page.closeEditor(cityEditor, false);
		settle();
		assertNull(problems.getTable().getInput());
	}

	private static ValidationTracker tracker(ProblemsView problems) {
		assertNotNull(problems.getTable().getInput());
		return problems.getTable().getInput().getTracker();
	}

	@Test
	void theFormUndoesInItsModelTextStillBeingTypedFirst() throws Exception {
		openEditors();
		FormView form = (FormView) page.showView(FormView.ID);
		rename(dune, city, "Dune Messiah");
		page.activate(cityEditor);
		page.activate(navigator);
		navigator.selectReveal(new StructuredSelection(dune));
		settle();
		page.activate(form);
		settle();
		Field field = form.getForm().getFields().stream().filter(f -> f.getFeature() == m.bookTitle).findFirst()
				.orElseThrow();
		Text title = (Text) form.getFormControl().getValueField(field).getControl();
		title.forceFocus();
		settle();
		title.setText("Children of Dune");
		run("org.eclipse.ui.edit.undo");
		settle();
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle), "what was being typed");
		run("org.eclipse.ui.edit.undo");
		assertEquals("Dune", dune.eGet(m.bookTitle));
	}

	@Test
	void contentsOpensAnElementAfterTheNavigatorMovedOn() throws Exception {
		openEditors();
		page.activate(cityEditor);
		ContentsView contents = (ContentsView) page.showView(ContentsView.ID);
		contents.show(city, navigator, city.getRoot());
		contents.setPinned(true);
		page.activate(townEditor);
		assertSame(town, navigator.getShownDocument());
		contents.getTreeViewer().expandAll();
		contents.getTreeViewer().setSelection(new StructuredSelection(dune));
		contents.getTreeViewer().getTree().notifyListeners(org.eclipse.swt.SWT.DefaultSelection,
				new org.eclipse.swt.widgets.Event());
		settle();
		assertSame(city, navigator.getShownDocument());
		assertEquals(List.of(dune), ((IStructuredSelection) navigator.getViewer().getSelection()).toList());
	}

	private void rename(EObject book, ModelDocument document, String title) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, book, m.bookTitle, title));
	}

	private void run(String command) throws Exception {
		settle();
		page.getWorkbenchWindow().getService(IHandlerService.class).executeCommand(command, null);
	}

	/** Closes the next dialog that opens, as Escape would. */
	private void cancelNextDialog(List<String> asked) {
		Display display = Display.getCurrent();
		Shell window = page.getWorkbenchWindow().getShell();
		long end = System.currentTimeMillis() + 20_000;
		display.timerExec(100, new Runnable() {
			@Override
			public void run() {
				for (Shell shell : display.getShells()) {
					if (shell != window && shell.isVisible() && shell.getParent() == window) {
						asked.add(shell.getText());
						shell.close();
						return;
					}
				}
				if (System.currentTimeMillis() < end) {
					display.timerExec(100, this);
				}
			}
		});
	}

	private static void settle() {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 200;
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
