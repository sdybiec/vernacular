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
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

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
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.model.ActionSettings;
import com.humanfactor.emf.vernacular.model.ClassActions;
import com.humanfactor.emf.vernacular.model.ClassEntry;
import com.humanfactor.emf.vernacular.model.ClassForms;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.ClassNavigation;
import com.humanfactor.emf.vernacular.model.ClassTables;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.DiagramSettings;
import com.humanfactor.emf.vernacular.model.EdgeSettings;
import com.humanfactor.emf.vernacular.model.FeatureEntry;
import com.humanfactor.emf.vernacular.model.FeatureForms;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.FeatureNavigation;
import com.humanfactor.emf.vernacular.model.FilterSettings;
import com.humanfactor.emf.vernacular.model.NodeSettings;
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

	private static ClassLanguage language(VernacularModel model, String className) {
		return entry(model.getLanguage(), className, FILES::createClassLanguage);
	}

	private static ClassIcons icons(VernacularModel model, String className) {
		return entry(model.getIcons(), className, FILES::createClassIcons);
	}

	private static ClassNavigation navigation(VernacularModel model, String className) {
		return entry(model.getNavigation(), className, FILES::createClassNavigation);
	}

	private static ClassForms forms(VernacularModel model, String className) {
		return entry(model.getForms(), className, FILES::createClassForms);
	}

	private static ClassTables tables(VernacularModel model, String className) {
		return entry(model.getTables(), className, FILES::createClassTables);
	}

	private static ClassActions actions(VernacularModel model, String className) {
		return entry(model.getActions(), className, FILES::createClassActions);
	}

	private static FeatureNavigation featureNavigation(VernacularModel model, String className, String name) {
		return feature(navigation(model, className).getFeatures(), name, FILES::createFeatureNavigation);
	}

	private static FeatureForms featureForms(VernacularModel model, String className, String name) {
		return feature(forms(model, className).getFeatures(), name, FILES::createFeatureForms);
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
		language(model, "Item").setLabel("{name}");
		forms(model, "Item").getWizard().add(page("About", "name"));
		navigation(model, "Store").setGroupReferences(false);
		featureNavigation(model, "Store", "products").setGrouping(FILES.createGrouping());
		featureNavigation(model, "Store", "products").getGrouping().setLabel("Stock");
		featureNavigation(model, "Store", "products").setPartitioning(FILES.createFixedSizePartitions());
		((com.humanfactor.emf.vernacular.model.FixedSizePartitions) featureNavigation(model, "Store", "products").getPartitioning()).setSize(20);
		featureNavigation(model, "Store", "suppliers").setPartitioning(FILES.createClassifiedPartitions());
		((com.humanfactor.emf.vernacular.model.ClassifiedPartitions) featureNavigation(model, "Store", "suppliers").getPartitioning())
				.setClassifier(Presentation.FIRST_LETTER);
		forms(model, "Product").getWizard().add(page(null, "name"));
		forms(model, "Product").getWizard().add(page("Price", "price"));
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
	void aPresentationFollowsFilesLoadedAgain() {
		VernacularModel model = file("1.2.0");
		language(model, "Item").setLabel("{name}");
		VernacularFiles.register(shop, model);
		Presentation presentation = Presentation.fromAnnotations();
		assertEquals("{name}", presentation.getLabelTemplate(product).toString());
		assertTrue(presentation.getOrder(products) == null);

		List<EPackage> heard = new java.util.ArrayList<>();
		java.util.function.Consumer<EPackage> listener = heard::add;
		VernacularFiles.addListener(listener);
		try {
			language(model, "Product").setLabel("{name}: {price}");
			featureNavigation(model, "Store", "products").setOrder("price");
			VernacularFiles.register(shop, model);
			assertEquals("{name}: {price}", presentation.getLabelTemplate(product).toString());
			assertTrue(presentation.getOrder(products) != null);
			VernacularFiles.unregister(shop);
			VernacularFiles.unregister(shop);
			assertTrue(presentation.getLabel(product) == null);
			assertEquals(List.of(shop, shop), heard, "once for each change");
		} finally {
			VernacularFiles.removeListener(listener);
		}
	}

	@Test
	void registerValidLeavesOutOnlyWhatIsWrong() {
		VernacularModel model = file("1.2.0");
		language(model, "Item").setLabel("{name}");
		language(model, "Product").setLabel("{nam");
		for (String feature : List.of("name", "prize", "price")) {
			com.humanfactor.emf.vernacular.model.FeatureColumn column = FILES.createFeatureColumn();
			column.setFeature(feature);
			tables(model, "Product").getColumns().add(column);
		}
		com.humanfactor.emf.vernacular.model.NavigatorTab tab = FILES.createNavigatorTab();
		tab.setTitle("Stock");
		tab.getReferences().addAll(List.of("products", "featured"));
		navigation(model, "Store").getTabs().add(tab);
		com.humanfactor.emf.vernacular.model.WizardPage page = FILES.createWizardPage();
		page.setCondition("price >");
		page.getFeatures().addAll(List.of("name", "nmae"));
		forms(model, "Product").getWizard().add(page);
		com.humanfactor.emf.vernacular.model.WizardPage empty = FILES.createWizardPage();
		empty.getFeatures().add("nmae");
		forms(model, "Product").getWizard().add(empty);

		assertThrows(VernacularFileException.class, () -> VernacularFiles.register(shop, model));
		FileSettings settings = VernacularFiles.registerValid(shop, List.of(model));
		assertEquals(settings, FileSettings.of(shop));
		assertEquals(6, settings.getProblems().size(), () -> settings.getProblems().toString());
		assertEquals(List.of(), settings.getWarnings());
		assertEquals("{name}", Presentation.fromAnnotations().getLabelTemplate(product).toString(), "the supertype's");
		assertEquals(List.of("name", "price"), settings.getColumns(product).stream()
				.map(column -> ((com.humanfactor.emf.vernacular.model.FeatureColumn) column).getFeature()).toList());
		assertEquals(List.of("products"), settings.getNavigator(store).get(0).getReferences());
		assertEquals(1, settings.getWizard(product).size(), "a page with nothing right on it is left out");
		assertEquals(List.of("name"), settings.getWizard(product).get(0).getFeatures());
		assertTrue(settings.getWizard(product).get(0).getCondition() == null);
		assertEquals(List.of("products", "featured"), tab.getReferences(), "the file itself is untouched");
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
		language(model, "Item").setLabel("filed {name}");
		featureNavigation(model, "Store", "products").setGrouping(FILES.createGrouping());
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
		language(wrong, "Item").setTooltip("{nmae}");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, wrong));
		assertTrue(e.getProblems().get(0).message().startsWith("Item's tooltip"), e.getMessage());

		VernacularModel model = file("1.2.0");
		language(model, "Item").setTooltip("filed {name}");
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
		icons(model, "Item").setImage("icons/item.png");
		DecoratorSettings sale = FILES.createDecoratorSettings();
		sale.setCondition("price");
		sale.setImage("icons/sale.png");
		sale.setCorner(com.humanfactor.emf.vernacular.model.Corner.BOTTOM_RIGHT);
		sale.setPriority(3);
		icons(model, "Product").getDecorators().add(sale);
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
	void groupsPartitionsActionsAndToolsHaveImages() throws IOException {
		reference(product, "substitute", product, false);
		Files.createDirectories(folder.resolve("icons"));
		for (String each : List.of("group", "partition", "action", "node", "edge")) {
			Files.write(folder.resolve("icons/" + each + ".png"), new byte[] { 1 });
		}
		VernacularModel model = file("1.2.0");
		FeatureIcons shown = feature(icons(model, "Store").getFeatures(), "products", FILES::createFeatureIcons);
		shown.setImage("icons/group.png");
		shown.setPartitionImage("icons/partition.png");
		ActionSettings action = FILES.createActionSettings();
		action.setLabel("Give Away");
		action.setValues("price = 0");
		action.setImage("icons/action.png");
		actions(model, "Product").getActions().add(action);
		DiagramSettings diagram = FILES.createDiagramSettings();
		diagram.setName("Stock");
		NodeSettings node = FILES.createNodeSettings();
		node.setPath("products");
		node.setToolImage("icons/node.png");
		node.setToolLabel(" New Product ");
		diagram.getNodes().add(node);
		EdgeSettings edge = FILES.createEdgeSettings();
		edge.setSource("Product");
		edge.setReference("substitute");
		edge.setToolImage("icons/edge.png");
		diagram.getEdges().add(edge);
		entry(model.getDiagrams(), "Store", FILES::createClassDiagrams).getDiagrams().add(diagram);
		URI saved = save(model, "shop.vernacular");
		VernacularFiles.load(shop, saved);

		Presentation presentation = Presentation.fromAnnotations();
		assertEquals(URI.createURI("icons/group.png").resolve(saved), presentation.getGroupImage(products));
		assertEquals(URI.createURI("icons/partition.png").resolve(saved), presentation.getPartitionImage(products));
		assertEquals(null, presentation.getGroupImage(suppliers));
		assertEquals("coded.png", presentation.groupImage(products, "coded.png").getGroupImage(products), "code wins");
		FileSettings settings = FileSettings.of(shop);
		assertEquals(URI.createURI("icons/action.png").resolve(saved), settings.getActions(product).get(0).getImage());
		var made = settings.getDiagrams(store).get(0);
		assertEquals(URI.createURI("icons/node.png").resolve(saved), made.nodes().get(0).toolImage());
		assertEquals("New Product", made.nodes().get(0).toolLabel());
		assertEquals(null, made.edges().get(0).toolLabel(), "the reference's name");
		assertEquals(URI.createURI("icons/edge.png").resolve(saved), made.edges().get(0).toolImage());
	}

	@Test
	void groupsHaveLabelTemplatesAndDecorators() throws IOException {
		Files.createDirectories(folder.resolve("icons"));
		Files.write(folder.resolve("icons/sale.png"), new byte[] { 1 });
		VernacularModel model = file("1.2.0");
		FeatureNavigation navigation = feature(navigation(model, "Store").getFeatures(), "products",
				FILES::createFeatureNavigation);
		navigation.setGrouping(FILES.createGrouping());
		navigation.getGrouping().setLabel("Stock ({products#})");
		DecoratorSettings sale = FILES.createDecoratorSettings();
		sale.setCondition("any products: price");
		sale.setImage("icons/sale.png");
		FeatureIcons icons = feature(icons(model, "Store").getFeatures(), "products", FILES::createFeatureIcons);
		icons.getDecorators().add(sale);
		URI saved = save(model, "shop.vernacular");
		VernacularFiles.load(shop, saved);
		Presentation presentation = Presentation.fromAnnotations();
		assertEquals("Stock ({products#})", presentation.getGroupTemplate(store, products).getSource());
		assertEquals(1, presentation.getGroupDecorators(products).size());
		assertEquals(List.of(), presentation.getGroupDecorators(suppliers));

		navigation.getGrouping().setLabel("Stock ({produce#})");
		sale.setCondition("any products: prise");
		URI wrong = save(model, "wrong.vernacular");
		VernacularFileException e = assertThrows(VernacularFileException.class, () -> VernacularFiles.load(shop, wrong));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(2, messages.size(), messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Store.products's group label: ")), messages.toString());
		assertTrue(messages.stream().anyMatch(
				m -> m.startsWith("Store.products's group's decorator 'any products: prise': ")), messages.toString());
	}

	@Test
	void imagesOfNoGroupAndMissingOnesAreReported() throws IOException {
		VernacularModel model = file("1.2.0");
		feature(icons(model, "Store").getFeatures(), "featured", FILES::createFeatureIcons).setImage("icons/group.png");
		feature(icons(model, "Store").getFeatures(), "products", FILES::createFeatureIcons)
				.setPartitionImage("icons/partition.png");
		ActionSettings action = FILES.createActionSettings();
		action.setLabel("Give Away");
		action.setValues("price = 0");
		action.setImage("icons/action.png");
		actions(model, "Product").getActions().add(action);
		URI saved = save(model, "shop.vernacular");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.load(shop, saved));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(3, messages.size(), messages.toString());
		assertEquals("Store.featured: only many-valued containment references have groups and partitions to give an icon",
				messages.get(0));
		assertTrue(messages.get(1).startsWith("Store.products's partition image: there is no image at "), messages.get(1));
		assertTrue(messages.get(2).startsWith("Product's action 'Give Away''s image: there is no image at "),
				messages.get(2));
	}

	@Test
	void labelsAndTitlesAreTranslatedBesideTheFile() throws IOException {
		VernacularModel model = file("1.2.0");
		language(model, "Product").setLabel("%product.label");
		language(model, "Product").setTooltip("{name}");
		com.humanfactor.emf.vernacular.model.Grouping grouping = FILES.createGrouping();
		grouping.setLabel("%products");
		featureNavigation(model, "Store", "products").setGrouping(grouping);
		com.humanfactor.emf.vernacular.model.Section section = FILES.createSection();
		section.setTitle("%pricing");
		field(section, "price");
		WizardPage page = page("%product", "name");
		page.getSections().add(section);
		forms(model, "Product").getWizard().add(page);
		URI saved = save(model, "shop.vernacular");

		Files.writeString(folder.resolve("shop.properties"), "product.label = {nam}\nproducts = Goods ({products#})\npricing = Pricing\n");
		VernacularFileException e = assertThrows(VernacularFileException.class, () -> VernacularFiles.load(shop, saved));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(2, messages.size(), messages.toString());
		assertTrue(messages.stream().anyMatch(m -> m.contains("'nam'")), "a mistake in a translated label: " + messages);
		assertTrue(messages.stream().anyMatch(m -> m.contains("'product'")), "a page's title without a text: " + messages);

		Files.writeString(folder.resolve("shop.properties"),
				"product.label = {name} for {price}\nproducts = Goods ({products#})\npricing = Pricing\nproduct = Product\n");
		Files.writeString(folder.resolve("shop_de.properties"),
				"product.label = {name} f\u00fcr {price}\nproducts = Waren ({products#})\npricing = Preis\nproduct = Ware\n");
		Locale before = Locale.getDefault();
		try {
			Locale.setDefault(Locale.GERMANY);
			VernacularFiles.load(shop, saved);
			Presentation presentation = Presentation.fromAnnotations();
			assertEquals("{name} f\u00fcr {price}", presentation.getLabelTemplate(product).getSource());
			assertEquals("Waren ({products#})", presentation.getGrouping(store, products).groupLabel());
			Initialization.Page shown = Initialization.fromAnnotations().getPages(product).get(0);
			assertEquals("Ware", shown.title());
			assertEquals("Preis", shown.sections().get(1).title(), "after the page's own features");
		} finally {
			Locale.setDefault(before);
		}
	}

	@Test
	void theMessagesOfRulesAreTranslatedBesideTheFile() throws IOException {
		EAnnotation rules = EcoreFactory.eINSTANCE.createEAnnotation();
		rules.setSource("http://www.humanfactor.com/vernacular/validation");
		rules.getDetails().put("priced", "price");
		rules.getDetails().put("priced.message", "%priced");
		rules.getDetails().put("priced.severity", "%no.message");
		product.getEAnnotations().add(rules);
		EAnnotation positive = EcoreFactory.eINSTANCE.createEAnnotation();
		positive.setSource(rules.getSource());
		positive.getDetails().put("min", "0");
		positive.getDetails().put("message", "%price.min");
		price.getEAnnotations().add(positive);

		URI saved = save(file("1.2.0"), "shop.vernacular");
		assertEquals(List.of("Product.priced's message uses %priced, but there is no shop.properties beside the file",
				"Product.price's message uses %price.min, but there is no shop.properties beside the file"),
				warnings(VernacularFiles.load(shop, saved)));
		assertNull(ModelTexts.get(shop, "%priced"));

		Files.writeString(folder.resolve("shop.properties"), "price.min = At least {min}\n");
		assertEquals(List.of("Product.priced's message: shop.properties has no key 'priced'",
				"Product.price's message: %price.min 'At least {min}' has a '{' that no number follows; its arguments are {0} and so on"),
				warnings(VernacularFiles.load(shop, saved)));

		Files.writeString(folder.resolve("shop.properties"), "price.min = At least 0\npriced = Price {0}\n");
		Files.writeString(folder.resolve("shop_de.properties"), "priced = Was kostet {0}?\n");
		Locale before = Locale.getDefault();
		try {
			Locale.setDefault(Locale.GERMANY);
			assertEquals(List.of(), warnings(VernacularFiles.load(shop, saved)));
			assertEquals("Was kostet {0}?", ModelTexts.get(shop, "%priced"));
			assertEquals("At least 0", ModelTexts.get(shop, "%price.min"));
			assertEquals("plain", ModelTexts.get(shop, "plain"));

			URI own = save(file("1.2.0"), "own.vernacular");
			Files.writeString(folder.resolve("own.properties"), "priced = Own {0}\n");
			assertEquals(List.of(), warnings(VernacularFiles.load(shop, saved, own)), "a key can be beside any of the files");
			assertEquals("Own {0}", ModelTexts.get(shop, "%priced"), "a later file wins");
		} finally {
			Locale.setDefault(before);
		}
		VernacularFiles.unregister(shop);
		assertNull(ModelTexts.get(shop, "%priced"));
		assertEquals(List.of(), warnings(VernacularFiles.register(shop, file("1.2.0"))), "a model that isn't in a file has nothing beside it");
	}

	private static List<String> warnings(FileSettings settings) {
		return settings.getWarnings().stream().map(FileProblem::message).toList();
	}

	@Test
	void missingImagesAndBadDecoratorsAreReported() throws IOException {
		VernacularModel model = file("1.2.0");
		icons(model, "Item").setImage("icons/missing.png");
		DecoratorSettings bad = FILES.createDecoratorSettings();
		bad.setCondition("prise");
		bad.setImage("icons/sale.png");
		icons(model, "Product").getDecorators().add(bad);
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
		featureNavigation(model, "Store", "products").setOrder("name descending");
		navigation(model, "Supplier").setHidden(true);
		FilterSettings unnamed = FILES.createFilterSettings();
		unnamed.setName("Hide Unnamed");
		unnamed.setCondition("no name");
		unnamed.setOn(true);
		navigation(model, "Item").getFilters().add(unnamed);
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
		actions(model, "Product").getActions().add(free);
		com.humanfactor.emf.vernacular.model.ActionSettings rename = FILES.createActionSettings();
		rename.setId("clear-name");
		rename.setLabel("Clear Name");
		rename.setValues("name = null");
		actions(model, "Item").getActions().add(rename);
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
		actions(bad, "Product").getActions().add(wrong);
		com.humanfactor.emf.vernacular.model.ActionSettings unlabeled = FILES.createActionSettings();
		unlabeled.setValues("price = 1");
		actions(bad, "Product").getActions().add(unlabeled);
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
		featureNavigation(model, "Product", "price").setOrder("label");
		featureNavigation(model, "Store", "products").setOrder("nmae");
		FilterSettings bad = FILES.createFilterSettings();
		bad.setName("Odd");
		bad.setCondition("prise");
		navigation(model, "Product").getFilters().add(bad);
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
		featureForms(model, "Item", "name").setEditor("file:*.csv; *.txt");
		VernacularFiles.register(shop, model);
		assertEquals(List.of("*.csv", "*.txt"), com.humanfactor.emf.vernacular.edit.value.ValueEditors.fromAnnotations()
				.edit(EcoreUtil.create(product), itemName).getEditor().getPatterns());
		VernacularFiles.unregister(shop);

		VernacularModel bad = file("1.2.0");
		featureForms(bad, "Item", "name").setEditor("file: ;");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, bad));
		assertEquals(List.of("Item.name's editor: 'file: ;' lists no file name patterns, as in file:*.csv;*.txt"),
				e.getProblems().stream().map(FileProblem::message).toList());
	}

	@Test
	void readOnlyConditionsComeFromFilesAndAreChecked() {
		VernacularModel model = file("1.2.0");
		featureForms(model, "Product", "price").setReadOnlyWhen("price");
		VernacularFiles.register(shop, model);

		assertEquals("price", Presentation.fromAnnotations().getReadOnlyWhen(price).getSource());

		VernacularModel bad = file("1.2.0");
		featureForms(bad, "Product", "price").setReadOnlyWhen("prise");
		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, bad));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertTrue(messages.stream().anyMatch(m -> m.startsWith("Product.price's readOnlyWhen: ")),
				messages.toString());
	}

	@Test
	void privateFeaturesComeFromFiles() {
		VernacularModel model = file("1.2.0");
		var entry = entry(model.getPrivacy(), "Product", FILES::createClassPrivacy);
		feature(entry.getFeatures(), "price", FILES::createFeaturePrivacy);
		VernacularFiles.register(shop, model);
		assertTrue(Presentation.fromAnnotations().isPrivate(price), "naming it is enough");
		assertFalse(Presentation.fromAnnotations().isPrivate(itemName));
		assertFalse(Presentation.fromAnnotations().markPrivate(price, false).isPrivate(price), "code wins");

		entry.getFeatures().get(0).setPrivate(false);
		VernacularFiles.register(shop, model);
		assertFalse(Presentation.fromAnnotations().isPrivate(price));
	}

	@Test
	void columnPathsAreChecked() {
		VernacularModel model = file("1.2.0");
		for (String path : List.of("products.name", "products.nmae", "^")) {
			com.humanfactor.emf.vernacular.model.FeatureColumn column = FILES.createFeatureColumn();
			column.setFeature(path);
			tables(model, "Store").getColumns().add(column);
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
		language(base, "Item").setLabel("base {name}");
		forms(base, "Item").getWizard().add(page("Base", "name"));
		VernacularModel own = file("1.2.0");
		language(own, "Item").setLabel("own {name}");

		FileSettings settings = VernacularFiles.register(shop, base, own);
		assertSame(settings, FileSettings.of(product.getEStructuralFeature("price")));
		assertEquals("own {name}", settings.getLabel(item));
		assertEquals("Base", settings.getWizard(item).get(0).getTitle(), "an earlier file's other settings stay");
	}

	@Test
	void everyMistakeIsListedAtOnceAndNothingIsRegistered() {
		VernacularModel model = file("1.2.0");
		language(model, "Prodcut").setLabel("{name}");
		language(model, "Product").setLabel("{nmae}");
		featureForms(model, "Product", "name").setEditor("suggest");
		forms(model, "Store").getWizard().add(page(null, "featured"));
		navigation(model, "Store").getTabs().add(FILES.createNavigatorTab());
		navigation(model, "Store").getTabs().get(0).getReferences().add("featured");
		featureNavigation(model, "Store", "featured").setPartitioning(FILES.createNoPartitions());
		com.humanfactor.emf.vernacular.model.FeatureColumn column = FILES.createFeatureColumn();
		column.setFeature("prise");
		column.setWidth(-5);
		tables(model, "Store").getTreeColumns().add(column);
		ClassForms second = FILES.createClassForms();
		second.setName("Store");
		model.getForms().add(second);

		VernacularFileException e = assertThrows(VernacularFileException.class,
				() -> VernacularFiles.register(shop, model));
		List<String> messages = e.getProblems().stream().map(FileProblem::message).toList();
		assertEquals(9, messages.size(), String.join("\n", messages));
		assertEquals(List.of("ClassLanguage.name", "ClassLanguage.label", "NavigatorTab.references",
				"FeatureNavigation.partitioning", "FeatureForms.name", "WizardPage.features", "ClassForms.name",
				"FeatureColumn.width", "FeatureColumn.feature"), e.getProblems().stream().map(VernacularFilesTest::about).toList());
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
		assertTrue(messages.contains("class Store has two forms entries"), e.getMessage());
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
		language(model, "Item").setLabel("filed {name}");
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
		forms(model, "Product").getWizard().add(page);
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
		forms(model, "Product").getWizard().add(empty);
		forms(model, "Product").getWizard().add(page);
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
		forms(model, "Product").getWizard().add(page("New product", "name"));
		forms(model, "Product").getForm().add(page("Product", "name", "price"));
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
		forms(model, "Product").getForm().add(page("Sale", "prise"));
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
		language(model, "Product").setLabel("{name} ({$currency})");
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

	private static String about(FileProblem problem) {
		return problem.object().eClass().getName() + "." + (problem.feature() == null ? "" : problem.feature().getName());
	}

	@Test
	void problemsNameTheSettingInTheFile() {
		VernacularModel model = file("1.2.0");
		WizardPage first = page("First", "nmae");
		com.humanfactor.emf.vernacular.model.WizardPage second = page("Second");
		com.humanfactor.emf.vernacular.model.Section section = FILES.createSection();
		com.humanfactor.emf.vernacular.model.Field good = field(section, "name");
		com.humanfactor.emf.vernacular.model.Field bad = field(section, "name");
		bad.setCondition("name >");
		if (section.getFields().isEmpty()) {
			section.getFields().addAll(List.of(good, bad));
		}
		second.getSections().add(section);
		forms(model, "Product").getWizard().addAll(List.of(first, second));
		com.humanfactor.emf.vernacular.model.ClassDiagrams diagrams = FILES.createClassDiagrams();
		diagrams.setName("Store");
		com.humanfactor.emf.vernacular.model.DiagramSettings diagram = FILES.createDiagramSettings();
		diagram.setName("Map");
		com.humanfactor.emf.vernacular.model.NodeSettings node = FILES.createNodeSettings();
		node.setPath("nowhere");
		diagram.getNodes().add(node);
		diagrams.getDiagrams().add(diagram);
		model.getDiagrams().add(diagrams);

		List<FileProblem> problems = VernacularFiles.problems(shop, List.of(model));
		assertEquals(List.of("WizardPage.features", "Field.condition", "NodeSettings.path"),
				problems.stream().map(VernacularFilesTest::about).toList(), problems.toString());
		assertSame(first, problems.get(0).object());
		assertSame(bad, problems.get(1).object(), "the file's own object, not a copy");
		assertSame(node, problems.get(2).object());
		assertNull(FileSettings.of(shop), "nothing is registered");
	}
}
