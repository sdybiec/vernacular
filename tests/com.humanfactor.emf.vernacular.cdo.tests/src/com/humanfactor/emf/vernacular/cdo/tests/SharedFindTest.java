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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.emf.cdo.util.CDOUtil;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.spi.cdo.InternalCDOObject;
import org.eclipse.emf.spi.cdo.InternalCDOView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.QuerySearch;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.cdo.ui.SharedModels;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.find.FindMatch;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.FindResult;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocumentEngines;

/**
 * Find on a shared model asks the server (Bindery's ON-05) for the objects
 * that could match, and checks only those, instead of loading the whole model.
 */
class SharedFindTest {

	private static final EcoreFactory F = EcoreFactory.eINSTANCE;
	private static final EPackage SHELF = F.createEPackage();
	private static final EClass LIBRARY = F.createEClass();
	private static final EClass BOOK = F.createEClass();
	private static final EEnum STATUS = F.createEEnum();
	private static final EAttribute LIBRARY_NAME = F.createEAttribute();
	private static final EReference LIBRARY_BOOKS = F.createEReference();
	private static final EAttribute TITLE = F.createEAttribute();
	private static final EAttribute LOST = F.createEAttribute();
	private static final EAttribute BOOK_STATUS = F.createEAttribute();
	private static final EAttribute PAGES = F.createEAttribute();
	private static final EAttribute CODE = F.createEAttribute();
	private static final EReference SEQUEL = F.createEReference();

	static {
		SHELF.setName("shelf");
		SHELF.setNsPrefix("shelf");
		SHELF.setNsURI("http://www.humanfactor.com/vernacular/test/shelf");
		LIBRARY.setName("Library");
		BOOK.setName("Book");
		STATUS.setName("Status");
		for (String name : List.of("onShelf", "lent")) {
			EEnumLiteral literal = F.createEEnumLiteral();
			literal.setName(name);
			literal.setValue(STATUS.getELiterals().size());
			STATUS.getELiterals().add(literal);
		}
		SHELF.getEClassifiers().addAll(List.of(LIBRARY, BOOK, STATUS));
		attribute(LIBRARY, LIBRARY_NAME, "name", EcorePackage.Literals.ESTRING);
		reference(LIBRARY, LIBRARY_BOOKS, "books", true);
		attribute(BOOK, TITLE, "title", EcorePackage.Literals.ESTRING);
		attribute(BOOK, LOST, "lost", EcorePackage.Literals.EBOOLEAN);
		attribute(BOOK, BOOK_STATUS, "status", STATUS);
		attribute(BOOK, PAGES, "pages", EcorePackage.Literals.EINT);
		attribute(BOOK, CODE, "code", EcorePackage.Literals.ESTRING);
		EcoreUtil.setAnnotation(CODE, Presentation.SOURCE, ValueEditors.EDITOR, "password");
		reference(BOOK, SEQUEL, "sequel", false);
	}

	private static void attribute(EClass owner, EAttribute attribute, String name,
			org.eclipse.emf.ecore.EClassifier type) {
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
	}

	private static void reference(EClass owner, EReference reference, String name, boolean containment) {
		reference.setName(name);
		reference.setEType(BOOK);
		reference.setContainment(containment);
		reference.setUpperBound(containment ? -1 : 1);
		owner.getEStructuralFeatures().add(reference);
	}

	private CdoTestServer server;
	private URI uri;
	private final List<EDocumentEngines> clients = new ArrayList<>();
	private final List<ModelDocument> documents = new ArrayList<>();
	private final List<SharedModels> shared = new ArrayList<>();
	private final List<DocumentActions> actions = new ArrayList<>();

	@BeforeAll
	static void registerModel() {
		EPackage.Registry.INSTANCE.put(SHELF.getNsURI(), SHELF);
	}

	@AfterEach
	void tearDown() {
		shared.forEach(SharedModels::dispose);
		actions.forEach(DocumentActions::dispose);
		documents.forEach(ModelDocument::close);
		clients.forEach(CdoTestServer::dispose);
		if (server != null) {
			server.close();
		}
	}

	/**
	 * Shares a library of Dune (lent, 400 pages, code "secret"), Emma (lost) and
	 * Ulysses (lent, its sequel Dune), and returns the document that shared it.
	 */
	private ModelDocument share(boolean queries) {
		server = queries ? new CdoTestServer() : new CdoTestServer(true, false);
		uri = server.uri("repo/City.shelf");
		ModelDocument document = document();
		EObject library = EcoreUtil.create(LIBRARY);
		library.eSet(LIBRARY_NAME, "City");
		EObject dune = book("Dune", false, "lent", 400);
		dune.eSet(CODE, "secret");
		EObject ulysses = book("Ulysses", false, "lent", 0);
		ulysses.eSet(SEQUEL, dune);
		books(library).addAll(List.of(dune, book("Emma", true, "onShelf", 0), ulysses));
		Diagnostic created = document.createNew(uri, library);
		assertTrue(created.getSeverity() < Diagnostic.ERROR, created.getMessage());
		return document;
	}

	/** A document of a client of its own, with shared models installed. */
	private ModelDocument document() {
		EDocumentEngines engines = CdoTestServer.client();
		clients.add(engines);
		ModelDocument document = new ModelDocument(LIBRARY, new ReflectiveItemProviderAdapterFactory(),
				DeletionRules.fromAnnotations());
		document.setEngines(engines);
		documents.add(document);
		DocumentActions documentActions = new DocumentActions(document, () -> null, List.of("shelf"), null);
		actions.add(documentActions);
		shared.add(SharedModels.install(document, documentActions, Runnable::run));
		return document;
	}

