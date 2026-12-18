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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.DiagnosticChain;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EValidator;
import org.eclipse.emf.ecore.impl.EValidatorRegistryImpl;
import org.eclipse.emf.ecore.util.Diagnostician;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Labels;
import com.humanfactor.emf.vernacular.validation.Rule;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

class VernacularValidatorTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	private static List<String> ruleIds(Diagnostic diagnostic) {
		List<String> ids = new ArrayList<>();
		for (RuleDiagnostic d : RuleDiagnostic.collect(diagnostic)) {
			ids.add(d.getRuleId());
		}
		return ids;
	}

	private static Rule<EObject> always(String id) {
		return Rule.of(id, (o, r) -> r.warning(id));
	}

	@Test
	void subclassesInheritSupertypeRulesMostGeneralFirst() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.novel, always("novel")))
				.register(ClassValidator.of(m.book, always("book")));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);

		assertEquals(List.of("book", "novel"), ruleIds(validator.validate(m.newNovel("Dune"))));
		assertEquals(List.of("book"), ruleIds(validator.validate(m.newBook("Emma"))));
	}

	@Test
	void severalValidatorsForOneClassRunInRegistrationOrder() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book, always("first")))
				.register(ClassValidator.of(m.book, always("second")));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		assertEquals(List.of("first", "second"), ruleIds(validator.validate(m.newBook("Dune"))));
	}

	@Test
	void validObjectReturnsOkInstance() {
		VernacularValidator validator = new VernacularValidator(new ValidatorRegistry());
		assertSame(Diagnostic.OK_INSTANCE, validator.validate(m.newBook("Dune")));
	}

	@Test
	void structuralChecksReportEmfMultiplicityProblems() {
		VernacularValidator validator = new VernacularValidator(new ValidatorRegistry());
		EObject untitled = m.newBook(null);
		Diagnostic result = validator.validate(untitled);
		assertEquals(Diagnostic.ERROR, result.getSeverity(), "title has lower bound 1");
		assertTrue(result.getChildren().get(0).getMessage().contains("Title"),
				"EMF's message uses Vernacular labels: " + result.getChildren().get(0).getMessage());

		validator.setStructuralChecks(false);
		assertSame(Diagnostic.OK_INSTANCE, validator.validate(untitled));
	}

	@Test
	void validateReturnsFalseOnlyForErrors() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rule.of("warn", (o, r) -> r.warning("w"))));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		assertTrue(validator.validate(m.newBook("Dune"), new BasicDiagnostic(), null));

		registry.register(ClassValidator.of(m.book, Rule.of("err", (o, r) -> r.error("e"))));
		assertFalse(validator.validate(m.newBook("Dune"), new BasicDiagnostic(), null));
	}

	@Test
	void validateTreeChecksContentsAndUsesLabels() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rules.notBlank("title", m.bookTitle)));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		validator.setLabels(new Labels() {
			@Override
			public String objectLabel(EObject object) {
				return "obj";
			}

			@Override
			public String featureLabel(EObject owner, EStructuralFeature feature) {
				return "the name of the book";
			}
		});
		EObject library = m.newLibrary("City");
		m.books(library).add(m.newBook("Dune"));
		m.books(library).add(m.newBook(" "));

		Diagnostic tree = validator.validateTree(library);
		assertEquals(Diagnostic.ERROR, tree.getSeverity());
		List<RuleDiagnostic> problems = RuleDiagnostic.collect(tree);
		assertEquals(1, problems.size());
		assertEquals("The name of the book must not be blank.".toLowerCase(),
				problems.get(0).getMessage().toLowerCase());
	}

	@Test
	void ruleFailuresAreReportedAsErrorsNotThrown() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rule.of("broken", (o, r) -> {
					throw new IllegalStateException("boom");
				}), always("after")));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);

		List<RuleDiagnostic> problems = RuleDiagnostic.collect(validator.validate(m.newBook("Dune")));
		assertEquals(2, problems.size(), "later rules still run");
		assertEquals("broken", problems.get(0).getRuleId());
		assertEquals(Diagnostic.ERROR, problems.get(0).getSeverity());
		assertTrue(problems.get(0).getMessage().contains("boom"));
	}

	@Test
	void rulesAreCreatedOnceAndListIsReadOnly() {
		AtomicInteger created = new AtomicInteger();
		ClassValidator<EObject> classValidator = new ClassValidator<>(m.book) {
			@Override
			protected void createRules(List<Rule<? super EObject>> rules) {
				created.incrementAndGet();
				rules.add(always("a"));
			}
		};
		classValidator.getRules();
		classValidator.getRules();
		assertEquals(1, created.get());
		assertThrows(UnsupportedOperationException.class, () -> classValidator.getRules().add(always("b")));
	}

	@Test
	void classValidatorRejectsObjectsOfOtherClasses() {
		ClassValidator<EObject> classValidator = ClassValidator.of(m.book, always("a"));
		assertThrows(ClassCastException.class, () -> classValidator.check(m.newWriter("x"), null));
	}

	@Test
	void reportingInvalidSeverityFails() {
		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rule.of("bad", (o, r) -> r.report(Diagnostic.CANCEL, "x", null))));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		List<RuleDiagnostic> problems = RuleDiagnostic.collect(validator.validate(m.newBook("Dune")));
		assertEquals(1, problems.size());
		assertTrue(problems.get(0).getMessage().contains("Severity must be"));
	}

	@Test
	void worksInsideEmfDiagnosticianAndKeepsGeneratedValidator() {
		AtomicInteger generatedCalls = new AtomicInteger();
		EValidator generated = new EValidator() {
			@Override
			public boolean validate(EObject eObject, DiagnosticChain diagnostics, Map<Object, Object> context) {
				return validate(eObject.eClass(), eObject, diagnostics, context);
			}

			@Override
			public boolean validate(EClass eClass, EObject eObject, DiagnosticChain diagnostics,
					Map<Object, Object> context) {
				generatedCalls.incrementAndGet();
				return true;
			}

			@Override
			public boolean validate(EDataType eDataType, Object value, DiagnosticChain diagnostics,
					Map<Object, Object> context) {
				return true;
			}
		};
		EValidator.Registry emfRegistry = new EValidatorRegistryImpl();
		emfRegistry.put(m.ePackage, generated);

		ValidatorRegistry registry = new ValidatorRegistry()
				.register(ClassValidator.of(m.book, Rules.notBlank("title", m.bookTitle)));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.register(emfRegistry, m.ePackage);
		assertSame(validator, emfRegistry.getEValidator(m.ePackage));

		EObject library = m.newLibrary("City");
		m.books(library).add(m.newBook(""));
		Diagnostic result = new Diagnostician(emfRegistry).validate(library);

		assertEquals(List.of("title"), ruleIds(result));
		assertEquals(2, generatedCalls.get(), "the generated validator still checks library and book");
	}
}
