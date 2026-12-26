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

import java.util.List;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com.humanfactor.emf.bindery.keys.EDocumentKeyPolicies;

/**
 * A model with keys, made afresh for each test so it can change them:
 *
 * <pre>
 * Company
 *   departments : Department[*] (containment)
 *   team        : Employee[*], eKeys badge
 * Department (name)
 *   employees   : Employee[*] (containment), eKeys first and last
 * Employee (first, last, badge)
 * </pre>
 */
public final class CompanyModel {

	public final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
	public final EClass company = eClass("Company");
	public final EClass department = eClass("Department");
	public final EClass employee = eClass("Employee");
	public final EAttribute departmentName = attribute(department, "name");
	public final EAttribute first = attribute(employee, "first");
	public final EAttribute last = attribute(employee, "last");
	public final EAttribute badge = attribute(employee, "badge");
	public final EReference departments = reference(company, "departments", department, true);
	public final EReference team = reference(company, "team", employee, false);
	public final EReference employees = reference(department, "employees", employee, true);

	public CompanyModel() {
		ePackage.setName("company");
		ePackage.setNsPrefix("company");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/company");
		employees.getEKeys().addAll(List.of(first, last));
		team.getEKeys().add(badge);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(-1);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	/** Adds a key setting to a reference, such as {@code key.onDuplicate}. */
	public CompanyModel set(EReference reference, String detail, String value) {
		EAnnotation annotation = reference.getEAnnotation(EDocumentKeyPolicies.ANNOTATION);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(EDocumentKeyPolicies.ANNOTATION);
			reference.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(detail, value);
		return this;
	}

	public EObject create(EClass eClass) {
		return EcoreUtil.create(eClass);
	}

	public EObject newDepartment(String name, EObject... staff) {
		EObject object = create(department);
		object.eSet(departmentName, name);
		list(object, employees).addAll(List.of(staff));
		return object;
	}

	public EObject newEmployee(String firstName, String lastName) {
		EObject object = create(employee);
		object.eSet(first, firstName);
		object.eSet(last, lastName);
		return object;
	}

	@SuppressWarnings("unchecked")
	public static List<EObject> list(EObject owner, EStructuralFeature feature) {
		return (List<EObject>) owner.eGet(feature);
	}
}
