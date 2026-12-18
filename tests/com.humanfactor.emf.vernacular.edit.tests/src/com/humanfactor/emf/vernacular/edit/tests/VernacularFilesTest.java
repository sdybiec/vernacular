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
import static org.junit.jupiter.api.Assertions.assertSame;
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
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.Presentation.Classified;
import com.humanfactor.emf.vernacular.edit.Presentation.FixedSize;
import com.humanfactor.emf.vernacular.edit.Presentation.Grouping;
import com.humanfactor.emf.vernacular.edit.decorate.Condition;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.Decoration;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.edit.file.FileProblem;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.edit.file.VernacularFileException;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.model.ClassSettings;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.FeatureSettings;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.PreferenceKind;
import com.humanfactor.emf.vernacular.model.PreferenceSettings;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.WizardPage;

/** Vernacular model files: loading, checking, combining, and the readers that use them. */
class VernacularFilesTest {

	private static final VernacularFactory FILES = VernacularFactory.eINSTANCE;

	private EPackage shop;
	private EClass item;
	private EClass product;
	private EClass store;
	private EAttribute itemName;
	private EAttribute price;
	private EReference products;
	private EReference suppliers;
	private EReference featured;

	@TempDir
	Path folder;

	@BeforeEach
	void setUp() {
		shop = EcoreFactory.eINSTANCE.createEPackage();
		shop.setName("shop");
		shop.setNsURI("http://example.org/shop/1.2.0");
		item = eClass("Item");
		item.setAbstract(true);
		itemName = attribute(item, "name");
		product = eClass("Product");
		product.getESuperTypes().add(item);
		price = attribute(product, "price");
		price.setEType(EcorePackage.Literals.EINT);
		EClass supplier = eClass("Supplier");
		supplier.getESuperTypes().add(item);
		store = eClass("Store");
		products = reference(store, "products", product, true);
		suppliers = reference(store, "suppliers", supplier, true);
		featured = reference(store, "featured", product, false);
		featured.setUpperBound(-1);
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

	private static void annotate(EModelElement element, String key, String value) {
		EAnnotation annotation = element.getEAnnotation(Presentation.SOURCE);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(Presentation.SOURCE);
			element.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(key, value);
	}

	private static VernacularModel file(String version) {
		VernacularModel model = FILES.createVernacularModel();
		model.setPackageURI("http://example.org/shop");
		model.setModelVersion(version);
		return model;
	}

	private static ClassSettings entry(VernacularModel model, String className) {
		ClassSettings entry = FILES.createClassSettings();
		entry.setName(className);
		model.getClasses().add(entry);
		return entry;
	}

	private static FeatureSettings feature(ClassSettings entry, String name) {
		FeatureSettings feature = FILES.createFeatureSettings();
		feature.setName(name);
		entry.getFeatures().add(feature);
		return feature;
	}

	private static WizardPage page(String title, String... features) {
		WizardPage page = FILES.createWizardPage();
		page.setTitle(title);
		page.getFeatures().addAll(List.of(features));
		return page;
	}

	private URI save(VernacularModel model, String name) throws IOException {
		URI uri = URI.createFileURI(folder.resolve(name).toString());
		Resource resource = VernacularFiles.newResourceSet().createResource(uri);
		resource.getContents().add(model);
		resource.save(Map.of());
		return uri;
	}

	/** A file setting everything Presentation and Initialization read, and the same as annotations. */
	private VernacularModel everything() {
		VernacularModel model = file("1.2.0");
		ClassSettings itemEntry = entry(model, "Item");
		itemEntry.setLabel("{name}");
		itemEntry.getWizard().add(page("About", "name"));
		ClassSettings storeEntry = entry(model, "Store");
		storeEntry.setGroupReferences(false);
		FeatureSettings productsEntry = feature(storeEntry, "products");
		productsEntry.setGrouping(FILES.createGrouping());
		productsEntry.getGrouping().setLabel("Stock");
		productsEntry.setPartitioning(FILES.createFixedSizePartitions());
		((com.humanfactor.emf.vernacular.model.FixedSizePartitions) productsEntry.getPartitioning()).setSize(20);
		FeatureSettings suppliersEntry = feature(storeEntry, "suppliers");
		suppliersEntry.setPartitioning(FILES.createClassifiedPartitions());
		((com.humanfactor.emf.vernacular.model.ClassifiedPartitions) suppliersEntry.getPartitioning())
				.setClassifier(Presentation.FIRST_LETTER);
		ClassSettings productEntry = entry(model, "Product");
		productEntry.getWizard().add(page(null, "name"));
		productEntry.getWizard().add(page("Price", "price"));
		return model;
	}

	private void annotateEverything() {
		annotate(item, Presentation.LABEL, "{name}");
		annotate(item, Initialization.WIZARD, "About: name");
		annotate(store, Presentation.GROUP_REFERENCES, "false");
		annotate(products, Presentation.GROUP, "Stock");
		annotate(products, Presentation.PARTITION, "size:20");
		annotate(suppliers, Presentation.PARTITION, "classifier:" + Presentation.FIRST_LETTER);
		annotate(product, Initialization.WIZARD, "name | Price: price");
	}

	private static String describe(Presentation presentation, Initialization initialization, EClass... classes) {
		StringBuilder text = new StringBuilder();
		for (EClass eClass : classes) {
			text.append(eClass.getName()).append(": label=")
					.append(presentation.getLabelTemplate(eClass) == null ? null : presentation.getLabelTemplate(eClass).getSource())
					.append(" grouping=").append(presentation.isGroupingReferences(eClass));
			for (EReference reference : presentation.getGroupedReferences(eClass)) {
				Grouping grouping = presentation.getGrouping(eClass, reference);
				text.append(' ').append(reference.getName()).append('=').append(grouping.groupLabel()).append('/')
						.append(grouping.partitioning() instanceof FixedSize fixed ? "size " + fixed.size()
								: grouping.partitioning() instanceof Classified ? "classified" : "none");
			}
			text.append(" pages=").append(initialization.getPages(eClass)).append('\n');
		}
		return text.toString();
	}

	@Test
	void aFileGivesTheSameResultsAsTheEquivalentAnnotations() throws IOException {
		VernacularFiles.load(shop, save(everything(), "shop.vernacular"));
		String fromFile = describe(Presentation.fromAnnotations(), Initialization.fromAnnotations(), product, store);
		VernacularFiles.unregister(shop);
		annotateEverything();
		String fromAnnotations = describe(Presentation.fromAnnotations(), Initialization.fromAnnotations(), product,
				store);
		assertEquals(fromAnnotations, fromFile);
		assertTrue(fromFile.contains("products=Stock/size 20"), fromFile);
		assertTrue(fromFile.contains("Product (1 of 2)"), fromFile);
	}

	@Test
	void codeWinsOverFilesAndFilesWinOverAnnotations() {
		annotate(item, Presentation.LABEL, "annotated {name}");
		annotate(products, Presentation.GROUP, "false");
		VernacularModel model = file("1.2.0");
		entry(model, "Item").setLabel("filed {name}");
		feature(entry(model, "Store"), "products").setGrouping(FILES.createGrouping());
		VernacularFiles.register(shop, model);

		assertEquals("filed {name}", Presentation.fromAnnotations().getLabelTemplate(product).getSource());
		assertEquals("Products", Presentation.fromAnnotations().getGrouping(store, products).groupLabel());
		assertEquals("coded {name}", Presentation.fromAnnotations().label(item, "coded {name}")
				.getLabelTemplate(product).getSource());
		assertNull(Presentation.empty().getLabelTemplate(product), "empty() reads no files");
	}

	@Test
	void tooltipsComeFromFilesAndAnnotations() {
		annotate(item, Presentation.TOOLTIP, "annotated {name}");
		assertEquals("annotated {name}", tooltipOf(Presentation.fromAnnotations()));

		VernacularModel wrong = file("1.2.0");
		entry(wrong, "Item").setTooltip("{nmae}");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, wrong));
		assertTrue(e.getProblems().get(0).message().startsWith("Item's tooltip"), e.getMessage());

