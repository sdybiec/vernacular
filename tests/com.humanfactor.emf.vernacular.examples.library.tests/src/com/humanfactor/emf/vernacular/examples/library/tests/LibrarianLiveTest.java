/*
 * Copyright (c) 2027 Vernacular contributors.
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
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import com.humanfactor.emf.vernacular.app.DocumentDomains;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.BranchActions;
import com.humanfactor.emf.vernacular.app.ui.HistoryView;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices.Outcome;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictResolver;
import com.humanfactor.emf.vernacular.cdo.server.DevelopmentServer;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.examples.library.Library;
import com.humanfactor.emf.vernacular.examples.library.LibraryNavigator;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflict.Resolution;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentListener;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;
import com.humanfactor.emf.bindery.engine.xmi.XmiDocumentEngine;

/**
 * Two librarians edit one library at once on a CDO server: Sam in Librarian
 * itself, and Dana through Bindery. It goes the way the user guide's "Two
 * librarians, one library" does.
 */
@ExtendWith(NamedControls.class)
class LibrarianLiveTest {

	private final ModelDocument document = Library.getDocument();

	@TempDir
	Path folder;

	private DevelopmentServer server;
	private URI uri;
	private DocumentDomains domains;
	private EDocumentEngines mine;
	private EDocumentEngines theirs;
	private EDocument dana;

