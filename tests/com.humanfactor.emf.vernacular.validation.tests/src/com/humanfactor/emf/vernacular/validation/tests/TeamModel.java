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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.ecore.EAnnotation;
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
import org.eclipse.emf.ecore.util.BasicSettingDelegate;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * A dynamic model with derived features that compute their values, for tests
 * of derived-feature notifications:
 *
 * <pre>
 * Team (name)
 *   members : Person[*] (containment)
 *   folders : Folder[*] (containment)
 *   size      : int, derived from "members"
 *   totalAge  : int, derived from "members.age"
 * Person (first, last, age, buddy : Person, friends : Person[*], scores : int[1..3])
 *   fullName  : String, derived from "first, last"
 *   greeting  : String, derived from "fullName"
 *   buddyName : String, derived from "buddy.fullName"
 *   initials  : String, derived, with no dependencies declared
 * Folder (name, parent : Folder)
 *   path      : String, derived from "parent*.name"
 * </pre>
 *
 * The dependencies are {@code dependsOn} annotations of source
 * {@link #MODEL}.
 */
public final class TeamModel {

	/** The domain annotations' source. */
	public static final String MODEL = "http://www.humanfactor.com/vernacular/model";

	public static final TeamModel INSTANCE = new TeamModel();

	public final EPackage ePackage;
	public final EClass team;
	public final EClass person;
	public final EClass folder;
	public final EAttribute teamName;
	public final EReference teamMembers;
	public final EReference teamFolders;
	public final EAttribute teamSize;
	public final EAttribute teamTotalAge;
	public final EAttribute personFirst;
	public final EAttribute personLast;
	public final EAttribute personAge;
	public final EReference personBuddy;
	public final EReference personFriends;
	public final EAttribute personScores;
	public final EAttribute personFullName;
	public final EAttribute personGreeting;
	public final EAttribute personBuddyName;
	public final EAttribute personInitials;
	public final EAttribute folderName;
	public final EReference folderParent;
	public final EAttribute folderPath;

	private TeamModel() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		EcorePackage e = EcorePackage.eINSTANCE;
		ePackage = f.createEPackage();
		ePackage.setName("team");
		ePackage.setNsPrefix("team");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/team");

		team = eClass("Team");
		person = eClass("Person");
		folder = eClass("Folder");

		teamName = attribute(team, "name", e.getEString());
		teamMembers = reference(team, "members", person, true, -1);
		teamFolders = reference(team, "folders", folder, true, -1);
		teamSize = derived(team, "size", e.getEInt(), "members");
		teamTotalAge = derived(team, "totalAge", e.getEInt(), "members.age");
		personFirst = attribute(person, "first", e.getEString());
		personLast = attribute(person, "last", e.getEString());
		personAge = attribute(person, "age", e.getEInt());
		personBuddy = reference(person, "buddy", person, false, 1);
		personFriends = reference(person, "friends", person, false, -1);
		personScores = attribute(person, "scores", e.getEInt());
		personScores.setLowerBound(1);
		personScores.setUpperBound(3);
		personFullName = derived(person, "fullName", e.getEString(), "first, last");
		personGreeting = derived(person, "greeting", e.getEString(), "fullName");
		personBuddyName = derived(person, "buddyName", e.getEString(), "buddy.fullName");
		personInitials = derived(person, "initials", e.getEString(), null);
		folderName = attribute(folder, "name", e.getEString());
		folderParent = reference(folder, "parent", folder, false, 1);
		folderPath = derived(folder, "path", e.getEString(), "parent*.name");

		// Each getter computes its value, as generated code would.
		compute(teamSize, team -> members(team).size());
		compute(teamTotalAge, team -> members(team).stream().mapToInt(p -> (Integer) p.eGet(personAge)).sum());
		compute(personFullName, p -> p.eGet(personFirst) + " " + p.eGet(personLast));
		compute(personGreeting, p -> "Hello, " + p.eGet(personFullName));
		compute(personBuddyName,
				p -> p.eGet(personBuddy) instanceof EObject buddy ? (String) buddy.eGet(personFullName) : null);
		compute(personInitials, p -> initial(p.eGet(personFirst)) + initial(p.eGet(personLast)));
		compute(folderPath, folder -> {
			List<String> names = new ArrayList<>();
			for (EObject current = folder; current != null; current = (EObject) current.eGet(folderParent)) {
				names.add(0, String.valueOf(current.eGet(folderName)));
			}
			return String.join("/", names);
		});
	}

	public EObject newTeam(String name) {
		EObject object = EcoreUtil.create(team);
		object.eSet(teamName, name);
		return object;
	}

	public EObject newPerson(String first, String last, int age) {
		EObject object = EcoreUtil.create(person);
		object.eSet(personFirst, first);
		object.eSet(personLast, last);
		object.eSet(personAge, age);
		return object;
	}

	public EObject newFolder(String name, EObject parent) {
		EObject object = EcoreUtil.create(folder);
		object.eSet(folderName, name);
		object.eSet(folderParent, parent);
		return object;
	}

	@SuppressWarnings("unchecked")
	public List<EObject> members(EObject team) {
		return (List<EObject>) team.eGet(teamMembers);
	}

	@SuppressWarnings("unchecked")
	public List<EObject> folders(EObject team) {
		return (List<EObject>) team.eGet(teamFolders);
	}

	private static String initial(Object name) {
		return name instanceof String text && !text.isEmpty() ? text.substring(0, 1) : "";
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EAttribute derived(EClass owner, String name, EClassifier type, String dependsOn) {
		EAttribute attribute = attribute(owner, name, type);
		attribute.setDerived(true);
		attribute.setVolatile(true);
		attribute.setTransient(true);
		attribute.setChangeable(false);
		if (dependsOn != null) {
			EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(MODEL);
			annotation.getDetails().put("dependsOn", dependsOn);
			attribute.getEAnnotations().add(annotation);
		}
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment,
			int upperBound) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setUpperBound(upperBound);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	private static void compute(EStructuralFeature feature, Function<EObject, Object> getter) {
		((EStructuralFeature.Internal) feature).setSettingDelegate(new BasicSettingDelegate.Stateless(feature) {
			@Override
			protected Object get(InternalEObject owner, boolean resolve, boolean coreType) {
				return getter.apply(owner);
			}

			@Override
			protected boolean isSet(InternalEObject owner) {
				return false;
			}
		});
	}
}
