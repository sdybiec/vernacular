/*******************************************************************************
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package com.humanfactor.emf.vernacular.examples.athenaeum.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.FindView;
import com.humanfactor.emf.vernacular.app.ui.FormView;
import com.humanfactor.emf.vernacular.app.ui.ModelTableEditor;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.examples.athenaeum.AthenaeumPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.Library;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.Book;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogFactory;
import com.humanfactor.emf.vernacular.examples.athenaeum.catalog.CatalogPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.circulation.CirculationPackage;
import com.humanfactor.emf.vernacular.examples.athenaeum.people.PeoplePackage;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

/**
 * How long a library of 33,900 objects keeps its user waiting. Each time ends when every view has followed, and is
 * reported whether or not it passes. A time fails at twice its limit, since machines vary. The library is measured as
 * a file, and in a CDO repository on a server 2 ms away, as in a building's network.
 */
class SpeedTest {

	private static final String EXAMPLE = "../../examples/com.humanfactor.emf.vernacular.examples.athenaeum.model/";

	/** What is measured: the limit to aim for, and where it fails, in milliseconds. */
	private enum Measure {
		OPEN("Opening the document until the navigator shows", 5000, 10000),
		EXPAND("Expanding a list", 500, 1000),
		EXPAND_LARGEST("Expanding the largest partition, books under T", 500, 1000),
		TABLE("Opening a table of every book", 500, 1000),
		SELECT("Selecting a book until the form shows it", 500, 1000),
		TYPE("Typing in a form, with the navigator and form open", 100, 200),
		TYPE_ALL("Typing in a form, with the table, Find and Problems open too", 100, 200),
		ADD("Adding a book, and undoing it", 500, 1000),
		PREFERENCE("Changing a preference", 2000, 4000),
		FIND("Finding text through the whole document", 2000, 4000),
		FIND_MANY("Finding a word that thousands of books have", 2000, 4000),
		CHECK("Checking the whole document", 5000, 10000),
		COMMIT("Committing a change", 500, 1000),
		ARRIVE("Showing another user's commit, from their Commit on", 500, 1000);

		final String what;
		final long limit;
		final long fails;

		Measure(String what, long limit, long fails) {
			this.what = what;
			this.limit = limit;
			this.fails = fails;
		}
	}

	private static final String PREFERENCE = "athenaeumSpeed";

	@TempDir
	Path folder;

	private final Map<Measure, List<Long>> times = new LinkedHashMap<>();
	private IWorkbenchPage page;

	@Test
	void aLargeLibraryIsUsable() throws Exception {
		Path file = folder.resolve("large.athenaeum");
		make(file);
		load();
		measure("file", URI.createFileURI(file.toString()), null);
	}

	@Test
	void aLargeLibraryIsUsableOnACdoServer() throws Exception {
		Path file = folder.resolve("large.athenaeum");
		make(file);
		load();
		// CDO can't store feature maps (EDOC-408), so the reading lists go without their contents.
		EStructuralFeature items = CatalogPackage.Literals.READING_LIST.getEStructuralFeature("items");
		items.setTransient(true);
		try (LibraryServer server = new LibraryServer(folder.resolve("db"))) {
			server.store(URI.createFileURI(file.toString()));
			server.setRoundTrip(Duration.ofMillis(2));
			measure("CDO", server.getLibrary(), server);
		} finally {
			items.setTransient(false);
		}
	}

	private static void load() {
		for (EPackage ePackage : List.of(PeoplePackage.eINSTANCE, CatalogPackage.eINSTANCE, CirculationPackage.eINSTANCE,
				AthenaeumPackage.eINSTANCE)) {
			VernacularFiles.load(ePackage, URI.createPlatformPluginURI(
					"/com.humanfactor.emf.vernacular.examples.athenaeum.model/model/" + ePackage.getName() + ".vernacular", true));
		}
	}

