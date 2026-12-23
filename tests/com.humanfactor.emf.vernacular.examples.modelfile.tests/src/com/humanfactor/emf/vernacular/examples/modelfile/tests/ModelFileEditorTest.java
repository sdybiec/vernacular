/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.modelfile.tests;

import static org.junit.jupiter.api.Assertions.assertSame;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.app.ui.DocumentPropertySheetPage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.modelfile.ModelFile;
import com.humanfactor.emf.vernacular.examples.modelfile.ModelFileClasses;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;
import com.humanfactor.emf.vernacular.workbench.design.DomainElement;
import com.humanfactor.emf.vernacular.workbench.design.DomainFeature;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.examples.modelfile.ModelFileNavigator;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.FeatureColumn;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/** Edits a copy of Librarian's model file in the prototype, running as the application. */
class ModelFileEditorTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;
	private static final String MODEL = "/com.humanfactor.emf.vernacular.examples.library/model/";

	private final ModelDocument document = ModelFile.getDocument();
	private ModelFileNavigator navigator;
	private ModelFileClasses classes;
	private FormView form;
	private Path file;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() throws Exception {
		for (String name : List.of("library.vernacular", "library.properties", "icons/no-author.png")) {
			Path copy = folder.resolve(name);
			Files.createDirectories(copy.getParent());
			try (InputStream in = URIConverter.INSTANCE.createInputStream(URI.createPlatformPluginURI(MODEL + name, true))) {
				Files.write(copy, in.readAllBytes());
			}
		}
		file = folder.resolve("library.vernacular");
		ModelFile.setTarget(Library.PACKAGE);
		assertEquals(Diagnostic.OK, document.open(URI.createFileURI(file.toString())).getSeverity());
		navigator = (ModelFileNavigator) page().showView(ModelFileNavigator.ID);
		classes = (ModelFileClasses) page().showView(ModelFileClasses.ID);
		form = (FormView) page().showView("com.humanfactor.emf.vernacular.examples.modelfile.form", null, IWorkbenchPage.VIEW_VISIBLE);
		settle();
	}

	@AfterEach
	void tearDown() {
		// Leave nothing unsaved, so exiting asks nothing.
		document.close();
	}

	@Test
	void showsATabForEachContext() {
		assertEquals(List.of("Language", "Icons", "Navigation", "Forms", "Tables", "Diagrams", "Actions", "Preferences"),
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
		TreeViewer viewer = classes.getViewer();
		assertEquals(List.of("Library", "Writer", "Book", "Category"), java.util.Arrays.stream(viewer.getTree().getItems())
				.map(item -> ((DomainElement) item.getData()).getName()).toList(), "the model's own order");
		TreeItem book = viewer.getTree().getItem(2);
		viewer.expandAll();
		assertEquals(List.of("Language", "Icons", "Navigation", "Forms", "Tables", "Actions"),
				texts(book, 6));
		List<String> texts = texts(viewer);
		assertTrue(texts.containsAll(List.of("Hide Books Without an Author when no author", "Catalog", "isbn : EString  Language")),
				texts.toString());

		// What is selected here can be edited in the form.
		page().activate(classes);
		classes.selectReveal(new StructuredSelection(tables("Book").getColumns().get(1)));
		settle();
		assertEquals(List.of("title", "isbn", "pages", "category", "author"), offered(P.getFeatureColumn_Feature()));
	}

	@Test
	void customizesAClassInAnotherContextAndFollowsRenames() {
		TreeViewer viewer = classes.getViewer();
		DomainElement writer = (DomainElement) viewer.getTree().getItem(1).getData();
		EditingDomain domain = document.getEditingDomain();
		ObjectAction icons = document.getInteraction().getActions().stream()
				.filter(action -> action.getId().equals("vernacular.customize.icons")).findFirst().orElseThrow();
		assertTrue(icons.appliesTo(List.of(writer)));
		domain.getCommandStack().execute(icons.createCommand(domain, List.of(writer)));
		settle();
		assertEquals("Writer  Language, Icons, Forms", roots(viewer).get(1));
		viewer.expandAll();
		assertEquals(List.of("Language", "Icons", "Forms"), texts(viewer.getTree().getItem(1), 3));

		domain.getCommandStack().execute(SetCommand.create(domain, tables("Book"), P.getClassEntry_Name(), "Bok"));
		settle();
		assertEquals("Bok  Tables, not in the model", roots(viewer).getLast());
		assertFalse(roots(viewer).get(2).contains("Tables"));
		domain.getCommandStack().undo();
		domain.getCommandStack().undo();
		settle();
		assertEquals("Writer  Language, Forms", roots(viewer).get(1));
		assertEquals(4, roots(viewer).size());
	}

	@Test
	void showsAClassInTheFormWithNothingToEdit() {
		page().activate(classes);
		classes.selectReveal(new StructuredSelection(ModelFile.getApplication().getTypes().get(2)));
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
		TreeViewer viewer = classes.getViewer();
		page().activate(classes);
		EObject entry = ModelFile.getModel().getLanguage().stream().filter(c -> "Book".equals(c.getName())).findFirst()
				.orElseThrow().getFeatures().get(0);
		classes.selectReveal(new StructuredSelection(entry));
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
		assertTrue(document.isDirty());
		document.save();
		assertFalse(document.isDirty());
		assertFalse(Files.readString(file).contains("DomainClass"));
		try (var files = Files.list(folder)) {
			assertEquals(List.of("icons", "library.properties", "library.vernacular"),
					files.map(path -> path.getFileName().toString()).sorted().toList());
		}
		document.close();
		settle();
		assertEquals(List.of(), roots(classes.getViewer()));
		assertEquals(Diagnostic.OK, document.open(URI.createFileURI(file.toString())).getSeverity());
		settle();
		assertEquals(4, roots(classes.getViewer()).size());
	}

	@Test
	void editsTheFilesOfAModelsOtherPackagesWithIt() throws Exception {
		document.close();
		EPackage shop = ePackage("shop", "Shop");
		EPackage people = ePackage("people", "Person");
		EReference staff = EcoreFactory.eINSTANCE.createEReference();
		staff.setName("staff");
		staff.setEType(people.getEClassifier("Person"));
		staff.setContainment(true);
		((EClass) shop.getEClassifier("Shop")).getEStructuralFeatures().add(staff);
		Path file = write("shop", "<language name=\"Shop\" label=\"{name}\"/>");
		Path beside = write("people", "<language name=\"Person\" label=\"{nam}\"/>");
		String another = Files.readString(write("unrelated", "<language name=\"Other\"/>"));
		ModelFile.setTarget(shop);
		document.open(URI.createFileURI(file.toString()));
		settle();
		TreeViewer viewer = classes.getViewer();
		assertEquals(List.of("Shop  Language", "people  people.vernacular"),
				roots(viewer).stream().map(String::strip).toList());
		viewer.expandAll();
		assertEquals("Person", ((DomainElement) viewer.getTree().getItem(1).getItem(0).getData()).getName());

		VernacularModel other = ModelFile.getApplication().getPackages().get(0).getFile();
		var tracker = document.getValidation().getTracker();
		assertEquals(List.of(other.getLanguage().get(0)), tracker.getObjectsWithProblems(),
				"checked against its own package");
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, other.getLanguage().get(0),
				P.getClassLanguage_Label(), "{name}!"));
		settle();
		assertEquals(List.of(), tracker.getObjectsWithProblems());
		assertTrue(document.isDirty());
		document.save();
		assertTrue(Files.readString(beside).contains("{name}!"), "saved with the document");
		assertEquals(another, Files.readString(folder.resolve("unrelated.vernacular")));
	}

	private static EPackage ePackage(String name, String className) {
		EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
		ePackage.setName(name);
		ePackage.setNsURI("http://example.org/" + name + "/1.0");
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(className);
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName("name");
		attribute.setEType(EcorePackage.Literals.ESTRING);
		eClass.getEStructuralFeatures().add(attribute);
		ePackage.getEClassifiers().add(eClass);
		return ePackage;
	}

	private Path write(String name, String settings) throws Exception {
		return Files.writeString(folder.resolve(name + ".vernacular"), "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
				+ "<vernacular:VernacularModel xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
				+ " xmlns:vernacular=\"http://www.humanfactor.com/vernacular/file/1.0\" packageURI=\"http://example.org/"
				+ name + "\" modelVersion=\"1.0\">" + settings + "</vernacular:VernacularModel>\n");
	}

	@Test
	void offersTheModelsNames() {
		select(tables("Book"));
		assertEquals(List.of("Library", "Writer", "Book"), offered(P.getClassEntry_Target()));
		select(tables("Book").getColumns().get(1));
		assertEquals(List.of("title", "isbn", "pages", "category", "author"), offered(P.getFeatureColumn_Feature()));
	}

	@Test
	void editsUndoAndSaveAFileThatStillLoads() throws Exception {
		EditingDomain domain = document.getEditingDomain();
		int before = tables("Book").getColumns().size();
		domain.getCommandStack().execute(AddCommand.create(domain, tables("Book"), P.getClassTables_Columns(),
				VernacularFactory.eINSTANCE.createFeatureColumn()));
		FeatureColumn column = (FeatureColumn) tables("Book").getColumns().get(before);
		select(column);
		Combo feature = combo(P.getFeatureColumn_Feature());
		feature.setText("title");
		feature.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals("title", column.getFeature());
		domain.getCommandStack().undo();
		assertEquals(null, column.getFeature());
		domain.getCommandStack().redo();

		document.save();
		assertFalse(document.isDirty());
		assertTrue(Files.readString(file).contains("feature=\"title\""));
		FileSettings settings = VernacularFiles.check(Library.PACKAGE, List.of(ModelFile.getModel()));
		assertEquals(before + 1, settings.getColumns(Library.BOOK).size());
	}

	private IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private static ClassTables tables(String className) {
		return ModelFile.getModel().getTables().stream().filter(c -> className.equals(c.getName())).findFirst()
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

	private static void collect(TreeItem[] items, List<String> texts) {
		for (TreeItem item : items) {
			texts.add(item.getText());
			collect(item.getItems(), texts);
		}
	}

	private static void settle() {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 300;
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
		assertEquals(Diagnostic.ERROR, tracker.getSeverity(ModelFile.getModel()), "and up the tree");
		String shown = form.getForm().getProblem(form.getForm().getField(P.getFeatureColumn_Feature()));
		assertEquals("Book's columns: Book has no feature 'isbm'; did you mean 'isbn'?", shown);

		domain.getCommandStack().undo();
		settle();
		assertEquals(List.of(), tracker.getObjectsWithProblems());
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
		ClassNavigation library = ModelFile.getModel().getNavigation().stream()
				.filter(c -> "Library".equals(c.getName())).findFirst().orElseThrow();
		select(library.getTabs().get(0));
		Field field = form.getForm().getField(P.getNavigatorTab_Targets());
		assertTrue(field.isEditable());
		assertEquals(String.join(", ", library.getTabs().get(0).getReferences()), field.getText());
		assertTrue(field.getChoices().containsAll(field.getValues()));
	}

	@Test
	void formsWithPickersHideNoSetting() {
		for (EClass eClass : List.of(P.getNavigatorTab(), P.getWizardPage(), P.getNodeSettings(), P.getEdgeSettings())) {
			EObject settings = EcoreUtil.create(eClass);
			ObjectForm fields = ObjectForm.of(settings, document.getEditingDomain(), Initialization.fromAnnotations(),
					document.getLabelAdapterFactory());
			for (EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
				boolean picked = eClass.getEAllReferences().stream().anyMatch(reference -> reference.isDerived()
						&& fields.getField(reference) != null
						&& Behavior.storedIn(settings, reference).contains(feature));
				boolean child = feature instanceof EReference reference && reference.isContainment();
				assertTrue(child || picked || feature.isDerived() || fields.getField(feature) != null,
						eClass.getName() + "." + feature.getName());
			}
			fields.dispose();
		}
	}
}
