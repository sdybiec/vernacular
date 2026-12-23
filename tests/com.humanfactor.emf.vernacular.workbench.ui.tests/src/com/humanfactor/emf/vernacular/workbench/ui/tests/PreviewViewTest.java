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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Control;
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

	@BeforeEach
	void showPreview() throws Exception {
		view = (PreviewView) page().showView(PreviewView.ID);
		settle();
	}

	@AfterEach
	void hidePreview() {
		page().hideView(view);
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

	@Test
	void isInThePerspective() throws Exception {
		var before = page().getPerspective();
		page().setPerspective(PlatformUI.getWorkbench().getPerspectiveRegistry()
				.findPerspectiveWithId(VernacularPerspective.ID));
		settle();
		try {
			assertTrue(page().isPartVisible(page().findView(PreviewView.ID)));
		} finally {
			page().setPerspective(before);
		}
	}
}
