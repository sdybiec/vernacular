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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.resource.ResourceItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.policy.DropChoices;
import com.humanfactor.emf.vernacular.edit.policy.DropChoices.Choice;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy.Drop;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Without dragging, an element offers what a drop on, before and after it would do. */
class DropChoicesTest {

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
		m.writers(library).addAll(List.of(herbert, austen));
		m.books(library).add(dune);
		resource.getContents().add(library);
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	private DropChoices choices() {
		return new DropChoices(domain, itemProviders);
	}

	private List<String> labels(Object target, Object... objects) {
		return choices().of(target, List.of(objects)).stream().map(Choice::label).toList();
	}

	@Test
	void offersWhatIsNotRefused() {
		String name = choices().getName(List.of(austen));
		List<String> labels = labels(austen, herbert);
		assertTrue(labels.containsAll(List.of("Move Before " + name, "Move After " + name, "Copy Before " + name,
				"Copy After " + name)), labels.toString());
		assertTrue(!labels.contains("Move Here"), "a writer holds no writers");
		Choice after = choices().of(austen, List.of(herbert)).stream()
				.filter(choice -> choice.label().equals("Move After " + name)).findFirst().orElseThrow();
		domain.getCommandStack().execute(after.createCommand(domain));
		assertEquals(List.of(austen, herbert), m.writers(library));
		assertSame(library, herbert.eContainer());
		domain.getCommandStack().undo();
		assertEquals(List.of(herbert, austen), m.writers(library));

		assertEquals(List.of("Copy Here"), labels(library, dune), "it is there already");
		assertEquals(List.of(), labels(herbert, herbert, austen, library).stream().filter(l -> l.startsWith("Move")).toList());
		assertEquals(List.of(), labels(library));
	}

	@Test
	void aPolicyThatDecidesTheSameEverywhereGivesOneChoice() {
		domain.setInteraction(Interaction.empty().drop(m.writer, request -> request.objects().get(0).eClass() != m.book
				? Drop.refuse()
				: Drop.link(SetCommand.create(request.domain(), request.objects().get(0), m.bookAuthor, request.target()))));
		assertEquals(List.of("Link Here"), labels(herbert, dune));
		assertEquals(List.of(), labels(herbert, austen));
		assertEquals("they are already there", choices().getRefusal(library, List.of(dune)));
	}

	@Test
	void saysWhyNothingCanBeDone() {
		String name = choices().getName(List.of(herbert));
		assertEquals(name + " can't go inside itself", choices().getRefusal(herbert, List.of(herbert)));
		assertEquals(name + " has no place for 2 Books", choices().getRefusal(herbert, List.of(dune, m.newBook("Emma"))));
		VernacularCommands.of(domain).addGuard(object -> object == library ? "locked by Bo" : null);
		assertEquals(List.of(), labels(library, dune));
		assertEquals(choices().getName(List.of(library)) + " is locked by Bo", choices().getRefusal(library, List.of(dune)));
	}
}
