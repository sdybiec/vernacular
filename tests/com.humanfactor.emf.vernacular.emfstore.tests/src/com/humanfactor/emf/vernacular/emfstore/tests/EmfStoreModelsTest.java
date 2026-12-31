/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.emfstore.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.emfstore.client.ESLocalProject;
import org.eclipse.emf.emfstore.client.ESRemoteProject;
import org.eclipse.emf.emfstore.client.ESWorkspaceProvider;
import org.eclipse.emf.emfstore.client.callbacks.ESCommitCallback;
import org.eclipse.emf.emfstore.client.callbacks.ESUpdateCallback;
import org.eclipse.emf.emfstore.client.util.RunESCommand;
import org.eclipse.emf.emfstore.server.model.versionspec.ESVersionSpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

import com.humanfactor.emf.bindery.core.EDocumentAdministration.Role;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflict;
import com.humanfactor.emf.bindery.core.EDocumentCredentialProvider;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.engine.emfstore.EmfStoreDocumentEngine;

/**
 * A model document over a local copy of a project on an EMFStore
 * server, started in process: the offline actions find Bindery's EMFStore
 * engine through Vernacular's binding, Commit, Update and Sync reach the
 * server, Update brings another user's versions in as one change batch without
 * undo entries, a newer version on the server is reported without changing
 * the model, conflicts are listed and resolved through the document, and
 * projects made without sharing or without a local copy are shared and
 * checked out. EMFStore has one client workspace per runtime, so another
 * user's changes are made through EMFStore's own client, on a second local
 * copy of the project.
 */
class EmfStoreModelsTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private static final NullProgressMonitor MONITOR = new NullProgressMonitor();

	private static EmfStoreTestServer server;

	private EDocumentEngines engines;
	private EmfStoreDocumentEngine engine;
	private ModelDocument document;
	private String name;
	private final List<ESLocalProject> otherCopies = new ArrayList<>();
	private final List<String> heard = new CopyOnWriteArrayList<>();
	private final CountDownLatch outOfDate = new CountDownLatch(1);

	@BeforeAll
	static void startServer() throws Exception {
		// EMFStore finds a dynamic model's package in the global registry.
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
		server = EmfStoreTestServer.start();
	}

	@BeforeEach
	void setUp(TestInfo test) {
		engines = new EDocumentEngines();
		engine = new EmfStoreDocumentEngine(() -> engines);
		engine.setPollInterval(Duration.ZERO);
		engines.register(engine, "emfstore");
		name = test.getTestMethod().orElseThrow().getName();
		document = newDocument();
		document.addListener(new DocumentListener() {
			@Override
			public void changedByOthers(ModelDocument d) {
				heard.add("changedByOthers");
			}

			@Override
			public void conflictsChanged(ModelDocument d, boolean conflicts) {
				heard.add("conflicts " + conflicts);
			}

			@Override
			public void serverChanged(ModelDocument d) {
				outOfDate.countDown();
			}
		});
	}

	@AfterEach
	void tearDown() throws Exception {
		document.close();
		engine.dispose();
		for (ESLocalProject copy : otherCopies) {
			copy.delete(MONITOR);
		}
	}

	private ModelDocument newDocument() {
		ModelDocument created = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		created.setEngines(engines);
		created.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, superUser());
		return created;
	}

	private static EDocumentCredentialProvider superUser() {
		return request -> new EDocumentCredentialProvider.Credentials(EmfStoreTestServer.SUPER_USER,
				EmfStoreTestServer.SUPER_PASSWORD.toCharArray());
	}

	/** @return where New makes a project named after the test */
	private URI newUri() {
		return server.uri().appendSegment("new").appendSegment(name);
	}

	/** Sam creates the crew with Ann Lee in it, which New shares; Dana checks out a copy of her own. */
	private ESLocalProject shareAnn() throws Exception {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(document.createNew(newUri(), team));
		return otherCopy();
	}

	private EObject myAnn() {
		return M.members(document.getRoot()).get(0);
	}

	private static EObject theirAnn(ESLocalProject theirs) {
		return M.members(theirs.getModelElements().get(0)).get(0);
	}

	/** Dana changes features of her Ann and commits. */
	private static void theyCommit(ESLocalProject theirs, Object... featuresAndValues) throws Exception {
		RunESCommand.run(() -> {
			EObject ann = theirAnn(theirs);
			for (int i = 0; i < featuresAndValues.length; i += 2) {
				ann.eSet((EStructuralFeature) featuresAndValues[i], featuresAndValues[i + 1]);
			}
			return null;
		});
		theirs.commit("Changed by Dana", ESCommitCallback.NOCALLBACK, MONITOR);
	}

	private static void theyUpdate(ESLocalProject theirs) throws Exception {
		theirs.update(ESVersionSpec.FACTORY.createHEAD(), ESUpdateCallback.NOCALLBACK, MONITOR);
	}

	/** @return Dana's local copy of the document's project, deleted after the test */
	private ESLocalProject otherCopy() throws Exception {
		String projectId = document.getEDocument().getURI().segment(0);
		ESRemoteProject remote = remote(projectId);
		ESLocalProject copy = remote.checkout("Dana's copy", server.superUser(), MONITOR);
		otherCopies.add(copy);
		return copy;
	}

	private static ESRemoteProject remote(String projectId) throws Exception {
		for (ESRemoteProject remote : server.server().getRemoteProjects(server.superUser())) {
			if (projectId.equals(remote.getGlobalProjectId().getId())) {
				return remote;
			}
		}
		throw new AssertionError("No project " + projectId);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	@Test
	void anEmfStoreModelIsOfflineAndShared() throws Exception {
		shareAnn();

		assertEquals("emfstore", document.getEDocument().getURI().scheme());
		URI stored = document.getEDocument().getURI();
		assertEquals(2, stored.segmentCount(), "named by its project's ID and its own name: " + stored);
		remote(stored.segment(0));
		assertEquals(document.getDisplayName(), URI.decode(stored.segment(1)));
		assertTrue(OfflineModels.isOffline(document));
		assertTrue(OfflineModels.isShared(document));
		assertTrue(document.isShared(), "the overlays and conflict dialog treat it as shared");
		assertFalse(OfflineModels.isCommitNeeded(document));
		assertFalse(OfflineModels.isOutOfDate(document));
	}

	@Test
	void validationCoversTheModelAndNotTheRestOfEmfStoresWorkspace() throws Exception {
		shareAnn();
		document.enableValidation(new VernacularValidator(new ValidatorRegistry()));
		ValidationTracker tracker = document.getValidation().getTracker();

		assertSame(document.getRoot(), document.getValidation().getScope(),
				"the resource set is EMFStore's whole client workspace");
		assertTrue(tracker.isTracked(myAnn()));
		int others = 0;
		for (Resource resource : document.getEditingDomain().getResourceSet().getResources()) {
			for (EObject top : resource.getContents()) {
				if (top != document.getRoot()) {
					others++;
					assertFalse(tracker.isTracked(top), () -> "EMFStore's own " + top.eClass().getName());
				}
			}
		}
		assertTrue(others > 0, "EMFStore's workspace and project are in the resource set");
	}

	@Test
	void commitSendsMyChangesToTheServer() throws Exception {
		ESLocalProject theirs = shareAnn();
		set(myAnn(), M.personFirst, "Ada");
		assertTrue(OfflineModels.isCommitNeeded(document));

		ok(OfflineModels.commit(document));

		assertFalse(document.isDirty(), "Commit saves the local copy first");
		assertFalse(OfflineModels.isCommitNeeded(document));
		theyUpdate(theirs);
		assertEquals("Ada", theirAnn(theirs).eGet(M.personFirst));
	}

	@Test
	void updateBringsTheirVersionsInAsOneBatch() throws Exception {
		ESLocalProject theirs = shareAnn();
		theyCommit(theirs, M.personFirst, "Amy", M.personLast, "Kay");

		ok(OfflineModels.update(document));

		assertEquals("Amy", myAnn().eGet(M.personFirst));
		assertEquals("Kay", myAnn().eGet(M.personLast));
		assertEquals(List.of("changedByOthers"), heard);
		assertFalse(document.isDirty(), "Update keeps the local copy");
		assertFalse(document.getEditingDomain().getCommandStack().canUndo(), "no undo entry");
		assertFalse(OfflineModels.isOutOfDate(document));
	}

	@Test
	void anotherUsersCommitIsReportedWithoutChangingTheModel() throws Exception {
		engine.setPollInterval(Duration.ofMillis(200));
		ESLocalProject theirs = shareAnn();

		theyCommit(theirs, M.personFirst, "Amy");

		assertTrue(outOfDate.await(30, TimeUnit.SECONDS), "the server's new version was reported");
		assertTrue(OfflineModels.isOutOfDate(document));
		assertEquals("Ann", myAnn().eGet(M.personFirst), "nothing changes until Update");
		assertEquals(List.of(), heard);
	}

	@Test
	void commitBehindTheServerFailsAndSyncMergesThenCommits() throws Exception {
		ESLocalProject theirs = shareAnn();
		theyCommit(theirs, M.personFirst, "Amy");
		set(myAnn(), M.personAge, 31);

		Diagnostic behind = OfflineModels.commit(document);
		assertEquals(EDocumentError.OUT_OF_DATE.getNumber(), behind.getCode(), behind.getMessage());

		ok(OfflineModels.sync(document));

		assertEquals("Amy", myAnn().eGet(M.personFirst), "their change came in");
		assertEquals(31, myAnn().eGet(M.personAge), "and mine stayed");
		assertEquals(List.of("changedByOthers"), heard);
		assertFalse(OfflineModels.isCommitNeeded(document));
		theyUpdate(theirs);
		assertEquals(31, theirAnn(theirs).eGet(M.personAge));
	}

	@Test
	void aConflictingUpdateListsTheConflictsAndResolvingKeepsTheirs() throws Exception {
		ESLocalProject theirs = shareAnn();
		theyCommit(theirs, M.personFirst, "Theirs");
		EObject ann = myAnn();
		set(ann, M.personFirst, "Mine");
		set(ann, M.personAge, 31);

		Diagnostic updated = OfflineModels.update(document);

		assertEquals(EDocumentError.MERGE_NEEDED.getNumber(), updated.getCode(), updated.getMessage());
		assertTrue(document.hasConflicts());
		assertEquals(List.of("conflicts true"), heard, "the model didn't change");
		assertEquals("Mine", ann.eGet(M.personFirst));
		EDocumentConflict conflict = document.getEDocument().getConflicts().getConflicts().get(0);
		assertSame(ann, conflict.element());

		ok(OfflineModels.resolve(document, Map.of(ann, EDocumentConflict.Resolution.KEEP_THEIRS)));

		assertFalse(document.hasConflicts());
		assertEquals("Theirs", myAnn().eGet(M.personFirst));
		assertEquals(31, myAnn().eGet(M.personAge), "my change in no conflict is kept");
		assertTrue(OfflineModels.isCommitNeeded(document), "to be committed");
	}

	@Test
	void theServersAdministratorChangesWhoMayUseAModel() throws Exception {
		server.createUser("lee");
		shareAnn();
		assertTrue(OfflineModels.hasAccess(document));
		assertTrue(OfflineModels.engine(document).getAccessNote().contains("server administrator"));
		ok(OfflineModels.grant(document, "lee", Role.WRITER));
		assertEquals(Role.WRITER, OfflineModels.getAccess(document).get("lee"));
		assertEquals(EDocumentError.UNKNOWN_USER.getNumber(),
				OfflineModels.grant(document, "leee", Role.READER).getCode());
		assertEquals(Diagnostic.ERROR, OfflineModels.grant(document, " ", Role.READER).getSeverity());
		ok(OfflineModels.revoke(document, "lee"));
		assertFalse(OfflineModels.getAccess(document).containsKey("lee"));
	}

	@Test
	void aModelMadeWithoutSharingIsShared() throws Exception {
		engine.setShareOnNew(false);
		ok(document.createNew(newUri(), M.newTeam("Crew")));
		assertFalse(OfflineModels.isShared(document));
		assertEquals(EDocumentError.NOT_SHARED.getNumber(), OfflineModels.commit(document).getCode());

		ok(OfflineModels.share(document));

		assertTrue(OfflineModels.isShared(document));
		String projectId = document.getEDocument().getURI().segment(0);
		assertEquals("Crew", otherCopyOf(projectId).getModelElements().get(0).eGet(M.teamName));
	}

	@Test
	void aProjectWithNoLocalCopyIsCheckedOut() throws Exception {
		engine.setCheckoutOnOpen(false);
		ESLocalProject theirs = ESWorkspaceProvider.INSTANCE.getWorkspace().createLocalProject(name);
		RunESCommand.run(() -> {
			theirs.getModelElements().add(M.newTeam("Elsewhere"));
			return null;
		});
		theirs.shareProject(server.superUser(), MONITOR);
		URI uri = server.uri().appendSegment(theirs.getGlobalProjectId().getId());
		theirs.delete(MONITOR); // no local copy is left

		Diagnostic opened = document.open(uri);
		assertEquals(EDocumentError.NO_LOCAL_COPY.getNumber(), opened.getCode(), opened.getMessage());

		ok(OfflineModels.checkout(document, uri));

		assertEquals("Elsewhere", document.getRoot().eGet(M.teamName));
		assertTrue(OfflineModels.isOffline(document));
		assertFalse(document.getOptions().containsKey(EmfStoreDocumentEngine.OPTION_CHECKOUT_ON_OPEN),
				"checking out doesn't change the document's own options");
	}

	private ESLocalProject otherCopyOf(String projectId) throws Exception {
		ESLocalProject copy = remote(projectId).checkout("Dana's copy", server.superUser(), MONITOR);
		otherCopies.add(copy);
		return copy;
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.getMessage());
	}
}