	/**
	 * @param server the server {@code uri} is on, or null for a file
	 */
	private void measure(String where, URI uri, LibraryServer server) throws Exception {
		ComposedAdapterFactory itemProviders = new ComposedAdapterFactory(new ReflectiveItemProviderAdapterFactory());
		PresentationAdapterFactory factory = new PresentationAdapterFactory(itemProviders, Presentation.fromAnnotations());
		ModelDocument document = new ModelDocument(AthenaeumPackage.Literals.LIBRARY, factory, DeletionRules.fromAnnotations());
		EditorValidation validation = document.enableValidation(new VernacularValidator(ModelRules.registry(
				AthenaeumPackage.eINSTANCE, CatalogPackage.eINSTANCE, PeoplePackage.eINSTANCE, CirculationPackage.eINSTANCE)));
		Preferences.getDefault().declare(Preference.of(PREFERENCE, PreferenceType.INTEGER, "0"));
		if (server != null) {
			document.setEngines(server.newClient());
		}
		AthenaeumNavigator.document = document;
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		DocumentActions actions = new DocumentActions(document, () -> page.getWorkbenchWindow().getShell(),
				List.of("athenaeum"), null);
		if (server != null) {
			SharedModels.install(document, actions, Display.getCurrent()::asyncExec);
		}
		try {
			AthenaeumNavigator navigator = (AthenaeumNavigator) page.showView(AthenaeumNavigator.ID);
			settle();
			time(Measure.OPEN, () -> assertEquals(Diagnostic.OK, document.open(uri).getSeverity()));
			Library library = (Library) document.getRoot();
			assertEquals(22565, library.getBooks().size());
			assertEquals(0, validation.getTracker().getObjectsWithProblems().size());

			TreeItem books = navigator.getViewer().getTree().getItem(0);
			time(Measure.EXPAND, () -> navigator.getViewer().expandToLevel(books.getData(), 1));
			TreeItem writers = navigator.getViewer().getTree().getItem(2);
			time(Measure.EXPAND, () -> navigator.getViewer().expandToLevel(writers.getData(), 1));
			TreeItem largest = List.of(books.getItems()).stream().filter(item -> item.getText().startsWith("T")).findFirst()
					.orElseThrow();
			time(Measure.EXPAND_LARGEST, () -> navigator.getViewer().expandToLevel(largest.getData(), 1));
			assertTrue(largest.getItemCount() > 8000, () -> largest.getItemCount() + " books under T");

			FormView form = (FormView) page.showView(FormView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
			Book book = (Book) library.getBooks().stream().filter(each -> each.getTitle().startsWith("The ")).findFirst()
					.orElseThrow();
			page.activate(navigator);
			time(Measure.SELECT, () -> navigator.selectReveal(new StructuredSelection(book)));
			type(Measure.TYPE, form, book);

			time(Measure.FIND, () -> assertTrue(actions.find(FindQuery.text(library.getBorrowers().get(0).getCardNumber()), library)
					.matches().stream().anyMatch(match -> match.object() == library.getBorrowers().get(0))));
			time(Measure.FIND_MANY, () -> assertTrue(
					actions.find(FindQuery.text("the"), library).matches().size() > 1000));

			time(Measure.TABLE, () -> ModelTableEditor.open(page, document, library, AthenaeumPackage.Literals.LIBRARY__BOOKS));
			page.showView(ProblemsView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
			page.activate(navigator);
			settle();
			type(Measure.TYPE_ALL, form, book);

			EditingDomain domain = document.getEditingDomain();
			navigator.getViewer().getTree().setTopItem(largest); // a row in view that has thousands open below it
			settle();
			for (int i = 0; i < 3; i++) {
				Book added = CatalogFactory.eINSTANCE.createBook();
				added.setTitle("The Added Book " + i);
				time(Measure.ADD, () -> domain.getCommandStack().execute(
						AddCommand.create(domain, library, AthenaeumPackage.Literals.LIBRARY__BOOKS, added)));
				assertEquals(22566, library.getBooks().size());
				time(Measure.ADD, () -> domain.getCommandStack().undo());
				assertEquals(22565, library.getBooks().size());
			}

			for (int i = 0; i < 3; i++) {
				String changed = Integer.toString(i + 1);
				time(Measure.PREFERENCE, () -> Preferences.getDefault().set(PREFERENCE, changed));
			}

			if (server != null) {
				share(document, server, library);
			}

			library.getBorrowers().get(1).setCardNumber(library.getBorrowers().get(0).getCardNumber());
			time(Measure.CHECK, () -> {
				validation.getTracker().untrack(validation.getScope());
				validation.getTracker().track(validation.getScope());
			});
			assertEquals(List.of(library), validation.getTracker().getObjectsWithProblems(), "two of its borrowers have one card number");
		} finally {
			report(where);
			page.closeAllEditors(false);
			for (String id : List.of(ProblemsView.ID, FindView.ID, FormView.ID, AthenaeumNavigator.ID)) {
				IViewPart view = page.findView(id);
				if (view != null) {
					page.hideView(view);
				}
			}
			actions.dispose();
			document.close();
			factory.dispose();
			itemProviders.dispose();
			AthenaeumNavigator.document = null;
		}
		List<String> slow = new ArrayList<>();
		times.forEach((measure, taken) -> {
			if (median(taken) > measure.fails) {
				slow.add(measure.what + ": " + median(taken) + " ms, more than " + measure.fails);
			}
		});
		assertEquals(List.of(), slow);
	}

	/** Commits, and takes what another user commits. */
	private void share(ModelDocument document, LibraryServer server, Library library) throws Exception {
		EDocument theirs = server.newClient().open(server.getLibrary(), Map.of(), null);
		Book book = library.getBooks().get(100);
		for (int i = 0; i < 3; i++) {
			String mine = "My Title " + i;
			document.getEditingDomain().getCommandStack().execute(SetCommand.create(document.getEditingDomain(),
					library.getBooks().get(200), CatalogPackage.Literals.WORK__TITLE, mine));
			settle();
			time(Measure.COMMIT, () -> assertTrue(document.save().getSeverity() < Diagnostic.ERROR));

			String title = "Another User's Title " + i;
			theirs.getCommandStack().execute(SetCommand.create(theirs.getEditingDomain(),
					((Library) theirs.getRoot()).getBooks().get(100), CatalogPackage.Literals.WORK__TITLE, title));
			time(Measure.ARRIVE, () -> {
				theirs.save(null, null);
				long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
				while (!book.getTitle().equals(title) && System.nanoTime() < until) {
					settle();
					Thread.sleep(1);
				}
			});
			assertEquals(title, book.getTitle());
		}
		theirs.close(EDocument.UnsavedChanges.DISCARD, null, null);
	}

	/** Changes a book's title five times, as typing and leaving the field does. */
	private void type(Measure measure, FormView form, Book book) throws Exception {
		Text title = (Text) form.getFormControl().getValueField(form.getForm().getFields().stream()
				.filter(field -> field.getFeature() == CatalogPackage.Literals.WORK__TITLE).findFirst().orElseThrow()).getControl();
		for (int i = 0; i < 5; i++) {
			String typed = "The Title Typed " + measure + i;
			title.setText(typed);
			time(measure, () -> title.notifyListeners(SWT.DefaultSelection, new Event()));
			assertEquals(typed, book.getTitle());
			assertTrue(form.getContentDescription().startsWith(typed), "the views follow");
		}
	}

	private interface Step {
		void run() throws Exception;
	}

	private void time(Measure measure, Step step) throws Exception {
		long start = System.nanoTime();
		step.run();
		settle();
		times.computeIfAbsent(measure, each -> new ArrayList<>()).add((System.nanoTime() - start) / 1_000_000);
	}

	/** Runs everything that waits for the user interface thread, painting included. */
	private static void settle() {
		Display display = Display.getCurrent();
		do {
			while (display.readAndDispatch()) {
				// Run pending UI work.
			}
			display.update();
		} while (display.readAndDispatch());
	}

	private static long median(List<Long> taken) {
		return taken.stream().sorted().toList().get(taken.size() / 2);
	}

	private void report(String where) {
		StringBuilder report = new StringBuilder("SPEED desktop, " + where + ": median ms (each) | limit | fails at\n");
		times.forEach((measure, taken) -> report.append("SPEED %6d | %5d | %6d | %s %s%n".formatted(median(taken),
				measure.limit, measure.fails, measure.what, taken)));
		System.out.print(report);
	}

	/** Makes up the library with the example's script, which needs Python 3. */
	private static void make(Path file) throws Exception {
		Path log = file.resolveSibling("log.txt");
		Process process = new ProcessBuilder(System.getProperty("os.name").startsWith("Windows") ? "python" : "python3", "-I",
				Path.of(EXAMPLE, "data/athenaeum.py").toString(), file.toString()).redirectErrorStream(true)
						.redirectOutput(log.toFile()).start();
		assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the script takes too long");
		assertEquals(0, process.exitValue(), Files.readString(log));
	}
}
