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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;

/**
 * Many-valued features on forms: which forms show them, and how a field
 * reads, checks and sets their values. The browser's values test checks the
 * same on the same club.
 */
class ManyValuedFormTest {

	private static final EcoreFactory ECORE = EcoreFactory.eINSTANCE;

	private EClass club;
	private EClass person;
	private EClass team;
	private EEnum day;
	private EReference people;
	private EReference members;
	private EAttribute days;
	private EAttribute scores;
	private EAttribute size;
	private EObject ann;
	private EObject bob;
	private EObject cy;
	private EObject reds;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private BasicCommandStack stack;
	private AdapterFactoryEditingDomain domain;
	private ObjectForm form;

	@BeforeEach
	void setUp() {
		EPackage ePackage = ECORE.createEPackage();
		ePackage.setName("club");
		ePackage.setNsURI("http://example.org/club-many");
		ePackage.setNsPrefix("club");
		club = eClass(ePackage, "Club");
		person = eClass(ePackage, "Person");
		team = eClass(ePackage, "Team");
		day = ECORE.createEEnum();
		day.setName("Day");
		day.getELiterals().add(literal("MONDAY", 0));
		day.getELiterals().add(literal("FRIDAY", 4));
		ePackage.getEClassifiers().add(day);
		attribute(club, "name", EcorePackage.Literals.ESTRING, 0, 1);
		people = reference(club, "people", person, true, 0, -1);
		reference(club, "teams", team, true, 0, -1);
		attribute(person, "name", EcorePackage.Literals.ESTRING, 0, 1);
		attribute(team, "name", EcorePackage.Literals.ESTRING, 0, 1);
		members = reference(team, "members", person, false, 1, 3);
		days = attribute(team, "days", day, 0, -1);
		scores = attribute(team, "scores", EcorePackage.Literals.EINT, 0, -1);
		scores.setUnique(false);
		size = attribute(team, "size", EcorePackage.Literals.EINT, 0, 1);
		size.setChangeable(false);
		size.setDerived(true);
		size.setTransient(true);
		size.setVolatile(true);

		EObject root = EcoreUtil.create(club);
		ann = named(person, "Ann");
		bob = named(person, "Bob");
		cy = named(person, "Cy");
		list(root, people).addAll(List.of(ann, bob, cy));
		reds = named(team, "Reds");
		list(root, club.getEStructuralFeature("teams")).add(reds);
		list(reds, members).add(ann);

		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty().label(person, "{name}"));
		stack = new BasicCommandStack();
		Map<Resource, Boolean> readOnly = new HashMap<>();
		domain = new AdapterFactoryEditingDomain(factory, stack, readOnly);
		Resource resource = new ResourceImpl(URI.createURI("memory:/club.xmi"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(root);
	}

	@AfterEach
	void tearDown() {
		if (form != null) {
			form.dispose();
		}
		factory.dispose();
		itemProviders.dispose();
	}

	@Test
	void formsShowManyValuedFeaturesThatCanBeChangedAndWizardsFillInSingleValuesOnly() {
		assertTrue(Initialization.inForms(members));
		assertTrue(Initialization.inForms(days));
		assertFalse(Initialization.inForms(size), "computed");
		assertFalse(Initialization.inForms(people), "a containment");
		Initialization initialization = Initialization.empty();
		assertEquals(List.of("name", "members", "days", "scores"),
				initialization.getFormPages(reds, factory).stream()
						.flatMap(page -> page.features().stream().map(EStructuralFeature::getName)).toList());
		assertEquals(List.of(), initialization.getPages(reds, factory), "a wizard fills in no many-valued feature");
		initialization.form(team, "members, name");
		assertEquals(List.of(new Page("Team", List.of(members, team.getEStructuralFeature("name")))),
				initialization.getFormPages(reds, factory));
		assertEquals("Wizard \"members\" for Team: 'members' cannot be filled in: only changeable, single-valued"
				+ " attributes and references can",
				assertThrows(IllegalArgumentException.class, () -> Initialization.parse("members", team)).getMessage());
		assertEquals("Form \"people\" for Club: 'people' cannot be shown on a form: only attributes and"
				+ " non-containment references can",
				assertThrows(IllegalArgumentException.class,
						() -> Initialization.empty().form(club, "people").getFormPages(EcoreUtil.create(club), factory))
						.getMessage());
	}

	@Test
	void aFormCanNameAComputedFeatureWhichIsShownButNotEditedAndAWizardCannot() {
		size.setLowerBound(1);
		Initialization initialization = Initialization.empty().form(team, "name, size");
		form = ObjectForm.of(reds, domain, initialization, factory);
		Field field = form.getField(size);
		assertTrue(field.isShown());
		assertFalse(field.isEditable());
		assertFalse(field.isRequired(), "nobody can fill it in");
		assertFalse(field.isMissing());
		assertThrows(IllegalArgumentException.class, () -> Initialization.parse("size", team));
	}

	@Test
	void aManyValuedFieldShowsItsValuesOffersChoicesWithoutAnEmptyOneAndIsMissingBelowItsLowerBound() {
		form = ObjectForm.of(reds, domain, Initialization.empty(), factory);
		Field field = form.getField(members);
		assertTrue(field.isMany());
		assertTrue(field.choosesValues());
		assertEquals(List.of(ann), field.getValues());
		assertEquals("Ann", field.getText());
		assertEquals(List.of(ann, bob, cy), field.getChoices(), "no empty choice for a many-valued field");
		assertFalse(field.isMissing());
		Field dayField = form.getField(days);
		assertTrue(dayField.choosesValues());
		assertEquals(List.of("MONDAY", "FRIDAY"), dayField.getChoices().stream().map(dayField::getText).toList());
		assertFalse(form.getField(scores).choosesValues());
		assertFalse(form.getField(team.getEStructuralFeature("name")).isMany());
		field.setValues(List.of());
		assertTrue(field.isMissing(), "fewer members than the lower bound");
	}

	@Test
	void settingValuesIsOneUndoableChangeAndSettingTheSameValuesChangesNothing() {
		form = ObjectForm.of(reds, domain, Initialization.empty(), factory);
		Field field = form.getField(members);
		field.setValues(List.of(cy, ann, bob));
		assertNull(field.getError());
		assertEquals("Cy, Ann, Bob", field.getText());
		assertTrue(stack.canUndo());
		stack.undo();
		assertEquals(List.of(ann), field.getValues());
		assertFalse(stack.canUndo(), "the values were set by one command");
		field.setValues(List.of(ann));
		assertFalse(stack.canUndo(), "the same values set nothing");
		Field scoreField = form.getField(scores);
		scoreField.setValues(List.of(3, 3, 1));
		assertEquals("3, 3, 1", scoreField.getText(), "a non-unique feature keeps repeated values");
		assertThrows(IllegalStateException.class,
				() -> form.getField(team.getEStructuralFeature("name")).setValues(List.of("x")));
	}

	private static EClass eClass(EPackage ePackage, String name) {
		EClass eClass = ECORE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EEnumLiteral literal(String name, int value) {
		EEnumLiteral literal = ECORE.createEEnumLiteral();
		literal.setName(name);
		literal.setValue(value);
		return literal;
	}

	private static EAttribute attribute(EClass owner, String name, EClassifier type, int lower, int upper) {
		EAttribute attribute = ECORE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		attribute.setLowerBound(lower);
		attribute.setUpperBound(upper);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EReference reference(EClass owner, String name, EClass type, boolean containment, int lower,
			int upper) {
		EReference reference = ECORE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setContainment(containment);
		reference.setLowerBound(lower);
		reference.setUpperBound(upper);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	private static EObject named(EClass eClass, String name) {
		EObject object = EcoreUtil.create(eClass);
		object.eSet(eClass.getEStructuralFeature("name"), name);
		return object;
	}

	@SuppressWarnings("unchecked")
	private static EList<EObject> list(EObject owner, EStructuralFeature feature) {
		return (EList<EObject>) owner.eGet(feature);
	}
}
