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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.model.Field;
import com.humanfactor.emf.vernacular.model.VernacularFactory;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.provider.VernacularItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.workbench.ApplicationDesign;
import com.humanfactor.emf.vernacular.workbench.ApplicationPreview;
import com.humanfactor.emf.vernacular.workbench.FormDesign;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Item;
import com.humanfactor.emf.vernacular.workbench.FormDesign.Kind;
import com.humanfactor.emf.vernacular.workbench.design.Application;

/** Arranging the pages of a shop's Book, an Article, in its model file. */
class FormDesignTest {

	private final EPackage shop = EcoreFactory.eINSTANCE.createEPackage();
	private final EClass article = eClass("Article", "title", "price");
	private final EClass book = eClass("Book", "isbn", "pages");
	private final VernacularModel file = VernacularFactory.eINSTANCE.createVernacularModel();
	private final BasicCommandStack stack = new BasicCommandStack();
	private Application application;

	private EClass eClass(String name, String... attributes) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		for (String attribute : attributes) {
			var feature = EcoreFactory.eINSTANCE.createEAttribute();
			feature.setName(attribute);
			feature.setEType(EcorePackage.Literals.ESTRING);
			eClass.getEStructuralFeatures().add(feature);
		}
		shop.getEClassifiers().add(eClass);
		return eClass;
	}

	@BeforeEach
	void open() {
		shop.setName("shop");
		shop.setNsPrefix("shop");
		shop.setNsURI("http://example.org/shop");
		book.getESuperTypes().add(article);
		EReference chapters = EcoreFactory.eINSTANCE.createEReference();
		chapters.setName("extras");
		chapters.setEType(article);
		chapters.setContainment(true);
		chapters.setUpperBound(-1);
		book.getEStructuralFeatures().add(chapters);
		EReference related = EcoreFactory.eINSTANCE.createEReference();
		related.setName("related");
		related.setEType(article);
		related.setUpperBound(-1);
		book.getEStructuralFeatures().add(related);
		file.setPackageURI("http://example.org/shop");
		var domain = new AdapterFactoryEditingDomain(new VernacularItemProviderAdapterFactory(), stack);
		Resource resource = new ResourceImpl(URI.createURI("shop.vernacular"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(file);
		application = ApplicationDesign.open(file, shop);
	}

	@AfterEach
	void close() {
		ApplicationDesign.close(file);
	}

	private FormDesign form() {
		return new FormDesign(application, book, Kind.FORM);
	}

	private FormDesign wizard() {
		return new FormDesign(application, book, Kind.WIZARD);
	}

	/** Pages in braces with their title, sections in brackets, and fields by name, marked ' if they have settings. */
	private static String text(FormDesign design) {
		return design.getPages().stream().map(FormDesignTest::text).collect(Collectors.joining(" "));
	}

	private static String text(Item item) {
		if (item.isField()) {
			return item.getFeature() + (item.isListed() ? "" : "'");
		}
		String title = (String) item.setting().eGet(item.setting().eClass().getEStructuralFeature("title"));
		String children = FormDesign.getChildren(item).stream().map(FormDesignTest::text).collect(Collectors.joining(" "));
		String all = (title == null ? "" : title + ": ") + children;
		return item.isPage() ? "{" + all + "}" : "[" + all + "]";
	}

	private Item execute(Command command) {
		assertTrue(command.canExecute());
		stack.execute(command);
		return command.getResult().isEmpty() ? null : (Item) command.getResult().iterator().next();
	}

	private static Item field(FormDesign design, String feature) {
		return design.getFields().stream().filter(each -> feature.equals(each.getFeature())).findFirst().orElseThrow();
	}

	/** Undoes the last command, does it again, and checks that each time the file is as it was. */
	private void undoes(String before) {
		String after = text(form());
		EObject changed = EcoreUtil.copy(file);
		stack.undo();
		assertEquals(before, text(form()));
		stack.redo();
		assertEquals(after, text(form()));
		assertTrue(EcoreUtil.equals(changed, file));
	}

	@Test
	void aClassWithoutPagesShowsThoseMadeFromTheModel() {
		FormDesign design = form();
		assertEquals("{title price isbn pages related}", text(design));
		assertFalse(design.isWritten());
		assertFalse(design.isShared());
		assertEquals(List.of(), design.getUnplaced(), "what is contained is no field");
		assertFalse(design.canReset());
		assertEquals("", text(wizard()), "new objects are created at once");
		assertEquals(List.of("title", "price", "isbn", "pages"),
				wizard().getUnplaced().stream().map(each -> each.getName()).toList(), "a wizard takes single values");
	}

	@Test
	void theFirstChangeWritesThePages() {
		FormDesign design = form();
		Item moved = execute(design.shift(field(design, "isbn"), true, false));
		assertEquals("isbn", moved.getFeature());
		assertEquals("{title isbn price pages related}", text(form()));
		assertTrue(form().isWritten());
		assertEquals(List.of("Book"), file.getForms().stream().map(each -> each.getName()).toList());
		assertEquals(1, file.getForms().get(0).getForm().size());
		undoes("{title price isbn pages related}");
		stack.undo();
		assertEquals(0, file.getForms().size());
		assertFalse(stack.canUndo(), "one command");
	}

	@Test
	void aListStaysAListUntilItCannotSayIt() {
		FormDesign design = form();
		execute(design.move(field(design, "title"), field(design, "isbn"), false));
		assertEquals("{price isbn title pages related}", text(form()));
		design = form();
		execute(design.move(field(design, "pages"), field(design, "price"), false));
		assertEquals("{price pages isbn title related}", text(form()));

		design = form();
		Item customized = execute(design.customize(field(design, "isbn"), false));
		assertEquals("isbn", ((Field) customized.setting()).getFeature());
		assertEquals("{[price' pages' isbn' title' related']}", text(form()));
		assertTrue(form().isCustomized(customized));
		assertFalse(form().customize(customized, false).canExecute());
		undoes("{price pages isbn title related}");
	}

	@Test
	void sectionsAndPagesAreAddedAndFilled() {
		Item page = execute(form().newPage(null, false));
		assertEquals("{title price isbn pages related} {New Page: }", text(form()));
		FormDesign design = form();
		execute(design.move(field(design, "pages"), page, false));
		assertEquals("{title price isbn related} {New Page: pages}", text(form()), "a page lists what it can");
		design = form();
		Item section = execute(design.newSection(field(design, "isbn"), false));
		design = form();
		execute(design.move(field(design, "isbn"), section, false));
		design = form();
		execute(design.move(field(design, "price"), field(design, "isbn"), false));
		assertEquals("{title related [New Section: isbn' price']} {New Page: pages}", text(form()));

		design = form();
		execute(design.move(field(design, "isbn"), page, false));
		assertEquals("{title related [New Section: price']} {New Page: pages isbn}", text(form()));
		design = form();
		((Field) field(design, "price").setting()).setLabel("Cost");
		execute(design.move(field(design, "price"), field(design, "pages"), false));
		assertEquals("{title related [New Section: ]} {New Page: [pages' price' isbn']}", text(form()),
				"a list can't say a label");

		design = form();
		execute(design.move(section, page, false));
		design = form();
		execute(design.move(design.getPages().get(0), page, false));
		assertEquals("{New Page: [pages' price' isbn'] [New Section: ]} {title related}", text(form()));
	}

	@Test
	void movesWhereItMakesSense() {
		Item page = execute(form().newPage(null, false));
		Item section = execute(form().newSection(page, false));
		FormDesign design = form();
		assertFalse(design.canMove(page, section), "into itself");
		assertFalse(design.canMove(section, section));
		assertFalse(design.canShift(field(design, "title"), true));
		assertFalse(design.canShift(field(design, "related"), false));
		assertTrue(design.canShift(page, true));
		assertFalse(design.canShift(page, false));
		assertFalse(design.move(new Item(VernacularFactory.eINSTANCE.createField()), page, false).canExecute());
	}

	@Test
	void whatIsDroppedGoesBeforeOrAfter() {
		FormDesign design = form();
		assertFalse(design.canDrop(field(design, "price"), field(design, "title"), false), "it is there already");
		assertFalse(design.canDrop(field(design, "price"), field(design, "isbn"), true));
		assertFalse(design.canDrop(field(design, "related"), design.getPages().get(0), false), "it is the last");
		assertTrue(design.canDrop(field(design, "price"), field(design, "title"), true));
		execute(design.move(field(design, "pages"), field(design, "title"), true, false));
		assertEquals("{pages title price isbn related}", text(form()));

		Item section = execute(form().newSection(form().getPages().get(0), false));
		Item other = execute(form().newSection(section, false));
		execute(form().delete(field(form(), "isbn"), false));
		execute(form().place(book.getEStructuralFeature("isbn"), other, false));
		design = form();
		assertEquals(section, FormDesign.targetOf(other, section));
		assertEquals(other, FormDesign.targetOf(section, field(design, "isbn")), "sections go beside sections");
		assertTrue(FormDesign.isBeside(other, section));
		execute(design.move(other, section, true, false));
		design = form();
		execute(design.move(field(design, "title"), field(design, "isbn"), true, false));
		assertEquals("{pages price related [New Section: title' isbn'] [New Section: ]}", text(form()));

		Item page = execute(form().newPage(null, false));
		design = form();
		assertEquals(design.getPages().get(0), FormDesign.targetOf(page, field(design, "isbn")));
		execute(design.move(page, design.getPages().get(0), true, false));
		assertEquals("New Page", ((com.humanfactor.emf.vernacular.model.WizardPage) form().getPages().get(0).setting()).getTitle());
		undoes("{pages price related [New Section: title' isbn'] [New Section: ]} {New Page: }");
		assertFalse(form().canDrop(book.getEStructuralFeature("extras"), page, false), "it is no field");
	}

	@Test
	void whatIsDeletedCanBePlacedAgain() {
		FormDesign design = form();
		execute(design.delete(field(design, "price"), false));
		assertEquals(List.of("price"), form().getUnplaced().stream().map(each -> each.getName()).toList());
		design = form();
		Item placed = execute(design.place(design.getUnplaced().get(0), field(design, "title"), false));
		assertEquals("price", placed.getFeature());
		assertEquals("{title price isbn pages related}", text(form()));

		execute(form().delete(form().getPages().get(0), false));
		assertEquals(0, file.getForms().size(), "nothing is left to say");
		assertEquals("{title price isbn pages related}", text(form()));
	}

	@Test
	void aWizardStartsWithItsFirstField() {
		assertFalse(wizard().place(book.getEStructuralFeature("related"), null, false).canExecute(), "it has many values");
		execute(wizard().place(article.getEStructuralFeature("title"), null, false));
		assertEquals("{title}", text(wizard()));
		assertEquals("{title}", text(form()), "a form without pages shows the wizard's");
		assertTrue(form().isShared());
		assertSame(Kind.WIZARD, form().getOwnerKind());
	}

	@Test
	void inheritedPagesAreChangedThereOrCopied() {
		FormDesign base = new FormDesign(application, article, Kind.FORM);
		execute(base.delete(field(base, "price"), false));
		FormDesign design = form();
		assertTrue(design.isShared());
		assertTrue(design.canChangeShared());
		assertSame(article, design.getOwner());
		assertEquals("{title}", text(design));

		execute(design.place(article.getEStructuralFeature("price"), null, true));
		assertEquals("{title price}", text(new FormDesign(application, article, Kind.FORM)));
		assertTrue(form().isShared());

		design = form();
		execute(design.shift(field(design, "price"), true, false));
		assertEquals("{price title}", text(form()));
		assertFalse(form().isShared());
		assertEquals("{title price}", text(new FormDesign(application, article, Kind.FORM)));

		execute(form().reset());
		assertEquals("{title price}", text(form()));
		assertTrue(form().isShared());
		assertEquals(List.of("Article"), file.getForms().stream().map(each -> each.getName()).toList());
	}

	@Test
	void aFormGetsPagesApartFromItsWizards() {
		execute(wizard().place(article.getEStructuralFeature("title"), null, false));
		FormDesign design = form();
		execute(design.customize(design.getPages().get(0), false));
		execute(form().place(book.getEStructuralFeature("related"), null, false));
		assertEquals("{title related}", text(form()));
		assertEquals("{title}", text(wizard()));
	}

	@Test
	void pagesInAnnotationsAreWrittenToTheFile() {
		EcoreUtil.setAnnotation(book, Presentation.SOURCE, Initialization.FORM, "Main: title | More: isbn, pages");
		FormDesign design = form();
		assertEquals("{Main: title} {More: isbn pages}", text(design));
		assertFalse(design.isWritten());
		execute(design.shift(design.getPages().get(1), true, false));
		assertEquals("{More: isbn pages} {Main: title}", text(form()));

		stack.undo();
		EcoreUtil.setAnnotation(book, Presentation.SOURCE, Initialization.FORM, "Main: nothing");
		assertTrue(form().getMistake().contains("no feature named 'nothing'"), form().getMistake());
		assertEquals(List.of(), form().getPages());
	}

	@Test
	void positionsFindAnItemInPagesMadeAgain() {
		FormDesign design = form();
		Item isbn = field(design, "isbn");
		assertEquals(List.of(0, 2), design.pathOf(isbn));
		assertEquals("isbn", form().at(design.pathOf(isbn)).getFeature());
		assertEquals(form().getPages().size(), 1);
		assertTrue(form().at(List.of(0, 9)).isPage(), "as near as there is");
		assertNull(form().at(List.of(3)));
	}

	@Test
	void whatThePreviewDrawsLeadsBackToTheFile() {
		FormDesign design = form();
		Item customized = execute(design.customize(field(design, "isbn"), false));
		Field nonsense = VernacularFactory.eINSTANCE.createField();
		nonsense.setFeature("nothing");
		((com.humanfactor.emf.vernacular.model.Section) customized.setting().eContainer()).getFields().add(0, nonsense);
		ApplicationPreview preview = new ApplicationPreview(shop);
		try {
			assertEquals(1, preview.apply(application).size());
			EClass shown = (EClass) preview.getCopy(shop).getEClassifier("Book");
			EObject object = EcoreUtil.create(shown);
			Page page = Initialization.fromAnnotations().getFormPages(shown, object, null).get(0);
			assertSame(file.getForms().get(0).getForm().get(0), preview.getOriginal(page.setting()));
			var fields = page.sections().get(0).fields();
			assertEquals(5, fields.size(), "the mistake is left out");
			assertSame(customized.setting(), preview.getOriginal(fields.get(2).setting()));
			assertNotNull(preview.getOriginal(page.sections().get(0).setting()));
			assertEquals(new Page(page.title(), page.sections(), page.condition()), page, "where it is from isn't what it says");
		} finally {
			preview.dispose();
		}
	}
}
