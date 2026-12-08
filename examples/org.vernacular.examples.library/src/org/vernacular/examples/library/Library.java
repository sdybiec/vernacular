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
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.vernacular.app.ModelDocument;
import org.vernacular.edit.Presentation;
import org.vernacular.edit.PresentationAdapterFactory;
import org.vernacular.edit.delete.DeletionRules;
import org.vernacular.validation.ModelRules;
import org.vernacular.validation.VernacularValidator;

/**
 * The example's model and its one document.
 * <p>
 * The model is {@code model/library.ecore}, used without generated code: its
 * annotations give the labels, navigator tabs, table columns, wizards,
 * deletion rules and validation rules, and EMF's reflective item providers do the rest.
 */
public final class Library {

	/** The model's file extension. */
	public static final String EXTENSION = "library";

	/** The model's package, read from the bundle and registered. */
	public static final EPackage PACKAGE = load();

	public static final EClass LIBRARY = (EClass) PACKAGE.getEClassifier("Library");
	public static final EClass WRITER = (EClass) PACKAGE.getEClassifier("Writer");
	public static final EClass BOOK = (EClass) PACKAGE.getEClassifier("Book");
	public static final EReference LIBRARY_WRITERS = (EReference) LIBRARY.getEStructuralFeature("writers");
	public static final EReference LIBRARY_BOOKS = (EReference) LIBRARY.getEStructuralFeature("books");

	private static ModelDocument document;

	private Library() {
	}

	private static EPackage load() {
		ResourceSet resources = new ResourceSetImpl();
		resources.getResourceFactoryRegistry().getExtensionToFactoryMap().put("ecore", new EcoreResourceFactoryImpl());
		Resource resource = resources.getResource(
				URI.createPlatformPluginURI("/org.vernacular.examples.library/model/library.ecore", true), true);
		EPackage ePackage = (EPackage) resource.getContents().get(0);
		EPackage.Registry.INSTANCE.put(ePackage.getNsURI(), ePackage);
		return ePackage;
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
