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

import static org.junit.jupiter.api.Assertions.assertSame;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileNavigator;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/** Edits a copy of Librarian's model file in the IDE. */
class ModelFileEditorTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private ModelFileEditor editor;
	private ModelDocument document;
	private ModelFileNavigator navigator;
	private ObjectFormPane form;
	private IFile file;

	@BeforeEach
	void setUp() throws Exception {
		file = librarian();
		show(open(file));
		navigator = (ModelFileNavigator) page().showView(ModelFileNavigator.ID);
		settle();
	}

	private void show(ModelFileEditor opened) {
		editor = opened;
		document = editor.getDocument();
		form = editor.getForm();
	}

	@Test
	void showsATabForEachContext() {
		assertEquals(List.of("Language", "Icons", "Navigation", "Forms", "Tables", "Diagrams", "Actions", "Privacy", "Preferences"),
				navigator.getTabs().stream().map(tab -> tab.title()).toList());
		navigator.showTab(navigator.getTabs().get(3));
		TreeViewer viewer = navigator.getViewer();
		viewer.expandAll();
		List<String> texts = texts(viewer);
		assertTrue(texts.containsAll(List.of("Details", "Catalog", "author.bookCount Books by them")), texts.toString());
		assertEquals(List.of("Book", "Writer"), java.util.Arrays.stream(viewer.getTree().getItems())
				.map(item -> ((ClassEntry) item.getData()).getName()).toList(), "ordered by name");
	}

	@Test
	void showsTheFileByClass() {
		TreeViewer viewer = editor.getViewer();
		assertEquals(List.of("Library", "Writer", "Book", "Category"), java.util.Arrays.stream(viewer.getTree().getItems())
				.filter(item -> item.getData() instanceof DomainElement).map(item -> ((DomainElement) item.getData()).getName()).toList(), "the model's own order");
		TreeItem book = viewer.getTree().getItem(2);
		viewer.expandAll();
		assertEquals(List.of("Language", "Icons", "Navigation", "Forms", "Tables", "Actions"),
				texts(book, 6));
		List<String> texts = texts(viewer);
		assertTrue(texts.containsAll(List.of("Hide Books Without an Author when no author", "Catalog", "isbn : EString  Language")),
				texts.toString());

		// What is selected here can be edited in the form.
		page().activate(editor);
		editor.selectReveal(new StructuredSelection(tables("Book").getColumns().get(1)));
		settle();
		assertEquals(List.of("title", "isbn", "pages", "category", "author", "^", "^*"), completed(P.getFeatureColumn_Feature()));
	}

	@Test
	void customizesAClassInAnotherContextAndFollowsRenames() {
		TreeViewer viewer = editor.getViewer();
		DomainElement writer = (DomainElement) viewer.getTree().getItem(1).getData();
		EditingDomain domain = document.getEditingDomain();
		ObjectAction navigation = document.getInteraction().getActions().stream()
				.filter(action -> action.getId().equals("vernacular.customize.navigation")).findFirst().orElseThrow();
		assertTrue(navigation.appliesTo(List.of(writer)));
		domain.getCommandStack().execute(navigation.createCommand(domain, List.of(writer)));
		settle();
		assertEquals("Writer  Language, Icons, Navigation, Forms", roots(viewer).get(1));
		viewer.expandAll();
		assertEquals(List.of("Language", "Icons", "Navigation", "Forms"), texts(viewer.getTree().getItem(1), 4));

		domain.getCommandStack().execute(SetCommand.create(domain, tables("Book"), P.getClassEntry_Name(), "Bok"));
		settle();
		assertEquals("Bok  Tables, not in the model", roots(viewer).get(4));
		assertFalse(roots(viewer).get(2).contains("Tables"));
		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		settle();
		assertEquals("Writer  Language, Icons, Forms", roots(viewer).get(1));
		assertEquals(5, roots(viewer).size(), "four parts of the model, and a preference");
	}

	@Test
	void showsAClassInTheFormWithNothingToEdit() {
		page().activate(editor);
		editor.selectReveal(new StructuredSelection(editor.getApplication().getTypes().get(2)));
		settle();
		assertEquals("Book", form.getForm().getField(DesignPackage.eINSTANCE.getDomainElement_Name()).getText());
		for (Field field : form.getForm().getFields()) {
			assertFalse(field.isEditable(), field.getLabel());
		}
		Field inherited = form.getForm().getField(DesignPackage.eINSTANCE.getDomainClass_Inherited());
		Composite control = (Composite) form.getFormControl().getValueField(inherited).getLayoutControl();
		for (Control child : control.getChildren()) {
			assertFalse(child.getEnabled(), "Edit... looks disabled too");
		}
	}

	@Test
	void showsAFeaturesEntryBelowTheFeatureOnly() {
		TreeViewer viewer = editor.getViewer();
		page().activate(editor);
		EObject entry = model().getLanguage().stream().filter(c -> "Book".equals(c.getName())).findFirst()
				.orElseThrow().getFeatures().get(0);
		editor.selectReveal(new StructuredSelection(entry));
		settle();
		assertEquals(List.of(entry), viewer.getStructuredSelection().toList());
		TreeItem shown = viewer.getTree().getSelection()[0];
		assertEquals("Language", shown.getText());
		assertTrue(shown.getParentItem().getData() instanceof DomainFeature, "below the feature");
		assertEquals("Book", ((DomainElement) shown.getParentItem().getParentItem().getData()).getName());
	}

	@Test
	void theApplicationIsNotInTheFile() throws Exception {
		assertFalse(document.isDirty());
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, tables("Book"), P.getClassEntry_Name(), "Library"));
		assertTrue(editor.isDirty());
		page().saveEditor(editor, false);
		assertFalse(editor.isDirty());
		assertFalse(text(file).contains("DomainClass"));
		assertEquals(List.of("icons", "library.properties", "library.vernacular", "versions"),
				java.util.Arrays.stream(file.getParent().members()).map(IResource::getName).sorted().toList());
	}

	@Test
	void editsTheFilesOfAModelsOtherPackagesWithIt() throws Exception {
		file("shop/shop.ecore", ecore("shop", "Shop", "<eStructuralFeatures xsi:type=\"ecore:EReference\" name=\"staff\""
				+ " upperBound=\"-1\" containment=\"true\" eType=\"ecore:EClass people.ecore#//Person\"/>"));
		file("shop/people.ecore", ecore("people", "Person", ""));
		IFile shop = file("shop/shop.vernacular", settings("shop", "<language name=\"Shop\" label=\"{name}\"/>"));
		IFile beside = file("shop/people.vernacular",
				settings("people", "<!-- People --><language name=\"Person\" label=\"{nam}\"/>"));
		IFile unrelated = file("shop/unrelated.vernacular", settings("unrelated", "<language name=\"Other\"/>"));
		String another = text(unrelated);
		String before = text(beside);
		show(open(shop));
		TreeViewer viewer = editor.getViewer();
		assertEquals(List.of("Shop  Language", "people  people.vernacular"),
				roots(viewer).stream().map(String::strip).toList());
		viewer.expandAll();
		assertEquals("Person", ((DomainElement) viewer.getTree().getItem(1).getItem(0).getData()).getName());

		VernacularModel other = editor.getApplication().getPackages().get(0).getFile();
		var tracker = document.getValidation().getTracker();
		assertEquals(List.of(other.getLanguage().get(0)), tracker.getObjectsWithProblems(),
				"checked against its own package");
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, model().getLanguage().get(0),
				P.getClassLanguage_Label(), "{name}?"));
		page().saveEditor(editor, false);
		assertTrue(text(shop).contains("{name}?"));
		assertEquals(before, text(beside), "nobody changed it, so it keeps its comment");

		interaction.confirm = true;
		domain.getCommandStack().execute(SetCommand.create(domain, other.getLanguage().get(0),
				P.getClassLanguage_Label(), "{name}!"));
		settle();
		assertEquals(List.of(), tracker.getObjectsWithProblems());
		assertTrue(editor.isDirty());
		page().saveEditor(editor, false);
		assertEquals(List.of("Saving removes the XML comments in people.vernacular"), interaction.savesAsked);
		assertTrue(text(beside).contains("{name}!"), "saved with the document");
		assertEquals(another, text(unrelated));
	}

	@Test
	void offersTheModelsNames() {
		select(tables("Book"));
		assertEquals(List.of("Library", "Writer", "Book"), offered(P.getClassEntry_Target()));
		select(tables("Book").getColumns().get(1));
		assertEquals(List.of("title", "isbn", "pages", "category", "author", "^", "^*"), completed(P.getFeatureColumn_Feature()));
	}

	@Test
	void editsUndoAndSaveAFileThatStillLoads() throws Exception {
		EditingDomain domain = document.getEditingDomain();
		int before = tables("Book").getColumns().size();
		domain.getCommandStack().execute(AddCommand.create(domain, tables("Book"), P.getClassTables_Columns(),
				VernacularFactory.eINSTANCE.createFeatureColumn()));
		FeatureColumn column = (FeatureColumn) tables("Book").getColumns().get(before);
		select(column);
		Text feature = (Text) form.getFormControl().getValueField(form.getForm().getField(P.getFeatureColumn_Feature()))
				.getControl();
		feature.setText("title");
		feature.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals("title", column.getFeature());
		domain.getCommandStack().undo();
		assertEquals(null, column.getFeature());
		domain.getCommandStack().redo();

		document.save();
		assertFalse(document.isDirty());
		assertTrue(text(file).contains("feature=\"title\""));
		FileSettings settings = VernacularFiles.check(described(), List.of(model()));
		assertEquals(before + 1, settings.getColumns((EClass) described().getEClassifier("Book")).size());
	}

	private VernacularModel model() {
		return (VernacularModel) document.getRoot();
	}

	private EPackage described() {
		return editor.getApplication().getDescribed();
	}

	private ClassTables tables(String className) {
		return model().getTables().stream().filter(c -> className.equals(c.getName())).findFirst()
				.orElseThrow();
	}

	private static List<String> roots(TreeViewer viewer) {
		return java.util.Arrays.stream(viewer.getTree().getItems()).map(TreeItem::getText).toList();
	}

	private static List<String> texts(TreeViewer viewer) {
		List<String> texts = new ArrayList<>();
		collect(viewer.getTree().getItems(), texts);
		return texts;
	}

	/** Move To... of the model file's own tree does what dragging there does. */
	@Test
	void movesASettingWithoutDragging() {
		page().activate(editor);
		List<?> columns = tables("Book").getColumns();
		Object first = columns.get(0);
		Object second = columns.get(1);
		editor.selectReveal(new StructuredSelection(first));
		settle();
		Tree tree = editor.getViewer().getTree();
		choose(tree.getMenu(), "&Move To...");
		editor.selectReveal(new StructuredSelection(second));
		Event enter = new Event();
		enter.keyCode = SWT.CR;
		tree.notifyListeners(SWT.KeyDown, enter);
		Menu choices = editor.getMoveToAction().getChoicesMenu();
		choose(choices, java.util.Arrays.stream(choices.getItems()).map(MenuItem::getText)
				.filter(text -> text.startsWith("Move After ")).findFirst().orElseThrow());
		choices.setVisible(false); // as a click on an item does; an open menu takes the next test's clicks
		settle();
		assertEquals(List.of(second, first), List.of(columns.get(0), columns.get(1)));
		assertEquals(List.of(first), editor.getViewer().getStructuredSelection().toList(), "what moved is selected");
		document.getEditingDomain().getCommandStack().undo();
		assertEquals(first, columns.get(0));
	}

	private static void choose(Menu menu, String text) {
		menu.notifyListeners(SWT.Show, new Event());
		java.util.Arrays.stream(menu.getItems()).filter(item -> item.getText().replaceAll("\t.*", "").equals(text))
				.findFirst().orElseThrow().notifyListeners(SWT.Selection, new Event());
	}

	private static List<String> texts(TreeItem parent, int count) {
		return java.util.Arrays.stream(parent.getItems()).limit(count).map(TreeItem::getText).toList();
	}

	private void select(EObject object) {
		page().activate(navigator);
		navigator.selectReveal(new StructuredSelection(object));
		settle();
	}

	private Combo combo(EStructuralFeature feature) {
		Field field = form.getForm().getFields().stream().filter(f -> f.getFeature() == feature).findFirst()
				.orElseThrow();
		return (Combo) form.getFormControl().getValueField(field).getControl();
	}

	private List<String> offered(EStructuralFeature feature) {
		return List.of(combo(feature).getItems());
	}

	/** What Ctrl+Space shows in an empty field. */
	private List<String> completed(EStructuralFeature feature) {
		Field field = form.getForm().getField(feature);
		org.junit.jupiter.api.Assertions.assertInstanceOf(Text.class,
				form.getFormControl().getValueField(field).getControl());
		return field.getEditing().propose("", 0).stream().map(p -> p.text()).toList();
	}

	private static void collect(TreeItem[] items, List<String> texts) {
		for (TreeItem item : items) {
			texts.add(item.getText());
			collect(item.getItems(), texts);
		}
	}

	@Test
	void showsAMistakeOnItsSetting() {
		var tracker = document.getValidation().getTracker();
		assertEquals(List.of(), tracker.getObjectsWithProblems(), "Librarian's file is right");
		FeatureColumn column = (FeatureColumn) tables("Book").getColumns().get(1);
		select(column);
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, column, P.getFeatureColumn_Feature(), "isbm"));
		settle();
		assertEquals(List.of(column), tracker.getObjectsWithProblems());
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(model()), "and up the tree");
		String shown = form.getForm().getProblem(form.getForm().getField(P.getFeatureColumn_Feature()));
		assertEquals("Book's columns: Book has no feature 'isbm'; did you mean 'isbn'?", shown);

		domain.getCommandStack().undo();
		settle();
		assertEquals(List.of(), tracker.getObjectsWithProblems());
	}

	@Test
	void aMultiLineFieldShowsItsLines() {
		select(model().getLanguage().get(2));
		Field description = form.getForm().getField(P.getClassLanguage_Description());
		Text text = (Text) form.getFormControl()
				.getValueField(description).getControl();
		assertTrue(text.getSize().y >= 4 * text.getLineHeight(), text.getSize().toString());
	}

	@Test
	void theSameEditorsAreEverywhere() {
		assertSame(document.getValueEditors(), form.getForm() == null ? document.getValueEditors()
				: form.getForm().getValueEditors());
		assertSame(document.getValueEditors(), ValueEditors.of(document.getEditingDomain()));
		assertSame(document.getValueEditors(), new DocumentPropertySheetPage(document).getPropertySourceProvider()
				.getEditors());
	}

	@Test
	void picksAClassAndShowsTheProblemOfANameThatIsntFound() {
		ClassTables book = tables("Book");
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, book, P.getClassEntry_Name(), "Bok"));
		select(book);
		Field field = form.getForm().getField(P.getClassEntry_Target());
		assertEquals("There is no class 'Bok' in library; did you mean 'Book'?", form.getForm().getProblem(field));

		Combo target = combo(P.getClassEntry_Target());
		target.select(List.of(target.getItems()).indexOf("Writer"));
		target.notifyListeners(SWT.Selection, new Event());
		settle();
		assertEquals("Writer", book.getName(), "the file holds the name");
		assertEquals(null, form.getForm().getProblem(field));
		domain.getCommandStack().undo();
		assertEquals("Bok", book.getName());
	}

	@Test
	void showsATabsReferencesAsAList() {
		ClassNavigation library = model().getNavigation().stream()
				.filter(c -> "Library".equals(c.getName())).findFirst().orElseThrow();
		select(library.getTabs().get(0));
		Field field = form.getForm().getField(P.getNavigatorTab_Targets());
		assertTrue(field.isEditable());
		assertEquals(String.join(", ", library.getTabs().get(0).getReferences()), field.getText());
		assertTrue(field.getChoices().containsAll(field.getValues()));
	}

	@Test
	void formsHideNoSetting() {
		List<String> hidden = new ArrayList<>();
		for (EClassifier classifier : P.getEClassifiers()) {
			if (!(classifier instanceof EClass eClass) || eClass.isAbstract()) {
				continue;
			}
			EObject settings = EcoreUtil.create(eClass);
			ObjectForm fields = ObjectForm.of(settings, document.getEditingDomain(), Initialization.fromAnnotations(),
					document.getLabelAdapterFactory());
			for (EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
				boolean picked = eClass.getEAllReferences().stream().anyMatch(reference -> reference.isDerived()
						&& fields.getField(reference) != null
						&& Behavior.storedIn(settings, reference).contains(feature));
				boolean child = feature instanceof EReference reference && reference.isContainment();
				if (!child && !picked && !feature.isDerived() && fields.getField(feature) == null) {
					hidden.add(eClass.getName() + "." + feature.getName());
				}
			}
			fields.dispose();
		}
		assertEquals(List.of(), hidden);
	}

}