	/**
	 * The other's commits brought in: CDO does that on a thread of its own, so
	 * a list of books is read only after.
	 */
	private final AtomicInteger samsUpdates = new AtomicInteger();
	private final AtomicInteger danasUpdates = new AtomicInteger();
	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void changedByOthers(ModelDocument changed) {
			samsUpdates.incrementAndGet();
		}
	};

	@BeforeEach
	void setUp() throws Exception {
		server = DevelopmentServer.startInMemory();
		uri = server.getDocumentURI("branch.library");
		mine = engines();
		theirs = engines();
		document.setEngines(mine);
		// Transactional domains can't follow other users' changes.
		domains = document.getDomains();
		document.setDomains(DocumentDomains.STANDARD);
		document.setSaveConfirmer(warnings -> true);
		document.addListener(listener);
	}

	@AfterEach
	void tearDown() throws Exception {
		shared().setConflictResolver(ConflictResolver.dialog());
		IWorkbenchPage page = page();
		if (page.findView(HistoryView.ID) != null) {
			page.hideView(page.findView(HistoryView.ID));
		}
		document.removeListener(listener);
		document.close();
		settle();
		document.setEngines(null);
		document.setDomains(domains);
		if (dana != null && dana.isOpen()) {
			dana.close(EDocument.UnsavedChanges.DISCARD, null, null);
		}
		for (EDocumentEngines engines : List.of(mine, theirs)) {
			((CdoDocumentEngine) engines.findEngine("cdo").orElseThrow()).dispose();
		}
		server.close();
	}

	private static EDocumentEngines engines() {
		EDocumentEngines engines = new EDocumentEngines();
		engines.register(new CdoDocumentEngine(() -> engines, CdoDocumentEngine.TCP), "cdo");
		engines.register(new XmiDocumentEngine(() -> engines), "file");
		return engines;
	}

	private SharedModels shared() {
		SharedModels shared = SharedModels.of(document);
		assertNotNull(shared, "installed by Librarian's application");
		return shared;
	}

	private static IWorkbenchPage page() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private static String windowTitle() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().getText();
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

	/** Runs the window's work until something another user did has arrived. */
	private static void await(String what, BooleanSupplier arrived) throws InterruptedException {
		long until = System.currentTimeMillis() + 10_000;
		while (!arrived.getAsBoolean()) {
			assertTrue(System.currentTimeMillis() < until, () -> "waited for " + what);
			settle();
			Thread.sleep(20);
		}
		settle();
	}

	private static EStructuralFeature feature(String name) {
		return Library.BOOK.getEStructuralFeature(name);
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> books(EObject library) {
		return (List<EObject>) library.eGet(Library.LIBRARY_BOOKS);
	}

	private static EObject book(EObject library, String title) {
		return books(library).stream().filter(b -> title.equals(b.eGet(feature("title")))).findFirst()
				.orElseThrow(() -> new AssertionError(title + " in " + titles(library)));
	}

	private static List<Object> titles(EObject library) {
		return books(library).stream().map(b -> b.eGet(feature("title"))).toList();
	}

	private static EObject newBook(String title) {
		EObject book = EcoreUtil.create(Library.BOOK);
		book.eSet(feature("title"), title);
		return book;
	}

	private static void set(EditingDomain domain, EObject object, String feature, Object value) {
		domain.getCommandStack().execute(SetCommand.create(domain, object, feature(feature), value));
	}

	/** Sam starts the library in a file and puts it on the server; Dana opens it. */
	private void share() throws Exception {
		EObject library = EcoreUtil.create(Library.LIBRARY);
		Collections.addAll(books(library), newBook("Dune"), newBook("Emma"));
		ok(document.createNew(URI.createFileURI(folder.resolve("branch.library").toString()), library));
		ok(document.saveAs(uri));
		settle();
		dana = theirs.open(uri, Map.of(), null);
		dana.addListener(new EDocumentListener() {
			@Override
			public void updated(EDocument changed) {
				danasUpdates.incrementAndGet();
			}
		});
	}

	/** The books the Problems view lists: none here has an author. */
	private List<Object> titlesWithProblems() {
		return document.getValidation().getTracker().getObjectsWithProblems().stream()
				.map(b -> b.eGet(feature("title"))).sorted().toList();
	}

	private ObjectAction action(String label, EObject object) {
		return document.getInteraction().getActions(List.of(object)).stream().filter(a -> a.getLabel().equals(label))
				.findFirst().orElseThrow(() -> new AssertionError(label));
	}

	private static List<String> fileMenu() {
		List<String> items = new ArrayList<>();
		for (MenuItem menu : PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().getMenuBar().getItems()) {
			if (menu.getText().equals("&File")) {
				menu.getMenu().notifyListeners(SWT.Show, new Event());
				for (MenuItem item : menu.getMenu().getItems()) {
					items.add(item.getText().replace("&", "").split("\t")[0]);
				}
				menu.getMenu().notifyListeners(SWT.Hide, new Event());
			}
		}
		return items;
	}

	@Test
	void theFileMenuShowsEachServerActionOnce() {
		List<String> file = fileMenu();
		for (String item : List.of("Open from Server...", "Open Shared...", "Add Repository...", "Commit", "Rollback",
				"Update", "Sync", "Resolve Conflicts...", "History", "Switch Branch...", "New Branch...",
				"Merge Branch...", "Save on Server...", "Repository Information")) {
			assertEquals(1, Collections.frequency(file, item), () -> item + " in " + file);
		}
		assertEquals(file.indexOf("Commit") + 1, file.indexOf("Rollback"));
		assertTrue(List.of(page().getShowViewShortcuts()).contains(HistoryView.ID), "in Window > Show View");
	}

	/** {@link NamedControls} checks the boxes' names. */
	@Test
	void theQuestionsAreAsked() throws Exception {
		share();
		for (Runnable question : List.<Runnable>of(shared().getAddRepositoryAction()::run,
				BranchActions.of(document).getNewBranchAction()::run)) {
			boolean[] closed = { false };
			Display.getCurrent().timerExec(100, () -> {
				for (Shell shell : Display.getCurrent().getShells()) {
					if (shell.getData() instanceof InputDialog dialog) {
						closed[0] = dialog.close();
					}
				}
			});
			question.run();
			assertTrue(closed[0]);
		}
		assertEquals("MAIN", document.getBranch(), "cancelled");
	}

	@Test
	void aChangeArrives() throws Exception {
		share();
		assertEquals("branch.library [MAIN] - Librarian", windowTitle());

		EObject persuasion = newBook("Persuasion");
		dana.getCommandStack().execute(
				AddCommand.create(dana.getEditingDomain(), dana.getRoot(), Library.LIBRARY_BOOKS, persuasion));
		dana.save(null, null);

		await("Dana's book", () -> samsUpdates.get() > 0);
		assertTrue(titles(document.getRoot()).contains("Persuasion"));
		assertFalse(document.isDirty());
		LibraryNavigator navigator = (LibraryNavigator) page().findView(LibraryNavigator.ID);
		assertEquals("Branch MAIN", navigator.getContentDescription());
		shared().getHistoryAction().run();
		HistoryView history = (HistoryView) page().findView(HistoryView.ID);
		await("Dana's commit in the History view", () -> history.getCommits().size() == 2);
	}

	@Test
	void aLockKeepsTheOtherLibrarianOut() throws Exception {
		share();
		EObject dune = book(document.getRoot(), "Dune");
		dana.getLocks().lock(List.of(book(dana.getRoot(), "Dune")), null);

		await("Dana's lock", () -> action("Lock", dune).whyDisabled(List.of(dune)) != null);
		EditingDomain domain = document.getEditingDomain();
		assertFalse(SetCommand.create(domain, dune, feature("title"), "Mine").canExecute(), "Dana holds the lock");
		assertTrue(SetCommand.create(domain, book(document.getRoot(), "Emma"), feature("title"), "Mine").canExecute());

		set(dana.getEditingDomain(), book(dana.getRoot(), "Dune"), "title", "Dune Messiah");
		// Commit releases it.
		dana.save(null, null);
		await("Dana's title", () -> "Dune Messiah".equals(dune.eGet(feature("title"))));
		await("the lock's release", () -> action("Lock", dune).whyDisabled(List.of(dune)) == null);
		assertTrue(SetCommand.create(domain, dune, feature("title"), "Mine").canExecute());
	}

	@Test
	void aConflictAsksWhatToKeep() throws Exception {
		share();
		EObject dune = book(document.getRoot(), "Dune");
		List<String> asked = new ArrayList<>();
		shared().setConflictResolver(new ConflictResolver() {
			@Override
			public Outcome resolve(Shell shell, ConflictChoices choices, String name) {
				ConflictChoices.Row row = choices.getRows().get(0);
				row.features().forEach(f -> asked.add(f.feature().getName() + ": " + f.mine() + " or " + f.theirs()));
				choices.choose(row.element(), Resolution.KEEP_MINE);
				return Outcome.RESOLVE;
			}
		});
		set(document.getEditingDomain(), dune, "title", "Dune (1965)");
		set(dana.getEditingDomain(), book(dana.getRoot(), "Dune"), "title", "Dune, Part One");
		dana.save(null, null);

		await("the question", () -> !asked.isEmpty());
		assertEquals(List.of("title: Dune (1965) or Dune, Part One"), asked);
		assertFalse(document.hasConflicts());
		shared().getCommitAction().run();
		assertFalse(document.isDirty());
		await("Sam's title at Dana's", () -> danasUpdates.get() > 0);
		assertTrue(titles(dana.getRoot()).contains("Dune (1965)"));
	}

	@Test
	void aBranchIsMerged() throws Exception {
		share();
		ok(document.createBranch("summer", null));
		ok(document.switchBranch("MAIN/summer"));
		settle();
		assertEquals("branch.library [MAIN/summer] - Librarian", windowTitle());
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(
				AddCommand.create(domain, document.getRoot(), Library.LIBRARY_BOOKS, newBook("Walden")));
		ok(document.save());

		// Dana goes on on the main branch.
		set(dana.getEditingDomain(), book(dana.getRoot(), "Emma"), "title", "Emma (1815)");
		dana.save(null, null);
		assertEquals(List.of("Dune", "Emma", "Walden"), titles(document.getRoot()));

		ok(document.switchBranch("MAIN"));
		settle();
		assertEquals(List.of("Dune", "Emma (1815)"), titles(document.getRoot()));
		assertEquals(titles(document.getRoot()), titlesWithProblems(), "without the summer branch's book");
		ok(document.mergeBranch("MAIN/summer"));
		assertTrue(document.isDirty(), "to look at before Commit");
		assertEquals(List.of("Dune", "Emma (1815)", "Walden"), titles(document.getRoot()));
		assertEquals(titles(document.getRoot()), titlesWithProblems());
		shared().getCommitAction().run();
		await("Walden at Dana's", () -> danasUpdates.get() > 0);
		assertTrue(titles(dana.getRoot()).contains("Walden"));
		document.close();
		assertEquals(List.of(), document.getValidation().getTracker().getObjectsWithProblems());
	}
}
