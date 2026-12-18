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

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;
import com.humanfactor.emf.vernacular.edit.behavior.OperationArguments;
import com.humanfactor.emf.vernacular.edit.behavior.OperationArguments.Argument;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;

/** Operations implemented by a {@link Behavior}, and run as object actions. */
class OperationsTest {

	private EPackage ePackage;
	private EClass person;
	private EAttribute name;
	private EAttribute age;
	private EAttribute level;
	private EEnum levels;
	private EClass team;
	private EReference members;
	private EOperation rename;
	private EOperation birthday;
	private EOperation promote;
	private EOperation join;
	private EOperation renameAll;
	private AdapterFactoryEditingDomain domain;
	private EObject crew;
	private EObject ann;

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		ePackage = f.createEPackage();
		ePackage.setName("crew");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/operations/" + System.nanoTime());
		levels = f.createEEnum();
		levels.setName("Level");
		for (String literal : List.of("Junior", "Senior")) {
			EEnumLiteral l = f.createEEnumLiteral();
			l.setName(literal);
			l.setValue(levels.getELiterals().size());
			levels.getELiterals().add(l);
		}
		ePackage.getEClassifiers().add(levels);
		person = eClass("Person");
		name = attribute(person, "name", EcorePackage.Literals.ESTRING);
		age = attribute(person, "age", EcorePackage.Literals.EINT);
		level = attribute(person, "level", levels);
		team = eClass("Team");
		members = f.createEReference();
		members.setName("members");
		members.setEType(person);
		members.setContainment(true);
		members.setUpperBound(-1);
		team.getEStructuralFeatures().add(members);
		rename = operation(person, "rename", null, parameter("newName", EcorePackage.Literals.ESTRING, 1));
		birthday = operation(person, "celebrateBirthday", EcorePackage.Literals.EINT);
		promote = operation(person, "promote", null, parameter("to", levels, 1),
				parameter("years", EcorePackage.Literals.EINT, 0), parameter("announce", EcorePackage.Literals.EBOOLEAN, 0));
		join = operation(person, "join", null, parameter("team", team, 0));
		EParameter names = parameter("names", EcorePackage.Literals.ESTRING, 0);
		names.setUpperBound(-1);
		renameAll = operation(team, "renameAll", null, names);

