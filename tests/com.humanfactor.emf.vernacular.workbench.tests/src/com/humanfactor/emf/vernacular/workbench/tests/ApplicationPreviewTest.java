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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;

/** An application shown with the settings being designed, over made-up objects or a document. */
class ApplicationPreviewTest {

	private static final EcoreFactory ECORE = EcoreFactory.eINSTANCE;
	private static final EcorePackage TYPES = EcorePackage.eINSTANCE;

	private EPackage shop;
	private EPackage people;
	private EClass store;
	private EClass item;
	private ApplicationPreview preview;

	@TempDir
	Path folder;

	@BeforeEach
	void createModel() {
		people = ePackage("people");
		EClass person = eClass(people, "Person");
		attribute(person, "name", TYPES.getEString());

		shop = ePackage("shop");
		// Before the store, to show the root isn't just the first class.
		item = eClass(shop, "Item");
		item.setAbstract(true);
		attribute(item, "name", TYPES.getEString());
		EEnum kind = ECORE.createEEnum();
		kind.setName("Kind");
		for (String name : List.of("old", "fresh")) {
			EEnumLiteral literal = ECORE.createEEnumLiteral();
			literal.setName(name);
			literal.setValue(kind.getELiterals().size());
			kind.getELiterals().add(literal);
		}
		shop.getEClassifiers().add(kind);
		attribute(item, "kind", kind);
		attribute(item, "sold", TYPES.getEBoolean());
		attribute(item, "price", TYPES.getEBigDecimal());
		attribute(item, "added", TYPES.getEDate());
		EDataType money = ECORE.createEDataType();
		money.setName("Money");
		money.setInstanceClassName("org.example.Money");
		shop.getEClassifiers().add(money);
		attribute(item, "cost", money);
		EAttribute title = attribute(item, "title", TYPES.getEString());
		EAttribute rank = attribute(item, "rank", TYPES.getEInt());
		for (EAttribute computed : List.of(title, rank)) {
			computed.setDerived(true);
			computed.setVolatile(true);
			computed.setTransient(true);
		}
		EClass box = eClass(shop, "Box");
		box.getESuperTypes().add(item);
		reference(box, "contents", item, true, -1);
		EClass book = eClass(shop, "Book");
		book.getESuperTypes().add(item);
		store = eClass(shop, "Store");
		reference(store, "items", item, true, -1);
		reference(store, "staff", person, true, -1);
		EReference seller = reference(item, "seller", person, false, 1);
		assertFalse(seller.isRequired());
		preview = new ApplicationPreview(shop);
	}

	@AfterEach
	void dispose() {
		preview.dispose();
	}

	private static EPackage ePackage(String name) {
		EPackage ePackage = ECORE.createEPackage();
		ePackage.setName(name);
		ePackage.setNsPrefix(name);
		ePackage.setNsURI("http://example.org/" + name + "/1.0");
		return ePackage;
	}

	private static EClass eClass(EPackage ePackage, String name) {
		EClass eClass = ECORE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass eClass, String name, EDataType type) {
		EAttribute attribute = ECORE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		eClass.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass eClass, String name, EClass type, boolean containment, int upper) {
		EReference reference = ECORE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(upper);
		eClass.getEStructuralFeatures().add(reference);
		return reference;
	}

	private static VernacularModel file(EPackage ePackage, String className, String label) {
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		file.setPackageURI("http://example.org/" + ePackage.getName());
		file.setModelVersion("1.0");
		ClassLanguage language = VernacularFactory.eINSTANCE.createClassLanguage();
		language.setName(className);
		language.setLabel(label);
		file.getLanguage().add(language);
		return file;
	}

	private void showSample() {
		preview.showSample(preview.getRootClasses().get(0));
	}

	private List<EObject> all(String className) {
		// Level by level, the order they are numbered in.
		List<EObject> all = new ArrayList<>(List.of(preview.getRoot()));
		for (int i = 0; i < all.size(); i++) {
			all.addAll(all.get(i).eContents());
		}
		return all.stream().filter(each -> each.eClass().getName().equals(className)).toList();
	}

