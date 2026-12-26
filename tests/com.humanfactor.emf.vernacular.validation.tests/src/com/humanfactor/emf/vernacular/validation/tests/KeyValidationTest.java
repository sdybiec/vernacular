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

import static com.humanfactor.emf.vernacular.validation.tests.CompanyModel.list;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EObjectValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.RuleDiagnostic;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;

/** Keys are validated by their policy, in place of EMF's own check of {@code eKeys}. */
class KeyValidationTest {

	private final CompanyModel m = new CompanyModel();
	private final ValidatorRegistry registry = new ValidatorRegistry();
	private final VernacularValidator validator = new VernacularValidator(registry);

	private static List<String> messages(Diagnostic diagnostic) {
		return diagnostic.getChildren().stream().map(Diagnostic::getMessage).toList();
	}

	private EObject twoAnns() {
		return m.newDepartment("Sales", m.newEmployee("Ann", "Lee"), m.newEmployee("Bo", "Lee"),
				m.newEmployee("Ann", "Lee"));
	}

	private ValidationTracker tracker() {
		ValidationTracker tracker = new ValidationTracker(validator::validate);
		tracker.setModelCheck(validator::checkModel);
		tracker.setPaths(validator::getPaths);
		tracker.setComparedAcross(validator::comparesAcrossDocument);
		return tracker;
	}

	@Test
	void aDuplicateIsOneWarningInPlaceOfEmfsError() {
		EObject sales = twoAnns();
		assertFalse(EObjectValidator.INSTANCE.validate_EveryKeyUnique(sales, null, null), "EMF reports it");

		Diagnostic result = validator.validate(sales);
		assertEquals(List.of("Employees: 'Ann, Lee' is used 2 times; it should be unique."), messages(result));
		RuleDiagnostic problem = RuleDiagnostic.collect(result).get(0);
		assertEquals(Diagnostic.WARNING, problem.getSeverity());
		assertEquals("company.Department.employees.key", problem.getRuleId());
		assertSame(sales, problem.getObject());
		assertSame(m.employees, problem.getFeature());
		assertTrue(validator.validate(sales, null, null), "a warning is still valid, though EMF stops at its error");
	}

	@Test
	void emptyKeysAreNoDuplicates() {
		EObject sales = m.newDepartment("Sales", m.create(m.employee), m.create(m.employee));
		assertFalse(EObjectValidator.INSTANCE.validate_EveryKeyUnique(sales, null, null), "EMF counts them");
		assertSame(Diagnostic.OK_INSTANCE, validator.validate(sales));
	}

	@ParameterizedTest
	@CsvSource({ "allow,0", "warn,2", "conflict,4", "reject,4" })
	void thePolicySaysHowSevereItIs(String onDuplicate, int severity) {
		m.set(m.employees, "key.onDuplicate", onDuplicate);
		EObject sales = twoAnns();
		assertEquals(severity, validator.validate(sales).getSeverity());
		assertEquals(severity < Diagnostic.ERROR, validator.validate(sales, null, null));
		assertEquals(severity, validator.validateTree(sales).getSeverity());
	}

	@Test
	void anAnnotationIsEnoughToHaveAKey() {
		m.set(m.departments, "key", "name").set(m.departments, "key.compare", "ignoreCase");
		EObject company = m.create(m.company);
		list(company, m.departments).addAll(List.of(m.newDepartment("Sales"), m.newDepartment("SALES")));
		assertEquals(List.of("Departments: 'Sales' is used 2 times; it should be unique."),
				messages(validator.validate(company)));
	}

	@Test
	void keysAreOffWithStructuralChecks() {
		m.set(m.employees, "key.onDuplicate", "reject").set(m.team, "key.scope", "document");
		validator.setStructuralChecks(false);
		assertSame(Diagnostic.OK_INSTANCE, validator.validate(twoAnns()));
		assertTrue(validator.getPaths(m.company).isEmpty());
		assertFalse(validator.comparesAcrossDocument(m.company));
	}

	@Test
	void aGeneratedValidatorsKeyProblemIsReplacedAndItsOthersKept() {
		validator.setGeneratedValidator(m.ePackage, new EObjectValidator() {
			@Override
			public boolean validate(org.eclipse.emf.ecore.EClass eClass, EObject object,
					org.eclipse.emf.common.util.DiagnosticChain chain, Map<Object, Object> context) {
				boolean valid = validate_EveryDefaultConstraint(object, chain, context);
				if (object.eGet(m.departmentName) == null) {
					chain.add(new org.eclipse.emf.common.util.BasicDiagnostic(Diagnostic.ERROR, "company", 1, "unnamed",
							new Object[] { object }));
					return false;
				}
				return valid;
			}
		});
		EObject sales = twoAnns();
		assertEquals(1, validator.validate(sales).getChildren().size());
		assertTrue(validator.validate(sales, null, null));
		sales.eUnset(m.departmentName);
		assertEquals(List.of("unnamed", "Employees: 'Ann, Lee' is used 2 times; it should be unique."),
				messages(validator.validate(sales)));
		assertFalse(validator.validate(sales, null, null));
	}

