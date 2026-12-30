/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library.tests;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.HistoryView;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.IWorkbenchPage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.emfstore.client.ESLocalProject;
import org.eclipse.emf.emfstore.client.ESRemoteProject;
import org.eclipse.emf.emfstore.client.ESWorkspaceProvider;
import org.eclipse.emf.emfstore.client.callbacks.ESCommitCallback;
import org.eclipse.emf.emfstore.client.callbacks.ESUpdateCallback;
import org.eclipse.emf.emfstore.client.util.RunESCommand;
import org.eclipse.emf.emfstore.server.model.versionspec.ESVersionSpec;
import org.eclipse.swt.widgets.Display;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;
import com.humanfactor.emf.vernacular.examples.library.Library;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentCredentialProvider;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.engine.emfstore.EmfStoreDocumentEngine;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/**
 * Librarian working offline on a library from an EMFStore server started in
 * process: Sam checks it out as File &gt; Open from Server... does, saves a
 * change locally, updates to bring in Dana's, and syncs to send his. Dana
 * works through EMFStore's own client on a second local copy, since EMFStore
 * has one client workspace per runtime.
 */
@ExtendWith(NamedControls.class)
class LibrarianEmfStoreOfflineTest {

	private static final NullProgressMonitor MONITOR = new NullProgressMonitor();

	private static EmfStoreTestServer server;

	private final ModelDocument document = Library.getDocument();

	private DocumentDomains domains;
	private EmfStoreDocumentEngine engine;
	private final List<ESLocalProject> copies = new ArrayList<>();

	@BeforeAll
	static void startServer() throws Exception {
		server = EmfStoreTestServer.start();
	}