	private static Object get(EObject object, String feature) {
		return object.eGet(object.eClass().getEStructuralFeature(feature));
	}

	@Test
	void offersTheLikeliestRootFirst() {
		assertEquals(List.of("Store", "Box"), preview.getRootClasses().stream().map(EClass::getName).toList());
	}

	@Test
	void makesUpObjectsOfEveryClassWithValuesThatVary() {
		showSample();
		EObject root = preview.getRoot();
		assertEquals("Store", root.eClass().getName());
		assertNotSame(store, root.eClass(), "the preview's own copy");
		assertEquals(5, ((List<?>) get(root, "items")).size());
		assertFalse(all("Box").isEmpty());
		List<EObject> books = all("Book");
		assertEquals("Book 1", get(books.get(0), "name"));
		assertEquals("Book 2", get(books.get(1), "name"));
		for (String varied : List.of("kind", "sold", "price", "added", "cost")) {
			Set<Object> values = new HashSet<>();
			books.forEach(book -> values.add(get(book, varied)));
			assertTrue(values.size() > 1 && !values.contains(null), varied + " " + values);
		}
		Set<Object> sellers = new HashSet<>();
		books.forEach(book -> sellers.add(get(book, "seller")));
		assertTrue(sellers.contains(null) && sellers.size() > 1, "some have one");
		assertSame(preview.getCopy(people).getEClassifier("Person"), all("Person").get(0).eClass());
		assertTrue(all("Box").size() + books.size() < 200, "boxes in boxes come to an end");
	}

	@Test
	void showsPlaceholdersForWhatCodeComputes() {
		showSample();
		EObject book = all("Book").get(0);
		assertEquals("‹title›", get(book, "title"));
		assertEquals(1, get(book, "rank"));
		assertEquals(List.of("Item's title", "Item's rank"), preview.getPlaceholders());
		assertTrue(shop.getEClassifier("Item") == item && item.getEStructuralFeature("title").isChangeable(),
				"the model itself stays as it was");
	}

	@Test
	void appliesSettingsToItsOwnCopyOnly() {
		showSample();
		EObject book = all("Book").get(0);
		EObject person = all("Person").get(0);
		VernacularModel file = file(shop, "Item", "{name} for {price}");
		assertEquals(List.of(), preview.apply(Map.of(shop, file, people, file(people, "Person", "Mx {name}"))));
		assertEquals("Book 1 for 1", preview.getAdapterFactory().getText(book));
		assertEquals("Mx Person 1", preview.getAdapterFactory().getText(person));
		assertNull(FileSettings.of(shop));

		file.getLanguage().get(0).setLabel("{name}!");
		preview.apply(Map.of(shop, file));
		assertEquals("Book 1!", preview.getAdapterFactory().getText(book));
		assertNull(FileSettings.of(preview.getCopy(people)), "its file is gone");

		file.getLanguage().get(0).setLabel("{nam}");
		assertEquals(1, preview.apply(Map.of(shop, file)).size());
	}

	@Test
	void takesItsSettingsAwayWithIt() {
		VernacularModel file = file(shop, "Item", "{name}");
		var preference = VernacularFactory.eINSTANCE.createPreferenceSettings();
		preference.setName("previewOnly");
		file.getPreferences().add(preference);
		preview.apply(Map.of(shop, file));
		assertTrue(Preferences.getDefault().getPreference("previewOnly") != null);
		preview.dispose();
		assertNull(Preferences.getDefault().getPreference("previewOnly"));
	}