	@SuppressWarnings("unchecked")
	private static List<EObject> books(EObject library) {
		return (List<EObject>) library.eGet(LIBRARY_BOOKS);
	}

	private static EObject book(String title, boolean lost, String status, int pages) {
		EObject book = EcoreUtil.create(BOOK);
		book.eSet(TITLE, title);
		book.eSet(LOST, lost);
		book.eSet(BOOK_STATUS, STATUS.getEEnumLiteral(status).getInstance());
		book.eSet(PAGES, pages);
		return book;
	}

	private static FindResult find(ModelDocument document, FindQuery query) {
		return document.getFinder().find(document.getRoot(), query, document.getLabelAdapterFactory());
	}

	private static Set<String> titles(FindResult result) {
		Set<String> titles = new TreeSet<>();
		for (FindMatch match : result.matches()) {
			Object title = match.object().eClass() == BOOK ? match.object().eGet(TITLE)
					: match.object().eGet(LIBRARY_NAME);
			titles.add(String.valueOf(title));
		}
		return titles;
	}

	/** The titles of the books this document's client has loaded. */
	private static Set<String> loaded(ModelDocument document) {
		InternalCDOView view = (InternalCDOView) CDOUtil.getCDOObject(document.getRoot()).cdoView();
		Set<String> titles = new TreeSet<>();
		for (InternalCDOObject object : view.getObjectsList()) {
			EObject eObject = CDOUtil.getEObject(object);
			if (eObject != null && eObject.eClass() == BOOK) {
				titles.add(String.valueOf(eObject.eGet(TITLE)));
			}
		}
		return titles;
	}

	@Test
	void textIsFoundOnTheServerLoadingOnlyWhatCouldMatch() {
		share(true);
		ModelDocument reader = document();
		Diagnostic opened = reader.open(uri);
		assertTrue(opened.getSeverity() < Diagnostic.ERROR, opened.getMessage());
		Set<String> before = loaded(reader);

		FindResult found = find(reader, FindQuery.text("DUNE"));

		assertEquals(Set.of("Dune"), titles(found));
		assertEquals(List.of(QuerySearch.TEXT_NOTE), found.notes());
		Set<String> after = loaded(reader);
		after.removeAll(before);
		assertFalse(after.contains("Emma"), "loaded " + after);
		assertFalse(after.contains("Ulysses"), "loaded " + after);
	}

	@Test
	void textInLabelsAndOtherValuesIsFoundInLoadedObjects() {
		ModelDocument document = share(true);

		assertEquals(Set.of("Dune"), titles(find(document, FindQuery.text("400"))));
		assertEquals(Set.of("Dune", "Ulysses"), titles(find(document, FindQuery.text("lent"))),
				"an enumeration's display name");
	}

	@Test
	void aPasswordIsNeverFoundThoughTheServerSeesIt() {
		ModelDocument document = share(true);

		assertEquals(Set.of(), titles(find(document, FindQuery.text("secret"))));
	}

	@Test
	void conditionsRunOnTheServer() {
		ModelDocument document = share(true);

		FindResult lost = find(document, FindQuery.condition("lost"));
		assertEquals(Set.of("Emma"), titles(lost));
		assertEquals(List.of(), lost.notes(), "a boolean is checked exactly on the server");
		assertEquals(Set.of("Dune", "Ulysses"), titles(find(document, FindQuery.condition("status = lent"))));
		assertEquals(Set.of("Dune", "Emma"), titles(find(document, FindQuery.condition("no sequel"))));
		assertEquals(Set.of("Emma", "Ulysses"), titles(find(document, FindQuery.condition("lost or sequel"))));
		assertEquals(Set.of("Ulysses"), titles(find(document, FindQuery.condition("any sequel: status = lent"))));
		assertEquals(Set.of(), titles(find(document, FindQuery.condition("lost and status = lent"))));
	}

	@Test
	void whatTheServerCantCheckIsCheckedHere() {
		ModelDocument document = share(true);

		FindResult pages = find(document, FindQuery.condition("pages"));

		assertEquals(Set.of("Dune"), titles(pages));
		assertEquals(List.of(QuerySearch.PARTIAL_NOTE), pages.notes());
	}

	@Test
	void uncommittedChangesAreSearched() {
		ModelDocument document = share(true);
		EObject dune = books(document.getRoot()).get(0);
		document.getEditingDomain().getCommandStack()
				.execute(SetCommand.create(document.getEditingDomain(), dune, LOST, true));

		assertEquals(Set.of("Dune", "Emma"), titles(find(document, FindQuery.condition("lost"))));
	}

	@Test
	void aServerWithoutQueriesIsSearchedHere() {
		ModelDocument document = share(false);

		FindResult found = find(document, FindQuery.text("dune"));

		assertEquals(Set.of("Dune"), titles(found));
		assertEquals(1, found.notes().size(), found.notes().toString());
		assertTrue(found.notes().get(0).startsWith("The server couldn't run the search, so it was searched here: "),
				found.notes().get(0));
	}

	@Test
	void aSearchMatchingInCodeIsSearchedHere() {
		ModelDocument document = share(true);

		FindResult found = find(document,
				FindQuery.matching(object -> object.eClass() == BOOK && object.eGet(PAGES).equals(400)));

		assertEquals(Set.of("Dune"), titles(found));
		assertEquals(List.of(), found.notes());
	}
}
