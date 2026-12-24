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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.icons.IconFilter;
import com.humanfactor.emf.vernacular.icons.IconLibrary;
import com.humanfactor.emf.vernacular.icons.IconProblem;
import com.humanfactor.emf.vernacular.icons.IconSet;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.icons.LibraryEntry;
import com.humanfactor.emf.vernacular.icons.SvgFile;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/** Folders of SVG icons, what is said about them, and using them in an application. */
class IconLibraryTest {

	private static final String FIND = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"48\" height=\"48\"><circle r=\"9\"/></svg>\n";

	@TempDir
	Path folder;

	private Path icons;

	@BeforeEach
	void library() throws IOException {
		icons = Files.createDirectories(folder.resolve("tango"));
		add("actions/edit-find.svg", FIND);
		add("actions/edit-undo.svg", FIND.replace("9", "8"));
		add("places/deep/Home.SVG", "<svg viewBox='0 0 10 10'/>");
		add("logo.svg", "not a drawing");
		add(".git/objects/x.svg", FIND);
		add("readme.txt", "");
	}

	private void add(String path, String text) throws IOException {
		Path file = icons.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}

	private static List<String> paths(IconLibrary library) {
		return library.getIcons().stream().map(LibraryEntry::getPath).toList();
	}

	private static LibraryEntry icon(IconLibrary library, String path) {
		return library.getIcons().stream().filter(each -> each.getPath().equals(path)).findFirst().orElseThrow();
	}

	private String registry() throws IOException {
		return Files.readString(icons.resolve(IconLibrary.REGISTRY));
	}

	@Test
	void findsTheIconsInAFolder() throws IOException {
		IconLibrary library = IconLibrary.open(icons);
		assertEquals("tango", library.getName());
		assertEquals(List.of("logo.svg", "actions/edit-find.svg", "actions/edit-undo.svg", "places/deep/Home.SVG"),
				paths(library));
		assertEquals(List.of("actions", "places", "places/deep"), library.getFolders());
		assertEquals("Home", icon(library, "places/deep/Home.SVG").getName());
		assertNull(icon(library, "logo.svg").getSvg());
		assertEquals(FIND, icon(library, "actions/edit-find.svg").getSvg());
		assertFalse(library.isChanged());
		assertFalse(Files.exists(icons.resolve(IconLibrary.REGISTRY)), "opening writes nothing");
		assertThrows(IOException.class, () -> IconLibrary.open(folder.resolve("none")));
	}

	@Test
	void keepsWhatIsSaidAboutIcons() throws IOException {
		IconLibrary library = IconLibrary.open(icons);
		LibraryEntry find = icon(library, "actions/edit-find.svg");
		find.setName("Search \"all\" \\ \u00e9");
		find.setCategories(List.of("Actions", " Actions ", "", "Editing"));
		find.setTags(List.of("look"));
		find.setSource("Tango Desktop Project");
		find.setLicense("CC0-1.0");
		assertTrue(library.isChanged());
		library.save();
		assertFalse(library.isChanged());

		LibraryEntry again = icon(IconLibrary.open(icons), "actions/edit-find.svg");
		assertEquals("Search \"all\" \\ \u00e9", again.getName());
		assertEquals(List.of("Actions", "Editing"), again.getCategories());
		assertEquals(List.of("look"), again.getTags());
		assertEquals("Tango Desktop Project", again.getSource());
		assertEquals("CC0-1.0", again.getLicense());
		assertTrue(registry().contains("""
				    {
				      "filename": "edit-undo.svg",
				      "subdirectory": "actions",
				      "name": "edit-undo",
				      "categories": [],
				      "tags": [],
				      "source": "",
				      "license": "",
				      "svg": {
				        "width": "48",
				        "height": "48",
				        "viewBox": null
				      }
				    }""".indent(4).stripTrailing()), registry());
		String before = registry();
		IconLibrary.open(icons).save();
		assertEquals(before, registry(), "saving again changes nothing");
	}

	@Test
	void followsTheFilesAndKeepsWhatOthersWrote() throws IOException {
		add(IconLibrary.REGISTRY, """
				{"version": "1.0", "rootDirectory": "/icons", "icons": [
				  {"filename": "edit-find.svg", "subdirectory": "actions", "name": "Find", "categories": ["A"], "tags": [], "rating": 4.50},
				  {"filename": "gone.svg", "subdirectory": "", "name": "Gone", "categories": [], "tags": []}]}
				""");
		IconLibrary library = IconLibrary.open(icons);
		assertEquals(List.of("gone.svg"), library.getGone());
		assertEquals("Find", icon(library, "actions/edit-find.svg").getName());
		assertEquals(4, library.getIcons().size());
		library.save();
		assertEquals(List.of(), library.getGone());
		assertTrue(registry().contains("\"rating\": 4.50") && registry().contains("\"rootDirectory\": \"/icons\""), registry());
		assertFalse(registry().contains("gone.svg"), registry());
	}

