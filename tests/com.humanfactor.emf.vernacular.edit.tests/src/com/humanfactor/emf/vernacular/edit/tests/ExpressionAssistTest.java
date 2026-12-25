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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.humanfactor.emf.vernacular.edit.action.SetValues;
import com.humanfactor.emf.vernacular.edit.assist.ExpressionAssist;
import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.edit.preference.Preference;
import com.humanfactor.emf.vernacular.edit.preference.PreferenceType;
import com.humanfactor.emf.vernacular.edit.preference.Preferences;
import com.humanfactor.emf.vernacular.edit.tree.TreeOrder;
import com.humanfactor.emf.vernacular.expression.path.ModelPath;

/**
 * What is offered while typing, on a model where a book can be in a library or
 * a box. A {@code |} in a text is the caret.
 *
 * <pre>
 * Library (name): books : Book[*], writers : Writer[*] (containment)
 * Box (code): books : Book[*] (containment)
 * Writer (name, bookCount read-only): books : Book[*]
 * Book (title, pages, lost, status : Status, tags[*]): author : Writer, sequel : Book
 * </pre>
 */
class ExpressionAssistTest {

	private final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
	private final EEnum status = EcoreFactory.eINSTANCE.createEEnum();
	private final EClass library = eClass("Library");
	private final EClass box = eClass("Box");
	private final EClass writer = eClass("Writer");
	private final EClass book = eClass("Book");
	private final List<Preference> preferences = List.of(Preference.of("showLost", PreferenceType.BOOLEAN, null),
			Preference.choice("currency", List.of("USD", "EUR")));

	ExpressionAssistTest() {
		ePackage.setName("library");
		ePackage.setNsURI("test:assist");
		status.setName("Status");
		for (String name : List.of("Shelved", "Lent", "Lost")) {
			EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
			literal.setName(name);
			literal.setValue(status.getELiterals().size());
			status.getELiterals().add(literal);
		}
		ePackage.getEClassifiers().add(status);
		EcorePackage e = EcorePackage.eINSTANCE;
		attribute(library, "name", e.getEString());
		reference(library, "books", book, true, true);
		reference(library, "writers", writer, true, true);
		attribute(box, "code", e.getEString());
		reference(box, "books", book, true, true);
		attribute(writer, "name", e.getEString());
		attribute(writer, "bookCount", e.getEInt()).setChangeable(false);
		reference(writer, "books", book, true, false);
		attribute(book, "title", e.getEString());
		attribute(book, "pages", e.getEInt());
		attribute(book, "lost", e.getEBoolean());
		attribute(book, "status", status);
		attribute(book, "tags", e.getEString()).setUpperBound(-1);
		reference(book, "author", writer, false, false);
		reference(book, "sequel", book, false, false);
	}

