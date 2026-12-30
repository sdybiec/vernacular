/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.icons.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilderFactory;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.file.ModelFileResource;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.icons.FigureSet;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconProblem;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.model.BadgeDesign;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.Corner;
import com.humanfactor.emf.vernacular.model.FeatureIcons;
import com.humanfactor.emf.vernacular.model.FigureDesign;
import com.humanfactor.emf.vernacular.model.FigureFont;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.IconShape;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/** An application's icons, from the designs in its model file. */
class IconSetTest {

	private static final String HEAD = """
			<?xml version="1.0" encoding="UTF-8"?>
			<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
			    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
			    packageURI="http://example.org/shop">
			""";

	private static final String TAIL = "</vernacular:VernacularModel>\n";

	@TempDir
	Path folder;

	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();

	@BeforeEach
	void model() {
		shop.setName("shop");
		shop.setNsURI("http://example.org/shop");
		EClass item = eClass("Item");
		item.setAbstract(true);
		eClass("Shop");
		eClass("Book", item);
		eClass("BookOnTape", item);
		eClass("Customer");
		eClass("Order");
		eClass("Address");
		eClass("Supplier");
	}

	@Test
	void givesEveryConcreteClassADesign() throws IOException {
		write(HEAD + "  <language name=\"Book\"\n      label=\"{title}\"/>\n" + TAIL);
		IconSet icons = load();
		assertTrue(icons.addDesigns());
		icons.save();

		String text = Files.readString(file());
		assertTrue(text.contains("  <language name=\"Book\"\n      label=\"{title}\"/>\n"), text);
		Map<String, ClassIcons> entries = entries();
		assertEquals(List.of("Shop", "Book", "BookOnTape", "Customer", "Order", "Address", "Supplier"),
				List.copyOf(read().getIcons().stream().map(ClassIcons::getName).toList()));
		assertEquals(List.of("S", "B", "Bo", "C", "O", "A", "Su"),
				read().getIcons().stream().map(each -> each.getIcon().getFigure().getText()).toList());
		assertEquals("icons/Book.svg", entries.get("Book").getImage());
		assertTrue(entries.get("Book").getIcon().isGenerated());

		assertEquals(entries.get("Book").getIcon().getShape().getFill(),
				entries.get("BookOnTape").getIcon().getShape().getFill(), "related classes share a color");
		assertNotEquals(entries.get("Book").getIcon().getShape().getTint(),
				entries.get("BookOnTape").getIcon().getShape().getTint(), "in different shades");
		assertNotEquals(entries.get("Book").getIcon().getShape().getFill(),
				entries.get("Order").getIcon().getShape().getFill());

		assertEquals(14, images().size());
		assertTrue(images().contains("Book.svg") && images().contains("Book-disabled.svg"));
		assertEquals(List.of(), load().check());
		assertFalse(load().addDesigns(), "generating again changes nothing");
		assertEquals(List.of(), load().save());
	}

	@Test
	void findsIconsThatLookAlike() throws IOException {
		String icon = "  <icons name=\"%s\" image=\"icons/%s.svg\"><icon><shape fill=\"%s\"/><figure text=\"%s\"/></icon></icons>\n";
		write(HEAD + icon.formatted("Book", "Book", "#d95f02", "B") + icon.formatted("Shop", "Shop", "#d95f02", "S")
				+ icon.formatted("BookOnTape", "BookOnTape", "#7570b3", "B")
				+ icon.formatted("Order", "Order", "#d95f02", "S") + icon.formatted("Customer", "Customer", "#203a80", "B")
				+ TAIL);
		assertEquals(
				List.of("BookOnTape's icon differs only in color, not in grays, from Book's icon",
						"Order's icon looks the same as Shop's icon"),
				load().findLookalikes().stream().map(IconProblem::message).toList());
		assertEquals(List.of(), load().problems(), "it can be meant");
	}