	@Test
	void replacesNoRegistryItHasNotRead() throws IOException {
		IconLibrary library = IconLibrary.open(icons);
		IconLibrary other = IconLibrary.open(icons);
		icon(other, "logo.svg").setLicense("MIT");
		other.save();
		icon(library, "logo.svg").setLicense("Apache-2.0");
		String message = assertThrows(IOException.class, library::save).getMessage();
		assertEquals("icon-registry.json was changed by something else since it was read", message);
		assertTrue(library.isChanged());

		add(IconLibrary.REGISTRY, "{\"icons\": [\n{\"filename\" 1}]}");
		assertEquals("icon-registry.json isn't JSON: line 2 should have a colon",
				assertThrows(IOException.class, () -> IconLibrary.open(icons)).getMessage());
		for (String wrong : List.of("", "[]", "{} x", "{\"a\": tru}", "{\"a\": \"b", "{\"a\": -}", "[1,]", "[".repeat(5000))) {
			add(IconLibrary.REGISTRY, wrong);
			assertThrows(IOException.class, () -> IconLibrary.open(icons), wrong);
		}
	}

	@Test
	void filtersIcons() throws IOException {
		IconLibrary library = IconLibrary.open(icons);
		icon(library, "actions/edit-find.svg").setCategories(List.of("Actions", "Search"));
		icon(library, "actions/edit-undo.svg").setCategories(List.of("Actions"));
		icon(library, "actions/edit-undo.svg").setTags(List.of("Back"));
		icon(library, "places/deep/Home.SVG").setTags(List.of("Back"));
		assertEquals(List.of("Actions", "Search"), library.getCategories());
		assertEquals(List.of("Back"), library.getTags());
		assertEquals(4, count(library, null, Set.of(), Set.of(), ""));
		assertEquals(1, count(library, "places", Set.of(), Set.of(), ""));
		assertEquals(0, count(library, "place", Set.of(), Set.of(), ""));
		assertEquals(2, count(library, null, Set.of("Actions", "Search"), Set.of(), ""), "any of the categories");
		assertEquals(1, count(library, null, Set.of("Actions"), Set.of("Back"), ""), "and any of the tags");
		assertEquals(2, count(library, null, Set.of(), Set.of(), " EDIT "));
		assertEquals(1, count(library, null, Set.of(), Set.of(), "edit back"), "words in different places");
	}

	private static long count(IconLibrary library, String in, Set<String> categories, Set<String> tags, String text) {
		return library.getIcons().stream().filter(new IconFilter(in, categories, tags, text)).count();
	}

	@Test
	void readsAndSizesOthersDrawings() {
		String drawn = "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n<!-- <svg width=\"1\"> -->\n"
				+ "<!DOCTYPE svg PUBLIC \"a\" \"b\" [ <!ENTITY ns \"c>\"> ]>\n"
				+ "<svg:svg id='a>b' stroke-width=\"3\" width='24px'\n height=\"12.5\"><path width=\"7\"/>\u00e9</svg:svg>";
		assertEquals(drawn, SvgFile.text(drawn.getBytes(StandardCharsets.ISO_8859_1)));
		assertEquals("24px", SvgFile.attribute(drawn, "width"));
		assertNull(SvgFile.attribute(drawn, "viewBox"));
		String sized = SvgFile.sized(drawn, 16);
		assertTrue(sized.endsWith("<svg:svg id='a>b' stroke-width=\"3\"\n width=\"16\" height=\"16\" viewBox=\"0 0 24 12.5\">"
				+ "<path width=\"7\"/>\u00e9</svg:svg>"), sized);
		assertFalse(sized.contains("ISO-8859-1"), "it is written as UTF-8");
		assertEquals("<svg viewBox='0 0 10 10' width=\"16\" height=\"16\"/>", SvgFile.sized("<svg viewBox='0 0 10 10'/>", 16));
		assertEquals("<svg width=\"16\" height=\"16\"/>", SvgFile.sized("<svg width=\"100%\" height=\"100%\"/>", 16));
		assertFalse(SvgFile.isSvg("<html><svg/></html>"));
		assertFalse(SvgFile.isSvg("<svgs/>"));
	}

	// --- using icons

	private IconSet shop() throws IOException {
		EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
		shop.setName("shop");
		shop.setNsURI("http://example.org/shop");
		for (String name : List.of("Book", "Member")) {
			EClass eClass = EcoreFactory.eINSTANCE.createEClass();
			eClass.setName(name);
			shop.getEClassifiers().add(eClass);
		}
		if (!Files.exists(file())) {
			Files.writeString(file(), """
					<?xml version="1.0" encoding="UTF-8"?>
					<vernacular:VernacularModel xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI"
					    xmlns:vernacular="http://www.humanfactor.com/vernacular/file/1.0"
					    packageURI="http://example.org/shop"/>
					""");
		}
		return IconSet.load(List.of(shop), URI.createFileURI(file().toString()));
	}

