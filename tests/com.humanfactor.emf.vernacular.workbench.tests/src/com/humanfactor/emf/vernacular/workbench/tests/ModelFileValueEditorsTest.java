/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.common.util.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.file.FileReferences;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ModelFileValueEditors;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;

/**
 * Each setting of a model file that refers to the model completes from the
 * class it is about: Shop {items: Item[*], containment}, Item {name, stock},
 * and Book, an Item with {isbn, sequel: Book}.
 */
class ModelFileValueEditorsTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private final ValueEditors editors = ModelFileValueEditors.create();
	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
	private final VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();

	@BeforeEach
	void setUp() {
		shop.setName("shop");
		EClass store = eClass("Shop");
		EClass item = eClass("Item");
		EClass book = eClass("Book");
		book.getESuperTypes().add(item);
		reference(store, "items", item, true, true);
		attribute(item, "name", false);
		attribute(item, "stock", true);
		attribute(book, "isbn", false);
		reference(book, "sequel", book, false, false);
		Behavior behavior = ApplicationDesign.addTo(FileReferences.addTo(Behavior.create(), settings -> shop));
		behavior.install(P);
		Resource resource = new ResourceImpl(URI.createURI("memory:/shop.vernacular"));
		new ResourceSetImpl().getResources().add(resource);
		resource.getContents().add(file);
		ApplicationDesign.open(file, shop);
	}

	@AfterEach
	void tearDown() {
		Behavior.uninstall(DesignPackage.eINSTANCE);
		Behavior.uninstall(P);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private static void attribute(EClass owner, String name, boolean derived) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		attribute.setDerived(derived);
		attribute.setChangeable(!derived);
		owner.getEStructuralFeatures().add(attribute);
	}

	private static void reference(EClass owner, String name, EClass type, boolean many, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setUpperBound(many ? -1 : 1);
		reference.setContainment(containment);
		owner.getEStructuralFeatures().add(reference);
	}

	/** Adds a setting to an object's list, as New does. */
	@SuppressWarnings("unchecked")
	private static <T extends EObject> T add(EObject owner, EStructuralFeature list, EClass type) {
		T added = (T) VernacularFactory.eINSTANCE.create(type);
		if (list.isMany()) {
			((List<EObject>) owner.eGet(list)).add(added);
		} else {
			owner.eSet(list, added);
		}
		return added;
	}

	private <T extends ClassEntry> T entry(EStructuralFeature context, EClass type, String name) {
		T entry = add(file, context, type);
		entry.setName(name);
		return entry;
	}

	@Test
	void colorsAndPictures() {
		var palette = add(file, P.getVernacularModel_Palette(), P.getPalette());
		for (String name : List.of("teal", "tan", "orange")) {
			var color = VernacularFactory.eINSTANCE.createPaletteColor();
			color.setName(name);
			color.setValue("#1b9e77");
			((com.humanfactor.emf.vernacular.model.Palette) palette).getColors().add(color);
		}
		ClassEntry icons = entry(P.getVernacularModel_Icons(), P.getClassIcons(), "Item");
		EObject design = add(icons, P.getClassIcons_Icon(), P.getIconDesign());
		EObject shape = add(design, P.getIconDesign_Shape(), P.getShapeDesign());
		assertEquals(List.of("teal", "tan", "orange"), offered(shape, P.getShapeDesign_Fill(), ""));
		assertEquals(List.of("teal", "tan"), offered(shape, P.getShapeDesign_Fill(), "T"));
		assertEquals(List.of("teal", "tan", "orange"), offered(shape, P.getShapeDesign_Stroke(), "teal"), "to change it");
		EObject figure = add(design, P.getIconDesign_Figure(), P.getFigureDesign());
		List<String> books = offered(figure, P.getFigureDesign_Figure(), "book");
		assertTrue(books.contains("fontawesome/book") && books.stream().allMatch(name -> name.contains("book")),
				books.toString());
	}

	private List<String> offered(EObject setting, EStructuralFeature feature, String text) {
		return editors.edit(setting, feature).propose(text, text.length()).stream().map(Proposal::text).toList();
	}

	@Test
	void languageAndIconsAreAboutTheirClass() {
		ClassEntry language = entry(P.getVernacularModel_Language(), P.getClassLanguage(), "Book");
		assertEquals(List.of("{name}"), offered(language, P.getClassLanguage_Label(), "{n"));
		assertEquals(List.of("{sequel.isbn}"), offered(language, P.getClassLanguage_Tooltip(), "{sequel.i"));
		language.setName("Shop");
		assertEquals(List.of(), offered(language, P.getClassLanguage_Label(), "{n"), "whatever the class is now");
		language.setName("Magazine");
		assertEquals(List.of(), offered(language, P.getClassLanguage_Label(), "{"), "not a class");

		EObject items = add(entry(P.getVernacularModel_Navigation(), P.getClassNavigation(), "Shop"),
				P.getClassNavigation_Features(), P.getFeatureNavigation());
		EObject grouping = VernacularFactory.eINSTANCE.createGrouping();
		items.eSet(P.getFeatureNavigation_Grouping(), grouping);
		assertEquals(List.of("{items}", "{items#}"), offered(grouping, P.getGrouping_Label(), "{i"), "a group's label is about its owner");

		ClassEntry icons = entry(P.getVernacularModel_Icons(), P.getClassIcons(), "Book");
		EObject decorator = add(icons, P.getClassIcons_Decorators(), P.getDecoratorSettings());
		assertEquals(List.of("no sequel"), offered(decorator, P.getDecoratorSettings_Condition(), "no s").stream()
				.filter(text -> text.equals("no sequel")).toList());
	}

	@Test
	void conditionsNameTheFilesPreferences() {
		var preference = VernacularFactory.eINSTANCE.createPreferenceSettings();
		file.getPreferences().add(preference);
		ClassEntry icons = entry(P.getVernacularModel_Icons(), P.getClassIcons(), "Book");
		EObject decorator = add(icons, P.getClassIcons_Decorators(), P.getDecoratorSettings());
		assertEquals(List.of(), offered(decorator, P.getDecoratorSettings_Condition(), "$"), "one without a name yet");
		preference.setName("showOld");
		assertEquals(List.of("$showOld"), offered(decorator, P.getDecoratorSettings_Condition(), "$"));
	}

	@Test
	void columnsAreAboutTheirRows() {
		ClassEntry tables = entry(P.getVernacularModel_Tables(), P.getClassTables(), "Shop");
		EObject column = add(tables, P.getClassTables_Columns(), P.getFeatureColumn());
		assertEquals(List.of("items"), offered(column, P.getFeatureColumn_Feature(), "i"));
		EObject treeColumn = add(tables, P.getClassTables_TreeColumns(), P.getFeatureColumn());
		List<String> below = offered(treeColumn, P.getFeatureColumn_Feature(), "");
		assertTrue(below.containsAll(List.of("name", "stock")), "what is in a shop: " + below);
	}

	@Test
	void fieldsAreWhatTheirPageCanShow() {
		ClassEntry forms = entry(P.getVernacularModel_Forms(), P.getClassForms(), "Item");
		EObject page = add(forms, P.getClassForms_Wizard(), P.getWizardPage());
		EObject section = add(page, P.getWizardPage_Sections(), P.getSection());
		EObject field = add(section, P.getSection_Fields(), P.getField());
		List<String> wizard = offered(field, P.getField_Feature(), "");
		assertTrue(wizard.contains("name"), wizard.toString());
		assertFalse(wizard.contains("stock"), "a wizard fills in no derived value");
		assertEquals(List.of("not name"), offered(field, P.getField_EnabledWhen(), "not n"));
	}

	@Test
	void ordersAreAboutTheValues() {
		ClassEntry navigation = entry(P.getVernacularModel_Navigation(), P.getClassNavigation(), "Shop");
		FeatureEntry items = add(navigation, P.getClassNavigation_Features(), P.getFeatureNavigation());
		assertEquals(List.of(), offered(items, P.getFeatureNavigation_Order(), "n"), "no feature yet");
		items.setName("items");
		assertEquals(List.of("name"), offered(items, P.getFeatureNavigation_Order(), "n"));
	}

	@Test
	void actionsSetTheirClass() {
		ClassEntry actions = entry(P.getVernacularModel_Actions(), P.getClassActions(), "Item");
		EObject action = add(actions, P.getClassActions_Actions(), P.getActionSettings());
		assertEquals(List.of("name = "), offered(action, P.getActionSettings_Values(), ""), "stock can't be set");
		assertEquals(List.of("not name"), offered(action, P.getActionSettings_Condition(), "not n"));
	}

	@Test
	void aDiagramsNodesFollowTheirPaths() {
		ClassEntry diagrams = entry(P.getVernacularModel_Diagrams(), P.getClassDiagrams(), "Shop");
		EObject diagram = add(diagrams, P.getClassDiagrams_Diagrams(), P.getDiagramSettings());
		EObject node = add(diagram, P.getDiagramSettings_Nodes(), P.getNodeSettings());
		assertEquals(List.of("items"), offered(node, P.getNodeSettings_Path(), ""));
		EObject style = add(node, P.getNodeSettings_Styles(), P.getStyleSettings());
		assertEquals(List.of(), offered(style, P.getStyleSettings_Condition(), "not n"), "no path yet");
		node.eSet(P.getNodeSettings_Path(), "items");
		assertEquals(List.of("not name"), offered(style, P.getStyleSettings_Condition(), "not n"));
		node.eSet(P.getNodeSettings_Type(), "Book");
		assertEquals(List.of("not isbn"), offered(style, P.getStyleSettings_Condition(), "not i"));

		EObject edge = add(diagram, P.getDiagramSettings_Edges(), P.getEdgeSettings());
		edge.eSet(P.getEdgeSettings_Source(), "Book");
		EObject line = add(edge, P.getEdgeSettings_Styles(), P.getStyleSettings());
		assertEquals(List.of("not isbn"), offered(line, P.getStyleSettings_Condition(), "not i"));
	}
}
