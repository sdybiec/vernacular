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
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.cdo.ui.HistoryView;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentEngines;

/** The History view (ON-06): a shared model's commits, or an object's, and its actions. */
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
		assertEquals("History of " + document.getDisplayName(), view.getContentDescription());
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
}
