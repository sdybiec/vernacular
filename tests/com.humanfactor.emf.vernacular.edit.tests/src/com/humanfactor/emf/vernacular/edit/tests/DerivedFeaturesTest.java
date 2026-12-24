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

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.ViewerNotification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatureNotifier;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

class DerivedFeaturesTest {

	private final TeamModel m = TeamModel.INSTANCE;
	private final List<String> changes = new ArrayList<>();
	private ResourceSet resourceSet;
	private EObject team;
	private EObject ann;
	private EObject bob;
	private DerivedFeatureNotifier notifier;

	/** Records each notification of a derived feature, as "owner.feature: old -> new". */
	private final AdapterImpl recorder = new AdapterImpl() {
		@Override
		public void notifyChanged(Notification notification) {
			if (notification.getFeature() instanceof EStructuralFeature feature && feature.isDerived()) {
				changes.add(name((EObject) notification.getNotifier()) + "." + feature.getName() + ": "
						+ notification.getOldValue() + " -> " + notification.getNewValue());
			}
		}
	};

	private String name(EObject object) {
		if (object.eClass() == m.person) {
			return (String) object.eGet(m.personFirst);
		}
		return (String) object.eGet(object.eClass() == m.team ? m.teamName : m.folderName);
	}

	@BeforeEach
	void setUp() {
		resourceSet = new ResourceSetImpl();
		Resource resource = new ResourceImpl(URI.createURI("test:team"));
		resourceSet.getResources().add(resource);
		team = m.newTeam("Crew");
		ann = m.newPerson("Ann", "Lee", 30);
		bob = m.newPerson("Bob", "Kay", 40);
		m.members(team).addAll(List.of(ann, bob));
		resource.getContents().add(team);
		notifier = DerivedFeatures.fromAnnotations().attach(resourceSet);
		for (EObject object : List.of(team, ann, bob)) {
			object.eAdapters().add(recorder);
		}
	}

	@AfterEach
	void tearDown() {
		notifier.detach();
	}

	@Test
	void readsPathsFromAnnotationsOrCode() {
		DerivedFeatures features = DerivedFeatures.fromAnnotations();
		assertEquals("[first, last]", features.getDependencies(m.personFullName).toString());
		assertEquals("[parent*.name]", features.getDependencies(m.folderPath).toString());
		assertEquals(List.of(), features.getDependencies(m.personInitials), "nothing declared");
		assertEquals(List.of(m.personFullName, m.personGreeting, m.personBuddyName),
				features.getDerivedFeatures(m.person));
		assertTrue(features.declaresAny(m.ePackage));

		DerivedFeatures code = DerivedFeatures.empty().dependsOn(m.personInitials, "first, last");
		assertEquals(List.of(m.personInitials), code.getDerivedFeatures(m.person), "annotations ignored");
		assertFalse(DerivedFeatures.empty().declaresAny(m.ePackage));
		assertThrows(IllegalArgumentException.class, () -> DerivedFeatures.empty().dependsOn(m.personFirst, "last"),
				"not derived");
	}

