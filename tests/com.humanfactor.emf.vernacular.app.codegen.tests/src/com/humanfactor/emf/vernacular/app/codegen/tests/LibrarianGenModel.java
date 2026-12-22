/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.codegen.tests;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.codegen.ecore.genmodel.GenAnnotation;
import org.eclipse.emf.codegen.ecore.genmodel.GenJDKLevel;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenModelFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationNames;

/**
 * A GenModel for Librarian's own current model, the {@code .ecore} in
 * {@code examples/com.humanfactor.emf.vernacular.examples.library/model/versions}, with EMF's
 * defaults: what a developer gets from "New EMF Generator Model" on that file.
 */
final class LibrarianGenModel {

	/** The model version the application check generates from. */
	static final String VERSION = "2.0.0";

	final EPackage ePackage;
	final GenModel genModel;

	LibrarianGenModel(String project) {
		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("*", new XMIResourceFactoryImpl());
		Resource source = resourceSet.getResource(URI.createFileURI(CodegenBundle.librarianDirectory()
				.resolve("model/versions/" + VERSION + "/library.ecore").toAbsolutePath().toString()), true);
		ePackage = (EPackage) source.getContents().get(0);
		// Where the model plug-in keeps it, as in a workspace.
		source.setURI(URI.createPlatformResourceURI("/" + project + "/model/library.ecore", true));

		genModel = GenModelFactory.eINSTANCE.createGenModel();
		genModel.initialize(List.of(ePackage));
		genModel.setModelName("Library");
		genModel.setModelPluginID(project);
		genModel.setModelDirectory("/" + project + "/src");
		genModel.setEditPluginID(project + ".edit");
		genModel.setEditDirectory("/" + project + ".edit/src");
		genModel.setComplianceLevel(GenJDKLevel.JDK170_LITERAL);
		genModel.setRootExtendsClass("org.eclipse.emf.ecore.impl.MinimalEObjectImpl$Container");
		genModel.setCopyrightText("Librarian's model, generated for the application check.");
		genModel.setUpdateClasspath(false);
		GenPackage genPackage = genModel.getGenPackages().get(0);
		genPackage.setBasePackage("com.humanfactor.emf.vernacular.examples.generated");
		genPackage.setPrefix("Library");
		Resource genModelResource = resourceSet
				.createResource(URI.createPlatformResourceURI("/" + project + "/model/library.genmodel", true));
		genModelResource.getContents().add(genModel);
	}

	/** Sets the GenModel's application settings, as {@link LibraryGenModel#configure} does. */
	LibrarianGenModel configure(Map<String, String> settings) {
		GenAnnotation annotation = genModel.getGenAnnotation(ApplicationNames.SOURCE);
		if (annotation == null) {
			annotation = GenModelFactory.eINSTANCE.createGenAnnotation();
			annotation.setSource(ApplicationNames.SOURCE);
			genModel.getGenAnnotations().add(annotation);
		}
		annotation.getDetails().putAll(settings);
		return this;
	}

	String basePackage() {
		return genModel.getGenPackages().get(0).getInterfacePackageName();
	}
}
