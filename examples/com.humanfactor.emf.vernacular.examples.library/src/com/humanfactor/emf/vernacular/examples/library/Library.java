/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.examples.library;

import java.text.MessageFormat;
import java.util.List;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import com.humanfactor.emf.vernacular.expression.ModelTexts;
import com.humanfactor.emf.vernacular.edit.DisplayNames;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ModelEvolution;
import com.humanfactor.emf.vernacular.app.SaveCheck;
import com.humanfactor.emf.vernacular.app.SaveParticipant;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.Interaction;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.policy.CopyPolicy;
import com.humanfactor.emf.vernacular.edit.policy.DropPolicy;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.transaction.TransactionalDomains;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

/**
 * The example's model and its one document.
 * <p>
 * The model is {@code model/versions/2.0.0/library.ecore}, used without
 * generated code: its annotations give the deletion and validation rules,
 * {@code model/library.vernacular} gives the labels, navigator tabs, table
 * columns, wizards and preferences, {@link #createBehavior()} the behavior
 * written in code, and EMF's reflective item providers do the rest. The
 * document warns before saving books without an author, and imports and
 * exports books as CSV ({@link BooksCsv}).
 */
public final class Library {

	/** The model's file extension. */
	public static final String EXTENSION = "library";

	/** The nsURI of the model's first version. */
	public static final String VERSION_1 = "http://www.humanfactor.com/vernacular/library/1.0.0";

	/** The nsURI of the model's current version, which Librarian saves. */
	public static final String VERSION_2 = "http://www.humanfactor.com/vernacular/library/2.0.0";

	/**
	 * The model's versions: in 2.0.0 a writer's {@code fullName} became
	 * {@code name} and a book's {@code pageCount} became {@code pages}. Libraries
	 * saved with 1.0.0 open upgraded.
	 */
	public static final ModelEvolution EVOLUTION = evolve();

	/** The model's current package, with its Vernacular model file loaded. */
	public static final EPackage PACKAGE = withPresentation(EVOLUTION.getCurrentPackage());

	public static final EClass LIBRARY = (EClass) PACKAGE.getEClassifier("Library");
	public static final EClass WRITER = (EClass) PACKAGE.getEClassifier("Writer");
	public static final EClass BOOK = (EClass) PACKAGE.getEClassifier("Book");
	public static final EReference LIBRARY_WRITERS = (EReference) LIBRARY.getEStructuralFeature("writers");
	public static final EReference LIBRARY_BOOKS = (EReference) LIBRARY.getEStructuralFeature("books");
	public static final EReference WRITER_BOOKS = (EReference) WRITER.getEStructuralFeature("books");
	public static final EAttribute WRITER_BOOK_COUNT = (EAttribute) WRITER.getEStructuralFeature("bookCount");
	public static final EOperation WRITER_ADD_BOOK = WRITER.getEOperations().get(0);

	private static ModelDocument document;

	private Library() {
	}

	private static EPackage withPresentation(EPackage ePackage) {
		VernacularFiles.load(ePackage,
				URI.createPlatformPluginURI("/com.humanfactor.emf.vernacular.examples.library/model/library.vernacular", true));
		// The model file names no operations, so the one there is, and its parameter, are named here.
		EOperation addBook = ((EClass) ePackage.getEClassifier("Writer")).getEOperations().get(0);
		DisplayNames.setName(addBook, text(ePackage, "addBook"));
		DisplayNames.setName(addBook.getEParameters().get(0), text(ePackage, "title"));
		return ePackage;
	}

	/** What Librarian says in code, from the properties files beside its model file, with its places filled in. */
	static String text(String key, Object... values) {
		return text(PACKAGE, key, values);
	}

	private static String text(EPackage ePackage, String key, Object... values) {
		String text = ModelTexts.get(ePackage, "%" + key);
		return text == null ? key : values.length == 0 ? text : MessageFormat.format(text, values);
	}

	private static ModelEvolution evolve() {
		ModelEvolution evolution = ModelEvolution
				.builder(URI.createPlatformPluginURI("/com.humanfactor.emf.vernacular.examples.library/model/versions/", true), "library")
				.versions("1.0.0", "2.0.0")
				.migrator(ModelEvolution.renaming(VERSION_1, VERSION_2, "Writer/fullName:name", "Book/pageCount:pages"))
				.build();
		evolution.register();
		return evolution;
	}

