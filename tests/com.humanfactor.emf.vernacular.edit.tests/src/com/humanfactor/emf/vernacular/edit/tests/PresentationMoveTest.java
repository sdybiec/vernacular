/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.PresentationMove;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/** Moving presentation annotations into a Vernacular model file. */
class PresentationMoveTest {

	private EPackage shop;
	private EClass product;
	private EClass store;
	private EReference products;
	private EReference featured;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		shop = EcoreFactory.eINSTANCE.createEPackage();
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("http://example.org/shop/1.2.0");
		product = eClass("Product");
		attribute(product, "name");
		attribute(product, "code");
		store = eClass("Store");
		products = reference(store, "products", product, true);
		reference(store, "staff", product, true);
		featured = reference(store, "featured", product, false);

		annotate(product, Presentation.SOURCE, "label", "{name}[ ({code})]");
		annotate(product, Presentation.SOURCE, "tooltip", "<bold>{name}</bold>");
		annotate(product, Presentation.SOURCE, "wizard", "Product: name | code");
		annotate(product, Presentation.SOURCE, "form", "Product: name, code");
		annotate(product, Presentation.SOURCE, "columns", "label, code");
		annotate(store, Presentation.SOURCE, "groupReferences", "true");
		annotate(store, Presentation.SOURCE, "navigator", "Stock: products | staff");
		annotate(store, Presentation.SOURCE, "showRoot", "true");
		annotate(store, Presentation.SOURCE, "hideEmptyGroups", "true");
		annotate(store, Presentation.SOURCE, "treeColumns", "code, label");
		annotate(products, Presentation.SOURCE, "group", "Stock");
		annotate(products, Presentation.SOURCE, "partition", "size:25");
		annotate(product.getEStructuralFeature("code"), Presentation.SOURCE, "editor", "suggest");
		annotate(featured, Presentation.SOURCE, ModelAnnotations.ON_DELETE, "unset");
		annotate(product, "http://www.humanfactor.com/vernacular/validation", "notBlank", "name");
	}

	@AfterEach
	void tearDown() {
		VernacularFiles.unregister(shop);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(-1);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	private static void annotate(EModelElement element, String source, String key, String value) {
		EAnnotation annotation = element.getEAnnotation(source);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(source);
			element.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(key, value);
	}

	private String describe() {
		Presentation presentation = Presentation.fromAnnotations();
		return presentation.getLabelTemplate(product).getSource() + " "
				+ ((com.humanfactor.emf.vernacular.edit.label.LabelTemplate) presentation.getTooltip(product)).getSource() + " "
				+ presentation.isGroupingReferences(store) + presentation.isHidingEmptyGroups(store)
				+ " " + presentation.getGrouping(store, products) + " "
				+ Initialization.fromAnnotations().getPages(product) + " "
				+ Initialization.fromAnnotations().getFormPages(EcoreUtil.create(product), null);
	}

	@Test
	void movesEveryPresentationAnnotationWithTheSameResults() {
		String before = describe();
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		PresentationMove.Result result = PresentationMove.move(shop, file);

		assertEquals(List.of("Product: label", "Product: tooltip", "Product: columns", "Product: wizard", "Product: form",
				"Product.code: editor",
				"Store: groupReferences", "Store: navigator", "Store: showRoot", "Store: hideEmptyGroups", "Store: treeColumns",
				"Store.products: group",
				"Store.products: partition"), result.moved());
		assertEquals(List.of("Store.featured: onDelete"), result.domain());
		assertEquals(List.of(), result.dropped());
		assertEquals("http://example.org/shop", file.getPackageURI());
		assertEquals("1.2.0", file.getModelVersion());
		assertEquals(Boolean.TRUE, file.getNavigation().stream().filter(each -> "Store".equals(each.getName()))
				.findFirst().orElseThrow().getShowRoot());
		for (EModelElement element : List.of(product, store, products, featured, product.getEStructuralFeature("code"))) {
			assertNull(element.getEAnnotation(Presentation.SOURCE), "emptied annotations are removed");
		}
		assertEquals("unset", ModelAnnotations.get(featured, ModelAnnotations.ON_DELETE));
		assertEquals("name", product.getEAnnotation("http://www.humanfactor.com/vernacular/validation").getDetails().get("notBlank"),
				"other annotations stay");

		VernacularFiles.register(shop, file);
		assertEquals(before, describe());
		assertEquals("suggest", VernacularFiles.register(shop, file).getEditor(product.getEStructuralFeature("code")));
		assertEquals(2, VernacularFiles.register(shop, file).getTreeColumns(store).size());
	}

	@Test
	void keepsTheFilesOwnSettingsAndListsWhatItDropped() {
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		file.setPackageURI("http://example.org/shop");
		var entry = VernacularFactory.eINSTANCE.createClassLanguage();
		entry.setName("Product");
		entry.setLabel("{code}");
		file.getLanguage().add(entry);
		annotate(featured, ModelAnnotations.SOURCE, ModelAnnotations.ON_DELETE, "restrict");
		annotate(products, Presentation.SOURCE, "partition", "sometimes");

		PresentationMove.Result result = PresentationMove.move(shop, file);
		assertEquals("{code}", entry.getLabel());
		assertTrue(result.dropped().contains("Product: label removed: the file already sets it"), result.toString());
		assertTrue(result.dropped().contains("Store.featured: onDelete removed: the domain source already sets it"),
				result.toString());
		assertTrue(result.dropped().stream().anyMatch(d -> d.startsWith("Store.products: partition left in place")),
				result.toString());
		assertEquals("restrict", ModelAnnotations.get(featured, ModelAnnotations.ON_DELETE));
		assertNull(product.getEAnnotation(Presentation.SOURCE));
		assertEquals("sometimes", products.getEAnnotation(Presentation.SOURCE).getDetails().get("partition"));
	}

	@Test
	void refusesAFileForAnotherPackage() {
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		file.setPackageURI("http://example.org/library");
		assertThrows(IllegalArgumentException.class, () -> PresentationMove.move(shop, file));
		assertEquals("{name}[ ({code})]", product.getEAnnotation(Presentation.SOURCE).getDetails().get("label"),
				"nothing moved");
	}

	@Test
	void movesFilesOnDiskAndChecksTheResult() throws IOException {
		URI ecore = URI.createFileURI(folder.resolve("shop.ecore").toString());
		Resource resource = new ResourceSetImpl().createResource(ecore);
		resource.getContents().add(shop);
		resource.save(Map.of());
		URI vernacular = URI.createFileURI(folder.resolve("shop.vernacular").toString());

		PresentationMove.Checked first = PresentationMove.moveFiles(ecore, vernacular);
		assertEquals(13, first.result().moved().size());
		assertEquals(List.of(), first.problems());
		String text = Files.readString(folder.resolve("shop.vernacular"));
		assertTrue(text.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"), text);
		assertFalse(Files.readString(folder.resolve("shop.ecore")).contains(Presentation.SOURCE));

		long saved = Files.getLastModifiedTime(folder.resolve("shop.ecore")).toMillis();
		PresentationMove.Checked again = PresentationMove.moveFiles(ecore, vernacular);
		assertTrue(again.result().isEmpty(), again.toString());
		assertEquals(saved, Files.getLastModifiedTime(folder.resolve("shop.ecore")).toMillis(),
				"a model with nothing to move is not saved");
	}

	@Test
	void movesImagesAndDecoratorsKeepingImagePathsPointingAtTheSameFiles() throws IOException {
		Files.createDirectories(folder.resolve("model/icons"));
		Files.write(folder.resolve("model/icons/product.png"), new byte[] { 1 });
		Files.write(folder.resolve("model/icons/sale.png"), new byte[] { 2 });
		annotate(product, Presentation.SOURCE, Presentation.IMAGE, "icons/product.png");
		annotate(product, Presentation.SOURCE, Presentation.DECORATORS,
				"icons/sale.png when code at bottomRight priority 2");
		annotate(products, Presentation.SOURCE, Presentation.DECORATORS, "icons/sale.png when any products: code");
		URI ecore = URI.createFileURI(folder.resolve("model/shop.ecore").toString());
		Resource resource = new ResourceSetImpl().createResource(ecore);
		resource.getContents().add(shop);
		resource.save(Map.of());
		URI vernacular = URI.createFileURI(folder.resolve("presentation/shop.vernacular").toString());

		PresentationMove.Checked moved = PresentationMove.moveFiles(ecore, vernacular);
		assertTrue(moved.result().moved().containsAll(List.of("Product: image", "Product: decorators", "Store.products: decorators")),
				moved.toString());
		assertEquals(List.of(), moved.problems());
		VernacularModel file = (VernacularModel) VernacularFiles.newResourceSet().getResource(vernacular, true)
				.getContents().get(0);
		var entry = file.getIcons().stream().filter(c -> c.getName().equals("Product")).findFirst().orElseThrow();
		assertEquals("../model/icons/product.png", entry.getImage());
		assertEquals(1, entry.getDecorators().size());
		var decorator = entry.getDecorators().get(0);
		assertEquals("code", decorator.getCondition());
		assertEquals("../model/icons/sale.png", decorator.getImage());
		assertEquals(com.humanfactor.emf.vernacular.model.Corner.BOTTOM_RIGHT, decorator.getCorner());
		assertEquals(2, decorator.getPriority());
		var group = file.getIcons().stream().filter(c -> c.getName().equals("Store")).findFirst().orElseThrow()
				.getFeatures().get(0);
		assertEquals("products", group.getName());
		assertEquals("any products: code", group.getDecorators().get(0).getCondition());
		assertEquals("../model/icons/sale.png", group.getDecorators().get(0).getImage());
	}

	@Test
	void movesOrdersHiddenClassesAndFilters() {
		annotate(products, Presentation.SOURCE, Presentation.ORDER, "name descending");
		annotate(store, Presentation.SOURCE, Presentation.HIDDEN, "true");
		annotate(product, Presentation.SOURCE, Presentation.FILTERS, "Hide Unnamed when no name on; Coded when code");
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		PresentationMove.Result result = PresentationMove.move(shop, file);
		assertTrue(result.moved().containsAll(List.of("Store.products: order", "Store: hidden", "Product: filters")),
				result.toString());
		var storeEntry = file.getNavigation().stream().filter(c -> c.getName().equals("Store")).findFirst().orElseThrow();
		assertEquals(Boolean.TRUE, storeEntry.getHidden());
		assertEquals("name descending", storeEntry.getFeatures().stream().filter(f -> f.getName().equals("products"))
				.findFirst().orElseThrow().getOrder());
		var productEntry = file.getNavigation().stream().filter(c -> c.getName().equals("Product")).findFirst()
				.orElseThrow();
		assertEquals(List.of("Hide Unnamed: no name: true", "Coded: code: false"), productEntry.getFilters().stream()
				.map(f -> f.getName() + ": " + f.getCondition() + ": " + f.isOn()).toList());
		VernacularFiles.register(shop, file);
	}

	@Test
	void movesReadOnlyConditions() {
		EStructuralFeature name = product.getEStructuralFeature("name");
		annotate(name, Presentation.SOURCE, Presentation.READ_ONLY_WHEN, "code");
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		PresentationMove.Result result = PresentationMove.move(shop, file);
		assertTrue(result.moved().contains("Product.name: readOnlyWhen"), result.toString());
		var productEntry = file.getForms().stream().filter(c -> c.getName().equals("Product")).findFirst()
				.orElseThrow();
		assertEquals("code", productEntry.getFeatures().stream().filter(f -> f.getName().equals("name"))
				.findFirst().orElseThrow().getReadOnlyWhen());
		VernacularFiles.register(shop, file);
		assertEquals("code", Presentation.fromAnnotations().getReadOnlyWhen(name).getSource());
	}

	@Test
	void movesPrivateFeatures() {
		EStructuralFeature name = product.getEStructuralFeature("name");
		annotate(name, Presentation.SOURCE, Presentation.PRIVATE, "true");
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		PresentationMove.Result result = PresentationMove.move(shop, file);
		assertTrue(result.moved().contains("Product.name: private"), result.toString());
		VernacularFiles.register(shop, file);
		assertTrue(Presentation.fromAnnotations().isPrivate(name));
	}

	@Test
	void movesActions() {
		annotate(product, Presentation.SOURCE, com.humanfactor.emf.vernacular.edit.Interaction.ACTIONS,
				"Clear Code: code = null when code; Name It: name = Thing");
		VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
		PresentationMove.Result result = PresentationMove.move(shop, file);
		assertTrue(result.moved().contains("Product: actions"), result.toString());
		var productEntry = file.getActions().stream().filter(c -> c.getName().equals("Product")).findFirst()
				.orElseThrow();
		assertEquals(List.of("Clear Code: code = null: code", "Name It: name = Thing: null"), productEntry.getActions()
				.stream().map(a -> a.getLabel() + ": " + a.getValues() + ": " + a.getCondition()).toList());
		VernacularFiles.register(shop, file);
		assertEquals(List.of("clear-code", "name-it"), com.humanfactor.emf.vernacular.edit.Interaction.fromAnnotations()
				.getActions(List.of(org.eclipse.emf.ecore.util.EcoreUtil.create(product))).stream()
				.map(com.humanfactor.emf.vernacular.edit.action.ObjectAction::getId).toList());
	}
}
