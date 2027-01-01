/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package onserver;

import java.util.List;

import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.core.services.events.IEventBroker;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.PlatformUI;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.examples.generated.library.Book;
import com.humanfactor.emf.vernacular.examples.generated.library.Library;
import com.humanfactor.emf.vernacular.examples.generated.library.LibraryFactory;
import com.humanfactor.emf.vernacular.examples.generated.library.LibraryPackage;
import com.humanfactor.emf.vernacular.examples.generated.library.shared.LibraryModel;

/**
 * Uses the generated application with a CDO server, when it is started with
 * {@code -Dserver=<the repository's address>} and {@code -Dstep}: {@code store}
 * puts a library on the server and commits a second book to it, and
 * {@code open}, in a later run, finds both. Says how it went, and closes the
 * application.
 */
public class UseServer implements IStartup {

	private static final String DONE = "librarian/on/server/DONE";

	@Override
	public void earlyStartup() {
		String server = System.getProperty("server");
		if (server == null) {
			return;
		}
		PlatformUI.getWorkbench().getDisplay().asyncExec(() -> {
			ModelDocument document = LibraryModel.getDocument();
			try {
				URI uri = URI.createURI(server + "/branch.library");
				if ("store".equals(System.getProperty("step"))) {
					store(document, uri);
				}
				open(document, uri);
				System.out.println("SERVER-CHECK passed: " + System.getProperty("step"));
			} catch (RuntimeException | Error e) {
				System.out.println("SERVER-CHECK failed: " + e);
				e.printStackTrace(System.out);
			} finally {
				document.close();
				closeAfterStartup();
			}
		});
	}

	/**
	 * Closes the application once Eclipse's event thread has told everybody that it
	 * has started. That goes on while the window is open already, and logs an error
	 * when the display goes meanwhile. Events are delivered in order, so one sent
	 * now comes after it.
	 */
	private static void closeAfterStartup() {
		IEventBroker events = PlatformUI.getWorkbench().getService(IEventBroker.class);
		events.subscribe(DONE, event -> PlatformUI.getWorkbench().getDisplay()
				.asyncExec(() -> PlatformUI.getWorkbench().close()));
		events.post(DONE, null);
	}

	private static void store(ModelDocument document, URI uri) {
		Library library = LibraryFactory.eINSTANCE.createLibrary();
		library.setName("Branch");
		library.getBooks().add(book("Dune"));
		// In the run's own workspace, which is new: the application asks before it replaces a file.
		URI file = URI.createURI(Platform.getInstanceLocation().getURL().toString()).appendSegment("branch.library");
		ok(document.createNew(file, library));
		ok(document.saveAs(uri));
		EditingDomain domain = document.getEditingDomain();
		domain.getCommandStack().execute(
				AddCommand.create(domain, document.getRoot(), LibraryPackage.Literals.LIBRARY__BOOKS, book("Emma")));
		ok(document.save());
		document.close();
	}

	private static void open(ModelDocument document, URI uri) {
		ok(document.open(uri));
		List<String> titles = ((Library) document.getRoot()).getBooks().stream().map(Book::getTitle).toList();
		if (!titles.equals(List.of("Dune", "Emma")) || document.isDirty()) {
			throw new IllegalStateException(titles + ", dirty: " + document.isDirty());
		}
	}

	private static Book book(String title) {
		Book book = LibraryFactory.eINSTANCE.createBook();
		book.setTitle(title);
		return book;
	}

	private static void ok(Diagnostic result) {
		if (result.getSeverity() >= Diagnostic.ERROR) {
			throw new IllegalStateException(result.getMessage());
		}
	}
}
