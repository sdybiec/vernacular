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

import com.humanfactor.emf.bindery.core.EDocumentBranches;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictResolver;
import com.humanfactor.emf.vernacular.app.ui.shared.DuplicateKeys;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictDialog;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import java.util.function.Predicate;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Arrays;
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

import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Combo;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ui.shared.AccessDialog;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentAdministration.Role;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.BranchActions;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Outcome;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory.Overlay;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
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
@ExtendWith(NamedControls.class)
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
	private String comment;
	/** The branch chosen, or its name typed. */
	private String branch;
	private final Queue<Runnable> displayQueue = new ConcurrentLinkedQueue<>();
	private final List<String> asked = new CopyOnWriteArrayList<>();
	private final List<EDocumentEngine> offered = new CopyOnWriteArrayList<>();
	private final List<Map<String, Role>> accessShown = new CopyOnWriteArrayList<>();
	private final List<ConflictChoices> resolverAsked = new CopyOnWriteArrayList<>();
	private Function<ConflictChoices, Outcome> resolverAnswer = choices -> Outcome.CANCEL;
	private final List<KeyConflictChoices> keysAsked = new CopyOnWriteArrayList<>();
	private Predicate<KeyConflictChoices> keysAnswer = choices -> false;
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
				.setConflictResolver(new ConflictResolver() {
					@Override
					public Outcome resolve(Shell shell, ConflictChoices choices, String name) {
						resolverAsked.add(choices);
						return resolverAnswer.apply(choices);
					}

					@Override
					public boolean resolveKeys(Shell shell, KeyConflictChoices choices, String name) {
						keysAsked.add(choices);
						return keysAnswer.test(choices);
					}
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
		public String askCommitComment(Shell shell, String name) {
			asked.add("comment for " + name);
			return comment;
		}

		@Override
		public void showAccess(Shell shell, ModelDocument shown, Map<String, Role> access) {
			accessShown.add(access);
		}

		@Override
		public URI chooseShared(Shell shell, List<EDocumentEngine> engines) {
			offered.addAll(engines);
			return chosen;
		}

		@Override
		public String chooseBranch(Shell shell, String title, String message, List<String> branches) {
			asked.add(message + " " + branches);
			return branch;
		}

		@Override
		public String askBranchName(Shell shell, String message) {
			asked.add(message);
			return branch;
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
	void theActionsShowBinderysIcons() {
		for (IAction action : List.of(offline.getOpenFromServerAction(), offline.getCommitAction(),
				offline.getUpdateAction(), offline.getSyncAction(), offline.getShareAction())) {
			assertNotNull(action.getImageDescriptor(), action.getText());
			assertNotNull(action.getImageDescriptor().getImageData(100), action.getText());
		}
	}

	@Test
	void anAdministratorSeesAndChangesWhoMayUseTheModel() throws Exception {
		assertTrue(actions.getSaveActions().contains(offline.getAccessAction()), "in the File menu");
		assertFalse(offline.getAccessAction().isEnabled(), "nothing is open");
		shareAnn();
		assertTrue(offline.getAccessAction().isEnabled());
		offline.getAccessAction().run();
		assertEquals(List.of(Map.of("admin", Role.ADMINISTRATOR)), accessShown);

		List<String> confirmed = new ArrayList<>();
		boolean[] confirm = { false };
		AccessDialog dialog = new AccessDialog(null, document, accessShown.get(0)) {
			@Override
			protected boolean confirmLowering(String name) {
				confirmed.add(name);
				return confirm[0];
			}
		};
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			Shell shell = dialog.getShell();
			Table table = first(shell, Table.class);
			Button give = find(shell, Button.class, "&Give Role");
			Button remove = find(shell, Button.class, "&Remove");
			assertEquals(List.of("admin Administrator"), rows(table));
			assertFalse(give.isEnabled(), "no name yet");
			assertFalse(remove.isEnabled(), "nothing selected");

			first(shell, Combo.class).select(Role.WRITER.ordinal());
			userField(shell).setText("lee");
			give.notifyListeners(SWT.Selection, null);
			assertEquals(List.of("admin Administrator", "lee Writer"), rows(table));
			assertEquals(Map.of("admin", Role.ADMINISTRATOR, "lee", Role.WRITER), OfflineModels.getAccess(document));
			assertEquals("", userField(shell).getText(), "ready for the next");

			// Lowering an administrator is confirmed first, and the server keeps the last one (EDOC-504).
			userField(shell).setText("admin");
			give.notifyListeners(SWT.Selection, null);
			assertEquals(List.of("admin"), confirmed);
			assertNull(dialog.getErrorMessage());
			confirm[0] = true;
			give.notifyListeners(SWT.Selection, null);
			assertTrue(dialog.getErrorMessage().contains("only administrator"), dialog::getErrorMessage);
			assertEquals(List.of("admin Administrator", "lee Writer"), rows(table));

			table.select(1);
			table.notifyListeners(SWT.Selection, new Event());
			assertTrue(remove.isEnabled());
			remove.notifyListeners(SWT.Selection, null);
			assertEquals(List.of("admin Administrator"), rows(table));
			assertNull(dialog.getErrorMessage());
			assertEquals(List.of("admin", "admin"), confirmed, "not asked about a writer");

			// Once the administrator gives the role up, there is nothing more to show.
			ok(OfflineModels.grant(document, "lee", Role.ADMINISTRATOR));
			userField(shell).setText("admin");
			give.notifyListeners(SWT.Selection, null);
			assertEquals(List.of(), rows(table));
			assertFalse(give.isEnabled());
			assertNotNull(dialog.getErrorMessage());
		} finally {
			dialog.close();
		}
	}

	@Test
	void aUserWhoIsNotAnAdministratorIsToldSo() throws Exception {
		shareAnn();
		ok(OfflineModels.grant(document, "lee", Role.READER));
		EDocumentEngines leesEngines = new EDocumentEngines();
		VellumDocumentEngine lees = new VellumDocumentEngine(() -> leesEngines, VellumDocumentEngine.HTTP,
				() -> dir.resolve("lee"));
		leesEngines.register(lees, "vellum");
		ModelDocument leesDocument = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		leesDocument.setEngines(leesEngines);
		leesDocument.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, VellumTestServer.user("lee"));
		DocumentActions leesActions = new DocumentActions(leesDocument, () -> null, List.of("team"), null)
				.setInteraction(new Answers());
		OfflineActions leesOffline = OfflineActions.install(leesDocument, leesActions, displayQueue::add);
		try {
			ok(leesDocument.open(uri));
			assertTrue(leesOffline.getAccessAction().isEnabled(), "only the server knows");
			leesOffline.getAccessAction().run();
			assertEquals(List.of("error Access Not Shown"), asked);
			assertEquals(List.of(), accessShown);
			assertEquals(EDocumentError.ACCESS_DENIED.getNumber(),
					OfflineModels.grant(leesDocument, "lee", Role.ADMINISTRATOR).getCode());
		} finally {
			leesOffline.dispose();
			leesActions.dispose();
			leesDocument.close();
			lees.dispose();
		}
	}

	private static List<String> rows(Table table) {
		return Arrays.stream(table.getItems()).map(item -> item.getText(0) + " " + item.getText(1)).toList();
	}

	/** The field for a user's name, not the title area's read-only message. */
	private static Text userField(Composite parent) {
		for (Control child : parent.getChildren()) {
			if (child instanceof Text text && (text.getStyle() & SWT.READ_ONLY) == 0) {
				return text;
			}
			Text nested = child instanceof Composite composite ? userField(composite) : null;
			if (nested != null) {
				return nested;
			}
		}
		return null;
	}

	private static <C extends Control> C first(Composite parent, Class<C> type) {
		for (Control child : parent.getChildren()) {
			C found = type.isInstance(child) ? type.cast(child)
					: child instanceof Composite composite ? first(composite, type) : null;
			if (found != null) {
				return found;
			}
		}
		return null;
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
		assertEquals(uri.lastSegment() + " [trunk] (out of date) - Librarian",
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

	private EObject ann() {
		return M.members(document.getRoot()).get(0);
	}

	private void newBranch(String name) {
		branch = name;
		actions.addBranchActions().getNewBranchAction().run();
		assertEquals(name, document.getBranch(), asked::toString);
	}

	private void switchTo(String name) {
		branch = name;
		actions.addBranchActions().getSwitchBranchAction().run();
		assertEquals(name, document.getBranch(), asked::toString);
	}

	private void merge(String name) {
		branch = name;
		actions.addBranchActions().getMergeBranchAction().run();
		drain();
	}

	@Test
	void on06_theFileMenuHasTheBranchActionsForAnEngineWithBranches() throws Exception {
		BranchActions branches = BranchActions.of(document);
		assertNotNull(branches, "added, since Vellum's models have branches");
		assertFalse(branches.getSwitchBranchAction().isEnabled());
		assertFalse(branches.getMergeBranchAction().isEnabled());
		shareAnn();
		assertEquals("trunk", document.getBranch());
		assertTrue(branches.getSwitchBranchAction().isEnabled());
		assertTrue(branches.getNewBranchAction().isEnabled());
		assertTrue(branches.getMergeBranchAction().isEnabled());
		assertTrue(ModelWorkbenchAdvisor.title("Crew App", document).contains("[trunk]"));

		branches.getSwitchBranchAction().run();
		assertEquals(List.of("error Switch Branch"), asked, "there is no other");

		EDocumentEngines files = new EDocumentEngines();
		files.register(new XmiDocumentEngine(() -> files), "file");
		ModelDocument plain = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		plain.setEngines(files);
		DocumentActions plainActions = new DocumentActions(plain, () -> null, List.of("team"), null);
		OfflineActions plainOffline = OfflineActions.install(plain, plainActions, Runnable::run);
		assertNull(BranchActions.of(plain), "no engine here has branches");
		plainOffline.dispose();
		plainActions.dispose();
	}

	@Test
	void on06_uncommittedChangesStayOnTheBranchTheyWereMadeOn() throws Exception {
		List<String> heard = new ArrayList<>();
		EObject ann = shareAnn();
		set(ann, M.personFirst, "Ada");
		document.addListener(new DocumentListener() {
			@Override
			public void saved(ModelDocument d) {
				heard.add("saved");
			}

			@Override
			public void opened(ModelDocument d) {
				heard.add("opened " + ann().eGet(M.personFirst));
			}

			@Override
			public void branchChanged(ModelDocument d, String now) {
				heard.add("on " + now);
			}
		});

		newBranch("draft");

		assertEquals(List.of("Name of the new branch from trunk:\n\nYour uncommitted changes stay on trunk."), asked);
		assertEquals(List.of("saved", "opened Ann", "on draft"), heard);
		assertFalse(document.isDirty());
		assertFalse(OfflineModels.isCommitNeeded(document));
		assertTrue(ModelWorkbenchAdvisor.title("Crew App", document).contains("[draft]"));
		assertEquals("Ann", ann().eGet(M.personFirst));

		set(ann(), M.personAge, 31);
		assertTrue(document.isDirty(), "the branch's own objects are edited");
		asked.clear();
		switchTo("trunk");
		assertEquals(List.of("Switch " + document.getDisplayName()
				+ " from draft to:\n\nYour uncommitted changes stay on draft. [trunk]"), asked);
		assertEquals("Ada", ann().eGet(M.personFirst));
		assertEquals(30, ann().eGet(M.personAge));
		assertTrue(offline.getCommitAction().isEnabled(), "still to be committed");
		switchTo("draft");
		assertEquals(31, ann().eGet(M.personAge));
	}

	/** Answers as {@code target} does, but for one method. */
	private static <T> T but(Class<T> type, T target, String method, Function<Object[], Object> instead) {
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, (proxy, called, args) -> {
			if (called.getName().equals(method)) {
				return instead.apply(args);
			}
			try {
				return called.invoke(target, args);
			} catch (InvocationTargetException e) {
				throw e.getCause();
			}
		}));
	}

	@Test
	void edoc202_aBranchAtAnOlderModelVersionIsRefusedWithAReason() throws Exception {
		shareAnn();
		ok(document.createBranch("draft", null));
		document.close();
		// Upgrading one branch of a project takes a server with a migration; Bindery tests that this is how it answers.
		EDocumentException needed = EDocumentDiagnostic.of(EDocumentError.UPGRADE_NEEDED).document(uri)
				.value("from", "1.0").value("to", "2.0").toException();
		EDocumentEngine real = engines.findEngine("vellum").orElseThrow();
		EDocumentEngines older = new EDocumentEngines();
		older.register(but(EDocumentEngine.class, real, "open", args -> {
			try {
				EDocument opened = real.open((URI) args[0], (Map<String, ?>) args[1], null);
				return but(EDocument.class, opened, "getBranches", none -> but(EDocumentBranches.class, opened.getBranches(),
						"switchTo", branch -> sneaky(needed)));
			} catch (EDocumentException e) {
				throw new AssertionError(e);
			}
		}), "vellum");
		document.setEngines(older);
		ok(document.open(uri));
		asked.clear();

		branch = "draft";
		actions.addBranchActions().getSwitchBranchAction().run();

		assertEquals("error Switch Branch Failed", asked.get(asked.size() - 1), "not as if the user had cancelled");
		assertEquals("trunk", document.getBranch());
	}

	@SuppressWarnings("unchecked")
	private static <E extends Exception> Object sneaky(Exception e) throws E {
		throw (E) e;
	}

	@Test
	void on06_whatFollowsTheModelFollowsTheOtherBranchsObjects() throws Exception {
		PresentationAdapterFactory presentation = new PresentationAdapterFactory(new ReflectiveItemProviderAdapterFactory(),
				Presentation.empty().label(M.person, "{first} {last}"));
		ModelDocument shown = new ModelDocument(M.team, presentation, DeletionRules.fromAnnotations());
		shown.setEngines(engines);
		shown.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, VellumTestServer.admin());
		EditorValidation validation = shown.enableValidation(new VernacularValidator(new ValidatorRegistry()
				.register(ClassValidator.of(M.person, Rules.notBlank("person.first", M.personFirst)))));
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(shown.createNew(uri, team));
		try {
			EObject before = M.members(shown.getRoot()).get(0);
			presentation.getText(before);
			ok(shown.createBranch("draft", null));
			ok(shown.switchBranch("draft"));
			EObject after = M.members(shown.getRoot()).get(0);
			assertNotSame(before, after);
			presentation.getText(after);
			List<Object> refreshed = new ArrayList<>();
			presentation.addListener(notification -> refreshed.add(notification.getNotifier()));

			shown.getEditingDomain().getCommandStack()
					.execute(SetCommand.create(shown.getEditingDomain(), after, M.personFirst, ""));

			assertTrue(refreshed.contains(after), refreshed::toString);
			assertTrue(validation.getTracker().getDiagnostic(after).getSeverity() >= Diagnostic.WARNING,
					"the new objects are validated");
			assertEquals(List.of(), before.eAdapters().stream().map(adapter -> adapter.getClass().getName())
					.filter(name -> name.startsWith("com.humanfactor.emf.vernacular.")).toList(),
					"and those shown before aren't followed");
			shown.getEditingDomain().getCommandStack().undo();
			assertEquals("Ann", after.eGet(M.personFirst));
		} finally {
			shown.close();
		}
	}

	@Test
	void on06_saveAsHasTheCopysObjectsShown() throws Exception {
		EObject ann = shareAnn();
		List<EObject> opened = new ArrayList<>();
		document.addListener(new DocumentListener() {
			@Override
			public void opened(ModelDocument d) {
				opened.add(ann());
			}
		});
		ok(document.saveAs(URI.createURI(uri.toString().replace("/on06", "/copy-on06"))));
		assertNotSame(ann, ann());
		assertEquals(List.of(ann()), opened);
	}

	@Test
	void on06_aMergeWaitsToBeCommittedAndItsCommitIsAMerge() throws Exception {
		shareAnn();
		newBranch("draft");
		set(ann(), M.personFirst, "Ada");
		ok(OfflineModels.commit(document, "Ada"));
		switchTo("trunk");
		set(ann(), M.personAge, 31);

		merge("draft");

		assertEquals("Ada", ann().eGet(M.personFirst));
		assertEquals(31, ann().eGet(M.personAge), "with the user's own uncommitted change");
		assertTrue(offline.getCommitAction().isEnabled());
		assertEquals(List.of(), resolverAsked);
		ok(OfflineModels.commit(document, "Merged"));
		EDocumentCommit merged = document.getHistory().getCommits(null).get(0);
		assertTrue(merged.isMerge());
		assertFalse(document.getHistory().getCommits(null).get(1).isMerge());
	}

	@Test
	void on06_aMergesConflictsAreAskedAboutOnceAndResolvingMerges() throws Exception {
		shareAnn();
		newBranch("draft");
		set(ann(), M.personAge, 32);
		ok(OfflineModels.commit(document));
		switchTo("trunk");
		set(ann(), M.personAge, 31);
		ok(OfflineModels.commit(document));
		asked.clear();

		merge("draft");

		assertEquals(1, resolverAsked.size(), "asked once");
		assertEquals(1, asked.size(), "which branch, and no error: " + asked);
		assertTrue(document.hasConflicts());
		assertEquals(31, ann().eGet(M.personAge), "nothing is merged yet");
		ConflictChoices.Row row = resolverAsked.get(0).getRows().get(0);
		assertEquals(ann(), row.element());

		resolverAnswer = choices -> {
			choices.choose(ann(), EDocumentConflict.Resolution.KEEP_THEIRS);
			return Outcome.RESOLVE;
		};
		offline.getResolveConflictsAction().run();
		drain();
		assertEquals(32, ann().eGet(M.personAge));
		assertFalse(document.hasConflicts());
		offline.getCommitAction().run();
		assertTrue(document.getHistory().getCommits(null).get(0).isMerge());
	}

	@Test
	void on06_objectsThatShareAKeyAfterAMergeAreAskedAbout() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		shareAnn();
		newBranch("draft");
		add("Eve", "Fox", 40);
		ok(OfflineModels.commit(document));
		switchTo("trunk");
		add("Eve", "Fox", 41);
		ok(OfflineModels.commit(document));

		merge("draft");

		assertEquals(1, keysAsked.size());
		assertEquals(List.of("Age 41 40"), keysAsked.get(0).getRows().get(0).features().stream()
				.map(f -> f.name() + " " + f.mine() + " " + f.theirs()).toList());
	}

	/** Keys the members by first and last name, as the application's own setting. */
	private void keyMembers(OnDuplicate onDuplicate) {
		document.getOptions().put(EDocumentKeyPolicies.OPTION_KEY_SETTINGS,
				(Function<EReference, EDocumentKeySettings>) reference -> reference == M.teamMembers
						? new EDocumentKeySettings(List.of("first", "last"), null, null, null, onDuplicate)
						: null);
	}

	private EObject add(String first, String last, int age) {
		EObject person = M.newPerson(first, last, age);
		document.getEditingDomain().getCommandStack().execute(
				AddCommand.create(document.getEditingDomain(), document.getRoot(), M.teamMembers, person));
		return person;
	}

	private int members() {
		return M.members(document.getRoot()).size();
	}

	/** Dana and Sam each add an Eve Fox; hers is committed. */
	private EObject bothAddEve() throws Exception {
		EObject theirEve = M.newPerson("Eve", "Fox", 40);
		other.getCommandStack().execute(
				AddCommand.create(other.getEditingDomain(), other.getRoot(), M.teamMembers, theirEve));
		((VellumDocument) other).commit(VellumTestServer.signedIn(), null);
		return add("Eve", "Fox", 41);
	}

	@Test
	void anUpdateThatLeavesADuplicateKeyAsksWhichToKeep() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		EObject ann = shareAnn();
		EObject eve = bothAddEve();
		set(ann, M.personBuddy, eve);

		offline.getUpdateAction().run();
		drain();

		assertEquals(1, keysAsked.size(), "asked once");
		assertEquals(List.of(), resolverAsked, "nothing is in conflict by itself");
		assertEquals(List.of(), asked, "and no error");
		KeyConflictChoices.Row row = keysAsked.get(0).getRows().get(0);
		assertEquals("Eve, Fox", row.key());
		assertTrue(row.in().endsWith(", Members"), row.in());
		assertEquals(List.of("Age 41 40"),
				row.features().stream().map(f -> f.name() + " " + f.mine() + " " + f.theirs()).toList());
		assertNull(keysAsked.get(0).getChoice(row), "nothing is chosen for the user");
		assertEquals(Set.of(Overlay.CONFLICT), layer().getOverlays(eve));
		assertFalse(document.hasConflicts());
		assertTrue(offline.getResolveConflictsAction().isEnabled(), "for asking again later");

		keysAnswer = choices -> {
			choices.choose(choices.getRows().get(0), EDocumentKeyConflict.Resolution.KEEP_THEIRS);
			return true;
		};
		offline.getResolveConflictsAction().run();

		assertEquals(List.of(), document.getKeyConflicts());
		assertFalse(offline.getResolveConflictsAction().isEnabled());
		assertEquals(2, members());
		EObject kept = M.members(document.getRoot()).get(1);
		assertEquals(40, kept.eGet(M.personAge));
		assertSame(kept, ann.eGet(M.personBuddy), "what referred to mine refers to the one kept");
		document.getEditingDomain().getCommandStack().undo();
		assertEquals(3, members(), "one command");
		assertSame(eve, ann.eGet(M.personBuddy));
		document.getEditingDomain().getCommandStack().redo();
		offline.getCommitAction().run();
		assertEquals(List.of(), asked);
		assertFalse(OfflineModels.isCommitNeeded(document));
	}

	@Test
	void aCommitWithADuplicateKeyAsksUntilItIsDecided() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		shareAnn();
		add("Ann", "Lee", 31);

		offline.getCommitAction().run();
		assertEquals(1, keysAsked.size());
		assertEquals(List.of(), asked);
		assertTrue(offline.getCommitAction().isEnabled(), "nothing was sent");
		offline.getCommitAction().run();
		assertEquals(2, keysAsked.size(), "asked again after Cancel");
		offline.getSyncAction().run();
		drain();
		assertEquals(3, keysAsked.size(), "and by Sync");

		keysAnswer = choices -> {
			choices.choose(choices.getRows().get(0), EDocumentKeyConflict.Resolution.KEEP_ALL);
			return true;
		};
		offline.getCommitAction().run();
		assertEquals(4, keysAsked.size());
		assertFalse(offline.getResolveConflictsAction().isEnabled());
		offline.getCommitAction().run();
		assertEquals(4, keysAsked.size(), "decided");
		assertFalse(OfflineModels.isCommitNeeded(document));
		assertEquals(2, members());
	}

	@Test
	void changingTheKeySettlesADuplicate() throws Exception {
		keyMembers(OnDuplicate.REJECT);
		shareAnn();
		EObject second = add("Ann", "Lee", 31);
		offline.getCommitAction().run();
		KeyConflictChoices choices = keysAsked.get(0);
		KeyConflictChoices.Row row = choices.getRows().get(0);
		assertFalse(choices.canChoose(row, EDocumentKeyConflict.Resolution.KEEP_ALL), "the policy rejects it");
		assertThrows(IllegalArgumentException.class,
				() -> choices.choose(row, EDocumentKeyConflict.Resolution.KEEP_ALL));

		set(second, M.personFirst, "Anne");
		assertFalse(offline.getResolveConflictsAction().isEnabled());
		offline.getCommitAction().run();
		assertEquals(1, keysAsked.size());
		assertFalse(OfflineModels.isCommitNeeded(document));
	}

	@Test
	void duplicatesAreAskedAboutAfterConflicts() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		EObject ann = shareAnn();
		theyCommit(M.personAge, 50);
		bothAddEve();
		set(ann, M.personAge, 51);

		offline.getUpdateAction().run();
		drain();
		assertEquals(1, resolverAsked.size());
		assertEquals(0, keysAsked.size(), "not while conflicts are left for later");

		resolverAnswer = choices -> Outcome.RESOLVE;
		offline.getResolveConflictsAction().run();
		drain();
		assertEquals(2, resolverAsked.size());
		assertEquals(1, keysAsked.size(), "resolving brought their Eve in");
		assertEquals(List.of(), asked);
	}

	@Test
	void theDuplicateKeysDialogResolvesWhatIsChosen() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		shareAnn();
		bothAddEve();
		add("Bo", "Ray", 20);
		add("Bo", "Ray", 21);
		offline.getUpdateAction().run();
		KeyConflictChoices choices = keysAsked.get(0);
		assertEquals(List.of("Eve, Fox", "Bo, Ray"), choices.getRows().stream().map(KeyConflictChoices.Row::key).toList());

		KeyConflictDialog dialog = new KeyConflictDialog(null, choices, "Crew");
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			Shell shell = dialog.getShell();
			Tree tree = first(shell, Tree.class);
			Button all = find(shell, Button.class, "Keep &All");
			Button mine = find(shell, Button.class, "Keep &Mine");
			Button theirs = find(shell, Button.class, "Keep &Theirs");
			Button resolve = find(shell, Button.class, "Resolve");
			assertEquals("Undecided", tree.getItem(0).getText(4));
			TreeItem age = tree.getItem(0).getItem(0);
			assertEquals(List.of("Age", "41", "40"), List.of(age.getText(0), age.getText(2), age.getText(3)));
			assertFalse(resolve.isEnabled(), "nothing chosen");
			assertTrue(all.isEnabled() && mine.isEnabled() && theirs.isEnabled(), "the first is selected");
			assertTrue(says(shell, "those in documents that aren't open will break"));

			mine.notifyListeners(SWT.Selection, null);
			assertEquals("Mine", tree.getItem(0).getText(4));
			assertTrue(resolve.isEnabled());

			tree.setSelection(tree.getItem(1).getItem(0));
			tree.notifyListeners(SWT.Selection, new Event());
			assertTrue(all.isEnabled(), "a feature selects its duplicate");
			assertFalse(mine.isEnabled() || theirs.isEnabled(), "both are mine");
			assertTrue(says(shell, "All of them are yours."));
			assertEquals("20 / 21", tree.getItem(1).getItem(0).getText(2));
			resolve.notifyListeners(SWT.Selection, null);
			assertEquals(IDialogConstants.OK_ID, dialog.getReturnCode());
		} finally {
			dialog.close();
		}
		assertEquals(Map.of(choices.getRows().get(0).conflict(), EDocumentKeyConflict.Resolution.KEEP_MINE),
				choices.getChoices());
		ok(document.resolveKeys(choices.getChoices()));
		assertEquals(List.of(List.of("Bo", "Ray")),
				document.getKeyConflicts().stream().map(EDocumentKeyConflict::values).toList(), "the other is left");
	}

	/** Dana's Eve has a buddy and mine scores, and their ages differ; she is mine and hers in one. */
	@Test
	void combiningTakesWhatOnlyOneHasAndAsksWhereTheyDiffer() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		EObject ann = shareAnn();
		EObject eve = bothAddEve();
		set(eve, M.personScores, List.of(7));
		set(eve, M.personBuddy, ann);
		set(ann, M.personBuddy, eve);
		keysAnswer = choices -> {
			KeyConflictChoices.Row row = choices.getRows().get(0);
			assertEquals(List.of("Age 41 40", "Buddy Person Ann (none)", "Scores 7 (none)"),
					row.features().stream().map(f -> f.name() + " " + f.mine() + " " + f.theirs()).toList());
			assertEquals(List.of("Age 41 40"),
					choices.getValues(row).stream().map(v -> v.name() + " " + v.mine() + " " + v.theirs()).toList(),
					"what only mine has isn't asked about");
			choices.choose(row, EDocumentKeyConflict.Resolution.COMBINE);
			assertTrue(choices.isIncomplete(row));
			assertFalse(choices.canResolve());
			choices.take(row, choices.getValues(row).get(0), eve);
			return choices.canResolve();
		};

		offline.getUpdateAction().run();
		drain();

		assertEquals(1, keysAsked.size());
		assertEquals(List.of(), asked);
		assertEquals(2, members());
		EObject one = M.members(document.getRoot()).get(1);
		assertFalse(one == eve, "theirs is kept");
		assertEquals(41, one.eGet(M.personAge));
		assertEquals(List.of(7), one.eGet(M.personScores));
		assertSame(ann, one.eGet(M.personBuddy));
		assertSame(one, ann.eGet(M.personBuddy));
		document.getEditingDomain().getCommandStack().undo();
		assertEquals(3, members(), "one command");
		document.getEditingDomain().getCommandStack().redo();
		offline.getCommitAction().run();
		assertEquals(List.of(), asked);
		assertFalse(OfflineModels.isCommitNeeded(document));
	}

	@Test
	void combiningWithoutEveryValueChosenChangesNothing() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		shareAnn();
		bothAddEve();
		keysAnswer = choices -> {
			choices.choose(choices.getRows().get(0), EDocumentKeyConflict.Resolution.COMBINE);
			return true;
		};
		offline.getUpdateAction().run();
		drain();
		assertEquals(List.of("error Resolve Failed"), asked);
		assertEquals(3, members());
	}

	@Test
	void theDuplicateKeysDialogCombinesOnceEveryValueIsTaken() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		EObject ann = shareAnn();
		EObject theirEve = M.newPerson("Eve", "Fox", 40);
		theirEve.eSet(M.personBuddy, M.members(other.getRoot()).get(0));
		other.getCommandStack().execute(
				AddCommand.create(other.getEditingDomain(), other.getRoot(), M.teamMembers, theirEve));
		((VellumDocument) other).commit(VellumTestServer.signedIn(), null);
		EObject eve = add("Eve", "Fox", 41);
		set(eve, M.personBuddy, eve);
		set(eve, M.personScores, List.of(7));
		EObject bo = add("Bo", "Ray", 20);
		EObject secondBo = add("Bo", "Ray", 21);
		offline.getUpdateAction().run();
		KeyConflictChoices choices = keysAsked.get(0);

		KeyConflictDialog dialog = new KeyConflictDialog(null, choices, "Crew");
		dialog.setBlockOnOpen(false);
		dialog.open();
		try {
			Shell shell = dialog.getShell();
			Tree tree = first(shell, Tree.class);
			Button resolve = find(shell, Button.class, "Resolve");
			assertEquals(3, tree.getItem(0).getItemCount(), "age, buddy and scores differ");
			assertTrue(says(shell, "theirs gets what only yours has"));
			find(shell, Button.class, "&Combine").notifyListeners(SWT.Selection, null);

			assertEquals("Values undecided", tree.getItem(0).getText(4));
			assertFalse(resolve.isEnabled());
			assertEquals(List.of("Age", "Buddy"),
					Arrays.stream(tree.getItem(0).getItems()).map(TreeItem::getText).toList(), "only mine has scores");
			assertSame(tree.getItem(0).getItem(0), tree.getSelection()[0], "goes on to what is to be chosen");
			assertEquals("Undecided", tree.getSelection()[0].getText(4));
			find(shell, Button.class, "Take Mine").notifyListeners(SWT.Selection, null);
			assertEquals("Mine", tree.getItem(0).getItem(0).getText(4));
			assertSame(tree.getItem(0).getItem(1), tree.getSelection()[0], "goes on to the next");
			assertEquals("Values undecided", tree.getItem(0).getText(4));
			assertFalse(resolve.isEnabled());
			find(shell, Button.class, "Take Theirs").notifyListeners(SWT.Selection, null);
			assertEquals("Theirs", tree.getItem(0).getItem(1).getText(4));
			assertEquals("Combined", tree.getItem(0).getText(4));
			assertTrue(resolve.isEnabled());
			tree.setSelection(tree.getItem(0).getItem(0));
			tree.notifyListeners(SWT.Selection, new Event());
			find(shell, Button.class, "Take Theirs").notifyListeners(SWT.Selection, null);
			assertEquals("Theirs", tree.getItem(0).getItem(0).getText(4), "a value can be chosen again");

			tree.setSelection(tree.getItem(1));
			tree.notifyListeners(SWT.Selection, new Event());
			assertTrue(says(shell, "the first gets what only the others have"));
			find(shell, Button.class, "&Combine").notifyListeners(SWT.Selection, null);
			assertFalse(resolve.isEnabled(), "the second lacks a value");
			assertEquals("20 / 21", tree.getItem(1).getItem(0).getText(2));
			find(shell, Button.class, "Take Mine 2").notifyListeners(SWT.Selection, null);
			assertEquals("Mine 2", tree.getItem(1).getItem(0).getText(4));

			find(shell, Button.class, "Keep &All").notifyListeners(SWT.Selection, null);
			assertEquals("All", tree.getItem(1).getText(4));
			assertEquals("Age", tree.getItem(1).getItem(0).getText());
			assertEquals("", tree.getItem(1).getItem(0).getText(4), "all that differs again");
			assertNull(find(shell, Button.class, "Take Mine 2"), "nothing to take");
			find(shell, Button.class, "&Combine").notifyListeners(SWT.Selection, null);
			assertEquals("Combined", tree.getItem(1).getText(4), "what was taken is remembered");
			resolve.notifyListeners(SWT.Selection, null);
			assertEquals(IDialogConstants.OK_ID, dialog.getReturnCode());
		} finally {
			dialog.close();
		}
		ok(document.resolveKeys(choices.getChoices(), choices.getTakenValues()));
		assertEquals(List.of(), document.getKeyConflicts());
		assertEquals(3, members());
		assertEquals(21, bo.eGet(M.personAge));
		assertFalse(M.members(document.getRoot()).contains(secondBo));
		EObject one = M.members(document.getRoot()).stream().filter(p -> "Eve".equals(p.eGet(M.personFirst)))
				.findFirst().orElseThrow();
		assertEquals(40, one.eGet(M.personAge));
		assertSame(ann, one.eGet(M.personBuddy));
		assertEquals(List.of(7), one.eGet(M.personScores));
	}

	/** Both boxes named A hold a pen, so combining the boxes leaves two pens in one. */
	@Test
	void combiningAsksNextAboutWhatItBringsTogether() throws Exception {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EPackage shelves = f.createEPackage();
		shelves.setName("shelves");
		shelves.setNsPrefix("shelves");
		shelves.setNsURI("http://www.humanfactor.com/vernacular/test/shelves");
		EClass shelf = thing(shelves, "Shelf");
		EClass box = thing(shelves, "Box");
		EClass item = thing(shelves, "Item");
		EReference boxes = holds(shelf, "boxes", box);
		EReference items = holds(box, "items", item);
		EPackage.Registry.INSTANCE.put(shelves.getNsURI(), shelves);
		ModelDocument shelfDocument = new ModelDocument(shelf, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		try {
			shelfDocument.setEngines(engines);
			shelfDocument.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, VellumTestServer.admin());
			shelfDocument.getOptions().put(EDocumentKeyPolicies.OPTION_KEY_SETTINGS,
					(Function<EReference, EDocumentKeySettings>) reference -> new EDocumentKeySettings(
							List.of("name"), null, null, null, OnDuplicate.CONFLICT));
			EObject root = thing(shelf, "Shelf", 0);
			ok(shelfDocument.createNew(uri, root));
			for (int i = 1; i <= 2; i++) {
				EObject one = thing(box, "A", 5);
				held(one, items).add(thing(item, "Pen", i));
				shelfDocument.getEditingDomain().getCommandStack().execute(
						AddCommand.create(shelfDocument.getEditingDomain(), shelfDocument.getRoot(), boxes, one));
			}
			for (int i = 0; i < 2; i++) {
				shelfDocument.getEditingDomain().getCommandStack().execute(AddCommand.create(
						shelfDocument.getEditingDomain(), shelfDocument.getRoot(), boxes, thing(box, "B", 0)));
			}
			assertEquals(List.of(), shelfDocument.getKeyConflicts(), "until a Commit is refused for them");
			assertEquals(Diagnostic.ERROR, OfflineModels.commit(shelfDocument, null).getSeverity());
			List<List<String>> shown = new ArrayList<>();
			ConflictResolver answers = new ConflictResolver() {
				@Override
				public Outcome resolve(Shell shell, ConflictChoices choices, String name) {
					throw new AssertionError("nothing is in conflict by itself");
				}

				@Override
				public boolean resolveKeys(Shell shell, KeyConflictChoices choices, String name) {
					shown.add(choices.getRows().stream().map(KeyConflictChoices.Row::key).toList());
					KeyConflictChoices.Row row = choices.getRows().get(0);
					choices.choose(row, EDocumentKeyConflict.Resolution.COMBINE);
					for (KeyConflictChoices.Value value : choices.getValues(row)) {
						choices.take(row, value, row.conflict().mine().get(1));
					}
					return true;
				}
			};

			ok(DuplicateKeys.resolve(shelfDocument, "Shelf", null, answers, String::valueOf,
					shelfDocument.getValueEditors()));

			assertEquals(List.of(List.of("A", "B"), List.of("Pen")), shown, "B, left undecided, isn't asked about again");
			EObject one = held(shelfDocument.getRoot(), boxes).get(0);
			assertEquals(List.of(2), held(one, items).stream().map(pen -> pen.eGet(item.getEStructuralFeature("size")))
					.toList());
			assertEquals(3, held(shelfDocument.getRoot(), boxes).size());
		} finally {
			shelfDocument.close();
			EPackage.Registry.INSTANCE.remove(shelves.getNsURI());
		}
	}

	@Test
	void aMapsEntriesAreTakenByKeyAndWhatCantBeChangedIsOnlyShown() {
		EAnnotation yours = EcoreFactory.eINSTANCE.createEAnnotation();
		yours.setSource("note");
		yours.getDetails().put("color", "red");
		EAnnotation theirs = EcoreFactory.eINSTANCE.createEAnnotation();
		theirs.setSource("note");
		theirs.getDetails().put("size", "big");
		theirs.getDetails().put("color", "blue");
		EDocumentKeyConflict conflict = new EDocumentKeyConflict(EcorePackage.Literals.EMODEL_ELEMENT__EANNOTATIONS, null,
				List.of(EcorePackage.Literals.EANNOTATION__SOURCE), List.of("note"), List.of(yours), List.of(theirs), false);
		List<EObject> both = List.of(theirs, yours);
		KeyConflictChoices choices = new KeyConflictChoices(List.of(conflict), "Notes", String::valueOf,
				document.getValueEditors(),
				asked -> List.of(
						new EDocumentKeyConflict.Difference(EcorePackage.Literals.EANNOTATION__DETAILS, "color", both, false),
						new EDocumentKeyConflict.Difference(EcorePackage.Literals.EANNOTATION__SOURCE, null, both, true)));
		KeyConflictChoices.Row row = choices.getRows().get(0);
		choices.choose(row, EDocumentKeyConflict.Resolution.COMBINE);

		KeyConflictChoices.Value color = choices.getValues(row).get(0);
		KeyConflictChoices.Value source = choices.getValues(row).get(1);
		assertEquals(List.of("Details color", "red", "blue"), List.of(color.name(), color.mine(), color.theirs()));
		assertTrue(source.readOnly());
		assertFalse(choices.canTake(source, yours));
		assertThrows(IllegalArgumentException.class, () -> choices.take(row, source, yours));
		assertTrue(choices.isIncomplete(row));
		choices.take(row, color, yours);
		assertFalse(choices.isIncomplete(row), "what can't be changed isn't waited for");
		assertSame(yours, choices.getTaken(row, color));
		assertEquals("Mine", choices.getWhose(row, yours));
		assertTrue(choices.canResolve());
	}

	private static EClass thing(EPackage owner, String name) {
		EClass made = EcoreFactory.eINSTANCE.createEClass();
		made.setName(name);
		for (String attribute : List.of("name", "size")) {
			EAttribute each = EcoreFactory.eINSTANCE.createEAttribute();
			each.setName(attribute);
			each.setEType("name".equals(attribute) ? EcorePackage.Literals.ESTRING : EcorePackage.Literals.EINT);
			made.getEStructuralFeatures().add(each);
		}
		owner.getEClassifiers().add(made);
		return made;
	}

	private static EReference holds(EClass owner, String name, EClass type) {
		EReference made = EcoreFactory.eINSTANCE.createEReference();
		made.setName(name);
		made.setEType(type);
		made.setContainment(true);
		made.setUpperBound(-1);
		owner.getEStructuralFeatures().add(made);
		return made;
	}

	private static EObject thing(EClass type, String name, int size) {
		EObject made = EcoreUtil.create(type);
		made.eSet(type.getEStructuralFeature("name"), name);
		made.eSet(type.getEStructuralFeature("size"), size);
		return made;
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> held(EObject owner, EReference reference) {
		return (List<EObject>) owner.eGet(reference);
	}

	private static boolean says(Composite parent, String text) {
		return Arrays.stream(parent.getChildren()).anyMatch(child -> child instanceof Label label
				&& label.getText().contains(text) || child instanceof Composite composite && says(composite, text));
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

	private List<String> comments() throws Exception {
		return document.getHistory().getCommits(null).stream().map(EDocumentCommit::comment).toList();
	}

	@Test
	void historyIsInTheMenuOnceAndEnabledOnceTheModelIsShared() throws Exception {
		assertSame(offline.getHistoryAction(), actions.addHistoryAction());
		assertEquals(1, actions.getSaveActions().stream().filter(offline.getHistoryAction()::equals).count());
		assertFalse(offline.getHistoryAction().isEnabled(), "nothing is open");

		document.getOptions().put(VellumDocumentEngine.OPTION_SHARE_ON_NEW, false);
		ok(document.createNew(uri, M.newTeam("Crew")));
		assertFalse(OfflineModels.isShared(document));
		assertFalse(offline.getHistoryAction().isEnabled(), "never shared");

		ok(OfflineModels.share(document));
		assertTrue(offline.getHistoryAction().isEnabled());
		assertEquals("trunk", document.getBranch());
	}

	@Test
	void commitAndSyncRecordTheCommentAskedFor() throws Exception {
		EObject ann = shareAnn();
		document.getInteraction().commitComment(true);
		set(ann, M.personFirst, "Ada");
		comment = " Ann is Ada ";
		offline.getCommitAction().run();
		assertEquals("Ann is Ada", comments().get(0));

		set(ann, M.personAge, 31);
		comment = "Ada's birthday";
		offline.getSyncAction().run();
		assertEquals(List.of("Ada's birthday", "Ann is Ada"), comments().subList(0, 2));
		assertEquals(List.of("comment for " + document.getDisplayName(), "comment for " + document.getDisplayName()), asked);

		offline.getSyncAction().run();
		assertEquals(2, asked.size(), "nothing to commit, so nothing to ask");
	}

	@Test
	void cancellingTheCommentCommitsNothing() throws Exception {
		EObject ann = shareAnn();
		document.getInteraction().commitComment(true);
		int before = comments().size();
		set(ann, M.personFirst, "Ada");
		comment = null;

		offline.getCommitAction().run();
		offline.getSyncAction().run();

		assertEquals(2, asked.size());
		assertTrue(document.isDirty(), "not even saved");
		assertEquals(before, comments().size());
	}

	@Test
	void noCommentIsAskedForUnlessTheApplicationWantsOne() throws Exception {
		set(shareAnn(), M.personFirst, "Ada");
		offline.getCommitAction().run();
		assertEquals(List.of(), asked);
		assertFalse(OfflineModels.isCommitNeeded(document));
	}

	@Test
	void listenersHearCommittedForCommitButNotForSave() throws Exception {
		EObject ann = shareAnn();
		List<String> heard = new CopyOnWriteArrayList<>();
		document.addListener(new DocumentListener() {
			@Override
			public void saved(ModelDocument saved) {
				heard.add("saved");
			}

			@Override
			public void committed(ModelDocument committed) {
				heard.add("committed");
			}
		});
		set(ann, M.personFirst, "Ada");
		ok(document.save());
		assertEquals(List.of("saved"), heard, "Save keeps the change in the local copy");
		ok(OfflineModels.commit(document));
		assertEquals(List.of("saved", "committed"), heard);
	}
}
