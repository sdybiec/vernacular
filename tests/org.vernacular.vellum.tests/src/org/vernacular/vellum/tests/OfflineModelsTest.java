/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.vellum.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;
import org.vernacular.app.DocumentListener;
import org.vernacular.app.ModelDocument;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.edit.behavior.Behavior;
import org.vernacular.validation.tests.TeamModel;
import org.vernacular.vellum.OfflineModels;

import com.humanfactor.bindery.core.EDocument;
import com.humanfactor.bindery.core.EDocumentConflict;
import com.humanfactor.bindery.core.EDocumentCredentialProvider;
import com.humanfactor.bindery.core.EDocumentEngines;
import com.humanfactor.bindery.core.EDocumentError;
import com.humanfactor.bindery.engine.vellum.VellumDocument;
import com.humanfactor.bindery.engine.vellum.VellumDocumentEngine;
import com.humanfactor.bindery.engine.xmi.XmiDocumentEngine;
import com.humanfactor.emf.repository.launch.ServerLauncher;

/**
 * A model document over a local copy of a model on a Vellum server, started
 * in process: Commit, Update and Sync reach the server, Update brings other
 * users' versions in as one change batch without reactions or undo entries,
 * a newer version on the server is reported without changing the model,
 * conflicts are listed and resolved through the document, and models made
 * with sharing or checking out turned off are shared and checked out.
 */
class OfflineModelsTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private static ServerLauncher.Node server;

	@TempDir
	Path dir;

	private EDocumentEngines engines;
	/** Sam's engine, through a model document. */
	private VellumDocumentEngine mine;
	/** Dana's engine, through Bindery directly. */
	private VellumDocumentEngine theirs;
	private ModelDocument document;
	private EDocument other;
	private URI uri;
	private final List<String> heard = new CopyOnWriteArrayList<>();
	private final CountDownLatch outOfDate = new CountDownLatch(1);

	@BeforeAll
	static void startServer() throws Exception {
		// EMFStore-NG finds a dynamic model's package in the global registry.
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
		// With version events, which an open document watches to know it is out of date.
		ServerLauncher.Config.Tuning none = ServerLauncher.Config.Tuning.none();
		ServerLauncher.Config.Tuning withEvents = new ServerLauncher.Config.Tuning(none.rateLimitMax(),
				none.rateLimitWindowMillis(), none.admissionMaxConcurrent(), none.logLevel(), none.tracingSampleRate(),
				none.httpProvider(), none.requestTimeoutMillis(), true, none.presenceEnabled(), none.presenceRelay(),
				none.speculationEnabled(), none.allowedOrigins(), none.uiDir(), none.blobDir(), none.region(),
				none.tenantRegions(), none.projectTenants(), none.operations());
		server = ServerLauncher.launch(new ServerLauncher.Config(0, 0, -1, null, null, null, Map.of("admin", "admin"),
				Set.of("admin"), ServerLauncher.Config.Auth.memory(), null, null, 5, 4, null, null, null, null, null,
				null, 10, withEvents));
	}

	@AfterAll
	static void stopServer() throws Exception {
		if (server != null) {
			server.close();
		}
	}

	@BeforeEach
	void setUp(TestInfo test) {
		engines = new EDocumentEngines();
		mine = new VellumDocumentEngine(() -> engines, VellumDocumentEngine.HTTP, () -> dir.resolve("sam"));
		theirs = new VellumDocumentEngine(() -> engines, VellumDocumentEngine.HTTP, () -> dir.resolve("dana"));
		engines.register(mine, "vellum");
		engines.register(new XmiDocumentEngine(() -> engines), "file");
		String project = test.getTestMethod().orElseThrow().getName().replaceAll("[^A-Za-z0-9]", "-").toLowerCase();
		uri = URI.createURI("vellum://localhost:" + server.repositoryPort() + "/" + project + "/" + project);
		document = newDocument();
		document.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, admin());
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
	void tearDown() {
		document.close();
		if (other != null && other.isOpen()) {
			try {
				other.close(EDocument.UnsavedChanges.DISCARD, null, null);
			} catch (Exception e) {
				// Closing on the way out
			}
		}
		mine.dispose();
		theirs.dispose();
	}

	private ModelDocument newDocument() {
		ModelDocument created = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		created.setEngines(engines);
		return created;
	}

	private static EDocumentCredentialProvider admin() {
		return request -> new EDocumentCredentialProvider.Credentials("admin", "admin".toCharArray());
	}

	private static Map<String, Object> signedIn() {
		return Map.of(EDocument.OPTION_CREDENTIAL_PROVIDER, admin());
	}

	/** Sam creates the crew with Ann Lee in it, which New shares; Dana opens it. */
	private EObject shareAnn() throws Exception {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(document.createNew(uri, team));
		other = theirs.open(uri, signedIn(), null);
		return M.members(document.getRoot()).get(0);
	}

	private EObject theirAnn() {
		return M.members(other.getRoot()).get(0);
	}

	/** Dana changes features of her Ann and commits. */
	private void theyCommit(Object... featuresAndValues) throws Exception {
		EObject ann = theirAnn();
		for (int i = 0; i < featuresAndValues.length; i += 2) {
			other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), ann,
					(EStructuralFeature) featuresAndValues[i], featuresAndValues[i + 1]));
		}
		((VellumDocument) other).commit(signedIn(), null);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	@Test
	void aVellumModelIsOfflineAndShared() throws Exception {
		shareAnn();

		assertTrue(OfflineModels.isOffline(document));
		assertTrue(OfflineModels.isShared(document));
		assertTrue(document.isShared(), "the overlays and conflict dialog treat it as shared");
		assertFalse(OfflineModels.isCommitNeeded(document));
		assertFalse(OfflineModels.isOutOfDate(document));
	}

	@Test
	void anotherUsersCommitIsReportedWithoutChangingTheModel() throws Exception {
		EObject ann = shareAnn();

		theyCommit(M.personFirst, "Amy");

		assertTrue(outOfDate.await(30, TimeUnit.SECONDS), "the server's new version was reported");
		assertTrue(OfflineModels.isOutOfDate(document));
		assertEquals("Ann", ann.eGet(M.personFirst), "nothing changes until Update");
		assertEquals(List.of(), heard);
	}

	@Test
	void updateBringsTheirVersionsInAsOneBatch() throws Exception {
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

		ok(OfflineModels.update(document));

		assertEquals("Amy", ann.eGet(M.personFirst));
		assertEquals(List.of("Amy Kay"), fullNames, "the full name is updated once, from before to after");
		assertEquals(List.of("changedByOthers"), heard);
		assertFalse(document.isDirty(), "Update keeps the local copy");
		assertFalse(document.getEditingDomain().getCommandStack().canUndo(), "no undo entry");
		assertFalse(OfflineModels.isOutOfDate(document));
	}

	@Test
	void reactionsDontRunForTheirVersions() throws Exception {
		document.setBehavior(Behavior.create().react(M.personFirst,
				(domain, person, change) -> SetCommand.create(domain, person, M.personLast, "Changed")));
		EObject ann = shareAnn();
		theyCommit(M.personFirst, "Amy");

		ok(OfflineModels.update(document));

		assertEquals("Amy", ann.eGet(M.personFirst));
		assertEquals("Lee", ann.eGet(M.personLast), "Dana's application ran its reactions");

		set(ann, M.personFirst, "Ada");
		assertEquals("Changed", ann.eGet(M.personLast), "Sam's own changes still react");
	}

	@Test
	void commitSendsMyChangesToTheServer() throws Exception {
		EObject ann = shareAnn();
		set(ann, M.personFirst, "Ada");
		assertTrue(OfflineModels.isCommitNeeded(document));

		ok(OfflineModels.commit(document));

		assertFalse(document.isDirty(), "Commit saves the local copy first");
		assertFalse(OfflineModels.isCommitNeeded(document));
		((VellumDocument) other).update(signedIn(), null);
		assertEquals("Ada", theirAnn().eGet(M.personFirst));
	}

	@Test
	void commitBehindTheServerFailsAndSyncMergesThenCommits() throws Exception {
		EObject ann = shareAnn();
		theyCommit(M.personFirst, "Amy");
		set(ann, M.personAge, 31);

		Diagnostic behind = OfflineModels.commit(document);
		assertEquals(EDocumentError.OUT_OF_DATE.getNumber(), behind.getCode(), behind.getMessage());

		ok(OfflineModels.sync(document));

		assertEquals("Amy", ann.eGet(M.personFirst), "their change came in");
		assertEquals(31, ann.eGet(M.personAge), "and mine stayed");
		assertEquals(List.of("changedByOthers"), heard);
		assertFalse(OfflineModels.isCommitNeeded(document));
		((VellumDocument) other).update(signedIn(), null);
		assertEquals(31, theirAnn().eGet(M.personAge));
	}

	@Test
	void aConflictingUpdateListsTheConflictsAndResolvingKeepsTheirs() throws Exception {
		EObject ann = shareAnn();
		theyCommit(M.personFirst, "Theirs");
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
		assertEquals("Theirs", ann.eGet(M.personFirst));
		assertEquals(31, ann.eGet(M.personAge), "my change in no conflict is kept");
		assertEquals(List.of("conflicts true", "conflicts false", "changedByOthers"), heard);
		assertTrue(OfflineModels.isCommitNeeded(document), "to be committed");
	}

	@Test
	void aModelMadeWithoutSharingIsSharedAndCheckedOut() throws Exception {
		mine.setShareOnNew(false);
		theirs.setCheckoutOnOpen(false);
		EObject team = M.newTeam("Crew");
		ok(document.createNew(uri, team));
		assertFalse(OfflineModels.isShared(document));
		assertEquals(EDocumentError.NOT_SHARED.getNumber(), OfflineModels.commit(document).getCode());

		ok(OfflineModels.share(document));

		assertTrue(OfflineModels.isShared(document));
		EDocumentEngines danas = new EDocumentEngines();
		danas.register(theirs, "vellum");
		ModelDocument dana = newDocument();
		dana.setEngines(danas);
		dana.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, admin());
		try {
			Diagnostic opened = dana.open(uri);
			assertEquals(EDocumentError.NO_LOCAL_COPY.getNumber(), opened.getCode(), opened.getMessage());

			ok(OfflineModels.checkout(dana, uri));

			assertEquals("Crew", dana.getRoot().eGet(M.teamName));
			assertTrue(OfflineModels.isOffline(dana));
			assertFalse(dana.getOptions().containsKey(VellumDocumentEngine.OPTION_CHECKOUT_ON_OPEN));
		} finally {
			dana.close();
		}
	}

	@Test
	void aModelOnAnotherEngineIsNotOffline() throws Exception {
		ok(document.createNew(URI.createFileURI(dir.resolve("crew.team").toString()), M.newTeam("Crew")));

		assertFalse(OfflineModels.isOffline(document));
		assertNull(OfflineModels.vellum(document));
		assertEquals(Diagnostic.ERROR, OfflineModels.update(document).getSeverity());
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.getMessage());
	}
}
