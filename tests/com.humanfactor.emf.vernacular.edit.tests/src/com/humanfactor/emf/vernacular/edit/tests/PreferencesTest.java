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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.expression.Condition;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Preferences: declared values, stores, and their use in conditions, templates and refreshes. */
class PreferencesTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private final Preferences preferences = Preferences.getDefault();
	private final List<String> changed = new ArrayList<>();
	private final java.util.function.Consumer<String> listener = changed::add;

	@BeforeEach
	void setUp() {
		preferences.setStore(Preferences.memory());
		preferences.declare(Preference.of("showPages", PreferenceType.BOOLEAN, "true"));
		preferences.declare(Preference.of("currency", PreferenceType.STRING, "EUR").inCategory("Money"));
		preferences.declare(Preference.of("pageLimit", PreferenceType.INTEGER, "300"));
		preferences.declare(Preference.choice("shelf", List.of("fiction", "reference")));
		preferences.addListener(listener);
	}

	@AfterEach
	void tearDown() {
		preferences.removeListener(listener);
		for (Preference preference : List.copyOf(preferences.getDeclared())) {
			preferences.undeclare(preference.name());
		}
		preferences.setStore(Preferences.memory());
	}

	@Test
	void valuesStartAtTheirDefaultsAndAreKeptInTheStore() {
		assertTrue(preferences.getBoolean("showPages"));
		assertEquals("EUR", preferences.getString("currency"));
		assertEquals(300, preferences.getInteger("pageLimit"));
		assertEquals("fiction", preferences.getString("shelf"), "a choice defaults to its first");
		assertEquals("Page limit", preferences.getPreference("pageLimit").label());
		assertEquals("Money", preferences.getPreference("currency").category());

		Preferences.Store store = Preferences.memory();
		preferences.setStore(store);
		preferences.set("pageLimit", "500");
		assertEquals("500", store.get("pageLimit"));
		assertEquals(500, preferences.getInteger("pageLimit"));
		assertEquals(List.of("pageLimit"), changed);
		preferences.set("pageLimit", 300);
		assertEquals(null, store.get("pageLimit"), "a default value is not stored");
		preferences.set("pageLimit", 300);
		assertEquals(2, changed.size(), "setting the same value fires nothing");

		store.put("pageLimit", "lots");
		assertEquals(300, preferences.getInteger("pageLimit"), "a bad stored value falls back to the default");
	}

	@Test
	void mistakesAreRefusedWithAClearMessage() {
		assertEquals("Preference 'pageLimit' is a whole number, not 'many'",
				assertThrows(IllegalArgumentException.class, () -> preferences.set("pageLimit", "many")).getMessage());
		assertTrue(assertThrows(IllegalArgumentException.class, () -> preferences.set("shelf", "poetry")).getMessage()
				.contains("fiction, reference"));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> preferences.set("colour", "red")).getMessage()
				.contains("colour"));
		assertThrows(IllegalArgumentException.class, () -> Preference.of("two words", PreferenceType.STRING, ""));
		assertThrows(IllegalArgumentException.class, () -> Preference.of("limit", PreferenceType.INTEGER, "x"));
	}

	@Test
	void conditionsReadPreferences() {
		EObject dune = m.newBook("Dune");
		for (String text : List.of("$showPages", "title and not $showPages")) {
			IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Condition.parse(m.book, text));
			assertTrue(e.getMessage().endsWith("preferences can't be read here"), "without being given them: " + e.getMessage());
		}
		Condition show = Preferences.condition(m.book, "$showPages");
		assertEquals(Set.of("showPages"), show.getPreferences());
		assertTrue(show.test(dune));
		Condition fiction = Preferences.condition(m.book, "title and $shelf = fiction");
		assertTrue(fiction.test(dune));
		Condition hidden = Preferences.condition(m.book, "not $showPages or no title");
		assertFalse(hidden.test(dune));

		Condition other = Preferences.condition(m.book, "not $shelf = fiction");
		assertFalse(other.test(dune));

		preferences.set("showPages", false);
		preferences.set("shelf", "reference");
		assertTrue(other.test(dune));
		assertFalse(show.test(dune));
		assertFalse(fiction.test(dune));
		assertTrue(hidden.test(dune));
		assertEquals(Set.of("showPages"), hidden.getPreferences());
	}

	@Test
	void templatesShowPreferences() {
		EObject dune = m.newBook("Dune");
		LabelTemplate template = LabelTemplate.compile("{title} ({$currency})", m.book);
		assertEquals(Set.of("currency"), template.getPreferences());
		assertEquals("Dune (EUR)", template.render(dune, String::valueOf));
		preferences.set("currency", "USD");
		assertEquals("Dune (USD)", template.render(dune, String::valueOf));
	}

	@Test
	void labelsRefreshWhenAPreferenceChanges() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		PresentationAdapterFactory factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title} ({$currency})"));
		List<Object> updated = new ArrayList<>();
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
		try {
			EObject dune = m.newBook("Dune");
			EObject emma = m.newBook("Emma");
			IItemLabelProvider labels = (IItemLabelProvider) factory.adapt(dune, IItemLabelProvider.class);
			assertEquals("Dune (EUR)", labels.getText(dune));
			assertEquals("Emma (EUR)", ((IItemLabelProvider) factory.adapt(emma, IItemLabelProvider.class)).getText(emma));
			preferences.set("currency", "GBP");
			assertEquals(java.util.Collections.singletonList(null), updated, "one refresh of everything, however many are shown");
			assertEquals("Dune (GBP)", labels.getText(dune));
		} finally {
			factory.dispose();
			itemProviders.dispose();
		}
	}

	/** While a model closes, clearing its problems still shows its objects, which must not start following them again. */
	@Test
	void aClosedModelIsNotRefreshedEvenIfItIsShownWhileItCloses() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		PresentationAdapterFactory factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title} ({$currency})"));
		List<Object> updated = new ArrayList<>();
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer) {
				updated.add(viewer.getElement());
			}
		});
		try {
			EObject dune = m.newBook("Dune");
			EObject emma = m.newBook("Emma");
			for (EObject book : List.of(dune, emma)) {
				ResourceSet resources = new ResourceSetImpl();
				Resource resource = new ResourceImpl(URI.createURI("mem:/library"));
				resources.getResources().add(resource);
				resource.getContents().add(book);
				((IItemLabelProvider) factory.adapt(book, IItemLabelProvider.class)).getText(book);
			}
			factory.forget(emma.eResource().getResourceSet());
			factory.forget(dune.eResource().getResourceSet());
			assertEquals("Dune (EUR)", ((IItemLabelProvider) factory.adapt(dune, IItemLabelProvider.class)).getText(dune));
			updated.clear();
			preferences.set("currency", "GBP");
			assertEquals(List.of(), updated, "nothing is followed, so nothing is refreshed");
		} finally {
			factory.dispose();
			itemProviders.dispose();
		}
	}
}
