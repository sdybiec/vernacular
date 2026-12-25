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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.codegen.ecore.genmodel.GenClass;
import org.eclipse.emf.ecore.EClass;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import com.humanfactor.emf.vernacular.validation.codegen.RuleSpec;
import com.humanfactor.emf.vernacular.validation.codegen.ValidationAnnotations;

class ValidationAnnotationsTest {

	@Test
	void readsEachKindOfRule() {
		ShelfModel model = ShelfModel.annotated("annotations");
		List<RuleSpec> book = ValidationAnnotations.rules(genClass(model, model.book));
		assertEquals(List.of("shelf.Book.title.notBlank", "shelf.Book.isbn.pattern", "shelf.Book.pages.range",
				"shelf.Book.identified"), book.stream().map(RuleSpec::getRuleId).toList());
		assertEquals(List.of("createTitleNotBlankRule", "createIsbnPatternRule", "createPagesRangeRule",
				"createIdentifiedConditionRule"), book.stream().map(RuleSpec::getMethodName).toList());
		assertEquals(List.of("shelf.Shelf.books.unique"),
				ValidationAnnotations.rules(genClass(model, model.shelf)).stream().map(RuleSpec::getRuleId).toList());
	}

	@Test
	void inheritedFeaturesBelongToTheSupertype() {
		ShelfModel model = ShelfModel.annotated("annotations");
		assertEquals(List.of("shelf.Novel.genre.notBlank", "shelf.Novel.placed"),
				ValidationAnnotations.rules(genClass(model, model.novel)).stream().map(RuleSpec::getRuleId).toList());
	}

	@Test
	void unannotatedClassesHaveNoRules() {
		ShelfModel model = ShelfModel.plain("annotations");
		ValidationAnnotations.Result result = ValidationAnnotations.read(genClass(model, model.book));
		assertTrue(result.rules().isEmpty());
		assertTrue(result.problems().isEmpty());
	}

	static List<Arguments> mistakes() {
		return List.of(
				Arguments.of("title", Map.of("notBlank", "yes"), "Book.title: notBlank must be true or false, not 'yes'."),
				Arguments.of("title", Map.of("severity", "fatal", "notBlank", "true"),
						"Book.title: severity must be error, warning or info, not 'fatal'."),
				Arguments.of("title", Map.of("pattern", "("), "Book.title: pattern is not a valid regular expression"),
				Arguments.of("title", Map.of("min", "1"), "Book.title: min and max apply only to numeric attributes."),
				Arguments.of("pages", Map.of("min", "ten"), "Book.pages: min and max must be numbers."),
				Arguments.of("pages", Map.of("min", "10", "max", "1"), "Book.pages: min 10 is greater than max 1."),
				Arguments.of("title", Map.of("uniqueBy", "name"),
						"Book.title: uniqueBy applies only to many-valued references."),
				Arguments.of("title", Map.of("colour", "red"), "Book.title: unknown validation key 'colour'."));
	}

	@ParameterizedTest
	@MethodSource("mistakes")
	void reportsMistakes(String feature, Map<String, String> details, String expected) {
		ShelfModel model = ShelfModel.plain("annotations");
		model.annotate(model.book, feature, details);
		model.genModel.reconcile();
		ValidationAnnotations.Result result = ValidationAnnotations.read(genClass(model, model.book));
		assertEquals(1, result.problems().size(), result.problems()::toString);
		assertTrue(result.problems().get(0).startsWith(expected), result.problems().get(0));
		assertTrue(result.rules().isEmpty(), result.rules()::toString);
	}

	@Test
	void uniqueByMustNameAnAttributeOfTheTarget() {
		ShelfModel model = ShelfModel.plain("annotations");
		model.annotate(model.shelf, "books", Map.of("uniqueBy", "author"));
		model.genModel.reconcile();
		assertEquals(List.of("Shelf.books: uniqueBy must name a single-valued attribute of Book, not 'author'."),
				ValidationAnnotations.read(genClass(model, model.shelf)).problems());
	}

	@Test
	void uniqueByMayNameAnInheritedAttribute() {
		ShelfModel model = ShelfModel.plain("annotations");
		var novels = org.eclipse.emf.ecore.EcoreFactory.eINSTANCE.createEReference();
		novels.setName("novels");
		novels.setEType(model.novel);
		novels.setContainment(true);
		novels.setUpperBound(-1);
		model.shelf.getEStructuralFeatures().add(novels);
		model.annotate(model.shelf, "novels", Map.of("uniqueBy", "title"));
		model.genModel.reconcile();
		ValidationAnnotations.Result result = ValidationAnnotations.read(genClass(model, model.shelf));
		assertEquals(List.of(), result.problems());
		assertEquals(List.of("shelf.Shelf.novels.unique"), result.rules().stream().map(RuleSpec::getRuleId).toList());
	}

	@Test
	void eachConditionHasAMethodOfItsOwn() {
		ShelfModel model = ShelfModel.plain("annotations");
		model.annotate(model.book, "known", "title", "message", "Name it.");
		model.annotate(model.book, "Known", "isbn", "message", "Number it.");
		model.annotate(model.book, "area²", "pages", "message", "Count its pages.");
		model.genModel.reconcile();
		ValidationAnnotations.Result result = ValidationAnnotations.read(genClass(model, model.book));
		assertEquals(List.of(), result.problems());
		assertEquals(List.of("shelf.Book.known", "shelf.Book.Known", "shelf.Book.area²"),
				result.rules().stream().map(RuleSpec::getRuleId).toList());
		assertEquals(List.of("createKnownConditionRule", "createKnownConditionRule2", "createArea_ConditionRule"),
				result.rules().stream().map(RuleSpec::getMethodName).toList());
	}

	@Test
	void aConditionWithAMistakeIsLeftOut() {
		ShelfModel model = ShelfModel.annotated("annotations");
		model.annotate(model.book, "written", "author", "message", "Choose who wrote it.");
		ValidationAnnotations.Result result = ValidationAnnotations.read(genClass(model, model.book));
		assertEquals(1, result.problems().size(), result.problems()::toString);
		assertTrue(result.problems().get(0).startsWith("Book.written: "), result.problems().get(0));
		assertEquals(4, result.rules().size());
	}

	private static GenClass genClass(ShelfModel model, EClass eClass) {
		return model.genPackage().getGenClasses().stream().filter(g -> g.getEcoreClass() == eClass).findFirst()
				.orElseThrow();
	}
}