	/**
	 * Behavior written in code: a writer's {@code bookCount} counts their
	 * books, {@code addBook(title)} adds a book by them to the library, which
	 * the navigator offers as "Add book", a book's title loses the spaces
	 * around it whenever it changes, a new book starts out "Untitled", in the
	 * user's language, and a
	 * book's author is chosen from the writers of its own library.
	 */
	public static Behavior createBehavior() {
		return Behavior.create()
				.derived(WRITER_BOOK_COUNT, writer -> ((List<?>) writer.eGet(WRITER_BOOKS)).size(), "books")
				.operation(WRITER_ADD_BOOK, (writer, arguments) -> {
					EObject book = EcoreUtil.create(BOOK);
					book.eSet(BOOK.getEStructuralFeature("title"), arguments.get(0));
					books(writer.eContainer()).add(book);
					book.eSet(BOOK.getEStructuralFeature("author"), writer);
					return null;
				})
				.initial(BOOK.getEStructuralFeature("title"), (book, parent) -> text("untitled"))
				.choices(BOOK.getEStructuralFeature("author"), (book, offered) -> {
					EObject library = book.eContainer();
					return library == null ? offered
							: offered.stream().filter(writer -> writer == null
									|| ((EObject) writer).eContainer() == library).toList();
				})
				.react(BOOK.getEStructuralFeature("title"),
						(domain, book, change) -> change.getNewValue() instanceof String title
								&& !title.equals(title.strip())
										? SetCommand.create(domain, book, BOOK.getEStructuralFeature("title"),
												title.strip())
										: null);
	}

	/**
	 * The object actions from the model's annotations, and the drop and copy
	 * policies: books dropped on a writer become theirs, whatever the drop's
	 * keys asked for, and a copied book has no ISBN, since an ISBN names one
	 * book.
	 */
	public static Interaction createInteraction() {
		EStructuralFeature author = BOOK.getEStructuralFeature("author");
		return Interaction.fromAnnotations()
				.drop(WRITER, request -> request.objects().stream().allMatch(BOOK::isInstance)
						? DropPolicy.Drop.link(authorOf(request.domain(), request.objects(), author, request.target()))
						: null)
				.copy(BOOK, CopyPolicy.clearing(BOOK.getEStructuralFeature("isbn")));
	}

	/** Makes a writer the author of books: one command, which the editing domain labels for one book. */
	private static Command authorOf(EditingDomain domain, List<EObject> books, EStructuralFeature author,
			EObject writer) {
		if (books.size() == 1) {
			return SetCommand.create(domain, books.get(0), author, writer);
		}
		CompoundCommand command = new CompoundCommand(text("changeAuthor", books.size()));
		for (EObject book : books) {
			command.append(SetCommand.create(domain, book, author, writer));
		}
		return command;
	}

	/**
	 * Before a save, warns of books without an author, so the user can save
	 * anyway or go back and fill them in.
	 */
	public static final SaveParticipant UNATTRIBUTED = new SaveParticipant() {
		@Override
		public SaveCheck check(ModelDocument checked) {
			long missing = books(checked.getRoot()).stream()
					.filter(book -> book.eGet(BOOK.getEStructuralFeature("author")) == null).count();
			return missing == 0 ? SaveCheck.OK
					: SaveCheck.warn(missing == 1 ? text("unattributed.one") : text("unattributed.several", missing));
		}
	};

	@SuppressWarnings("unchecked")
	private static List<EObject> books(EObject library) {
		return (List<EObject>) library.eGet(LIBRARY_BOOKS);
	}

	/** The application's document, shared by the navigator, editors and actions. */
	public static synchronized ModelDocument getDocument() {
		if (document == null) {
			PresentationAdapterFactory adapterFactory = new PresentationAdapterFactory(
					new ReflectiveItemProviderAdapterFactory(), Presentation.fromAnnotations());
			document = new ModelDocument(LIBRARY, adapterFactory, DeletionRules.fromAnnotations());
			// -Dvernacular.domains=transactional, or workbench, runs Librarian with transactions.
			TransactionalDomains domains = TransactionalDomains
					.fromProperty(System.getProperty(TransactionalDomains.PROPERTY));
			if (domains != null) {
				document.setDomains(domains);
			}
			document.enableValidation(new VernacularValidator(ModelRules.registry(PACKAGE)));
			document.setBehavior(createBehavior());
			document.setInteraction(createInteraction());
			document.addSaveParticipant(UNATTRIBUTED);
			document.addImporter(BooksCsv.IMPORTER);
			document.addExporter(BooksCsv.EXPORTER);
		}
		return document;
	}
}
