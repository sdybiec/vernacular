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

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CommandParameter;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;

/** Initial values, conditional editing and value choices, from a {@link Behavior} and read-only conditions. */
class EditingBehaviorTest {

	private EPackage ePackage;
	private EClass library;
	private EAttribute libraryName;
	private EReference books;
	private EReference writers;
	private EClass book;
	private EAttribute title;
	private EAttribute shelf;
	private EAttribute checkedOut;
	private EAttribute tags;
	private EAttribute summary;
	private EReference author;
	private EClass writer;
	private EAttribute writerName;
	private EObject root;
	private EObject dune;
	private EObject herbert;
	private EObject asimov;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		ePackage = f.createEPackage();
		ePackage.setName("shelves");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/editing/" + System.nanoTime());
		library = eClass("Library");
		libraryName = attribute(library, "name", EcorePackage.Literals.ESTRING);
		writer = eClass("Writer");
		writerName = attribute(writer, "name", EcorePackage.Literals.ESTRING);
		book = eClass("Book");
		title = attribute(book, "title", EcorePackage.Literals.ESTRING);
		shelf = attribute(book, "shelf", EcorePackage.Literals.ESTRING);
		checkedOut = attribute(book, "checkedOut", EcorePackage.Literals.EBOOLEAN);
		tags = attribute(book, "tags", EcorePackage.Literals.ESTRING);
		tags.setUpperBound(-1);
		summary = attribute(book, "summary", EcorePackage.Literals.ESTRING);
		summary.setDerived(true);
		summary.setTransient(true);
		summary.setVolatile(true);
		summary.setChangeable(false);
		author = f.createEReference();
		author.setName("author");
		author.setEType(writer);
		book.getEStructuralFeatures().add(author);
		books = containment("books", book);
		writers = containment("writers", writer);

