/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.report.ModelCopy;
import com.humanfactor.emf.vernacular.edit.Presentation;

/** On a club with people, whose names, dates, numbers and addresses are private. */
class ModelCopyTest {

	private EPackage ePackage;
	private EClass club;
	private EClass person;
	private EAttribute name;
	private EAttribute born;
	private EAttribute number;
	private EAttribute mail;
	private EAttribute adult;
	private EAttribute password;
	private EAttribute title;
	private EAttribute archive;
	private EReference people;
	private EReference friend;
	private Presentation presentation;

	@BeforeEach
	void setUp() {
		EcorePackage e = EcorePackage.eINSTANCE;
		ePackage = EcoreFactory.eINSTANCE.createEPackage();
		ePackage.setName("club");
		ePackage.setNsPrefix("club");
		ePackage.setNsURI("http://www.humanfactor.com/vernacular/test/club");
		club = eClass("Club");
		person = eClass("Person");
		title = attribute(club, "title", e.getEString());
		archive = attribute(club, "archive", e.getEString());
		name = attribute(person, "name", e.getEString());
		born = attribute(person, "born", e.getEDate());
		number = attribute(person, "number", e.getEInt());
		mail = attribute(person, "mail", e.getEString());
		adult = attribute(person, "adult", e.getEBoolean());
		password = attribute(person, "password", e.getEString());
		people = reference(club, "people", true);
		people.setUpperBound(-1);
		friend = reference(person, "friend", false);
		EPackage.Registry.INSTANCE.put(ePackage.getNsURI(), ePackage);
		Resource.Factory.Registry.INSTANCE.getExtensionToFactoryMap().put("club", new XMIResourceFactoryImpl());
		presentation = Presentation.empty();
		List.of(name, born, number, mail, adult).forEach(feature -> presentation.markPrivate(feature, true));
	}

	@AfterEach
	void tearDown() {
		EPackage.Registry.INSTANCE.remove(ePackage.getNsURI());
		Resource.Factory.Registry.INSTANCE.getExtensionToFactoryMap().remove("club");
	}

