/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.examples.library;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.vernacular.app.ModelDocument;
import org.vernacular.app.ModelEvolution;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.PresentationAdapterFactory;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.validation.ModelRules;
import org.vernacular.validation.VernacularValidator;

/**
 * The example's model and its one document.
 * <p>
 * The model is {@code model/versions/2.0.0/library.ecore}, used without
 * generated code: its annotations give the labels, navigator tabs, table
 * columns, wizards, deletion rules and validation rules, and EMF's reflective
 * item providers do the rest.
 */
public final class Library {

	/** The model's file extension. */
	public static final String EXTENSION = "library";

	/** The nsURI of the model's first version. */
	public static final String VERSION_1 = "http://www.vernacular.org/library/1.0.0";

	/** The nsURI of the model's current version, which Librarian saves. */
	public static final String VERSION_2 = "http://www.vernacular.org/library/2.0.0";

	/**
	 * The model's versions: in 2.0.0 a writer's {@code fullName} became
	 * {@code name} and a book's {@code pageCount} became {@code pages}. Libraries
	 * saved with 1.0.0 open upgraded.
	 */
	public static final ModelEvolution EVOLUTION = evolve();

	/** The model's current package. */
	public static final EPackage PACKAGE = EVOLUTION.getCurrentPackage();

	public static final EClass LIBRARY = (EClass) PACKAGE.getEClassifier("Library");
	public static final EClass WRITER = (EClass) PACKAGE.getEClassifier("Writer");
	public static final EClass BOOK = (EClass) PACKAGE.getEClassifier("Book");
	public static final EReference LIBRARY_WRITERS = (EReference) LIBRARY.getEStructuralFeature("writers");
	public static final EReference LIBRARY_BOOKS = (EReference) LIBRARY.getEStructuralFeature("books");

	private static ModelDocument document;

	private Library() {
	}

	private static ModelEvolution evolve() {
		ModelEvolution evolution = ModelEvolution
				.builder(URI.createPlatformPluginURI("/org.vernacular.examples.library/model/versions/", true), "library")
				.versions("1.0.0", "2.0.0")
				.migrator(ModelEvolution.renaming(VERSION_1, VERSION_2, "Writer/fullName:name", "Book/pageCount:pages"))
				.build();
		evolution.register();
		return evolution;
	}

	/** The application's document, shared by the navigator, editors and actions. */
	public static synchronized ModelDocument getDocument() {
		if (document == null) {
			PresentationAdapterFactory adapterFactory = new PresentationAdapterFactory(
					new ReflectiveItemProviderAdapterFactory(), Presentation.fromAnnotations());
			document = new ModelDocument(LIBRARY, adapterFactory, DeletionRules.fromAnnotations());
			document.enableValidation(new VernacularValidator(ModelRules.registry(PACKAGE)));
		}
		return document;
	}
}
