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

import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;

/** Rules see an unsettable attribute that isn't set as missing, whatever its default. */
class UnknownValuesTest {

	@Test
	void anUnknownValueIsMissingAndHasNoRange() {
		EPackage town = EcoreFactory.eINSTANCE.createEPackage();
		town.setName("town");
		town.setNsURI("test:unknown");
		EClass person = EcoreFactory.eINSTANCE.createEClass();
		person.setName("Person");
		EAttribute rank = EcoreFactory.eINSTANCE.createEAttribute();
		rank.setName("rank");
		rank.setEType(EcorePackage.Literals.EINT);
		rank.setDefaultValueLiteral("5");
		rank.setUnsettable(true);
		person.getEStructuralFeatures().add(rank);
		town.getEClassifiers().add(person);
		VernacularValidator validator = new VernacularValidator(new ValidatorRegistry().register(ClassValidator.of(person,
				Rules.inRange("rank", rank, 6, 9, Diagnostic.WARNING, null), Rules.notBlank("known", rank))));

		EObject ann = EcoreUtil.create(person);
		assertEquals(List.of("Rank must not be blank."), messages(validator, ann));
		ann.eSet(rank, 5);
		assertEquals(List.of("Rank must be between 6 and 9; it is 5."), messages(validator, ann));
		ann.eSet(rank, 7);
		assertEquals(List.of(), messages(validator, ann));
	}

	private static List<String> messages(VernacularValidator validator, EObject object) {
		return validator.validate(object).getChildren().stream().map(Diagnostic::getMessage).toList();
	}
}
