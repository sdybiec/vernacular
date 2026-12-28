/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatureNotifier;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

class DocumentDerivedFeaturesTest {

	private final TeamModel m = TeamModel.INSTANCE;
	private final List<Object> fullNames = new ArrayList<>();
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private ModelDocument document;

	@TempDir
	Path folder;

	private final AdapterImpl recorder = new AdapterImpl() {
		@Override
		public void notifyChanged(Notification notification) {
			if (notification.getFeature() == m.personFullName) {
				fullNames.add(notification.getNewValue());
			}
		}
	};

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		document = new ModelDocument(m.team, itemProviders, DeletionRules.clearAll());
	}

	@AfterEach
	void tearDown() {
		document.close();
		itemProviders.dispose();
	}

	private URI file(String name) {
		return URI.createFileURI(folder.resolve(name).toString());
	}

	private void set(EObject object, org.eclipse.emf.ecore.EStructuralFeature feature, Object value) {
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(SetCommand.create(domain, object, feature, value));
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.toString());
	}

	@Test
	void anOpenModelNotifiesItsDerivedFeaturesThroughUndoAndReopening() {
		EObject team = m.newTeam("Crew");
		EObject ann = m.newPerson("Ann", "Lee", 30);
		m.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		ann.eAdapters().add(recorder);
		set(ann, m.personFirst, "Anne");
		document.getEditingDomain().getCommandStack().undo();
		assertEquals(List.of("Anne Lee", "Ann Lee"), fullNames, "undo reverts it too");

		ok(document.save());
		document.close();
		ok(document.open(file("crew.team")));
		EObject reopened = m.members(document.getRoot()).get(0);
		assertTrue(reopened != ann, "loaded anew");
		reopened.eAdapters().add(recorder);
		fullNames.clear();
		set(reopened, m.personLast, "Long");
		assertEquals(List.of("Ann Long"), fullNames, "the reopened model is watched");
	}

	@Test
	void aCommandNotifiesEachDerivedFeatureOnceFromBeforeToAfter() {
		EObject team = m.newTeam("Crew");
		EObject ann = m.newPerson("Ann", "Lee", 30);
		m.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		ann.eAdapters().add(recorder);
		EditingDomain domain = document.getEditingDomain();
		CompoundCommand rename = new CompoundCommand("Rename");
		rename.append(SetCommand.create(domain, ann, m.personFirst, "Amy"));
		rename.append(SetCommand.create(domain, ann, m.personLast, "Long"));
		assertTrue(document.getModelAccess().execute(rename));
		assertEquals(List.of("Amy Long"), fullNames, "no value in between");
		domain.getCommandStack().undo();
		assertEquals(List.of("Amy Long", "Ann Lee"), fullNames, "undo is one batch too");
		domain.getCommandStack().redo();
		assertEquals(List.of("Amy Long", "Ann Lee", "Amy Long"), fullNames, "and redo");
	}

	@Test
	void derivedFeaturesCanBeDeclaredInCode() {
		document.setDerivedFeatures(DerivedFeatures.empty().dependsOn(m.personInitials, "first"));
		EObject team = m.newTeam("Crew");
		EObject ann = m.newPerson("Ann", "Lee", 30);
		m.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		List<Object> initials = new ArrayList<>();
		ann.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getFeature() instanceof org.eclipse.emf.ecore.EStructuralFeature feature
						&& feature.isDerived()) {
					initials.add(feature.getName() + "=" + notification.getNewValue());
				}
			}
		});
		set(ann, m.personFirst, "Zoe");
		assertEquals(List.of("initials=ZL"), initials, "only what the code declares");
	}

	@Test
	void aBehaviorComputesDerivedValuesAndNotifiesWhatTheyRead() {
		Behavior behavior = Behavior.create().derived(m.personInitials,
				p -> initial(p.eGet(m.personFirst)) + initial(p.eGet(m.personLast)), "first, last");
		assertEquals(List.of(), document.setBehavior(behavior), "a dynamic model takes every registration");
		assertEquals(behavior, document.getBehavior());
		EObject team = m.newTeam("Crew");
		EObject ann = m.newPerson("Ann", "Lee", 30);
		m.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		List<Object> initials = new ArrayList<>();
		ann.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getFeature() == m.personInitials) {
					initials.add(notification.getNewValue());
				}
			}
		});
		set(ann, m.personLast, "Kay");
		assertEquals(List.of("AK"), initials, "the paths it registered are watched");
	}

	@Test
	void reactionsFollowACommandInItsBatchAndUndoWithIt() {
		document.setBehavior(Behavior.create().react(m.personFirst,
				(domain, person, change) -> SetCommand.create(domain, person, m.personLast, "Changed")));
		EObject team = m.newTeam("Crew");
		EObject ann = m.newPerson("Ann", "Lee", 30);
		m.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		ann.eAdapters().add(recorder);
		set(ann, m.personFirst, "Amy");
		assertEquals("Changed", ann.eGet(m.personLast));
		// With transactions, reactions run as triggers as the transaction commits, after the command's batch.
		boolean ownBatch = document.getDomains() == DocumentDomains.STANDARD;
		assertEquals(ownBatch ? List.of("Amy Changed") : List.of("Amy Lee", "Amy Changed"), fullNames,
				"the reaction is in the command's batch without transactions, and after it with them");
		fullNames.clear();
		document.getEditingDomain().getCommandStack().undo();
		assertEquals(List.of("Ann", "Lee"), List.of(ann.eGet(m.personFirst), ann.eGet(m.personLast)),
				"one Undo reverts both");
		assertEquals("Ann Lee", fullNames.get(fullNames.size() - 1));
		if (ownBatch) {
			assertEquals(List.of("Ann Lee"), fullNames, "and in one batch");
		}
		document.getEditingDomain().getCommandStack().redo();
		assertEquals("Changed", ann.eGet(m.personLast));
	}

	/** As a loan does that is overdue once its day has passed. */
	@Test
	void valuesFromOutsideTheModelAreNotifiedWhenAskedFor() {
		int[] year = { 2026 };
		document.recomputeDerivedFeatures(); // with nothing open
		document.setBehavior(Behavior.create().derived(m.personInitials,
				p -> initial(p.eGet(m.personFirst)) + year[0], "first"));
		EObject team = m.newTeam("Crew");
		EObject ann = m.newPerson("Ann", "Lee", 30);
		m.members(team).add(ann);
		ok(document.createNew(file("crew.team"), team));
		ok(document.save());
		List<String> changes = new ArrayList<>();
		ann.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (!notification.isTouch()) {
					changes.add(notification.getOldStringValue() + " -> " + notification.getNewStringValue());
				}
			}
		});
		document.recomputeDerivedFeatures();
		assertEquals(List.of(), changes, "nothing differs");
		year[0] = 2027;
		document.recomputeDerivedFeatures();
		assertEquals(List.of("A2026 -> A2027"), changes);
		org.junit.jupiter.api.Assertions.assertFalse(document.isDirty(), "it isn't a change to the model");
	}

	private static String initial(Object name) {
		return name instanceof String text && !text.isEmpty() ? text.substring(0, 1) : "";
	}

	@Test
	void modelsWithoutDerivedFeaturesAreNotWatched() {
		LibraryModel library = LibraryModel.INSTANCE;
		ModelDocument plain = new ModelDocument(library.library, itemProviders, DeletionRules.clearAll());
		try {
			ok(plain.createNew(file("city.library"), library.newLibrary("City")));
			assertTrue(plain.getRoot().eAdapters().stream().noneMatch(DerivedFeatureNotifier.class::isInstance));
		} finally {
			plain.close();
		}
	}
}
