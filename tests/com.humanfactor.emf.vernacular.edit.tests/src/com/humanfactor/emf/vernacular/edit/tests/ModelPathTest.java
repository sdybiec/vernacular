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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.BasicSettingDelegate;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatureNotifier;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * Paths, and {@code ^} in particular, on a model where a person can be in an
 * organization, a department or a box:
 *
 * <pre>
 * Named (name), abstract
 * Org extends Named: depts : Dept[*], people : Person[*] (containment)
 * Dept extends Named (title): depts : Dept[*], people : Person[*] (containment)
 * Box (code): people : Person[*] (containment)
 * Person (first, deptName derived from "^(Dept).name")
 * </pre>
 */
class ModelPathTest {

	private final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
	private final EClass named = eClass("Named");
	private final EClass org = eClass("Org");
	private final EClass dept = eClass("Dept");
	private final EClass box = eClass("Box");
	private final EClass person = eClass("Person");
	private final EAttribute name = attribute(named, "name");
	private final EAttribute first = attribute(person, "first");
	private final EReference orgDepts = containment(org, "depts", dept);
	private final EReference orgPeople = containment(org, "people", person);
	private final EReference deptDepts = containment(dept, "depts", dept);
	private final EReference deptPeople = containment(dept, "people", person);
	private final EAttribute deptName = attribute(person, "deptName");

	ModelPathTest() {
		ePackage.setName("org");
		ePackage.setNsURI("test:org");
		attribute(dept, "title");
		attribute(box, "code");
		containment(box, "people", person);
		named.setAbstract(true);
		org.getESuperTypes().add(named);
		dept.getESuperTypes().add(named);
		deptName.setDerived(true);
		deptName.setTransient(true);
		deptName.setVolatile(true);
		deptName.setChangeable(false);
		((EStructuralFeature.Internal) deptName).setSettingDelegate(new BasicSettingDelegate.Stateless(deptName) {
			@Override
			protected Object get(InternalEObject owner, boolean resolve, boolean coreType) {
				EObject container = owner.eContainer();
				return container != null && dept.isInstance(container) ? container.eGet(name) : null;
			}

			@Override
			protected boolean isSet(InternalEObject owner) {
				return false;
			}
		});
	}

	@Test
	void readsContainerSteps() {
		assertEquals("^(Dept).name", ModelPath.parse(person, "^(Dept).name").toString());
		assertEquals("^.name", ModelPath.parse(dept, " ^ . name ").toString(), "Org and Dept both have Named's name");
		assertEquals("^*.name", ModelPath.parse(dept, "^*.name").toString(), "Dept, and Org and Dept above it");
		assertEquals("^(Dept)*.title", ModelPath.parse(person, "^(Dept)*.title").toString());
		assertEquals("^.^.name", ModelPath.parse(person, "^.^.name").toString(),
				"above a person is an org, a dept or a box, and only a dept is contained, by an org or a dept");
		assertEquals("^", ModelPath.parse(person, "^").toString(), "the container itself");
		assertEquals("[first, ^(Box).code]", ModelPath.parseList(person, "first, ^(Box).code").toString());
	}

