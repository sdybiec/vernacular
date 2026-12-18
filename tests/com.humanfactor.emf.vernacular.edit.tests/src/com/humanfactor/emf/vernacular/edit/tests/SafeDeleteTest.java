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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.ECrossReferenceAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CutToClipboardCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.FeatureGroup;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.VernacularDomain;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan;
import com.humanfactor.emf.vernacular.edit.delete.DeletionPlan.Usage;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules.Action;
import com.humanfactor.emf.vernacular.edit.delete.SafeDeleteCommand;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class SafeDeleteTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private VernacularEditingDomain domain;
	private DeletionRules rules;
	private EObject library;
	private EObject herbert;
	private EObject dune;
	private EObject messiah;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title}").label(m.writer, "{name}"));
		rules = DeletionRules.clearAll();
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), rules);
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		m.writers(library).add(herbert);
		dune = m.newBook("Dune");
		messiah = m.newBook("Dune Messiah");
		m.books(library).addAll(List.of(dune, messiah));
		dune.eSet(m.bookAuthor, herbert);
		messiah.eSet(m.bookAuthor, herbert);
	}

	@AfterEach
	void tearDown() {
		factory.dispose();
		itemProviders.dispose();
	}

	private String text(Object object) {
		return ((IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class)).getText(object);
	}

	private Command delete(Object... selection) {
		Command command = DeleteCommand.create(domain, List.of(selection));
		return assertInstanceOf(SafeDeleteCommand.class, command, "the domain makes deletes safe");
	}

	private void execute(Command command) {
		assertTrue(command.canExecute(), String.valueOf(command));
		domain.getCommandStack().execute(command);
	}

	@Test
	void clearsReferencesToDeletedObjectsByDefault() {
		SafeDeleteCommand command = (SafeDeleteCommand) delete(herbert);
		execute(command);
		assertFalse(m.writers(library).contains(herbert));
		assertNull(dune.eGet(m.bookAuthor));
		assertNull(messiah.eGet(m.bookAuthor));
		assertEquals(List.of("Delete Frank Herbert.", "Clear the author of Dune (was Frank Herbert).",
				"Clear the author of Dune Messiah (was Frank Herbert)."), command.getPlan().describe(this::text));

		domain.getCommandStack().undo();
		assertEquals(List.of(herbert), m.writers(library));
		assertSame(herbert, dune.eGet(m.bookAuthor));
		assertSame(herbert, messiah.eGet(m.bookAuthor));
		assertEquals(List.of(herbert), List.copyOf(command.getAffectedObjects()), "undo selects the restored");
		domain.getCommandStack().redo();
		assertNull(dune.eGet(m.bookAuthor));
	}

	@Test
	void cascadesDeleteTheReferringObjects() {
		rules.onDelete(m.bookAuthor, Action.CASCADE);
		SafeDeleteCommand command = (SafeDeleteCommand) delete(herbert);
		execute(command);
		assertTrue(m.books(library).isEmpty());
		assertTrue(m.writers(library).isEmpty());
		DeletionPlan plan = command.getPlan();
		assertEquals(List.of(herbert, dune, messiah), plan.getRoots());
		assertEquals(List.of("Delete Frank Herbert.", "Also delete Dune, whose author is Frank Herbert.",
				"Also delete Dune Messiah, whose author is Frank Herbert."), plan.describe(this::text));
		domain.getCommandStack().undo();
		assertEquals(List.of(dune, messiah), m.books(library), "restored in their places");
		assertSame(herbert, dune.eGet(m.bookAuthor));
	}

	@Test
	void restrictRefusesWhileTheReferringObjectStays() {
		rules.onDelete(m.bookAuthor, Action.RESTRICT);
		SafeDeleteCommand command = (SafeDeleteCommand) delete(herbert);
		assertFalse(command.canExecute());
		DeletionPlan plan = command.getPlan();
		assertFalse(plan.isAllowed());
		assertEquals(List.of(new Usage(dune, m.bookAuthor, herbert), new Usage(messiah, m.bookAuthor, herbert)),
				plan.getVetoes());
		assertEquals("Cannot delete Frank Herbert: the author of Dune refers to it.",
				plan.describe(this::text).get(0));

		assertTrue(delete(herbert, dune, messiah).canExecute(), "allowed once the books go too");
	}

	@Test
	void cascadesClearRestrictionsOnTheObjectsTheyDelete() {
		Catalog c = new Catalog();
		rules.onDelete(c.creator, Action.CASCADE).onDelete(c.sequel, Action.RESTRICT);
		EObject author = c.item("author");
		EObject first = c.item("first");
		EObject second = c.item("second");
		first.eSet(c.creator, author);
		second.eSet(c.creator, author);
		second.eSet(c.sequel, first);
		assertTrue(delete(author).canExecute(), "the restricting item goes in the same cascade");
		second.eSet(c.creator, null);
		DeletionPlan plan = DeletionPlan.create(List.of(author), rules, null);
		assertEquals(List.of(new Usage(second, c.sequel, first)), plan.getVetoes(),
				"now the sequel stays, and refers to a cascaded item");
	}

	@Test
	void deletesContentsAndClearsReferencesIntoThem() {
		EObject other = m.newLibrary("Other");
		EObject stranger = m.newBook("Stranger");
		m.books(other).add(stranger);
		stranger.eSet(m.bookAuthor, herbert);
		ResourceSet resources = new ResourceSetImpl();
		resource(resources, "a", library);
		resource(resources, "b", other);
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), resources, rules);

		SafeDeleteCommand command = (SafeDeleteCommand) delete(library);
		execute(command);
		assertTrue(resources.getResources().get(0).getContents().isEmpty());
		assertNull(stranger.eGet(m.bookAuthor), "a reference from another resource into the deleted tree");
		assertEquals(new java.util.LinkedHashSet<>(List.of(library, herbert, dune, messiah)),
				command.getPlan().getDeleted());
		assertEquals(List.of(library), command.getPlan().getRoots());
		domain.getCommandStack().undo();
		assertEquals(List.of(library), resources.getResources().get(0).getContents());
		assertSame(herbert, stranger.eGet(m.bookAuthor));
	}

	@Test
	void usesACrossReferenceAdapterWhenThereIsOne() {
		EObject other = m.newLibrary("Other");
		EObject stranger = m.newBook("Stranger");
		m.books(other).add(stranger);
		stranger.eSet(m.bookAuthor, herbert);
		ResourceSet resources = new ResourceSetImpl();
		resources.eAdapters().add(new ECrossReferenceAdapter());
		resource(resources, "a", library);
		resource(resources, "b", other);
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), resources, rules);
		DeletionPlan plan = DeletionPlan.create(List.of(herbert), rules, resources);
		assertEquals(3, plan.getClearedReferences().size());
		execute(delete(herbert));
		assertNull(stranger.eGet(m.bookAuthor));
	}

	@Test
	void removesFromManyValuedReferencesWithOneCommandPerList() {
		Catalog c = new Catalog();
		EObject dune = c.item("Dune");
		EObject messiah = c.item("Messiah");
		EObject children = c.item("Children");
		EObject star = c.item("Star");
		dune.eSet(c.sequel, messiah);
		List<EObject> related = c.related(dune);
		related.addAll(List.of(messiah, children, star));

		SafeDeleteCommand command = (SafeDeleteCommand) delete(messiah, children);
		execute(command);
		assertEquals(List.of(star), related);
		assertNull(dune.eGet(c.sequel));
		assertEquals(List.of("Delete Messiah.", "Delete Children.", "Clear the sequel of Dune (was Messiah).",
				"Remove Messiah from the related of Dune.", "Remove Children from the related of Dune."),
				command.getPlan().describe(o -> (String) ((EObject) o).eGet(c.name)));
		List<Command> commands = ((CompoundCommand) command.getCommand()).getCommandList();
		assertEquals(3, commands.size(), "clear the sequel, remove from related, remove from the catalog");
		domain.getCommandStack().undo();
		assertEquals(List.of(messiah, children, star), related);
		assertSame(messiah, dune.eGet(c.sequel));
		assertEquals(List.of(dune, messiah, children, star), c.items());
	}

	@Test
	void groupAndPartitionNodesStandForTheirValues() {
		factory.dispose();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.book, "{title}").partition(m.libraryBooks, 1));
		domain = new VernacularEditingDomain(factory, new BasicCommandStack(), rules);
		ITreeItemContentProvider tree = (ITreeItemContentProvider) factory.adapt(library,
				ITreeItemContentProvider.class);
		FeatureGroup books = (FeatureGroup) List.copyOf(tree.getChildren(library)).get(1);
		Object firstPartition = List.copyOf(books.getChildren(books)).get(0);

		SafeDeleteCommand command = (SafeDeleteCommand) delete(firstPartition);
		execute(command);
		assertEquals(List.of(messiah), m.books(library));
		assertEquals(List.of(books), List.copyOf(command.getAffectedObjects()),
				"the group is selected afterwards, not the partition that went");
		domain.getCommandStack().undo();

		execute(delete(books));
		assertTrue(m.books(library).isEmpty());
		domain.getCommandStack().undo();

		Command cut = CutToClipboardCommand.create(domain, List.of(books));
		execute(cut);
		assertTrue(m.books(library).isEmpty());
		assertEquals(List.of(dune, messiah), List.copyOf(domain.getClipboard()));
	}

	@Test
	void anEmptySelectionDeletesNothing() {
		assertFalse(delete("not a model object").canExecute());
	}

	@Test
	void readsOnDeleteAnnotations() {
		Dynamic d = new Dynamic();
		DeletionRules annotated = DeletionRules.fromAnnotations();
		assertEquals(Action.CLEAR, annotated.getAction(d.owner));
		annotate(d.owner, "Cascade ");
		assertEquals(Action.CASCADE, annotated.getAction(d.owner));
		assertEquals(Action.CLEAR, DeletionRules.clearAll().getAction(d.owner), "annotations not read");
		annotated.onDelete(d.owner, Action.RESTRICT);
		assertEquals(Action.RESTRICT, annotated.getAction(d.owner), "code wins");
		annotate(d.owner, "nullify");
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> DeletionRules.fromAnnotations().getAction(d.owner));
		assertEquals("onDelete of Thing.owner must be clear, cascade or restrict, not 'nullify'", e.getMessage());
		assertThrows(IllegalArgumentException.class, () -> annotated.onDelete(m.libraryBooks, Action.CASCADE));
	}

	// --- helpers

	private static Resource resource(ResourceSet resources, String name, EObject root) {
		Resource resource = new ResourceImpl(URI.createURI("test:/" + name));
		resources.getResources().add(resource);
		resource.getContents().add(root);
		return resource;
	}

	/** A catalog of items that refer to each other. */
	private static final class Catalog {
		final EClass catalogClass = EcoreFactory.eINSTANCE.createEClass();
		final EClass itemClass = EcoreFactory.eINSTANCE.createEClass();
		final EReference items = reference("items", catalogClass, true, true);
		final org.eclipse.emf.ecore.EAttribute name = EcoreFactory.eINSTANCE.createEAttribute();
		final EReference creator = reference("creator", itemClass, false, false);
		final EReference sequel = reference("sequel", itemClass, false, false);
		final EReference related = reference("related", itemClass, false, true);
		final EObject catalog;

		Catalog() {
			EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
			ePackage.setName("catalog");
			ePackage.setNsURI("http://www.humanfactor.com/vernacular/tests/catalog/" + EcoreUtil.generateUUID());
			catalogClass.setName("Catalog");
			itemClass.setName("Item");
			name.setName("name");
			name.setEType(org.eclipse.emf.ecore.EcorePackage.Literals.ESTRING);
			itemClass.getEStructuralFeatures().add(name);
			ePackage.getEClassifiers().addAll(List.of(catalogClass, itemClass));
			catalog = EcoreUtil.create(catalogClass);
		}

		private EReference reference(String referenceName, EClass owner, boolean containment, boolean many) {
			EReference reference = EcoreFactory.eINSTANCE.createEReference();
			reference.setName(referenceName);
			reference.setEType(itemClass);
			reference.setContainment(containment);
			reference.setUpperBound(many ? -1 : 1);
			owner.getEStructuralFeatures().add(reference);
			return reference;
		}

		EObject item(String itemName) {
			EObject item = EcoreUtil.create(itemClass);
			item.eSet(name, itemName);
			items().add(item);
			return item;
		}

		@SuppressWarnings("unchecked")
		List<EObject> items() {
			return (List<EObject>) catalog.eGet(items);
		}

		@SuppressWarnings("unchecked")
		List<EObject> related(EObject item) {
			return (List<EObject>) item.eGet(related);
		}
	}

	private static final class Dynamic {
		final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
		final EClass thing = EcoreFactory.eINSTANCE.createEClass();
		final EReference owner = EcoreFactory.eINSTANCE.createEReference();

		Dynamic() {
			ePackage.setName("things");
			ePackage.setNsURI("http://www.humanfactor.com/vernacular/tests/things/" + EcoreUtil.generateUUID());
			thing.setName("Thing");
			owner.setName("owner");
			owner.setEType(thing);
			thing.getEStructuralFeatures().add(owner);
			ePackage.getEClassifiers().add(thing);
		}
	}

	private static void annotate(EReference reference, String value) {
		EAnnotation annotation = reference.getEAnnotation(ModelAnnotations.SOURCE);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(ModelAnnotations.SOURCE);
			reference.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(DeletionRules.ON_DELETE, value);
	}

	/** Another kind of domain, as a transactional one would be, making Vernacular's commands. */
	static final class OtherDomain extends org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain
			implements VernacularDomain {
		private final VernacularCommands commands;

		OtherDomain(org.eclipse.emf.common.notify.AdapterFactory adapterFactory, DeletionRules rules) {
			super(adapterFactory, new BasicCommandStack());
			commands = new VernacularCommands(rules);
		}

		@Override
		public VernacularCommands getCommands() {
			return commands;
		}

		@Override
		public Command createCommand(Class<? extends Command> commandClass,
				org.eclipse.emf.edit.command.CommandParameter commandParameter) {
			return commands.createCommand(this, commandClass, commandParameter, super::createCommand);
		}
	}

	@Test
	void anyKindOfDomainCanMakeVernacularsCommands() {
		rules.onDelete(m.bookAuthor, Action.RESTRICT);
		OtherDomain other = new OtherDomain(factory, rules);
		assertSame(rules, VernacularCommands.of(other).getDeletionRules());
		assertNull(VernacularCommands.of(new org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain(factory,
				new BasicCommandStack())), "a plain domain has none");
		Command command = DeleteCommand.create(other, List.of(herbert));
		assertInstanceOf(SafeDeleteCommand.class, command);
		assertFalse(command.canExecute(), "the rules apply");
		Command both = DeleteCommand.create(other, List.of(herbert, dune, messiah));
		assertEquals("Delete 3 Objects", both.getLabel(), "and the undo label");
		other.getCommandStack().execute(both);
		assertTrue(m.writers(library).isEmpty());
	}
}
