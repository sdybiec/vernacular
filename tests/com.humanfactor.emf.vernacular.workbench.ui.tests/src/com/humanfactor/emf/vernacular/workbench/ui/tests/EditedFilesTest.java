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
import java.util.function.Consumer;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IWorkbenchPart;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.file.ui.FileCheckJob;
import com.humanfactor.emf.vernacular.file.ui.FileChecks;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.rules.RulesPackage;
import com.humanfactor.emf.vernacular.workbench.ui.DiagramDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.FormDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.IconDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileNavigator;
import com.humanfactor.emf.vernacular.workbench.ui.ModelRulesEditor;
import com.humanfactor.emf.vernacular.workbench.ui.NavigatorDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.PreviewView;
import com.humanfactor.emf.vernacular.workbench.ui.RuleResultsView;
import com.humanfactor.emf.vernacular.workbench.ui.TableDesignerView;

/**
 * Model files edited as a developer does it, with context menus, buttons and
 * typing alone, and what is in them afterwards: the changes, and nothing else.
 */
class EditedFilesTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private static final RulesPackage R = RulesPackage.eINSTANCE;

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
	void librariansFormsAreArrangedInTheFormDesigner() throws Exception {
		IFile file = librarian();
		String expected = text(file);
		editor = open(file);
		FormDesignerView designer = (FormDesignerView) page().showView(FormDesignerView.ID);
		settle();

		// The wizard for a book: a field moved, one with a label, and a section's title.
		select(editor, "Book", "Forms");
		press(designer, "Wizard");
		choose(select(designer, designer.getOutline(), "Details", "Catalog", "pages"), "Move Down");
		type(designer.getSettings(), P.getField_Label(), "Length");
		select(designer, designer.getOutline(), "Details", "Catalog");
		type(designer.getSettings(), P.getSection_Title(), "In the Catalog");
		expected = replace(expected, """
				      <sections title="Catalog" columns="2">
				        <fields feature="pages"/>
				        <fields feature="category"/>
				""", """
				      <sections title="In the Catalog" columns="2">
				        <fields feature="category"/>
				        <fields feature="pages" label="Length"/>
				""");

		// The form gets pages of its own: the wizard's, without what is taken off and with what is added.
		press(designer, "Form");
		select(designer, designer.getOutline(), "Details", "Author", "author.bookCount,");
		answer("Give the Form Its Own");
		choose(designer.getOutline(), "Delete");
		choose(select(designer, designer.getOutline(), "Details", "Author"), "Delete");
		choose(select(designer, designer.getOutline(), "Book", "isbn"), "Delete");
		select(designer, designer.getOutline(), "Book", "title");
		choose(select(designer, designer.getOutline(), "Not", "author"), "Add");
		choose(select(designer, designer.getOutline(), "Book", "title"), "Move Down");
		expected = replace(expected, """
				    </wizard>
				  </forms>
				  <tables name="Book">
				""", """
				    </wizard>
				    <form title="Book">
				      <features>author</features>
				      <features>title</features>
				    </form>
				    <form title="Details">
				      <sections title="In the Catalog" columns="2">
				        <fields feature="category"/>
				        <fields feature="pages" label="Length"/>
				      </sections>
				    </form>
				  </forms>
				  <tables name="Book">
				""");

		// Pages for a class that had none, undone, so they leave nothing.
		select(editor, "Library");
		assertEquals("Library", designer.getDesign().getEClass().getName());
		assertFalse(designer.getDesign().isWritten());
		TreeViewer outline = designer.getOutline();
		page().activate(designer);
		outline.getTree().setSelection(outline.getTree().getItem(0));
		outline.getTree().notifyListeners(SWT.Selection, new Event());
		choose(outline, "New Section");
		assertTrue(designer.getDesign().isWritten());
		select(editor, "Library");
		choose(editor.getViewer(), "Undo");
		assertFalse(designer.getDesign().isWritten());

		save(file, expected);
	}

	@Test
	void librariansNavigatorAndLabelsAreDesigned() throws Exception {
		IFile file = librarian();
		String expected = text(file);
		editor = open(file);
		NavigatorDesignerView designer = (NavigatorDesignerView) page().showView(NavigatorDesignerView.ID);
		settle();
		TreeViewer tree = designer.getViewer();

		// The writers go to a new tab after the books, and the tab they were on goes, since it has nothing left.
		choose(select(designer, tree, "Holdings"), "New Tab");
		set(designer, "Title", "Authors");
		choose(select(designer, tree, "People", "Writers"), "Cut");
		choose(select(designer, tree, "Authors"), "Paste");
		expected = replace(expected, """
				    <tabs title="People">
				      <references>writers</references>
				    </tabs>
				""", "");
		expected = replace(expected, "    <features name=\"books\" order=\"title\">\n", """
				    <tabs title="Authors">
				      <references>writers</references>
				    </tabs>
				    <features name="books" order="title">
				""");

		// The books' group says how many it holds, and splits them by number.
		select(designer, tree, "Holdings", "Books");
		compose(setting(designer, "Label").getParent(), dialog -> {
			Text label = all(dialog, Text.class).get(0);
			label.setText("Books ()");
			label.setSelection(7);
			insert(dialog, "books");
			assertEquals("Books ({books#})", label.getText());
			assertEquals("Books (0)", results(dialog).getLast(), "the one without values");
			pressIn(dialog, "OK");
		});
		pick(designer, "Partitions", "Of a number");
		set(designer, "By", "50");
		set(designer, "Order", "title descending");
		expected = replace(expected, """
				    <features name="books" order="title">
				      <partitioning xsi:type="vernacular:ClassifiedPartitions" classifier="firstLetter"/>
				""", """
				    <features name="books" order="title descending">
				      <grouping label="Books ({books#})"/>
				      <partitioning xsi:type="vernacular:FixedSizePartitions" size="50"/>
				""");

		// Empty groups are hidden, and there is a second filter.
		select(designer, tree, "Holdings");
		pick(designer, "Hide empty groups", "Yes");
		select(designer, tree, "Holdings", "Books", "Title");
		press(designer, "New");
		set(designer, "Name *:", "Hide Books With an ISBN");
		compose(setting(designer, "Condition *:").getParent(), dialog -> {
			insert(dialog, "isbn");
			assertTrue(results(dialog).containsAll(List.of("Yes", "No")), results(dialog).toString());
			pressIn(dialog, "OK");
		});
		expected = replace(expected, "<navigation name=\"Library\">", "<navigation name=\"Library\" hideEmptyGroups=\"true\">");
		String filter = "    <filters name=\"Hide Books Without an Author\" condition=\"no author\"/>\n";
		expected = replace(expected, filter, filter + "    <filters name=\"Hide Books With an ISBN\" condition=\"isbn\"/>\n");

		// Undone, so it leaves nothing.
		choose(select(designer, tree, "Authors"), "Reset to Default");
		assertFalse(designer.getDesign().isWritten());
		select(editor, "Library");
		choose(editor.getViewer(), "Undo");
		assertTrue(designer.getDesign().isWritten());

		// A label and a decorator's condition, from the editor's form.
		select(editor, "Writer", "Language");
		compose(P.getClassLanguage_Label(), dialog -> {
			Text label = all(dialog, Text.class).get(0);
			label.setText("{name} ");
			label.setSelection(7);
			insert(dialog, "bookCount");
			label.setSelection(7, label.getCharCount());
			pressIn(dialog, "Counter");
			pressIn(dialog, "OK");
		});
		expected = replace(expected, "<language name=\"Writer\" label=\"{name}\"/>",
				"<language name=\"Writer\" label=\"{name} &lt;counter>{bookCount}&lt;/counter>\"/>");
		select(editor, "Book", "Icons", "icons/no-author.svg");
		compose(P.getDecoratorSettings_Condition(), dialog -> {
			Text condition = all(dialog, Text.class).get(0);
			condition.setText("no author or no ");
			condition.setSelection(condition.getCharCount());
			insert(dialog, "isbn");
			pressIn(dialog, "OK");
		});
		expected = replace(expected, "condition=\"no author and $flagUnattributed\"", "condition=\"no author or no isbn\"");

		save(file, expected);
	}

	@Test
	void librariansTablesAreArrangedInTheTableDesigner() throws Exception {
		IFile file = librarian();
		String expected = text(file);
		editor = open(file);
		TableDesignerView designer = (TableDesignerView) page().showView(TableDesignerView.ID);
		settle();
		TreeViewer columns = designer.getOutline();

		// A column moved, with a width and an alignment, one for another, and a path.
		select(editor, "Book", "Tables");
		choose(select(designer, columns, "pages"), "Move Left");
		type(designer.getSettings(), P.getColumn_Width(), "60");
		choose(designer.getSettings(), P.getColumn_Alignment(), "right");
		choose(select(designer, columns, "category"), "Delete");
		select(designer, columns, "isbn");
		choose(select(designer, columns, "Not", "title"), "Add");
		select(designer, columns, "author");
		type(designer.getSettings(), P.getFeatureColumn_Feature(), "author.nam");
		assertEquals(4, ((Table) designer.getTable()).getColumnCount(), "one with a mistake isn't shown");
		type(designer.getSettings(), P.getFeatureColumn_Feature(), "author.name");
		expected = replace(expected, """
				    <columns xsi:type="vernacular:FeatureColumn" feature="isbn"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="pages"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="category"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="author"/>
				  </tables>
				""", """
				    <columns xsi:type="vernacular:FeatureColumn" width="60" alignment="right" feature="pages"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="isbn"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="title"/>
				    <columns xsi:type="vernacular:FeatureColumn" feature="author.name"/>
				  </tables>
				""");

		// The tree-table below a library had columns made from the model.
		select(editor, "Library");
		press(designer, "Tree-table");
		press(designer, "Customize");
		for (String name : List.of("isbn", "pages", "category")) {
			choose(select(designer, columns, name), "Delete");
		}
		choose(select(designer, columns, "name"), "Move Right");
		expected = replace(expected, "  </tables>\n", """
				  </tables>
				  <tables name="Library">
				    <treeColumns xsi:type="vernacular:LabelColumn"/>
				    <treeColumns xsi:type="vernacular:FeatureColumn" feature="title"/>
				    <treeColumns xsi:type="vernacular:FeatureColumn" feature="name"/>
				    <treeColumns xsi:type="vernacular:FeatureColumn" feature="author"/>
				  </tables>
				""");

		// A table for a class that had none, undone, so it leaves nothing.
		select(editor, "Writer");
		press(designer, "Table");
		press(designer, "Customize");
		assertTrue(designer.getDesign().isWritten());
		select(editor, "Writer");
		choose(editor.getViewer(), "Undo");
		assertFalse(designer.getDesign().isWritten());

		save(file, expected);
	}

	@Test
	void librariansDiagramIsArrangedInTheDiagramDesigner() throws Exception {
		IFile file = librarian();
		String expected = text(file);
		editor = open(file);
		DiagramDesignerView designer = (DiagramDesignerView) page().showView(DiagramDesignerView.ID);
		settle();
		TreeViewer outline = designer.getOutline();

		// How the writers look, and what their tool is called.
		select(designer, outline, "Writers", "writers");
		choose(designer.getSettings(), P.getNodeSettings_Shape(), "rectangle");
		type(designer.getSettings(), P.getNodeSettings_ToolLabel(), "New Writer");
		expected = replace(expected, "<nodes path=\"writers\" shape=\"ellipse\" background=\"#e6eefc\" darkBackground=\"#1f3354\"/>",
				"<nodes path=\"writers\" background=\"#e6eefc\" darkBackground=\"#1f3354\" toolLabel=\"New Writer\"/>");

		// The books: another style, and an icon for their tool, which is drawn as the file is saved.
		inDialog("Compose", () -> choose(select(designer, outline, "Writers", "books"), "New Style..."), dialog -> {
			Text condition = all(dialog, Text.class).get(0);
			condition.setText("no ");
			condition.setSelection(condition.getCharCount());
			insert(dialog, "isbn");
			pressIn(dialog, "OK");
		});
		type(designer.getSettings(), P.getStyleSettings_Background(), "#eeeeee");
		choose(select(designer, outline, "Writers", "books"), "Tool Icon...");
		settle();
		page().hideView(page().findView(IconDesignerView.ID));
		expected = replace(expected, """
				      <nodes path="books" shape="rounded" background="#fff6d8" darkBackground="#453a12">
				        <styles condition="no author" foreground="#b42318" darkForeground="#ff9d94"/>
				""", """
				      <nodes path="books" shape="rounded" background="#fff6d8" darkBackground="#453a12" toolImage="icons/Library-books-tool.svg">
				        <styles condition="no author" foreground="#b42318" darkForeground="#ff9d94"/>
				        <styles condition="no isbn" background="#eeeeee"/>
				        <toolIcon margin="4.0">
				          <shape kind="hexagon" fill="amber"/>
				          <figure figure="fontawesome/book"/>
				          <badges figure="fontawesome/plus" color="brick"/>
				        </toolIcon>
				""");

		// The line.
		select(designer, outline, "Writers", "Book.author");
		choose(designer.getSettings(), P.getEdgeSettings_LineStyle(), "dashed");
		choose(select(designer, outline, "Writers", "Book.author"), "Hide Tool");
		expected = replace(expected, "reference=\"author\" arrow=\"open\" toolImage",
				"reference=\"author\" tool=\"false\" lineStyle=\"dashed\" toolImage");

		// A second diagram, of the books alone.
		inDialog("New Diagram", () -> choose(outline, "New Diagram..."), dialog -> pressIn(dialog, "OK"));
		type(designer.getSettings(), P.getDiagramSettings_Name(), "Catalog");
		choose(designer.getSettings(), P.getDiagramSettings_Layout(), "grid");
		choose(select(designer, outline, "Catalog", "writers"), "Delete");
		expected = replace(expected, "    </diagrams>\n", """
				    </diagrams>
				    <diagrams name="Catalog" layout="grid">
				      <nodes path="books"/>
				    </diagrams>
				""");

		// Undone, so it leaves nothing.
		choose(select(designer, outline, "Catalog"), "Delete Diagram");
		assertEquals(1, designer.getDesigns().size());
		select(editor, "Library");
		choose(editor.getViewer(), "Undo");
		assertEquals(2, designer.getDesigns().size());

		IFile icon = project.getFile("model/icons/Library-books-tool.svg");
		assertFalse(icon.exists());
		save(file, expected);
		assertTrue(icon.exists(), "drawn from its design");
	}

	@Test
	void librariansRulesAreEditedAndRun() throws Exception {
		librarian();
		IFile file = project.getFile("model/versions/2.0.0/library.ecore");
		String expected = text(file);
		ModelRulesEditor rules = ModelRulesEditor.open(page(), file, "//Book");
		settle();
		TreeViewer tree = rules.getViewer();

		// Its own rule about two features, made stricter.
		select(rules, tree, "Book", "fictionHasAuthor:");
		type(rules.getForm(), R.getConditionRule_Condition(), "author or category = History");
		expected = replace(expected, "value=\"author or not category = Fiction\"", "value=\"author or category = History\"");

		// A new one that reads another object, with a mistake on the way.
		choose(select(rules, tree, "Book"), "New Child", "Condition Rule");
		type(rules.getForm(), R.getConditionRule_Name(), "writerNamed");
		type(rules.getForm(), R.getConditionRule_Condition(), "no author or author.nam");
		String problem = rules.getForm().getForm().getProblem(rules.getForm().getForm().getField(R.getConditionRule_Condition()));
		assertTrue(problem != null && problem.contains("no feature 'nam'"), problem);
		type(rules.getForm(), R.getConditionRule_Condition(), "no author or author.name");
		type(rules.getForm(), R.getRule_Message(), "Name the author of {0}.");
		String feature = "      <details key=\"fictionHasAuthor.feature\" value=\"author\"/>\n";
		expected = replace(expected, feature, feature + """
				      <details key="writerNamed" value="no author or author.name"/>
				      <details key="writerNamed.message" value="Name the author of {0}."/>
				""");

		// One taken away.
		choose(select(rules, tree, "Book", "pages", "from"), "Delete");
		int from = expected.indexOf("      <eAnnotations", expected.indexOf("name=\"pages\""));
		String end = "      </eAnnotations>\n    </eStructuralFeatures>\n";
		int to = expected.indexOf(end, from) + end.length();
		expected = expected.substring(0, from).replaceFirst(">\n$", "/>\n") + expected.substring(to);

		// Books' key, by their title too, and compared as it is written.
		select(rules, tree, "Library", "books", "keyed");
		type(rules.getForm(), R.getKeyPolicy_Key(), "isbn title");
		choose(rules.getForm(), R.getKeyPolicy_Comparison(), "exact");
		expected = replace(expected, "<details key=\"key\" value=\"isbn\"/>", "<details key=\"key\" value=\"isbn title\"/>");
		expected = replace(expected, "        <details key=\"key.compare\" value=\"normalized\"/>\n", "");

		// A new one, for writers.
		choose(select(rules, tree, "Library", "writers"), "New Child", "Key Policy");
		type(rules.getForm(), R.getKeyPolicy_Key(), "name");
		expected = replace(expected, "        eType=\"#//Writer\" containment=\"true\"/>\n", """
				        eType="#//Writer" containment="true">
				      <eAnnotations source="http://humanfactor.com/emf/conflict">
				        <details key="key" value="name"/>
				      </eAnnotations>
				    </eStructuralFeatures>
				""");

		// What they find in a library, before they are saved.
		IFile library = file("City.library", """
				<?xml version="1.0" encoding="UTF-8"?>
				<library:Library xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" name="City"
				    xmlns:library="http://www.humanfactor.com/vernacular/library/2.0.0">
				  <writers/>
				  <writers name="Woolf"/>
				  <writers name="Woolf"/>
				  <books title="Emma" author="//@writers.0"/>
				  <books title="Beowulf" pages="20000"/>
				  <books title="Domesday Book" category="History"/>
				</library:Library>
				""");
		choose(select(rules, tree, "Book"), "Run Validation Rules");
		PreviewView preview = (PreviewView) page().findView(PreviewView.ID);
		preview.showDocument(URI.createPlatformResourceURI(library.getFullPath().toString(), true));
		settle();
		RuleResultsView results = (RuleResultsView) page().findView(RuleResultsView.ID);
		assertEquals(List.of(), results.getOutcomes().stream().filter(each -> each.notRun() != null).toList());
		assertEquals(List.of("Writers: 'Woolf' is used 2 times; it should be unique.", "Name must not be blank.", "Choose who wrote Book Beowulf, or file it under another category.",
				"Name the author of Book Emma."), results.getOutcomes().stream().flatMap(each -> each.problems().stream())
						.map(each -> each.getMessage()).toList());

		assertTrue(page().saveEditor(rules, false));
		settle();
		assertEquals(expected, text(file));
		page().hideView(results);
		page().hideView(preview);
		page().closeEditor(rules, false);
		rules = ModelRulesEditor.open(page(), file, null);
		settle();
		assertFalse(rules.isDirty());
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
		type(editor.getForm(), feature, value);
	}

	private static void type(ObjectFormPane form, EStructuralFeature feature, String value) {
		Text text = (Text) form.getFormControl().getValueField(form.getForm().getField(feature)).getControl();
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	/** Chooses a value from a form's list. */
	private static void choose(ObjectFormPane form, EStructuralFeature feature, String value) {
		Combo combo = (Combo) form.getFormControl().getValueField(form.getForm().getField(feature)).getControl();
		int index = Arrays.stream(combo.getItems()).map(String::toLowerCase).toList().indexOf(value);
		assertTrue(index >= 0, () -> value + " in " + Arrays.toString(combo.getItems()));
		combo.select(index);
		combo.notifyListeners(SWT.Selection, new Event());
		settle();
	}

	/** Types one of the Navigator Designer's settings and presses Enter. */
	private static void set(NavigatorDesignerView designer, String label, String value) {
		Text text = (Text) setting(designer, label);
		assertTrue(text.isEnabled(), label);
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	/** Picks what one of the Navigator Designer's settings is to be. */
	private static void pick(NavigatorDesignerView designer, String label, String value) {
		Combo combo = (Combo) setting(designer, label);
		assertTrue(combo.isEnabled() && combo.indexOf(value) >= 0, label);
		combo.select(combo.indexOf(value));
		combo.notifyListeners(SWT.Selection, new Event());
		settle();
	}

	/** Composes a setting of the editor's form. */
	private void compose(EStructuralFeature setting, Consumer<Shell> steps) {
		compose(editor.getForm().getFormControl().getValueField(form().getField(setting)).getControl().getParent(), steps);
	}

	/** Presses a button of a view. */
	private static void press(IWorkbenchPart part, String text) {
		Button button = buttons(part.getSite().getShell()).stream().filter(each -> each.isVisible() && each.getText().equals(text))
				.findFirst().orElseThrow(() -> new AssertionError(text));
		for (Control each : button.getParent().getChildren()) {
			if (each instanceof Button other) {
				other.setSelection(other == button);
			}
		}
		button.notifyListeners(SWT.Selection, new Event());
		settle();
	}

	/** Has the next question answered with a button. */
	private static void answer(String text) {
		Shell window = Display.getCurrent().getActiveShell();
		Display.getCurrent().timerExec(200, () -> Arrays.stream(Display.getCurrent().getShells()).filter(each -> each != window)
				.flatMap(each -> buttons(each).stream()).filter(each -> each.getText().replace("&", "").equals(text))
				.findFirst().ifPresent(each -> each.notifyListeners(SWT.Selection, new Event())));
	}

	private static List<Button> buttons(Composite parent) {
		List<Button> found = new ArrayList<>();
		for (Control child : parent.getChildren()) {
			if (child instanceof Button button) {
				found.add(button);
			} else if (child instanceof Composite composite) {
				found.addAll(buttons(composite));
			}
		}
		return found;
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