	@BeforeEach
	void setUp() {
		EDocumentEngines engines = new EDocumentEngines();
		engine = new EmfStoreDocumentEngine(() -> engines);
		engine.setPollInterval(Duration.ZERO);
		engines.register(engine, "emfstore");
		document.setEngines(engines);
		document.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER,
				(EDocumentCredentialProvider) request -> new EDocumentCredentialProvider.Credentials(
						EmfStoreTestServer.SUPER_USER, EmfStoreTestServer.SUPER_PASSWORD.toCharArray()));
		domains = document.getDomains();
		document.setDomains(DocumentDomains.STANDARD);
		document.setSaveConfirmer(warnings -> true);
	}

	@AfterEach
	void tearDown() throws Exception {
		document.close();
		document.getOptions().remove(EDocument.OPTION_CREDENTIAL_PROVIDER);
		document.setEngines(null);
		document.setDomains(domains);
		engine.dispose();
		for (ESLocalProject copy : copies) {
			copy.delete(MONITOR);
		}
	}

	private static void ok(Diagnostic result) {
		assertTrue(result.getSeverity() < Diagnostic.ERROR, result::getMessage);
	}

	private static void settle() {
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// Keep going.
		}
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> books(EObject library) {
		return (List<EObject>) library.eGet(Library.LIBRARY_BOOKS);
	}

	private static EStructuralFeature title() {
		return Library.BOOK.getEStructuralFeature("title");
	}

	private static List<Object> titles(EObject library) {
		return books(library).stream().map(b -> b.eGet(title())).toList();
	}

	private static EObject book(String title) {
		EObject book = EcoreUtil.create(Library.BOOK);
		book.eSet(title(), title);
		return book;
	}

	/** Dana's local copy of the project, made through EMFStore's own client. */
	private ESLocalProject danasCopy(String projectId) throws Exception {
		for (ESRemoteProject remote : server.server().getRemoteProjects(server.superUser())) {
			if (projectId.equals(remote.getGlobalProjectId().getId())) {
				ESLocalProject copy = remote.checkout("Dana's copy", server.superUser(), MONITOR);
				copies.add(copy);
				return copy;
			}
		}
		throw new AssertionError("No project " + projectId);
	}

	@Test
	void checksOutChangesOfflineThenUpdatesAndSyncs() throws Exception {
		// Dana shares the branch library with two books and keeps no local copy.
		ESLocalProject shared = ESWorkspaceProvider.INSTANCE.getWorkspace().createLocalProject("Branch library");
		RunESCommand.run(() -> {
			EObject library = EcoreUtil.create(Library.LIBRARY);
			books(library).add(book("Dune"));
			books(library).add(book("Emma"));
			shared.getModelElements().add(library);
			return null;
		});
		shared.shareProject(server.superUser(), MONITOR);
		String projectId = shared.getGlobalProjectId().getId();
		URI uri = server.uri().appendSegment(projectId);
		shared.delete(MONITOR);

		// Sam checks it out in Librarian, as Open from Server... does.
		ok(OfflineModels.checkout(document, uri));
		settle();
		assertTrue(OfflineModels.isOffline(document));
		assertEquals(List.of("Dune", "Emma"), titles(document.getRoot()));
		OfflineActions offline = OfflineActions.of(document);
		ESLocalProject dana = danasCopy(projectId);

		// Sam's change stays local when saved.
		document.getEditingDomain().getCommandStack().execute(SetCommand.create(document.getEditingDomain(),
				books(document.getRoot()).get(0), title(), "Dune Messiah"));
		ok(document.save());
		settle();
		assertFalse(document.isDirty());
		assertTrue(OfflineModels.isCommitNeeded(document), "saved, not yet committed");
		assertTrue(offline.getCommitAction().isEnabled());

		// Dana commits a new title.
		RunESCommand.run(() -> {
			books(dana.getModelElements().get(0)).get(1).eSet(title(), "Persuasion");
			return null;
		});
		dana.commit("Renamed by Dana", ESCommitCallback.NOCALLBACK, MONITOR);

		// Update brings Dana's title in; Sync then sends Sam's.
		ok(OfflineModels.update(document));
		settle();
		assertEquals(List.of("Dune Messiah", "Persuasion"), titles(document.getRoot()));
		offline.getSyncAction().run();
		settle();
		assertFalse(OfflineModels.isCommitNeeded(document), "Sync committed Sam's change");
		assertFalse(document.hasConflicts());

		dana.update(ESVersionSpec.FACTORY.createHEAD(), ESUpdateCallback.NOCALLBACK, MONITOR);
		assertEquals(List.of("Dune Messiah", "Persuasion"), titles(dana.getModelElements().get(0)),
				"Dana has Sam's title");
	}

	private static IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	/** Runs Compare with Now, reads each row of its dialog, and closes it. */
	private static List<String> compare(HistoryView view) {
		List<String> rows = new ArrayList<>();
		Display display = Display.getCurrent();
		display.timerExec(100, new Runnable() {
			@Override
			public void run() {
				for (Shell shell : display.getShells()) {
					if (shell.getText().equals("Compare with Now")) {
						collect(first(shell).getItems(), rows);
						shell.close();
						return;
					}
				}
				display.timerExec(100, this);
			}
		});
		view.getCompareAction().run();
		return rows;
	}

	private static Tree first(Composite parent) {
		for (Control child : parent.getChildren()) {
			Tree found = child instanceof Tree tree ? tree : child instanceof Composite composite ? first(composite) : null;
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private static void collect(TreeItem[] items, List<String> rows) {
		for (TreeItem item : items) {
			rows.add((item.getText(0) + "|" + item.getText(1) + "|" + item.getText(2)));
			collect(item.getItems(), rows);
		}
	}

	@Test
	void listsOpensAndComparesTheLibrarysVersions() throws Exception {
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		books(library).add(book("Emma"));
		ok(document.createNew(server.uri().appendSegment("new").appendSegment("Past"), library));
		settle();
		OfflineActions.of(document).getHistoryAction().run();
		HistoryView view = (HistoryView) page().findView(HistoryView.ID);
		try {
			int shared = view.getCommits().size();
			document.getEditingDomain().getCommandStack().execute(SetCommand.create(document.getEditingDomain(),
					books(document.getRoot()).get(0), title(), "Dune Messiah"));
			ok(OfflineModels.sync(document, "The sequel", null));
			settle();
			assertEquals(shared + 1, view.getCommits().size(), "listed again after Sync");
			assertEquals("The sequel", view.getCommits().get(0).comment());

			// Open shows the first version in a window of its own, read-only.
			view.select(view.getCommits().get(1));
			view.getOpenAction().run();
			settle();
			IWorkbenchWindow opened = null;
			for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
				if (ModelWorkbenchAdvisor.getWindowDocument(window) != null) {
					opened = window;
				}
			}
			assertNotNull(opened);
			ModelDocument past = ModelWorkbenchAdvisor.getWindowDocument(opened);
			assertEquals(List.of("Dune", "Emma"), titles(past.getRoot()));
			assertTrue(past.isReadOnly());
			opened.close();
			settle();
			assertFalse(past.isOpen(), "closed with its window");

			List<String> rows = compare(view);
			assertTrue(rows.contains("Title|Dune|Dune Messiah"), rows::toString);
			assertEquals(2, rows.size(), "one book, and its title: " + rows);
		} finally {
			page().hideView(view);
		}
	}
}
