/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.tests;

import static com.humanfactor.emf.vernacular.validation.tests.CompanyModel.list;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;
import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicy.OnDuplicate;
import com.humanfactor.emf.bindery.keys.EDocumentKeySettings;
import com.humanfactor.emf.vernacular.edit.VernacularEditingDomain;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.KeyProblem;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.validation.tests.CompanyModel;

/** Forms show that another object has the same key. */
class KeyFormTest {

	private final CompanyModel m = new CompanyModel();
	private final ReflectiveItemProviderAdapterFactory itemProviders = new ReflectiveItemProviderAdapterFactory();
	private final List<Page> pages = List.of(new Page("Employee", List.of(m.first, m.last, m.badge)));
	private final EObject ann = m.newEmployee("Ann", "Lee");
	private final EObject bo = m.newEmployee("Bo", "Ray");
	private final EObject sales = m.newDepartment("Sales", ann);
	private final EObject lab = m.newDepartment("Lab", bo);
	private final EObject company = m.create(m.company);

	KeyFormTest() {
		list(company, m.departments).addAll(List.of(sales, lab));
	}

	@AfterEach
	void tearDown() {
		itemProviders.dispose();
	}

	/** A form for a new employee of a department. */
	private InitializationForm newEmployee(EObject department, Notifier document) {
		InitializationForm form = new InitializationForm(m.create(m.employee), department, pages, itemProviders);
		form.setKeyPolicies(new EDocumentKeyPolicies(), department, m.employees, document);
		return form;
	}

	private static Field field(InitializationForm form, int index) {
		return form.getPages().get(0).fields().get(index);
	}

	private static String problem(InitializationForm form, int index) {
		KeyProblem problem = form.getKeyProblem(field(form, index));
		return problem == null ? null : problem.message();
	}

	@Test
	void aNewObjectsKeyIsCheckedAsItIsFilledIn() {
		InitializationForm form = newEmployee(sales, company);
		assertNull(problem(form, 0), "nothing filled in yet");
		field(form, 0).setText("Ann");
		assertNull(problem(form, 0), "only half of the key");
		field(form, 1).setText("Lee");
		String taken = "First 'Ann' and Last 'Lee' are already used together by another Employee.";
		assertEquals(taken, problem(form, 0));
		assertEquals(taken, problem(form, 1), "beside each field of the key");
		assertNull(problem(form, 2), "not beside the others");
		assertSame(ann, form.getKeyProblem(field(form, 0)).other());
		assertTrue(form.isComplete(), "a warning doesn't keep it from being created");
		assertNull(form.getProblem());

		assertNull(problem(newEmployee(lab, company), 0));
		field(form, 1).setText("Ray");
		assertNull(problem(form, 0));
	}

	@Test
	void onlyARejectedKeyKeepsAnObjectFromBeingCreated() {
		for (String onDuplicate : List.of("allow", "warn", "conflict", "reject")) {
			m.set(m.employees, "key.onDuplicate", onDuplicate);
			InitializationForm form = newEmployee(sales, company);
			field(form, 0).setText("Ann");
			field(form, 1).setText("Lee");
			assertEquals(onDuplicate.equals("allow"), problem(form, 0) == null, onDuplicate);
			assertEquals(!onDuplicate.equals("reject"), form.isComplete(), onDuplicate);
		}
	}

	@Test
	void aKeyOfTheWholeDocumentIsCheckedInEveryList() {
		m.set(m.employees, "key", "badge").set(m.employees, "key.scope", "document");
		bo.eSet(m.badge, "7");
		InitializationForm form = newEmployee(sales, company);
		field(form, 2).setText("7");
		assertEquals("Badge '7' is already used by another Employee.", problem(form, 2));
		field(form, 2).setText("8");
		assertNull(problem(form, 2));

		InitializationForm within = newEmployee(sales, sales);
		field(within, 2).setText("7");
		assertNull(problem(within, 2), "the document given holds only one department");
	}

	@Test
	void anExistingObjectsFormShowsATakenKey() {
		list(sales, m.employees).add(bo);
		VernacularEditingDomain domain = new VernacularEditingDomain(itemProviders, new BasicCommandStack(),
				DeletionRules.clearAll());
		ObjectForm form = new ObjectForm(bo, domain, pages, itemProviders);
		try {
			assertNull(form.getProblem(form.getField(m.first)));
			form.getField(m.last).setText("Lee");
			form.getField(m.first).setText("Ann");
			assertEquals("Ann", bo.eGet(m.first), "the value is set all the same");
			assertEquals("First 'Ann' and Last 'Lee' are already used together by another Employee.",
					form.getProblem(form.getField(m.first)));
			assertNull(form.getProblem(form.getField(m.badge)));
			form.setProblems((object, feature) -> "from validation");
			assertEquals("from validation", form.getProblem(form.getField(m.first)), "validation's comes first");
			form.setProblems(ObjectForm.Problems.NONE);
			domain.getCommandStack().undo();
			assertNull(form.getProblem(form.getField(m.first)));
		} finally {
			form.dispose();
		}
	}

	@Test
	void formsFollowTheirDomainsPolicies() {
		list(sales, m.employees).add(m.newEmployee("Ann", "Lee"));
		VernacularEditingDomain domain = new VernacularEditingDomain(itemProviders, new BasicCommandStack(),
				DeletionRules.clearAll());
		m.employees.getEKeys().clear();
		domain.getCommands().setKeyPolicies(new EDocumentKeyPolicies(null, reference -> reference == m.employees
				? new EDocumentKeySettings(List.of("last"), null, null, null, OnDuplicate.CONFLICT)
				: null), null);
		ObjectForm form = new ObjectForm(ann, domain, pages, itemProviders);
		try {
			assertNull(form.getProblem(form.getField(m.first)));
			assertEquals("Last 'Lee' is already used by another Employee.", form.getProblem(form.getField(m.last)));
		} finally {
			form.dispose();
		}
	}
}
