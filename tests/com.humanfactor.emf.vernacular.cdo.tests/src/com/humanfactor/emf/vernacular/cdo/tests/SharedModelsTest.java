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

import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictResolver;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictDialog;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.TreeItem;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.IChangeNotifier;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.ViewerNotification;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.action.IAction;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Outcome;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictDialog;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory.Overlay;
import com.humanfactor.emf.vernacular.edit.VernacularCommands;
import com.humanfactor.emf.vernacular.edit.decorate.DecoratedImage;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflict.Resolution;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentLocks;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.bindery.engine.xmi.XmiDocumentEngine;

/** The overlays, Commit, Rollback and Open Shared... of {@link SharedModels}. */
@ExtendWith(NamedControls.class)
class SharedModelsTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private URI uri;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private ModelDocument document;
	private DocumentActions actions;
	private SharedModels shared;
	private EDocument other;
	private CountDownLatch changed;

	/** What SharedModels hands to the display thread, run by {@link #drain()} on the test thread. */
	private final ConcurrentLinkedQueue<Runnable> displayQueue = new ConcurrentLinkedQueue<>();

	/** How the conflict questions are answered, and what they showed. */
	private final List<ConflictChoices> resolverAsked = new CopyOnWriteArrayList<>();
	private Function<ConflictChoices, Outcome> resolverAnswer = choices -> Outcome.CANCEL;
	private final List<KeyConflictChoices> keysAsked = new CopyOnWriteArrayList<>();
	private Predicate<KeyConflictChoices> keysAnswer = choices -> false;

	/** What the questions are answered with, and what they were asked. */
	private boolean rollBack;
	private URI chosen;
	private URI chosenToShare;
	private String address;
	private boolean askedAddress;
	private final List<String> asked = new CopyOnWriteArrayList<>();
	private final List<EDocumentEngine> offered = new CopyOnWriteArrayList<>();

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() {
		server = new CdoTestServer();
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client();
		theirs = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setEngines(mine);
		changed = new CountDownLatch(1);
		document.addListener(new DocumentListener() {
			@Override
			public void changedByOthers(ModelDocument d) {
				changed.countDown();
			}
		});
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		shared = SharedModels.install(document, actions, displayQueue::add)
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

		@Override
		public URI chooseToShare(Shell shell, EDocument open, List<EDocumentEngine> engines) {
			offered.addAll(engines);
			return chosenToShare;
		}

		@Override
		public String askAddress(Shell shell, String title, String message, String initial,
				UnaryOperator<String> problem) {
			askedAddress = true;
			if (address != null && problem.apply(address) != null) {
				asked.add(problem.apply(address));
				return null;
			}
			return address;
		}

		@Override
		public boolean confirmRollback(Shell shell, String question) {
			asked.add(question);
			return rollBack;
		}
	}

	/** Sam creates the shared crew with Ann Lee in it. */
	private EObject shareAnn() {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		Diagnostic created = document.createNew(uri, team);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
		return M.members(document.getRoot()).get(0);
	}

	/** Runs what was handed to the display thread, as the display would. */
	private void drain() {
		for (Runnable next; (next = displayQueue.poll()) != null;) {
			next.run();
		}
	}

	/** Ann's first name is changed by me and, committed first, by the other user. */
	private EObject conflictOnAnn() throws Exception {
		EObject ann = shareAnn();
		other = theirs.open(uri, Map.of(), null);
		set(ann, M.personFirst, "Mine");
		EObject theirAnn = M.members(other.getRoot()).get(0);
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), theirAnn, M.personFirst, "Theirs"));
		other.save(null, null);
		assertTrue(changed.await(10, TimeUnit.SECONDS));
		assertTrue(document.hasConflicts());
		return ann;
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	private SharedStateAdapterFactory layer() {
		document.getLabelAdapterFactory();
		return shared.getStateLayers().get(0);
	}

	private Object image(EObject object) {
		return ((IItemLabelProvider) document.getLabelAdapterFactory().adapt(object, IItemLabelProvider.class))
				.getImage(object);
	}

	private static List<String> ids(MenuManager menu) {
		List<String> ids = new ArrayList<>();
		for (IContributionItem item : menu.getItems()) {
			if (item instanceof ActionContributionItem action && action.getAction().getId() != null) {
				ids.add(action.getAction().getId());
			}
		}
		return ids;
	}

	@Test
	void theActionsJoinTheFileMenuAfterOpenAndSaveAs() {
		MenuManager menu = new MenuManager();
		actions.fillFileMenu(menu);

		List<String> ids = ids(menu);
		int open = ids.indexOf("com.humanfactor.emf.vernacular.app.ui.open");
		assertEquals(List.of("com.humanfactor.emf.vernacular.cdo.ui.openShared", "com.humanfactor.emf.vernacular.cdo.ui.addRepository"),
				ids.subList(open + 1, open + 3));
		assertTrue(ids.contains("com.humanfactor.emf.vernacular.cdo.ui.saveOnServer"));
		int saveAs = ids.indexOf("org.eclipse.ui.file.saveAs");
		assertEquals(List.of("com.humanfactor.emf.vernacular.cdo.ui.commit", "com.humanfactor.emf.vernacular.cdo.ui.rollback",
				"com.humanfactor.emf.vernacular.cdo.ui.resolveConflicts", "com.humanfactor.emf.vernacular.app.ui.showHistory"),
				ids.subList(saveAs + 1, saveAs + 5));
		assertEquals(List.of(shared.getCommitAction(), shared.getRollbackAction(), shared.getResolveConflictsAction(),
				shared.getHistoryAction()), actions.getSaveActions());
	}

	@Test
	void withOfflineWorkTooEachActionIsShownOnceAndRunsForTheOpenModel() {
		shared.dispose();
		actions.dispose();
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		OfflineActions offline = OfflineActions.install(document, actions, displayQueue::add);
		shared = SharedModels.install(document, actions, displayQueue::add);
		try {
			assertEquals(List.of("Commit", "Rollback", "Update", "Sync", "Resolve Conflicts...", "History"),
					actions.getSaveActions().stream().map(a -> a.getText().replace("&", "")).toList());
			IAction commit = actions.getSaveActions().get(0);
			assertFalse(commit.isEnabled());
			set(shareAnn(), M.personLast, "Kay");
			assertTrue(commit.isEnabled());
			assertFalse(offline.getCommitAction().isEnabled());

			commit.run();

			assertFalse(document.isDirty());
			assertFalse(commit.isEnabled());
		} finally {
			offline.dispose();
		}
	}

	private static void forgetRepositories() throws Exception {
		IEclipsePreferences preferences = InstanceScope.INSTANCE.getNode("com.humanfactor.emf.vernacular.cdo.ui");
		preferences.remove("repositories");
		preferences.flush();
	}

	/** A file with Ann in it, open in the document. */
	private URI fileWithAnn(Path folder) {
		mine.register(new XmiDocumentEngine(() -> mine), "file");
		URI file = URI.createFileURI(folder.resolve("Crew.team").toString());
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(document.createNew(file, team));
		return file;
	}

	private static void ok(Diagnostic result) {
		assertTrue(result.getSeverity() < Diagnostic.ERROR, result.getMessage());
	}

	@Test
	void aFileIsPutInARepositoryTheUserNamesAndBackInAFile(@TempDir Path folder) throws Exception {
		forgetRepositories();
		try {
			assertFalse(shared.getSaveOnServerAction().isEnabled(), "nothing is open");
			URI file = fileWithAnn(folder);
			set(M.members(document.getRoot()).get(0), M.personLast, "Kay");

			address = server.uri("repo").toString();
			chosenToShare = server.uri("repo/Crew");
			shared.getSaveOnServerAction().run();

			assertEquals(List.of(), asked);
			assertTrue(askedAddress, "no repository was known");
			assertEquals(uri, document.getURI(), "with the model's extension");
			assertTrue(document.isShared());
			assertFalse(document.isDirty());
			assertEquals("Kay", M.members(document.getRoot()).get(0).eGet(M.personLast), "with the unsaved change");
			assertFalse(Files.readString(Path.of(file.toFileString())).contains("Kay"), "the file is as last saved");
			assertFalse(document.getEditingDomain().getCommandStack().canUndo());
			set(M.members(document.getRoot()).get(0), M.personFirst, "Anna");
			assertTrue(shared.getCommitAction().isEnabled());
			shared.getCommitAction().run();
			other = theirs.open(uri, Map.of(), null);
			assertEquals("Anna", M.members(other.getRoot()).get(0).eGet(M.personFirst), "another user has it");

			URI copy = URI.createFileURI(folder.resolve("Copy.team").toString());
			assertTrue(actions.saveAs(copy));
			assertEquals(copy, document.getURI());
			assertFalse(document.isShared());
			assertFalse(shared.getCommitAction().isEnabled());
			set(M.members(document.getRoot()).get(0), M.personFirst, "Mine");
			ok(document.save());
			assertEquals(List.of(), asked);
		} finally {
			forgetRepositories();
		}
	}

	@Test
	void aRepositoryIsKeptOnceAServerAnswersThere() throws Exception {
		forgetRepositories();
		try {
			address = "localhost";
			shared.getAddRepositoryAction().run();
			assertEquals(List.of("Enter a server and a repository, such as cdo://localhost:2036/repo."), asked);

			asked.clear();
			address = "cdo://localhost:1/repo";
			shared.getAddRepositoryAction().run();
			assertEquals(1, asked.size());
			assertTrue(asked.get(0).startsWith("error Add Repository Failed: "), asked.get(0));
			EDocumentEngine engine = mine.findEngine("cdo").orElseThrow();
			assertEquals(List.of(), engine.getNamespace().getRoots());

			asked.clear();
			// An address inside the repository names it too.
			address = uri.toString();
			shared.getAddRepositoryAction().run();
			assertEquals(List.of(), asked);
			assertEquals(List.of(server.uri("repo")), engine.getNamespace().getRoots());

			// The next start of the application offers it without asking.
			EDocumentEngines next = CdoTestServer.client();
			try {
				shared.dispose();
				document.setEngines(next);
				shared = SharedModels.install(document, actions, displayQueue::add);
				askedAddress = false;
				shared.getOpenSharedAction().run();
				assertFalse(askedAddress);
				assertEquals(List.of(server.uri("repo")), next.findEngine("cdo").orElseThrow().getNamespace().getRoots());
			} finally {
				document.setEngines(mine);
				CdoTestServer.dispose(next);
			}
		} finally {
			forgetRepositories();
		}
	}

	@Test
	void transactionalDomainsCantMoveAModelToAServer(@TempDir Path folder) {
		document.setDomains(new TransactionalDomains());
		URI file = fileWithAnn(folder);
		Diagnostic refused = document.saveAs(uri);
		assertEquals(Diagnostic.ERROR, refused.getSeverity());
		assertEquals(file, document.getURI());
		assertThrows(Exception.class, () -> theirs.open(uri, Map.of(), null), "nothing was stored");
	}

	@Test
	void changedAndNewObjectsShowTheirStateUntilCommitted() {
		EObject ann = shareAnn();
		assertEquals(Set.of(), layer().getOverlays(ann));
		assertFalse(shared.getCommitAction().isEnabled(), "nothing to commit");

		set(ann, M.personLast, "Kay");
		EObject bo = M.newPerson("Bo", "Ray", 40);
		document.getEditingDomain().getCommandStack().execute(
				AddCommand.create(document.getEditingDomain(), document.getRoot(), M.teamMembers, bo));

		assertEquals(Set.of(Overlay.CHANGED), layer().getOverlays(ann));
		assertEquals(Set.of(Overlay.NEW), layer().getOverlays(bo));
		assertInstanceOf(DecoratedImage.class, image(ann), "the icon carries the overlay");
		assertTrue(shared.getCommitAction().isEnabled());
		assertTrue(shared.getRollbackAction().isEnabled());

		List<Object> updated = new CopyOnWriteArrayList<>();
		((IChangeNotifier) document.getLabelAdapterFactory()).addListener(notification -> {
			if (notification instanceof ViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
		image(bo);
		shared.getCommitAction().run();

		assertFalse(document.isDirty(), "Commit saves");
		assertEquals(Set.of(), layer().getOverlays(ann));
		assertEquals(Set.of(), layer().getOverlays(bo));
		assertTrue(updated.contains(ann) && updated.contains(bo), "their labels are updated: " + updated);
		assertFalse(shared.getCommitAction().isEnabled());
	}

	@Test
	void anObjectInConflictShowsIt() throws Exception {
		EObject ann = shareAnn();
		other = theirs.open(uri, Map.of(), null);
		set(ann, M.personFirst, "Mine");
		EObject theirAnn = M.members(other.getRoot()).get(0);
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), theirAnn, M.personFirst, "Theirs"));
		other.save(null, null);
		assertTrue(changed.await(10, TimeUnit.SECONDS));

		assertEquals(Set.of(Overlay.CONFLICT), layer().getOverlays(ann));
	}

	@Test
	void anObjectYouLockShowsIt() throws Exception {
		EObject ann = shareAnn();

		document.getEDocument().getLocks().lock(List.of(ann), null);

		assertEquals(Set.of(Overlay.LOCKED_BY_YOU), layer().getOverlays(ann));
	}

	@Test
	void rollbackAsksFirstThenDiscardsTheUncommittedChanges() {
		EObject ann = shareAnn();
		set(ann, M.personLast, "Kay");

		rollBack = false;
		shared.getRollbackAction().run();
		assertEquals("Kay", ann.eGet(M.personLast), "kept when the user says no");
		assertEquals(1, asked.size());
		assertTrue(asked.get(0).startsWith("Discard the uncommitted changes to "), asked.get(0));

		rollBack = true;
		shared.getRollbackAction().run();

		assertEquals("Lee", ann.eGet(M.personLast));
		assertFalse(document.isDirty());
		assertEquals(Set.of(), layer().getOverlays(ann));
		assertFalse(shared.getRollbackAction().isEnabled());
	}

	@Test
	void openSharedOpensWhatTheUserChoosesOnTheServer() throws Exception {
		EDocument created = mine.create(uri, M.newTeam("Crew"), Map.of(), null);
		created.close(EDocument.UnsavedChanges.DISCARD, null, null);
		assertTrue(shared.getOpenSharedAction().isEnabled());

		chosen = uri;
		shared.getOpenSharedAction().run();

		assertEquals(List.of(), asked);
		assertTrue(document.isOpen() && document.isShared());
		assertEquals(1, offered.size());
		assertNotNull(document.getRoot());
	}

	@Test
	void conflictsFromAnotherUserAskWhatToKeepOnceTheEventIsOver() throws Exception {
		EObject ann = conflictOnAnn();
		assertEquals(List.of(), resolverAsked, "not while Bindery reports the commit");

		drain();

		assertEquals(1, resolverAsked.size());
		ConflictChoices choices = resolverAsked.get(0);
		assertEquals(1, choices.getRows().size());
		ConflictChoices.Row row = choices.getRows().get(0);
		assertEquals(ann, row.element());
		assertFalse(row.deleted());
		ConflictChoices.Feature first = row.features().stream()
				.filter(feature -> feature.feature() == M.personFirst).findFirst().orElseThrow();
		assertEquals("Mine", first.mine());
		assertEquals("Theirs", first.theirs());
		assertEquals(Resolution.KEEP_MINE, choices.getChoice(ann), "mine is kept unless the user says otherwise");
		assertTrue(document.hasConflicts(), "Cancel leaves the conflict");
		assertTrue(shared.getResolveConflictsAction().isEnabled(), "for asking again later");
	}

	@Test
	void keepingMineResolvesAndTheChangeCanBeCommitted() throws Exception {
		EObject ann = conflictOnAnn();
		resolverAnswer = choices -> Outcome.RESOLVE;

		drain();

		assertFalse(document.hasConflicts());
		assertEquals("Mine", ann.eGet(M.personFirst));
		assertFalse(shared.getResolveConflictsAction().isEnabled());
		shared.getCommitAction().run();
		assertFalse(document.isDirty(), "committed: " + asked);
	}

	@Test
	void keepingTheirsTakesTheOtherUsersValue() throws Exception {
		EObject ann = conflictOnAnn();
		resolverAnswer = choices -> {
			choices.choose(ann, Resolution.KEEP_THEIRS);
			return Outcome.RESOLVE;
		};

		drain();

		assertFalse(document.hasConflicts());
		assertEquals("Theirs", ann.eGet(M.personFirst));
	}

	@Test
	void rollingBackFromTheDialogDiscardsMyChanges() throws Exception {
		EObject ann = conflictOnAnn();
		resolverAnswer = choices -> Outcome.ROLL_BACK;

		drain();

		assertFalse(document.hasConflicts());
		assertFalse(document.isDirty());
		assertEquals("Theirs", ann.eGet(M.personFirst));
	}

	@Test
	void committingWhileInConflictAsksAgain() throws Exception {
		conflictOnAnn();
		drain();
		assertEquals(1, resolverAsked.size());

		shared.getCommitAction().run();

		assertEquals(2, resolverAsked.size(), "the refused commit (EDOC-701) asks what to keep");
		assertTrue(asked.stream().noneMatch(question -> question.startsWith("error ")), asked.toString());
		assertTrue(document.hasConflicts(), "still in conflict after Cancel");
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

	@Test
	void aCommitOrSaveWithADuplicateKeyAsksWhichToKeep() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		shareAnn();
		add("Ann", "Lee", 31);

		shared.getCommitAction().run();
		assertEquals(1, keysAsked.size());
		assertTrue(shared.getResolveConflictsAction().isEnabled());
		assertFalse(actions.saveDocument(), "Save commits too");
		assertEquals(2, keysAsked.size());
		assertEquals(List.of(), asked, "the dialog, not an error");

		keysAnswer = choices -> {
			choices.choose(choices.getRows().get(0), EDocumentKeyConflict.Resolution.KEEP_THEIRS);
			return true;
		};
		shared.getResolveConflictsAction().run();
		assertEquals(1, members());
		assertFalse(shared.getResolveConflictsAction().isEnabled());
		assertTrue(actions.saveDocument());
		assertFalse(document.isDirty());
	}

	@Test
	void duplicatesInASharedModelCanBeCombined() throws Exception {
		keyMembers(OnDuplicate.CONFLICT);
		shareAnn();
		EObject second = add("Ann", "Lee", 31);
		set(second, M.personBuddy, second);
		keysAnswer = choices -> {
			KeyConflictChoices.Row row = choices.getRows().get(0);
			choices.choose(row, EDocumentKeyConflict.Resolution.COMBINE);
			assertEquals(List.of("Age"), choices.getValues(row).stream().map(KeyConflictChoices.Value::name).toList());
			choices.take(row, choices.getValues(row).get(0), second);
			return choices.canResolve();
		};

		shared.getCommitAction().run();

		assertEquals(1, keysAsked.size());
		assertEquals(List.of(), asked);
		EObject one = M.members(document.getRoot()).get(0);
		assertEquals(1, members());
		assertEquals(31, one.eGet(M.personAge));
		assertSame(one, one.eGet(M.personBuddy), "what referred to the other refers to the one kept");
		assertTrue(actions.saveDocument());
		assertFalse(document.isDirty());
	}

	@Test
	void anotherFailedSaveIsStillShown() throws Exception {
		shareAnn();
		add("Ann", "Lee", 31);
		server.close();
		assertFalse(actions.saveDocument());
		assertEquals(1, asked.size());
		assertTrue(asked.get(0).startsWith("error Save Failed: "), asked.get(0));
		assertEquals(List.of(), keysAsked);
	}

	@Test
	void resolveConflictsAsksAgainWhenChosen() throws Exception {
		conflictOnAnn();
		drain();

		shared.getResolveConflictsAction().run();

		assertEquals(2, resolverAsked.size());
	}

	@Test
	void aCommitRefusedForAnotherUsersLockShowsWhoHoldsIt() throws Exception {
		EObject ann = shareAnn();
		other = theirs.open(uri, Map.of(), null);
		set(ann, M.personLast, "Kay");
		other.getLocks().lock(List.of(M.members(other.getRoot()).get(0)), null);

		shared.getCommitAction().run();

		assertEquals(1, asked.size(), asked.toString());
		assertTrue(asked.get(0).startsWith("error Commit Failed: ") && asked.get(0).contains("locked by"),
				asked.get(0));
		assertTrue(document.isDirty(), "nothing was committed");
	}

	@Test
	void aDeletedObjectCanOnlyBeTakenAsTheOtherUserLeftIt() throws Exception {
		EObject ann = shareAnn();
		other = theirs.open(uri, Map.of(), null);
		set(ann, M.personFirst, "Mine");
		EObject theirAnn = M.members(other.getRoot()).get(0);
		other.getCommandStack().execute(RemoveCommand.create(other.getEditingDomain(),
				other.getRoot(), M.teamMembers, theirAnn));
		other.save(null, null);
		assertTrue(changed.await(10, TimeUnit.SECONDS));
		assertTrue(document.hasConflicts(), "changing an object another user deleted is a conflict");
		drain();

		ConflictChoices choices = resolverAsked.get(0);
		ConflictChoices.Row row = choices.getRows().get(0);
		assertTrue(row.deleted());
		assertEquals(Resolution.KEEP_THEIRS, choices.getChoice(row.element()));
		assertThrows(IllegalArgumentException.class,
				() -> choices.choose(row.element(), Resolution.KEEP_MINE));
	}

	@Test
	void theDialogListsTheConflictsAndReportsHowTheUserLeft() throws Exception {
		conflictOnAnn();
		resolverAnswer = choices -> {
			Shell shell = new Shell();
			try {
				ConflictDialog dialog = new ConflictDialog(shell, choices, "Crew.team");
				dialog.setBlockOnOpen(false);
				dialog.open();
				Tree tree = findTree(dialog.getShell());
				assertNotNull(tree, "the conflicts are listed");
				assertEquals(List.of("Object", "Mine", "Theirs", "Keep"),
						Arrays.stream(tree.getColumns()).map(TreeColumn::getText).toList());
				assertEquals(1, tree.getItemCount());
				Button mine = findButton(dialog.getShell(), "Keep &Mine");
				Button theirsKept = findButton(dialog.getShell(), "Keep &Theirs");
				assertTrue(mine.isEnabled() && theirsKept.isEnabled(), "the first is selected");
				theirsKept.notifyListeners(SWT.Selection, new Event());
				assertEquals("Theirs", tree.getItem(0).getText(3));
				assertEquals(Resolution.KEEP_THEIRS, choices.getChoice(choices.getRows().get(0).element()));
				tree.setSelection(tree.getItem(0).getItem(0));
				tree.notifyListeners(SWT.Selection, new Event());
				mine.notifyListeners(SWT.Selection, new Event());
				assertEquals("Mine", tree.getItem(0).getText(3), "a feature selects its object");
				tree.deselectAll();
				tree.notifyListeners(SWT.Selection, new Event());
				assertFalse(mine.isEnabled() || theirsKept.isEnabled(), "nothing is selected");
				assertEquals(Outcome.CANCEL, dialog.getOutcome(), "until a button is pressed");
				dialog.close();
			} finally {
				shell.dispose();
			}
			return Outcome.CANCEL;
		};

		drain();

		assertEquals(1, resolverAsked.size());
	}

	@Test
	void lockAndUnlockTakeAndReleaseTheUsersLocks() {
		EObject ann = shareAnn();
		List<EObject> selection = List.of(ann);
		assertTrue(shared.getLockAction().appliesTo(selection));
		assertEquals(null, shared.getLockAction().whyDisabled(selection));
		assertTrue(shared.getUnlockAction().whyDisabled(selection).endsWith("Ann is not locked by you"));
		assertFalse(shared.getLockAction().changesModel(), "no Undo entry for a lock");

		shared.getLockAction().perform(document.getEditingDomain(), selection);

		assertEquals(Set.of(Overlay.LOCKED_BY_YOU), layer().getOverlays(ann));
		assertEquals("Locked by you", layer().lockToolTip(ann));
		assertTrue(shared.getLockAction().whyDisabled(selection).endsWith("is already locked by you"));
		assertEquals(null, shared.getUnlockAction().whyDisabled(selection));
		assertFalse(document.getEditingDomain().getCommandStack().canUndo());

		shared.getUnlockAction().perform(document.getEditingDomain(), selection);

		assertEquals(Set.of(), layer().getOverlays(ann));
	}

	@Test
	void lockAndUnlockAreOfferedOnTheSharedModelsObjects() {
		EObject ann = shareAnn();

		List<String> ids = document.getInteraction().getActions(List.of(ann)).stream()
				.map(com.humanfactor.emf.vernacular.edit.action.ObjectAction::getId).toList();

		assertTrue(ids.containsAll(List.of("com.humanfactor.emf.vernacular.cdo.ui.lock", "com.humanfactor.emf.vernacular.cdo.ui.unlock")), ids.toString());
		assertFalse(shared.getLockAction().appliesTo(List.of(M.newPerson("Bo", "Ray", 40))), "not outside the model");
	}

	@Test
	void anObjectAnotherUserLockedCantBeChanged() throws Exception {
		EObject ann = shareAnn();
		other = theirs.open(uri, Map.of(), null);
		EObject theirAnn = M.members(other.getRoot()).get(0);
		other.getLocks().lock(List.of(theirAnn), null);
		awaitLock(ann);

		String refusal = VernacularCommands.refusalFor(ann);
		assertNotNull(refusal);
		assertTrue(refusal.startsWith("locked by "), refusal);
		assertFalse(SetCommand.create(document.getEditingDomain(), ann, M.personLast, "Kay").canExecute());
		assertTrue(layer().lockToolTip(ann).startsWith("Locked by "), layer().lockToolTip(ann));
		assertTrue(shared.getLockAction().whyDisabled(List.of(ann)).contains(" is locked by "));
		assertFalse(document.getEditingDomain().createCommand(org.eclipse.emf.edit.command.DeleteCommand.class,
				new org.eclipse.emf.edit.command.CommandParameter(null, null, List.of(ann))).canExecute(),
				"Delete is refused");
		EObject bo = M.newPerson("Bo", "Ray", 40);
		assertTrue(AddCommand.create(document.getEditingDomain(), document.getRoot(), M.teamMembers, bo).canExecute(),
				"the crew itself isn't locked");

		other.getLocks().unlock(List.of(theirAnn));
		long until = System.currentTimeMillis() + 10_000;
		while (VernacularCommands.refusalFor(ann) != null && System.currentTimeMillis() < until) {
			Thread.sleep(50);
		}
		assertTrue(SetCommand.create(document.getEditingDomain(), ann, M.personLast, "Kay").canExecute(),
				"editable once released");
	}

	/** Waits until the other user's lock on an object reaches this session. */
	private void awaitLock(EObject object) throws InterruptedException {
		long until = System.currentTimeMillis() + 10_000;
		while (document.getEDocument().getLocks().getLockState(object) != EDocumentLocks.LockState.OTHERS
				&& System.currentTimeMillis() < until) {
			Thread.sleep(50);
		}
		assertEquals(EDocumentLocks.LockState.OTHERS, document.getEDocument().getLocks().getLockState(object));
	}

	@Test
	void commitReleasesTheUsersLocks() {
		EObject ann = shareAnn();
		shared.getLockAction().perform(document.getEditingDomain(), List.of(ann));
		set(ann, M.personLast, "Kay");

		shared.getCommitAction().run();

		assertEquals(Set.of(), layer().getOverlays(ann));
	}

	private static Button findButton(Composite composite, String text) {
		for (Control child : composite.getChildren()) {
			Button found = child instanceof Button button && text.equals(button.getText()) ? button
					: child instanceof Composite inner ? findButton(inner, text) : null;
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private static Tree findTree(Composite composite) {
		for (Control child : composite.getChildren()) {
			if (child instanceof Tree tree) {
				return tree;
			}
			if (child instanceof Composite inner) {
				Tree found = findTree(inner);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
