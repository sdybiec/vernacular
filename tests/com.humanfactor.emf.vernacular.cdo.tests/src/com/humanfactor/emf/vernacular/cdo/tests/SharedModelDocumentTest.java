/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflict.Resolution;
import com.humanfactor.emf.bindery.core.EDocumentEngines;

/**
 * A model document over a model shared through a CDO server: another user's
 * commits arrive as one change batch, without reactions or undo entries;
 * Undo and Redo are off while objects are in conflict; objects another user
 * deletes leave the model; and transactional domains are refused.
 */
class SharedModelDocumentTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private URI uri;
	/** Sam's client, through a model document. */
	private EDocumentEngines mine;
	/** Dana's client, through Bindery directly. */
	private EDocumentEngines theirs;
	private ModelDocument document;
	private EDocument other;
	private final List<String> heard = new CopyOnWriteArrayList<>();
	private CountDownLatch changed;

	@BeforeAll
	static void registerModel() {
		// CDO finds a dynamic model's package in the global registry.
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() throws Exception {
		server = new CdoTestServer("repo");
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client();
		theirs = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setEngines(mine);
		document.addListener(new DocumentListener() {
			@Override
			public void changedByOthers(ModelDocument d) {
				heard.add("changedByOthers");
				changed.countDown();
			}

			@Override
			public void conflictsChanged(ModelDocument d, boolean conflicts) {
				heard.add("conflicts " + conflicts);
			}
		});
		changed = new CountDownLatch(1);
	}

	@AfterEach
	void tearDown() {
		document.close();
		if (other != null && other.isOpen()) {
			try {
				other.close(EDocument.UnsavedChanges.DISCARD, null, null);
			} catch (Exception e) {
				// Closing on the way out
			}
		}
		CdoTestServer.dispose(mine);
		CdoTestServer.dispose(theirs);
		server.close();
	}

	/** Sam creates the shared crew with Ann Lee in it; Dana opens it. */
	private EObject shareAnn() throws Exception {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(document.createNew(uri, team));
		other = theirs.open(uri, Map.of(), null);
		return M.members(document.getRoot()).get(0);
	}

	private EObject theirAnn() {
		return M.members(other.getRoot()).get(0);
	}

	/** Dana changes features of her Ann in one commit. */
	private void theyCommit(Object... featuresAndValues) throws Exception {
		EObject ann = theirAnn();
		for (int i = 0; i < featuresAndValues.length; i += 2) {
			EStructuralFeature feature = (EStructuralFeature) featuresAndValues[i];
			other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), ann, feature, featuresAndValues[i + 1]));
		}
		other.save(null, null);
		assertTrue(changed.await(10, TimeUnit.SECONDS), "Dana's commit reached Sam's document");
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	@Test
	void aSharedModelIsShared() throws Exception {
		shareAnn();

		assertTrue(document.isShared());
		assertFalse(document.hasConflicts());
	}

	@Test
	void anotherUsersCommitIsOneBatch() throws Exception {
		EObject ann = shareAnn();
		List<Object> fullNames = new CopyOnWriteArrayList<>();
		ann.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getFeature() == M.personFullName) {
					fullNames.add(notification.getNewValue());
				}
			}
		});

		theyCommit(M.personFirst, "Amy", M.personLast, "Kay");

		assertEquals(List.of("Amy Kay"), fullNames, "the full name is updated once, from before to after");
		assertEquals(List.of("changedByOthers"), heard);
		assertFalse(document.isDirty(), "nothing to save");
		assertFalse(document.getEditingDomain().getCommandStack().canUndo(), "no undo entry");
	}

	@Test
	void reactionsDontRunForAnotherUsersCommit() throws Exception {
		document.setBehavior(Behavior.create().react(M.personFirst,
				(domain, person, change) -> SetCommand.create(domain, person, M.personLast, "Changed")));
		EObject ann = shareAnn();

		theyCommit(M.personFirst, "Amy");

		assertEquals("Amy", ann.eGet(M.personFirst));
		assertEquals("Lee", ann.eGet(M.personLast), "Dana's application ran its reactions");
		assertFalse(document.getEditingDomain().getCommandStack().canUndo());

		set(ann, M.personFirst, "Ada");
		assertEquals("Changed", ann.eGet(M.personLast), "Sam's own changes still react");
	}

	@Test
	void undoIsOffWhileObjectsAreInConflict() throws Exception {
		EObject ann = shareAnn();
		set(ann, M.personFirst, "Mine");
		assertTrue(document.getEditingDomain().getCommandStack().canUndo());

		theyCommit(M.personFirst, "Theirs");

		assertTrue(document.hasConflicts());
		assertEquals(List.of("conflicts true", "changedByOthers"), heard, "the conflicts first, so views see them");
		assertFalse(document.getEditingDomain().getCommandStack().canUndo(), "Undo is off");
		document.getEditingDomain().getCommandStack().undo();
		assertEquals("Mine", ann.eGet(M.personFirst), "and does nothing");

		document.getEDocument().getConflicts().resolve(Map.of(ann, Resolution.KEEP_MINE), null);

		assertFalse(document.hasConflicts(), "resolving empties the command stack, which shows the conflicts gone");
		assertEquals("conflicts false", heard.get(heard.size() - 1));
		set(ann, M.personLast, "Kay");
		assertTrue(document.getEditingDomain().getCommandStack().canUndo(), "Undo is back");
	}

	@Test
	void anObjectAnotherUserDeletesLeavesTheModel() throws Exception {
		EObject ann = shareAnn();
		EObject team = other.getRoot();
		Command remove = RemoveCommand.create(other.getEditingDomain(), team, M.teamMembers, theirAnn());
		other.getCommandStack().execute(remove);
		other.save(null, null);
		assertTrue(changed.await(10, TimeUnit.SECONDS));

		assertNull(ann.eResource(), "views see it has left the model");
		assertEquals(List.of(), M.members(document.getRoot()));
	}

	@Test
	void transactionalDomainsAreRefusedForASharedModel() throws Exception {
		EDocument created = mine.create(uri, M.newTeam("Crew"), Map.of(), null);
		created.close(EDocument.UnsavedChanges.DISCARD, null, null);
		document.setDomains(new TransactionalDomains());

		Diagnostic opened = document.open(uri);

		assertEquals(Diagnostic.ERROR, opened.getSeverity());
		assertTrue(opened.getMessage().contains("shared"), opened.getMessage());
		assertFalse(document.isOpen());
	}

	private static void ok(Diagnostic diagnostic) {
		assertSame(Diagnostic.OK_INSTANCE, diagnostic, diagnostic.getMessage());
	}
}
