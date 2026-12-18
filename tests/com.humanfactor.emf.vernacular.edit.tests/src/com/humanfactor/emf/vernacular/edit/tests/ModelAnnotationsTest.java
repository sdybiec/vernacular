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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.ModelAnnotations;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules;
import com.humanfactor.emf.vernacular.edit.delete.DeletionRules.Action;
import com.humanfactor.emf.vernacular.edit.derived.DerivedFeatures;

/** Domain annotations: their own source, and the presentation source read as before. */
class ModelAnnotationsTest {

	private final List<String> warnings = new ArrayList<>();
	private EClass book;
	private EAttribute title;
	private EAttribute summary;
	private EReference author;

	@BeforeEach
	void setUp() {
		ModelAnnotations.setWarnings(warnings::add);
		book = EcoreFactory.eINSTANCE.createEClass();
		book.setName("Book");
		title = EcoreFactory.eINSTANCE.createEAttribute();
		title.setName("title");
		title.setEType(EcorePackage.Literals.ESTRING);
		summary = EcoreFactory.eINSTANCE.createEAttribute();
		summary.setName("summary");
		summary.setEType(EcorePackage.Literals.ESTRING);
		summary.setDerived(true);
		author = EcoreFactory.eINSTANCE.createEReference();
		author.setName("author");
		author.setEType(book);
		book.getEStructuralFeatures().addAll(List.of(title, summary, author));
	}

	@AfterEach
	void tearDown() {
		ModelAnnotations.setWarnings(EcorePlugin.INSTANCE::log);
	}

	private static void annotate(EModelElement element, String source, String key, String value) {
		EAnnotation annotation = element.getEAnnotation(source);
		if (annotation == null) {
			annotation = EcoreFactory.eINSTANCE.createEAnnotation();
			annotation.setSource(source);
			element.getEAnnotations().add(annotation);
		}
		annotation.getDetails().put(key, value);
	}

	@Test
	void readsTheDomainSource() {
		annotate(author, ModelAnnotations.SOURCE, ModelAnnotations.ON_DELETE, "cascade");
		assertEquals("cascade", ModelAnnotations.get(author, ModelAnnotations.ON_DELETE));
		assertEquals(Action.CASCADE, DeletionRules.fromAnnotations().getAction(author));
		assertEquals(List.of(), warnings);
	}

	@Test
	void stillReadsThePresentationSourceWithAWarningOnce() {
		annotate(author, Presentation.SOURCE, ModelAnnotations.ON_DELETE, "restrict");
		annotate(summary, Presentation.SOURCE, ModelAnnotations.DEPENDS_ON, "title");
		assertEquals(Action.RESTRICT, DeletionRules.fromAnnotations().getAction(author));
		assertEquals(Action.RESTRICT, DeletionRules.fromAnnotations().getAction(author));
		assertEquals(List.of(summary), DerivedFeatures.fromAnnotations().getDerivedFeatures(book));
		assertEquals(List.of(
				"The 'onDelete' annotation of Book.author is under http://www.humanfactor.com/vernacular/presentation;"
						+ " it belongs under http://www.humanfactor.com/vernacular/model, where it is read first",
				"The 'dependsOn' annotation of Book.summary is under http://www.humanfactor.com/vernacular/presentation;"
						+ " it belongs under http://www.humanfactor.com/vernacular/model, where it is read first"),
				warnings, "once each");
	}

	@Test
	void theDomainSourceWins() {
		annotate(author, Presentation.SOURCE, ModelAnnotations.ON_DELETE, "restrict");
		annotate(author, ModelAnnotations.SOURCE, ModelAnnotations.ON_DELETE, "cascade");
		assertEquals(Action.CASCADE, DeletionRules.fromAnnotations().getAction(author));
		assertEquals(List.of(), warnings);
	}

	@Test
	void categoriesAreOnlyInTheDomainSource() {
		annotate(title, Presentation.SOURCE, ModelAnnotations.CATEGORY, "Old");
		assertNull(ModelAnnotations.getCategory(title), "never under the presentation source");
		annotate(title, ModelAnnotations.SOURCE, ModelAnnotations.CATEGORY, " Basics ");
		assertEquals("Basics", ModelAnnotations.getCategory(title));
		annotate(title, ModelAnnotations.SOURCE, ModelAnnotations.CATEGORY, " ");
		assertNull(ModelAnnotations.getCategory(title), "a blank category is none");
		assertEquals(List.of(), warnings);
	}
}