	private EClass eClass(String called) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(called);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String called, org.eclipse.emf.ecore.EDataType type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(called);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private EReference reference(EClass owner, String called, boolean contains) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(called);
		reference.setEType(person);
		reference.setContainment(contains);
		owner.getEStructuralFeatures().add(reference);
		return reference;
	}

	private EObject person(String called, int year, int numbered) {
		EObject made = EcoreUtil.create(person);
		made.eSet(name, called);
		made.eSet(born, new GregorianCalendar(year, Calendar.MARCH, 9).getTime());
		made.eSet(number, numbered);
		made.eSet(mail, called.replace(' ', '.') + "@rowing.example.com");
		made.eSet(adult, true);
		made.eSet(password, "hunter2");
		return made;
	}

	@SuppressWarnings("unchecked")
	private List<EObject> people(EObject of) {
		return (List<EObject>) of.eGet(people);
	}

	private EObject club() {
		EObject made = EcoreUtil.create(club);
		made.eSet(title, "Washington, run by Ann O'Lee");
		made.eSet(archive, "QW5uIExlZQ==");
		people(made).addAll(List.of(person("Ann O'Lee", 1990, 31072), person("Washington", 2009, 45),
				person("Ann O'Lee", 1990, 31072)));
		people(made).get(0).eSet(friend, people(made).get(1));
		return made;
	}

	@Test
	void inventedValuesAreOfTheSameKindAndTheSameEverywhere() {
		EObject original = club();
		EObject before = EcoreUtil.copy(original);
		EObject copy = ModelCopy.of(original, presentation).leaveOut(password).leaveOutOfInvented(archive).copy(true);
		assertTrue(EcoreUtil.equals(before, original), "the model isn't changed");
		EObject first = people(copy).get(0);
		String invented = (String) first.eGet(name);
		assertTrue(invented.matches("[A-Z][a-z]{2} [A-Z]'[A-Z][a-z]{2}"), invented);
		assertNotEquals("Ann O'Lee", invented);
		assertEquals(invented, people(copy).get(2).eGet(name));
		assertNotEquals(invented, people(copy).get(1).eGet(name));
		assertEquals(first.eGet(born), people(copy).get(2).eGet(born));
		Calendar date = Calendar.getInstance();
		date.setTime((Date) first.eGet(born));
		assertEquals(1990, date.get(Calendar.YEAR));
		assertTrue(String.valueOf(first.eGet(number)).matches("[1-9]\\d{4}"));
		assertTrue(((String) first.eGet(mail)).endsWith("@example.org"));
		assertFalse(first.eIsSet(adult));
		assertSame(people(copy).get(1), first.eGet(friend));
		assertEquals("Washington, run by " + invented, copy.eGet(title), "one word can be a town's name too");
		assertNull(copy.eGet(archive));
		assertNull(first.eGet(password));
	}

	@Test
	void noInventedValueIsTheRealOne() {
		EObject original = EcoreUtil.create(club);
		for (int i = 0; i < 4000; i++) {
			EObject each = person("Ann O'Lee " + i, 1900 + i % 100, 1 + i); // the first few are short
			each.eSet(born, new GregorianCalendar(1900 + i % 100, Calendar.JANUARY, 1 + i % 366).getTime());
			people(original).add(each);
		}
		EObject copy = ModelCopy.of(original, presentation).copy(true);
		Calendar real = Calendar.getInstance();
		Calendar invented = Calendar.getInstance();
		for (int i = 0; i < 4000; i++) {
			EObject was = people(original).get(i);
			EObject is = people(copy).get(i);
			for (EAttribute each : List.of(name, born, number, mail)) {
				assertNotEquals(was.eGet(each), is.eGet(each), each.getName());
			}
			real.setTime((Date) was.eGet(born));
			invented.setTime((Date) is.eGet(born));
			assertEquals(real.get(Calendar.YEAR), invented.get(Calendar.YEAR));
		}
	}

	@Test
	void aRealCopyIsTheModelWithoutWhatIsNeverCopied() {
		EObject original = club();
		EObject copy = ModelCopy.of(original, presentation).leaveOut(password).leaveOutOfInvented(archive).copy(false);
		people(original).forEach(each -> each.eUnset(password));
		assertTrue(EcoreUtil.equals(original, copy));
	}

	@Test
	void theFileOpensAndHasNoPrivateValue() throws Exception {
		EObject original = club();
		XMIResourceImpl from = new XMIResourceImpl(URI.createURI("/home/ann/a.club"));
		from.getContents().add(original);
		from.setID(people(original).get(0), "id-1");
		EObject elsewhere = person("Zoe", 2000, 12345);
		new XMIResourceImpl(URI.createURI("/home/ann/b.club")).getContents().add(elsewhere);
		people(original).get(1).eSet(friend, elsewhere);
		byte[] bytes = ModelCopy.of(original, presentation).leaveOut(password).leaveOutOfInvented(archive)
				.filter(text -> text.replace("run by", "led by")).toBytes(true, URI.createURI("copy.club"));
		String text = new String(bytes, StandardCharsets.UTF_8);
		String realDate = EcoreUtil.convertToString(born.getEAttributeType(), people(original).get(0).eGet(born));
		for (String secret : List.of("Ann", "O'Lee", "31072", realDate, "rowing.example", "hunter2", "Zoe", "b.club",
				"QW5u")) {
			assertFalse(text.contains(secret), secret + " in " + text);
		}
		assertTrue(text.contains("led by") && text.contains("id-1"), text);
		XMIResourceImpl to = new XMIResourceImpl(URI.createURI("copy.club"));
		to.load(new ByteArrayInputStream(bytes), Map.of());
		assertEquals(3, people(to.getContents().get(0)).size());
	}
}
