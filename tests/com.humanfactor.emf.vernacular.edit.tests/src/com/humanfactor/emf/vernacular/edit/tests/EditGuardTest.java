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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.command.MoveCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.IItemPropertyDescriptor;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.delete.SafeDeleteCommand;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Objects an {@link com.humanfactor.emf.vernacular.edit.policy.EditGuard} refuses can't be changed through the domain. */
class EditGuardTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	private ComposedAdapterFactory itemProviders;
	private VernacularEditingDomain domain;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private final Set<EObject> locked = new HashSet<>();

	@BeforeEach
	void setUp() {
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		domain = new VernacularEditingDomain(itemProviders, new BasicCommandStack(), DeletionRules.clearAll());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/city.xmi"));
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		dune = m.newBook("Dune");
		m.writers(library).add(herbert);
		m.books(library).add(dune);
		dune.eSet(m.bookAuthor, herbert);
		resource.getContents().add(library);
		domain.getCommands().addGuard(object -> locked.contains(object) ? "locked by Bo" : null);
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	@Test
	void aGuardedObjectCantBeSet() {
		locked.add(dune);

		assertFalse(SetCommand.create(domain, dune, m.bookPages, 500).canExecute());
		assertTrue(SetCommand.create(domain, herbert, m.writerName, "F. Herbert").canExecute(), "others can");
		assertEquals("locked by Bo", domain.getCommands().refusal(dune));
		assertEquals("locked by Bo", VernacularCommands.refusalFor(dune));
		assertNull(VernacularCommands.refusalFor(herbert));
	}

	@Test
	void aGuardedContainerCantGainOrLoseObjects() {
		locked.add(library);

		assertFalse(AddCommand.create(domain, library, m.libraryBooks, m.newBook("Emma")).canExecute());
		assertFalse(RemoveCommand.create(domain, List.of(dune)).canExecute(), "taking it out changes the library");
		assertTrue(SetCommand.create(domain, dune, m.bookPages, 500).canExecute(), "its contents aren't locked");
	}

	@Test
	void aGuardedObjectCantBeDroppedOrDroppedOn() {
		locked.add(dune);

		Command drop = DragAndDropCommand.create(domain, herbert, 0.5f, DragAndDropFeedback.DROP_MOVE,
				DragAndDropFeedback.DROP_MOVE, List.of(dune));

		assertFalse(drop.canExecute());
		assertEquals(DragAndDropFeedback.DROP_NONE, assertInstanceOf(DragAndDropFeedback.class, drop).getOperation(),
				"the viewer shows it can't be dropped");
	}

	@Test
	void deletingRefusesWhatCantBeChangedAndSaysWhy() {
		locked.add(library);

		Command delete = DeleteCommand.create(domain, List.of(dune));
		DeletionPlan plan = assertInstanceOf(SafeDeleteCommand.class, delete).getPlan();

		assertFalse(plan.isAllowed());
		assertFalse(delete.canExecute());
		assertEquals(1, plan.getRefusals().size());
		assertEquals("Cannot delete Dune: City is locked by Bo.", plan.describe(this::name).get(0));
	}

	@Test
	void deletingAnObjectAnotherRefersToRefusesWhenThatObjectIsGuarded() {
		locked.add(dune);

		DeletionPlan plan = DeletionPlan.create(List.of(herbert), DeletionRules.clearAll(), domain.getResourceSet(),
				domain.getCommands()::refusal);

		assertFalse(plan.isAllowed(), "clearing Dune's author would change Dune");
		assertEquals(dune, plan.getRefusals().get(0).object());
		assertEquals(herbert, plan.getRefusals().get(0).target());
	}

	@Test
	void whatTheModelFixesInAListCantBeTakenOutAddedToOrReordered() {
		m.books(library).add(m.newBook("Dune Messiah"));
		m.libraryBooks.setChangeable(false);
		try {
			SafeDeleteCommand delete = assertInstanceOf(SafeDeleteCommand.class, DeleteCommand.create(domain, dune));
			assertFalse(delete.canExecute());
			assertEquals("Cannot delete Dune: it is a fixed part of the model.",
					delete.getPlan().describe(this::name).get(0));
			assertFalse(RemoveCommand.create(domain, dune).canExecute(), "cut");
			assertFalse(RemoveCommand.create(domain, library, m.libraryBooks, dune).canExecute());
			assertFalse(AddCommand.create(domain, library, m.libraryBooks, m.newBook("Heretics")).canExecute());
			assertFalse(MoveCommand.create(domain, library, m.libraryBooks, dune, 1).canExecute());
			assertTrue(SetCommand.create(domain, dune, m.bookPages, 412).canExecute(), "the object itself can change");
			assertTrue(DeleteCommand.create(domain, herbert).canExecute(), "and what isn't fixed can go");
		} finally {
			m.libraryBooks.setChangeable(true);
		}
	}

	@Test
	void aGuardedObjectsPropertiesAreReadOnly() {
		PresentationAdapterFactory presentation = new PresentationAdapterFactory(itemProviders, Presentation.empty());
		try {
			IItemPropertySource source = (IItemPropertySource) presentation.adapt(dune, IItemPropertySource.class);
			IItemPropertyDescriptor pages = source.getPropertyDescriptor(dune, m.bookPages);
			assertTrue(pages.canSetProperty(dune));

			locked.add(dune);

			assertFalse(pages.canSetProperty(dune));
		} finally {
			presentation.dispose();
		}
	}

	private String name(Object object) {
		EObject eObject = (EObject) object;
		return String.valueOf(eObject.eGet(eObject.eClass().getEStructuralFeature(eObject == dune ? "title" : "name")));
	}
}
