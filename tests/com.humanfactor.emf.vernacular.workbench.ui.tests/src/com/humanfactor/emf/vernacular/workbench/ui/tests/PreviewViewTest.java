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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.ui.ShownDocument;
import com.humanfactor.emf.vernacular.edit.ui.table.Column;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.PreviewView;
import com.humanfactor.emf.vernacular.workbench.ui.VernacularPerspective;

/** The preview of the application whose model file is being edited. */
class PreviewViewTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private PreviewView view;
	private final List<IStatus> logged = new ArrayList<>();
	private final ILogListener log = (status, plugin) -> logged.add(status);

	@BeforeEach
	void showPreview() throws Exception {
		Platform.addLogListener(log);
		view = (PreviewView) page().showView(PreviewView.ID);
		settle();
	}

	@AfterEach
	void hidePreview() {
		page().hideView(view);
		settle();
		Platform.removeLogListener(log);
		assertEquals(List.of(), logged.stream().filter(status -> status.getException() != null).toList());
	}

	private static VernacularModel model(ModelFileEditor editor) {
		return (VernacularModel) editor.getDocument().getRoot();
	}

	private static ClassLanguage language(ModelFileEditor editor, String name) {
		return model(editor).getLanguage().stream().filter(each -> name.equals(each.getName())).findFirst().orElseThrow();
	}

	private static void set(ModelFileEditor editor, EObject owner, EStructuralFeature feature, Object value) {
		EditingDomain domain = editor.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, owner, feature, value));
		settle();
	}

	private static List<String> texts(TreeViewer viewer) {
		List<String> texts = new ArrayList<>();
		for (TreeItem item : viewer.getTree().getItems()) {
			texts.add(item.getText());
		}
		return texts;
	}

	private void select(String className) {
		for (var all = view.getPreview().getRoot().eAllContents(); all.hasNext();) {
			EObject next = all.next();
			if (next.eClass().getName().equals(className)) {
				view.getViewer().setSelection(new StructuredSelection(next), true);
				settle();
				return;
			}
		}
	}

	/** Whether the form's first field, a name, takes text. */
	private boolean canType() {
		Text name = (Text) view.getForm().getValueField(view.getForm().getForm().getFields().get(0)).getControl();
		return name.isEnabled() && name.getEditable();
	}

	@Test
	void saysWhatToOpen() throws Exception {
		assertEquals(PreviewView.NO_FILE, view.getNote());
		assertNull(view.getPreview());
		ModelFileEditor editor = open(librarian());
		assertNotNull(view.getPreview());
		page().closeEditor(editor, false);
		settle();
		assertEquals(PreviewView.NO_FILE, view.getNote());
		assertNull(view.getPreview());
	}

	@Test
	void showsLibrariansNavigatorFormAndTable() throws Exception {
		ModelFileEditor editor = open(librarian());
		assertEquals(List.of("People", "Holdings"), view.getTabTitles());
		assertTrue(texts(view.getViewer()).get(0).startsWith("Writer 1"), texts(view.getViewer()).toString());
		assertNotNull(view.getForm());
		assertEquals("writers", view.getTable().getReference().getName());
		assertEquals("Objects made up from the model. Changes to them aren't saved."
				+ " Computed by code, so only placeholders here: Writer's book count.", view.getNote());
		assertSame(editor.getDocument(), ShownDocument.of(page()), "the preview isn't what the other views are about");
		assertNull(view.getSite().getSelectionProvider());
	}

	@Test
	void followsEachChangeAndUndo() throws Exception {
		ModelFileEditor editor = open(librarian());
		EObject shown = view.getForm().getForm().getObject();
		String before = texts(view.getViewer()).get(0);
		set(editor, language(editor, "Writer"), P.getClassLanguage_Label(), "Author {name}");
		assertEquals("Author Writer 1", texts(view.getViewer()).get(0));
		assertSame(shown, view.getForm().getForm().getObject(), "the same objects, still selected");
		assertEquals(shown, view.getViewer().getStructuredSelection().getFirstElement());
		set(editor, language(editor, "Writer"), P.getClassLanguage_Label(), "Author {nam}");
		assertTrue(view.getNote().contains("1 setting with a mistake is left out."), view.getNote());
		editor.getEditingDomain().getCommandStack().undo();
		editor.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals(before, texts(view.getViewer()).get(0));
		assertFalse(view.getNote().contains("mistake"));

		var tab = model(editor).getNavigation().stream().flatMap(each -> each.getTabs().stream()).findFirst().orElseThrow();
		set(editor, tab, P.getNavigatorTab_Title(), "Authors");
		assertEquals(List.of("Authors", "Holdings"), view.getTabTitles());
		assertEquals(shown, view.getViewer().getStructuredSelection().getFirstElement());
	}

	@Test
	void showsTheRootAboveTheListsWhenTheSettingIsTurnedOn() throws Exception {
		ModelFileEditor editor = open(librarian());
		EObject shown = view.getForm().getForm().getObject();
		List<String> before = texts(view.getViewer());
		var library = model(editor).getNavigation().stream().filter(each -> "Library".equals(each.getName())).findFirst()
				.orElseThrow();
		set(editor, library, P.getClassNavigation_ShowRoot(), true);
		assertEquals(1, view.getViewer().getTree().getItemCount());
		TreeItem root = view.getViewer().getTree().getItem(0);
		assertSame(view.getPreview().getRoot(), root.getData());
		assertTrue(root.getExpanded());
		assertEquals(before.size(), root.getItemCount());
		assertEquals(shown, view.getViewer().getStructuredSelection().getFirstElement(), "still selected");
		editor.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals(before, texts(view.getViewer()));
	}

	@Test
	void theTableFollowsItsColumns() throws Exception {
		ModelFileEditor editor = open(librarian());
		view.showMadeUpObjects();
		ClassTables books = model(editor).getTables().stream().filter(each -> "Book".equals(each.getName())).findFirst()
				.orElseThrow();
		// Books are on the second tab.
		((org.eclipse.swt.custom.CTabFolder) view.getViewer().getControl().getParent()).setSelection(1);
		select("Book");
		assertEquals("books", view.getTable().getReference().getName());
		int columns = view.getTable().getColumns().size();
		EList<?> declared = books.getColumns();
		EditingDomain domain = editor.getEditingDomain();
		domain.getCommandStack().execute(RemoveCommand.create(domain, declared.get(declared.size() - 1)));
		settle();
		assertEquals(columns - 1, view.getTable().getColumns().size(),
				view.getTable().getColumns().stream().map(Column::toString).toList().toString());
	}

	@Test
	void leavesTheEditorAlone() throws Exception {
		ModelFileEditor editor = open(librarian());
		editor.getViewer().setSelection(new StructuredSelection(language(editor, "Writer")));
		settle();
		Control form = editor.getForm().getFormControl().getControl();
		set(editor, language(editor, "Writer"), P.getClassLanguage_Label(), "Author {name}");
		assertFalse(form.isDisposed(), "the form being typed in isn't made afresh");
		assertSame(form, editor.getForm().getFormControl().getControl());
	}

	@Test
	void followsTheModel() throws Exception {
		file("model/shop.ecore", ecore("shop", "Shop", ""));
		open(file("model/shop.vernacular", settings("shop", "<language name=\"Shop\" label=\"{name}\"/>")));
		assertEquals("Shop", view.getPreview().getRoot().eClass().getName());
		assertEquals(List.of(), view.getTabTitles());
		file("model/shop.ecore", ecore("shop", "Shop", "<eStructuralFeatures xsi:type=\"ecore:EReference\" name=\"parts\""
				+ " upperBound=\"-1\" containment=\"true\" eType=\"#//Shop\"/>"));
		settle();
		assertEquals(List.of("Parts"), view.getTabTitles());
		assertEquals("Shop 2", texts(view.getViewer()).get(0));
	}

	@Test
	void keepsWhatItShowedWhileTheFileCannotBeRead() throws Exception {
		IFile file = librarian();
		byte[] good = file.getContents().readAllBytes();
		open(file);
		file("model/library.vernacular", "<broken");
		settle();
		assertEquals(List.of("People", "Holdings"), view.getTabTitles());
		file("model/library.vernacular", new String(good, StandardCharsets.UTF_8).replace("title=\"Holdings\"",
				"title=\"Shelves\"")
				.getBytes(StandardCharsets.UTF_8));
		settle();
		assertEquals(List.of("People", "Shelves"), view.getTabTitles());
	}

	@Test
	void showsADocumentReadOnly() throws Exception {
		ModelFileEditor editor = open(librarian());
		IFile document = file("city.library", """
				<?xml version="1.0" encoding="UTF-8"?>
				<library:Library xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:library="http://www.humanfactor.com/vernacular/library/2.0.0">
				  <writers name="Frank Herbert"/>
				</library:Library>
				""");
		view.showDocument(URI.createPlatformResourceURI(document.getFullPath().toString(), true));
		settle();
		assertTrue(texts(view.getViewer()).get(0).startsWith("Frank Herbert"), texts(view.getViewer()).toString());
		assertTrue(view.getNote().startsWith("city.library, read-only."), view.getNote());
		assertFalse(canType());
		set(editor, language(editor, "Writer"), P.getClassLanguage_Label(), "Author {name}");
		assertEquals("Author Frank Herbert", texts(view.getViewer()).get(0), "it follows the settings too");

		view.showDocument(URI.createPlatformResourceURI("/app/model/library.vernacular", true));
		assertTrue(view.getNote().startsWith("library.vernacular can't be shown. "), view.getNote());
		assertTrue(view.getNote().contains("city.library, read-only."), "what was shown stays");
		view.showMadeUpObjects();
		settle();
		assertEquals("Author Writer 1", texts(view.getViewer()).get(0));
		assertTrue(canType(), "made-up objects can be tried out");
	}

	private void showHoldings() {
		((org.eclipse.swt.custom.CTabFolder) view.getViewer().getControl().getParent()).setSelection(1);
	}

	/** The items the context menu offers now, submenus' as {@code New Child/Book}. */
	private Map<String, IAction> menu() {
		MenuManager manager = new MenuManager();
		view.getMenu().menuAboutToShow(manager);
		Map<String, IAction> items = new LinkedHashMap<>();
		collect(manager, "", items);
		return items;
	}

	private static void collect(IMenuManager menu, String path, Map<String, IAction> items) {
		for (IContributionItem item : menu.getItems()) {
			if (item instanceof IMenuManager submenu) {
				collect(submenu, path + ((MenuManager) submenu).getMenuText().replace("&", "") + "/", items);
			} else if (item instanceof ActionContributionItem action) {
				items.put(path + action.getAction().getText().replace("&", ""), action.getAction());
			}
		}
	}

	@Test
	void newOpensTheClasssWizardOnTheSample() throws Exception {
		open(librarian());
		showHoldings();
		select("Book");
		EObject library = view.getPreview().getRoot();
		List<EObject> before = List.copyOf(library.eContents());
		IAction book = menu().entrySet().stream().filter(each -> each.getKey().startsWith("New Sibling/"))
				.filter(each -> each.getKey().contains("Book")).findFirst().orElseThrow().getValue();
		assertEquals(List.of("Cancel"), runWizard(book, "Cancel"));
		assertEquals(before, library.eContents());
		assertEquals(List.of("Finish"), runWizard(book, "Finish"));
		List<EObject> added = new ArrayList<>(library.eContents());
		added.removeAll(before);
		assertEquals(1, added.size());
		assertSame(added.get(0), view.getForm().getForm().getObject(), "the new object is selected");
	}

	/** Runs an action that opens a wizard, and presses a button in it; gives the buttons pressed. */
	private List<String> runWizard(IAction action, String button) {
		List<String> pressed = new ArrayList<>();
		Display display = Display.getCurrent();
		display.timerExec(200, () -> {
			for (Shell shell : display.getShells()) {
				if (shell.getData() instanceof WizardDialog dialog) {
					if (press(shell, button)) {
						pressed.add(button);
					} else {
						dialog.close();
					}
				}
			}
		});
		action.run();
		settle();
		return pressed;
	}

	private static boolean press(Composite parent, String text) {
		for (Control child : parent.getChildren()) {
			if (child instanceof Button button && button.getText().replace("&", "").equals(text) && button.isEnabled()) {
				button.notifyListeners(SWT.Selection, null);
				return true;
			}
			if (child instanceof Composite composite && press(composite, text)) {
				return true;
			}
		}
		return false;
	}

	@Test
	void runsActionsThatSetValuesAndListsThoseThatNeedCode() throws Exception {
		open(librarian());
		showHoldings();
		EObject book = null;
		for (EObject each : view.getPreview().getRoot().eContents()) {
			if (each.eClass().getName().equals("Book")
					&& "Fiction".equals(String.valueOf(each.eGet(each.eClass().getEStructuralFeature("category"))))) {
				book = each;
			}
		}
		view.getViewer().setSelection(new StructuredSelection(book), true);
		settle();
		menu().get("File Under Science").run();
		settle();
		assertEquals("Science", String.valueOf(book.eGet(book.eClass().getEStructuralFeature("category"))));
		menu().entrySet().stream().filter(each -> each.getKey().startsWith("Undo")).findFirst().orElseThrow().getValue()
				.run();
		settle();
		assertEquals("Fiction", String.valueOf(book.eGet(book.eClass().getEStructuralFeature("category"))));

		((org.eclipse.swt.custom.CTabFolder) view.getViewer().getControl().getParent()).setSelection(0);
		select("Writer");
		IAction addBook = menu().entrySet().stream().filter(each -> each.getKey().startsWith("Not Run in the Preview/"))
				.findFirst().orElseThrow().getValue();
		assertFalse(addBook.isEnabled());
		assertTrue(addBook.getToolTipText().contains("code"), addBook.getToolTipText());
	}

	@Test
	void showsTheProblemsOfTheModelsRules() throws Exception {
		open(librarian());
		EObject writer = view.getForm().getForm().getObject();
		EStructuralFeature name = writer.eClass().getEStructuralFeature("name");
		assertNull(view.getForm().getForm().getProblem(view.getForm().getForm().getField(name)));
		var before = view.getViewer().getTree().getItem(0).getImage();
		EditingDomain domain = view.getPreview().getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, writer, name, ""));
		settle();
		assertNotNull(view.getForm().getForm().getProblem(view.getForm().getForm().getField(name)));
		assertNotEquals(before, view.getViewer().getTree().getItem(0).getImage(), "the problem's overlay");
		domain.getCommandStack().undo();
		settle();
		assertNull(view.getForm().getForm().getProblem(view.getForm().getForm().getField(name)));
		assertEquals(before, view.getViewer().getTree().getItem(0).getImage());
	}

	@Test
	void showsTheDiagramOfWhatIsSelectedOrContainsIt() throws Exception {
		ModelFileEditor editor = open(librarian());
		assertNull(view.getDiagram(), "it isn't made until its tab shows");
		view.showDetail(PreviewView.DIAGRAM);
		settle();
		assertEquals("Writers and books", view.getDiagram().getDiagram().name());
		assertSame(view.getPreview().getRoot(), view.getDiagram().getRoot());
		EObject writer = view.getForm().getForm().getObject();
		assertEquals(List.of(writer), ((IStructuredSelection) view.getDiagram().getSelectionProvider().getSelection()).toList());

		EObject book = view.getPreview().getRoot().eContents().stream().filter(each -> each.eClass().getName().equals("Book"))
				.findFirst().orElseThrow();
		view.getDiagram().getSelectionProvider().setSelection(new StructuredSelection(book));
		settle();
		assertSame(book, view.getForm().getForm().getObject(), "the form follows the diagram");

		Point moved = new Point(400, 300);
		view.getDiagram().move(book, moved);
		var pane = view.getDiagram();
		var diagram = model(editor).getDiagrams().get(0).getDiagrams().get(0);
		var books = diagram.getNodes().get(1);
		set(editor, books, P.getNodeSettings_Background(), "#102030");
		assertSame(pane, view.getDiagram(), "it follows the settings");
		assertEquals(moved, view.getDiagram().getLocation(book));
		assertEquals(0x10, view.getDiagram().getFigure(book).getBackgroundColor().getRed());

		set(editor, diagram, P.getDiagramSettings_Name(), "Everything");
		assertEquals("Everything", view.getDiagram().getDiagram().name());
		EditingDomain domain = editor.getEditingDomain();
		domain.getCommandStack().execute(RemoveCommand.create(domain, diagram));
		settle();
		assertNull(view.getDiagram());
	}

	@Test
	void closesWithItsFileWhateverItShows() throws Exception {
		ModelFileEditor editor = open(librarian());
		view.showDetail(PreviewView.DIAGRAM);
		settle();
		showHoldings();
		select("Book");
		((org.eclipse.swt.custom.CTabFolder) view.getViewer().getControl().getParent()).setSelection(0);
		// As this tab goes, the next one shows the book, whose made-up ISBN is a problem that goes away with the model.
		page().closeEditor(editor, false);
		settle();
		assertNull(view.getPreview());
		assertNull(view.getForm());
		assertNull(view.getDiagram());
	}

	@Test
	void showsWhatIsLeftAfterADelete() throws Exception {
		open(librarian());
		view.showDetail(PreviewView.DIAGRAM);
		settle();
		EObject writer = view.getForm().getForm().getObject();
		EditingDomain domain = view.getPreview().getEditingDomain();
		domain.getCommandStack().execute(RemoveCommand.create(domain, writer));
		settle();
		assertNotSame(writer, view.getForm().getForm().getObject());
		assertNull(view.getDiagram().getFigure(writer));
	}

	@Test
	void isInThePerspective() throws Exception {
		var before = page().getPerspective();
		page().setPerspective(PlatformUI.getWorkbench().getPerspectiveRegistry()
				.findPerspectiveWithId(VernacularPerspective.ID));
		settle();
		try {
			assertTrue(page().isPartVisible(page().findView(PreviewView.ID)));
		} finally {
			// Or it keeps its views, and what they show, for the tests that follow.
			page().closePerspective(page().getPerspective(), false, false);
			page().setPerspective(before);
		}
	}
}
