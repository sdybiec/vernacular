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

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.IViewPart;
import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.app.ui.HistoryView;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.IWorkbenchPage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Table;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EEnum;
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
import org.eclipse.ui.part.ISetSelectionTarget;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

/**
 * Librarian working offline, inside its own window: a library on a Vellum
 * server, started in process, is checked out, changed and saved while the
 * server is down, then updated with another librarian's commit and synced
 * once it is back. That server keeps its versions in an in-memory database
 * that outlives it, so the second server has the first one's versions.
 * Offline libraries need the standard domains; transactional ones refuse
 * them, as they refuse any shared model.
 */
@ExtendWith(NamedControls.class)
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

	/** Dana knows the pages and Sam the category; each has a title of their own. */
	@Test
	void combinesTheBookThatTwoLibrariansAdd() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/both/both");
		other = theirs.create(uri, EcoreUtil.create(Library.LIBRARY), signedIn(), null);
		ok(OfflineModels.checkout(document, uri));
		settle();
		EStructuralFeature pages = Library.BOOK.getEStructuralFeature("pages");
		EStructuralFeature category = Library.BOOK.getEStructuralFeature("category");
		Object science = ((EEnum) category.getEType()).getEEnumLiteral("Science").getInstance();
		add(other.getEditingDomain(), other.getRoot(), "Dune (Dana's)", "978 0441013593");
		other.getCommandStack().execute(
				SetCommand.create(other.getEditingDomain(), books(other.getRoot()).get(0), pages, 612));
		((VellumDocument) other).commit(signedIn(), null);
		add(document.getEditingDomain(), document.getRoot(), "Dune", "978  0441013593");
		EObject dune = books(document.getRoot()).get(0);
		document.getEditingDomain().getCommandStack().execute(
				SetCommand.create(document.getEditingDomain(), dune, category, science));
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
				KeyConflictChoices.Row row = choices.getRows().get(0);
				choices.choose(row, Resolution.COMBINE);
				for (KeyConflictChoices.Value value : choices.getValues(row)) {
					asked.add(value.name() + ": " + value.mine() + " or " + value.theirs());
					choices.take(row, value, dune);
				}
				return choices.canResolve();
			}
		});
		offline.getSyncAction().run();
		settle();

		assertEquals(List.of("Title: Dune or Dune (Dana's)"), asked);
		offline.getCommitAction().run();
		settle();
		assertFalse(OfflineModels.isCommitNeeded(document));
		((VellumDocument) other).update(signedIn(), null);
		assertEquals(1, books(other.getRoot()).size());
		EObject one = books(other.getRoot()).get(0);
		assertEquals("Dune", one.eGet(title()));
		assertEquals(612, one.eGet(pages));
		assertEquals("Science", String.valueOf(one.eGet(category)), "Dana's book has what each of them knew");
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

	private List<String> comments(HistoryView view) {
		return view.getCommits().stream().map(EDocumentCommit::comment).toList();
	}

	@Test
	void listsOpensAndComparesTheLibrarysVersions() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/past/past");
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		books(library).add(book("Emma"));
		ok(document.createNew(uri, library));
		settle();
		assertTrue(fileMenu().contains("History"), () -> fileMenu().toString());
		OfflineActions offline = OfflineActions.of(document);
		assertTrue(offline.getHistoryAction().isEnabled());
		offline.getHistoryAction().run();
		HistoryView view = (HistoryView) page().findView(HistoryView.ID);
		try {
			assertEquals(1, view.getCommits().size());
			retitle(books(document.getRoot()).get(0), "Dune Messiah");
			ok(OfflineModels.commit(document, "The sequel"));
			settle();
			assertEquals("The sequel", comments(view).get(0), "listed again after Commit");
			assertEquals(2, view.getCommits().size());

			// Dana's version isn't in this copy's history until Update.
			other = theirs.open(uri, signedIn(), null);
			EObject emma = books(other.getRoot()).get(1);
			other.getCommandStack().execute(SetCommand.create(other.getEditingDomain(), emma, title(), "Persuasion"));
			((VellumDocument) other).commit(signedIn(), null);
			view.reload();
			assertEquals(2, view.getCommits().size());
			ok(OfflineModels.update(document));
			settle();
			assertEquals(3, view.getCommits().size());

			// Open shows the first version in a window of its own, read-only.
			view.select(view.getCommits().get(2));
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
			assertEquals(List.of("Dune", "Emma"), books(past.getRoot()).stream().map(b -> b.eGet(title())).toList());
			assertTrue(past.isReadOnly());
			opened.close();
			settle();
			assertFalse(past.isOpen(), "closed with its window");

			assertTrue(document.isOpen());

			List<String> rows = compare(view);
			assertTrue(rows.contains("Title|Dune|Dune Messiah"), rows::toString);
			assertTrue(rows.contains("Title|Emma|Persuasion"), rows::toString);

			// A book's own versions, once asked for.
			assertFalse(view.isFollowingSelection(), "a local copy asks the server once for each version");
			view.show(document, books(document.getRoot()).get(0));
			assertEquals(2, view.getCommits().size(), "created, then retitled");
			view.show(document, null);

			// The server goes: what is listed stays, and Open says why it can't.
			server.close();
			server = null;
			view.reload();
			assertEquals(3, view.getCommits().size());
			assertTrue(view.getContentDescription().contains("as last listed"), view.getContentDescription());
		} finally {
			page().hideView(view);
		}
	}

	@Test
	void aNewBranchsLibraryIsShownInTheNavigatorAndEditedApart() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/branches/branches");
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		ok(document.createNew(uri, library));
		LibraryNavigator navigator = (LibraryNavigator) page().showView(LibraryNavigator.ID);
		settle();
		assertTrue(fileMenu().containsAll(List.of("Switch Branch...", "New Branch...", "Merge Branch...")),
				() -> fileMenu().toString());
		assertEquals("Branch trunk", navigator.getContentDescription());

		ok(document.createBranch("draft", null));
		ok(document.switchBranch("draft"));
		settle();

		assertEquals("Branch draft", navigator.getContentDescription());
		EObject dune = books(document.getRoot()).get(0);
		navigator.selectReveal(new StructuredSelection(dune));
		assertSame(dune, ((StructuredSelection) navigator.getSite().getSelectionProvider().getSelection())
				.getFirstElement(), "the navigator shows the branch's own books");
		retitle(dune, "Dune Messiah");
		ok(OfflineModels.commit(document, "The sequel"));
		ok(document.switchBranch("trunk"));
		settle();
		assertEquals("Dune", books(document.getRoot()).get(0).eGet(title()));
		assertEquals("Branch trunk", navigator.getContentDescription());

		ok(document.mergeBranch("draft"));
		ok(OfflineModels.commit(document, "Merged"));
		settle();
		HistoryView view = (HistoryView) page().showView(HistoryView.ID);
		try {
			view.show(document, null);
			assertEquals("History of " + document.getDisplayName() + " on branch trunk", view.getContentDescription());
			Table table = (Table) ((TableViewer) view.getSite().getSelectionProvider()).getControl();
			assertEquals("Merge", table.getColumn(2).getText());
			assertTrue(table.getColumn(2).getWidth() > 0);
			assertEquals(List.of("Merge", ""), Arrays.stream(table.getItems()).map(row -> row.getText(2)).toList());
		} finally {
			page().hideView(view);
		}
	}

	@Test
	void followsTheSelectionInALocalCopyOnlyWhenAsked() throws Exception {
		start();
		URI uri = URI.createURI("vellum://localhost:" + port + "/follow/follow");
		EObject library = EcoreUtil.create(Library.LIBRARY);
		books(library).add(book("Dune"));
		ok(document.createNew(uri, library));
		settle();
		HistoryView view = (HistoryView) page().showView(HistoryView.ID);
		try {
			IViewPart navigator = page().showView(LibraryNavigator.ID);
			EObject dune = books(document.getRoot()).get(0);
			// On the tab that has it, whichever another test left showing.
			((ISetSelectionTarget) navigator).selectReveal(new StructuredSelection(dune));
			assertFalse(navigator.getSite().getSelectionProvider().getSelection().isEmpty());
			waitForSelection();
			assertSame(document, view.getDocument());
			assertNull(view.getElement(), "the whole library's history");

			view.setFollowingSelection(true);
			assertSame(dune, view.getElement(), "what was selected before");
			view.setFollowingSelection(false);
			assertNull(view.getElement());

			document.close();
			assertEquals(HistoryView.NO_MODEL, view.getContentDescription(), "closed with a book still selected");
		} finally {
			page().hideView(view);
		}
	}

	/** Views hear of a selection a moment after it is made. */
	private static void waitForSelection() throws InterruptedException {
		long until = System.currentTimeMillis() + 1_000;
		while (System.currentTimeMillis() < until) {
			if (!Display.getCurrent().readAndDispatch()) {
				Thread.sleep(20);
			}
		}
	}

	@Test
	void saysAModelNeverSharedHasNoHistoryYet() throws Exception {
		start();
		document.getOptions().put(VellumDocumentEngine.OPTION_SHARE_ON_NEW, false);
		HistoryView view = (HistoryView) page().showView(HistoryView.ID);
		try {
			ok(document.createNew(URI.createURI("vellum://localhost:" + port + "/mine/mine"),
					EcoreUtil.create(Library.LIBRARY)));
			settle();
			assertEquals(document.getDisplayName() + " isn't shared yet, so it has no history.",
					view.getContentDescription());
			ok(OfflineModels.share(document));
			settle();
			assertEquals(1, view.getCommits().size(), "shared");
		} finally {
			document.getOptions().remove(VellumDocumentEngine.OPTION_SHARE_ON_NEW);
			page().hideView(view);
		}
	}
}
