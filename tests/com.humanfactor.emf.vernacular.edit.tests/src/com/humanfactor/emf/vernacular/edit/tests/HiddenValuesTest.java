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

import java.util.List;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.FindResult;
import com.humanfactor.emf.vernacular.edit.find.Finder;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor.Widget;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/** Passwords kept out of labels and Find, and file editors named with their patterns. */
class HiddenValuesTest {

	private static final EcoreFactory F = EcoreFactory.eINSTANCE;

	private final EPackage accounts = F.createEPackage();
	private final EClass account = F.createEClass();
	private final EAttribute user = attribute("user", null);
	private final EAttribute secret = attribute("secret", "password");
	private final EAttribute export = attribute("export", "file:*.csv;*.txt");

	HiddenValuesTest() {
		accounts.setName("accounts");
		accounts.setNsURI("test:hidden");
		accounts.setNsPrefix("accounts");
		account.setName("Account");
		account.getEStructuralFeatures().addAll(List.of(user, secret, export));
		accounts.getEClassifiers().add(account);
	}

	private static EAttribute attribute(String name, String editor) {
		EAttribute attribute = F.createEAttribute();
		attribute.setName(name);
		attribute.setEType(EcorePackage.Literals.ESTRING);
		if (editor != null) {
			EAnnotation annotation = F.createEAnnotation();
			annotation.setSource(Presentation.SOURCE);
			annotation.getDetails().put(ValueEditors.EDITOR, editor);
			attribute.getEAnnotations().add(annotation);
		}
		return attribute;
	}

	private EObject account(String userName, String password) {
		EObject object = EcoreUtil.create(account);
		object.eSet(user, userName);
		object.eSet(secret, password);
		return object;
	}

	@Test
	void labelTemplatesShowPasswordsAsDots() {
		LabelTemplate template = LabelTemplate.compile("{user} ({secret})", account);
		assertEquals("ada (" + ValueEditors.MASK + ")", template.render(account("ada", "hunter2"), String::valueOf));
		assertEquals("ada", LabelTemplate.compile("{user}[ ({secret})]", account)
				.render(account("ada", ""), String::valueOf), "an empty password shows nothing");
		assertTrue(ValueEditors.isPassword(secret));
		assertFalse(ValueEditors.isPassword(user));
	}

	@Test
	void findDoesNotMatchPasswords() {
		EObject root = account("ada", "hunter2");
		FindResult result = new Finder().find(root, FindQuery.text("hunter"), null);
		assertEquals(List.of(), result.matches(), "a password's text isn't searched");
		assertEquals(1, new Finder().find(root, FindQuery.text("ada"), null).matches().size(),
				"the account itself is found by its other values");
	}

	@Test
	void fileEditorsCanBeNamedWithTheirPatterns() {
		ValueEditors editors = ValueEditors.fromAnnotations();
		EObject object = account("ada", null);
		assertEquals(Widget.FILE, editors.edit(object, export).getWidget());
		assertEquals(List.of("*.csv", "*.txt"), editors.edit(object, export).getEditor().getPatterns());
		assertEquals(List.of("*.xml"), editors.edit(object, user, "file:*.xml").getEditor().getPatterns(),
				"a layout's widget hint can name patterns too");
		assertEquals(List.of(), ValueEditors.fromAnnotations().lookUp("file").getPatterns(), "plain file");
		assertNull(ValueEditors.filePatterns("password"));
		IllegalArgumentException empty = assertThrows(IllegalArgumentException.class,
				() -> ValueEditors.filePatterns("file:"));
		assertEquals("'file:' lists no file name patterns, as in file:*.csv;*.txt", empty.getMessage());
	}
}
