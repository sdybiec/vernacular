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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IWorkbenchPart;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.file.ui.FileCheckJob;
import com.humanfactor.emf.vernacular.file.ui.FileChecks;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileNavigator;

/**
 * Model files edited as a developer does it, with context menus and typing
 * alone, and what is in them afterwards: the changes, and nothing else.
 */
class EditedFilesTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private ModelFileEditor editor;

	@Test
	void librariansFileHoldsWhatWasChangedAndNothingElse() throws Exception {
		IFile file = librarian();
		String expected = text(file);
		editor = open(file);

		// A label, with a mistake on the way.
		select(editor, "Writer", "Language");
		type(P.getClassLanguage_Label(), "{name}[, {bookcount} books]");
		String problem = form().getProblem(form().getField(P.getClassLanguage_Label()));
		assertTrue(problem != null && problem.endsWith("Writer has no feature 'bookcount'"), problem);
		type(P.getClassLanguage_Label(), "{name}[, {bookCount} books]");
		expected = replace(expected, "<language name=\"Writer\" label=\"{name}\"/>",
				"<language name=\"Writer\" label=\"{name}[, {bookCount} books]\"/>");

		// A table for a class that had none.
		choose(select(editor, "Writer"), "Customize", "Tables");
		choose(select(editor, "Writer", "Tables", "Columns"), "New Child", "Columns Label Column");
		choose(select(editor, "Writer", "Tables", "Columns"), "New Child", "Columns Feature Column");
		type(P.getFeatureColumn_Feature(), "bookCount");
		expected = replace(expected, "  </tables>\n", """
				  </tables>
				  <tables name="Writer">
				    <columns xsi:type="vernacular:LabelColumn"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="bookCount"/>
				  </tables>
				""");

		// A tab, in the view of the file by context.
		ModelFileNavigator navigator = (ModelFileNavigator) page().showView(ModelFileNavigator.ID);
		navigator.showTab(navigator.getTabs().stream().filter(tab -> tab.title().equals("Navigation")).findFirst()
				.orElseThrow());
		settle();
		select(navigator, navigator.getViewer(), "Library", "Tabs", "Holdings");
		type(P.getNavigatorTab_Title(), "Shelves");
		expected = replace(expected, "<tabs title=\"Holdings\">", "<tabs title=\"Shelves\">");

		// A condition.
		select(editor, "Book", "Icons", "icons/no-author.svg");
		type(P.getDecoratorSettings_Condition(), "no author");
		expected = replace(expected, "<decorators condition=\"no author and $flagUnattributed\" image",
				"<decorators condition=\"no author\" image");

		// Settings taken away: all of a class's in one context, and one of several.
		choose(select(editor, "Book", "Actions"), "Delete");
		int from = expected.indexOf("  <actions name=\"Book\">");
		expected = expected.substring(0, from)
				+ expected.substring(expected.indexOf("\n  </actions>\n", from) + "\n  </actions>\n".length());
		choose(select(editor, "Book", "Tables", "Columns", "pages"), "Delete");
		expected = replace(expected, "    <columns xsi:type=\"vernacular:FeatureColumn\" feature=\"pages\"/>\n", "");

		// Undone, so it leaves nothing.
		choose(select(editor, "Category"), "Reset to Default");
		choose(editor.getViewer(), "Undo");

		save(file, expected);

		// Opened again, nothing is different, so nothing is written.
		page().closeEditor(editor, false);
		editor = open(file);
		assertFalse(editor.isDirty());
		assertEquals(expected, text(file));
	}

	@Test
	void theWorkbenchEditsTheModelFilesThatPresentIt() throws Exception {
		String model = "/com.humanfactor.emf.vernacular.model/model/vernacular.ecore";
		String workbench = "/com.humanfactor.emf.vernacular.workbench/model/";
		file("model/vernacular.ecore", plugin(model));
		file("model/workbench.ecore", plugin(workbench + "workbench.ecore"));
		for (String name : List.of("modelfile", "workbench")) {
			IFile file = file("model/" + name + ".vernacular", plugin(workbench + name + ".vernacular"));
			String expected = text(file);
			editor = open(file);
			assertEquals(List.of(), editor.getDocument().getValidation().getTracker().getObjectsWithProblems(), name);
			String className = name.equals("modelfile") ? "FilterSettings" : "DomainElement";
			select(editor, className, "Language");
			type(P.getClassLanguage_Label(), "{name}!");
			String start = "<language name=\"" + className + "\" label=\"";
			assertTrue(expected.contains(start), start);
			int from = expected.indexOf(start) + start.length();
			save(file, expected.substring(0, from) + "{name}!" + expected.substring(expected.indexOf('"', from)));
			page().closeEditor(editor, false);
		}
	}

	private static byte[] plugin(String path) throws Exception {
		try (InputStream in = URIConverter.INSTANCE.createInputStream(URI.createPlatformPluginURI(path, true))) {
			return in.readAllBytes();
		}
	}

	/** Saves the file, which then has the text expected of it and no problems. */
	private void save(IFile file, String expected) throws Exception {
		assertTrue(editor.isDirty());
		page().saveEditor(editor, false);
		assertFalse(editor.isDirty());
		assertEquals(expected, text(file));
		Job.getJobManager().join(FileCheckJob.FAMILY, null);
		FileChecks.check(file);
		assertEquals(List.of(), Arrays.stream(file.findMarkers(FileChecks.MARKER, true, IResource.DEPTH_ZERO))
				.map(marker -> marker.getAttribute(IMarker.MESSAGE, "")).toList());
	}

	private static String replace(String text, String old, String replacement) {
		assertEquals(text.indexOf(old), text.lastIndexOf(old), old);
		assertTrue(text.contains(old), old);
		return text.replace(old, replacement);
	}

	private ObjectForm form() {
		return editor.getForm().getForm();
	}

	/** Types a value in the form and presses Enter. */
	private void type(EStructuralFeature feature, String value) {
		Text text = (Text) editor.getForm().getFormControl().getValueField(form().getField(feature)).getControl();
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	private TreeViewer select(ModelFileEditor part, String... path) {
		return select(part, part.getViewer(), path);
	}

	/** Clicks an item, found by what its texts start with. */
	private TreeViewer select(IWorkbenchPart part, TreeViewer viewer, String... path) {
		page().activate(part);
		viewer.expandAll();
		TreeItem[] items = viewer.getTree().getItems();
		TreeItem item = null;
		for (String start : path) {
			List<String> texts = new ArrayList<>();
			item = null;
			for (TreeItem each : items) {
				texts.add(each.getText());
				if (item == null && each.getText().split(" ")[0].equals(start)) {
					item = each;
				}
			}
			assertTrue(item != null, start + " in " + texts);
			items = item.getItems();
		}
		viewer.getTree().setSelection(item);
		viewer.getTree().notifyListeners(SWT.Selection, new Event());
		settle();
		return viewer;
	}

	/** Chooses an entry of the context menu. */
	private static void choose(TreeViewer viewer, String... path) {
		choose(viewer.getTree().getMenu(), path);
		settle();
	}

	private static void choose(Menu menu, String... path) {
		menu.notifyListeners(SWT.Show, new Event());
		List<String> texts = new ArrayList<>();
		for (MenuItem item : menu.getItems()) {
			String text = item.getText().replace("&", "").split("\t")[0].strip();
			texts.add(text);
			if (text.equals(path[0]) || text.startsWith(path[0] + " ") && path[0].equals("Undo")) {
				assertTrue(item.isEnabled(), text);
				if (path.length > 1) {
					choose(item.getMenu(), Arrays.copyOfRange(path, 1, path.length));
				} else {
					item.notifyListeners(SWT.Selection, new Event());
				}
				menu.notifyListeners(SWT.Hide, new Event());
				return;
			}
		}
		throw new AssertionError(path[0] + " in " + texts);
	}
}
