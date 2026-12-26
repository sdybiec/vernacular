/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.vellum.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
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
import org.eclipse.jface.dialogs.IDialogLabelKeys;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Outcome;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory.Overlay;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflict;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.bindery.engine.vellum.VellumDocument;
import com.humanfactor.emf.bindery.engine.vellum.VellumDocumentEngine;
import com.humanfactor.emf.bindery.engine.xmi.XmiDocumentEngine;
import com.humanfactor.emf.repository.launch.ServerLauncher;

/**
 * The File menu's Commit, Update, Sync and Resolve Conflicts... for a local
 * copy of a model on a Vellum server, enabled from its state; the state and
 * Out of date overlays; the window title's note; and conflicts asked about
 * once, with the conflict dialog's choices and without Roll Back.
 */
class OfflineActionsTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private static ServerLauncher.Node server;

	@TempDir
	Path dir;

	private EDocumentEngines engines;
	private VellumDocumentEngine mine;
	private VellumDocumentEngine theirs;
	private ModelDocument document;
	private DocumentActions actions;
	private OfflineActions offline;
	private EDocument other;
	private URI uri;
	private URI chosen;
	private final Queue<Runnable> displayQueue = new ConcurrentLinkedQueue<>();
	private final List<String> asked = new CopyOnWriteArrayList<>();
	private final List<EDocumentEngine> offered = new CopyOnWriteArrayList<>();
	private final List<ConflictChoices> resolverAsked = new CopyOnWriteArrayList<>();
	private Function<ConflictChoices, Outcome> resolverAnswer = choices -> Outcome.CANCEL;
	private final CountDownLatch outOfDate = new CountDownLatch(1);

	@BeforeAll
	static void startServer() throws Exception {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
		server = VellumTestServer.launch();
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
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		document.setEngines(engines);
		document.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, VellumTestServer.admin());
		document.addListener(new DocumentListener() {
			@Override
			public void serverChanged(ModelDocument d) {
				outOfDate.countDown();
			}
		});
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		offline = OfflineActions.install(document, actions, displayQueue::add)
				.setConflictResolver((shell, choices, name) -> {
					resolverAsked.add(choices);
					return resolverAnswer.apply(choices);
				});
	}

	@AfterEach
	void tearDown() {
		offline.dispose();
		actions.dispose();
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
			asked.add("error " + title);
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

	/** Sam creates the crew with Ann Lee in it, which New shares; Dana opens it. */
	private EObject shareAnn() throws Exception {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(document.createNew(uri, team));
		other = theirs.open(uri, VellumTestServer.signedIn(), null);
		drain();
		return M.members(document.getRoot()).get(0);
	}

	/** Dana changes features of her Ann and commits. */
	private void theyCommit(Object... featuresAndValues) throws Exception {
		EObject ann = M.members(other.getRoot()).get(0);
		for (int i = 0; i < featuresAndValues.length; i += 2) {
			other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), ann,
					(EStructuralFeature) featuresAndValues[i], featuresAndValues[i + 1]));
		}
		((VellumDocument) other).commit(VellumTestServer.signedIn(), null);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	/** Runs what was handed to the display thread, as the display would. */
	private void drain() {
		for (Runnable next; (next = displayQueue.poll()) != null;) {
			next.run();
		}
	}

	private SharedStateAdapterFactory layer() {
		document.getLabelAdapterFactory();
		return offline.getStateLayers().get(0);
	}

	@Test
	void theActionsFollowTheLocalCopysState() throws Exception {
		assertFalse(offline.getCommitAction().isEnabled());
		assertFalse(offline.getUpdateAction().isEnabled());
		assertTrue(offline.getOpenFromServerAction().isEnabled(), "a Vellum engine is registered");

		EObject ann = shareAnn();
		assertFalse(offline.getCommitAction().isEnabled(), "nothing to commit");
		assertTrue(offline.getUpdateAction().isEnabled());
		assertTrue(offline.getSyncAction().isEnabled());
		assertFalse(offline.getResolveConflictsAction().isEnabled());
		assertFalse(offline.getShareAction().isEnabled(), "already shared");

		set(ann, M.personFirst, "Ada");
		assertTrue(offline.getCommitAction().isEnabled(), "an unsaved change is committed after saving");
		assertTrue(actions.getSaveActions().containsAll(List.of(offline.getCommitAction(),
				offline.getUpdateAction(), offline.getSyncAction(), offline.getResolveConflictsAction())));
	}

	@Test
	void commitSavesAndSendsTheChangesAndTheOverlaysClear() throws Exception {
		EObject ann = shareAnn();
		set(ann, M.personFirst, "Ada");
		ok(document.save());
		assertEquals(Set.of(Overlay.CHANGED), layer().getOverlays(ann), "saved, not yet committed");

		offline.getCommitAction().run();

		assertEquals(List.of(), asked);
		assertEquals(Set.of(), layer().getOverlays(ann));
		assertFalse(offline.getCommitAction().isEnabled());
		((VellumDocument) other).update(VellumTestServer.signedIn(), null);
		assertEquals("Ada", M.members(other.getRoot()).get(0).eGet(M.personFirst));
	}

	@Test
	void aNewerVersionOnTheServerShowsOutOfDateUntilUpdate() throws Exception {
		EObject ann = shareAnn();
		EObject team = document.getRoot();
		assertEquals(Set.of(), layer().getOverlays(team));

		theyCommit(M.personFirst, "Amy");
		assertTrue(outOfDate.await(30, TimeUnit.SECONDS), "the server's new version was reported");
		drain();

		assertEquals(Set.of(Overlay.OUT_OF_DATE), layer().getOverlays(team), "on the model's top object");
		assertEquals(Set.of(), layer().getOverlays(ann));
		assertEquals(uri.lastSegment() + " (out of date) - Librarian",
				ModelWorkbenchAdvisor.title("Librarian", document, List.of(OfflineActions.OUT_OF_DATE)));

		offline.getUpdateAction().run();

		assertEquals("Amy", ann.eGet(M.personFirst));
		assertEquals(Set.of(), layer().getOverlays(team));
		assertFalse(OfflineModels.isOutOfDate(document));
		assertEquals(List.of(), asked);
	}

	@Test
	void commitBehindTheServerSaysSoAndSyncBringsTheirsInFirst() throws Exception {
		EObject ann = shareAnn();
		theyCommit(M.personFirst, "Amy");
		set(ann, M.personAge, 31);

		offline.getCommitAction().run();
		assertEquals(List.of("error Commit Failed"), asked);

		offline.getSyncAction().run();

		assertEquals(List.of("error Commit Failed"), asked, "Sync succeeded");
		assertEquals("Amy", ann.eGet(M.personFirst));
		assertEquals(31, ann.eGet(M.personAge));
		assertFalse(OfflineModels.isCommitNeeded(document));
	}

	@Test
	void aSyncThatWaitsForAnotherUserCanBeCanceled() throws Exception {
		EObject ann = shareAnn();
		set(ann, M.personAge, 31);
		drain();
		Display display = Display.getDefault();
		int shells = display.getShells().length;
		List<Button> cancels = new ArrayList<>();
		try (AutoCloseable held = VellumTestServer.hold(server, uri)) {
			Runnable cancel = new Runnable() {
				@Override
				public void run() {
					for (Shell shell : display.getShells()) {
						if (find(shell, Label.class, "Waiting for another user to finish syncing...") != null) {
							cancels.add(find(shell, Button.class, JFaceResources.getString(IDialogLabelKeys.CANCEL_LABEL_KEY)));
						}
					}
					if (cancels.isEmpty()) {
						display.timerExec(50, this);
					} else {
						cancels.get(0).notifyListeners(SWT.Selection, null);
					}
				}
			};
			display.timerExec(50, cancel);
			offline.getSyncAction().run();
		}
		assertEquals(1, cancels.size(), "a dialog said so and offered Cancel");
		assertEquals(shells, display.getShells().length, "the dialog closed");
		assertEquals(List.of(), asked, "the user knows");
		assertTrue(OfflineModels.isCommitNeeded(document), "the change is still to be sent");
		assertTrue(offline.getSyncAction().isEnabled());

		// Once the other user is done, it goes through without a dialog.
		offline.getSyncAction().run();
		assertEquals(List.of(), asked);
		assertFalse(OfflineModels.isCommitNeeded(document));
	}

	/** The label or button with a text in a dialog, or {@code null}. */
	private static <C extends Control> C find(Composite parent, Class<C> type, String text) {
		for (Control child : parent.getChildren()) {
			String shown = child instanceof Label label ? label.getText() : child instanceof Button button ? button.getText() : null;
			if (type.isInstance(child) && text.equals(shown)) {
				return type.cast(child);
			}
			C nested = child instanceof Composite composite ? find(composite, type, text) : null;
			if (nested != null) {
				return nested;
			}
		}
		return null;
	}

	@Test
	void aConflictingUpdateAsksOnceWithoutRollBackAndResolvesAsChosen() throws Exception {
		EObject ann = shareAnn();
		theyCommit(M.personFirst, "Theirs");
		set(ann, M.personFirst, "Mine");
		resolverAnswer = choices -> {
			choices.choose(ann, EDocumentConflict.Resolution.KEEP_THEIRS);
			return Outcome.RESOLVE;
		};

		offline.getUpdateAction().run();
		drain();

		assertEquals(1, resolverAsked.size(), "asked once");
		assertFalse(resolverAsked.get(0).isRollBackOffered(), "Vellum can't roll back");
		assertEquals(List.of(), asked);
		assertFalse(document.hasConflicts());
		assertEquals("Theirs", ann.eGet(M.personFirst));
		assertFalse(offline.getResolveConflictsAction().isEnabled());
	}

	@Test
	void cancellingLeavesTheConflictsForResolveConflicts() throws Exception {
		EObject ann = shareAnn();
		theyCommit(M.personFirst, "Theirs");
		set(ann, M.personFirst, "Mine");

		offline.getUpdateAction().run();
		drain();

		assertEquals(1, resolverAsked.size());
		assertTrue(document.hasConflicts());
		assertTrue(offline.getResolveConflictsAction().isEnabled());
		assertFalse(offline.getCommitAction().isEnabled(), "not while in conflict");
		assertFalse(offline.getUpdateAction().isEnabled());
		document.getLabelAdapterFactory();
		assertEquals(Set.of(Overlay.CONFLICT), layer().getOverlays(ann));

		resolverAnswer = choices -> Outcome.RESOLVE;
		offline.getResolveConflictsAction().run();

		assertEquals(2, resolverAsked.size());
		assertFalse(document.hasConflicts());
		assertEquals("Mine", ann.eGet(M.personFirst), "mine is kept by default");
		assertTrue(offline.getCommitAction().isEnabled(), "to be committed");
	}

	@Test
	void openFromServerChecksTheChosenModelOut() throws Exception {
		shareAnn();
		document.close();
		chosen = uri;

		offline.getOpenFromServerAction().run();

		assertEquals(List.of(mine), offered, "only Vellum's engine is offered");
		assertTrue(OfflineModels.isOffline(document));
		assertEquals("Crew", document.getRoot().eGet(M.teamName));
	}

	@Test
	void aModelOnAnotherEngineGetsNeitherActionsNorOverlays() throws Exception {
		ok(document.createNew(URI.createFileURI(dir.resolve("crew.team").toString()), M.newTeam("Crew")));

		assertFalse(offline.getCommitAction().isEnabled());
		assertFalse(offline.getUpdateAction().isEnabled());
		assertFalse(offline.getSyncAction().isEnabled());
		assertFalse(offline.getShareAction().isEnabled());
		assertEquals(Set.of(), layer().getOverlays(document.getRoot()));
	}

	private static void ok(Diagnostic diagnostic) {
		assertTrue(diagnostic.getSeverity() < Diagnostic.ERROR, diagnostic.getMessage());
	}
}