	@Test
	void showsADocumentReadOnly() throws Exception {
		Path document = Files.writeString(folder.resolve("corner.shop"), """
				<?xml version="1.0" encoding="UTF-8"?>
				<shop:Store xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
				    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:shop="http://example.org/shop/1.0">
				  <items xsi:type="shop:Book" name="Dune" cost="12 EUR" since="1965"/>
				</shop:Store>
				""");
		preview.showDocument(URI.createFileURI(document.toString()));
		EObject dune = all("Book").get(0);
		assertEquals("Dune", get(dune, "name"));
		assertEquals("12 EUR", get(dune, "cost"), "as stored: only the application's code can read it");
		EditingDomain domain = preview.getEditingDomain();
		assertTrue(domain.isReadOnly(dune.eResource()));

		URI missing = URI.createFileURI(folder.resolve("missing.shop").toString());
		assertThrows(IOException.class, () -> preview.showDocument(missing));
		Path other = Files.writeString(folder.resolve("other.shop"), "<other/>");
		assertThrows(IOException.class, () -> preview.showDocument(URI.createFileURI(other.toString())));
		assertSame(domain, preview.getEditingDomain(), "what was shown stays");

		showSample();
		EObject book = all("Book").get(0);
		assertFalse(preview.getEditingDomain().isReadOnly(book.eResource()));
		assertTrue(SetCommand.create(preview.getEditingDomain(), book, book.eClass().getEStructuralFeature("name"), "x")
				.canExecute());
	}

	private static void rule(EModelElement element, String... details) {
		EAnnotation annotation = ECORE.createEAnnotation();
		annotation.setSource(ModelRules.SOURCE);
		for (int i = 0; i < details.length; i += 2) {
			annotation.getDetails().put(details[i], details[i + 1]);
		}
		element.getEAnnotations().add(annotation);
	}

	@Test
	void checksTheRulesInTheModelWithoutItsCode() {
		preview.dispose();
		rule(item.getEStructuralFeature("name"), "notBlank", "true");
		rule(item.getEStructuralFeature("title"), "pattern", "never");
		rule(item, "named", "name", "named.message", "Name it.", "titled", "no title", "titled.message", "Reads a placeholder.");
		rule(item.getEStructuralFeature("sold"), "min", "1");
		EcoreUtil.setConstraints(item, List.of("fairPrice"));
		preview = new ApplicationPreview(shop);
		showSample();
		assertEquals(List.of(), preview.getValidation().getTracker().getObjectsWithProblems(),
				"made-up objects are right, and placeholders aren't checked");
		assertEquals(List.of("Item.sold: min and max apply only to numeric attributes."), preview.getRuleMistakes());
		assertEquals(List.of("Item's fairPrice"), preview.getCodeRules());

		EObject first = (EObject) ((List<?>) preview.getRoot()
				.eGet(preview.getRoot().eClass().getEStructuralFeature("items"))).get(0);
		first.eSet(first.eClass().getEStructuralFeature("name"), " ");
		assertEquals(List.of(first), preview.getValidation().getTracker().getObjectsWithProblems());
		showSample();
		assertEquals(List.of(), preview.getValidation().getTracker().getObjectsWithProblems(), "of the objects shown now");
	}

	@Test
	void offersOperationsButDoesNotRunThem() {
		preview.dispose();
		EOperation restock = ECORE.createEOperation();
		restock.setName("restock");
		item.getEOperations().add(restock);
		preview = new ApplicationPreview(shop);
		showSample();
		EObject first = (EObject) ((List<?>) preview.getRoot()
				.eGet(preview.getRoot().eClass().getEStructuralFeature("items"))).get(0);
		List<ObjectAction> actions = preview.getInteraction().getActions(List.of(first));
		assertEquals(List.of("Restock"), actions.stream().map(ObjectAction::getLabel).toList());
		assertEquals(ApplicationPreview.NOT_RUN, actions.get(0).getSubmenu());
		assertNotNull(actions.get(0).whyDisabled(List.of(first)));
	}

	@Test
	void aModelWithNothingToContainStillShows() {
		EPackage flat = ePackage("flat");
		EClassifier only = eClass(flat, "Only");
		ApplicationPreview other = new ApplicationPreview(flat);
		try {
			assertEquals(List.of(only.getName()), other.getRootClasses().stream().map(EClass::getName).toList());
			other.showSample(other.getRootClasses().get(0));
			assertEquals("Only", other.getRoot().eClass().getName());
		} finally {
			other.dispose();
		}
	}
}
