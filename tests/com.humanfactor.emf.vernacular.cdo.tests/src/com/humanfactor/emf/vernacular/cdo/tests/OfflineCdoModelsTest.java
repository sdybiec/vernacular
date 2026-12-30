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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Outcome;
import com.humanfactor.emf.vernacular.cdo.ui.CdoOffline;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflict.Resolution;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocument;

/**
 * A model on a CDO server worked on offline, in a local copy of its
 * repository (the offline mode of Bindery's CDO engine), with Vernacular's
 * offline actions, which it shares with Vellum, and not the online ones.
 */
@ExtendWith(NamedControls.class)
class OfflineCdoModelsTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private Path folder;
	private CdoTestServer server;
	private URI uri;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private ModelDocument document;
	private DocumentActions actions;
	private OfflineActions offline;
	private SharedModels shared;
	private EDocument other;

	private final ConcurrentLinkedQueue<Runnable> displayQueue = new ConcurrentLinkedQueue<>();
	private final List<ConflictChoices> resolverAsked = new CopyOnWriteArrayList<>();
	private Function<ConflictChoices, Outcome> resolverAnswer = choices -> Outcome.CANCEL;
	private final List<String> asked = new CopyOnWriteArrayList<>();
	private final List<EDocumentEngine> offered = new CopyOnWriteArrayList<>();
	private URI chosen;
	private final CountDownLatch outOfDate = new CountDownLatch(1);
	private final CountDownLatch changed = new CountDownLatch(1);

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() throws Exception {
		folder = Files.createTempDirectory("vernacular-cdo-offline");
		server = new CdoTestServer("repo", true, false, true);
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client(folder.resolve("sam").toFile());
		theirs = CdoTestServer.client(folder.resolve("dana").toFile());
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		document.setEngines(mine);
		document.addListener(new DocumentListener() {
			@Override
			public void serverChanged(ModelDocument d) {
				outOfDate.countDown();
			}

			@Override
			public void changedByOthers(ModelDocument d) {
				changed.countDown();
			}
		});
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		offline = OfflineActions.install(document, actions, displayQueue::add)
				.setConflictResolver((shell, choices, name) -> {
					resolverAsked.add(choices);
					return resolverAnswer.apply(choices);
				});
		shared = SharedModels.install(document, actions, displayQueue::add);
	}

	@AfterEach
	void tearDown() throws Exception {
		offline.dispose();
		shared.dispose();
		actions.dispose();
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

	private final class Answers implements Interaction {
		@Override
		public URI chooseToOpen(Shell shell, List<String> extensions) {
			return null;
		}

		@Override
		public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
			return null;
		}

		@Override
		public Answer askToSave(Shell shell, String name) {
			return Answer.DISCARD;
		}

		@Override
		public void showError(Shell shell, String title, Diagnostic diagnostic) {
			asked.add("error " + title + ": " + diagnostic.getMessage());
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			return Decision.CONTINUE;
		}

		@Override
		public URI chooseShared(Shell shell, List<EDocumentEngine> engines) {
			offered.addAll(engines);
			return chosen;
		}
	}

	/** Dana puts the crew with Ann Lee in it on the server, online; Sam opens it offline. */
	private EObject checkOutAnn() throws Exception {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		other = theirs.create(uri, team, Map.of(), null);
		ok(OfflineModels.checkout(document, uri));
		drain();
		return M.members(document.getRoot()).get(0);
	}

	/** Dana changes a feature of her Ann and commits, online. */
	private void theyCommit(EStructuralFeature feature, Object value) throws Exception {
		EObject ann = M.members(other.getRoot()).get(0);
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), ann, feature, value));
		other.save(Map.of(), null);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	/** What the server holds now, as a third user would open it. */
	private Object onServer(EStructuralFeature feature) throws Exception {
		EDocumentEngines third = CdoTestServer.client();
		try {
			EDocument fresh = third.open(uri, Map.of(EDocument.OPTION_READ_ONLY, true), null);
			try {
				return M.members(fresh.getRoot()).get(0).eGet(feature);
			} finally {
				fresh.close(EDocument.UnsavedChanges.DISCARD, null, null);
			}
		} finally {
			CdoTestServer.dispose(third);
		}
	}

	/** Runs what was handed to the display thread, as the display would. */
	private void drain() {
		for (Runnable next; (next = displayQueue.poll()) != null;) {
			next.run();
		}
	}

	@Test
	void theCdoEnginesOfflineModeHasABinding() {
		assertTrue(OfflineModels.getEngines().stream().anyMatch(CdoOffline.class::isInstance),
				"contributed to com.humanfactor.emf.vernacular.app.offlineEngines");
		assertInstanceOf(CdoOffline.class, OfflineModels.forScheme("cdo"));
	}

	@Test
	void openFromServerOpensALocalCopy() throws Exception {
		EObject team = M.newTeam("Crew");
		other = theirs.create(uri, team, Map.of(), null);
		assertTrue(offline.getOpenFromServerAction().isEnabled(), "a CDO engine is registered");
		chosen = uri;

		offline.getOpenFromServerAction().run();
		drain();

		assertTrue(offered.stream().anyMatch(engine -> engine == mine.findEngine("cdo").orElseThrow()));
		assertTrue(OfflineModels.isOffline(document), asked.toString());
		assertTrue(((CdoDocument) document.getEDocument()).isOffline());
		assertFalse(document.getOptions().containsKey(com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine.OPTION_OFFLINE),
				"the document's own options are as they were");
	}

	@Test
	void saveKeepsChangesLocalAndCommitSendsThem() throws Exception {
		EObject ann = checkOutAnn();
		assertFalse(OfflineModels.hasAccess(document), "CDO keeps no roles on a document");
		assertFalse(actions.getSaveActions().contains(offline.getAccessAction()), "so the File menu has no Access...");
		assertFalse(offline.getCommitAction().isEnabled(), "nothing to commit");
		assertTrue(offline.getUpdateAction().isEnabled());

		set(ann, M.personFirst, "Anne");
		ok(document.save());
		drain();

		assertTrue(OfflineModels.isCommitNeeded(document), "saved, not yet committed");
		assertEquals("Ann", onServer(M.personFirst), "Save keeps changes in the local copy");
		assertTrue(offline.getCommitAction().isEnabled());

		offline.getCommitAction().run();
		drain();

		assertEquals(List.of(), asked);
		assertFalse(OfflineModels.isCommitNeeded(document));
		assertEquals("Anne", onServer(M.personFirst));
	}

	@Test
	void theOnlineActionsLeaveALocalCopyAlone() throws Exception {
		EObject ann = checkOutAnn();
		set(ann, M.personFirst, "Anne");
		shared.refresh();

		assertTrue(document.isDirty());
		assertFalse(shared.getCommitAction().isEnabled(), "Commit online would save to the server");
		assertFalse(shared.getRollbackAction().isEnabled());
		assertFalse(shared.getHistoryAction().isEnabled(), "history belongs to the online mode");
		assertTrue(offline.getCommitAction().isEnabled());
	}

	@Test
	void updateBringsOthersCommitsInAndClearsOutOfDate() throws Exception {
		checkOutAnn();
		theyCommit(M.personLast, "Lee-Park");

		assertTrue(outOfDate.await(10, TimeUnit.SECONDS), "the server has a newer commit");
		drain();
		assertTrue(OfflineModels.isOutOfDate(document));

		offline.getUpdateAction().run();
		assertTrue(changed.await(10, TimeUnit.SECONDS), "listeners hear changedByOthers");
		drain();

		assertEquals(List.of(), asked);
		assertEquals("Lee-Park", M.members(document.getRoot()).get(0).eGet(M.personLast));
		assertFalse(OfflineModels.isOutOfDate(document));
		assertFalse(document.isDirty(), "others' changes aren't mine to save");
	}

	@Test
	void aConflictingUpdateAsksWhatToKeep() throws Exception {
		EObject ann = checkOutAnn();
		set(ann, M.personFirst, "Anne");
		ok(document.save());
		theyCommit(M.personFirst, "Annie");
		assertTrue(outOfDate.await(10, TimeUnit.SECONDS));
		drain();
		resolverAnswer = choices -> {
			choices.getRows().forEach(row -> choices.choose(row.element(), Resolution.KEEP_MINE));
			return Outcome.RESOLVE;
		};

		offline.getUpdateAction().run();
		drain();

		assertEquals(1, resolverAsked.size(), "asked once, without Roll Back");
		assertFalse(resolverAsked.get(0).isRollBackOffered());
		assertFalse(document.hasConflicts(), asked.toString());
		assertEquals("Anne", M.members(document.getRoot()).get(0).eGet(M.personFirst), "mine kept");
		assertTrue(OfflineModels.isCommitNeeded(document), "my kept change is still to commit");

		ok(OfflineModels.commit(document));
		assertEquals("Anne", onServer(M.personFirst));
	}

	@Test
	void aCommitBehindTheServerIsRefused() throws Exception {
		EObject ann = checkOutAnn();
		theyCommit(M.personLast, "Lee-Park");
		assertTrue(outOfDate.await(10, TimeUnit.SECONDS));
		set(ann, M.personFirst, "Anne");

		Diagnostic committed = OfflineModels.commit(document);

		assertEquals(EDocumentError.OUT_OF_DATE.getNumber(), committed.getCode(), committed.getMessage());
		ok(OfflineModels.sync(document));
		assertEquals("Anne", onServer(M.personFirst));
		assertEquals("Lee-Park", M.members(document.getRoot()).get(0).eGet(M.personLast));
	}

	@Test
	void aCdoModelOpenedOnlineIsNotOffline() throws Exception {
		EObject team = M.newTeam("Crew");
		other = theirs.create(uri, team, Map.of(), null);
		ok(document.open(uri));

		assertFalse(OfflineModels.isOffline(document));
		assertNull(OfflineModels.offline(document));
		assertFalse(offline.getCommitAction().isEnabled());
		assertSame(null, OfflineModels.engine(document));
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.getMessage());
	}
}