	@Test
	void keepsWhatSomebodyDesigned() throws IOException {
		write(HEAD + """
				  <icons name="Book" image="icons/tome.svg">
				    <icon>
				      <shape kind="hexagon" fill="#336699"/>
				      <figure figure="fontawesome/book"/>
				    </icon>
				  </icons>
				  <icons name="Shop" image="art/shop.png"/>
				  <icons name="Supplier">
				    <decorators condition="closed">
				      <icon>
				        <figure figure="fontawesome/lock" color="gold"/>
				      </icon>
				    </decorators>
				  </icons>
				  <icons name="Customer">
				    <features name="orders">
				      <decorators condition="any orders: late">
				        <icon>
				          <figure figure="fontawesome/lock" color="gold"/>
				        </icon>
				      </decorators>
				    </features>
				  </icons>
				  <palette>
				    <colors name="gold" value="#c09020"/>
				  </palette>
				""" + TAIL);
		String designed = Files.readString(file());
		IconSet icons = load();
		icons.addDesigns();
		icons.save();

		Map<String, ClassIcons> entries = entries();
		assertEquals(IconShape.HEXAGON, entries.get("Book").getIcon().getShape().getKind());
		assertEquals("icons/tome.svg", entries.get("Book").getImage());
		assertEquals("B", entries.get("BookOnTape").getIcon().getFigure().getText(), "Book doesn't use the letter");
		assertEquals("art/shop.png", entries.get("Shop").getImage());
		assertEquals(null, entries.get("Shop").getIcon(), "it has an icon somebody chose");
		assertEquals("gold", entries.get("Order").getIcon().getShape().getFill());
		assertEquals("icons/Supplier-decorator.svg", entries.get("Supplier").getDecorators().getFirst().getImage());
		assertTrue(images().containsAll(List.of("tome.svg", "tome-disabled.svg", "Supplier-decorator.svg")));
		assertEquals("icons/Customer-orders-decorator.svg",
				entries.get("Customer").getFeatures().getFirst().getDecorators().getFirst().getImage());
		assertTrue(Files.readString(folder.resolve("icons/Customer-orders-decorator.svg"))
				.contains(" width=\"8\" height=\"8\" "));
		// The desktop draws a decorator over an icon as large as it says it is.
		assertTrue(Files.readString(folder.resolve("icons/Supplier-decorator.svg")).contains(" width=\"8\" height=\"8\" "));
		assertTrue(Files.readString(folder.resolve("icons/tome.svg")).contains(" width=\"16\" height=\"16\" "));
		IconTarget decorator = icons.targets().stream().filter(each -> each.what().startsWith("Supplier's decorator"))
				.findFirst().orElseThrow();
		String copied = icons.addImage(decorator, "lock", Files.readString(folder.resolve("icons/tome.svg")));
		assertTrue(Files.readString(folder.resolve(copied)).contains("width=\"8\" height=\"8\""));
		assertTrue(Files.readString(file()).contains(designed.substring(designed.indexOf("  <icons name=\"Book\""),
				designed.indexOf("  <icons name=\"Supplier\""))), "what didn't change is as it was");
	}

	@Test
	void aClassKeepsItsLettersWhenOthersCome() throws IOException {
		write(HEAD + TAIL);
		IconSet icons = load();
		icons.addDesigns();
		icons.save();
		EClass bag = eClass("Bag");
		shop.getEClassifiers().move(0, bag);
		assertEquals(List.of("The icon designs in shop.vernacular are out of date; run with -D"
				+ IconSet.UPDATE_PROPERTY + "=true"), load().check());

		icons = load();
		assertTrue(icons.addDesigns());
		icons.save();
		assertEquals("B", entries().get("Book").getIcon().getFigure().getText());
		assertEquals("Ba", entries().get("Bag").getIcon().getFigure().getText());
		assertEquals(List.of(), load().check());
	}

