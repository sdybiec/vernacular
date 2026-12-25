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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.OclSearch;

/** A search written as OCL for a shared model's server. */
class OclSearchTest {

	private static final EcoreFactory F = EcoreFactory.eINSTANCE;

	private final EPackage shelf = F.createEPackage();
	private final EClass library = F.createEClass();
	private final EClass book = F.createEClass();
	private final EAttribute lost = F.createEAttribute();
	private final EAttribute summary = F.createEAttribute();
	private final EReference books = F.createEReference();

	OclSearchTest() {
		shelf.setName("shelf");
		library.setName("Library");
		book.setName("Book");
		shelf.getEClassifiers().add(library);
		shelf.getEClassifiers().add(book);
		books.setName("books");
		books.setEType(book);
		books.setContainment(true);
		books.setUpperBound(-1);
		library.getEStructuralFeatures().add(books);
		lost.setName("lost");
		lost.setEType(EcorePackage.Literals.EBOOLEAN);
		book.getEStructuralFeatures().add(lost);
		summary.setName("summary");
		summary.setEType(EcorePackage.Literals.ESTRING);
		summary.setDerived(true);
		summary.setVolatile(true);
		summary.setTransient(true);
		book.getEStructuralFeatures().add(summary);
	}

	private EObject scope() {
		return EcoreUtil.create(library);
	}

	@Test
	void textIsMatchedInTextAttributesWithAPattern() {
		OclSearch search = OclSearch.of(scope(), FindQuery.text("Dune (2)"));

		assertTrue(search.text());
		assertFalse(search.exact(), "labels can't be searched on the server");
		assertEquals("self.cdoAllProperContents(ecore::EObject)->select(o | o.cdoMatches(" + OclSearch.PATTERN + "))",
				search.expression());
		String pattern = (String) search.parameters().get(OclSearch.PATTERN);
		assertTrue(Pattern.matches(pattern, "Children of DUNE (2) and more"), pattern);
		assertFalse(Pattern.matches(pattern, "Dune 2"), pattern);
	}

	@Test
	void aConditionIsWrittenPerClassItAppliesTo() {
		OclSearch search = OclSearch.of(scope(), FindQuery.condition("lost"));

		assertTrue(search.exact());
		assertEquals(Map.of(), search.parameters());
		String expression = search.expression();
		assertTrue(expression.contains("o.oclIsTypeOf(shelf::Book) and (let x : shelf::Book = "
				+ "o.oclAsType(shelf::Book) in "), expression);
		assertTrue(expression.contains("->exists(v2 | v2 = true)"), expression);
		assertFalse(expression.contains("let x : shelf::Library"), "the condition doesn't apply to a library");
	}

	@Test
	void aComparisonCanBeNegated() {
		OclSearch equal = OclSearch.of(scope(), FindQuery.condition("lost = true"));
		OclSearch other = OclSearch.of(scope(), FindQuery.condition("not lost = true"));

		assertTrue(other.exact());
		assertTrue(equal.expression().contains(" in Set{x}"), equal.expression());
		assertTrue(other.expression().contains(" in not (Set{x}"), other.expression());
		assertTrue(other.expression().contains("->exists(v2 | v2 = true)))"), other.expression());
	}

	@Test
	void whatTheServerCantFollowIsLeftForTheFinder() {
		OclSearch derived = OclSearch.of(scope(), FindQuery.condition("summary"));
		OclSearch negated = OclSearch.of(scope(), FindQuery.condition("no summary"));
		OclSearch container = OclSearch.of(scope(), FindQuery.condition("^.books"));

		assertFalse(derived.exact());
		assertFalse(negated.exact());
		assertFalse(container.exact());
		assertTrue(derived.expression().contains("in true))"), derived.expression());
		assertTrue(negated.expression().contains("in true))"), "a negation of what can't be followed is true");
	}

	@Test
	void searchesInCodeOrForNothingAreNotWritten() {
		assertNull(OclSearch.of(scope(), FindQuery.matching(object -> true)));
		assertNull(OclSearch.of(scope(), FindQuery.condition("shelved")), "no class has 'shelved'");
	}
}