		domain = new AdapterFactoryEditingDomain(new ReflectiveItemProviderAdapterFactory(), new BasicCommandStack());
		Resource resource = new ResourceImpl(URI.createURI("test:crew"));
		domain.getResourceSet().getResources().add(resource);
		crew = EcoreUtil.create(team);
		ann = EcoreUtil.create(person);
		ann.eSet(name, "Ann");
		ann.eSet(age, 30);
		members(crew).add(ann);
		resource.getContents().add(crew);
	}

	private EClass eClass(String className) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(className);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String attributeName, EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(attributeName);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static EParameter parameter(String parameterName, EClassifier type, int lowerBound) {
		EParameter parameter = EcoreFactory.eINSTANCE.createEParameter();
		parameter.setName(parameterName);
		parameter.setEType(type);
		parameter.setLowerBound(lowerBound);
		return parameter;
	}

	private static EOperation operation(EClass owner, String operationName, EClassifier type, EParameter... parameters) {
		EOperation operation = EcoreFactory.eINSTANCE.createEOperation();
		operation.setName(operationName);
		operation.setEType(type);
		operation.getEParameters().addAll(List.of(parameters));
		owner.getEOperations().add(operation);
		return operation;
	}

	@SuppressWarnings("unchecked")
	private List<EObject> members(EObject t) {
		return (List<EObject>) t.eGet(members);
	}

	private Behavior crewBehavior() {
		return Behavior.create()
				.operation(rename, (p, args) -> {
					p.eSet(name, args.get(0));
					return null;
				})
				.operation(birthday, (p, args) -> {
					p.eSet(age, (Integer) p.eGet(age) + 1);
					return p.eGet(age);
				})
				.operation(promote, (p, args) -> {
					p.eSet(level, args.get(0));
					return null;
				})
				.operation(join, (p, args) -> {
					members((EObject) args.get(0)).add(p);
					return null;
				})
				.operation(renameAll, (t, args) -> null);
	}

	@Test
	void eInvokeRunsTheFunctionInADynamicModel() throws Exception {
		assertEquals(List.of(), crewBehavior().install(ePackage));
		assertEquals(31, ann.eInvoke(birthday, ECollections.emptyEList()));
		ann.eInvoke(rename, ECollections.asEList("Anne"));
		assertEquals("Anne", ann.eGet(name));
		assertEquals(List.of(rename, birthday, promote, join, renameAll), crewBehavior().getOperations());

		Behavior.create().operation(birthday, (p, args) -> {
			throw new IllegalStateException("too old");
		}).install(ePackage);
		InvocationTargetException failed = assertThrows(InvocationTargetException.class,
				() -> ann.eInvoke(birthday, ECollections.emptyEList()));
		assertEquals("too old", failed.getCause().getMessage(), "the function's exception is the cause");
	}

	@Test
	void aGeneratedOperationUsesItOnlyWhereItsEcoreDeclaresTheDelegate() throws Exception {
		person.setInstanceClassName("org.example.crew.Person");
		team.setInstanceClassName("org.example.crew.Team");
		List<String> problems = crewBehavior().install(ePackage);
		assertEquals(5, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("Person.rename() is implemented by its generated code"), problems.get(0));

		EcoreUtil.setInvocationDelegates(ePackage, List.of(Behavior.DELEGATE_URI));
		EcoreUtil.setAnnotation(birthday, Behavior.DELEGATE_URI, "implemented", "true");
		assertEquals(4, crewBehavior().install(ePackage).size());
		EOperation.Internal.InvocationDelegate delegate = ((EOperation.Internal) birthday).getInvocationDelegate();
		person.setInstanceClassName(null);
		EObject bo = EcoreUtil.create(person);
		bo.eSet(age, 9);
		assertEquals(10, delegate.dynamicInvoke((org.eclipse.emf.ecore.InternalEObject) bo, ECollections.emptyEList()),
				"EMF's registry gives the generated method this delegate");
	}

	@Test
	void eachOperationIsAnObjectActionThatUndoReverts() {
		Behavior behavior = crewBehavior();
		behavior.install(ePackage);
		List<ObjectAction> actions = behavior.getActions();
		assertEquals(List.of("operation:Person.rename", "operation:Person.celebrateBirthday", "operation:Person.promote",
				"operation:Person.join"), actions.stream().map(ObjectAction::getId).toList(),
				"an operation with a many-valued parameter can't be asked for, so it isn't offered");
		ObjectAction celebrate = actions.get(1);
		assertEquals(birthday, celebrate.getOperation());
		assertFalse(celebrate.needsArguments());
		EObject bo = EcoreUtil.create(person);
		bo.eSet(age, 5);
		members(crew).add(bo);
		assertTrue(celebrate.appliesTo(List.of(ann, bo)), "without parameters, on several objects");

		Command command = celebrate.createCommand(domain, List.of(ann, bo));
		domain.getCommandStack().execute(command);
		assertEquals(List.of(31, 6), List.of(ann.eGet(age), bo.eGet(age)));
		domain.getCommandStack().undo();
		assertEquals(List.of(30, 5), List.of(ann.eGet(age), bo.eGet(age)), "undo reverts what it changed");
		domain.getCommandStack().redo();
		assertEquals(List.of(31, 6), List.of(ann.eGet(age), bo.eGet(age)));

		ObjectAction renaming = actions.get(0);
		assertTrue(renaming.needsArguments());
		assertFalse(renaming.appliesTo(List.of(ann, bo)), "with parameters, on one object");
		assertThrows(IllegalStateException.class, () -> renaming.createCommand(domain, List.of(ann)));
		domain.getCommandStack().execute(renaming.createCommand(domain, List.of(ann), List.of("Anne")));
		assertEquals("Anne", ann.eGet(name));
		domain.getCommandStack().undo();
		assertEquals("Ann", ann.eGet(name));
	}

	@Test
	void argumentsAreAskedForWithTheWizardsKindsOfField() {
		OperationArguments arguments = new OperationArguments(ann, promote, object -> "a person");
		List<Argument> fields = arguments.getArguments();
		Argument to = fields.get(0);
		Argument years = fields.get(1);
		Argument announce = fields.get(2);
		assertEquals(List.of(Widget.DROP_DOWN, Widget.TEXT, Widget.CHECK_BOX), fields.stream().map(Argument::getWidget).toList());
		assertTrue(to.isRequired());
		assertTrue(years.isRequired(), "a primitive always has a value");
		assertFalse(announce.isRequired() && announce.getValue() == null, "a primitive starts at its default");
		assertEquals(levels.getEEnumLiteral("Junior").getInstance(), to.getValue(), "a required choice starts at the first");
		assertEquals(List.of("Junior", "Senior"), to.getChoices().stream().map(arguments::getText).toList());
		assertEquals(0, years.getValue());

		assertEquals("Years must be a whole number.", years.setText("many"));
		assertEquals("Years must be a whole number.", arguments.getProblem());
		assertNull(years.setText(" 3 "));
		assertTrue(arguments.isComplete());
		to.setValue(levels.getEEnumLiteral("Senior").getInstance());
		announce.setValue(true);
		assertEquals(List.of(levels.getEEnumLiteral("Senior").getInstance(), 3, true), arguments.getValues());

		OperationArguments joining = new OperationArguments(ann, join, object -> "the crew");
		Argument teamArgument = joining.getArguments().get(0);
		assertEquals(java.util.Arrays.asList(null, crew), teamArgument.getChoices(),
				"an optional class offers nothing, then the objects of that class in the model");
		assertEquals("the crew", joining.getText(crew));

		OperationArguments renaming = new OperationArguments(ann, rename, null);
		assertEquals("New name is required.", renaming.getProblem());
		assertFalse(OperationArguments.supports(renameAll));
		assertThrows(IllegalArgumentException.class, () -> new OperationArguments(crew, renameAll, null));
	}
}