		root = EcoreUtil.create(library);
		root.eSet(libraryName, "Main");
		herbert = writer("Frank Herbert");
		asimov = writer("Isaac Asimov");
		dune = EcoreUtil.create(book);
		dune.eSet(title, "Dune");
		dune.eSet(author, herbert);
		list(root, books).add(dune);
		Resource resource = new ResourceImpl();
		new ResourceSetImpl().getResources().add(resource);
		resource.getContents().add(root);
		EPackage.Registry.INSTANCE.put(ePackage.getNsURI(), ePackage);
	}

	@AfterEach
	void tearDown() {
		Behavior.uninstall(ePackage);
		EPackage.Registry.INSTANCE.remove(ePackage.getNsURI());
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, EDataType type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private EReference containment(String name, EClass type) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(true);
		reference.setUpperBound(-1);
		library.getEStructuralFeatures().add(reference);
		return reference;
	}

	private EObject writer(String name) {
		EObject w = EcoreUtil.create(writer);
		w.eSet(writerName, name);
		list(root, writers).add(w);
		return w;
	}

	@SuppressWarnings("unchecked")
	private static List<Object> list(EObject object, EReference reference) {
		return (List<Object>) object.eGet(reference);
	}

	private static PresentationAdapterFactory factory(Presentation presentation) {
		return new PresentationAdapterFactory(new ReflectiveItemProviderAdapterFactory(), presentation);
	}

	private static IItemPropertyDescriptor descriptor(PresentationAdapterFactory factory, EObject object,
			Object feature) {
		IItemPropertySource source = (IItemPropertySource) factory.adapt(object, IItemPropertySource.class);
		return source.getPropertyDescriptor(object, feature);
	}

	@Test
	void newChildrenOfferedForAnObjectHaveTheirInitialValues() {
		Behavior.create()
				.initial(title, (b, parent) -> "Untitled")
				.initial(shelf, (b, parent) -> parent == null ? null : parent.eGet(libraryName) + " shelf")
				.initial(tags, (b, parent) -> List.of("new"))
				.install(ePackage);
		AdapterFactoryEditingDomain ungrouped = new AdapterFactoryEditingDomain(
				factory(Presentation.empty().groupReferences(library, false)), new BasicCommandStack());
		AdapterFactoryEditingDomain grouped = new AdapterFactoryEditingDomain(factory(Presentation.empty()),
				new BasicCommandStack());
		FeatureGroup group = grouped.getChildren(root).stream().filter(FeatureGroup.class::isInstance)
				.map(FeatureGroup.class::cast).filter(g -> g.getReference() == books).findFirst().orElseThrow();

		for (Collection<?> offered : List.of(ungrouped.getNewChildDescriptors(root, null),
				group.getNewChildDescriptors(group, grouped, null))) {
			EObject created = newBook(offered);
			assertEquals("Untitled", created.eGet(title));
			assertEquals("Main shelf", created.eGet(shelf));
			assertEquals(List.of("new"), created.eGet(tags));
		}
	}

	private EObject newBook(Collection<?> descriptors) {
		for (Object descriptor : descriptors) {
			if (descriptor instanceof CommandParameter parameter && parameter.getValue() instanceof EObject child
					&& child.eClass() == book) {
				return child;
			}
		}
		throw new AssertionError("No new book offered in " + descriptors);
	}

	@Test
	void initialValuesLeaveWhatANewObjectAlreadyHas() {
		Behavior behavior = Behavior.create().initial(title, (b, parent) -> "Untitled")
				.initial(shelf, (b, parent) -> null);
		EObject named = EcoreUtil.create(book);
		named.eSet(title, "Emma");

		assertEquals(List.of(), behavior.initialize(named, root));
		assertEquals("Emma", named.eGet(title));
		assertFalse(named.eIsSet(shelf));
		assertThrows(IllegalArgumentException.class, () -> behavior.initial(summary, (b, parent) -> "x"));
		Behavior wrong = Behavior.create().initial(tags, (b, parent) -> "one");
		assertThrows(IllegalStateException.class, () -> wrong.initialize(EcoreUtil.create(book), root));
	}

	@Test
	void aFeatureCanBeEditedOnlyWhileItsBehaviorAllows() {
		Behavior.create().editable(title, b -> !(Boolean) b.eGet(checkedOut)).install(ePackage);
		PresentationAdapterFactory factory = factory(Presentation.empty());

		IItemPropertyDescriptor titleDescriptor = descriptor(factory, dune, title);
		assertTrue(titleDescriptor.canSetProperty(dune));
		dune.eSet(checkedOut, true);
		assertFalse(titleDescriptor.canSetProperty(dune));
		assertTrue(descriptor(factory, dune, shelf).canSetProperty(dune));
		assertFalse(Behavior.of(dune).canEdit(dune, title));
	}

	@Test
	void aFeatureIsReadOnlyWhileItsConditionHolds() {
		PresentationAdapterFactory inCode = factory(Presentation.empty().readOnlyWhen(title, "checkedOut"));
		EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
		annotation.setSource(Presentation.SOURCE);
		annotation.getDetails().put(Presentation.READ_ONLY_WHEN, "checkedOut");
		shelf.getEAnnotations().add(annotation);
		PresentationAdapterFactory fromAnnotations = factory(Presentation.fromAnnotations());

		assertTrue(descriptor(inCode, dune, title).canSetProperty(dune));
		assertTrue(descriptor(fromAnnotations, dune, shelf).canSetProperty(dune));
		dune.eSet(checkedOut, true);
		assertFalse(descriptor(inCode, dune, title).canSetProperty(dune));
		assertFalse(descriptor(fromAnnotations, dune, shelf).canSetProperty(dune));
		assertTrue(descriptor(fromAnnotations, dune, title).canSetProperty(dune));
		assertThrows(IllegalArgumentException.class, () -> Presentation.empty().readOnlyWhen(title, "missing"));
	}

	@Test
	void wizardFieldsFollowConditionalEditing() {
		Behavior.create().editable(shelf, b -> b.eGet(title) == null).install(ePackage);
		PresentationAdapterFactory factory = factory(Presentation.empty().readOnlyWhen(title, "checkedOut"));
		EObject loaned = EcoreUtil.create(book);
		loaned.eSet(checkedOut, true);
		loaned.eSet(title, "Emma");

		InitializationForm form = new InitializationForm(loaned, root,
				Initialization.parse("title, shelf, checkedOut", book), factory);
		List<InitializationForm.Field> fields = form.getPages().get(0).fields();
		assertFalse(fields.get(0).isEditable(), "read-only while checked out");
		assertFalse(fields.get(1).isEditable(), "the behavior allows a shelf only without a title");
		assertTrue(fields.get(2).isEditable());
	}

	@Test
	void theValuesOfferedAreNarrowedByTheBehavior() {
		Behavior.create().choices(author, (b, offered) -> offered.stream()
				.filter(w -> w == null || ((String) ((EObject) w).eGet(writerName)).startsWith("Isaac")).toList())
				.install(ePackage);
		PresentationAdapterFactory factory = factory(Presentation.empty());

		Collection<?> choices = descriptor(factory, dune, author).getChoiceOfValues(dune);
		assertTrue(choices.contains(asimov));
		assertFalse(choices.contains(herbert));

		InitializationForm form = new InitializationForm(dune, root,
				Initialization.parse("Book: author", book), factory);
		List<Object> offered = form.getPages().get(0).fields().get(0).getChoices();
		assertEquals(java.util.Arrays.asList(null, asimov), offered);
	}

	@Test
	void anObjectsBehaviorIsTheOneInstalledForItsPackage() {
		assertNull(Behavior.of(dune));
		PresentationAdapterFactory factory = factory(Presentation.empty());
		IItemPropertyDescriptor plain = descriptor(factory, dune, title);
		Behavior behavior = Behavior.create();
		behavior.install(ePackage);

		assertSame(behavior, Behavior.of(dune));
		assertSame(behavior, Behavior.of(book));
		Behavior.uninstall(ePackage);
		assertNull(Behavior.of(dune));
		assertTrue(plain.canSetProperty(dune));
	}
}
