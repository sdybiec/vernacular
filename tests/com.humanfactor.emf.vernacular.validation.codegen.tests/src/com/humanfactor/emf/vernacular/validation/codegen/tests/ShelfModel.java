/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.codegen.tests;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.codegen.ecore.genmodel.GenJDKLevel;
import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenModelFactory;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import com.humanfactor.emf.vernacular.validation.codegen.ValidationAnnotations;

/**
 * Builds a small annotated Ecore model and its GenModel for generator tests:
 * a Shelf holds Books, and a Novel is a Book.
 */
final class ShelfModel {

	final EPackage ePackage;
	final EClass shelf;
	final EClass book;
	final EClass novel;
	final GenModel genModel;

	private ShelfModel(String project) {
		EcoreFactory ecore = EcoreFactory.eINSTANCE;
		EcorePackage types = EcorePackage.eINSTANCE;

		ePackage = ecore.createEPackage();
		ePackage.setName("shelf");
		ePackage.setNsPrefix("shelf");
		ePackage.setNsURI("http://test.humanfactor.com/vernacular/" + project);

		shelf = ecore.createEClass();
		shelf.setName("Shelf");
		book = ecore.createEClass();
		book.setName("Book");
		novel = ecore.createEClass();
		novel.setName("Novel");
		novel.getESuperTypes().add(book);
		ePackage.getEClassifiers().addAll(List.of(shelf, book, novel));

		attribute(shelf, "label", types.getEString());
		EReference books = ecore.createEReference();
		books.setName("books");
		books.setEType(book);
		books.setContainment(true);
		books.setUpperBound(-1);
		shelf.getEStructuralFeatures().add(books);

		attribute(book, "title", types.getEString());
		attribute(book, "isbn", types.getEString());
		attribute(book, "pages", types.getEInt());
		attribute(novel, "genre", types.getEString());

		ResourceSet resourceSet = new ResourceSetImpl();
		resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("*",
				new XMIResourceFactoryImpl());
		Resource ecoreResource = resourceSet
				.createResource(URI.createPlatformResourceURI("/" + project + "/model/shelf.ecore", true));
		ecoreResource.getContents().add(ePackage);

		genModel = GenModelFactory.eINSTANCE.createGenModel();
		genModel.initialize(List.of(ePackage));
		genModel.setModelName("Shelf");
		genModel.setModelPluginID(project);
		genModel.setModelDirectory("/" + project + "/src");
		genModel.setComplianceLevel(GenJDKLevel.JDK170_LITERAL);
		genModel.setRootExtendsClass("org.eclipse.emf.ecore.impl.MinimalEObjectImpl$Container");
		genModel.setCopyrightText("Test model.");
		genModel.setUpdateClasspath(false);
		GenPackage genPackage = genModel.getGenPackages().get(0);
		genPackage.setBasePackage("test." + project.replace('.', '_'));
		genPackage.setPrefix("Shelf");
		Resource genModelResource = resourceSet
				.createResource(URI.createPlatformResourceURI("/" + project + "/model/shelf.genmodel", true));
		genModelResource.getContents().add(genModel);
	}

	/** A model with no validation annotations. */
	static ShelfModel plain(String project) {
		return new ShelfModel(project);
	}

	/** A model with one rule of each kind. */
	static ShelfModel annotated(String project) {
		ShelfModel model = new ShelfModel(project);
		model.annotate(model.book, "title", Map.of("notBlank", "true"));
		model.annotate(model.book, "isbn", Map.of("pattern", "\\d{3}-\\d{10}", "severity", "warning",
				"message", "{0} must look like 978-0123456789"));
		model.annotate(model.book, "pages", Map.of("min", "1", "max", "5000"));
		model.annotate(model.shelf, "books", Map.of("uniqueBy", "title"));
		model.annotate(model.novel, "genre", Map.of("notBlank", "true", "severity", "info"));
		model.annotate(model.book, "identified", "title or isbn", "message", "Give {0} a title or an ISBN.");
		model.annotate(model.novel, "placed", "genre or ^(Shelf).label", "message",
				"Say what \"kind\" of novel {0} is, or label its shelf.", "severity", "warning", "feature", "title");
		model.genModel.reconcile();
		return model;
	}

	void annotate(EClass eClass, String feature, Map<String, String> details) {
		EStructuralFeature structuralFeature = eClass.getEStructuralFeature(feature);
		annotation(structuralFeature).getDetails().putAll(details);
	}

	/** Declares a condition on a class, with settings as pairs, such as {@code "severity", "warning"}. */
	void annotate(EClass eClass, String rule, String condition, String... settings) {
		var details = annotation(eClass).getDetails();
		details.put(rule, condition);
		for (int i = 0; i < settings.length; i += 2) {
			details.put(rule + "." + settings[i], settings[i + 1]);
		}
	}

	private static EAnnotation annotation(EModelElement element) {
		EAnnotation annotation = element.getEAnnotation(ValidationAnnotations.SOURCE);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(ValidationAnnotations.SOURCE);
			element.getEAnnotations().add(annotation);
		}
		return annotation;
	}

	GenPackage genPackage() {
		return genModel.getGenPackages().get(0);
	}

	String basePackage() {
		return genPackage().getInterfacePackageName();
	}

	private static void attribute(EClass owner, String name, org.eclipse.emf.ecore.EDataType type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
	}
}