	@Test
	void pathsAreCheckedAgainstTheModel() {
		assertEquals("[members.age, folders.parent*.name]",
				ModelPath.parseList(m.team, "members.age, folders.parent*.name").toString());
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parseList(m.person, "first, middle"));
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parseList(m.person, "first.length"),
				"attributes end a path");
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parseList(m.person, "first*"),
				"only references repeat");
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parseList(m.team, "members*"),
				"a person has no members");
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parseList(m.team, "members."));
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parseList(m.team, " , "));
	}

	@Test
	void notifiesWhenAValueItIsComputedFromChanges() {
		ann.eSet(m.personFirst, "Anne");
		assertEquals(List.of("Anne.fullName: Ann Lee -> Anne Lee", "Anne.greeting: Hello, Ann Lee -> Hello, Anne Lee"),
				changes, "and what is derived from it in turn");
		changes.clear();
		ann.eSet(m.personAge, 31);
		assertEquals(List.of("Crew.totalAge: 70 -> 71"), changes, "only features computed from it");
		changes.clear();
		ann.eSet(m.personFirst, "Anne");
		ann.eSet(m.personLast, "Lee");
		assertEquals(List.of(), changes, "no change, no notification");
	}

	@Test
	void followsListsAsTheyChange() {
		EObject cy = m.newPerson("Cy", "Ng", 20);
		m.members(team).add(cy);
		assertEquals(List.of("Crew.size: 2 -> 3", "Crew.totalAge: 70 -> 90"), changes);
		changes.clear();
		cy.eSet(m.personAge, 25);
		assertEquals(List.of("Crew.totalAge: 90 -> 95"), changes, "a new member is watched");
		changes.clear();
		m.members(team).remove(cy);
		assertEquals(List.of("Crew.size: 3 -> 2", "Crew.totalAge: 95 -> 70"), changes);
		changes.clear();
		cy.eSet(m.personAge, 50);
		assertEquals(List.of(), changes, "a removed member is not");
		assertTrue(cy.eAdapters().isEmpty(), "and nothing is left on it");
	}

	@Test
	void followsReferencesToOtherObjects() {
		ann.eSet(m.personBuddy, bob);
		assertEquals(List.of("Ann.buddyName: null -> Bob Kay"), changes);
		changes.clear();
		bob.eSet(m.personLast, "King");
		assertTrue(changes.contains("Ann.buddyName: Bob Kay -> Bob King"), changes.toString());
	}

	@Test
	void followsRepeatedReferences() {
		EObject root = m.newFolder("root", null);
		EObject docs = m.newFolder("docs", root);
		EObject notes = m.newFolder("notes", docs);
		m.folders(team).addAll(List.of(root, docs, notes));
		notes.eAdapters().add(recorder);
		root.eSet(m.folderName, "home");
		assertEquals(List.of("notes.path: root/docs/notes -> home/docs/notes"), changes);
		changes.clear();
		notes.eSet(m.folderParent, root);
		assertEquals(List.of("notes.path: home/docs/notes -> home/notes"), changes);
		changes.clear();
		docs.eSet(m.folderName, "papers");
		assertEquals(List.of(), changes, "no longer on its path");
	}

	@Test
	void featuresDerivedFromEachOtherDoNotLoop() {
		notifier.detach();
		notifier = DerivedFeatures.empty().dependsOn(m.personFullName, "first, greeting")
				.dependsOn(m.personGreeting, "fullName").attach(resourceSet);
		ann.eSet(m.personFirst, "Anne");
		assertEquals(List.of("Anne.fullName: Ann Lee -> Anne Lee", "Anne.greeting: Hello, Ann Lee -> Hello, Anne Lee"),
				changes);
	}

	@Test
	void stopsWhenDetached() {
		notifier.detach();
		ann.eSet(m.personFirst, "Anne");
		m.members(team).add(m.newPerson("Cy", "Ng", 20));
		assertEquals(List.of(), changes);
		for (EObject object : List.of(team, ann, bob)) {
			assertEquals(List.of(recorder), object.eAdapters(), "nothing is left on the model");
		}
	}

	@Test
	void labelsShowingADerivedFeatureFollowIt() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		PresentationAdapterFactory factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.person, "{fullName}"));
		try {
			IItemLabelProvider labels = (IItemLabelProvider) factory.adapt(ann, IItemLabelProvider.class);
			assertEquals("Ann Lee", labels.getText(ann));
			List<Object> updated = new ArrayList<>();
			factory.addListener(notification -> {
				if (notification instanceof ViewerNotification viewer && viewer.isLabelUpdate()) {
					updated.add(viewer.getElement());
				}
			});
			ann.eSet(m.personLast, "Long");
			assertTrue(updated.contains(ann), "the label is updated");
			assertEquals("Ann Long", labels.getText(ann));
		} finally {
			factory.dispose();
			itemProviders.dispose();
		}
	}
}
