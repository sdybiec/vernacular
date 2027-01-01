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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.BranchActions;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Outcome;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/** Switch Branch..., New Branch... and Merge Branch... on a shared model (ON-06). */
@ExtendWith(NamedControls.class)
class SharedBranchesTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private URI uri;
	private EDocumentEngines mine;
	private ModelDocument document;
	private DocumentActions actions;
	private SharedModels shared;

	/** How the questions are answered, and what was asked. */
	private final Deque<String> answers = new ArrayDeque<>();
	private final List<String> asked = new CopyOnWriteArrayList<>();
	private final List<String> branchesHeard = new CopyOnWriteArrayList<>();
	private final List<ConflictChoices> resolverAsked = new CopyOnWriteArrayList<>();

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	private void start(boolean branches) {
		server = branches ? new CdoTestServer() : new CdoTestServer(false, true);
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setEngines(mine);
		document.addListener(new DocumentListener() {
			@Override
			public void branchChanged(ModelDocument changed, String branch) {
				branchesHeard.add(branch);
			}
		});
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		shared = SharedModels.install(document, actions, Runnable::run).setConflictResolver((shell, choices, name) -> {
			resolverAsked.add(choices);
			return Outcome.CANCEL;
		});
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		Diagnostic created = document.createNew(uri, team);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
	}

	@AfterEach
	void tearDown() {
		if (shared != null) {
			shared.dispose();
			actions.dispose();
			document.close();
			CdoTestServer.dispose(mine);
			server.close();
		}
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
			asked.add(title + ": " + diagnostic.getMessage());
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			return Decision.CONTINUE;
		}

		@Override
		public String chooseBranch(Shell shell, String title, String message, List<String> branches) {
			asked.add(message + " " + branches);
			return answers.poll();
		}

		@Override
		public String askBranchName(Shell shell, String message) {
			asked.add(message);
			return answers.poll();
		}
	}

	private EObject ann() {
		return M.members(document.getRoot()).get(0);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	private void commit() {
		Diagnostic saved = document.save();
		assertTrue(saved.getSeverity() < Diagnostic.ERROR, saved.getMessage());
	}

	/** Creates MAIN/dev with New Branch..., which moves the model to it. */
	private void newDev() {
		answers.add("dev");
		BranchActions.of(document).getNewBranchAction().run();
		assertEquals("MAIN/dev", document.getBranch());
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
	void on06_withoutBranchesTheActionsAreOffAndNoBranchIsShown() {
		start(false);
		assertNull(document.getBranches());
		assertNull(document.getBranch());
		assertFalse(BranchActions.of(document).getSwitchBranchAction().isEnabled());
		assertFalse(BranchActions.of(document).getNewBranchAction().isEnabled());
		assertFalse(BranchActions.of(document).getMergeBranchAction().isEnabled());
		assertFalse(ModelWorkbenchAdvisor.title("Crew App", document).contains("["));
	}

	@Test
	void on06_theBranchIsShownAndTheActionsFollowSaveInTheFileMenu() {
		start(true);
		assertEquals("MAIN", document.getBranch());
		assertEquals("Crew.team [MAIN] - Crew App", ModelWorkbenchAdvisor.title("Crew App", document));
		assertTrue(BranchActions.of(document).getSwitchBranchAction().isEnabled());
		assertTrue(BranchActions.of(document).getMergeBranchAction().isEnabled());

		MenuManager menu = new MenuManager();
		actions.fillFileMenu(menu);
		List<String> ids = ids(menu);
		int history = ids.indexOf("com.humanfactor.emf.vernacular.app.ui.showHistory");
		assertEquals(List.of("com.humanfactor.emf.vernacular.app.ui.switchBranch", "com.humanfactor.emf.vernacular.app.ui.newBranch",
				"com.humanfactor.emf.vernacular.app.ui.mergeBranch"), ids.subList(history + 1, history + 4));
	}

	@Test
	void on06_newBranchCreatesItUnderTheModelsBranchAndMovesThere() {
		start(true);
		newDev();

		assertEquals(List.of("Name of the new branch from MAIN:"), asked);
		assertEquals(List.of("MAIN/dev"), branchesHeard);
		assertEquals("Ann", ann().eGet(M.personFirst));
		assertTrue(ModelWorkbenchAdvisor.title("Crew App", document).contains("[MAIN/dev]"));
	}

	@Test
	void on06_switchingShowsTheOtherBranchsModel() {
		start(true);
		newDev();
		set(ann(), M.personFirst, "Anna");
		commit();
		answers.add("MAIN");

		BranchActions.of(document).getSwitchBranchAction().run();

		assertEquals("MAIN", document.getBranch());
		assertEquals("Ann", ann().eGet(M.personFirst));
		assertEquals("Switch " + document.getDisplayName() + " from MAIN/dev to: [MAIN]", asked.get(1));
		assertEquals(List.of("MAIN/dev", "MAIN"), branchesHeard);
	}

	@Test
	void on06_uncommittedChangesKeepTheModelOnItsBranch() {
		start(true);
		set(ann(), M.personFirst, "Anna");

		assertFalse(BranchActions.of(document).getSwitchBranchAction().isEnabled());
		assertFalse(BranchActions.of(document).getNewBranchAction().isEnabled());
		Diagnostic refused = document.switchBranch("MAIN/other");
		assertEquals(Diagnostic.ERROR, refused.getSeverity());
		assertEquals("MAIN", document.getBranch());
		assertEquals("Anna", ann().eGet(M.personFirst));
	}

	@Test
	void on06_mergingTakesTheOtherBranchsChangesUncommitted() {
		start(true);
		newDev();
		set(ann(), M.personFirst, "Anna");
		commit();
		assertTrue(document.switchBranch("MAIN").getSeverity() < Diagnostic.ERROR);
		answers.add("MAIN/dev");

		BranchActions.of(document).getMergeBranchAction().run();

		assertEquals("Anna", ann().eGet(M.personFirst));
		assertTrue(document.isDirty(), "the merge waits to be committed or rolled back");
		assertFalse(document.hasConflicts());
		commit();
		assertFalse(document.isDirty());
	}

	@Test
	void on06_aMergesConflictsGoToTheConflictDialog() {
		start(true);
		newDev();
		set(ann(), M.personAge, 32);
		commit();
		assertTrue(document.switchBranch("MAIN").getSeverity() < Diagnostic.ERROR);
		set(ann(), M.personAge, 31);
		commit();
		answers.add("MAIN/dev");

		BranchActions.of(document).getMergeBranchAction().run();

		assertTrue(document.hasConflicts());
		assertEquals(1, resolverAsked.size());
		ConflictChoices.Row row = resolverAsked.get(0).getRows().get(0);
		assertEquals(ann(), row.element());
		assertEquals(31, ann().eGet(M.personAge), "this branch's value is kept until resolved");
	}

	@Test
	void on06_aBranchCanStartFromAPastCommit() throws Exception {
		start(true);
		set(ann(), M.personFirst, "Anna");
		commit();
		var first = document.getHistory().getCommits(null).get(1);

		Diagnostic created = document.createBranch("then", first);

		assertEquals(Diagnostic.OK, created.getSeverity());
		assertEquals("MAIN/then", created.getData().get(0));
		assertEquals("MAIN", document.getBranch(), "creating doesn't move the model");
		assertTrue(document.switchBranch("MAIN/then").getSeverity() < Diagnostic.ERROR);
		assertEquals("Ann", ann().eGet(M.personFirst));
	}

	@Test
	void on06_aNameAlreadyTakenIsRefused() {
		start(true);
		newDev();
		assertTrue(document.switchBranch("MAIN").getSeverity() < Diagnostic.ERROR);
		answers.add("dev");

		BranchActions.of(document).getNewBranchAction().run();

		assertEquals("MAIN", document.getBranch());
		assertEquals(EDocumentError.BRANCH_EXISTS.getNumber(),
				document.createBranch("dev", null).getCode());
		assertTrue(asked.get(asked.size() - 1).startsWith("New Branch Failed: "), asked.toString());
	}

	@Test
	void on06_withNoOtherBranchThereIsNothingToChoose() {
		start(true);
		BranchActions.of(document).getSwitchBranchAction().run();

		assertEquals("MAIN", document.getBranch());
		assertTrue(asked.get(0).startsWith("Switch Branch: "), asked.toString());
	}
}
