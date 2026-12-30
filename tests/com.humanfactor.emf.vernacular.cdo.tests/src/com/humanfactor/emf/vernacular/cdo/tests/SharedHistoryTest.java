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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.shared.HistoryComparison;
import com.humanfactor.emf.vernacular.app.ui.shared.HistoryComparison.Change;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.TeamModel;

import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentDiagnostic;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentWarningHandler.Decision;

/**
 * A shared model's history (ON-06) in Vernacular: commit comments, the model
 * as a past commit left it in a document of its own, and Compare with Now.
 */
@ExtendWith(NamedControls.class)
class SharedHistoryTest {

	private static final TeamModel M = TeamModel.INSTANCE;

	private CdoTestServer server;
	private URI uri;
	private EDocumentEngines mine;
	private ModelDocument document;
	private DocumentActions actions;
	private SharedModels shared;
	private final List<ModelDocument> pasts = new ArrayList<>();

	/** The comment Commit is answered with, or {@code null} to cancel; and what was asked. */
	private String comment = "";
	private final List<String> asked = new CopyOnWriteArrayList<>();

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(M.ePackage.getNsURI(), M.ePackage);
	}

	@BeforeEach
	void setUp() {
		server = new CdoTestServer("repo");
		uri = server.uri("repo/Crew.team");
		mine = CdoTestServer.client();
		document = new ModelDocument(M.team, new ReflectiveItemProviderAdapterFactory(), DeletionRules.fromAnnotations());
		document.setEngines(mine);
		actions = new DocumentActions(document, () -> null, List.of("team"), null).setInteraction(new Answers());
		shared = SharedModels.install(document, actions, Runnable::run);
	}

	@AfterEach
	void tearDown() {
		pasts.forEach(ModelDocument::close);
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
			asked.add("error " + title + ": " + diagnostic.getMessage());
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
	}

	/** Shares the crew with Ann Lee and Bob Ray in it: the first commit. */
	private void shareAnnAndBob() {
		EObject team = M.newTeam("Crew");
		M.members(team).add(M.newPerson("Ann", "Lee", 30));
		M.members(team).add(M.newPerson("Bob", "Ray", 40));
		Diagnostic created = document.createNew(uri, team);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
	}

	private EObject member(ModelDocument in, String first) {
		return M.members(in.getRoot()).stream().filter(p -> first.equals(p.eGet(M.personFirst))).findFirst()
				.orElse(null);
	}

	private void set(EObject object, EStructuralFeature feature, Object value) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), object, feature, value));
	}

	private void commit(String withComment) {
		Diagnostic saved = document.save(withComment);
		assertTrue(saved.getSeverity() < Diagnostic.ERROR, saved.getMessage());
	}

	private List<EDocumentCommit> commits() throws Exception {
		return document.getHistory().getCommits(null);
	}

	private ModelDocument past(EDocumentCommit commit) {
		ModelDocument past = document.newDocument();
		pasts.add(past);
		Diagnostic opened = past.openPast(document, commit);
		assertTrue(opened.getSeverity() < Diagnostic.ERROR, opened.getMessage());
		return past;
	}

	/** Ann becomes Anna, Bob leaves and Cy joins, committed second. */
	private void annBecomesAnnaBobLeavesCyJoins() {
		set(member(document, "Ann"), M.personFirst, "Anna");
		document.getEditingDomain().getCommandStack().execute(RemoveCommand.create(document.getEditingDomain(),
				document.getRoot(), M.teamMembers, member(document, "Bob")));
		document.getEditingDomain().getCommandStack().execute(AddCommand.create(document.getEditingDomain(),
				document.getRoot(), M.teamMembers, M.newPerson("Cy", "Kay", 25)));
		commit("Ann is Anna; Bob left; Cy joined");
	}

	@Test
	void on06_aSharedModelHasHistoryAndAFileHasNone() throws Exception {
		assertNull(document.getHistory());
		shareAnnAndBob();
		assertNotNull(document.getHistory());
		assertEquals(1, commits().size());
		assertTrue(shared.getHistoryAction().isEnabled());
	}

	@Test
	void on06_commitAsksForACommentWhenTheInteractionWantsOne() throws Exception {
		shareAnnAndBob();
		document.getInteraction().commitComment(true);
		comment = "Ann is Anna";
		set(member(document, "Ann"), M.personFirst, "Anna");

		shared.getCommitAction().run();

		assertEquals(List.of("comment for " + document.getDisplayName()), asked);
		assertFalse(document.isDirty());
		assertEquals("Ann is Anna", commits().get(0).comment());
	}

	@Test
	void on06_cancellingTheCommentLeavesTheChangesUncommitted() throws Exception {
		shareAnnAndBob();
		document.getInteraction().commitComment(true);
		comment = null;
		set(member(document, "Ann"), M.personFirst, "Anna");

		shared.getCommitAction().run();

		assertTrue(document.isDirty());
		assertEquals(1, commits().size());
	}

	@Test
	void on06_commitAsksForNoCommentByDefault() throws Exception {
		shareAnnAndBob();
		set(member(document, "Ann"), M.personFirst, "Anna");

		shared.getCommitAction().run();

		assertEquals(List.of(), asked);
		assertFalse(document.isDirty());
		assertEquals("", commits().get(0).comment());
	}

	@Test
	void on06_aPastCommitOpensReadOnlyInADocumentOfItsOwn() throws Exception {
		shareAnnAndBob();
		annBecomesAnnaBobLeavesCyJoins();
		List<EDocumentCommit> commits = commits();
		assertEquals(2, commits.size());
		assertEquals("Ann is Anna; Bob left; Cy joined", commits.get(0).comment());

		ModelDocument past = past(commits.get(1));

		assertTrue(past.isReadOnly());
		assertSame(commits.get(1), past.getCommit());
		assertSame(document, past.getPresent());
		assertNull(document.getCommit());
		assertSame(document.getInteraction(), past.getInteraction());
		assertNotNull(member(past, "Ann"));
		assertNotNull(member(past, "Bob"));
		assertNull(member(past, "Cy"));
		assertEquals(List.of("Anna", "Cy"), M.members(document.getRoot()).stream().map(p -> p.eGet(M.personFirst))
				.toList());
		assertTrue(ModelWorkbenchAdvisor.title("Crew App", past).contains(" as of "));
	}

	@Test
	void on06_objectsHaveCounterpartsInThePast() throws Exception {
		shareAnnAndBob();
		annBecomesAnnaBobLeavesCyJoins();
		ModelDocument past = past(commits().get(1));

		EObject anna = member(document, "Anna");
		EObject ann = document.getCounterpart(anna, past);
		assertNotNull(ann);
		assertNotSame(anna, ann);
		assertEquals("Ann", ann.eGet(M.personFirst));
		assertSame(anna, past.getCounterpart(ann, document));
		assertNull(document.getCounterpart(member(document, "Cy"), past));
		assertNull(past.getCounterpart(member(past, "Bob"), document));
	}

	@Test
	void on06_anObjectsHistoryListsTheCommitsThatChangedIt() throws Exception {
		shareAnnAndBob();
		set(member(document, "Bob"), M.personAge, 41);
		commit("Bob's birthday");

		assertEquals(List.of("Bob's birthday", ""), document.getHistory()
				.getCommits(member(document, "Bob"), null).stream().map(EDocumentCommit::comment).toList());
		assertEquals(1, document.getHistory().getCommits(member(document, "Ann"), null).size());
	}

	@Test
	void on06_compareListsWhatWasAddedDeletedAndChangedSince() throws Exception {
		shareAnnAndBob();
		set(member(document, "Ann"), M.personBuddy, member(document, "Bob"));
		commit("Ann's buddy is Bob");
		set(member(document, "Ann"), M.personBuddy, null);
		annBecomesAnnaBobLeavesCyJoins();

		List<Diagnostic> failures = new ArrayList<>();
		HistoryComparison comparison = HistoryComparison.compare(document, commits().get(1),
				object -> object instanceof EObject person && person.eClass() == M.person
						? (String) person.eGet(M.personFirst)
						: String.valueOf(object),
				ValueEditors.fromAnnotations(), failures::add);

		assertEquals(List.of(), failures);
		assertNotNull(comparison);
		Map<String, Change> changes = new java.util.LinkedHashMap<>();
		comparison.getRows().forEach(row -> changes.put(row.label(), row.change()));
		assertEquals(Map.of("Anna", Change.CHANGED, "Cy", Change.ADDED, "Bob", Change.DELETED), changes);
		HistoryComparison.Row anna = comparison.getRows().get(0);
		assertSame(member(document, "Anna"), anna.now());
		assertEquals(List.of("First: Ann -> Anna", "Buddy: Bob -> (none)"), anna.features().stream()
				.map(f -> f.name() + ": " + f.then() + " -> " + f.now()).toList());
		assertNull(comparison.getRows().get(2).now());
		assertNotNull(comparison.getRows().get(2).then());
	}

	@Test
	void on06_nothingChangedSinceTheNewestCommit() throws Exception {
		shareAnnAndBob();

		HistoryComparison comparison = HistoryComparison.compare(document, commits().get(0), String::valueOf,
				ValueEditors.fromAnnotations(), failed -> {
				});

		assertTrue(comparison.isEmpty());
	}

	@Test
	void on06_compareFromAPastDocumentComparesWithNow() throws Exception {
		shareAnnAndBob();
		annBecomesAnnaBobLeavesCyJoins();
		ModelDocument past = past(commits().get(0));

		HistoryComparison comparison = HistoryComparison.compare(past, commits().get(1), String::valueOf,
				ValueEditors.fromAnnotations(), failed -> {
				});

		assertEquals(3, comparison.getRows().size());
	}

	@Test
	void on06_closingThePresentModelLeavesNoPast() throws Exception {
		shareAnnAndBob();
		ModelDocument past = past(commits().get(0));
		past.close();

		assertNull(past.getCommit());
		assertNull(past.getPresent());
		assertFalse(past.isOpen());
	}
}
