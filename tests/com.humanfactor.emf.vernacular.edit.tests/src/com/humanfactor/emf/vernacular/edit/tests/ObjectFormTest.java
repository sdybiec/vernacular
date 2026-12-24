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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.FieldLayout;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Section;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class ObjectFormTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private BasicCommandStack stack;
	private AdapterFactoryEditingDomain domain;
	private Resource resource;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private ObjectForm form;

	@BeforeEach
	void setUp() {
		setUp(Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
	}

	private void setUp(Presentation presentation) {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, presentation);
		stack = new BasicCommandStack();
		Map<Resource, Boolean> readOnly = new HashMap<>();
		domain = new AdapterFactoryEditingDomain(factory, stack, readOnly);
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		m.writers(library).add(herbert);
		dune = m.newBook("Dune");
		dune.eSet(m.bookAuthor, herbert);
		m.books(library).add(dune);
		resource = new ResourceImpl(URI.createURI("memory:/library.xmi"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(library);
	}

	@AfterEach
	void tearDown() {
		if (form != null) {
			form.dispose();
		}
		factory.dispose();
		itemProviders.dispose();
	}

	private ObjectForm form(List<Page> pages) {
		form = new ObjectForm(dune, domain, pages, factory);
		return form;
	}

	private ObjectForm form() {
		return form(List.of(new Page("Book", List.of(m.bookTitle, m.bookPages, m.bookAuthor))));
	}

	@Test
	void withoutALayoutAnObjectHasOnePageOfEveryFeatureAUserFillsIn() {
		form = ObjectForm.of(dune, domain, Initialization.empty(), factory);
		assertEquals(1, form.getPages().size());
		assertEquals("Book", form.getPages().get(0).title());
		assertNotNull(form.getField(m.bookTitle));
		assertNotNull(form.getField(m.bookPages));
	}

	@Test
	void aLayoutForNewObjectsIsUsedForExistingOnes() {
		Initialization initialization = Initialization.empty();
		initialization.wizard(m.book, List.of(new Page("Basics", List.of(m.bookTitle)),
				new Page("Details", List.of(m.bookIsbn))));
		form = ObjectForm.of(dune, domain, initialization, factory);
		assertEquals(List.of("Basics", "Details"), form.getPages().stream().map(p -> p.title()).toList());
	}

	@Test
	void aSeparateFormLayoutWinsOverTheWizardsAndIsInherited() {
		Initialization initialization = Initialization.empty();
		initialization.wizard(m.book, List.of(new Page("New book", List.of(m.bookTitle))));
		initialization.form(m.book, List.of(new Page("Book", List.of(m.bookTitle, m.bookIsbn))));
		form = ObjectForm.of(dune, domain, initialization, factory);
		assertEquals(List.of("Book"), form.getPages().stream().map(p -> p.title()).toList());
		form.dispose();

		EObject foundation = m.newNovel("Foundation");
		m.books(library).add(foundation);
		form = ObjectForm.of(foundation, domain, initialization, factory);
		assertEquals(List.of("Book"), form.getPages().stream().map(p -> p.title()).toList(), "inherited");
		form.dispose();

		initialization.wizard(m.novel, List.of(new Page("New novel", List.of(m.bookTitle, m.novelGenre))));
		form = ObjectForm.of(foundation, domain, initialization, factory);
		assertEquals(List.of("New novel"), form.getPages().stream().map(p -> p.title()).toList(),
				"a subclass's own wizard comes before its superclass's form");
	}

	@Test
	void aFormLayoutCanBeWrittenInTheAnnotationsSyntax() {
		Initialization initialization = Initialization.empty().form(m.book, "Basics: title | More: pages, isbn");
		form = ObjectForm.of(dune, domain, initialization, factory);
		assertEquals(List.of("Basics", "More"), form.getPages().stream().map(p -> p.title()).toList());
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> Initialization.empty().form(m.book, "title, colour"));
		assertTrue(e.getMessage().startsWith("Form \"title, colour\" for Book"), e.getMessage());
	}

	@Test
	void fieldsShowTheObjectAsItStands() {
		form();
		assertEquals("Dune", form.getField(m.bookTitle).getText());
		assertEquals("Frank Herbert", form.getField(m.bookAuthor).getText());
	}

	@Test
	void eachChangeIsOneCommandThatUndoTakesBack() {
		form();
		assertNull(form.getField(m.bookTitle).setText("Dune Messiah"));
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		assertTrue(stack.canUndo());
		stack.undo();
		assertEquals("Dune", dune.eGet(m.bookTitle));
		assertEquals("Dune", form.getField(m.bookTitle).getText());
		assertFalse(stack.canUndo());
	}

	@Test
	void emptyTextUnsetsTheValueWithACommand() {
		form();
		dune.eSet(m.bookPages, 412);
		assertNull(form.getField(m.bookPages).setText(""));
		assertFalse(dune.eIsSet(m.bookPages));
		stack.undo();
		assertEquals(412, dune.eGet(m.bookPages));
	}

	@Test
	void settingTheSameValueAddsNothingToTheStack() {
		form();
		assertNull(form.getField(m.bookTitle).setText("Dune"));
		assertFalse(stack.canUndo());
	}

	@Test
	void textThatCantBeConvertedChangesNothing() {
		form();
		Field pages = form.getField(m.bookPages);
		assertNotNull(pages.setText("many"));
		assertFalse(dune.eIsSet(m.bookPages));
		assertFalse(stack.canUndo());
		assertEquals(pages.getError(), form.getProblem(pages));
	}

	@Test
	void aChangeElsewhereNotifiesAndForgetsTheFieldsProblem() {
		form();
		AtomicInteger changes = new AtomicInteger();
		form.addChangeListener(changes::incrementAndGet);
		Field pages = form.getField(m.bookPages);
		pages.setText("many");
		assertNotNull(pages.getError());
		stack.execute(SetCommand.create(domain, dune, m.bookPages, 300));
		assertTrue(changes.get() > 0);
		assertNull(pages.getError());
		assertEquals(300, pages.getValue());
	}

	@Test
	void conditionsAreCheckedAgainstTheObjectAsItStands() {
		Page details = new Page("Details", List.of(Section.of(List.of(m.bookIsbn))),
				book -> book.eIsSet(m.bookPages));
		form(List.of(new Page("Book", List.of(m.bookTitle, m.bookPages)), details));
		assertEquals(1, form.getShownPages().size());
		form.getField(m.bookPages).setText("412");
		assertEquals(2, form.getShownPages().size());
		stack.undo();
		assertEquals(1, form.getShownPages().size());
	}

	@Test
	void aReadOnlyResourceDisablesEveryField() {
		form();
		assertTrue(form.getField(m.bookTitle).isEditable());
		domain.getResourceToReadOnlyMap().put(resource, true);
		assertFalse(form.getField(m.bookTitle).isEditable());
		assertFalse(form.getField(m.bookPages).isEditable());
	}

	@Test
	void aReadOnlyPresentationDisablesItsField() {
		tearDown();
		setUp(Presentation.empty().label(m.book, "{title}").readOnlyWhen(m.bookTitle, "pages"));
		form();
		assertTrue(form.getField(m.bookTitle).isEditable());
		dune.eSet(m.bookPages, 10);
		assertFalse(form.getField(m.bookTitle).isEditable());
		assertTrue(form.getField(m.bookPages).isEditable());
	}

	@Test
	void pathFieldsCantBeEdited() {
		ModelPath authorName = ModelPath.parse(m.book, "author.name");
		form(List.of(new Page("Book", List.of(new Section("", 1,
				List.of(FieldLayout.of(m.bookTitle), FieldLayout.of(authorName)), null)), null)));
		Field name = form.getFields().get(1);
		assertEquals("Frank Herbert", name.getText());
		assertFalse(name.isEditable());
		herbert.eSet(m.writerName, "F. Herbert");
		assertEquals("F. Herbert", name.getText());
	}

	@Test
	void problemsComeFromTheGivenSource() {
		form();
		form.setProblems((object, feature) -> feature == m.bookTitle ? "Title is too short" : null);
		assertEquals("Title is too short", form.getProblem(form.getField(m.bookTitle)));
		assertNull(form.getProblem(form.getField(m.bookPages)));
	}

	@Test
	void disposingStopsListening() {
		form();
		AtomicInteger changes = new AtomicInteger();
		form.addChangeListener(changes::incrementAndGet);
		form.dispose();
		dune.eSet(m.bookTitle, "Children of Dune");
		stack.execute(SetCommand.create(domain, dune, m.bookPages, 3));
		assertEquals(0, changes.get());
		assertTrue(form.isDisposed());
		assertNotNull(form.getField(m.bookTitle).setText("Other"));
		assertEquals("Children of Dune", dune.eGet(m.bookTitle));
	}
}
