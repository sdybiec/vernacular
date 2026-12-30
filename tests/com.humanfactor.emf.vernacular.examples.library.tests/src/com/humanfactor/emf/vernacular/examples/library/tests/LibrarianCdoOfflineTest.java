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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.cdo.server.CDOServerUtil;
import org.eclipse.emf.cdo.server.IRepository;
import org.eclipse.emf.cdo.server.mem.MEMStoreUtil;
import org.eclipse.emf.cdo.server.net4j.CDONet4jServerUtil;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.net4j.Net4jUtil;
import org.eclipse.net4j.jvm.JVMUtil;
import org.eclipse.net4j.util.container.ContainerUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.lifecycle.LifecycleUtil;
import org.eclipse.swt.widgets.Display;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.examples.library.Library;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/**
 * Librarian working offline against a CDO server, started in process: a
 * library is checked out into a local copy of the repository, changed and
 * saved there, then updated with another librarian's commit and synced,
 * through the same File menu actions as a library on a Vellum server.
 */
@ExtendWith(NamedControls.class)
class LibrarianCdoOfflineTest {

	private static final AtomicInteger SERVERS = new AtomicInteger();

	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	private final String name = "librarian" + SERVERS.incrementAndGet();
	private final IManagedContainer server = ContainerUtil.createContainer();
	/** The client containers prepared for in-process connections. */
	private final Set<IManagedContainer> prepared = Collections.newSetFromMap(new WeakHashMap<>());
	private DocumentDomains domains;
	private Client mine;
	private Client theirs;
	private EDocument other;

	@BeforeEach
	void setUp() {
		Net4jUtil.prepareContainer(server);
		JVMUtil.prepareContainer(server);
		CDONet4jServerUtil.prepareContainer(server);
		LifecycleUtil.activate(server);
		// Local copies need IDs made on the client, history and branches.
		IRepository repository = CDOServerUtil.createRepository("repo", MEMStoreUtil.createMEMStore(),
				Map.of(IRepository.Props.OVERRIDE_UUID, "repo", IRepository.Props.SUPPORTING_AUDITS, "true",
						IRepository.Props.SUPPORTING_BRANCHES, "true", IRepository.Props.ID_GENERATION_LOCATION,
						"CLIENT"));
		CDOServerUtil.addRepository(server, repository);
		JVMUtil.getAcceptor(server, name);
		mine = engine(folder.resolve("sam"));
		theirs = engine(folder.resolve("dana"));
		document.setEngines(mine.engines);
		domains = document.getDomains();
		document.setDomains(DocumentDomains.STANDARD);
		document.setSaveConfirmer(warnings -> true);
	}

	@AfterEach
	void tearDown() {
		document.close();
		document.setEngines(null);
		document.setDomains(domains);
		if (other != null && other.isOpen()) {
			try {
				other.close(EDocument.UnsavedChanges.DISCARD, null, null);
			} catch (Exception e) {
				// Closing on the way out
			}
		}
		mine.engine.dispose();
		theirs.engine.dispose();
		LifecycleUtil.deactivate(server);
	}

	/** A librarian's engines, with a CDO engine that keeps local copies in a folder of their own. */
	private record Client(CdoDocumentEngine engine, EDocumentEngines engines) {
	}

	private Client engine(Path offline) {
		EDocumentEngines engines = new EDocumentEngines();
		CdoDocumentEngine engine = new CdoDocumentEngine(() -> engines, (container, host) -> {
			synchronized (prepared) {
				if (prepared.add(container)) {
					JVMUtil.prepareContainer(container);
				}
			}
			return JVMUtil.getConnector(container, host);
		});
		engine.setOfflineFolder(offline.toFile());
		engines.register(engine, "cdo");
		return new Client(engine, engines);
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

	@Test
	void checksOutChangesOfflineThenUpdatesAndSyncs() throws Exception {
		URI uri = URI.createURI("cdo://" + name + "/repo/branch.library");
		// Dana starts the branch library online with two books.
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		books(library).add(book("Emma"));
		other = theirs.engines().findEngine("cdo").orElseThrow().create(uri, library, Map.of(), null);
		other.save(null, null);

		// Sam checks it out in Librarian, as Open from Server... does.
		ok(OfflineModels.checkout(document, uri));
		settle();
		assertTrue(OfflineModels.isOffline(document));
		assertEquals(List.of("Dune", "Emma"), titles(document.getRoot()));
		OfflineActions offline = OfflineActions.of(document);

		// Sam's change stays local when saved.
		document.getEditingDomain().getCommandStack().execute(SetCommand.create(document.getEditingDomain(),
				books(document.getRoot()).get(0), title(), "Dune Messiah"));
		ok(document.save());
		settle();
		assertFalse(document.isDirty());
		assertTrue(OfflineModels.isCommitNeeded(document), "saved, not yet committed");
		assertTrue(offline.getCommitAction().isEnabled());

		// Dana commits a new title online.
		EObject emma = books(other.getRoot()).get(1);
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), emma, title(), "Persuasion"));
		other.save(null, null);

		// Update brings Dana's title in; Sync then sends Sam's.
		ok(OfflineModels.update(document));
		settle();
		assertEquals(List.of("Dune Messiah", "Persuasion"), titles(document.getRoot()));
		offline.getSyncAction().run();
		settle();
		assertFalse(OfflineModels.isCommitNeeded(document), "Sync committed Sam's change");
		assertFalse(document.hasConflicts());

		// Dana's online view hears Sam's commit.
		long until = System.currentTimeMillis() + 10_000;
		while (!"Dune Messiah".equals(books(other.getRoot()).get(0).eGet(title()))
				&& System.currentTimeMillis() < until) {
			Thread.sleep(20);
		}
		assertEquals(List.of("Dune Messiah", "Persuasion"), titles(other.getRoot()), "Dana has Sam's title");

		// Once closed, the library's objects can't be read; a preference that
		// refreshes every label shown must leave them alone.
		document.close();
		Preferences preferences = Preferences.getDefault();
		try {
			preferences.set("flagUnattributed", false);
		} finally {
			preferences.reset("flagUnattributed");
		}
	}
}
