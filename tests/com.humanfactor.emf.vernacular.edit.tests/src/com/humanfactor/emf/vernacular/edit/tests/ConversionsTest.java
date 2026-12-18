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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import java.util.UUID;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.behavior.Behavior;

/** Data types whose values a {@link Behavior} stores as text. */
class ConversionsTest {

	private EPackage ePackage;
	private EDataType id;
	private EDataType size;
	private EClass item;
	private EAttribute itemId;

	/** Shirt sizes, stored as one letter. */
	enum Size {
		SMALL, MEDIUM, LARGE
	}

	@BeforeEach
	void setUp() {
		EcoreFactory f = EcoreFactory.eINSTANCE;
		ePackage = f.createEPackage();
		ePackage.setName("stock");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/conversions/" + System.nanoTime());
		id = f.createEDataType();
		id.setName("Id");
		id.setInstanceClass(UUID.class);
		ePackage.getEClassifiers().add(id);
		size = f.createEDataType();
		size.setName("Size");
		size.setInstanceClass(Size.class);
		ePackage.getEClassifiers().add(size);
		item = f.createEClass();
		item.setName("Item");
		ePackage.getEClassifiers().add(item);
		itemId = f.createEAttribute();
		itemId.setName("id");
		itemId.setEType(id);
		item.getEStructuralFeatures().add(itemId);
	}

	@AfterEach
	void tearDown() {
		Behavior.uninstall(ePackage);
	}

	private static Behavior uuids(EDataType type) {
		return Behavior.create().conversion(type, UUID::fromString, UUID::toString);
	}

	@Test
	void aDataTypesValuesAreStoredByTheFunctionsGiven() {
		UUID value = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
		assertThrows(RuntimeException.class, () -> EcoreUtil.createFromString(id, value.toString()),
				"UUID has no String constructor or valueOf, so EMF can't read it alone");

		Behavior behavior = uuids(id).conversion(size, text -> switch (text) {
		case "S" -> Size.SMALL;
		case "M" -> Size.MEDIUM;
		case "L" -> Size.LARGE;
		default -> throw new IllegalArgumentException("No size " + text);
		}, s -> s.name().substring(0, 1));
		behavior.install(ePackage);

		assertEquals(value, EcoreUtil.createFromString(id, value.toString()));
		assertEquals(value.toString(), EcoreUtil.convertToString(id, value));
		assertEquals(Size.LARGE, EcoreUtil.createFromString(size, "L"));
		assertEquals("M", EcoreUtil.convertToString(size, Size.MEDIUM));
		assertThrows(IllegalArgumentException.class, () -> EcoreUtil.createFromString(size, "XL"));
		assertEquals(Set.of(id, size), behavior.getConvertedTypes());

		EObject shirt = EcoreUtil.create(item);
		shirt.eSet(itemId, value);
		EObject copy = EcoreUtil.create(item);
		copy.eSet(itemId, EcoreUtil.createFromString(id, EcoreUtil.convertToString(id, shirt.eGet(itemId))));
		assertEquals(shirt.eGet(itemId), copy.eGet(itemId), "a stored value reads back equal");
	}

	@Test
	void nullStaysNullAndAValueOfTheWrongTypeIsRefused() {
		Behavior.create().conversion(id, text -> text, Object::toString).install(ePackage);
		assertThrows(IllegalArgumentException.class, () -> EcoreUtil.createFromString(id, "abc"));

		uuids(id).install(ePackage);
		assertNull(EcoreUtil.createFromString(id, null));
		assertNull(EcoreUtil.convertToString(id, null));
	}

	@Test
	void installingAnotherBehaviorReplacesOrRemovesTheConversion() {
		uuids(id).install(ePackage);
		UUID value = UUID.randomUUID();
		assertEquals(value, EcoreUtil.createFromString(id, value.toString()));

		Behavior.create().install(ePackage);
		assertThrows(RuntimeException.class, () -> EcoreUtil.createFromString(id, value.toString()));
	}

	@Test
	void enumerationsKeepTheirLiterals() {
		EEnum colour = EcoreFactory.eINSTANCE.createEEnum();
		colour.setName("Colour");
		ePackage.getEClassifiers().add(colour);
		assertThrows(IllegalArgumentException.class,
				() -> Behavior.create().conversion(colour, text -> text, Object::toString));
	}
}
