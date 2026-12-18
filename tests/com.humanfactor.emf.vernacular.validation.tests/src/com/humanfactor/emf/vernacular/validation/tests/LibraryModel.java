/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.tests;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * A small dynamic model used by the tests:
 *
 * <pre>
 * Library (name)
 *   writers : Writer[*]  (containment)
 *   books   : Book[*]    (containment)
 * Writer (name [1])
 * Book (title [1], isbn, pages : int, author -> Writer)
 * Novel extends Book (genre)
 * </pre>
 */
public final class LibraryModel {

	public static final LibraryModel INSTANCE = new LibraryModel();

	public final EPackage ePackage;
	public final EClass library;
	public final EClass writer;
	public final EClass book;
	public final EClass novel;
	public final EAttribute libraryName;
	public final EReference libraryWriters;
	public final EReference libraryBooks;
	public final EAttribute writerName;
	public final EAttribute bookTitle;
	public final EAttribute bookIsbn;
	public final EAttribute bookPages;
	public final EReference bookAuthor;
	public final EAttribute novelGenre;

	private LibraryModel() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EcorePackage e = EcorePackage.eINSTANCE;
		ePackage = f.createEPackage();
		ePackage.setName("library");
		ePackage.setNsPrefix("library");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/library");

		library = eClass("Library");
		writer = eClass("Writer");
		book = eClass("Book");
		novel = eClass("Novel");
		novel.getESuperTypes().add(book);

		libraryName = attribute(library, "name", e.getEString(), 0);
		libraryWriters = reference(library, "writers", writer, true, -1);
		libraryBooks = reference(library, "books", book, true, -1);
		writerName = attribute(writer, "name", e.getEString(), 1);
		bookTitle = attribute(book, "title", e.getEString(), 1);
		bookIsbn = attribute(book, "isbn", e.getEString(), 0);
		bookPages = attribute(book, "pages", e.getEInt(), 0);
		bookAuthor = reference(book, "author", writer, false, 1);
		novelGenre = attribute(novel, "genre", e.getEString(), 0);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, org.eclipse.emf.ecore.EDataType type,
			int lowerBound) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		attribute.setLowerBound(lowerBound);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment,
			int upperBound) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(upperBound);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	public EObject newLibrary(String name) {
		EObject object = EcoreUtil.create(library);
		object.eSet(libraryName, name);
		return object;
	}

	public EObject newWriter(String name) {
		EObject object = EcoreUtil.create(writer);
		object.eSet(writerName, name);
		return object;
	}

	public EObject newBook(String title) {
		EObject object = EcoreUtil.create(book);
		object.eSet(bookTitle, title);
		return object;
	}

	public EObject newNovel(String title) {
		EObject object = EcoreUtil.create(novel);
		object.eSet(bookTitle, title);
		return object;
	}

	@SuppressWarnings("unchecked")
	public java.util.List<EObject> books(EObject library) {
		return (java.util.List<EObject>) library.eGet(libraryBooks);
	}

	@SuppressWarnings("unchecked")
	public java.util.List<EObject> writers(EObject library) {
		return (java.util.List<EObject>) library.eGet(libraryWriters);
	}
}
