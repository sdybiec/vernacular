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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.eclipse.emf.ecore.EClassifier;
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
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatureNotifier;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;

/** Derived values computed by a {@link Behavior}, for dynamic and generated models. */
class BehaviorTest {

	private EPackage ePackage;
	private EClass person;
	private EAttribute first;
	private EAttribute last;
	private EAttribute fullName;
	private EAttribute age;
	private EClass team;
	private EReference members;
	private EAttribute size;
	private EReference adults;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		ePackage = f.createEPackage();
		ePackage.setName("crew");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/behavior/" + System.nanoTime());
		person = eClass("Person");
		first = attribute(person, "first", EcorePackage.Literals.ESTRING, false);
		last = attribute(person, "last", EcorePackage.Literals.ESTRING, false);
		age = attribute(person, "age", EcorePackage.Literals.EINT, false);
		fullName = attribute(person, "fullName", EcorePackage.Literals.ESTRING, true);
		team = eClass("Team");
		members = f.createEReference();
		members.setName("members");
		members.setEType(person);
		members.setContainment(true);
		members.setUpperBound(-1);
		team.getEStructuralFeatures().add(members);
		size = attribute(team, "size", EcorePackage.Literals.EINT, true);
		adults = f.createEReference();
		adults.setName("adults");
		adults.setEType(person);
		adults.setUpperBound(-1);
		derived(adults);
		team.getEStructuralFeatures().add(adults);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, EClassifier type, boolean derived) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		if (derived) {
			derived(attribute);
		}
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static void derived(EStructuralFeature feature) {
		feature.setDerived(true);
		feature.setTransient(true);
		feature.setVolatile(true);
		feature.setChangeable(false);
	}

	private EObject newPerson(String firstName, String lastName, int years) {
		EObject p = EcoreUtil.create(person);
		p.eSet(first, firstName);
		p.eSet(last, lastName);
		p.eSet(age, years);
		return p;
	}

	@SuppressWarnings("unchecked")
	private List<EObject> members(EObject t) {
		return (List<EObject>) t.eGet(members);
	}

	private Behavior crew() {
		return Behavior.create()
				.derived(fullName, p -> p.eGet(first) + " " + p.eGet(last), "first, last")
				.derived(size, t -> members(t).size(), "members")
				.derived(adults, t -> members(t).stream().filter(p -> (Integer) p.eGet(age) >= 18).toList(),
						"members.age");
	}

	@Test
	void computesDerivedValuesInADynamicModel() {
		assertEquals(List.of(), crew().install(ePackage), "nothing to report");
		EObject t = EcoreUtil.create(team);
		EObject ann = newPerson("Ann", "Lee", 30);
		EObject kim = newPerson("Kim", "Day", 12);
		members(t).addAll(List.of(ann, kim));
		assertEquals("Ann Lee", ann.eGet(fullName));
		assertEquals(2, t.eGet(size));
		Object grownUps = t.eGet(adults);
		assertEquals(List.of(ann), grownUps);
		assertTrue(grownUps instanceof EList<?>, "a multi-valued feature gives an EList");
		assertThrows(UnsupportedOperationException.class, () -> ((EList<?>) grownUps).clear(), "unmodifiable");
		assertTrue(ann.eIsSet(fullName));
		members(t).clear();
		assertFalse(t.eIsSet(adults), "an empty list is not set");
		assertEquals(0, t.eGet(size));
	}

	@Test
	void theirPathsNotifyChanges() {
		Behavior behavior = crew();
		behavior.install(ePackage);
		assertEquals("[first, last]", behavior.getDependencies(fullName).toString());
		DerivedFeatures watched = DerivedFeatures.empty().including(behavior);
		assertEquals("[first, last]", watched.getDependencies(fullName).toString());
		assertEquals("[first]", DerivedFeatures.empty().dependsOn(fullName, "first").including(behavior)
				.getDependencies(fullName).toString(), "code set on the dependencies comes first");
		assertTrue(watched.declaresAny(ePackage));

		ResourceSet resourceSet = new ResourceSetImpl();
		Resource resource = new ResourceImpl(URI.createURI("test:crew"));
		resourceSet.getResources().add(resource);
		EObject t = EcoreUtil.create(team);
		EObject ann = newPerson("Ann", "Lee", 30);
		members(t).add(ann);
		resource.getContents().add(t);
		DerivedFeatureNotifier notifier = watched.attach(resourceSet);
		try {
			List<String> changes = new ArrayList<>();
			AdapterImpl recorder = new AdapterImpl() {
				@Override
				public void notifyChanged(Notification n) {
					if (n.getFeature() instanceof EStructuralFeature feature && feature.isDerived()) {
						changes.add(feature.getName() + ": " + n.getOldValue() + " -> " + n.getNewValue());
					}
				}
			};
			ann.eAdapters().add(recorder);
			t.eAdapters().add(recorder);
			ann.eSet(first, "Amy");
			assertEquals(List.of("fullName: Ann Lee -> Amy Lee"), changes);
			changes.clear();
			members(t).add(newPerson("Bo", "Ng", 40));
			assertTrue(changes.contains("size: 1 -> 2"), changes.toString());
		} finally {
			notifier.detach();
		}
	}

	@Test
	void refusesFeaturesThatAreNotDerivedAndMalformedPaths() {
		Behavior behavior = Behavior.create();
		assertThrows(IllegalArgumentException.class, () -> behavior.derived(first, p -> "x"));
		assertThrows(IllegalArgumentException.class, () -> behavior.derived(fullName, p -> "x", "nickname"));
		assertThrows(IllegalArgumentException.class, () -> behavior.compute(EcoreUtil.create(person), fullName),
				"nothing registered");
	}

	@Test
	void theLastInstalledBehaviorComputesAFeature() {
		crew().install(ePackage);
		Behavior.create().derived(fullName, p -> p.eGet(last) + ", " + p.eGet(first)).install(ePackage);
		assertEquals("Lee, Ann", newPerson("Ann", "Lee", 30).eGet(fullName));
	}

	@Test
	void aGeneratedFeatureUsesItOnlyWhereItsEcoreDeclaresTheDelegate() {
		person.setInstanceClassName("org.example.crew.Person");
		team.setInstanceClassName("org.example.crew.Team");
		List<String> problems = crew().install(ePackage);
		assertEquals(3, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("Person.fullName is computed by its generated code"), problems.get(0));

		EcoreUtil.setSettingDelegates(ePackage, List.of(Behavior.DELEGATE_URI));
		EcoreUtil.setAnnotation(fullName, Behavior.DELEGATE_URI, "computed", "true");
		problems = crew().install(ePackage);
		assertEquals(2, problems.size(), "only the features that declare it are computed: " + problems);
		EStructuralFeature.Internal.SettingDelegate delegate = ((EStructuralFeature.Internal) fullName)
				.getSettingDelegate();
		person.setInstanceClassName(null);
		InternalEObject ann = (InternalEObject) newPerson("Ann", "Lee", 30);
		assertEquals("Ann Lee", delegate.dynamicGet(ann, null, -1, true, false),
				"EMF's registry gives the generated getter this delegate");
	}
}
