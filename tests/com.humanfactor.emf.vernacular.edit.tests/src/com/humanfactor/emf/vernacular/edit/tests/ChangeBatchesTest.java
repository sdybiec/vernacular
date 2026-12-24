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
import static org.junit.jupiter.api.Assertions.assertSame;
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
import com.humanfactor.emf.vernacular.expression.dependency.ChangeBatches;
import com.humanfactor.emf.vernacular.expression.dependency.Dependencies;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

/** The dependency engine: updates wait for the end of a batch, and run once. */
class ChangeBatchesTest {

	private final TeamModel m = TeamModel.INSTANCE;
	private final List<String> log = new ArrayList<>();
	private ResourceSet resourceSet;
	private ChangeBatches batches;
	private EObject team;
	private EObject ann;
	private EObject bob;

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
		batches = ChangeBatches.install(resourceSet);
	}

	@AfterEach
	void tearDown() {
		resourceSet.eAdapters().remove(batches);
	}

	// The batches themselves

	@Test
	void updatesWaitForTheOutermostBatchToEnd() {
		batches.begin();
		batches.begin();
		batches.update("a", () -> log.add("a"));
		batches.end();
		assertEquals(List.of(), log, "an inner batch does not run them");
		batches.end();
		assertEquals(List.of("a"), log);
		assertFalse(batches.isOpen());
	}

	@Test
	void anUpdateWithAKeyAlreadyWaitingIsNotAddedAgain() {
		batches.run(() -> {
			batches.update("a", () -> log.add("first"));
			batches.update("b", () -> log.add("b"));
			batches.update("a", () -> log.add("second"));
		});
		assertEquals(List.of("first", "b"), log, "in the order first added");
	}

	@Test
	void updatesAddedByUpdatesRunInTheSameBatch() {
		batches.run(() -> batches.update("a", () -> {
			log.add("a");
			batches.update("b", () -> log.add("b"));
		}));
		assertEquals(List.of("a", "b"), log);
	}

	@Test
	void updatesInACycleStop() {
		Runnable[] again = new Runnable[1];
		again[0] = () -> {
			log.add("x");
			batches.update("x", again[0]);
		};
		batches.run(() -> batches.update("x", again[0]));
		assertEquals(8, log.size(), "a few rounds at most");
	}

	@Test
	void updateOnceSkipsWhatAlreadyRanInTheBatch() {
		batches.run(() -> batches.update("a", () -> {
			log.add("a");
			batches.updateOnce("a", () -> log.add("again"));
		}));
		assertEquals(List.of("a"), log);
	}

	@Test
	void aFailingUpdateDoesNotStopTheOthers() {
		IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> batches.run(() -> {
			batches.update("a", () -> {
				throw new IllegalStateException("a failed");
			});
			batches.update("b", () -> log.add("b"));
		}));
		assertEquals("a failed", thrown.getMessage());
		assertEquals(List.of("b"), log);
		assertFalse(batches.isOpen());
	}

	@Test
	void endingWithNoBatchOpenIsAMistake() {
		assertThrows(IllegalStateException.class, batches::end);
	}

	@Test
	void withNoBatchOpenAnUpdateRunsAtOnce() {
		batches.update("a", () -> log.add("a"));
		assertEquals(List.of("a"), log);
	}

	@Test
	void objectsFindTheBatchesOfTheirResourceSet() {
		assertSame(batches, ChangeBatches.of(ann));
		assertSame(batches, ChangeBatches.install(resourceSet), "installed once");
		assertTrue(batches.isInstalled());
		EObject loose = m.newPerson("Cy", "Moe", 20);
		assertFalse(ChangeBatches.of(loose).isInstalled(), "an object in no resource set has its own");
	}

	// What depends on the model

	@Test
	void dependenciesCallBackOncePerBatch() {
		Dependencies dependencies = new Dependencies();
		try {
			dependencies.watch(team, List.of(ModelPath.parse(m.team, "members.age")), () -> log.add("changed"));
			batches.run(() -> {
				ann.eSet(m.personAge, 31);
				bob.eSet(m.personAge, 41);
				assertEquals(List.of(), log, "not while the batch is open");
			});
			assertEquals(List.of("changed"), log);
		} finally {
			dependencies.dispose();
		}
		assertFalse(dependencies.isWatching());
	}

	@Test
	void dependenciesFollowWhatTheBatchAdded() {
		Dependencies dependencies = new Dependencies();
		try {
			dependencies.watch(team, List.of(ModelPath.parse(m.team, "members.age")), () -> log.add("changed"));
			EObject cy = m.newPerson("Cy", "Moe", 20);
			batches.run(() -> m.members(team).add(cy));
			log.clear();
			cy.eSet(m.personAge, 21);
			assertEquals(List.of("changed"), log, "the new member is watched");
		} finally {
			dependencies.dispose();
		}
	}

	@Test
	void derivedFeaturesNotifyOncePerBatchFromBeforeToAfter() {
		List<String> changes = new ArrayList<>();
		DerivedFeatureNotifier notifier = DerivedFeatures.fromAnnotations().attach(resourceSet);
		AdapterImpl recorder = new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getFeature() instanceof EStructuralFeature feature && feature.isDerived()) {
					changes.add(feature.getName() + ": " + notification.getOldValue() + " -> "
							+ notification.getNewValue());
				}
			}
		};
		try {
			ann.eAdapters().add(recorder);
			team.eAdapters().add(recorder);
			batches.run(() -> {
				ann.eSet(m.personFirst, "Amy");
				ann.eSet(m.personLast, "Long");
				bob.eSet(m.personAge, 41);
				assertEquals(List.of(), changes, "nothing while the batch is open");
			});
			assertTrue(changes.contains("fullName: Ann Lee -> Amy Long"), changes.toString());
			assertTrue(changes.contains("totalAge: 70 -> 71"), changes.toString());
			assertEquals(1, changes.stream().filter(c -> c.startsWith("fullName:")).count(), "no value in between");
		} finally {
			notifier.detach();
		}
	}

	@Test
	void labelsUpdateOncePerBatch() {
		ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
		PresentationAdapterFactory factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.person, "{first} {last}").label(m.team, "{name}: {members}"));
		try {
			IItemLabelProvider teamLabels = (IItemLabelProvider) factory.adapt(team, IItemLabelProvider.class);
			assertEquals("Crew: Ann Lee, Bob Kay", teamLabels.getText(team));
			List<Object> updated = new ArrayList<>();
			factory.addListener(notification -> {
				if (notification instanceof ViewerNotification viewer && viewer.isLabelUpdate()) {
					updated.add(viewer.getElement());
				}
			});
			batches.run(() -> {
				ann.eSet(m.personFirst, "Amy");
				ann.eSet(m.personLast, "Long");
				bob.eSet(m.personFirst, "Rob");
				assertEquals(List.of(), updated, "nothing while the batch is open");
			});
			assertEquals(1, updated.stream().filter(e -> e == ann).count(), updated.toString());
			assertEquals(1, updated.stream().filter(e -> e == bob).count(), updated.toString());
			assertEquals(1, updated.stream().filter(e -> e == team).count(), "the team shows both, once");
			assertEquals("Crew: Amy Long, Rob Kay", teamLabels.getText(team));
		} finally {
			factory.dispose();
			itemProviders.dispose();
		}
	}
}
