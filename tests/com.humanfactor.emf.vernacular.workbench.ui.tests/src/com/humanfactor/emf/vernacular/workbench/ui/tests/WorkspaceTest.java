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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.part.FileEditorInput;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.file.ui.FileCheckJob;
import com.humanfactor.emf.vernacular.file.ui.FileChecks;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileNavigator;
import com.humanfactor.emf.vernacular.workbench.ui.VernacularPerspective;

/** What the editor does as the workspace changes around it, and what it does to the files. */
class WorkspaceTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private static final String SHOP = "<language name=\"Shop\" label=\"{name}\"/>";

	private IFile shop(String settings) throws Exception {
		file("model/shop.ecore", ecore("shop", "Shop", ""));
		return file("model/shop.vernacular", settings("shop", settings));
	}

	private static ClassLanguage language(ModelFileEditor editor) {
		return ((VernacularModel) editor.getDocument().getRoot()).getLanguage().get(0);
	}

	private static void label(ModelFileEditor editor, String label) {
		EditingDomain domain = editor.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, language(editor), P.getClassLanguage_Label(), label));
	}

	private static List<String> roots(ModelFileEditor editor) {
		return Arrays.stream(editor.getViewer().getTree().getItems()).map(item -> item.getText().strip()).toList();
	}

	@Test
	void openFilesAreApart() throws Exception {
		ModelFileEditor shop = open(shop(SHOP));
		file("model/people.ecore", ecore("people", "Person", ""));
		ModelFileEditor people = open(file("model/people.vernacular", settings("people", "<language name=\"Person\"/>")));
		assertEquals(List.of("Shop  Language"), roots(shop));
		assertEquals(List.of("Person  Language"), roots(people));
		label(shop, "{nam}");
		settle();
		assertTrue(shop.isDirty());
		assertFalse(people.isDirty());
		assertEquals(List.of(language(shop)), shop.getDocument().getValidation().getTracker().getObjectsWithProblems());
		assertEquals(List.of(), people.getDocument().getValidation().getTracker().getObjectsWithProblems());

		ModelFileNavigator navigator = (ModelFileNavigator) page().showView(ModelFileNavigator.ID);
		page().activate(shop);
		assertSame(shop.getDocument(), navigator.getShownDocument());
		page().activate(people);
		assertSame(people.getDocument(), navigator.getShownDocument());
	}

	@Test
	void twoEditorsOfAFileShareIt() throws Exception {
		IFile file = shop(SHOP);
		ModelFileEditor first = open(file);
		ModelFileEditor second = (ModelFileEditor) page().openEditor(new FileEditorInput(file), ModelFileEditor.ID, true,
				IWorkbenchPage.MATCH_NONE);
		assertNotSame(first, second);
		assertSame(first.getDocument(), second.getDocument());
		label(first, "{name}!");
		assertTrue(second.isDirty());
		page().closeEditor(first, false);
		settle();
		assertTrue(second.getDocument().isOpen());
		ModelDocument document = second.getDocument();
		page().closeEditor(second, false);
		assertFalse(document.isOpen());
		assertEquals("{name}", language(open(file)).getLabel(), "unsaved changes went with the last editor");
	}

	@Test
	void aTableKeepsTheFileOpen() throws Exception {
		ModelFileEditor editor = open(shop(SHOP));
		ModelDocument document = editor.getDocument();
		IEditorPart table = ModelTableEditor.open(page(), document, document.getRoot(), P.getVernacularModel_Language());
		label(editor, "{name}!");
		page().closeEditor(editor, false);
		settle();
		assertTrue(document.isOpen());
		assertTrue(table.isDirty(), "the table still has the change to save");
		page().closeEditor(table, false);
		settle();
		assertFalse(document.isOpen());
	}

	@Test
	void readsAFileThatChangesAgain() throws Exception {
		IFile file = shop(SHOP);
		ModelFileEditor editor = open(file);
		editor.getViewer().expandAll();
		editor.selectReveal(new StructuredSelection(language(editor)));
		shop("<language name=\"Shop\" label=\"{name}?\"/>");
		settle();
		assertEquals("{name}?", language(editor).getLabel());
		assertFalse(editor.isDirty());
		assertEquals(List.of(), interaction.reloadsAsked);
		assertEquals(List.of(language(editor)), editor.getViewer().getStructuredSelection().toList(), "as it was left");
		assertSame(language(editor), editor.getForm().getInput());
	}

	@Test
	void itsOwnSavesAreNotChanges() throws Exception {
		ModelFileEditor editor = open(shop(SHOP));
		Object root = editor.getDocument().getRoot();
		label(editor, "{name}!");
		page().saveEditor(editor, false);
		settle();
		assertSame(root, editor.getDocument().getRoot());
		assertTrue(editor.getEditingDomain().getCommandStack().canUndo());
	}

	@Test
	void asksBeforeReplacingUnsavedChanges() throws Exception {
		IFile file = shop(SHOP);
		ModelFileEditor editor = open(file);
		label(editor, "{name}!");
		shop("<language name=\"Shop\" label=\"{name}?\"/>");
		settle();
		assertEquals(List.of("shop.vernacular"), interaction.reloadsAsked);
		assertEquals("{name}!", language(editor).getLabel());
		page().saveEditor(editor, false);
		assertEquals(List.of(), interaction.warnings, "already answered");
		assertTrue(text(file).contains("{name}!"));

		label(editor, "{name}.");
		interaction.replace = true;
		shop("<language name=\"Shop\" label=\"{name}?\"/>");
		settle();
		assertEquals(2, interaction.reloadsAsked.size());
		assertEquals("{name}?", language(editor).getLabel());
		assertFalse(editor.isDirty());
	}

	@Test
	void asksWhenTheUserComesBackToIt() throws Exception {
		ModelFileEditor editor = open(shop(SHOP));
		label(editor, "{name}!");
		open(file("model/other.vernacular", settings("other", "")));
		shop("<language name=\"Shop\" label=\"{name}?\"/>");
		settle();
		assertEquals(List.of(), interaction.reloadsAsked);
		page().activate(editor);
		settle();
		assertEquals(List.of("shop.vernacular"), interaction.reloadsAsked);
	}

	@Test
	void followsTheModel() throws Exception {
		ModelFileEditor editor = open(shop(SHOP));
		label(editor, "{name} in {city}");
		settle();
		var tracker = editor.getDocument().getValidation().getTracker();
		assertEquals(1, tracker.getObjectsWithProblems().size());
		file("model/shop.ecore", ecore("shop", "Shop", "<eStructuralFeatures xsi:type=\"ecore:EAttribute\" name=\"city\""
				+ " eType=\"ecore:EDataType http://www.eclipse.org/emf/2002/Ecore#//EString\"/>"));
		settle();
		assertEquals(List.of(), tracker.getObjectsWithProblems());
		assertTrue(editor.isDirty(), "the changes stay");
		editor.getViewer().expandAll();
		assertTrue(Arrays.stream(editor.getViewer().getTree().getItem(0).getItems())
				.anyMatch(item -> item.getText().startsWith("city")));
	}

	@Test
	void opensAFileWhoseModelIsNotThereYet() throws Exception {
		ModelFileEditor editor = open(file("model/shop.vernacular", settings("shop", SHOP)));
		assertEquals("No model in the workspace has package http://example.org/shop, so names can't be offered or checked.",
				editor.getNotice());
		assertTrue(roots(editor).contains("Language"), () -> roots(editor).toString());
		editor.selectReveal(new StructuredSelection(language(editor)));
		settle();
		assertSame(language(editor), editor.getForm().getInput(), "its settings can be edited all the same");
		file("model/shop.ecore", ecore("shop", "Shop", ""));
		settle();
		assertNull(editor.getNotice());
		assertEquals(List.of("Shop  Language"), roots(editor));
	}

	@Test
	void saysWhyAFileCannotBeReadAndOpensItOnceItCan() throws Exception {
		IFile file = file("model/shop.vernacular", settings("shop", "<language name="));
		ModelFileEditor editor = open(file);
		assertNotNull(editor.getFailure());
		assertFalse(editor.isDirty());
		shop(SHOP);
		settle();
		assertNull(editor.getFailure());
		assertEquals(List.of("Shop  Language"), roots(editor));
		label(editor, "{name}!");
		page().saveEditor(editor, false);
		assertTrue(text(file).contains("{name}!"));
	}

	@Test
	void keepsTheLayoutOfWhatDidNotChange() throws Exception {
		String kept = "\n  <tables name='Shop'>\n    <columns xsi:type=\"vernacular:FeatureColumn\"\n"
				+ "             feature = \"name\"/>\n  </tables>\n  <diagrams\n      name=\"Shop\">\n"
				+ "    <diagrams name=\"All\"\n        layout=\"tree\">\n";
		IFile file = shop("\n  <language name=\"Shop\"\n      label=\"{name}\"/>" + kept
				+ "      <edges source=\"Shop\" reference=\"parts\" arrow=\"closed\"/>\n    </diagrams>\n  </diagrams>\n");
		ModelFileEditor editor = open(file);
		assertNull(editor.getFailure());
		label(editor, "{name}!");
		VernacularModel model = (VernacularModel) editor.getDocument().getRoot();
		EdgeSettings edge = model.getDiagrams().get(0).getDiagrams().get(0).getEdges().get(0);
		EditingDomain domain = editor.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, edge, P.getEdgeSettings_Arrow(),
				P.getEdgeSettings_Arrow().getDefaultValue()));
		page().saveEditor(editor, false);
		String saved = text(file);
		assertTrue(saved.contains(kept), saved);
		assertTrue(saved.contains("<language name=\"Shop\" label=\"{name}!\"/>"), saved);
		assertTrue(saved.contains("<edges source=\"Shop\" reference=\"parts\"/>"), "changed to the default: " + saved);
	}

	@Test
	void warnsBeforeCommentsGo() throws Exception {
		IFile file = shop("<!-- The name on the door -->" + SHOP);
		String before = text(file);
		ModelFileEditor editor = open(file);
		label(editor, "{name}!");
		page().saveEditor(editor, false);
		assertEquals(List.of("Saving removes the XML comments in shop.vernacular"), interaction.savesAsked);
		assertEquals(before, text(file));
		assertTrue(editor.isDirty());
		interaction.confirm = true;
		page().saveEditor(editor, false);
		assertFalse(text(file).contains("<!--"));
		label(editor, "{name}.");
		page().saveEditor(editor, false);
		assertEquals(2, interaction.savesAsked.size(), "there are none left to warn about");
	}

	@Test
	void keepsLineEndingsAndEncoding() throws Exception {
		IFile file = shop("");
		String text = settings("shop", "<language name=\"Shop\" label=\"{name} \u00e9\"/>")
				.replace("UTF-8", "ISO-8859-1").replace("\n", "\r\n");
		file("model/shop.vernacular", text.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
		ModelFileEditor editor = open(file);
		label(editor, "{name} \u00e8");
		page().saveEditor(editor, false);
		String saved = new String(file.getContents(true).readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
		assertTrue(saved.contains("encoding=\"ISO-8859-1\""), saved);
		assertTrue(saved.contains("\u00e8"), saved);
		assertFalse(saved.replace("\r\n", "").contains("\n"), saved);
	}

	@Test
	void followsAFileThatMovesAndClosesWithOneDeleted() throws Exception {
		IFile file = shop(SHOP);
		ModelFileEditor editor = open(file);
		IFile store = file.getParent().getFile(org.eclipse.core.runtime.IPath.fromOSString("store.vernacular"));
		file.move(store.getFullPath(), true, null);
		settle();
		assertEquals("store.vernacular", editor.getTitle());
		assertEquals(new FileEditorInput(store), editor.getEditorInput());
		label(editor, "{name}!");
		page().saveEditor(editor, false);
		assertTrue(text(store).contains("{name}!"));
		assertFalse(file.exists());

		store.delete(true, null);
		settle();
		assertEquals(0, page().getEditorReferences().length);
	}

	@Test
	void keepsUnsavedChangesToAFileThatIsDeleted() throws Exception {
		IFile file = shop(SHOP);
		ModelFileEditor editor = open(file);
		label(editor, "{name}!");
		file.delete(true, null);
		settle();
		assertTrue(editor.getNotice().contains("was moved or deleted"), editor.getNotice());
		page().saveEditor(editor, false);
		settle();
		assertTrue(text(file).contains("{name}!"));
		assertNull(editor.getNotice());
	}

	@Test
	void readsAFileTheWorkspaceHasNotNoticedChange() throws Exception {
		IFile file = shop(SHOP);
		Path path = file.getLocation().toPath();
		Files.writeString(path, Files.readString(path).replace("{name}", "{name}, from outside"));
		assertEquals("{name}, from outside", language(open(file)).getLabel());
	}

	@Test
	void aProblemMarkerOpensItsSetting() throws Exception {
		IFile file = shop("<language name=\"Shop\"/><tables name=\"Shop\"><columns xsi:type=\"vernacular:LabelColumn\"/>"
				+ "<columns xsi:type=\"vernacular:FeatureColumn\" feature=\"nam\"/></tables>");
		// The check in the background replaces the markers, so it has to be over first.
		Job.getJobManager().join(FileCheckJob.FAMILY, null);
		FileChecks.check(file);
		IMarker marker = Arrays.stream(file.findMarkers(FileChecks.MARKER, false, IResource.DEPTH_ZERO))
				.findFirst().orElseThrow();
		ModelFileEditor editor = (ModelFileEditor) IDE.openEditor(page(), marker);
		VernacularModel model = (VernacularModel) editor.getDocument().getRoot();
		assertEquals(List.of(model.getTables().get(0).getColumns().get(1)),
				editor.getViewer().getStructuredSelection().toList());
	}

	@Test
	void editingTextInTheFormLeavesTheTreeAlone() throws Exception {
		ModelFileEditor editor = open(shop(SHOP));
		editor.selectReveal(new StructuredSelection(language(editor)));
		var bars = editor.getEditorSite().getActionBars();
		editor.getViewer().getControl().notifyListeners(SWT.Activate, new Event());
		assertNotNull(bars.getGlobalActionHandler(ActionFactory.DELETE.getId()));
		editor.getForm().getControl().notifyListeners(SWT.Activate, new Event());
		assertNull(bars.getGlobalActionHandler(ActionFactory.DELETE.getId()));
		assertNull(bars.getGlobalActionHandler(ActionFactory.PASTE.getId()));
		label(editor, "{name}!");
		assertTrue(bars.getGlobalActionHandler(ActionFactory.UNDO.getId()).isEnabled());
		bars.getGlobalActionHandler(ActionFactory.UNDO.getId()).run();
		assertEquals("{name}", language(editor).getLabel());
	}

	@Test
	void thePerspectiveShowsTheFileByContext() throws Exception {
		IPerspectiveDescriptor before = page().getPerspective();
		page().setPerspective(PlatformUI.getWorkbench().getPerspectiveRegistry()
				.findPerspectiveWithId(VernacularPerspective.ID));
		try {
			ModelFileEditor editor = open(shop(SHOP));
			ModelFileNavigator navigator = (ModelFileNavigator) page().findView(ModelFileNavigator.ID);
			assertSame(editor.getDocument(), navigator.getShownDocument());
			assertNotNull(page().findViewReference(IPageLayout.ID_PROJECT_EXPLORER));
			page().activate(navigator);
			navigator.selectReveal(new StructuredSelection(language(editor)));
			settle();
			assertSame(language(editor), editor.getForm().getInput(), "the form follows the navigator");
		} finally {
			page().closePerspective(page().getPerspective(), false, false);
			page().setPerspective(before);
		}
	}
}