		VernacularModel model = file("1.2.0");
		entry(model, "Item").setTooltip("filed {name}");
		VernacularFiles.register(shop, model);
		assertEquals("filed {name}", tooltipOf(Presentation.fromAnnotations()), "files win over annotations");
		assertEquals("coded {name}", tooltipOf(Presentation.fromAnnotations().tooltip(item, "coded {name}")));
	}

	@Test
	void imagesAndDecoratorsComeFromFilesRelativeToTheFile() throws IOException {
		Files.createDirectories(folder.resolve("icons"));
		Files.write(folder.resolve("icons/item.png"), new byte[] { 1 });
		Files.write(folder.resolve("icons/sale.png"), new byte[] { 2 });
		VernacularModel model = file("1.2.0");
		ClassSettings itemEntry = entry(model, "Item");
		itemEntry.setImage("icons/item.png");
		DecoratorSettings sale = FILES.createDecoratorSettings();
		sale.setCondition("price");
		sale.setImage("icons/sale.png");
		sale.setCorner(com.humanfactor.emf.vernacular.model.Corner.BOTTOM_RIGHT);
		sale.setPriority(3);
		entry(model, "Product").getDecorators().add(sale);
		URI saved = save(model, "shop.vernacular");
		VernacularFiles.load(shop, saved);

		Presentation presentation = Presentation.fromAnnotations();
		URI itemIcon = URI.createURI("icons/item.png").resolve(saved);
		assertEquals(itemIcon, presentation.getImage(product).imageOf(EcoreUtil.create(product)), "inherited");
		List<Decorator> decorators = presentation.getDecorators(product);
		assertEquals(1, decorators.size());
		assertEquals(new Decoration(URI.createURI("icons/sale.png").resolve(saved), Corner.BOTTOM_RIGHT, 3),
				decorators.get(0).decoration());
		EObject priced = EcoreUtil.create(product);
		assertEquals(null, decorators.get(0).apply(priced));
		priced.eSet(price, 12);
		assertEquals(decorators.get(0).decoration(), decorators.get(0).apply(priced));
		assertEquals("coded.png", Presentation.fromAnnotations().image(item, "coded.png").getImage(product)
				.imageOf(priced), "code wins over files");
	}

	@Test
	void missingImagesAndBadDecoratorsAreReported() throws IOException {
		VernacularModel model = file("1.2.0");
		entry(model, "Item").setImage("icons/missing.png");
		DecoratorSettings bad = FILES.createDecoratorSettings();
		bad.setCondition("prise");
		bad.setImage("icons/sale.png");
		entry(model, "Product").getDecorators().add(bad);
		URI saved = save(model, "shop.vernacular");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, saved));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Item's image: there is no image at ")), messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's decorator 'prise': ")), messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's decorator 'prise''s image: there is no image")),
				messages.toString());
	}

	@Test
	void navigatorOrdersHiddenClassesAndFiltersComeFromFiles() {
		VernacularModel model = file("1.2.0");
		feature(entry(model, "Store"), "products").setOrder("name descending");
		entry(model, "Supplier").setHidden(true);
		FilterSettings unnamed = FILES.createFilterSettings();
		unnamed.setName("Hide Unnamed");
		unnamed.setCondition("no name");
		unnamed.setOn(true);
		entry(model, "Item").getFilters().add(unnamed);
		VernacularFiles.register(shop, model);

		Presentation presentation = Presentation.fromAnnotations();
		assertEquals("name descending", presentation.getOrder(products).getSource());
		assertTrue(presentation.isHidden((EClass) shop.getEClassifier("Supplier")));
		assertFalse(presentation.isHidden(product));
		List<com.humanfactor.emf.vernacular.edit.tree.TreeFilter> filters = presentation.getFilters(product);
		assertEquals(1, filters.size(), "inherited from Item");
		assertTrue(filters.get(0).on());
		assertEquals(List.of("Hide Unnamed"),
				presentation.getFilters(shop).stream().map(com.humanfactor.emf.vernacular.edit.tree.TreeFilter::name).toList());
		assertFalse(Presentation.fromAnnotations().hide((EClass) shop.getEClassifier("Supplier"), false)
				.isHidden((EClass) shop.getEClassifier("Supplier")), "code wins over files");
	}

	@Test
	void actionsComeFromFilesAndBadOnesAreReported() {
		VernacularModel model = file("1.2.0");
		com.humanfactor.emf.vernacular.model.ActionSettings free = FILES.createActionSettings();
		free.setLabel("Make Free");
		free.setValues("price = 0");
		free.setCondition("price");
		entry(model, "Product").getActions().add(free);
		com.humanfactor.emf.vernacular.model.ActionSettings rename = FILES.createActionSettings();
		rename.setId("clear-name");
		rename.setLabel("Clear Name");
		rename.setValues("name = null");
		entry(model, "Item").getActions().add(rename);
		VernacularFiles.register(shop, model);
		org.eclipse.emf.ecore.EObject boat = org.eclipse.emf.ecore.util.EcoreUtil.create(product);
		boat.eSet(price, 5);
		List<com.humanfactor.emf.vernacular.edit.action.ObjectAction> actions = com.humanfactor.emf.vernacular.edit.Interaction.fromAnnotations()
				.getActions(List.of(boat));
		assertEquals(List.of("clear-name", "make-free"),
				actions.stream().map(com.humanfactor.emf.vernacular.edit.action.ObjectAction::getId).toList(), "inherited from Item");
		assertEquals(null, actions.get(1).whyDisabled(List.of(boat)));
		VernacularFiles.unregister(shop);

		VernacularModel bad = file("1.2.0");
		com.humanfactor.emf.vernacular.model.ActionSettings wrong = FILES.createActionSettings();
		wrong.setLabel("Odd");
		wrong.setValues("prise = 1");
		ClassSettings badProduct = entry(bad, "Product");
		badProduct.getActions().add(wrong);
		com.humanfactor.emf.vernacular.model.ActionSettings unlabeled = FILES.createActionSettings();
		unlabeled.setValues("price = 1");
		badProduct.getActions().add(unlabeled);
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, bad));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's action 'Odd': Product has no single")),
				messages.toString());
		assertTrue(messages.contains("Product's action has no label"), messages.toString());
	}

	@Test
	void badOrdersAndFiltersAreReported() {
		VernacularModel model = file("1.2.0");
		ClassSettings productEntry = entry(model, "Product");
		feature(productEntry, "price").setOrder("label");
		feature(entry(model, "Store"), "products").setOrder("nmae");
		FilterSettings bad = FILES.createFilterSettings();
		bad.setName("Odd");
		bad.setCondition("prise");
		productEntry.getFilters().add(bad);
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, model));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.contains("Product.price's order: only a many-valued reference's values can be ordered"),
				messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Store.products's order: Order for Product: ")),
				messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's filter 'Odd': ")), messages.toString());
	}

	@Test
	void fileEditorsNamePatternsAndAreChecked() {
		VernacularModel model = file("1.2.0");
		feature(entry(model, "Item"), "name").setEditor("file:*.csv; *.txt");
		VernacularFiles.register(shop, model);
		assertEquals(List.of("*.csv", "*.txt"), com.humanfactor.emf.vernacular.edit.value.ValueEditors.fromAnnotations()
				.edit(EcoreUtil.create(product), itemName).getEditor().getPatterns());
		VernacularFiles.unregister(shop);

		VernacularModel bad = file("1.2.0");
		feature(entry(bad, "Item"), "name").setEditor("file: ;");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, bad));
		assertEquals(List.of("Item.name's editor: 'file: ;' lists no file name patterns, as in file:*.csv;*.txt"),
				e.getProblems().stream().map(FileProblem::message).toList());
	}

	@Test
	void readOnlyConditionsComeFromFilesAndAreChecked() {
		VernacularModel model = file("1.2.0");
		ClassSettings productEntry = entry(model, "Product");
		feature(productEntry, "price").setReadOnlyWhen("price");
		VernacularFiles.register(shop, model);

		assertEquals("price", Presentation.fromAnnotations().getReadOnlyWhen(price).getSource());

		VernacularModel bad = file("1.2.0");
		feature(entry(bad, "Product"), "price").setReadOnlyWhen("prise");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, bad));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product.price's readOnlyWhen: ")),
				messages.toString());
	}

	@Test
	void columnPathsAreChecked() {
		VernacularModel model = file("1.2.0");
		ClassSettings storeEntry = entry(model, "Store");
		for (String path : List.of("products.name", "products.nmae", "^")) {
			com.humanfactor.emf.vernacular.model.FeatureColumn column = FILES.createFeatureColumn();
			column.setFeature(path);
			storeEntry.getColumns().add(column);
		}
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, model));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(2, messages.size(), messages.toString());
		assertTrue(messages.get(0).startsWith("Store's columns: in 'products.nmae', "), messages.toString());
		assertTrue(messages.get(1).startsWith("Store's columns: in '^', "), messages.toString());
	}

	private String tooltipOf(Presentation presentation) {
		return ((com.humanfactor.emf.vernacular.edit.label.LabelTemplate) presentation.getTooltip(product)).getSource();
	}

	@Test
	void laterFilesWinSettingBySetting() {
		VernacularModel base = file("1.2.0");
		ClassSettings baseItem = entry(base, "Item");
		baseItem.setLabel("base {name}");
		baseItem.getWizard().add(page("Base", "name"));
		VernacularModel own = file("1.2.0");
		entry(own, "Item").setLabel("own {name}");

		FileSettings settings = VernacularFiles.register(shop, base, own);
		assertSame(settings, FileSettings.of(product.getEStructuralFeature("price")));
		assertEquals("own {name}", settings.getLabel(item));
		assertEquals("Base", settings.getWizard(item).get(0).getTitle(), "an earlier file's other settings stay");
	}

	@Test
	void everyMistakeIsListedAtOnceAndNothingIsRegistered() {
		VernacularModel model = file("1.2.0");
		entry(model, "Prodcut").setLabel("{name}");
		ClassSettings productEntry = entry(model, "Product");
		productEntry.setLabel("{nmae}");
		feature(productEntry, "name").setEditor("suggest");
		ClassSettings storeEntry = entry(model, "Store");
		storeEntry.getWizard().add(page(null, "featured"));
		storeEntry.getNavigator().add(FILES.createNavigatorTab());
		storeEntry.getNavigator().get(0).getReferences().add("featured");
		feature(storeEntry, "featured").setPartitioning(FILES.createNoPartitions());
		com.humanfactor.emf.vernacular.model.FeatureColumn column = FILES.createFeatureColumn();
		column.setFeature("prise");
		storeEntry.getTreeColumns().add(column);
		entry(model, "Store");

		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, model));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(8, messages.size(), String.join("\n", messages));
		assertTrue(messages.get(0).contains("'Prodcut'") && messages.get(0).endsWith("did you mean 'Product'?"),
				messages.get(0));
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's label")), e.getMessage());
		assertTrue(messages.contains("Product.name is declared by Item: set it in Item's entry"), e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.contains("'featured' cannot be filled in")), e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.contains("'featured' is not a containment reference")),
				e.getMessage());
		assertTrue(messages.contains(
				"Store.featured: only many-valued containment references can be grouped or partitioned"),
				e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.contains("'prise'") && m.endsWith("did you mean 'price'?")),
				e.getMessage());
		assertTrue(messages.contains("class Store has two entries"), e.getMessage());
		assertNull(FileSettings.of(shop));
	}

	@Test
	void theFileMustDescribeThePackageAndItsVersion() throws IOException {
		VernacularModel other = file("1.2.0");
		other.setPackageURI("http://example.org/library");
		assertThrows(VernacularFileException.class, () -> VernacularFiles.register(shop, other));

		VernacularFileException newer = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, file("1.10.0")));
		assertTrue(newer.getMessage().contains("newer than the model's 1.2.0"), newer.getMessage());

		FileSettings older = VernacularFiles.load(shop, save(file("1.1.9"), "old.vernacular"));
		assertEquals(1, older.getWarnings().size());
		assertFalse(older.getWarnings().get(0).isError());
		assertTrue(older.getWarnings().get(0).toString().startsWith("old.vernacular: warning: was checked against"),
				older.getWarnings().get(0).toString());
	}

	@Test
	void filesThatCannotBeReadAreReported() throws IOException {
		Path notAFile = folder.resolve("shop.vernacular");
		Files.writeString(notAFile, "not XML");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, URI.createFileURI(notAFile.toString()),
						URI.createFileURI(folder.resolve("missing.vernacular").toString())));
		assertEquals(2, e.getProblems().size(), e.getMessage());
		assertTrue(e.getProblems().get(0).message().startsWith("cannot be read"), e.getMessage());
	}

	@Test
	void unregisteringGoesBackToAnnotations() {
		annotate(item, Presentation.LABEL, "annotated {name}");
		VernacularModel model = file(null);
		entry(model, "Item").setLabel("filed {name}");
		VernacularFiles.register(shop, model);
		VernacularFiles.unregister(shop);
		assertNull(FileSettings.of(item));
		assertEquals("annotated {name}", Presentation.fromAnnotations().getLabelTemplate(product).getSource());
	}

	private static com.humanfactor.emf.vernacular.model.Field field(com.humanfactor.emf.vernacular.model.Section section, String feature) {
		com.humanfactor.emf.vernacular.model.Field field = FILES.createField();
		field.setFeature(feature);
		section.getFields().add(field);
		return field;
	}

	@Test
	void aLayoutGivesPagesSectionsAndFields() throws IOException {
		VernacularModel model = file("1.2.0");
		WizardPage page = FILES.createWizardPage();
		page.setTitle("Product");
		page.getFeatures().add("name");
		com.humanfactor.emf.vernacular.model.Section section = FILES.createSection();
		section.setTitle("Pricing");
		section.setColumns(2);
		section.setCondition("name");
		com.humanfactor.emf.vernacular.model.Field priceField = field(section, "price");
		priceField.setWidget("suggest");
		priceField.setLabel("Cost");
		priceField.setHelp("What it costs");
		priceField.setEnabledWhen("name");
		page.getSections().add(section);
		entry(model, "Product").getWizard().add(page);
		VernacularFiles.load(shop, save(model, "shop.vernacular"));

		Initialization.Page loaded = Initialization.fromAnnotations().getPages(product).get(0);
		assertEquals(List.of(itemName, price), loaded.features());
		assertEquals(2, loaded.sections().size());
		Initialization.Section pricing = loaded.sections().get(1);
		assertEquals("Pricing", pricing.title());
		assertEquals(2, pricing.columns());
		assertEquals("name", ((Condition) pricing.condition()).getSource());
		Initialization.FieldLayout cost = pricing.fields().get(0);
		assertEquals("suggest", cost.widget());
		assertEquals("Cost", cost.label());
		assertEquals("What it costs", cost.help());
		assertEquals("name", ((Condition) cost.enabledWhen()).getSource());
	}

	@Test
	void layoutProblemsAreReported() throws IOException {
		VernacularModel model = file("1.2.0");
		WizardPage empty = FILES.createWizardPage();
		empty.setCondition("no such");
		WizardPage page = FILES.createWizardPage();
		com.humanfactor.emf.vernacular.model.Section section = FILES.createSection();
		section.setColumns(0);
		field(section, "prise");
		field(section, "name").setLabel("%missing");
		field(section, "price").setCondition("price = ");
		page.getSections().add(section);
		page.getSections().add(FILES.createSection());
		ClassSettings entry = entry(model, "Product");
		entry.getWizard().add(empty);
		entry.getWizard().add(page);
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, save(model, "shop.vernacular")));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.contains("Product's wizard page 1 has no features or sections"), e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's wizard page 1's condition 'no such'")),
				e.getMessage());
		assertTrue(messages.contains("Product's wizard page 2's section 1 needs at least one column"),
				e.getMessage());
		assertTrue(messages.contains("Product's wizard page 2's section 2 has no fields"), e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.contains("'prise'") && m.endsWith("did you mean 'price'?")),
				e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product's wizard page 2's section 1's field 'price'")),
				e.getMessage());
		assertTrue(messages.stream().anyMatch(m -> m.contains("%missing")), e.getMessage());
	}

	@Test
	void formPagesComeFromFilesAndAnnotations() throws IOException {
		VernacularModel model = file("1.2.0");
		ClassSettings entry = entry(model, "Product");
		entry.getWizard().add(page("New product", "name"));
		entry.getForm().add(page("Product", "name", "price"));
		VernacularFiles.load(shop, save(model, "shop.vernacular"));
		EObject sample = EcoreUtil.create(product);
		try {
			Initialization initialization = Initialization.fromAnnotations();
			assertEquals(List.of("Product"), titles(initialization.getFormPages(sample, null)), "the form's own");
			assertEquals(List.of("New product"), titles(initialization.getPages(product)), "the wizard's stays");
		} finally {
			VernacularFiles.unregister(shop);
		}
		annotate(product, Initialization.WIZARD, "New: name");
		annotate(product, Initialization.FORM, "Sale: price");
		assertEquals(List.of("Sale"), titles(Initialization.fromAnnotations().getFormPages(sample, null)));
		annotate(product, Initialization.FORM, "Sale: prise");
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> Initialization.fromAnnotations().getFormPages(sample, null));
		assertTrue(e.getMessage().startsWith("Form \"Sale: prise\" for Product"), e.getMessage());
	}

	@Test
	void formProblemsAreReported() throws IOException {
		VernacularModel model = file("1.2.0");
		entry(model, "Product").getForm().add(page("Sale", "prise"));
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, save(model, "shop.vernacular")));
		assertTrue(e.getProblems().stream().map(FileProblem::message)
				.anyMatch(m -> m.startsWith("Product's form: no feature named 'prise'")), e.getMessage());
	}

	private static List<String> titles(List<Initialization.Page> pages) {
		return pages.stream().map(Initialization.Page::title).toList();
	}

	@Test
	void preferencesComeFromFilesAndGoWhenTheyAreUnloaded() throws IOException {
		VernacularModel model = file("1.2.0");
		PreferenceSettings currency = FILES.createPreferenceSettings();
		currency.setName("currency");
		currency.setType(PreferenceKind.CHOICE);
		currency.getChoices().addAll(List.of("EUR", "USD"));
		currency.setCategory("Money");
		model.getPreferences().add(currency);
		entry(model, "Product").setLabel("{name} ({$currency})");
		VernacularFiles.load(shop, save(model, "shop.vernacular"));
		try {
			Preference loaded = Preferences.getDefault().getPreference("currency");
			assertEquals(List.of("EUR", "USD"), loaded.choices());
			assertEquals("Money", loaded.category());
			assertEquals("EUR", Preferences.getDefault().getString("currency"));
		} finally {
			VernacularFiles.unregister(shop);
		}
		assertEquals(null, Preferences.getDefault().getPreference("currency"), "unloading undeclares it");
	}

	@Test
	void badPreferencesAreReported() throws IOException {
		VernacularModel model = file("1.2.0");
		PreferenceSettings limit = FILES.createPreferenceSettings();
		limit.setName("limit");
		limit.setType(PreferenceKind.INTEGER);
		limit.setDefaultValue("many");
		model.getPreferences().add(limit);
		PreferenceSettings spaced = FILES.createPreferenceSettings();
		spaced.setName("two words");
		model.getPreferences().add(spaced);
		URI saved = save(model, "shop.vernacular");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, saved));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.stream().anyMatch(m -> m.contains("'limit'") && m.contains("whole number")),
				messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("preference 'two words': ")), messages.toString());
		assertEquals(null, Preferences.getDefault().getPreference("limit"));
	}
}
