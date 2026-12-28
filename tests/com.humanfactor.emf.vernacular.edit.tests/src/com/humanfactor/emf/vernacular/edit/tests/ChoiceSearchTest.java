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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch;
import com.humanfactor.emf.vernacular.edit.value.ChoiceSearch.Choice;

/** Finding one of many choices by what is typed. */
class ChoiceSearchTest {

	private final ChoiceSearch writers = new ChoiceSearch(Arrays.asList("Austen, Jane", null, "Zola, \u00c9mile", "Dumas, Alexandre",
			"Janeway, Elizabeth", "Trojan, Ann", "alcott, Louisa May"), String::valueOf);

	private List<String> found(String text) {
		return writers.find(text, 10).first().stream().map(Choice::label).toList();
	}

	@Test
	void everyChoiceIsListedInAlphabeticalOrderBeforeTyping() {
		assertEquals(List.of("alcott, Louisa May", "Austen, Jane", "Dumas, Alexandre", "Janeway, Elizabeth", "Trojan, Ann",
				"Zola, \u00c9mile"), found(" "), "without the one for none");
	}

	@Test
	void labelsThatStartWithTheTextComeFirstThenWordsThatDo() {
		assertEquals(List.of("Janeway, Elizabeth", "Austen, Jane", "Trojan, Ann"), found("jan"));
	}

	@Test
	void wordsAreFoundInAnyOrderIgnoringCaseAndAccents() {
		assertEquals(List.of("Zola, \u00c9mile"), found("emile  ZOLA"));
		assertEquals(List.of("Zola, \u00c9mile"), found("\u00e9mi"));
		assertEquals(List.of(), found("emile dumas"), "every word has to be there");
	}

	@Test
	void theLimitLeavesTheCountOfAllFound() {
		ChoiceSearch.Found found = writers.find("a", 2);
		assertEquals(List.of("alcott, Louisa May", "Austen, Jane"), found.first().stream().map(Choice::label).toList());
		assertEquals(6, found.total());
	}

	@Test
	void onlyOneChoicesWholeLabelIsExact() {
		assertEquals("Austen, Jane", writers.exactly(" austen, jane ").value());
		assertNull(writers.exactly("austen"));
		assertNull(new ChoiceSearch(List.of("Ann", "ann"), String::valueOf).exactly("Ann"), "which one isn't known");
	}

	@Test
	void aDropDownIsForUpToTwoHundred() {
		assertFalse(ChoiceSearch.isLong(Collections.nCopies(200, "a")));
		assertTrue(ChoiceSearch.isLong(Collections.nCopies(201, "a")));
	}
}