	@Test
	void findsImagesThatAreOutOfDate() throws IOException {
		write(HEAD + TAIL);
		IconSet icons = load();
		icons.addDesigns();
		icons.save();
		Files.writeString(file(), Files.readString(file()).replace("#1b9e77", "#1b9e78"));
		Files.delete(folder.resolve("icons/Customer-disabled.svg"));
		Files.writeString(folder.resolve("icons/Order.svg"),
				Files.readString(folder.resolve("icons/Order.svg")).replace("\n", "\r\n"));

		String how = "; run with -D" + IconSet.UPDATE_PROPERTY + "=true";
		assertEquals(List.of("Shop.svg is out of date" + how, "Customer-disabled.svg is missing" + how),
				load().check().stream().filter(each -> !each.startsWith("Shop-disabled")).toList());
		System.setProperty(IconSet.UPDATE_PROPERTY, "true");
		try {
			assertEquals(List.of(), load().check());
		} finally {
			System.clearProperty(IconSet.UPDATE_PROPERTY);
		}
		assertEquals(List.of(), load().check());
	}

	@Test
	void findsWhatHasNoIcon() throws IOException {
		write(HEAD + TAIL);
		assertEquals(7, load().findMissing().size(), "every concrete class");

		reference("Shop", "books", "Book");
		write(HEAD + """
				  <navigation name="Shop" groupReferences="true"/>
				  <icons name="Item" image="icons/item.svg"/>
				  <icons name="Shop" image="icons/shop.svg"/>
				  <icons name="Customer"/>
				""" + TAIL);
		assertEquals(List.of("Shop.books has no group icon; generate the icons to give it one",
				"Customer has no icon; generate the icons to give it one",
				"Order has no icon; generate the icons to give it one",
				"Address has no icon; generate the icons to give it one",
				"Supplier has no icon; generate the icons to give it one"),
				load().findMissing().stream().map(IconProblem::message).toList(),
				"a book has the icon of its superclass");
		IconSet icons = load();
		assertTrue(icons.findMissing().get(1).object() instanceof ClassIcons entry && "Customer".equals(entry.getName()));
		assertTrue(icons.findMissing().get(2).object() instanceof VernacularModel, "nothing in the file is about it");

		icons.addDesigns();
		assertEquals(List.of(), icons.findMissing());
	}

	@Test
	void saysWhichDesignAnImageDoesNotMatch() throws IOException {
		write(HEAD + TAIL);
		IconSet icons = load();
		icons.addDesigns();
		icons.save();
		assertEquals(List.of(), load().findOutdated());

		Files.writeString(folder.resolve("icons/Order.svg"),
				Files.readString(folder.resolve("icons/Order.svg")).replace("#", "#f"));
		Files.delete(folder.resolve("icons/Customer-disabled.svg"));
		Files.delete(folder.resolve("icons/Shop.svg"));
		List<IconProblem> found = load().findOutdated();
		assertEquals(List.of(
				"Customer's icon isn't as its design says: icons/Customer-disabled.svg is missing; generate the icons to make it again",
				"Order's icon isn't as its design says: icons/Order.svg is out of date; generate the icons to make it again"),
				found.stream().map(IconProblem::message).toList(), "a missing image is a mistake in the file itself");
		assertEquals("Order's icon", IconHolder.of((IconDesign) found.get(1).object()).what());
	}

	@Test
	void reportsDesignsItCannotUse() throws IOException {
		write(HEAD + """
				  <icons name="Book" image="icons/Book.svg">
				    <icon>
				      <shape fill="sky"/>
				      <figure text="Boo"/>
				    </icon>
				  </icons>
				  <icons name="Shop" image="icons/shop.svg">
				    <icon>
				      <figure figure="fontawesome/nothing"/>
				    </icon>
				  </icons>
				  <icons name="Order" image="icons/order.png">
				    <icon>
				      <figure text="O"/>
				    </icon>
				  </icons>
				  <icons name="Customer" image="icons/drawn.svg">
				    <icon>
				      <figure text="C"/>
				    </icon>
				  </icons>
				  <icons name="Magazine" image="icons/Magazine.svg">
				    <icon>
				      <figure text="M"/>
				    </icon>
				  </icons>
				""" + TAIL);
		Files.createDirectory(folder.resolve("icons"));
		Files.writeString(folder.resolve("icons/drawn.svg"), "<svg/>");
		IconSet icons = load();
		assertEquals(List.of(
				"Book's icon colors its shape sky, which is neither in the palette nor a color such as #1b9e77",
				"Book's icon says \"Boo\", not one or two letters (A to Z) or digits",
				"Shop's icon has the figure fontawesome/nothing, which doesn't exist; figures are named such as fontawesome/book",
				"Order's icon has a design, but its image, icons/order.png, isn't an SVG file made from it",
				"Customer's icon has a design, but icons/drawn.svg wasn't made from it; remove the file or the design",
				"Magazine has an icon design, but there is no such class"), icons.problems());
		icons.addDesigns();
		icons.save();
		assertEquals("<svg/>", Files.readString(folder.resolve("icons/drawn.svg")));
		assertFalse(images().contains("Book.svg"));
	}

