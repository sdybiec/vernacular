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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class PresentationLabelsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private final List<Object> updated = new ArrayList<>();
	private EObject dune;
	private EObject herbert;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		Presentation presentation = Presentation.empty()
				.label(m.book, "{title}[ by {author}]")
				.label(m.writer, "{name}");
		factory = new PresentationAdapterFactory(itemProviders, presentation);
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
		dune = m.newBook("Dune");
		herbert = m.newWriter("Frank Herbert");
	}

	@AfterEach
	void tearDown() {
		factory.dispose();
		itemProviders.dispose();
	}

	private String text(Object object) {
		return ((IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class)).getText(object);
	}

	@Test
	void usesTemplatesAndFallsBackToItemProviders() {
		assertEquals("Dune", text(dune));
		dune.eSet(m.bookAuthor, herbert);
		assertEquals("Dune by Frank Herbert", text(dune));
		EObject library = m.newLibrary("City");
		assertEquals("Library City", text(library), "no template: the item provider's text");
	}

	@Test
	void subclassesInheritTemplatesUnlessTheyHaveTheirOwn() {
		EObject novel = m.newNovel("Emma");
		assertEquals("Emma", text(novel));
		factory.getPresentation().label(m.novel, "{title} ({genre})");
		assertEquals("Emma ()", text(novel));
	}

	@Test
	void labelsRefreshWhenAValueTheyShowChanges() {
		dune.eSet(m.bookAuthor, herbert);
		EObject library = m.newLibrary("City");
		m.books(library).add(dune);
		factory.getPresentation().label(m.library, "{name}: {books#} books");
		text(library);
		updated.clear();
		m.books(library).add(m.newBook("Emma"));
		assertTrue(updated.contains(library), "a count it shows changed");

		updated.clear();
		library.eSet(m.libraryName, "Town");
		assertTrue(updated.contains(library));
	}

	@Test
	void labelsFollowChangesThroughReferences() {
		dune.eSet(m.bookAuthor, herbert);
		text(dune);
		updated.clear();
		herbert.eSet(m.writerName, "F. Herbert");
		assertTrue(updated.contains(dune), updated::toString);
		assertEquals("Dune by F. Herbert", text(dune));

		EObject austen = m.newWriter("Jane Austen");
		dune.eSet(m.bookAuthor, austen);
		text(dune);
		updated.clear();
		herbert.eSet(m.writerName, "Frank");
		assertFalse(updated.contains(dune), "the old author no longer matters");
		assertEquals("Dune by Jane Austen", text(dune));
		austen.eSet(m.writerName, "J. Austen");
		assertTrue(updated.contains(dune));
	}

	@Test
	void disposeRemovesItsListeners() {
		dune.eSet(m.bookAuthor, herbert);
		text(dune);
		assertFalse(herbert.eAdapters().isEmpty());
		factory.dispose();
		assertTrue(dune.eAdapters().stream().noneMatch(a -> a.isAdapterForType(PresentationAdapterFactory.class)));
		assertTrue(herbert.eAdapters().stream().noneMatch(a -> a.isAdapterForType(PresentationAdapterFactory.class)));
	}

	@Test
	void labelsThatReachThemselvesDoNotLoop() {
		EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
		ePackage.setName("people");
		ePackage.setNsURI("http://test.humanfactor.com/vernacular/people");
		EClass person = EcoreFactory.eINSTANCE.createEClass();
		person.setName("Person");
		EAttribute name = EcoreFactory.eINSTANCE.createEAttribute();
		name.setName("name");
		name.setEType(EcorePackage.Literals.ESTRING);
		EReference partner = EcoreFactory.eINSTANCE.createEReference();
		partner.setName("partner");
		partner.setEType(person);
		person.getEStructuralFeatures().addAll(List.of(name, partner));
		ePackage.getEClassifiers().add(person);
		factory.getPresentation().label(person, "{name}[ & {partner}]");

		EObject ann = EcoreUtil.create(person);
		EObject bob = EcoreUtil.create(person);
		ann.eSet(name, "Ann");
		bob.eSet(name, "Bob");
		ann.eSet(partner, bob);
		bob.eSet(partner, ann);
		assertEquals("Ann & Bob & Person Ann", text(ann));
	}

	@Test
	void readsTemplatesFromAnnotations() {
		EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
		ePackage.setName("notes");
		ePackage.setNsURI("http://test.humanfactor.com/vernacular/notes");
		EClass note = EcoreFactory.eINSTANCE.createEClass();
		note.setName("Note");
		EAttribute text = EcoreFactory.eINSTANCE.createEAttribute();
		text.setName("text");
		text.setEType(EcorePackage.Literals.ESTRING);
		note.getEStructuralFeatures().add(text);
		ePackage.getEClassifiers().add(note);
		var annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(Presentation.LABEL, "Note: {text}");
		note.getEAnnotations().add(annotation);

		EObject object = EcoreUtil.create(note);
		object.eSet(text, "buy milk");
		PresentationAdapterFactory annotated = new PresentationAdapterFactory(itemProviders,
				Presentation.fromAnnotations());
		assertEquals("Note: buy milk", ((IItemLabelProvider) annotated.adapt(object, IItemLabelProvider.class))
				.getText(object));
		PresentationAdapterFactory plain = new PresentationAdapterFactory(itemProviders, Presentation.empty());
		assertEquals("Note buy milk", ((IItemLabelProvider) plain.adapt(object, IItemLabelProvider.class))
				.getText(object), "empty() ignores annotations");
		annotated.dispose();
		plain.dispose();
	}
}
