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
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import com.humanfactor.emf.vernacular.app.codegen.ApplicationNames;

/**
 * A small library model and its GenModel for generator tests: a Library holds
 * Writers and Books, and a Book's title must not be blank. Its code goes into
 * the workspace project named after the model, with an {@code .edit} project
 * beside it.
 */
final class LibraryGenModel {

	final EPackage ePackage;
	final EClass library;
	final EClass writer;
	final EClass book;
	final GenModel genModel;

	LibraryGenModel(String project) {
		EcoreFactory ecore = EcoreFactory.eINSTANCE;
		EcorePackage types = EcorePackage.eINSTANCE;

		ePackage = ecore.createEPackage();
		ePackage.setName("library");
		ePackage.setNsPrefix("library");
		ePackage.setNsURI("http://test.humanfactor.com/vernacular/" + project);

		// Books come first, so the root class is not simply the first class.
		book = ecore.createEClass();
		book.setName("Book");
		writer = ecore.createEClass();
		writer.setName("Writer");
		library = ecore.createEClass();
		library.setName("Library");
		ePackage.getEClassifiers().addAll(List.of(book, writer, library));

		attribute(library, "name", types.getEString());
		containment(library, "writers", writer);
		containment(library, "books", book);
		attribute(writer, "name", types.getEString());
		EAttribute title = attribute(book, "title", types.getEString());
		var notBlank = ecore.createEAnnotation();
		notBlank.setSource("http://www.humanfactor.com/vernacular/validation");
		notBlank.getDetails().put("notBlank", "true");
		title.getEAnnotations().add(notBlank);
		EReference author = ecore.createEReference();
		author.setName("author");
		author.setEType(writer);
		book.getEStructuralFeatures().add(author);

		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("*", new XMIResourceFactoryImpl());
		Resource ecoreResource = resourceSet
				.createResource(URI.createPlatformResourceURI("/" + project + "/model/library.ecore", true));
		ecoreResource.getContents().add(ePackage);

		genModel = GenModelFactory.eINSTANCE.createGenModel();
		genModel.initialize(List.of(ePackage));
		genModel.setModelName("Library");
		genModel.setModelPluginID(project);
		genModel.setModelDirectory("/" + project + "/src");
		genModel.setEditPluginID(project + ".edit");
		genModel.setEditDirectory("/" + project + ".edit/src");
		genModel.setComplianceLevel(GenJDKLevel.JDK170_LITERAL);
		genModel.setRootExtendsClass("org.eclipse.emf.ecore.impl.MinimalEObjectImpl$Container");
		genModel.setCopyrightText("Test model.");
		genModel.setUpdateClasspath(false);
		GenPackage genPackage = genModel.getGenPackages().get(0);
		genPackage.setBasePackage("test." + project.replace('.', '_'));
		genPackage.setPrefix("Library");
		// A property category, so the starter model file has wizard pages to write.
		genPackage.getGenClasses().stream().flatMap(genClass -> genClass.getGenFeatures().stream())
				.filter(genFeature -> genFeature.getEcoreFeature() == author).findFirst().orElseThrow()
				.setPropertyCategory("Attribution");
		Resource genModelResource = resourceSet
				.createResource(URI.createPlatformResourceURI("/" + project + "/model/library.genmodel", true));
		genModelResource.getContents().add(genModel);
	}

	/** Adds application settings to the GenModel. */
	LibraryGenModel configure(Map<String, String> settings) {
		GenAnnotation annotation = genModel.getGenAnnotation(ApplicationNames.SOURCE);
		if (annotation == null) {
			annotation = GenModelFactory.eINSTANCE.createGenAnnotation();
			annotation.setSource(ApplicationNames.SOURCE);
			genModel.getGenAnnotations().add(annotation);
		}
		annotation.getDetails().putAll(settings);
		return this;
	}

	/** Gives Library a feature map, {@code items}, and a list drawn from it. Call before configuring. */
	void addFeatureMap() {
		EAttribute items = attribute(library, "items", EcorePackage.Literals.EFEATURE_MAP_ENTRY);
		items.setUpperBound(-1);
		ExtendedMetaData.INSTANCE.setFeatureKind(items, ExtendedMetaData.GROUP_FEATURE);
		containment(library, "novels", book);
		EReference novels = (EReference) library.getEStructuralFeature("novels");
		novels.setVolatile(true);
		novels.setTransient(true);
		novels.setDerived(true);
		ExtendedMetaData.INSTANCE.setGroup(novels, items);
		genModel.reconcile();
	}

	GenPackage genPackage() {
		return genModel.getGenPackages().get(0);
	}

	String basePackage() {
		return genPackage().getInterfacePackageName();
	}

	private static EAttribute attribute(EClass owner, String name, EDataType type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static void containment(EClass owner, String name, EClass type) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(true);
		reference.setUpperBound(-1);
		owner.getEStructuralFeatures().add(reference);
	}
}
