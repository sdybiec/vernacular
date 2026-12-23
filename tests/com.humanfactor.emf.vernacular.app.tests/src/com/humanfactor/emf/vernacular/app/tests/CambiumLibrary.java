/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.ITreeItemContentProvider;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;

import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.file.VernacularFiles;
import com.humanfactor.emf.vernacular.model.VernacularModel;

/** Cambium's library, whose patrons are of another package: see {@code model/cambium/README.md}. */
final class CambiumLibrary {

	/** Two {@code .ecore} files. */
	static final String SEPARATE = "2.4.0";
	/** One {@code .ecore} with a nested package, and a feature map of books. */
	static final String NESTED = "2.1.5";

	private static final String MODELS = "/com.humanfactor.emf.vernacular.app.tests/model/cambium/Library/";

	final EPackage library;
	final EPackage people;
	final EClass libraryClass;
	final EClass book;
	final EClass person;
	final EReference patrons;
	private final String version;

	/** Reads the model anew, so a test's settings are its own. */
	CambiumLibrary(String version) {
		this.version = version;
		ResourceSet resourceSet = new ResourceSetImpl();
		library = (EPackage) resourceSet.getResource(uri("library.ecore"), true).getContents().get(0);
		EcoreUtil.resolveAll(resourceSet);
		libraryClass = (EClass) library.getEClassifier("Library");
		book = (EClass) library.getEClassifier("Book");
		patrons = reference("patrons");
		person = patrons.getEReferenceType();
		people = person.getEPackage();
	}

	private URI uri(String file) {
		return URI.createPlatformPluginURI(MODELS + version + "/" + file, true);
	}

	EReference reference(String name) {
		return (EReference) libraryClass.getEStructuralFeature(name);
	}

	/** Opens a copy of the library. */
	ModelDocument open(Path folder, PresentationAdapterFactory adapterFactory) throws IOException {
		Path copy = folder.resolve("gutenberg.library");
		try (InputStream in = new ResourceSetImpl().getURIConverter().createInputStream(uri("gutenberg.library"))) {
			Files.copy(in, copy);
		}
		ModelDocument document = new ModelDocument(libraryClass, adapterFactory, DeletionRules.fromAnnotations());
		Diagnostic opened = document.open(URI.createFileURI(copy.toString()));
		assertTrue(opened.getSeverity() < Diagnostic.ERROR, opened.toString());
		return document;
	}

	/** A model file for a package, with the settings given as its content. */
	static VernacularModel file(EPackage ePackage, String settings) {
		Resource resource = VernacularFiles.newResourceSet().createResource(URI.createURI("test.vernacular"));
		String xml = "<vernacular:VernacularModel xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
				+ " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
				+ " xmlns:vernacular=\"http://www.humanfactor.com/vernacular/file/1.0\" packageURI=\""
				+ VernacularFiles.packageURI(ePackage) + "\" modelVersion=\"" + VernacularFiles.modelVersion(ePackage)
				+ "\">" + settings + "</vernacular:VernacularModel>";
		try {
			resource.load(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), null);
		} catch (IOException e) {
			throw new IllegalArgumentException(e);
		}
		return (VernacularModel) resource.getContents().get(0);
	}

	static PresentationAdapterFactory presentation(Presentation presentation) {
		return new PresentationAdapterFactory(new ReflectiveItemProviderAdapterFactory(), presentation);
	}

	/** An object's or a node's children in the navigator. */
	static List<?> children(PresentationAdapterFactory adapterFactory, Object object) {
		return List.copyOf(tree(adapterFactory, object).getChildren(object));
	}

	static Object parent(PresentationAdapterFactory adapterFactory, Object object) {
		return tree(adapterFactory, object).getParent(object);
	}

	private static ITreeItemContentProvider tree(PresentationAdapterFactory adapterFactory, Object object) {
		return (ITreeItemContentProvider) adapterFactory.adapt(object, ITreeItemContentProvider.class);
	}

	@SuppressWarnings("unchecked")
	static List<EObject> values(EObject object, EReference reference) {
		return (List<EObject>) object.eGet(reference);
	}

	static List<String> texts(PresentationAdapterFactory adapterFactory, Collection<?> objects) {
		return objects.stream().map(object -> adapterFactory.getText(object)).toList();
	}
}