	@Test
	void givesGroupsAndPartitionsDesignsThatGoWithTheirClasses() throws IOException {
		reference("Shop", "books", "Book");
		reference("Shop", "customers", "Customer");
		reference("Shop", "oldBooks", "Book");
		reference("Shop", "items", "Item");
		reference("Customer", "addresses", "Address");
		write(HEAD + """
				  <navigation name="Shop">
				    <features name="books">
				      <partitioning xsi:type="vernacular:FixedSizePartitions" size="100"/>
				    </features>
				    <features name="customers">
				      <grouping grouped="false"/>
				    </features>
				  </navigation>
				  <icons name="Book" image="icons/Book.svg">
				    <icon>
				      <shape kind="hexagon" fill="#336699"/>
				      <figure figure="fontawesome/book"/>
				    </icon>
				  </icons>
				""" + TAIL);
		IconSet icons = load();
		assertTrue(icons.addDesigns());
		icons.save();

		Map<String, FeatureIcons> shown = entries().get("Shop").getFeatures().stream()
				.collect(Collectors.toMap(FeatureIcons::getName, each -> each));
		assertEquals(Set.of("books", "oldBooks", "items"), shown.keySet(), "customers have no group node");
		assertEquals(List.of(), entries().get("Customer").getFeatures(), "its only children aren't grouped");
		IconDesign books = shown.get("books").getIcon();
		assertEquals("icons/Shop-books.svg", shown.get("books").getImage());
		assertTrue(books.isGenerated());
		assertEquals(IconShape.SQUARE, books.getShape().getKind());
		assertEquals("#336699", books.getShape().getFill());
		assertEquals("fontawesome/book", books.getFigure().getFigure());
		assertEquals("icons/Shop-books-partition.svg", shown.get("books").getPartitionImage());
		assertEquals(0.5, shown.get("books").getPartitionIcon().getShape().getTint());
		assertEquals("O", shown.get("oldBooks").getIcon().getFigure().getText(), "another group shows the book");
		assertEquals("I", shown.get("items").getIcon().getFigure().getText());
		assertEquals(null, shown.get("items").getPartitionIcon());
		assertTrue(images().containsAll(List.of("Shop-books.svg", "Shop-books-disabled.svg", "Shop-books-partition.svg")));
		assertEquals(List.of(), load().check());
		assertFalse(load().addDesigns(), "generating again changes nothing");

		// A designer changes Book's icon: its group follows, and so does its partitions' icon.
		Files.writeString(file(), Files.readString(file()).replaceFirst("(<figure figure=\")fontawesome/book", "$1fontawesome/bookmark"));
		icons = load();
		assertTrue(icons.addDesigns());
		icons.save();
		shown = entries().get("Shop").getFeatures().stream().collect(Collectors.toMap(FeatureIcons::getName, each -> each));
		assertEquals("fontawesome/bookmark", shown.get("books").getIcon().getFigure().getFigure());
		assertEquals("fontawesome/bookmark", shown.get("books").getPartitionIcon().getFigure().getFigure());
		assertEquals("O", shown.get("oldBooks").getIcon().getFigure().getText());
	}

