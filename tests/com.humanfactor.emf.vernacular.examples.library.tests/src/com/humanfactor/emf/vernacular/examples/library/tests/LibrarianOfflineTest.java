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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PlatformUI;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.OfflineActions;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictResolver;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentCredentialProvider;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict.Resolution;
import com.humanfactor.emf.bindery.engine.vellum.VellumDocument;
import com.humanfactor.emf.bindery.engine.vellum.VellumDocumentEngine;
import com.humanfactor.emf.bindery.engine.xmi.XmiDocumentEngine;
import com.humanfactor.emf.repository.launch.ServerLauncher;

/**
 * Librarian working offline, inside its own window: a library on a Vellum
 * server, started in process, is checked out, changed and saved while the
 * server is down, then updated with another librarian's commit and synced
 * once it is back. That server keeps its versions in an in-memory database
 * that outlives it, so the second server has the first one's versions.
 * Offline libraries need the standard domains; transactional ones refuse
 * them, as they refuse any shared model.
 */
class LibrarianOfflineTest {

	private static final AtomicInteger DATABASES = new AtomicInteger();

	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	/** The domains the document had, which the transactional run makes transactional. */
	private DocumentDomains domains;
	private JdbcDataSource database;
	private ServerLauncher.Node server;
	private int port;
	private EDocumentEngines engines;
	/** Sam's engine, through Librarian's document. */
	private VellumDocumentEngine mine;
	/** Dana's engine, through Bindery directly. */
	private VellumDocumentEngine theirs;
	private EDocument other;
	private final CountDownLatch outOfDate = new CountDownLatch(1);
	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void serverChanged(ModelDocument changed) {
			outOfDate.countDown();
		}
	};

	@BeforeEach
	void setUp() {
		database = new JdbcDataSource();
		database.setURL("jdbc:h2:mem:librarian-" + DATABASES.incrementAndGet() + ";DB_CLOSE_DELAY=-1");
		engines = new EDocumentEngines();
		mine = new VellumDocumentEngine(() -> engines, VellumDocumentEngine.HTTP, () -> folder.resolve("sam"));
		theirs = new VellumDocumentEngine(() -> engines, VellumDocumentEngine.HTTP, () -> folder.resolve("dana"));
		engines.register(mine, "vellum");
		engines.register(new XmiDocumentEngine(() -> engines), "file");
		document.setEngines(engines);
		// Offline libraries need domains that follow other users' changes: the standard ones.
		domains = document.getDomains();
		document.setDomains(DocumentDomains.STANDARD);
		document.getOptions().put(EDocument.OPTION_CREDENTIAL_PROVIDER, admin());
		document.addListener(listener);
		// Saving books without an author would ask the user first.
		document.setSaveConfirmer(warnings -> true);
	}

	@AfterEach
	void tearDown() {
		OfflineActions.of(document).setConflictResolver(ConflictResolver.dialog());
		document.removeListener(listener);
		document.close();
		document.getOptions().remove(EDocument.OPTION_CREDENTIAL_PROVIDER);
		document.setEngines(null);
		document.setDomains(domains);
		if (other != null && other.isOpen()) {
			try {
				other.close(EDocument.UnsavedChanges.DISCARD, null, null);
			} catch (Exception e) {
				// Closing on the way out
			}
		}
		mine.dispose();
		theirs.dispose();
		if (server != null) {
			server.close();
		}
	}

	/**
	 * Starts EMFStore-NG's server, with version events, so an open library
	 * knows it is out of date, keeping its versions in {@link #database}: it
	 * can be stopped and started again, on the same port, with them.
	 */
	private void start() {
		ServerLauncher.Config.Tuning none = ServerLauncher.Config.Tuning.none();
		// On the JDK's HTTP server: left to itself the launcher takes Jetty when it sees it, and EMFStore's server brings
		// Jetty here, without the servlet bundles Vellum's Jetty host needs.
		ServerLauncher.Config.Tuning withEvents = new ServerLauncher.Config.Tuning(none.rateLimitMax(),
				none.rateLimitWindowMillis(), none.admissionMaxConcurrent(), none.logLevel(), none.tracingSampleRate(),
				"jdk", none.requestTimeoutMillis(), true, none.presenceEnabled(), none.presenceRelay(),
				none.speculationEnabled(), none.allowedOrigins(), none.uiDir(), none.blobDir(), none.region(),
				none.tenantRegions(), none.projectTenants(), none.operations());
		server = ServerLauncher.launch(new ServerLauncher.Config(port, 0, -1, null, null, null,
				Map.of("admin", "admin"), Set.of("admin"), ServerLauncher.Config.Auth.memory(), null, null, 5, 4, null,
				null, null, null, null, null, 10, withEvents), database);
		port = server.repositoryPort();
	}

	private static EDocumentCredentialProvider admin() {
		return request -> new EDocumentCredentialProvider.Credentials("admin", "admin".toCharArray());
	}

	private static Map<String, Object> signedIn() {
		return Map.of(EDocument.OPTION_CREDENTIAL_PROVIDER, admin());
	}

	private static void ok(Diagnostic result) {
		assertTrue(result.getSeverity() < Diagnostic.ERROR, result::getMessage);
	}

	/** Runs pending UI work, such as the menus' enablement. */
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

	private static EObject book(String title) {
		EObject book = EcoreUtil.create(Library.BOOK);
		book.eSet(title(), title);
		return book;
	}

	private void retitle(EObject book, String title) {
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), book, title(), title));
	}

	private List<String> fileMenu() {
		List<String> items = new ArrayList<>();
		for (MenuItem menu : PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().getMenuBar().getItems()) {
			if (menu.getText().equals("&File")) {
				// Fill the menu as opening it would.
				menu.getMenu().notifyListeners(org.eclipse.swt.SWT.Show, new org.eclipse.swt.widgets.Event());
				for (MenuItem item : menu.getMenu().getItems()) {
					items.add(item.getText().replace("&", "").split("\t")[0]);
				}
				menu.getMenu().notifyListeners(org.eclipse.swt.SWT.Hide, new org.eclipse.swt.widgets.Event());
			}
		}
		return items;
	}

	@Test
	void offersOpenFromServerCommitUpdateAndSyncInTheFileMenu() {
		OfflineActions offline = OfflineActions.of(document);
		assertNotNull(offline, "installed by Librarian's application");
		List<String> file = fileMenu();
		for (String item : List.of("Open from Server...", "Commit", "Update", "Sync", "Resolve Conflicts...")) {
			assertTrue(file.contains(item), () -> item + " in " + file);
		}
	}

	@Test
	void checksOutChangesOfflineThenUpdatesAndSyncs() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/branch/branch");
		// Dana starts the branch library with two books and shares it.
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		books(library).add(book("Emma"));
		other = theirs.create(uri, library, signedIn(), null);

		// Sam checks it out in Librarian.
		ok(OfflineModels.checkout(document, uri));
		settle();
		assertTrue(OfflineModels.isOffline(document));
		assertEquals(List.of("Dune", "Emma"), books(document.getRoot()).stream().map(b -> b.eGet(title())).toList());
		OfflineActions offline = OfflineActions.of(document);
		IAction commit = offline.getCommitAction();
		IAction sync = offline.getSyncAction();

		// The server goes down; Sam keeps working and saves the local copy.
		server.close();
		server = null;
		retitle(books(document.getRoot()).get(0), "Dune Messiah");
		ok(document.save());
		settle();
		assertFalse(document.isDirty());
		assertTrue(OfflineModels.isCommitNeeded(document), "saved, not yet committed");
		assertTrue(commit.isEnabled());

		// It comes back on the same port with the same versions, and Dana commits a new title.
		start();
		((VellumDocument) other).update(signedIn(), null);
		EObject emma = books(other.getRoot()).get(1);
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), emma, title(), "Persuasion"));
		((VellumDocument) other).commit(signedIn(), null);

		// Update brings Dana's title in; Sync then sends Sam's.
		ok(OfflineModels.update(document));
		settle();
		assertEquals(List.of("Dune Messiah", "Persuasion"),
				books(document.getRoot()).stream().map(b -> b.eGet(title())).toList());
		assertTrue(sync.isEnabled());
		sync.run();
		settle();
		assertFalse(OfflineModels.isCommitNeeded(document), "Sync committed Sam's change");
		assertFalse(document.hasConflicts());

		((VellumDocument) other).update(signedIn(), null);
		assertEquals(List.of("Dune Messiah", "Persuasion"),
				books(other.getRoot()).stream().map(b -> b.eGet(title())).toList(), "Dana has Sam's title");
	}

	/** Neither sees the other's until Sync, which asks which to keep. */
	@Test
	void asksWhichToKeepWhenTwoLibrariansAddTheSameBook() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/twice/twice");
		other = theirs.create(uri, EcoreUtil.create(Library.LIBRARY), signedIn(), null);
		ok(OfflineModels.checkout(document, uri));
		settle();
		add(other.getEditingDomain(), other.getRoot(), "Dune (Dana's)", "978 0441013593");
		((VellumDocument) other).commit(signedIn(), null);
		add(document.getEditingDomain(), document.getRoot(), "Dune", "978  0441013593");
		ok(document.save());

		OfflineActions offline = OfflineActions.of(document);
		List<String> asked = new ArrayList<>();
		offline.setConflictResolver(new ConflictResolver() {
			@Override
			public ConflictChoices.Outcome resolve(Shell shell, ConflictChoices choices, String documentName) {
				throw new AssertionError("no object was changed twice");
			}

			@Override
			public boolean resolveKeys(Shell shell, KeyConflictChoices choices, String documentName) {
				for (KeyConflictChoices.Row row : choices.getRows()) {
					asked.add(row.key() + " in " + row.in() + ": " + row.mine() + " or " + row.theirs());
					choices.choose(row, Resolution.KEEP_MINE);
				}
				return true;
			}
		});
		offline.getSyncAction().run();
		settle();

		assertEquals(1, asked.size(), asked::toString);
		assertTrue(asked.get(0).contains("Dune or Dune (Dana's)"), asked.get(0));
		assertEquals(List.of("Dune"), books(document.getRoot()).stream().map(b -> b.eGet(title())).toList());
		offline.getCommitAction().run();
		settle();
		assertEquals(1, asked.size(), "decided");
		assertFalse(OfflineModels.isCommitNeeded(document));
		((VellumDocument) other).update(signedIn(), null);
		assertEquals(List.of("Dune"), books(other.getRoot()).stream().map(b -> b.eGet(title())).toList(), "Dana has Sam's");
	}

	private static void add(EditingDomain domain, EObject library, String title, String isbn) {
		EObject book = book(title);
		book.eSet(Library.BOOK.getEStructuralFeature("isbn"), isbn);
		domain.getCommandStack().execute(AddCommand.create(domain, library, Library.LIBRARY_BOOKS, book));
	}

	@Test
	void saysOutOfDateInTheWindowTitleUntilUpdated() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/annex/annex");
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		ok(document.createNew(uri, library));
		other = theirs.open(uri, signedIn(), null);
		EObject dune = books(other.getRoot()).get(0);
		other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), dune, title(), "Children of Dune"));
		((VellumDocument) other).commit(signedIn(), null);

		// The report comes on the display thread, which this test runs on: keep it turning.
		long until = System.currentTimeMillis() + 30_000;
		while (outOfDate.getCount() > 0 && System.currentTimeMillis() < until) {
			if (!Display.getCurrent().readAndDispatch()) {
				Thread.sleep(20);
			}
		}
		assertEquals(0, outOfDate.getCount(), "the server's new version was reported");
		settle();
		String windowTitle = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().getText();
		assertTrue(windowTitle.contains("(" + OfflineActions.OUT_OF_DATE + ")"), windowTitle);
		assertEquals("Dune", books(document.getRoot()).get(0).eGet(title()), "nothing changes until Update");

		OfflineActions.of(document).getUpdateAction().run();
		settle();
		assertEquals("Children of Dune", books(document.getRoot()).get(0).eGet(title()));
		windowTitle = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().getText();
		assertFalse(windowTitle.contains(OfflineActions.OUT_OF_DATE), windowTitle);
	}

	@Test
	void refusesAnOfflineLibraryWithTransactionalDomains() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/closed/closed");
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		theirs.create(uri, library, signedIn(), null).close(EDocument.UnsavedChanges.DISCARD, null, null);
		document.setDomains(new TransactionalDomains());

		Diagnostic opened = OfflineModels.checkout(document, uri);

		assertEquals(Diagnostic.ERROR, opened.getSeverity());
		assertTrue(opened.getMessage().contains("shared through a server"), opened.getMessage());
		assertFalse(document.isOpen());
	}
}
