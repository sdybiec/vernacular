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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ModelRules;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

class ModelRulesTest {

	private final EcoreFactory f = EcoreFactory.eINSTANCE;
	private final EPackage ePackage = f.createEPackage();
	private final EClass shelf = eClass("Shelf");
	private final EClass book = eClass("Book");
	private final EClass novel = eClass("Novel");
	private final EAttribute title = attribute(book, "title", EcorePackage.Literals.ESTRING);
	private final EAttribute isbn = attribute(book, "isbn", EcorePackage.Literals.ESTRING);
	private final EAttribute pages = attribute(book, "pages", EcorePackage.Literals.EINT);
	private final EReference books = f.createEReference();

	ModelRulesTest() {
		ePackage.setName("shelves");
		ePackage.setNsPrefix("shelves");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/modelRules");
		novel.getESuperTypes().add(book);
		books.setName("books");
		books.setEType(book);
		books.setContainment(true);
		books.setUpperBound(-1);
		shelf.getEStructuralFeatures().add(books);
	}

	private EClass eClass(String name) {
		EClass eClass = f.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private EAttribute attribute(EClass owner, String name, org.eclipse.emf.ecore.EDataType type) {
		EAttribute attribute = f.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private void annotate(EStructuralFeature feature, Map<String, String> details) {
		var annotation = f.createEAnnotation();
		annotation.setSource(ModelRules.SOURCE);
		annotation.getDetails().putAll(details);
		feature.getEAnnotations().add(annotation);
	}

	private void annotateAll() {
		annotate(title, Map.of("notBlank", "true"));
		annotate(isbn, Map.of("pattern", "\\d{13}", "severity", "warning"));
		annotate(pages, Map.of("min", "1", "max", "5000", "message", "{0} out of range: {1}"));
		annotate(books, Map.of("uniqueBy", "title"));
	}

	private EObject book(EClass eClass, String bookTitle, String bookIsbn, int bookPages) {
		EObject object = EcoreUtil.create(eClass);
		object.eSet(title, bookTitle);
		object.eSet(isbn, bookIsbn);
		object.eSet(pages, bookPages);
		return object;
	}

	private static List<String> messages(Diagnostic diagnostic) {
		return diagnostic.getChildren().stream().map(Diagnostic::getMessage).sorted().toList();
	}

	@Test
	void readsTheDeclaredRules() {
		annotateAll();
		ModelRules.Result result = ModelRules.read(book);
		assertEquals(List.of(), result.problems());
		assertEquals(List.of("shelves.Book.title.notBlank", "shelves.Book.isbn.pattern", "shelves.Book.pages.range"),
				result.rules().stream().map(ModelRules.Declared::ruleId).toList());
		assertEquals(Diagnostic.WARNING, result.rules().get(1).severity());
		assertEquals(List.of(), ModelRules.read(novel).rules(), "only a class's own features");
	}

	@Test
	void validatesWithoutGeneratedCode() {
		annotateAll();
		VernacularValidator validator = new VernacularValidator(ModelRules.registry(ePackage));
		assertEquals(Diagnostic.OK, validator.validate(book(book, "Dune", "9780441013593", 412)).getSeverity());

		Diagnostic diagnostic = validator.validate(book(novel, " ", "0441", 9000));
		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals(3, diagnostic.getChildren().size(), messages(diagnostic).toString());
		assertTrue(messages(diagnostic).contains("Title must not be blank."), messages(diagnostic).toString());
		assertTrue(messages(diagnostic).stream().anyMatch(m -> m.startsWith("Pages out of range: 9")),
				"the model's own message");

		EObject shelfObject = EcoreUtil.create(shelf);
		@SuppressWarnings("unchecked")
		List<EObject> list = (List<EObject>) shelfObject.eGet(books);
		list.add(book(book, "Dune", "9780441013593", 412));
		list.add(book(book, "Dune", "9780441013594", 412));
		assertEquals(Diagnostic.ERROR, validator.validate(shelfObject).getSeverity());
	}

	@Test
	void mistakesAreAllReported() {
		annotate(title, Map.of("notBlank", "yes", "colour", "red"));
		annotate(isbn, Map.of("min", "1"));
		annotate(books, Map.of("uniqueBy", "author"));
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ModelRules.registry(ePackage));
		assertTrue(e.getMessage().contains("Book.title: unknown validation key 'colour'"), e.getMessage());
		assertTrue(e.getMessage().contains("Book.title: notBlank must be true or false, not 'yes'."));
		assertTrue(e.getMessage().contains("Book.isbn: min and max apply only to numeric attributes."));
		assertTrue(e.getMessage().contains("Shelf.books: uniqueBy must name a single-valued attribute of Book"));
	}
}