	@Test
	void drawsTheIconsOfActionsAndTools() throws IOException {
		reference("Shop", "books", "Book");
		String design = """
				<icon>
				        <figure text="A"/>
				      </icon>""", tool = design.replace("icon>", "toolIcon>");
		write(HEAD + "  <actions name=\"Book\">\n    <actions label=\"Mark as Lost\" values=\"lost = true\">\n      " + design
				+ "\n    </actions>\n    <actions label=\"%found\" id=\"find-it\" values=\"lost = false\">\n      " + design
				+ "\n    </actions>\n  </actions>\n  <diagrams name=\"Shop\">\n    <diagrams name=\"Map\">\n"
				+ "      <nodes path=\"books\">\n        " + tool + "\n      </nodes>\n"
				+ "      <edges source=\"Book\" reference=\"sequel\">\n        " + tool + "\n      </edges>\n"
				+ "    </diagrams>\n  </diagrams>\n  <icons name=\"Shop\" image=\"shop.png\">\n    <features name=\"lost\">\n      "
				+ design + "\n    </features>\n  </icons>\n" + TAIL);
		IconSet icons = load();
		icons.addDesigns();
		icons.save();
		assertTrue(images().containsAll(List.of("Book-mark-as-lost.svg", "Book-mark-as-lost-disabled.svg", "Book-find-it.svg",
				"Shop-books-tool.svg", "Book-sequel-tool.svg")), images().toString());
		assertEquals("icons/Book-mark-as-lost.svg", read().getActions().getFirst().getActions().getFirst().getImage());
		assertEquals("icons/Shop-books-tool.svg",
				read().getDiagrams().getFirst().getDiagrams().getFirst().getNodes().getFirst().getToolImage());
		assertEquals(List.of("Shop.lost has an icon design, but there is no such feature"), load().problems());
	}

	@Test
	void drawsEveryKindOfDesign() throws Exception {
		VernacularModel model = VernacularFactory.eINSTANCE.createVernacularModel();
		model.setPackageURI(shop.getNsURI());
		for (IconShape shape : IconShape.values()) {
			for (FigureFont font : FigureFont.values()) {
				IconDesign design = add(model, shape + "-" + font);
				design.setShape(VernacularFactory.eINSTANCE.createShapeDesign());
				design.getShape().setKind(shape);
				design.getShape().setFill(font == FigureFont.JOST ? "#7570b3" : "#ffee99");
				FigureDesign figure = VernacularFactory.eINSTANCE.createFigureDesign();
				figure.setFont(font);
				figure.setText(font == FigureFont.JOST ? "Q" : "Wm");
				design.setFigure(figure);
			}
		}
		IconDesign pictured = add(model, "badges");
		pictured.setFigure(VernacularFactory.eINSTANCE.createFigureDesign());
		pictured.getFigure().setFigure("fontawesome/user");
		for (Corner corner : Corner.values()) {
			BadgeDesign badge = VernacularFactory.eINSTANCE.createBadgeDesign();
			badge.setCorner(corner);
			badge.setFigure("fontawesome/star");
			badge.setColor("#d95f02");
			pictured.getBadges().add(badge);
		}
		var resource = new ModelFileResource(URI.createFileURI(file().toString()));
		resource.getContents().add(model);
		Map<URI, String> images = new IconSet(List.of(), List.of(model)).images();
		assertEquals(22, images.size());
		for (Map.Entry<URI, String> image : images.entrySet()) {
			var document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
					.parse(new ByteArrayInputStream(image.getValue().getBytes(StandardCharsets.UTF_8)));
			assertEquals("svg", document.getDocumentElement().getTagName());
			assertFalse(image.getValue().contains("NaN"), image.getValue());
			if (image.getKey().toString().endsWith("-disabled.svg")) {
				Pattern.compile("#(\\w{6})").matcher(image.getValue()).results().forEach(color -> {
					String hex = color.group(1);
					assertTrue(hex.substring(0, 2).equals(hex.substring(2, 4)) && hex.substring(2, 4).equals(hex.substring(4)),
							hex + " isn't gray");
				});
			}
		}
		assertTrue(text(images, "circle-inter.svg").contains("fill=\"#000000\""), "black letters on a light shape");
		assertTrue(text(images, "circle-jost.svg").contains("fill=\"#ffffff\""));
	}

