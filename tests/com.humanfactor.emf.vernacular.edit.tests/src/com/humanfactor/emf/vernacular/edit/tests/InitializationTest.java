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

import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ItemPropertyDescriptorDecorator;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.FieldLayout;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Section;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormPage;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.FormSection;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class InitializationTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private EObject library;
	private EObject herbert;
	private EObject austen;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		austen = m.newWriter("Jane Austen");
		m.writers(library).addAll(List.of(herbert, austen));
	}

	@AfterEach
	void tearDown() {
		factory.dispose();
		itemProviders.dispose();
	}

	private InitializationForm form(EObject object, Object parent, String spec) {
		return new InitializationForm(object, parent, Initialization.parse(spec, object.eClass()), factory);
	}

	private static Field field(InitializationForm form, int page, int index) {
		return form.getPages().get(page).fields().get(index);
	}

	// --- pages

	@Test
	void parsesPagesWithAndWithoutTitles() {
		assertEquals(List.of(new Page("Book", List.of(m.bookTitle, m.bookAuthor))),
				Initialization.parse("title, author", m.book));
		assertEquals(List.of(new Page("Book", List.of(m.bookTitle)), new Page("Details", List.of(m.bookPages))),
				Initialization.parse("Book: title | Details: pages", m.book));
		assertEquals(List.of("Book (1 of 2)", "Book (2 of 2)"),
				Initialization.parse("title | pages", m.book).stream().map(Page::title).toList());
	}

	@Test
	void rejectsFeaturesThatCannotBeFilledIn() {
		assertEquals("Wizard \"title, colour\" for Book: no feature named 'colour'",
				assertThrows(IllegalArgumentException.class, () -> Initialization.parse("title, colour", m.book))
						.getMessage());
		assertTrue(assertThrows(IllegalArgumentException.class, () -> Initialization.parse("books", m.library))
				.getMessage().contains("'books' cannot be filled in"));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> Initialization.parse("title | ", m.book))
				.getMessage().endsWith("page 2 has no features"));
		assertThrows(IllegalArgumentException.class, () -> Initialization.empty().wizard(m.book, "nope"));
	}

	@Test
	void subclassesInheritPagesAndCodeWins() {
		Initialization init = Initialization.empty().wizard(m.book, "title");
		assertEquals(List.of(m.bookTitle), init.getPages(m.novel).get(0).features());
		assertTrue(init.getPages(m.writer).isEmpty(), "no pages: created as usual");
		init.wizard(m.novel, "title, genre");
		assertEquals(List.of(m.bookTitle, m.novelGenre), init.getPages(m.novel).get(0).features());
	}

	@Test
	void readsAnnotations() {
		Dynamic d = new Dynamic();
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(Initialization.WIZARD, "Options: shelf, open");
		d.box.getEAnnotations().add(annotation);
		assertEquals("Options", Initialization.fromAnnotations().getPages(d.box).get(0).title());
		assertTrue(Initialization.empty().getPages(d.box).isEmpty());
		assertEquals("Box", Initialization.fromAnnotations().wizard(d.box, "shelf, open").getPages(d.box).get(0)
				.title(), "code wins");
	}

	// --- the form

	@Test
	void textIsConvertedAndChecked() {
		EObject book = m.newBook(null);
		InitializationForm form = form(book, library, "title, pages");
		Field title = field(form, 0, 0);
		Field pages = field(form, 0, 1);
		assertEquals(Widget.TEXT, pages.getWidget());
		assertEquals("Title", title.getLabel(), "the item provider's display name");
		assertTrue(title.isRequired());
		assertEquals("Title is required.", form.getProblem());

		assertNull(title.setText("Dune"));
		assertEquals("Dune", book.eGet(m.bookTitle));
		assertEquals("Pages must be a whole number.", pages.setText("many"));
		assertEquals("Pages must be a whole number.", form.getProblem());
		assertEquals(0, book.eGet(m.bookPages), "an invalid value is not set");
		assertNull(pages.setText(" 412 "));
		assertEquals(412, book.eGet(m.bookPages));
		assertEquals("412", pages.getText());
		assertTrue(form.isComplete());

		assertNull(title.setText(""));
		assertFalse(book.eIsSet(m.bookTitle), "empty text unsets");
		assertEquals("Title is required.", form.getProblem());
	}

	@Test
	void referencesChooseAmongReachableObjects() {
		EObject book = m.newBook("Dune");
		InitializationForm form = form(book, library, "author");
		Field author = field(form, 0, 0);
		assertEquals(Widget.DROP_DOWN, author.getWidget());
		assertEquals(Arrays.asList(null, herbert, austen), author.getChoices(), "optional: none first");
		assertEquals(List.of("", "Frank Herbert", "Jane Austen"),
				author.getChoices().stream().map(form::getText).toList());
		author.setValue(austen);
		assertSame(austen, book.eGet(m.bookAuthor));
		assertEquals("Jane Austen", author.getText());
	}

	@Test
	void groupNodesAndPartitionsLeadToTheirOwnersObjects() {
		factory.dispose();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty().label(m.writer, "{name}"));
		ITreeItemContentProvider tree = (ITreeItemContentProvider) factory.adapt(library,
				ITreeItemContentProvider.class);
		Object booksGroup = List.copyOf(tree.getChildren(library)).get(1);
		InitializationForm form = form(m.newBook("Dune"), booksGroup, "author");
		assertEquals(Arrays.asList(null, herbert, austen), field(form, 0, 0).getChoices());
	}

	@Test
	void enumerationsAndCheckBoxes() {
		Dynamic d = new Dynamic();
		EObject box = EcoreUtil.create(d.box);
		InitializationForm form = new InitializationForm(box, null,
				Initialization.parse("shelf, open", d.box), null);
		Field shelf = field(form, 0, 0);
		Field open = field(form, 0, 1);
		assertEquals(Widget.DROP_DOWN, shelf.getWidget());
		assertEquals(Widget.CHECK_BOX, open.getWidget());
		assertEquals(List.of("top", "bottom"), shelf.getChoices().stream().map(form::getText).toList(),
				"required: no empty choice");
		shelf.setValue(shelf.getChoices().get(1));
		open.setValue(true);
		assertEquals("bottom", shelf.getText());
		assertEquals(Boolean.TRUE, box.eGet(d.open));
	}

	@Test
	void revertPutsBackTheOriginalValues() {
		EObject book = m.newBook("Original");
		InitializationForm form = form(book, library, "title, pages | author");
		field(form, 0, 0).setText("Changed");
		field(form, 0, 1).setText("oops");
		field(form, 1, 0).setValue(herbert);
		form.revert();
		assertEquals("Original", book.eGet(m.bookTitle));
		assertFalse(book.eIsSet(m.bookAuthor));
		assertNull(field(form, 0, 1).getError());
		FormPage second = form.getPages().get(1);
		assertNull(form.getProblem(second));
	}

	private static final class Dynamic {
		final EClass box = EcoreFactory.eINSTANCE.createEClass();
		final EAttribute shelf = EcoreFactory.eINSTANCE.createEAttribute();
		final EAttribute open = EcoreFactory.eINSTANCE.createEAttribute();

		Dynamic() {
			EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
			ePackage.setName("boxes");
			ePackage.setNsURI("http://www.humanfactor.com/vernacular/tests/boxes/" + EcoreUtil.generateUUID());
			EEnum position = EcoreFactory.eINSTANCE.createEEnum();
			position.setName("Position");
			for (String name : List.of("top", "bottom")) {
				EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
				literal.setName(name);
				literal.setValue(position.getELiterals().size());
				position.getELiterals().add(literal);
			}
			box.setName("Box");
			shelf.setName("shelf");
			shelf.setEType(position);
			shelf.setLowerBound(1);
			open.setName("open");
			open.setEType(EcorePackage.Literals.EBOOLEAN);
			box.getEStructuralFeatures().addAll(List.of(shelf, open));
			ePackage.getEClassifiers().addAll(List.of(position, box));
		}
	}

	// --- pages from categories

	private static EAnnotation category(EStructuralFeature feature, String category) {
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(ModelAnnotations.SOURCE);
		annotation.getDetails().put(ModelAnnotations.CATEGORY, category);
		feature.getEAnnotations().add(annotation);
		return annotation;
	}

	@Test
	void pagesComeFromCategoriesWithoutPagesOfTheClassesOwn() {
		List<EAnnotation> added = List.of(category(m.bookIsbn, "Catalog"), category(m.bookPages, " Catalog "),
				category(m.bookAuthor, "People"));
		try {
			Initialization init = Initialization.empty();
			List<Page> pages = init.getPages(m.newBook(null), itemProviders);
			assertEquals(List.of("Book", "Catalog", "People"), pages.stream().map(Page::title).toList(),
					"the features without a category first, then each category in model order");
			assertEquals(List.of(m.bookTitle), pages.get(0).features());
			assertEquals(List.of(m.bookIsbn, m.bookPages), pages.get(1).features());
			assertEquals(List.of(m.bookAuthor), pages.get(2).features());
			assertEquals(List.of(m.bookTitle, m.novelGenre),
					init.getPages(m.newNovel(null), itemProviders).get(0).features(), "a subclass's own features too");
			assertTrue(init.getPages(m.newWriter(null), itemProviders).isEmpty(), "no categories: created as usual");
			assertEquals(List.of("Book"), init.wizard(m.book, "title, pages").getPages(m.newBook(null), itemProviders)
					.stream().map(Page::title).toList(), "the class's own pages win");
			assertTrue(Initialization.empty().categoryPages(false).getPages(m.newBook(null), itemProviders).isEmpty());
		} finally {
			added.forEach(annotation -> ((EStructuralFeature) annotation.getEModelElement()).getEAnnotations()
					.remove(annotation));
		}
	}

	@Test
	void generatedItemProvidersGiveCategories() {
		EObject book = m.newBook(null);
		IItemPropertySource reflective = (IItemPropertySource) itemProviders.adapt(book, IItemPropertySource.class);
		class Source extends AdapterImpl implements IItemPropertySource {
			@Override
			public List<IItemPropertyDescriptor> getPropertyDescriptors(Object object) {
				return reflective.getPropertyDescriptors(object);
			}

			@Override
			public IItemPropertyDescriptor getPropertyDescriptor(Object object, Object id) {
				boolean pages = id == m.bookPages;
				return new ItemPropertyDescriptorDecorator(object, reflective.getPropertyDescriptor(object, id)) {
					@Override
					public String getCategory(Object thing) {
						return pages ? "Print" : null;
					}
				};
			}

			@Override
			public Object getEditableValue(Object object) {
				return object;
			}
		}
		IItemPropertySource source = new Source();
		AdapterFactory generated = new AdapterFactoryImpl() {
			@Override
			public boolean isFactoryForType(Object type) {
				return type == IItemPropertySource.class;
			}

			@Override
			public Object adapt(Object object, Object type) {
				return type == IItemPropertySource.class ? source : null;
			}

			@Override
			public Adapter adapt(Notifier notifier, Object type) {
				return (Adapter) adapt((Object) notifier, type);
			}
		};
		EAnnotation annotation = category(m.bookPages, "Catalog");
		try {
			List<Page> pages = Initialization.byCategory(book, generated);
			assertEquals(List.of("Book", "Print"), pages.stream().map(Page::title).toList(),
					"the item provider's category before the annotation");
			assertEquals(List.of(m.bookTitle, m.bookIsbn, m.bookAuthor), pages.get(0).features());
		} finally {
			m.bookPages.getEAnnotations().remove(annotation);
		}
	}

	// --- layouts

	@Test
	void layoutsShowAndEnableFieldsByConditions() {
		Page details = new Page("Details", List.of(
				new Section("Author", 1, List.of(FieldLayout.of(m.bookAuthor),
						FieldLayout.of(ModelPath.parse(m.book, "author.name")).withLabel("Writes as")
								.shownWhen(Condition.parse(m.book, "author")),
						FieldLayout.of(m.bookIsbn).enabledWhen(Condition.parse(m.book, "author"))), null),
				new Section("Print", 2, List.of(FieldLayout.of(m.bookPages)), Condition.parse(m.book, "isbn"))),
				null);
		Page extras = new Page("Extras", List.of(Section.of(List.of(m.bookTitle))), Condition.parse(m.book, "isbn"));
		Initialization initialization = Initialization.empty().wizard(m.book, List.of(details, extras));
		assertEquals(List.of(m.bookAuthor, m.bookIsbn, m.bookPages), initialization.getPages(m.novel).get(0).features(),
				"a subclass uses its superclass's layout; the path field has no feature");

		EObject book = EcoreUtil.create(m.book);
		InitializationForm form = new InitializationForm(book, library, initialization.getPages(m.book), factory);
		Field author = field(form, 0, 0);
		Field writesAs = field(form, 0, 1);
		Field isbn = field(form, 0, 2);
		FormSection print = form.getPages().get(0).sections().get(1);
		assertEquals("Writes as", writesAs.getLabel());
		assertNull(writesAs.getFeature());
		assertFalse(writesAs.isShown());
		assertFalse(writesAs.isEditable());
		assertFalse(isbn.isEditable());
		assertFalse(form.isShown(print));
		assertEquals(List.of("Details"), form.getShownPages().stream().map(FormPage::title).toList());
		assertTrue(form.isComplete(), "a hidden page's required title doesn't count");

		author.setValue(herbert);
		assertTrue(writesAs.isShown());
		assertEquals("Frank Herbert", writesAs.getText());
		assertTrue(isbn.isEditable());
		assertThrows(IllegalStateException.class, () -> writesAs.setValue("Paul"));

		assertNull(isbn.setText("978-0441013593"));
		assertTrue(form.isShown(print));
		assertEquals(List.of("Details", "Extras"), form.getShownPages().stream().map(FormPage::title).toList());
		assertEquals("Title is required.", form.getProblem());
	}

	@Test
	void aWidgetHintChoosesANamedEditor() {
		Page page = new Page("Book", List.of(new Section(null, 1,
				List.of(FieldLayout.of(m.bookTitle).withWidget("multiLine").withHelp("The full title"),
						FieldLayout.of(m.bookIsbn).withWidget("no such")),
				null)), null);
		InitializationForm form = new InitializationForm(EcoreUtil.create(m.book), library, List.of(page), factory);
		assertEquals(Widget.MULTI_LINE, field(form, 0, 0).getWidget());
		assertEquals("The full title", field(form, 0, 0).getDescription());
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> field(form, 0, 1).getWidget());
		assertTrue(e.getMessage().startsWith("No value editor 'no such' for isbn"), e.getMessage());
	}

	@Test
	void aSectionNeedsAColumnAndAFieldAFeatureOrAPath() {
		assertThrows(IllegalArgumentException.class, () -> new Section(null, 0, List.of(), null));
		assertThrows(IllegalArgumentException.class,
				() -> new FieldLayout(m.bookTitle, ModelPath.parse(m.book, "author.name"), null, null, null, null, null));
	}
}
