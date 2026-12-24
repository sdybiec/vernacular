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

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemProviderDecorator;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.LayerAdapterFactory;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.RefreshCheck;
import com.humanfactor.emf.vernacular.edit.decorate.Corner;
import com.humanfactor.emf.vernacular.edit.decorate.Decorator;
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Paths through ancestors, when objects leave their containers and come back, and the check for forgotten paths. */
class AncestorWatchesTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private final Dependencies dependencies = new Dependencies();
	private final List<Object> updated = new ArrayList<>();
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private AdapterFactoryEditingDomain domain;
	private Resource resource;
	private EObject library;
	private EObject book;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty());
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack());
		resource = new ResourceImpl(URI.createURI("test:library"));
		domain.getResourceSet().getResources().add(resource);
		library = m.newLibrary("City");
		book = m.newBook("Emma");
		m.books(library).add(book);
		resource.getContents().add(library);
	}

	@AfterEach
	void tearDown() {
		dependencies.dispose();
		assertFalse(dependencies.isWatching());
		factory.dispose();
		itemProviders.dispose();
	}

	private void show(EObject object) {
		IItemLabelProvider labels = (IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class);
		labels.getText(object);
		labels.getImage(object);
	}

	@Test
	void aBatchThatPutsAnObjectBackFollowsItsAncestorsAgain() {
		ChangeBatches batches = ChangeBatches.install(domain.getResourceSet());
		int[] fired = new int[1];
		dependencies.watch(book, List.of(ModelPath.parse(m.book, "^(Library).name")), () -> fired[0]++);
		batches.run(() -> m.books(library).remove(book));
		assertEquals(1, fired[0]);
		batches.run(() -> m.books(library).add(book));
		assertEquals(2, fired[0], "it has an ancestor again");
		batches.run(() -> library.eSet(m.libraryName, "Town"));
		assertEquals(3, fired[0], "and depends on it");
	}

	@Test
	void changingAnObjectWhileItIsDeletedDoesNotLoseItsWatch() {
		ChangeBatches batches = ChangeBatches.install(domain.getResourceSet());
		int[] fired = new int[1];
		dependencies.watch(book, List.of(ModelPath.parse(m.book, "title"), ModelPath.parse(m.book, "^(Library).name")),
				() -> fired[0]++);
		batches.run(() -> m.books(library).remove(book));
		book.eSet(m.bookTitle, "Persuasion");
		batches.run(() -> m.books(library).add(book));
		fired[0] = 0;
		library.eSet(m.libraryName, "Town");
		assertEquals(1, fired[0], "outside a batch too");
	}

	@Test
	void aDescendantFollowsItsAncestorsAgainWhenTheyArePutBack() {
		ChangeBatches batches = ChangeBatches.install(domain.getResourceSet());
		Shelves s = new Shelves(false);
		EObject room = EcoreUtil.create(s.room);
		EObject shelf = EcoreUtil.create(s.shelf);
		EObject box = EcoreUtil.create(s.box);
		list(room, s.shelves).add(shelf);
		list(shelf, s.boxes).add(box);
		resource.getContents().add(room);
		int[] fired = new int[1];
		dependencies.watch(box, List.of(ModelPath.parse(s.box, "^.^.name")), () -> fired[0]++);
		batches.run(() -> list(room, s.shelves).remove(shelf));
		batches.run(() -> list(room, s.shelves).add(shelf));
		fired[0] = 0;
		room.eSet(s.roomName, "Attic");
		assertEquals(1, fired[0]);
	}

	@Test
	void aResourcesRootFollowsTheContainerItIsMovedInto() {
		ChangeBatches batches = ChangeBatches.install(domain.getResourceSet());
		EObject root = m.newBook("Loose");
		resource.getContents().add(root);
		int[] fired = new int[1];
		dependencies.watch(root, List.of(ModelPath.parse(m.book, "^(Library).name")), () -> fired[0]++);
		batches.run(() -> m.books(library).add(root));
		assertEquals(1, fired[0]);
		library.eSet(m.libraryName, "Town");
		assertEquals(2, fired[0]);
	}

	@Test
	void anObjectThatRefersToItsContainerNeedsNoBatches() {
		Shelves s = new Shelves(true);
		EObject room = EcoreUtil.create(s.room);
		EObject shelf = EcoreUtil.create(s.shelf);
		int[] fired = new int[1];
		dependencies.watch(shelf, List.of(ModelPath.parse(s.shelf, "^(Room).name")), () -> fired[0]++);
		list(room, s.shelves).add(shelf);
		assertEquals(1, fired[0], "it says that it has a container");
		room.eSet(s.roomName, "Attic");
		assertEquals(2, fired[0]);
		list(room, s.shelves).remove(shelf);
		list(room, s.shelves).add(shelf);
		fired[0] = 0;
		room.eSet(s.roomName, "Cellar");
		assertEquals(1, fired[0]);
	}

	@Test
	void withoutBatchesALabelFollowsItsAncestorsWhenItIsShownAgain() {
		factory.getPresentation().label(m.book, b -> "x", "^(Library).name").decorate(m.book,
				Decorator.when(m.book, b -> true, "x", Corner.TOP_LEFT, 0, "^(Library).name"));
		show(book);
		domain.getCommandStack().execute(RemoveCommand.create(domain, library, m.libraryBooks, book));
		domain.getCommandStack().undo();
		show(book);
		EObject fresh = m.newBook("New");
		show(fresh);
		m.books(library).add(fresh);
		show(fresh);
		updated.clear();
		library.eSet(m.libraryName, "Town");
		assertTrue(updated.contains(book), "after its deletion was undone");
		assertTrue(updated.contains(fresh), "though first shown without a container");
	}

	private static final class LabelLayer extends LayerAdapterFactory.LayerDecorator
			implements IItemLabelProvider, Adapter {
		LabelLayer(LayerAdapterFactory factory) {
			super(factory);
		}

		@Override
		public Notifier getTarget() {
			return null;
		}

		@Override
		public void setTarget(Notifier target) {
			// Not attached to notifiers.
		}
	}

	@Test
	void aLayerPassesOnEveryUpdateOnce() {
		factory.getPresentation().label(m.book, "{title} by {author}").label(m.writer, "{name}");
		EObject austen = m.newWriter("Austen");
		m.writers(library).add(austen);
		book.eSet(m.bookAuthor, austen);
		LayerAdapterFactory layer = new LayerAdapterFactory(factory) {
			@Override
			protected IItemProviderDecorator createItemProviderDecorator(Object target, Object type) {
				return new LabelLayer(this);
			}
		};
		try {
			((IItemLabelProvider) layer.adapt((Object) book, IItemLabelProvider.class)).getText(book);
			((IItemLabelProvider) layer.adapt((Object) austen, IItemLabelProvider.class)).getText(austen);
			List<Object> passedOn = new ArrayList<>();
			layer.addListener(notification -> {
				if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
					passedOn.add(viewer.getElement());
				}
			});
			updated.clear();
			austen.eSet(m.writerName, "Jane Austen");
			assertTrue(updated.contains(book));
			assertEquals(updated, passedOn);
		} finally {
			layer.dispose();
		}
	}

	// The check for forgotten paths

	@Test
	void theCheckReportsAPathThatCodeForgot() {
		factory.getPresentation().label(m.book, b -> b.eGet(m.bookTitle) + " at " + containerName(b), "title");
		List<String> missed = new RefreshCheck(factory, domain.getResourceSet()).checkEveryChange();
		assertTrue(missed.contains("Changing Library.name: the label of Book \"Emma at City\" is now "
				+ "\"Emma at Cityx\", but wasn't refreshed"), missed.toString());
		assertEquals("City", library.eGet(m.libraryName), "changes are undone");
		assertEquals(List.of(book), m.books(library));
	}

	@Test
	void theCheckReportsNothingWhenEveryPathIsDeclared() {
		factory.getPresentation().label(m.book, b -> b.eGet(m.bookTitle) + " at " + containerName(b), "title",
				"^(Library).name");
		assertEquals(List.of(), new RefreshCheck(factory, domain.getResourceSet()).checkEveryChange());
	}

	@Test
	void theCheckReportsAForgottenDecoratorPath() {
		factory.getPresentation().decorate(m.book, Decorator.when(m.book, b -> "Town".equals(containerName(b)), "x",
				Corner.TOP_LEFT, 0, "title"));
		List<String> missed = new RefreshCheck(factory, domain.getResourceSet()).check("Renaming",
				() -> library.eSet(m.libraryName, "Town"));
		assertEquals(1, missed.size(), missed.toString());
		assertTrue(missed.get(0).startsWith("Renaming: the icon of Book"), missed.get(0));
	}

	private Object containerName(EObject object) {
		return object.eContainer() == null ? null : object.eContainer().eGet(m.libraryName);
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> list(EObject object, EReference reference) {
		return (List<EObject>) object.eGet(reference);
	}

	/** Rooms of shelves of boxes, where a shelf may refer to its room. */
	private static final class Shelves {
		final EClass room = EcoreFactory.eINSTANCE.createEClass();
		final EClass shelf = EcoreFactory.eINSTANCE.createEClass();
		final EClass box = EcoreFactory.eINSTANCE.createEClass();
		final EAttribute roomName = EcoreFactory.eINSTANCE.createEAttribute();
		final EReference shelves = contains(room, "shelves", shelf);
		final EReference boxes = contains(shelf, "boxes", box);

		Shelves(boolean withOpposite) {
			EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
			ePackage.setName("shelves");
			ePackage.setNsURI("http://example.org/shelves/" + withOpposite);
			room.setName("Room");
			shelf.setName("Shelf");
			box.setName("Box");
			ePackage.getEClassifiers().addAll(List.of(room, shelf, box));
			roomName.setName("name");
			roomName.setEType(EcorePackage.Literals.ESTRING);
			room.getEStructuralFeatures().add(roomName);
			if (withOpposite) {
				EReference opposite = EcoreFactory.eINSTANCE.createEReference();
				opposite.setName("room");
				opposite.setEType(room);
				shelf.getEStructuralFeatures().add(opposite);
				opposite.setEOpposite(shelves);
				shelves.setEOpposite(opposite);
			}
		}

		private static EReference contains(EClass owner, String name, EClass type) {
			EReference reference = EcoreFactory.eINSTANCE.createEReference();
			reference.setName(name);
			reference.setEType(type);
			reference.setContainment(true);
			reference.setUpperBound(-1);
			owner.getEStructuralFeatures().add(reference);
			return reference;
		}
	}
}
