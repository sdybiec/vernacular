/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.edit.ui.properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.ItemPropertyDescriptorDecorator;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColorCellEditor;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.vernacular.edit.DisplayNames;
import org.vernacular.edit.ModelAnnotations;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.file.VernacularFiles;
import org.vernacular.edit.ui.table.ModelTable;
import org.vernacular.edit.ui.table.TableColumns;
import org.vernacular.validation.tests.LibraryModel;

/** The property sheet page and the property editors, in a real shell. */
class PropertySheetTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	/** Editions of books: a cover color, a publisher with suggestions, a tint. */
	private static final EPackage EDITIONS = EcoreFactory.eINSTANCE.createEPackage();
	private static final EClass EDITION = EcoreFactory.eINSTANCE.createEClass();
	private static final EAttribute COVER = attribute("cover", EcorePackage.Literals.ESTRING, "color");
	private static final EAttribute PUBLISHER = attribute("publisher", EcorePackage.Literals.ESTRING, "suggest");
	private static final EAttribute NOTES = attribute("notes", EcorePackage.Literals.ESTRING, null);
	private static final EAttribute TINT;

	static {
		EDITIONS.setName("editions");
		EDITIONS.setNsURI("test:editions");
		EDITIONS.setNsPrefix("editions");
		EDITION.setName("Edition");
		EDataType rgb = EcoreFactory.eINSTANCE.createEDataType();
		rgb.setName("RGB");
		rgb.setInstanceClass(RGB.class);
		EDITIONS.getEClassifiers().addAll(List.of(EDITION, rgb));
		TINT = attribute("tint", rgb, null);
		EDITION.getEStructuralFeatures().addAll(List.of(COVER, PUBLISHER, NOTES, TINT));
	}

	private static EAttribute attribute(String name, EDataType type, String editor) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		if (editor != null) {
			attribute.getEAnnotations().add(annotation(editor));
		}
		return attribute;
	}

	private static EAnnotation annotation(String editor) {
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(PropertyEditors.EDITOR, editor);
		return annotation;
	}

	private ReflectiveItemProviderAdapterFactory itemProviders;
	private AdapterFactoryEditingDomain domain;
	private Resource resource;
	private Shell shell;
	private EObject dune;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		domain = new AdapterFactoryEditingDomain(itemProviders, new BasicCommandStack());
		resource = new ResourceImpl(URI.createURI("test:library"));
		domain.getResourceSet().getResources().add(resource);
		EObject library = m.newLibrary("City");
		dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 412);
		m.books(library).add(dune);
		resource.getContents().add(library);
		shell = new Shell(Display.getDefault());
		shell.setSize(600, 400);
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		itemProviders.dispose();
	}

	@Test
	void showsDisplayNamesAndDescriptions() {
		try {
			DisplayNames.setName(m.bookPages, "Page count");
			DisplayNames.setDescription(m.bookPages, "Printed pages, not counting covers.");
			ModelPropertySheetPage page = page();
			page.selectionChanged(null, new StructuredSelection(dune));
			assertEquals(List.of("Title", "Isbn", "Page count", "Author"), names(page));
			ModelPropertySourceProvider provider = new ModelPropertySourceProvider(itemProviders,
					PropertyEditors.empty());
			org.eclipse.ui.views.properties.IPropertyDescriptor pages = java.util.Arrays
					.stream(provider.getPropertySource(dune).getPropertyDescriptors())
					.filter(d -> "Page count".equals(d.getDisplayName())).findFirst().orElseThrow();
			assertEquals("Printed pages, not counting covers.", pages.getDescription());
		} finally {
			DisplayNames.setName(m.bookPages, null);
			DisplayNames.setDescription(m.bookPages, null);
		}
	}

	@Test
	void listsPropertiesInModelOrder() {
		ModelPropertySheetPage page = page();
		page.selectionChanged(null, new StructuredSelection(dune));
		assertEquals(List.of("Title", "Isbn", "Pages", "Author"), names(page));

		page.setModelOrder(false);
		assertEquals(List.of("Author", "Isbn", "Pages", "Title"), names(page), "alphabetical");
	}

	@Test
	void showsProblemsBesideProperties() {
		ModelPropertySheetPage page = page();
		page.setProblems((object, feature) -> feature == m.bookTitle
				? new BasicDiagnostic(Diagnostic.ERROR, "test", 0, "Title must not be blank.", new Object[] { object })
				: feature == m.bookPages
						? new BasicDiagnostic(Diagnostic.INFO, "test", 0, "Long.", new Object[] { object })
						: null);
		page.selectionChanged(null, new StructuredSelection(dune));
		Image plain = item(page, "Isbn").getImage(1);
		assertNotNull(plain, "the value's icon");
		assertNotSame(plain, item(page, "Title").getImage(1), "marked");
		assertSame(plain, item(page, "Pages").getImage(1), "infos are not marked");
		assertTrue(page.getProblems().getProblem(dune, m.bookTitle).getMessage().startsWith("Title"));
	}

	@Test
	void choosesEditorsByDescriptorFeatureAnnotationAndType() {
		EObject first = edition("Ace", "#1E90FF");
		EObject second = edition("Baen", null);
		edition("ace", null);
		PropertyEditors editors = PropertyEditors.fromAnnotations();

		CellEditor publisher = editors.createEditor(shell, second, descriptor(second, PUBLISHER));
		assertInstanceOf(SuggestionCellEditor.class, publisher);
		assertEquals(List.of("Ace"), ((SuggestionCellEditor) publisher).getSuggestions(),
				"values used elsewhere, once each, not its own");
		publisher.setValue("Tor");
		assertEquals("Tor", publisher.getValue(), "any text, not only a suggestion");

		CellEditor cover = editors.createEditor(shell, first, descriptor(first, COVER));
		assertInstanceOf(ColorCellEditor.class, cover);
		cover.setValue("#1E90FF");
		assertEquals("#1E90FF", cover.getValue(), "a hex string in and out");
		assertInstanceOf(ColorCellEditor.class, editors.createEditor(shell, first, descriptor(first, TINT)), "by type");
		assertNull(editors.createEditor(shell, first, descriptor(first, NOTES)), "EMF's editor");
		assertNull(PropertyEditors.empty().createEditor(shell, second, descriptor(second, PUBLISHER)),
				"annotations ignored");

		PropertyEditors custom = PropertyEditors.fromAnnotations().feature(NOTES,
				PropertyEditors.suggestions(object -> List.of("First printing", "Signed")));
		CellEditor notes = custom.createEditor(shell, first, descriptor(first, NOTES));
		assertEquals(List.of("First printing", "Signed"), ((SuggestionCellEditor) notes).getSuggestions());
		CellEditor fromDescriptor = new ModelPropertySourceProvider.ModelPropertyDescriptor(first,
				descriptor(first, NOTES), custom).createPropertyEditor(shell);
		assertInstanceOf(SuggestionCellEditor.class, fromDescriptor, "the property sheet asks the same editors");
		assertInstanceOf(TextCellEditor.class, new ModelPropertySourceProvider.ModelPropertyDescriptor(first,
				descriptor(first, NOTES), PropertyEditors.empty()).createPropertyEditor(shell));
	}

	@Test
	void aFileChoosesEditorsBeforeAnnotations() {
		EObject first = edition("Ace", null);
		org.vernacular.model.VernacularModel file = org.vernacular.model.VernacularFactory.eINSTANCE
				.createVernacularModel();
		file.setPackageURI("test:editions");
		org.vernacular.model.ClassSettings entry = org.vernacular.model.VernacularFactory.eINSTANCE
				.createClassSettings();
		entry.setName("Edition");
		file.getClasses().add(entry);
		for (String[] setting : new String[][] { { "notes", "suggest" }, { "cover", "suggest" } }) {
			org.vernacular.model.FeatureSettings feature = org.vernacular.model.VernacularFactory.eINSTANCE
					.createFeatureSettings();
			feature.setName(setting[0]);
			feature.setEditor(setting[1]);
			entry.getFeatures().add(feature);
		}
		VernacularFiles.register(EDITIONS, file);
		try {
			PropertyEditors editors = PropertyEditors.fromAnnotations();
			assertInstanceOf(SuggestionCellEditor.class, editors.createEditor(shell, first, descriptor(first, NOTES)),
					"set by the file");
			assertInstanceOf(SuggestionCellEditor.class, editors.createEditor(shell, first, descriptor(first, COVER)),
					"the file wins over the color annotation");
			assertNull(PropertyEditors.empty().createEditor(shell, first, descriptor(first, NOTES)), "files ignored");
		} finally {
			VernacularFiles.unregister(EDITIONS);
		}
	}

	@Test
	void categoriesComeFromTheDomainAnnotation() {
		EObject first = edition("Ace", null);
		EAnnotation category = EcoreFactory.eINSTANCE.createEAnnotation();
		category.setSource(ModelAnnotations.SOURCE);
		category.getDetails().put(ModelAnnotations.CATEGORY, " Printing ");
		NOTES.getEAnnotations().add(category);
		try {
			assertEquals("Printing", new ModelPropertySourceProvider.ModelPropertyDescriptor(first,
					descriptor(first, NOTES), PropertyEditors.empty()).getCategory());
			assertNull(new ModelPropertySourceProvider.ModelPropertyDescriptor(first, descriptor(first, PUBLISHER),
					PropertyEditors.empty()).getCategory(), "none given");
		} finally {
			NOTES.getEAnnotations().remove(category);
		}
	}

	@Test
	void anItemDescriptorCanMakeItsOwnEditor() {
		EObject edition = edition("Ace", null);
		IItemPropertyDescriptor plain = descriptor(edition, NOTES);
		CellEditor[] made = new CellEditor[1];
		class OwnEditor extends ItemPropertyDescriptorDecorator
				implements PropertyEditorFactory {
			OwnEditor() {
				super(edition, plain);
			}

			@Override
			public CellEditor createEditor(Composite parent, EObject object,
					IItemPropertyDescriptor descriptor) {
				made[0] = new TextCellEditor(parent);
				return made[0];
			}
		}
		CellEditor editor = PropertyEditors.empty().createEditor(shell, edition, new OwnEditor());
		assertSame(made[0], editor);
	}

	@Test
	void reportsAnUnknownEditorName() {
		EAttribute wheel = attribute("wheel", EcorePackage.Literals.ESTRING, "wheel");
		EClass shelf = EcoreFactory.eINSTANCE.createEClass();
		shelf.setName("Shelf");
		shelf.getEStructuralFeatures().add(wheel);
		EDITIONS.getEClassifiers().add(shelf);
		try {
			EObject object = EcoreUtil.create(shelf);
			IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
					() -> PropertyEditors.fromAnnotations().createEditor(shell, object, descriptor(object, wheel)));
			assertTrue(error.getMessage().contains("No property editor 'wheel' for wheel"), error.getMessage());
		} finally {
			EDITIONS.getEClassifiers().remove(shelf);
		}
	}

	@Test
	void readOnlyPropertiesGetNoEditor() {
		EObject edition = edition("Ace", null);
		IItemPropertyDescriptor readOnly = new ItemPropertyDescriptorDecorator(edition,
				descriptor(edition, PUBLISHER)) {
			@Override
			public boolean canSetProperty(Object object) {
				return false;
			}
		};
		assertNull(PropertyEditors.fromAnnotations().createEditor(shell, edition, readOnly));
	}

	@Test
	void tableCellsUseTheSameEditors() {
		ModelTable table = new ModelTable(shell, domain, itemProviders, TableColumns.empty().getColumns(m.book));
		assertNotNull(table.getPropertyEditors());
		PropertyEditors editors = PropertyEditors.empty();
		table.setPropertyEditors(editors);
		assertSame(editors, table.getPropertyEditors());
	}

	@Test
	void convertsHexColors() {
		assertEquals(new RGB(30, 144, 255), PropertyEditors.fromHex("#1e90ff"));
		assertEquals(new RGB(0, 0, 0), PropertyEditors.fromHex(" 000000 "));
		assertNull(PropertyEditors.fromHex("blue"));
		assertEquals("#1E90FF", PropertyEditors.toHex(new RGB(30, 144, 255)));
		assertNull(PropertyEditors.toHex(null));
	}

	private EObject edition(String publisher, String cover) {
		EObject edition = EcoreUtil.create(EDITION);
		edition.eSet(PUBLISHER, publisher);
		edition.eSet(COVER, cover);
		resource.getContents().add(edition);
		return edition;
	}

	private ModelPropertySheetPage page() {
		ModelPropertySheetPage page = new ModelPropertySheetPage(domain);
		page.createControl(shell);
		page.getControl().setSize(600, 400);
		return page;
	}

	private IItemPropertyDescriptor descriptor(EObject object, Object feature) {
		IItemPropertySource source = (IItemPropertySource) itemProviders.adapt(object, IItemPropertySource.class);
		return source.getPropertyDescriptor(object, feature);
	}

	private static List<String> names(ModelPropertySheetPage page) {
		List<String> names = new ArrayList<>();
		for (TreeItem item : ((Tree) page.getControl()).getItems()) {
			names.add(item.getText(0));
		}
		return names;
	}

	private static TreeItem item(ModelPropertySheetPage page, String name) {
		for (TreeItem item : ((Tree) page.getControl()).getItems()) {
			if (item.getText(0).equals(name)) {
				return item;
			}
		}
		throw new AssertionError("No property " + name + " in " + names(page));
	}
}
