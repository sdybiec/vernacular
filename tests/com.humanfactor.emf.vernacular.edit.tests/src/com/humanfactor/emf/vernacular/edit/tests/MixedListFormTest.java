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

import static com.humanfactor.emf.vernacular.validation.tests.ReadingModel.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.validation.tests.ReadingModel;

/**
 * A feature map named on a form: its lists' values in their one order. The
 * browser's mixed list test checks the same on the same reading list.
 */
class MixedListFormTest {

	private final ReadingModel m = new ReadingModel();
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private Presentation presentation;
	private BasicCommandStack stack;
	private AdapterFactoryEditingDomain domain;
	private ObjectForm form;
	private Field field;

	@BeforeEach
	void setUp() {
		presentation = Presentation.empty().label(m.work, "{title}");
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, presentation);
		stack = new BasicCommandStack();
		domain = new AdapterFactoryEditingDomain(factory, stack, new HashMap<>());
		Resource resource = new ResourceImpl(URI.createURI("memory:/shelf.xmi"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(m.root);
		form = ObjectForm.of(m.list, domain, Initialization.empty().form(m.readingList, "title, items"), factory);
		field = form.getField(m.items);
	}

	@AfterEach
	void tearDown() {
		form.dispose();
		Behavior.uninstall(m.ePackage);
		factory.dispose();
		itemProviders.dispose();
	}

	@Test
	void aFormShowsAMixedListOnlyIfItNamesIt() {
		assertEquals(List.of("title", "books", "recordings", "extras"), Initialization.empty()
				.getFormPages(m.list, factory).stream()
				.flatMap(page -> page.features().stream().map(EStructuralFeature::getName)).toList());
		assertFalse(Initialization.fillsInPage(m.items), "a wizard fills in single values");
		assertEquals("Form \"stock\" for Shelf: 'stock' cannot be shown on a form: a feature map can only if its lists"
				+ " refer to objects without containing them, or hold enumeration values",
				assertThrows(IllegalArgumentException.class,
						() -> Initialization.empty().form(m.shelf, "stock").getFormPages(m.root, factory)).getMessage());
	}

	@Test
	void showsAllTheValuesInTheirOneOrderAndOffersThoseOfEveryList() {
		assertTrue(field.isMixed());
		assertTrue(field.isMany());
		assertTrue(field.choosesValues());
		assertTrue(field.isEditable());
		assertEquals(Widget.VALUES, field.getWidget());
		assertEquals("Emma, Aida, Persuasion", field.getText());
		assertEquals(List.of(m.books, m.recordings, m.extras), field.getLists());
		assertEquals(List.of(m.emma, m.persuasion, m.ulysses, m.aida, m.tosca), field.getChoices(), "each once");
		assertEquals(List.of(m.aida, m.tosca), field.getListChoices().get(m.recordings));
		assertFalse(form.getField(m.readingList.getEStructuralFeature("title")).isMixed());
	}

	@Test
	void settingTheOrderIsOneUndoableChange() {
		field.setValues(List.of(entry(m.recordings, m.tosca), entry(m.books, m.persuasion), entry(m.recordings, m.aida),
				entry(m.extras, m.emma)));
		assertNull(field.getError());
		assertEquals(List.of("recordings Tosca", "books Persuasion", "recordings Aida", "extras Emma"), m.contents());
		assertEquals(List.of(m.tosca, m.aida), m.list.eGet(m.recordings));
		assertSame(m.emma, m.list.eGet(m.extras));
		assertEquals("Tosca, Persuasion, Aida, Emma", field.getText());
		stack.undo();
		assertEquals(List.of("books Emma", "recordings Aida", "books Persuasion"), m.contents());
		assertFalse(stack.canUndo(), "one command");
		stack.redo();
		assertEquals("Tosca, Persuasion, Aida, Emma", field.getText());
		stack.undo();
		field.setValues(List.of(entry(m.books, m.emma), entry(m.recordings, m.aida), entry(m.books, m.persuasion)));
		assertFalse(stack.canUndo(), "the same values set nothing");
	}

	@Test
	void needsWhatEachListNeeds() {
		assertTrue(field.isRequired(), "a list needs a book");
		assertFalse(field.isMissing());
		field.setValues(List.of(entry(m.recordings, m.aida)));
		assertTrue(field.isMissing());
	}

	@Test
	void theProblemOfAListIsShownBesideIt() {
		form.setProblems((object, feature) -> feature == m.recordings ? "Too loud." : null);
		assertEquals("Too loud.", form.getProblem(field));
	}

	@Test
	void changesAreToldOf() {
		int[] told = { 0 };
		form.addChangeListener(() -> told[0]++);
		m.map().move(0, 2);
		assertTrue(told[0] > 0);
		assertEquals("Persuasion, Emma, Aida", field.getText());
	}

	@Test
	void behaviorNarrowsEachListAndAListThatCannotBeChangedKeepsTheOrder() {
		boolean[] open = { true };
		Behavior.create().choices(m.books, (list, offered) -> List.of(m.emma))
				.editable(m.recordings, list -> open[0]).install(m.ePackage);
		assertEquals(List.of(m.emma), field.getListChoices().get(m.books));
		assertEquals(3, field.getListChoices().get(m.extras).size());
		assertTrue(field.isEditable());
		open[0] = false;
		assertFalse(field.isEditable());
	}
}