	private EClass eClass(String name) {
		EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	private static EAttribute attribute(EClass owner, String name, EClassifier type) {
		EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
		attribute.setName(name);
		attribute.setEType(type);
		owner.getEStructuralFeatures().add(attribute);
		return attribute;
	}

	private static void reference(EClass owner, String name, EClass type, boolean many, boolean containment) {
		EReference reference = EcoreFactory.eINSTANCE.createEReference();
		reference.setName(name);
		reference.setEType(type);
		reference.setUpperBound(many ? -1 : 1);
		reference.setContainment(containment);
		owner.getEStructuralFeatures().add(reference);
	}

	private List<Proposal> path(String text, int caret) {
		return ExpressionAssist.path(List.of(book), feature -> true, text, caret);
	}

	private List<Proposal> condition(String text, int caret) {
		return ExpressionAssist.condition(book, preferences, text, caret);
	}

	private List<Proposal> template(String text, int caret) {
		return ExpressionAssist.template(book, preferences, text, caret);
	}

	private List<Proposal> order(String text, int caret) {
		return ExpressionAssist.order(book, text, caret);
	}

	private List<Proposal> values(String text, int caret) {
		return ExpressionAssist.values(book, text, caret);
	}

	/** The texts offered at the {@code |}, with a {@code |} where the caret then is. */
	private static List<String> at(BiFunction<String, Integer, List<Proposal>> assist, String marked) {
		int caret = marked.indexOf('|');
		return assist.apply(marked.replace("|", ""), caret).stream()
				.map(p -> p.text().substring(0, p.caret()) + "|" + p.text().substring(p.caret())).toList();
	}

	@Test
	void pathsFollowTheModel() {
		assertEquals(List.of("title|", "pages|", "lost|", "status|", "tags|", "author|", "sequel|", "sequel*|", "^|",
				"^(Library)|", "^(Box)|", "^*|", "~sequel|", "~sequel*|"), at(this::path, "|"));
		assertEquals(List.of("author.name|", "author.bookCount|", "author.books|", "author.^|", "author.^*|",
				"author.~author|"), at(this::path, "author.|"));
		assertEquals(List.of("author.bookCount|", "author.books|"), at(this::path, "author.b|"), "what starts so");
		assertEquals(List.of("title|"), at(this::path, "TI|"), "whatever the case");
		assertEquals(List.of("^(Library).name|"), at(this::path, "^(Library).n|"));
		assertEquals(List.of("^(Library)|", "^(Box)|"), at(this::path, "^(|"));
		assertEquals(List.of("^(Library)|.name"), at(this::path, "^(L|).name"), "the parenthesis is there");
	}

	@Test
	void aContainerThatCanBeEitherOffersOnlyWhatBothHave() {
		assertEquals(List.of(), at(this::path, "^.|"), "each has its own books, and neither is contained");
		assertEquals(List.of("^(Box).code|", "^(Box).books|"), at(this::path, "^(Box).|"));
	}

	@Test
	void nothingFollowsAValueOrAMistake() {
		assertEquals(List.of(), at(this::path, "title.|"));
		assertEquals(List.of(), at(this::path, "titel.|"));
		assertEquals(List.of(), at(this::condition, "titel |"));
		assertEquals(List.of(), at(this::condition, "titel = |"));
		assertEquals(List.of(), at(this::template, "{tags.|}"));
	}

	@Test
	void theRestOfTheWordIsReplaced() {
		assertEquals(List.of("title|"), at(this::path, "ti|le"));
		assertEquals(List.of("author|.name"), at(this::path, "au|.name"));
		assertEquals("title", path("title", 5).get(0).text(), "what is typed in full comes first, and changes nothing");
	}

	@Test
	void conditionsOfferWhatCanComeNext() {
		List<String> start = at(this::condition, "|");
		assertTrue(start.containsAll(List.of("lost|", "not |", "no |", "any |", "$showLost|")), start.toString());
		assertEquals(List.of("not lost|"), at(this::condition, "not l|"));
		assertEquals(List.of("status = |", "status and |", "status or |"), at(this::condition, "status |"));
		assertEquals(List.of("title and |", "title or |"), at(this::condition, "title |"), "= compares no text");
		assertEquals(List.of("not lost = |", "not lost and |", "not lost or |"), at(this::condition, "not lost |"));
		assertEquals(List.of("no author and |", "no author or |"), at(this::condition, "no author |"));
		assertEquals(List.of("not status = Lent|", "not status = Lost|"), at(this::condition, "not status = l|"));
		assertEquals(List.of("status = Lent|", "status = Lost|"), at(this::condition, "status = l|"));
		assertEquals(List.of("lost = true|", "lost = false|"), at(this::condition, "lost = |"));
		assertEquals(List.of("lost or title and status = Lent|", "lost or title and status = Lost|"),
				at(this::condition, "lost or title and status = L|"));
	}

	@Test
	void anyGoesOnFromTheObjectsReached() {
		assertEquals(List.of("any author|", "any author.books|", "any author.^|", "any author.^*|"), List.of(
				at(this::condition, "any au|").get(0), at(this::condition, "any author.b|").get(0),
				at(this::condition, "any author.|").get(1), at(this::condition, "any author.|").get(2)));
		assertEquals(List.of("any author: |"), at(this::condition, "any author |"));
		assertTrue(at(this::condition, "any author: |").contains("any author: bookCount|"));
		assertFalse(at(this::condition, "any author: |").contains("any author: title|"));
		assertEquals(List.of("any author.books: lost and title|"), at(this::condition, "any author.books: lost and t|")
				.stream().filter(text -> text.endsWith("title|")).toList());
	}

	@Test
	void preferencesAreOfferedWithTheirValues() {
		assertEquals(List.of("$showLost|", "$currency|"), at(this::condition, "$|"));
		assertEquals(List.of("$currency = USD|", "$currency = EUR|"), at(this::condition, "$currency = |"));
		assertEquals(List.of("not $showLost|"), at(this::condition, "not $s|"));
		assertEquals(List.of("{$currency}|"), at(this::template, "{$c|}").stream().map(t -> t.replace("|}", "}|")).toList());
	}

	@Test
	void templatesCloseWhatTheyOpen() {
		assertEquals(List.of("{title}|", "{tags}|", "{tags#}|"), at(this::template, "{t|"));
		assertEquals(List.of("{title|}"), at(this::template, "{ti|}"));
		assertEquals(List.of("{author|}"), at(this::template, "{au|"), "the path can go on");
		assertEquals(List.of("{author.name}| ({pages})"), at(this::template, "{author.n| ({pages})"));
		assertEquals(List.of("<bold>|</bold>"), at(this::template, "<b|"));
		assertEquals(List.of("<bold>{title}</bold>|"), at(this::template, "<bold>{title}</|"));
		assertEquals(List.of("<bold><italic>|</italic>"), at(this::template, "<bold><i|"));
		assertEquals(List.of(), at(this::template, "<bold><q|"), "no color inside a font");
		List<String> anywhere = at(this::template, "by |");
		assertTrue(anywhere.containsAll(List.of("by {title}|", "by {author|}", "by [|]", "by <bold>|</bold>")),
				anywhere.toString());
		assertEquals(List.of(), at(this::template, "\\|"));
	}

	@Test
	void ordersAreByLabelOrAPath() {
		assertEquals(List.of("label|", "lost|"), at(this::order, "l|"));
		assertEquals(List.of("author.name descending|"), at(this::order, "author.name |"));
		assertEquals(List.of("title descending|"), at(this::order, "title d|"));
		assertEquals(List.of(), at(this::order, "titel |"));
	}

	@Test
	void actionsSetEachAttributeOnce() {
		assertEquals(List.of("title = |", "pages = |", "lost = |", "status = |"), at(this::values, "|"));
		assertEquals(List.of("lost = true, title = |", "lost = true, pages = |", "lost = true, status = |"),
				at(this::values, "lost = true, |"));
		assertEquals(List.of("lost = true|", "lost = false|"), at(this::values, "lost = |"), "a boolean can't be null");
		assertEquals(List.of("title = null|"), at(this::values, "title = |"));
		assertEquals(List.of("status = Lent|, lost = true", "status = Lost|, lost = true"),
				at(this::values, "status = L|, lost = true"));
		assertEquals(List.of("lost| = true"), at(this::values, "lo|st = true"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "title", "author.name", "author.books.title", "^(Library).name", "sequel*.author.name",
			"^*", "author.^.name" })
	void offersEachWordOfAPath(String text) {
		offersEachWord(text, this::path, t -> ModelPath.parse(book, t));
	}

	@ParameterizedTest
	@ValueSource(strings = { "lost", "not lost", "no author", "status = Lent", "not status = Lent", "lost = false", "$showLost",
			"not $showLost", "$currency = EUR", "not $currency = EUR", "any author.books: lost and status = Lost",
			"not lost or $showLost and author.name", "lost or any author: books", "^(Library).name and not lost" })
	void offersEachWordOfACondition(String text) {
		offersEachWord(text, this::condition, t -> Preferences.condition(book, t));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{title}", "<bold>{title}</bold>[ by {author.name}]", "{tags#} tags, {$currency}",
			"\\{not this\\} <qualifier>{^(Library).name}</qualifier>" })
	void offersEachWordOfATemplate(String text) {
		offersEachWord(text, this::template, t -> LabelTemplate.compile(t, book));
	}

	@ParameterizedTest
	@ValueSource(strings = { "label descending", "author.name descending" })
	void offersEachWordOfAnOrder(String text) {
		offersEachWord(text, this::order, t -> TreeOrder.parse(book, t));
	}

	@ParameterizedTest
	@ValueSource(strings = { "lost = true, status = Lent, title = null" })
	void offersEachWordOfAnActionsValues(String text) {
		offersEachWord(text, this::values, t -> SetValues.of(book, null, "Set", t, null));
	}

	/**
	 * Types a valid text a character at a time. In each name, keyword or value,
	 * what the user means is among what is offered, and nothing offered in a
	 * valid text is a mistake where the parser could tell.
	 */
	private static void offersEachWord(String text, BiFunction<String, Integer, List<Proposal>> assist,
			Consumer<String> parser) {
		parser.accept(text);
		List<String> missing = new ArrayList<>();
		for (int caret = 1; caret <= text.length(); caret++) {
			boolean inWord = Character.isLetter(text.charAt(caret - 1)) && !literal(text, caret);
			if (inWord && assist.apply(text, caret).stream().noneMatch(p -> p.text().equals(text))) {
				missing.add(text.substring(0, caret) + "|" + text.substring(caret));
			}
		}
		assertEquals(List.of(), missing);
	}

	/** Whether the caret is in the plain text of a label template or in a style's tag. */
	private static boolean literal(String text, int caret) {
		if (text.indexOf('{') < 0) {
			return false;
		}
		String before = text.substring(0, caret);
		return before.lastIndexOf('{') <= before.lastIndexOf('}') || before.contains("\\{") && !before.contains("<");
	}

	@Test
	void whatIsOfferedInAPathIsAPath() {
		for (String start : List.of("|", "author.|", "sequel*.|", "^(Library).|", "author.books.|", "author.^.|")) {
			List<String> offered = at(this::path, start);
			assertFalse(offered.isEmpty(), start);
			offered.forEach(text -> ModelPath.parse(book, text.replace("|", "")));
		}
	}

	@Test
	void whatIsOfferedInATemplateCompiles() {
		for (String start : List.of("|", "{|", "{author.|}", "<bold>{sequel.|}</bold>", "[by {|]")) {
			List<String> offered = at(this::template, start);
			assertFalse(offered.isEmpty(), start);
			offered.forEach(text -> LabelTemplate.compile(text.replace("|", ""), book));
		}
	}
}