	@Test
	void readsContainersOfAClassContainedAsItsSubclasses() {
		assertEquals("^.name", ModelPath.parse(named, "^.name").toString(), "a Named that is contained is a Dept");
		assertEquals("^(Org).name", ModelPath.parse(named, "^(Org).name").toString());
		EClass manager = eClass("Manager");
		manager.getESuperTypes().add(person);
		EClass board = eClass("Board");
		containment(board, "managers", manager);
		attribute(board, "title");
		assertEquals("^(Board).title", ModelPath.parse(person, "^(Board).title").toString(),
				"a person in a board is a manager");
		assertThrows(IllegalArgumentException.class, () -> ModelPath.parse(person, "^(Shelf).name"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { //
			"Org|^.name|Org is never contained, so '^' reaches nothing", //
			"Person|^.name|(Org, Dept, Box) don't all have the same feature 'name'; name the one you mean, as in ^(Org).name", //
			"Person|^*.name|don't all have the same feature 'name'", //
			"Person|^(Shelf).name|no Shelf can contain Person; what can is Org, Dept, Box", //
			"Person|^(Dept.name|'^(Dept' should be '^' or '^(Class)'", //
			"Person|^(Box).name|Box has no feature 'name'", //
			"Person|first.length|'first' is not a reference to an object, so '.length' cannot follow it", //
			"Person|first*|'first*' repeats a reference", //
			"Person|^.|a step is empty" })
	void rejectsMistakesWithAClearMessage(String className, String path, String problem) {
		EClass eClass = (EClass) ePackage.getEClassifier(className);
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> ModelPath.parse(eClass, path));
		assertTrue(e.getMessage().contains(problem), e.getMessage());
	}

	@Test
	void namesThePathInAList() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> ModelPath.parseList(person, "first, ^.name"));
		assertTrue(e.getMessage().startsWith("In '^.name', "), e.getMessage());
	}

	@Test
	void followsContainers() {
		EObject acme = named(org, "Acme");
		EObject sales = named(dept, "Sales");
		EObject east = named(dept, "East");
		EObject ann = person("Ann");
		EObject bob = person("Bob");
		list(acme, orgDepts).add(sales);
		list(sales, deptDepts).add(east);
		list(east, deptPeople).add(ann);
		list(acme, orgPeople).add(bob);

		assertEquals(List.of("East"), ModelPath.parse(person, "^(Dept).name").reach(ann));
		assertEquals(List.of(), ModelPath.parse(person, "^(Dept).name").reach(bob), "Bob is in the org");
		assertEquals(List.of("Acme"), ModelPath.parse(person, "^(Org).name").reach(bob));
		assertEquals(List.of("East", "Sales", "Acme"), ModelPath.parse(dept, "^*.name").reach(east));
		assertEquals(List.of("East", "Sales"), ModelPath.parse(person, "^(Dept)*.name").reach(ann),
				"only the departments above Ann");
		assertEquals(List.of(sales), ModelPath.parse(dept, "^").reach(east));
		assertEquals(List.of(), ModelPath.parse(dept, "^").reach(named(dept, "Loose")), "no container");
		assertEquals(List.of("Ann"), ModelPath.parse(org, "depts.depts.people.first").reach(acme));
	}

	@Test
	void labelsShowTheContainer() {
		EObject east = named(dept, "East");
		EObject ann = person("Ann");
		list(east, deptPeople).add(ann);
		LabelTemplate template = LabelTemplate.compile("{first}[ of {^(Dept).name}]", person);
		assertEquals("Ann of East", template.render(ann, String::valueOf));
		EcoreUtil.remove(ann);
		assertEquals("Ann", template.render(ann, String::valueOf));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> LabelTemplate.compile("{^(Dept)*.name}", person));
		assertTrue(e.getMessage().contains("'^(Dept)*' is followed any number of times"), e.getMessage());
		e = assertThrows(IllegalArgumentException.class, () -> LabelTemplate.compile("{^.name}", person));
		assertTrue(e.getMessage().startsWith("Label template \"{^.name}\" for Person: "), e.getMessage());
	}

	@Test
	void derivedFeaturesFollowTheirContainer() {
		ResourceSet resourceSet = new ResourceSetImpl();
		Resource resource = new ResourceImpl(URI.createURI("test:org"));
		resourceSet.getResources().add(resource);
		EObject acme = named(org, "Acme");
		EObject sales = named(dept, "Sales");
		EObject east = named(dept, "East");
		EObject ann = person("Ann");
		list(acme, orgDepts).addAll(List.of(sales, east));
		list(sales, deptPeople).add(ann);
		resource.getContents().add(acme);
		DerivedFeatureNotifier notifier = DerivedFeatures.empty().dependsOn(deptName, "^(Dept).name")
				.attach(resourceSet);
		List<String> heard = new ArrayList<>();
		ann.eAdapters().add(new AdapterImpl() {
			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getFeature() == deptName) {
					heard.add(notification.getOldValue() + " -> " + notification.getNewValue());
				}
			}
		});
		try {
			sales.eSet(name, "Sales and Service");
			assertEquals(List.of("Sales -> Sales and Service"), heard);

			// Moved, Ann follows her new department, and no longer the old one.
			list(east, deptPeople).add(ann);
			heard.clear();
			sales.eSet(name, "Sales");
			east.eSet(name, "East Coast");
			assertEquals(List.of("East -> East Coast"), heard);
		} finally {
			notifier.detach();
		}
	}

	private EClass eClass(String className) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(className);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String featureName) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(featureName);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference containment(EClass owner, String featureName, EClass type) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(featureName);
		reference.setEType(type);
		reference.setContainment(true);
		reference.setUpperBound(-1);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	private EObject named(EClass eClass, String value) {
		EObject object = EcoreUtil.create(eClass);
		object.eSet(name, value);
		return object;
	}

	private EObject person(String value) {
		EObject object = EcoreUtil.create(person);
		object.eSet(first, value);
		return object;
	}

	@SuppressWarnings("unchecked")
	private static EList<EObject> list(EObject owner, EReference reference) {
		return (EList<EObject>) owner.eGet(reference);
	}
}
