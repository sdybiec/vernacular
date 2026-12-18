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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.CopyCommand;
import org.eclipse.emf.edit.command.DragAndDropCommand;
import org.eclipse.emf.edit.command.DragAndDropFeedback;
import org.eclipse.emf.edit.command.PasteFromClipboardCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.policy.CopyPolicy;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy.Drop;
import com.humanfactor.emf.vernacular.edit.policy.PastePolicy;
import com.humanfactor.emf.vernacular.edit.policy.PolicyPasteCommand;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class EditingPoliciesTest {

	private static final int MOVE_OR_LINK = DragAndDropFeedback.DROP_MOVE | DragAndDropFeedback.DROP_LINK;

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ComposedAdapterFactory itemProviders;
	private VernacularEditingDomain domain;
	private EObject library;
	private EObject herbert;
	private EObject austen;
	private EObject dune;

	@BeforeEach
	void setUp() {
		itemProviders = new ComposedAdapterFactory(List.of(new ResourceItemProviderAdapterFactory(),
				new ReflectiveItemProviderAdapterFactory()));
		domain = new VernacularEditingDomain(itemProviders, new BasicCommandStack(), DeletionRules.clearAll());
		Resource resource = domain.getResourceSet().createResource(URI.createURI("memory:/city.xmi"));
		library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		austen = m.newWriter("Jane Austen");
		dune = m.newBook("Dune");
		dune.eSet(m.bookIsbn, "9780441013593");
		dune.eSet(m.bookPages, 412);
		m.writers(library).addAll(List.of(herbert, austen));
		m.books(library).add(dune);
		resource.getContents().add(library);
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	/** Dropping books on a writer makes the writer their author; writers can't be dropped there. */
	private static DropPolicy authorship(LibraryModel m) {
		return request -> {
			if (request.location() < 0.2f || !request.allows(DragAndDropFeedback.DROP_LINK)
					|| !request.objects().stream().allMatch(o -> o.eClass() == m.book)) {
				return Drop.refuse();
			}
			CompoundCommand command = new CompoundCommand("Attribute");
			request.objects().forEach(book -> command
					.append(SetCommand.create(request.domain(), book, m.bookAuthor, request.target())));
			return Drop.link(command);
		};
	}

	@Test
	void aDropPolicyDecidesTheOperationAndTheCommand() {
		domain.setInteraction(Interaction.empty().drop(m.writer, authorship(m)));
		Command drop = DragAndDropCommand.create(domain, herbert, 0.5f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(dune));
		DragAndDropFeedback feedback = assertInstanceOf(DragAndDropFeedback.class, drop);
		assertTrue(drop.canExecute());
		assertEquals(DragAndDropFeedback.DROP_LINK, feedback.getOperation(), "linked, though a move was asked");
		domain.getCommandStack().execute(drop);
		assertSame(herbert, dune.eGet(m.bookAuthor));
		assertEquals(List.of(dune), m.books(library), "linked, not moved");
		domain.getCommandStack().undo();
		assertNull(dune.eGet(m.bookAuthor));

		Command writers = DragAndDropCommand.create(domain, herbert, 0.5f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(austen));
		assertFalse(writers.canExecute());
		assertEquals(DragAndDropFeedback.DROP_NONE, ((DragAndDropFeedback) writers).getOperation());

		Command moving = DragAndDropCommand.create(domain, herbert, 0.5f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(dune));
		assertFalse(((DragAndDropFeedback) moving).validate(herbert, 0.1f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(dune)), "asked again as the pointer moves");
		assertEquals(DragAndDropFeedback.DROP_NONE, ((DragAndDropFeedback) moving).getOperation());
		assertTrue(((DragAndDropFeedback) moving).validate(herbert, 0.6f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(dune)));

		Command elsewhere = DragAndDropCommand.create(domain, library, 0.5f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(dune));
		assertInstanceOf(DragAndDropCommand.class, elsewhere, "a class without a policy keeps EMF's drop");
	}

	@Test
	void aDropPolicyCanLeaveADropToTheItemProviders() {
		domain.setInteraction(Interaction.empty().drop(m.library, request -> null));
		Command drop = DragAndDropCommand.create(domain, library, 0.5f, MOVE_OR_LINK,
				DragAndDropFeedback.DROP_MOVE, List.of(dune));
		assertInstanceOf(DragAndDropCommand.class, drop);
	}

	@Test
	void aCopyPolicyClearsAndSetsUpCopiesOfItsClassAndSubclasses() {
		domain.setInteraction(Interaction.empty()
				.copy(m.book, CopyPolicy.clearing(m.bookIsbn)
						.thenSettingUp((original, copy) -> copy.eSet(m.bookTitle,
								"Copy of " + original.eGet(m.bookTitle)))));
		EObject copy = copyOf(dune);
		assertEquals("Copy of Dune", copy.eGet(m.bookTitle));
		assertNull(copy.eGet(m.bookIsbn), "cleared");
		assertEquals(412, copy.eGet(m.bookPages), "kept");
		assertEquals("9780441013593", dune.eGet(m.bookIsbn), "the original is untouched");

		EObject emma = m.newNovel("Emma");
		emma.eSet(m.bookIsbn, "1");
		m.books(library).add(emma);
		assertNull(copyOf(emma).eGet(m.bookIsbn), "a novel is a book");
		assertEquals("Frank Herbert", copyOf(herbert).eGet(m.writerName), "writers are copied as before");

		domain.getInteraction().copy(m.novel, CopyPolicy.settingUp((original, c) -> c.eSet(m.bookPages, 1)));
		EObject novelCopy = copyOf(emma);
		assertEquals(1, novelCopy.eGet(m.bookPages), "the nearest class's policy");
		assertEquals("1", novelCopy.eGet(m.bookIsbn), "and only that one");
	}

	private EObject copyOf(EObject original) {
		Command copy = CopyCommand.create(domain, original);
		assertTrue(copy.canExecute());
		copy.execute();
		return (EObject) copy.getResult().iterator().next();
	}

	@Test
	void aPastePolicyRefusesPastesAndChangesWhatComesIn() {
		domain.setInteraction(Interaction.empty().paste(m.library, PastePolicy
				.allowWhen(request -> request.feature() == m.libraryWriters ? "Writers aren't pasted" : null)
				.then((d, owner, pasted) -> {
					CompoundCommand reset = new CompoundCommand();
					pasted.forEach(book -> reset.append(SetCommand.create(d, book, m.bookPages, 0)));
					return reset;
				})));
		domain.setClipboard(new ArrayList<>(List.of(EcoreUtil.copy(dune))));
		Command paste = PasteFromClipboardCommand.create(domain, library, m.libraryBooks);
		assertTrue(paste.canExecute());
		domain.getCommandStack().execute(paste);
		assertEquals(2, m.books(library).size());
		EObject pasted = m.books(library).get(1);
		assertEquals("Dune", pasted.eGet(m.bookTitle));
		assertEquals(0, pasted.eGet(m.bookPages), "changed on the way in");
		assertEquals(412, dune.eGet(m.bookPages));

		domain.getCommandStack().undo();
		assertEquals(List.of(dune), m.books(library), "the paste and its changes are one undo");
		domain.getCommandStack().redo();
		assertEquals(2, m.books(library).size());
		assertEquals(0, m.books(library).get(1).eGet(m.bookPages));

		domain.setClipboard(new ArrayList<>(List.of(EcoreUtil.copy(herbert))));
		Command writers = PasteFromClipboardCommand.create(domain, library, m.libraryWriters);
		assertFalse(writers.canExecute());
		assertEquals("Writers aren't pasted", ((PolicyPasteCommand) writers).whyNot());
	}

	@Test
	void theDomainFollowsTheModelsDeclarationsByDefault() {
		assertFalse(domain.getInteraction().hasPolicies(), "policies are set in code");
		assertInstanceOf(DragAndDropCommand.class, DragAndDropCommand.create(domain, herbert, 0.5f,
				MOVE_OR_LINK, DragAndDropFeedback.DROP_MOVE, List.of(dune)));
	}
}
