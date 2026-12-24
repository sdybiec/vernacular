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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.ReactiveCommandStack;
import com.humanfactor.emf.vernacular.edit.behavior.Reactions;
import com.humanfactor.emf.vernacular.edit.file.FileSettings;
import com.humanfactor.emf.vernacular.icons.IconHolder;
import com.humanfactor.emf.vernacular.icons.IconLibrary;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.icons.KnownPalette;
import com.humanfactor.emf.vernacular.icons.LibraryEntry;
import com.humanfactor.emf.vernacular.icons.PaletteGenerator;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.validation.ModelCheck;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationIcons;
import com.humanfactor.emf.vernacular.workbench.ApplicationPalette;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.design.Application;
import com.humanfactor.emf.vernacular.workbench.design.DesignPackage;

/** The icon designs of an open model file, of a shop's Book and Member. */
class ApplicationIconsTest {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	@TempDir
	Path folder;

	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
	private final VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
	private final ReactiveCommandStack stack = new ReactiveCommandStack();
	private AdapterFactoryEditingDomain domain;
	private Reactions reactions;
	private Application application;

	@BeforeEach
	void open() {
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("http://example.org/shop");
		eClass("Book");
		eClass("Member");
		file.setPackageURI("http://example.org/shop");
		domain = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(), stack);
		reactions = Reactions.attach(domain, ApplicationDesign.addTo(Behavior.create()));
		stack.setReactions(reactions);
		Resource resource = new ResourceImpl(URI.createFileURI(folder.resolve("shop.vernacular").toString()));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(file);
		application = ApplicationDesign.open(file, shop);
	}

	@AfterEach
	void close() {
		reactions.detach();
		Behavior.uninstall(DesignPackage.eINSTANCE);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	@Test
	void anIconFromALibraryIsOneChangeThatResettingGivesUp() throws Exception {
		Path library = Files.createDirectories(folder.resolve("tango"));
		Files.writeString(library.resolve("find.svg"), "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 9 9\"/>");
		Files.writeString(library.resolve("text.svg"), "no drawing");
		List<LibraryEntry> entries = IconLibrary.open(library).getIcons();
		generate();
		IconTarget target = ApplicationIcons.of(application).targets().getFirst();
		assertEquals("Book's icon", target.what());
		assertThrows(IOException.class, () -> ApplicationIcons.use(application, target, entries.get(1)));
		stack.execute(ApplicationIcons.use(application, target, entries.get(0)));
		assertEquals("icons/find.svg", icons("Book").getImage());
		assertFalse(icons("Book").getIcon().isGenerated());
		assertEquals(List.of("Book's icon is tango/find.svg from a library, whose license isn't given"),
				check().stream().map(RuleDiagnostic::getMessage).toList());
		stack.undo();
		assertEquals("icons/Book.svg", icons("Book").getImage());
		assertTrue(icons("Book").getIcon().isGenerated());
		stack.redo();
		assertTrue(ApplicationIcons.canReset(icons("Book").getIcon()));
		stack.execute(ApplicationIcons.reset(application, icons("Book").getIcon()));
		assertEquals("icons/Book.svg", icons("Book").getImage());
		assertNull(icons("Book").getIcon().getLibrary());
		assertTrue(icons("Book").getIcon().isGenerated());
		assertEquals(List.of(), check());
	}

	private void generate() {
		stack.execute(ApplicationIcons.generate(application));
	}

	private ClassIcons icons(String name) {
		return file.getIcons().stream().filter(each -> name.equals(each.getName())).findFirst().orElseThrow();
	}

	private List<RuleDiagnostic> check(RuleDiagnostic... settings) {
		ModelCheck check = ApplicationIcons.check(root -> List.of(settings));
		return check.check(file);
	}

	@Test
	void generatingIsOneChange() {
		generate();
		assertEquals(List.of("Book", "Member"), file.getIcons().stream().map(ClassIcons::getName).toList());
		assertEquals("icons/Book.svg", icons("Book").getImage());
		assertTrue(icons("Book").getIcon().isGenerated());
		assertFalse(file.getPalette().getColors().isEmpty());
		assertFalse(Files.exists(folder.resolve("icons")), "nothing is written until the file is saved");

		VernacularModel generated = EcoreUtil.copy(file);
		stack.undo();
		assertTrue(file.getIcons().isEmpty());
		assertNull(file.getPalette());
		stack.redo();
		assertTrue(EcoreUtil.equals(generated, file));
	}

	@Test
	void thereIsNothingToGenerateTwice() {
		generate();
		assertFalse(ApplicationIcons.generate(application).canExecute());
		eClass("Loan");
		assertTrue(ApplicationIcons.generate(application).canExecute());
	}

	@Test
	void aChangedDesignCanBeGeneratedAgain() {
		generate();
		IconDesign design = icons("Book").getIcon();
		String fill = design.getShape().getFill();
		assertFalse(ApplicationIcons.canReset(design), "it is as generated");
		stack.execute(SetCommand.create(domain, design.getShape(), P.getShapeDesign_Fill(), "#123456"));
		assertTrue(ApplicationIcons.canReset(design));
		assertFalse(ApplicationIcons.generate(application).canExecute(), "it is left alone");

		Command reset = ApplicationIcons.reset(application, design);
		stack.execute(reset);
		assertEquals("Reset Icon", stack.getUndoCommand().getLabel());
		assertEquals(fill, icons("Book").getIcon().getShape().getFill());
		assertTrue(icons("Book").getIcon().isGenerated());
		stack.undo();
		assertEquals("#123456", icons("Book").getIcon().getShape().getFill());
		assertFalse(icons("Book").getIcon().isGenerated());
	}

	@Test
	void aNewDesignGetsAnImage() {
		ClassIcons book = VernacularFactory.eINSTANCE.createClassIcons();
		book.setName("Book");
		file.getIcons().add(book);
		IconDesign design = VernacularFactory.eINSTANCE.createIconDesign();
		stack.execute(SetCommand.create(domain, book, P.getClassIcons_Icon(), design));
		assertEquals("icons/Book.svg", book.getImage());
		stack.undo();
		assertNull(book.getImage(), "undone with it");

		book.setImage("drawn.svg");
		stack.execute(SetCommand.create(domain, book, P.getClassIcons_Icon(), design));
		assertEquals("drawn.svg", book.getImage(), "one that is there stays");
	}

	@Test
	void anImageThatSavingWillMakeIsNoProblem() {
		generate();
		ClassIcons book = icons("Book");
		RuleDiagnostic missing = missing(book, P.getClassIcons_Image());
		RuleDiagnostic other = missing(book, P.getClassEntry_Name());
		assertEquals(List.of(other), check(missing, other));
		stack.execute(SetCommand.create(domain, book, P.getClassIcons_Icon(), null));
		assertEquals(List.of(missing), check(missing), "nothing will make it now");
	}

	private static RuleDiagnostic missing(ClassIcons entry, EStructuralFeature feature) {
		return new RuleDiagnostic(Diagnostic.ERROR, "test", "missing", entry, feature);
	}

	@Test
	void reportsADesignThatCannotBeDrawn() {
		generate();
		assertEquals(List.of(), check());
		IconDesign design = icons("Book").getIcon();
		stack.execute(SetCommand.create(domain, design.getShape(), P.getShapeDesign_Fill(), "tael"));
		List<RuleDiagnostic> problems = check();
		assertEquals(List.of("Book's icon colors its shape tael, which is neither in the palette nor a color such as #1b9e77"),
				problems.stream().map(RuleDiagnostic::getMessage).toList());
		assertEquals(design, problems.getFirst().getObject());
		assertEquals(Diagnostic.WARNING, problems.getFirst().getSeverity());
	}

	@Test
	void warnsOfIconsThatLookAlike() {
		generate();
		assertEquals(List.of(), check());
		IconDesign member = icons("Member").getIcon();
		stack.execute(SetCommand.create(domain, member.getFigure(), P.getFigureDesign_Text(), "B"));
		assertEquals(List.of("Member's icon differs only in color, not in grays, from Book's icon"),
				check().stream().map(RuleDiagnostic::getMessage).toList());
		stack.execute(SetCommand.create(domain, member.getShape(), P.getShapeDesign_Fill(), fill("Book")));
		stack.execute(SetCommand.create(domain, member.getShape(), P.getShapeDesign_Tint(), icons("Book").getIcon().getShape().getTint()));
		assertEquals(List.of("Member's icon looks the same as Book's icon"),
				check().stream().map(RuleDiagnostic::getMessage).toList());
	}

	private PaletteColor color(String name) {
		return ApplicationPalette.colors(application).stream().filter(each -> name.equals(each.getName())).findFirst()
				.orElseThrow(() -> new AssertionError(name));
	}

	private String fill(String name) {
		return icons(name).getIcon().getShape().getFill();
	}

	@Test
	void designsFollowAColorsNewName() {
		generate();
		String before = fill("Book");
		stack.execute(SetCommand.create(domain, icons("Member").getIcon().getShape(), P.getShapeDesign_Stroke(), before));
		assertFalse(icons("Member").getIcon().isGenerated());
		assertEquals(List.of("Book's icon", "Member's icon"),
				ApplicationPalette.uses(application, before).stream().map(IconHolder::what).toList());

		stack.execute(SetCommand.create(domain, color(before), P.getPaletteColor_Name(), "sea"));
		assertEquals("sea", fill("Book"));
		assertEquals("sea", icons("Member").getIcon().getShape().getStroke());
		assertTrue(icons("Book").getIcon().isGenerated(), "still as generated");
		assertFalse(ApplicationIcons.generate(application).canExecute());
		assertEquals(List.of(), check());
		stack.undo();
		assertEquals(before, fill("Book"));
		assertEquals(before, icons("Member").getIcon().getShape().getStroke());

		stack.execute(SetCommand.create(domain, color(before), P.getPaletteColor_Name(), "orange"));
		assertEquals(before, fill("Book"), "there is another orange");
	}

	@Test
	void generatesAPalette() {
		generate();
		stack.execute(SetCommand.create(domain, icons("Member").getIcon(), P.getIconDesign_Margin(), 10.0));
		VernacularModel start = EcoreUtil.copy(file);
		PaletteColor kept = color(fill("Member"));
		String value = kept.getValue(), book = color(fill("Book")).getValue();
		stack.execute(ApplicationPalette.generate(application, PaletteGenerator.VIBRANT, Set.of(kept), 5, new Random(3)));
		assertEquals("Generate Palette", stack.getUndoCommand().getLabel());
		assertEquals(5, ApplicationPalette.colors(application).size());
		assertEquals(value, kept.getValue());
		assertSame(kept, color(fill("Member")));
		assertNotEquals(book, color(fill("Book")).getValue(), "another color, by its new name");
		assertTrue(icons("Book").getIcon().isGenerated());
		assertFalse(icons("Member").getIcon().isGenerated());
		assertEquals(10.0, icons("Member").getIcon().getMargin());
		assertEquals(5, ApplicationPalette.colors(application).stream().map(PaletteColor::getName).distinct().count());
		assertFalse(ApplicationIcons.generate(application).canExecute(), "the generated designs are current");
		assertEquals(List.of(), check());
		stack.undo();
		assertTrue(EcoreUtil.equals(start, file));

		stack.execute(ApplicationPalette.generate(application, PaletteGenerator.SPECTRUM,
				Set.copyOf(ApplicationPalette.colors(application)), 2, new Random(3)));
		assertTrue(EcoreUtil.equals(start, file), "all are kept");
	}

	@Test
	void usesAKnownPalette() {
		stack.execute(ApplicationPalette.use(application, KnownPalette.SET1, Set.of()));
		assertEquals(List.of("red", "blue", "green", "purple", "orange", "yellow", "brown", "pink", "gray"),
				ApplicationPalette.colors(application).stream().map(PaletteColor::getName).toList());
		assertTrue(file.getIcons().isEmpty(), "only generating icons adds designs");
		assertFalse(ApplicationPalette.use(application, KnownPalette.SET1, Set.of()).canExecute());
		generate();
		assertEquals(List.of("red", "blue"), List.of(fill("Book"), fill("Member")));
		stack.execute(SetCommand.create(domain, icons("Member").getIcon(), P.getIconDesign_Margin(), 10.0));
		// Dark2 has an orange too, and Set1's green moves from the third place to the fifth.
		stack.execute(ApplicationPalette.use(application, KnownPalette.DARK2, Set.of(color("orange"))));
		assertEquals(List.of("teal", "orange2", "purple", "pink", "orange", "yellow", "brown", "gray"),
				ApplicationPalette.colors(application).stream().map(PaletteColor::getName).toList());
		assertEquals("#ff7f00", color("orange").getValue());
		assertEquals(List.of("teal", "orange2"), List.of(fill("Book"), fill("Member")));
	}

	@Test
	void thePreviewShowsDesignsAsTheyAreNow() throws Exception {
		generate();
		ApplicationPreview preview = new ApplicationPreview(shop);
		Path drawn;
		try {
			assertEquals(List.of(), preview.apply(Map.of(shop, file)));
			drawn = image(preview);
			assertTrue(Files.readString(drawn).contains("<svg"));
			assertTrue(Files.exists(drawn.resolveSibling(drawn.getFileName().toString().replace(".svg", "-disabled.svg"))));
			assertEquals("icons/Book.svg", icons("Book").getImage(), "the file being edited is as it was");

			stack.execute(SetCommand.create(domain, icons("Book").getIcon().getShape(), P.getShapeDesign_Fill(), "#123456"));
			assertEquals(List.of(), preview.apply(Map.of(shop, file)));
			assertNotEquals(drawn, image(preview), "another file, since images are cached by name");
			stack.undo();
			preview.apply(Map.of(shop, file));
			assertEquals(drawn, image(preview));
		} finally {
			preview.dispose();
		}
		assertFalse(Files.exists(drawn.getParent()), "it leaves nothing behind");
	}

	private Path image(ApplicationPreview preview) {
		EPackage copy = preview.getCopy(shop);
		URI image = (URI) FileSettings.of(copy).getImage((EClass) copy.getEClassifier("Book"));
		return Path.of(image.toFileString());
	}
}
