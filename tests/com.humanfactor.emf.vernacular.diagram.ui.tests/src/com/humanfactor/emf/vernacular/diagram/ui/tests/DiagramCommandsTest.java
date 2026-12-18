/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.diagram.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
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
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.diagram.ui.DiagramCommands;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramContent;
import com.humanfactor.emf.vernacular.edit.diagram.DiagramDefinition;
import com.humanfactor.emf.vernacular.edit.diagram.EdgeDefinition;

class DiagramCommandsTest {

	private EClass team;
	private EClass person;
	private EAttribute name;
	private EAttribute age;
	private EReference friends;
	private EReference members;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private AdapterFactoryEditingDomain domain;
	private EObject crew;
	private EObject ann;
	private EObject bob;
	private EObject cy;
	private EdgeDefinition friendLines;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EPackage p = f.createEPackage();
		p.setName("people");
		p.setNsURI("urn:test:people");
		p.setNsPrefix("people");
		team = f.createEClass();
		team.setName("Team");
		person = f.createEClass();
		person.setName("Person");
		name = f.createEAttribute();
		name.setName("name");
		name.setEType(EcorePackage.Literals.ESTRING);
		age = f.createEAttribute();
		age.setName("age");
		age.setEType(EcorePackage.Literals.EINT);
		friends = f.createEReference();
		friends.setName("friends");
		friends.setEType(person);
		friends.setUpperBound(-1);
		members = f.createEReference();
		members.setName("members");
		members.setEType(person);
		members.setUpperBound(-1);
		members.setContainment(true);
		person.getEStructuralFeatures().addAll(List.of(name, age, friends));
		team.getEStructuralFeatures().add(members);
		p.getEClassifiers().addAll(List.of(team, person));

		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(person, "{name} ({age})").label(team, "Team"));
		domain = new AdapterFactoryEditingDomain(factory, new BasicCommandStack(), new HashMap<>());
		crew = EcoreUtil.create(team);
		ann = person("Ann");
		bob = person("Bob");
		cy = person("Cy");
		Resource resource = new ResourceImpl(org.eclipse.emf.common.util.URI.createURI("memory:/people"));
		resource.getContents().add(crew);
		domain.getResourceSet().getResources().add(resource);
		friendLines = DiagramDefinition.on(team, "Friends").node("members").edge(person, "friends").build().edges()
				.get(0);
	}

	@AfterEach
	void tearDown() {
		factory.dispose();
		itemProviders.dispose();
	}

	private EObject person(String text) {
		EObject object = EcoreUtil.create(person);
		object.eSet(name, text);
		@SuppressWarnings("unchecked")
		List<EObject> all = (List<EObject>) crew.eGet(members);
		all.add(object);
		return object;
	}

	@SuppressWarnings("unchecked")
	private List<EObject> friendsOf(EObject object) {
		return (List<EObject>) object.eGet(friends);
	}

	private void execute(Command command) {
		assertTrue(command.canExecute());
		domain.getCommandStack().execute(command);
	}

	@Test
	void connectingAddsToAReferenceThatHoldsManyOnce() {
		execute(DiagramCommands.connect(domain, friendLines, ann, bob));
		execute(DiagramCommands.connect(domain, friendLines, ann, cy));
		assertEquals(List.of(bob, cy), friendsOf(ann));
		assertFalse(DiagramCommands.connect(domain, friendLines, ann, bob).canExecute(), "already connected");
		assertFalse(DiagramCommands.connect(domain, friendLines, crew, bob).canExecute(), "a team has no friends");
	}

	@Test
	void movingALinesEndKeepsItsPlaceAndMovingItsStartMovesTheValue() {
		friendsOf(ann).addAll(List.of(bob, cy));
		execute(DiagramCommands.reconnectTarget(domain, new DiagramContent.Edge(ann, bob, friendLines), ann));
		assertEquals(List.of(ann, cy), friendsOf(ann));

		execute(DiagramCommands.reconnectSource(domain, new DiagramContent.Edge(ann, cy, friendLines), bob));
		assertEquals(List.of(ann), friendsOf(ann));
		assertEquals(List.of(cy), friendsOf(bob));

		domain.getCommandStack().undo();
		assertEquals(List.of(ann, cy), friendsOf(ann), "one undo for both halves");
		assertTrue(friendsOf(bob).isEmpty());

		execute(DiagramCommands.disconnect(domain, new DiagramContent.Edge(ann, cy, friendLines)));
		assertEquals(List.of(ann), friendsOf(ann));
	}

	@Test
	void renamingSetsTheFirstAttributeOfTheLabelTemplate() {
		assertSame(name, DiagramCommands.nameAttribute(domain, ann));
		assertEquals("Ann", DiagramCommands.nameText(domain, ann));
		execute(DiagramCommands.rename(domain, ann, "Anne"));
		assertEquals("Anne", ann.eGet(name));
		assertFalse(DiagramCommands.rename(domain, ann, "Anne").canExecute(), "no change");
		assertNull(DiagramCommands.nameAttribute(domain, crew), "a fixed label has nothing to edit");
	}
}
