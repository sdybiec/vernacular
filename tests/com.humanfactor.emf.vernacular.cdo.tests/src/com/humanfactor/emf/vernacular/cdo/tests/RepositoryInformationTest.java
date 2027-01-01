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

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ServerFeature;
import com.humanfactor.emf.vernacular.app.ui.BranchActions;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.cdo.ui.RepositoryInformationDialog;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;
import com.humanfactor.emf.bindery.engine.cdo.CdoRepository;

/** What a repository offers: the reasons of disabled commands, and File &gt; Repository Information. */
@ExtendWith(NamedControls.class)
class RepositoryInformationTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	@TempDir
	File folder;

	private CdoTestServer server;
	private EDocumentEngines mine;
	private ModelDocument document;
	private DocumentActions actions;
	private SharedModels shared;
	private final List<CdoRepository> shown = new ArrayList<>();
	private final List<String> errors = new ArrayList<>();

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	private URI start(boolean everything) {
		server = everything ? new CdoTestServer() : new CdoTestServer(false, true);
		mine = CdoTestServer.client(new File(folder, "copies"));
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setEngines(mine);
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		shared = SharedModels.install(document, actions, Runnable::run)
				.setRepositoryInformation((shell, repository) -> shown.add(repository));
		return server.uri("repo/Crew.team");
	}

	private void create(URI uri) {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		ok(document.createNew(uri, team));
	}

	private static void ok(Diagnostic result) {
		assertTrue(result.getSeverity() < Diagnostic.ERROR, result.getMessage());
	}

	@AfterEach
	void tearDown() {
		shared.dispose();
		actions.dispose();
		document.close();
		CdoTestServer.dispose(mine);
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
			errors.add(title);
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			return Decision.CONTINUE;
		}
	}

	private static void disabled(IAction action, String reason) {
		assertFalse(action.isEnabled(), action.getText());
		assertEquals(reason, action.getToolTipText());
	}

	private static void enabled(IAction action) {
		assertTrue(action.isEnabled(), action.getText());
		assertNull(action.getToolTipText());
	}

	/** The name of the test's repository with its server. */
	private String repository() {
		return "repo on " + server.uri("repo").authority();
	}

	@Test
	void withNoModelOpenTheCommandsSaySo() {
		start(true);
		BranchActions branches = BranchActions.of(document);
		disabled(shared.getHistoryAction(), "No model is open.");
		disabled(branches.getSwitchBranchAction(), "No model is open.");
		disabled(branches.getNewBranchAction(), "No model is open.");
		disabled(branches.getMergeBranchAction(), "No model is open.");
		disabled(shared.getRepositoryInformationAction(), "No model from a CDO repository is open.");
	}

	@Test
	void aFileSaysThatOnlyAServerHasThem() {
		start(true);
		// The platform's engines, which store files too.
		document.setEngines(null);
		create(URI.createFileURI(new File(folder, "Crew.team").getPath()));
		disabled(shared.getHistoryAction(), "Crew is a file. Only models on a server have a history.");
		disabled(BranchActions.of(document).getMergeBranchAction(),
				"Crew is a file. Only models on a server have branches.");
		disabled(shared.getRepositoryInformationAction(), "No model from a CDO repository is open.");
	}

	@Test
	void aRepositoryWithoutThemIsNamedWithWhereToLook() {
		create(start(false));
		String branches = "Crew has no branches, because its repository, " + repository()
				+ ", keeps none. Repository Information in the File menu says what it needs.";
		disabled(shared.getHistoryAction(), "Crew has no history, because its repository, " + repository()
				+ ", keeps none. Repository Information in the File menu says what it needs.");
		disabled(BranchActions.of(document).getSwitchBranchAction(), branches);
		disabled(BranchActions.of(document).getNewBranchAction(), branches);
		disabled(BranchActions.of(document).getMergeBranchAction(), branches);
		assertEquals(branches, document.switchBranch("MAIN/dev").getMessage());
		enabled(shared.getRepositoryInformationAction());
	}

	@Test
	void withEverythingOnlyUncommittedChangesKeepFromSwitching() {
		create(start(true));
		BranchActions branches = BranchActions.of(document);
		enabled(shared.getHistoryAction());
		enabled(branches.getSwitchBranchAction());
		enabled(branches.getMergeBranchAction());

		document.getEditingDomain().getCommandStack().execute(SetCommand.create(document.getEditingDomain(),
				M.members(document.getRoot()).get(0), M.personFirst, "Anna"));
		String commitFirst = "Commit or roll back the changes to Crew before switching branches.";
		disabled(branches.getSwitchBranchAction(), commitFirst);
		disabled(branches.getNewBranchAction(), commitFirst);
		enabled(branches.getMergeBranchAction());

		ok(document.save());
		enabled(branches.getSwitchBranchAction());
	}

	@Test
	void theMenuShowsTheReason() {
		create(start(false));
		Shell shell = new Shell(Display.getDefault());
		MenuManager file = new MenuManager();
		actions.fillFileMenu(file);
		try {
			Menu menu = file.createContextMenu(shell);
			file.updateAll(true);
			MenuItem history = Arrays.stream(menu.getItems())
					.filter(item -> item.getText().equals(shared.getHistoryAction().getText())).findFirst().orElseThrow();
			assertFalse(history.isEnabled());
			assertEquals(shared.getHistoryAction().getToolTipText(), history.getToolTipText());
		} finally {
			file.dispose();
			shell.dispose();
		}
	}

	@Test
	void repositoryInformationShowsTheOpenModelsRepository() {
		create(start(false));
		shared.getRepositoryInformationAction().run();
		assertEquals(1, shown.size());
		assertEquals(List.of("yes", "supportingAudits = true", "supportingBranches = true",
				"idGenerationLocation = CLIENT, supportingAudits = true, supportingBranches = true"),
				RepositoryInformationDialog.getRows(shown.get(0)).stream()
						.map(row -> row.offered() ? "yes" + row.needs() : row.needs()).toList());
	}

	@Test
	void aLocalCopySaysWhyAndAsksTheServerForItsRepository() {
		URI uri = start(true);
		create(uri);
		document.close();
		ok(OfflineModels.checkout(document, uri));
		assertTrue(OfflineModels.isOffline(document));
		disabled(shared.getHistoryAction(),
				"Crew is a local copy, which has no history. Open it with Open Shared... to see it.");
		assertEquals("Crew is a local copy, which has no branches. Open it with Open Shared... to use them.",
				document.whyMissing(ServerFeature.BRANCHES));
		enabled(shared.getRepositoryInformationAction());
		shared.getRepositoryInformationAction().run();
		assertEquals(List.of(), errors);
		assertEquals(1, shown.size());
		assertTrue(shown.get(0).offers(CdoRepository.Offer.OFFLINE));
	}

	@Test
	void withoutTheServerALocalCopySaysThatItFailed() {
		URI uri = start(true);
		create(uri);
		document.close();
		ok(OfflineModels.checkout(document, uri));
		server.close();
		shared.getRepositoryInformationAction().run();
		assertEquals(List.of("Repository Information Failed"), errors);
		assertEquals(List.of(), shown);
	}

	@Test
	void theDialogListsWhatIsMissingAndCopiesIt() {
		create(start(false));
		shared.getRepositoryInformationAction().run();
		Shell parent = new Shell(Display.getDefault());
		RepositoryInformationDialog dialog = new RepositoryInformationDialog(parent, shown.get(0));
		dialog.setBlockOnOpen(false);
		try {
			dialog.open();
			Table table = find(dialog.getShell(), Table.class, null);
			assertEquals(4, table.getItemCount());
			assertEquals("No", table.getItem(1).getText(1));
			assertEquals("supportingAudits = true", table.getItem(1).getText(2));
			find(dialog.getShell(), Button.class, IDialogConstants.CLIENT_ID).notifyListeners(org.eclipse.swt.SWT.Selection,
					null);
			Clipboard clipboard = new Clipboard(Display.getDefault());
			Object copied = clipboard.getContents(TextTransfer.getInstance());
			clipboard.dispose();
			assertEquals("What " + repository() + """
					 offers
					Editing together, with locks: yes
					History: past commits and comparing with them: no, needs supportingAudits = true
					Branches: Switch, New and Merge: no, needs supportingBranches = true
					Working offline: no, needs idGenerationLocation = CLIENT, supportingAudits = true, supportingBranches = true
					""", copied);
		} finally {
			dialog.close();
			parent.dispose();
		}
	}

	private static <T extends Control> T find(Composite in, Class<T> type, Integer id) {
		for (Control child : in.getChildren()) {
			if (type.isInstance(child) && (id == null || id.equals(child.getData()))) {
				return type.cast(child);
			}
			T found = child instanceof Composite composite ? find(composite, type, id) : null;
			if (found != null) {
				return found;
			}
		}
		return null;
	}
}