	private Path file() {
		return folder.resolve("shop.vernacular");
	}

	private VernacularModel read() {
		return (VernacularModel) VernacularFiles.newResourceSet()
				.getResource(URI.createFileURI(file().toString()), true).getContents().getFirst();
	}

	private static IconTarget target(IconSet set, String what) {
		return set.targets().stream().filter(each -> each.what().equals(what)).findFirst().orElseThrow();
	}

	private static void use(IconSet set, String what, LibraryEntry icon) throws IOException {
		IconTarget target = target(set, what);
		set.use(target, icon.toLibraryIcon(), set.addImage(target.file(), "edit-find", icon.getSvg()));
	}

	@Test
	void usesAnIconInAnApplication() throws IOException {
		LibraryEntry find = icon(IconLibrary.open(icons), "actions/edit-find.svg");
		find.setSource("Tango");
		find.setLicense("CC0-1.0");
		IconSet set = shop();
		assertEquals(List.of("Book's icon", "Member's icon"), set.targets().stream().map(IconTarget::what).toList());
		use(set, "Book's icon", find);
		set.addDesigns();
		set.save();

		ClassIcons book = read().getIcons().getFirst();
		assertEquals("icons/edit-find.svg", book.getImage());
		assertFalse(book.getIcon().isGenerated());
		assertEquals("tango/actions/edit-find.svg", book.getIcon().getLibrary().getPath());
		assertEquals(SvgFile.sized(FIND, 16), Files.readString(folder.resolve("icons/edit-find.svg")));
		assertFalse(Files.exists(folder.resolve("icons/edit-find-disabled.svg")));
		assertEquals("""
				Icons in this folder that come from icon libraries.
				Generated by Vernacular from the model file.

				edit-find.svg
				  From: tango/actions/edit-find.svg
				  Source: Tango
				  License: CC0-1.0
				""", Files.readString(folder.resolve("icons/icon-licenses.txt")));
		IconSet again = shop();
		assertEquals(List.of(), again.check());
		assertEquals(List.of(), again.save());
		assertEquals(List.of(), again.findUnlicensed());
		assertEquals(SvgFile.sized(FIND, 16), again.draw(again.designed().getFirst().getDesign(), false));

		again.reset(again.designed().getFirst().getDesign());
		again.addDesigns();
		again.save();
		book = read().getIcons().getFirst();
		assertEquals("icons/Book.svg", book.getImage());
		assertNull(book.getIcon().getLibrary());
		assertEquals(List.of(), shop().check());
		assertTrue(Files.readString(folder.resolve("icons/icon-licenses.txt")).endsWith("\nNone now.\n"));
	}

	@Test
	void reportsWhatIsWrongWithIconsFromLibraries() throws IOException {
		LibraryEntry find = icon(IconLibrary.open(icons), "actions/edit-find.svg");
		IconSet set = shop();
		use(set, "Book's icon", find);
		use(set, "Member's icon", find);
		assertEquals(List.of("Book's icon is tango/actions/edit-find.svg from a library, whose license isn't given",
				"Member's icon is tango/actions/edit-find.svg from a library, whose license isn't given"),
				set.findUnlicensed().stream().map(IconProblem::message).toList());
		assertEquals(List.of("Member's icon looks the same as Book's icon"),
				set.findLookalikes().stream().map(IconProblem::message).toList());
		assertEquals(List.of(), set.problems());
		Files.delete(folder.resolve("icons/edit-find.svg"));
		assertEquals("Book's icon is an icon from a library, but icons/edit-find.svg isn't there; choose it in the library again",
				set.problems().getFirst());
		assertEquals(List.of(), set.findLookalikes());
	}

	@Test
	void anIconMadeFromADesignElsewhereIsOneFromALibrary() throws IOException {
		IconSet set = shop();
		set.addDesigns();
		set.save();
		IconLibrary drawn = IconLibrary.open(folder.resolve("icons"));
		use(set, "Member's icon", icon(drawn, "Book.svg"));
		assertEquals(List.of(), set.problems());
		set.save();
		assertEquals(List.of(), shop().check());
	}

	@Test
	void neverReplacesAnotherDrawing() throws IOException {
		IconSet set = shop();
		VernacularModel file = target(set, "Book's icon").file();
		assertEquals("icons/edit-find.svg", set.addImage(file, "edit-find", FIND));
		assertEquals("icons/edit-find.svg", set.addImage(file, "edit-find", FIND));
		assertEquals("icons/edit-find-2.svg", set.addImage(file, "edit-find", FIND.replace("9", "8")));
		assertEquals("icons/a-b.svg", set.addImage(file, "../a b", FIND));
		assertEquals("icons/x-disabled-icon.svg", set.addImage(file, "x-disabled", FIND));
		Files.writeString(folder.resolve("icons/y-disabled.svg"), FIND);
		assertEquals("icons/y-2.svg", set.addImage(file, "y", FIND));
	}
}