	@Test
	void twoLettersAreAsTallAsOneAndMadeNarrowerToFit() {
		VernacularModel model = VernacularFactory.eINSTANCE.createVernacularModel();
		for (String letters : List.of("C", "CK", "Il", "W")) {
			IconDesign design = add(model, letters);
			design.setShape(VernacularFactory.eINSTANCE.createShapeDesign());
			design.getShape().setKind(IconShape.SQUARE);
			design.getShape().setFill("#706699");
			design.setFigure(VernacularFactory.eINSTANCE.createFigureDesign());
			design.getFigure().setFont(FigureFont.INTER);
			design.getFigure().setText(letters);
		}
		var resource = new ModelFileResource(URI.createFileURI(file().toString()));
		resource.getContents().add(model);
		Map<URI, String> images = new IconSet(List.of(), List.of(model)).images();
		double[] one = scale(images, "C.svg"), two = scale(images, "CK.svg"), narrow = scale(images, "Il.svg");
		assertEquals(one[0], one[1], "one letter keeps its proportions");
		assertEquals(one[1], two[1], "two are as tall");
		assertTrue(two[0] < two[1], "and narrower");
		assertEquals(narrow[0], narrow[1], "but not if they fit as they are");
		double[] wide = scale(images, "W.svg");
		assertEquals(wide[0], wide[1], "a wide letter alone keeps its proportions too");
	}

	/** How much an image's letters are scaled across and down. */
	private static double[] scale(Map<URI, String> images, String name) {
		var scale = Pattern.compile("<g transform=\"translate\\([^)]*\\) scale\\(([\\d.]+)(?: ([\\d.]+))?\\)\"").matcher(text(images, name));
		assertTrue(scale.find(), name);
		double across = Double.parseDouble(scale.group(1));
		return new double[] { across, scale.group(2) == null ? across : Double.parseDouble(scale.group(2)) };
	}

	@Test
	void hasLettersAndPicturesWithoutBrands() {
		assertEquals(62, FigureSet.get("jost").names().size());
		assertEquals(FigureSet.get("jost").names(), FigureSet.get("inter").names());
		assertTrue(FigureSet.get("fontawesome").names().containsAll(List.of("book", "user", "lock", "star")));
		assertFalse(FigureSet.get("fontawesome").names().contains("github"));
		assertEquals(null, FigureSet.get("../figures"));
	}

	private static String text(Map<URI, String> images, String name) {
		return images.entrySet().stream().filter(each -> name.equals(each.getKey().lastSegment()))
				.map(Map.Entry::getValue).findFirst().orElseThrow();
	}

	private static IconDesign add(VernacularModel model, String name) {
		ClassIcons entry = VernacularFactory.eINSTANCE.createClassIcons();
		entry.setName(name);
		entry.setImage("icons/" + name + ".svg");
		entry.setIcon(VernacularFactory.eINSTANCE.createIconDesign());
		model.getIcons().add(entry);
		return entry.getIcon();
	}

	private EClass eClass(String name, EClass... parents) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		eClass.getESuperTypes().addAll(List.of(parents));
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	private void reference(String owner, String name, String type) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(shop.getEClassifier(type));
		reference.setContainment(true);
		reference.setUpperBound(-1);
		((EClass) shop.getEClassifier(owner)).getEStructuralFeatures().add(reference);
	}

	private Path file() {
		return folder.resolve("shop.vernacular");
	}

	private void write(String text) throws IOException {
		Files.writeString(file(), text);
	}

	private IconSet load() {
		return IconSet.load(List.of(shop), URI.createFileURI(file().toString()));
	}

	private VernacularModel read() {
		var resources = VernacularFiles.newResourceSet();
		return (VernacularModel) resources.getResource(URI.createFileURI(file().toString()), true).getContents().getFirst();
	}

	private Map<String, ClassIcons> entries() {
		return read().getIcons().stream().collect(Collectors.toMap(ClassIcons::getName, each -> each));
	}

	private TreeSet<String> images() throws IOException {
		try (var files = Files.list(folder.resolve("icons"))) {
			return files.map(each -> each.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new));
		}
	}
}
