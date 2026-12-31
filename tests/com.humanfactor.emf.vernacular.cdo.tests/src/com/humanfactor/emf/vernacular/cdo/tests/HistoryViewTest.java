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

import java.util.ArrayList;
import java.util.Arrays;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.SWT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.HistoryView;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/** The History view (ON-06): a shared model's commits, or an object's, and its actions. */
@ExtendWith(NamedControls.class)
class HistoryViewTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private URI uri;
	private EDocumentEngines mine;
	private ModelDocument document;
	private IWorkbenchPage page;
	private HistoryView view;

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() throws Exception {
		server = new CdoTestServer("repo");
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setEngines(mine);
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		view = (HistoryView) page.showView(HistoryView.ID);
	}

	@AfterEach
	void tearDown() {
		page.hideView(view);
		document.close();
		CdoTestServer.dispose(mine);
		server.close();
	}

	private EObject shareAnnThenRenameBob() {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		M.members(team).add(M.newPerson("Bob", "Ray", 40));
		Diagnostic created = document.createNew(uri, team);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
		EObject bob = M.members(document.getRoot()).get(1);
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), bob, M.personFirst, "Rob"));
		assertTrue(document.save("Bob is Rob").getSeverity() < Diagnostic.ERROR);
		return M.members(document.getRoot()).get(0);
	}

	@Test
	void on06_withoutASharedModelItListsNothing() {
		view.show(null, null);
		assertEquals(List.of(), view.getCommits());
		assertEquals(HistoryView.NO_MODEL, view.getContentDescription());
		assertFalse(view.getOpenAction().isEnabled());
	}

	@Test
	void on06_itListsTheModelsCommitsNewestFirst() {
		shareAnnThenRenameBob();
		view.show(document, null);

		assertEquals(List.of("Bob is Rob", ""), view.getCommits().stream().map(EDocumentCommit::comment).toList());
		assertEquals("History of " + document.getDisplayName() + " on branch MAIN", view.getContentDescription());
		assertNull(view.getElement());
	}

	@Test
	void on06_itListsAnObjectsCommitsWhenOneIsSelected() {
		EObject ann = shareAnnThenRenameBob();
		view.show(document, ann);

		assertSame(ann, view.getElement());
		assertEquals(1, view.getCommits().size());
		view.show(document, document.getRoot());
		assertNull(view.getElement(), "the root shows the whole model's history");
	}

	@Test
	void on06_aCommitListsAgainAfterSaving() {
		EObject ann = shareAnnThenRenameBob();
		view.show(document, null);
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), ann, M.personAge, 31));
		document.save("Ann's birthday");

		assertEquals("Ann's birthday", view.getCommits().get(0).comment());
		assertEquals(3, view.getCommits().size());
	}

	@Test
	void on06_openAndCompareNeedASelectedCommit() {
		shareAnnThenRenameBob();
		view.show(document, null);
		assertFalse(view.getOpenAction().isEnabled());
		assertFalse(view.getCompareAction().isEnabled());

		view.select(view.getCommits().get(1));

		assertTrue(view.getOpenAction().isEnabled());
		assertTrue(view.getCompareAction().isEnabled());
		assertSame(view.getCommits().get(1), view.getSelectedCommit());
	}

	@Test
	void on06_closingTheModelEmptiesTheList() {
		shareAnnThenRenameBob();
		view.show(document, null);
		document.close();

		assertEquals(List.of(), view.getCommits());
		assertEquals(HistoryView.NO_MODEL, view.getContentDescription());
	}

	/** The context menu as it opens. */
	private List<String> menu() {
		Menu menu = table().getMenu();
		menu.notifyListeners(SWT.Show, new Event());
		List<String> items = Arrays.stream(menu.getItems()).map(item -> item.getText().replace("&", "")).toList();
		menu.notifyListeners(SWT.Hide, new Event());
		return items;
	}

	private Control table() {
		return ((TableViewer) view.getSite().getSelectionProvider()).getControl();
	}

	@Test
	void on06_newBranchIsInTheMenuOnlyForAModelWithBranches() {
		List<String> asked = new ArrayList<>();
		shareAnnThenRenameBob();
		view.show(document, null);
		assertEquals(List.of("Open", "Compare with Now"), menu(), "the application doesn't offer branches");
		DocumentActions actions = new DocumentActions(document, () -> null, List.of("team"), null)
				.setInteraction(new BranchNamed("then", asked));
		actions.addBranchActions();
		assertEquals(List.of("Open", "Compare with Now", "New Branch from This Commit..."), menu());
		assertFalse(view.getNewBranchAction().isEnabled(), "no commit is selected");
		EDocumentCommit first = view.getCommits().get(1);
		view.select(first);
		assertTrue(view.getNewBranchAction().isEnabled());

		view.getNewBranchAction().run();

		assertEquals(List.of("Name of the new branch from MAIN as of " + ModelWorkbenchAdvisor.commitTime(first) + ":"), asked);
		assertEquals("MAIN/then", document.getBranch());
		assertEquals("Bob", M.members(document.getRoot()).get(1).eGet(M.personFirst), "as the commit left it");
		assertEquals("History of " + document.getDisplayName() + " on branch MAIN/then", view.getContentDescription());

		actions.dispose();
		assertEquals(List.of("Open", "Compare with Now"), menu(), "not offered any more");
		actions = new DocumentActions(document, () -> null, List.of("team"), null);
		actions.addBranchActions();
		document.close();
		assertEquals(List.of("Open", "Compare with Now"), menu(), "no model, so no branches");
		actions.dispose();
	}

	/** Names every new branch the same, and notes the question. */
	private record BranchNamed(String name, List<String> asked) implements Interaction {
		@Override
		public String askBranchName(Shell shell, String message) {
			asked.add(message);
			return name;
		}

		@Override
		public URI chooseToOpen(Shell shell, List<String> extensions) {
			return null;
		}

		@Override
		public URI chooseToSave(Shell shell, List<String> extensions, URI current) {
			return null;
		}

		@Override
		public Answer askToSave(Shell shell, String model) {
			return Answer.CANCEL;
		}

		@Override
		public void showError(Shell shell, String title, Diagnostic diagnostic) {
			asked.add(title + ": " + diagnostic.getMessage());
		}

		@Override
		public Decision answerWarning(Shell shell, EDocumentDiagnostic warning) {
			return Decision.CONTINUE;
		}
	}

	@Test
	void on06_aCommitKeepsTheSelectedOneSelected() {
		EObject ann = shareAnnThenRenameBob();
		view.show(document, null);
		EDocumentCommit renamed = view.getCommits().get(0);
		view.select(renamed);
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), ann, M.personAge, 31));
		document.save("Ann's birthday");

		assertEquals(renamed.id(), view.getSelectedCommit().id());
	}

	@Test
	void on06_aModelWorkedOnOnlineFollowsTheSelection() {
		EObject ann = shareAnnThenRenameBob();
		view.show(document, ann);
		assertTrue(view.isFollowingSelection());

		view.setFollowingSelection(false);

		assertNull(view.getElement(), "the whole model");
		assertEquals(2, view.getCommits().size());
	}

	@Test
	void on06_whenTheServerIsGoneTheCommitsStayListed() {
		EObject ann = shareAnnThenRenameBob();
		view.show(document, null);
		List<EDocumentCommit> listed = view.getCommits();
		server.close();

		view.reload();

		assertEquals(listed, view.getCommits());
		String description = view.getContentDescription();
		assertTrue(description.startsWith("History of " + document.getDisplayName() + " on branch MAIN, as last listed. "), description);

		view.show(document, ann);
		assertEquals(List.of(), view.getCommits(), "never those of something else");
	}
}