	@Test
	void uniqueByTakesThePlaceOfThePolicysProblem() {
		m.set(m.departments, "key", "name").set(m.departments, "key.compare", "ignoreCase");
		registry.register(ClassValidator.of(m.company,
				Rules.uniqueBy("names", m.departments, m.departmentName, Diagnostic.ERROR, "Two are called {1}.")
						.reading(List.of())));
		EObject company = m.create(m.company);
		list(company, m.departments).addAll(List.of(m.newDepartment("Sales"), m.newDepartment("Sales")));
		assertEquals(List.of("Two are called Sales."), messages(validator.validate(company)));

		list(company, m.departments).get(1).eSet(m.departmentName, "SALES");
		assertEquals(List.of("Departments: 'Sales' is used 2 times; it should be unique."),
				messages(validator.validate(company)), "the rule doesn't find what only the policy counts as the same");
	}

	@Test
	void aRuleAboutAnotherKeyIsBesideThePolicys() {
		registry.register(ClassValidator.of(m.department,
				Rules.uniqueBy("last", m.employees, m.last, Diagnostic.ERROR, null)));
		assertEquals(2, validator.validate(twoAnns()).getChildren().size());
	}

	@Test
	void theTrackerFollowsKeysThatChange() {
		EObject ann = m.newEmployee("Ann", "Lee");
		EObject bo = m.newEmployee("Bo", "Lee");
		EObject sales = m.newDepartment("Sales", ann, bo);
		EObject company = m.create(m.company);
		list(company, m.departments).add(sales);
		list(company, m.team).addAll(List.of(ann, bo));
		ValidationTracker tracker = tracker();
		tracker.track(company);
		assertEquals(Diagnostic.OK, tracker.getSeverity(company));

		bo.eSet(m.first, "Ann");
		assertEquals(1, tracker.getDiagnostic(sales).getChildren().size());
		bo.eSet(m.first, "Bo");
		assertEquals(Diagnostic.OK, tracker.getSeverity(company));

		// Not the container's list: found through the path to the key.
		ann.eSet(m.badge, "7");
		bo.eSet(m.badge, "7");
		assertEquals(List.of("Team: '7' is used 2 times; it should be unique."), messages(tracker.getDiagnostic(company)));
		ann.eSet(m.badge, "8");
		assertEquals(Diagnostic.OK, tracker.getSeverity(company));
	}

	@Test
	void aKeyOfTheWholeDocumentIsAProblemOfEachObject() {
		m.set(m.employees, "key", "badge").set(m.employees, "key.scope", "document")
				.set(m.employees, "key.onDuplicate", "conflict");
		EObject ann = m.newEmployee("Ann", "Lee");
		EObject bo = m.newEmployee("Bo", "Ray");
		ann.eSet(m.badge, "7");
		bo.eSet(m.badge, "7");
		EObject company = m.create(m.company);
		list(company, m.departments).addAll(List.of(m.newDepartment("Sales", ann), m.newDepartment("Lab", bo)));

		List<RuleDiagnostic> problems = RuleDiagnostic.collect(validator.validateTree(company));
		assertEquals(List.of(ann, bo), problems.stream().map(RuleDiagnostic::getObject).toList());
		assertEquals("Badge '7' is also used by Employee.", problems.get(0).getMessage());
		assertSame(m.badge, problems.get(0).getFeature());
		assertEquals(Diagnostic.ERROR, problems.get(0).getSeverity());
		assertTrue(validator.checkModel(list(company, m.departments).get(0)).isEmpty(),
				"without a document, only what is under the object given");
	}

	@Test
	void changesUnderOneRootAreCheckedAgainstTheOthers() {
		m.set(m.employees, "key", "badge").set(m.employees, "key.scope", "document");
		ResourceSet resources = new ResourceSetImpl();
		Resource one = new ResourceImpl(URI.createURI("one"));
		Resource two = new ResourceImpl(URI.createURI("two"));
		resources.getResources().addAll(List.of(one, two));
		EObject ann = m.newEmployee("Ann", "Lee");
		EObject bo = m.newEmployee("Bo", "Ray");
		ann.eSet(m.badge, "7");
		one.getContents().add(m.newDepartment("Sales", ann));
		two.getContents().add(m.newDepartment("Lab", bo));
		validator.setDocument(resources);
		ValidationTracker tracker = tracker();
		tracker.track(resources);

		bo.eSet(m.badge, "7");
		assertEquals(Diagnostic.WARNING, tracker.getSeverity(ann), "the other root's object too");
		assertEquals(1, tracker.getDiagnostic(ann).getChildren().size());
		assertEquals(1, tracker.getDiagnostic(bo).getChildren().size());
		bo.eSet(m.badge, "8");
		assertEquals(Diagnostic.OK, tracker.getSeverity(ann));
		assertEquals(Diagnostic.OK, tracker.getSeverity(bo));
	}

	@Test
	void anApplicationsSettingsCanTightenAKey() {
		validator.setKeyPolicies(new EDocumentKeyPolicies(null,
				reference -> reference == m.employees ? EDocumentKeySettings.onDuplicate(OnDuplicate.REJECT) : null));
		assertEquals(Diagnostic.ERROR, validator.validate(twoAnns()).getSeverity());
	}
}
