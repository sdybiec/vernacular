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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

class LabelTemplateTest {

	private final LibraryModel m = LibraryModel.INSTANCE;

	private String render(String template, EObject object) {
		return LabelTemplate.compile(template, object.eClass()).render(object,
				value -> value instanceof EObject e && e.eClass() == m.writer ? (String) e.eGet(m.writerName)
						: String.valueOf(value));
	}

	@Test
	void fillsInValues() {
		EObject dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 412);
		assertEquals("Dune, 412 pages", render("{title}, {pages} pages", dune));
		assertEquals("Book: Dune", render("Book: { title }", dune));
	}

	@Test
	void followsReferences() {
		EObject dune = m.newBook("Dune");
		assertEquals("Dune by ", render("{title} by {author.name}", dune));
		dune.eSet(m.bookAuthor, m.newWriter("Frank Herbert"));
		assertEquals("Dune by Frank Herbert", render("{title} by {author.name}", dune));
		assertEquals("Dune by Frank Herbert", render("{title} by {author}", dune), "objects use their own label");
	}

	@Test
	void optionalSectionsNeedAllTheirValues() {
		EObject dune = m.newBook("Dune");
		String template = "{title}[ by {author.name}][ ({isbn})]";
		assertEquals("Dune", render(template, dune));
		dune.eSet(m.bookIsbn, "  ");
		assertEquals("Dune", render(template, dune), "blank counts as missing");
		dune.eSet(m.bookIsbn, "978-0441013593");
		assertEquals("Dune (978-0441013593)", render(template, dune));
		assertEquals("Dune[x]", render("{title}\\[x\\]", dune));
		assertEquals("{Dune}\\", render("\\{{title}\\}\\\\", dune));
		assertEquals("abDune", render("a[b[{title}]]", dune));
		assertEquals("ab", render("a[b[{author.name}]]", dune), "a missing inner section leaves the outer one");
	}

	@Test
	void countsManyValues() {
		EObject library = m.newLibrary("City");
		assertEquals("City (0 books)", render("{name} ({books#} books)", library));
		m.books(library).addAll(List.of(m.newBook("Dune"), m.newBook("Emma")));
		assertEquals("City (2 books)", render("{name} ({books#} books)", library));
		assertEquals("City", render("{name}[ with {writers}]", library), "empty lists count as missing");
	}

	@Test
	void reportsItsPaths() {
		LabelTemplate template = LabelTemplate.compile("{title}[ by {author.name}]", m.book);
		assertEquals("[title, author.name]", template.getPaths().toString());
		assertTrue(template.getFeatures().containsAll(List.of(m.bookTitle, m.bookAuthor, m.writerName)));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { //
			"{colour}| Book has no feature 'colour'", //
			"{author.age}| Writer has no feature 'age'", //
			"{title.length}| 'title' is not a reference to an object", //
			"{title#}| '#' counts values, but 'title' has only one", //
			"{title| '{' at 0 is not closed", //
			"[{title}| '[' at 0 is not closed", //
			"{title}]| unexpected ']'", //
			"a}| unexpected '}'", //
			"{}| empty '{}' at 0", //
			"x\\| '\\' at the end" })
	void rejectsMistakesWithAClearMessage(String template, String problem) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> LabelTemplate.compile(template, m.book));
		assertTrue(e.getMessage().endsWith(problem.strip()) || e.getMessage().contains(problem.strip()),
				e.getMessage());
		assertTrue(e.getMessage().startsWith("Label template \"" + template + "\" for Book: "), e.getMessage());
	}

	@Test
	void manyValuedReferencesCannotBeFollowed() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> LabelTemplate.compile("{books.title}", m.library));
		assertTrue(e.getMessage().contains("'books' has many values"), e.getMessage());
	}
}
