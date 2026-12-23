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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.VernacularFileException;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.EnumLanguage;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.FeatureLanguage;
import com.humanfactor.emf.vernacular.model.LiteralLanguage;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;

/** Display names and descriptions: from code, files, generated strings and identifiers. */
class DisplayNamesTest {

	private static final VernacularFactory FILES = VernacularFactory.eINSTANCE;

	private EPackage shop;
	private EClass product;
	private EClass store;
	private EAttribute unitPrice;
	private EAttribute status;
	private EReference products;
	private EEnum stockStatus;
	private EEnumLiteral inStock;
	private Locale locale;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		locale = Locale.getDefault();
		shop = EcoreFactory.eINSTANCE.createEPackage();
		shop.setName("shop");
		shop.setNsURI("http://example.org/shop/1.0.0");
		stockStatus = EcoreFactory.eINSTANCE.createEEnum();
		stockStatus.setName("StockStatus");
		inStock = literal("inStock", 0);
		literal("soldOut", 1);
		shop.getEClassifiers().add(stockStatus);
		product = eClass("Product");
		unitPrice = attribute(product, "unitPrice", EcorePackage.Literals.EINT);
		status = attribute(product, "status", stockStatus);
		store = eClass("Store");
		products = EcoreFactory.eINSTANCE.createEReference();
		products.setName("stockItems");
		products.setEType(product);
		products.setContainment(true);
		products.setUpperBound(-1);
		store.getEStructuralFeatures().add(products);
	}

	@AfterEach
	void tearDown() {
		VernacularFiles.unregister(shop);
		Locale.setDefault(locale);
	}

	private EEnumLiteral literal(String name, int value) {
		EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
		literal.setName(name);
		literal.setLiteral(name.toUpperCase(Locale.ROOT));
		literal.setValue(value);
		stockStatus.getELiterals().add(literal);
		return literal;
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, org.eclipse.emf.ecore.EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static VernacularModel file() {
		VernacularModel model = FILES.createVernacularModel();
		model.setPackageURI("http://example.org/shop");
		model.setModelVersion("1.0.0");
		return model;
	}

	private static ClassLanguage language(VernacularModel model, String className) {
		return entry(model.getLanguage(), className, FILES::createClassLanguage);
	}

	private static FeatureLanguage featureLanguage(VernacularModel model, String className, String name) {
		return feature(language(model, className).getFeatures(), name, FILES::createFeatureLanguage);
	}

	/** A context's entry for a class, added if the context has none. */
	private static <E extends ClassEntry> E entry(List<E> entries, String className, Supplier<E> create) {
		return entries.stream().filter(e -> className.equals(e.getName())).findFirst().orElseGet(() -> {
			E entry = create.get();
			entry.setName(className);
			entries.add(entry);
			return entry;
		});
	}

	private static <E extends FeatureEntry> E feature(List<E> entries, String name, Supplier<E> create) {
		return entries.stream().filter(e -> name.equals(e.getName())).findFirst().orElseGet(() -> {
			E entry = create.get();
			entry.setName(name);
			entries.add(entry);
			return entry;
		});
	}

	private static LiteralLanguage literal(VernacularModel model, String enumName, String name) {
		EnumLanguage entry = model.getEnums().stream().filter(e -> enumName.equals(e.getName())).findFirst()
				.orElseGet(() -> {
					EnumLanguage created = FILES.createEnumLanguage();
					created.setName(enumName);
					model.getEnums().add(created);
					return created;
				});
		LiteralLanguage literal = FILES.createLiteralLanguage();
		literal.setName(name);
		entry.getLiterals().add(literal);
		return literal;
	}

	private URI save(VernacularModel model, String name) throws IOException {
		URI uri = URI.createFileURI(folder.resolve(name).toString());
		Resource resource = VernacularFiles.newResourceSet().createResource(uri);
		resource.getContents().add(model);
		resource.save(Map.of());
		return uri;
	}

	private void properties(String name, String text) throws IOException {
		Files.writeString(folder.resolve(name), text, StandardCharsets.UTF_8);
	}

	@Test
	void withNothingSetNamesAreHumanizedIdentifiersAndLiteralsStayAsTheyAre() {
		assertEquals("Product", DisplayNames.name(product));
		assertEquals("Product", DisplayNames.plural(product));
		assertEquals("Unit price", DisplayNames.name(unitPrice));
		assertEquals("INSTOCK", DisplayNames.name(inStock));
		assertEquals("Stock items", DisplayNames.groupLabel(products));
		assertNull(DisplayNames.description(unitPrice));
		assertNull(DisplayNames.explicitName(unitPrice));
	}

	@Test
	void aFileNamesClassesFeaturesAndEnumerationValues() throws IOException {
		VernacularModel model = file();
		language(model, "Product").setDisplayName("Article");
		language(model, "Product").setPluralName("Articles");
		language(model, "Product").setDescription("Something the shop sells.");
		featureLanguage(model, "Product", "unitPrice").setDisplayName("Price");
		featureLanguage(model, "Product", "unitPrice").setDescription("In cents.");
		LiteralLanguage inStockEntry = literal(model, "StockStatus", "inStock");
		inStockEntry.setDisplayName("In stock");
		VernacularFiles.load(shop, save(model, "shop.vernacular"));

		assertEquals("Article", DisplayNames.name(product));
		assertEquals("Articles", DisplayNames.plural(product));
		assertEquals("Something the shop sells.", DisplayNames.description(product));
		assertEquals("Price", DisplayNames.name(unitPrice));
		assertEquals("In cents.", DisplayNames.description(unitPrice));
		assertEquals("In stock", DisplayNames.name(inStock));
		assertEquals("In stock", DisplayNames.enumerator(stockStatus, inStock));
		assertEquals("SOLDOUT", DisplayNames.enumerator(stockStatus, stockStatus.getEEnumLiteral("soldOut")));
		assertNull(DisplayNames.explicitEnumerator(stockStatus, stockStatus.getEEnumLiteral("soldOut")));
		// A group node shows the reference's own name, else its type's plural.
		assertEquals("Articles", DisplayNames.groupLabel(products));
	}

	@Test
	void codeWinsOverFiles() throws IOException {
		VernacularModel model = file();
		language(model, "Product").setDisplayName("Article");
		VernacularFiles.load(shop, save(model, "shop.vernacular"));
		Presentation.empty().name(product, "Item").plural(product, "Items").description(unitPrice, "Per unit.");

		assertEquals("Item", DisplayNames.name(product));
		assertEquals("Items", DisplayNames.plural(product));
		assertEquals("Per unit.", DisplayNames.description(unitPrice));
		DisplayNames.setName(product, null);
		assertEquals("Article", DisplayNames.name(product));
		DisplayNames.setName(products, "Stock");
		assertEquals("Stock", DisplayNames.groupLabel(products));
	}

	@Test
	void groupNodesUseDisplayNames() throws IOException {
		VernacularModel model = file();
		language(model, "Product").setPluralName("Articles");
		VernacularFiles.load(shop, save(model, "shop.vernacular"));
		Presentation presentation = Presentation.empty().group(products, null);

		assertEquals("Articles", presentation.getGrouping(store, products).groupLabel());
	}

	@Test
	void percentKeysAreTranslatedFromPropertiesBesideTheFileByLocale() throws IOException {
		VernacularModel model = file();
		language(model, "Product").setDisplayName("%product");
		language(model, "Product").setPluralName("%products");
		featureLanguage(model, "Product", "unitPrice").setDisplayName("%price");
		literal(model, "StockStatus", "inStock").setDisplayName("%inStock");
		URI uri = save(model, "shop.vernacular");
		properties("shop.properties", "product = Product\nproducts = Products\nprice = Price\ninStock = In stock\n");
		properties("shop_de.properties", "product = Artikel\nproducts = Artikel\ninStock = Auf Lager\n");

		Locale.setDefault(Locale.GERMANY);
		VernacularFiles.load(shop, uri);
		assertEquals("Artikel", DisplayNames.name(product));
		assertEquals("Auf Lager", DisplayNames.name(inStock));
		// A key the German file lacks comes from the default file.
		assertEquals("Price", DisplayNames.name(unitPrice));

		Locale.setDefault(Locale.FRANCE);
		VernacularFiles.load(shop, uri);
		assertEquals("Product", DisplayNames.name(product));
		assertEquals("Products", DisplayNames.plural(product));
	}

	@Test
	void missingTranslationsAndUnknownEnumerationsAreReported() throws IOException {
		VernacularModel model = file();
		language(model, "Product").setDisplayName("%product");
		literal(model, "StockStatus", "inStok");
		literal(model, "StockState", "inStock");
		URI withoutProperties = save(model, "shop.vernacular");

		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, withoutProperties));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(3, messages.size(), String.join("\n", messages));
		assertTrue(messages.contains(
				"Product's name uses %product, but there is no shop.properties beside the file"), e.getMessage());
		assertTrue(messages.contains("StockStatus has no value 'inStok'; did you mean 'inStock'?"), e.getMessage());
		assertTrue(messages.contains("there is no enumeration 'StockState' in shop; did you mean 'StockStatus'?"),
				e.getMessage());

		properties("shop.properties", "other = Other\n");
		e = assertThrows(VernacularFileException.class, () -> VernacularFiles.load(shop, withoutProperties));
		assertTrue(e.getProblems().stream().map(FileProblem::message)
				.anyMatch("Product's name: shop.properties has no key 'product'"::equals), e.getMessage());
	}

	@Test
	void aGeneratedModelsNamesComeFromItsItemProviders() {
		// The file model itself is generated: its plugin.properties says "Plural Name".
		assertEquals("Class Language", DisplayNames.name(VernacularPackage.Literals.CLASS_LANGUAGE));
		assertEquals("Plural Name", DisplayNames.name(VernacularPackage.Literals.CLASS_LANGUAGE__PLURAL_NAME));
		assertEquals("Plural name", Presentation.humanize("pluralName"));
	}

	@Test
	void codeNamesAnOperationAndTheActionThatRunsIt() {
		EOperation checkOut = EcoreFactory.eINSTANCE.createEOperation();
		checkOut.setName("checkOutToMember");
		product.getEOperations().add(checkOut);
		assertEquals("Check out to member", ObjectAction.forOperation(checkOut).getLabel());
		DisplayNames.setName(checkOut, "Check Out to Member");
		assertEquals("Check Out to Member", ObjectAction.forOperation(checkOut).getLabel());
	}
}
