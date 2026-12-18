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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemFontProvider;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.edit.provider.IItemStyledLabelProvider;
import org.eclipse.emf.edit.provider.IViewerNotification;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.edit.provider.StyledString;
import org.eclipse.emf.edit.provider.StyledString.Fragment;
import org.eclipse.emf.edit.provider.StyledString.Style;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.humanfactor.emf.vernacular.edit.IItemToolTipProvider;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.label.LabelTemplate;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

/** Styled templates, labels and tooltips computed in code, and tooltip templates. */
class ComputedLabelsTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private final List<Object> updated = new ArrayList<>();

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders, Presentation.empty());
		factory.addListener(notification -> {
			if (notification instanceof IViewerNotification viewer && viewer.isLabelUpdate()) {
				updated.add(viewer.getElement());
			}
		});
	}

	@AfterEach
	void tearDown() {
		factory.dispose();
		itemProviders.dispose();
	}

	private String text(Object object) {
		return ((IItemLabelProvider) factory.adapt(object, IItemLabelProvider.class)).getText(object);
	}

	private StyledString styled(Object object) {
		return (StyledString) ((IItemStyledLabelProvider) factory.adapt(object, IItemStyledLabelProvider.class))
				.getStyledText(object);
	}

	private String tooltip(Object object) {
		return ((IItemToolTipProvider) factory.adapt(object, IItemToolTipProvider.class)).getToolTipText(object);
	}

	/** Describes a styled string as text with each styled run in its style's name. */
	private static String describe(StyledString text) {
		StringBuilder description = new StringBuilder();
		Style last = null;
		StringBuilder run = new StringBuilder();
		for (Fragment fragment : text) {
			if (fragment.getStyle() != last && run.length() > 0) {
				description.append(styled(last, run.toString()));
				run.setLength(0);
			}
			last = fragment.getStyle();
			run.append(fragment.getString());
		}
		if (run.length() > 0) {
			description.append(styled(last, run.toString()));
		}
		return description.toString();
	}

	private static String styled(Style style, String string) {
		String name = style == null || style == Style.NO_STYLE ? null
				: style == Style.QUALIFIER_STYLER ? "qualifier"
						: style == Style.COUNTER_STYLER ? "counter"
								: style == Style.DECORATIONS_STYLER ? "decorations"
										: IItemFontProvider.BOLD_FONT.equals(style.getFont()) ? "bold"
												: IItemFontProvider.ITALIC_FONT.equals(style.getFont()) ? "italic"
														: IItemFontProvider.BOLD_ITALIC_FONT.equals(style.getFont())
																? "bold+italic"
																: style.toString();
		return name == null ? string : name + "(" + string + ")";
	}

	@Test
	void templatesStyleTextAndPlainTextDropsTheTags() {
		EObject dune = m.newBook("Dune");
		dune.eSet(m.bookPages, 412);
		LabelTemplate template = LabelTemplate.compile("<bold>{title}</bold>[ <qualifier>({pages} pages)</qualifier>]",
				m.book);
		assertTrue(template.isStyled());
		assertEquals("bold(Dune) qualifier((412 pages))", describe(template.renderStyled(dune, String::valueOf)));
		assertEquals("Dune (412 pages)", template.render(dune, String::valueOf));

		LabelTemplate nested = LabelTemplate.compile("<italic>by <bold>{title}</bold></italic>", m.book);
		assertEquals("italic(by )bold+italic(Dune)", describe(nested.renderStyled(dune, String::valueOf)));
		assertEquals("<counter>(12)</counter>",
				LabelTemplate.compile("\\<counter>(12)\\</counter>", m.book).render(dune, String::valueOf));
		assertEquals("1 < 2, <3", LabelTemplate.compile("1 < 2, <3", m.book).render(dune, String::valueOf),
				"a < not followed by a letter is text");
	}

	@Test
	void aMissingValueInsideAStyleLeavesTheOptionalSectionOut() {
		EObject dune = m.newBook("Dune");
		LabelTemplate template = LabelTemplate.compile("{title}[ by <italic>{author.name}</italic>]", m.book);
		assertEquals("Dune", template.render(dune, String::valueOf));
	}

	@Test
	void malformedStylesAreReported() {
		assertProblem("<underline>{title}</underline>", "there is no style 'underline'");
		assertProblem("<bold>{title}", "<bold> at 0 is not closed");
		assertProblem("<bold>{title}</italic>", "expected '</bold>' at 13 but found '</italic>'");
		assertProblem("{title}</bold>", "'</bold>' at 7 closes nothing");
		assertProblem("<bold><qualifier>{title}</qualifier></bold>", "<qualifier> at 6 cannot be combined with <bold>");
		assertProblem("<bold><bold>{title}</bold></bold>", "<bold> at 6 is inside another <bold>");
		assertProblem("<bold", "'<' at 0 is not closed");
	}

	private void assertProblem(String template, String problem) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> LabelTemplate.compile(template, m.book));
		assertTrue(e.getMessage().contains(": " + problem), e.getMessage());
	}

	@Test
	void styledTemplatesReachViewersThroughTheItemProviders() {
		factory.getPresentation().label(m.book, "<bold>{title}</bold>");
		EObject dune = m.newBook("Dune");
		assertEquals("Dune", text(dune));
		assertEquals("bold(Dune)", describe(styled(dune)));
		EObject library = m.newLibrary("City");
		assertEquals("Library City", styled(library).getString(), "no label: the item provider's text");
	}

	@Test
	void labelsComputedInCodeRefreshWhenTheirPathsChange() {
		factory.getPresentation().label(m.book, book -> {
			EObject author = (EObject) book.eGet(m.bookAuthor);
			return book.eGet(m.bookTitle) + (author == null ? "" : " by " + author.eGet(m.writerName));
		}, "title", "author.name");
		EObject dune = m.newBook("Dune");
		EObject herbert = m.newWriter("Frank Herbert");
		EObject austen = m.newWriter("Jane Austen");
		dune.eSet(m.bookAuthor, herbert);
		assertEquals("Dune by Frank Herbert", text(dune));

		updated.clear();
		herbert.eSet(m.writerName, "F. Herbert");
		assertEquals(List.of(dune), updated, "a change on a declared path refreshes the label once");
		assertEquals("Dune by F. Herbert", text(dune));

		updated.clear();
		austen.eSet(m.writerName, "J. Austen");
		assertEquals(List.of(), updated, "a change elsewhere does not");
	}

	@Test
	void labelsComputedInCodeCanBeStyledAndWinOverTemplates() {
		Presentation presentation = factory.getPresentation().label(m.book, "{title}");
		presentation.label(m.book, book -> new StyledString((String) book.eGet(m.bookTitle))
				.append(" new", Style.DECORATIONS_STYLER));
		EObject dune = m.newBook("Dune");
		assertEquals("Dunedecorations( new)", describe(styled(dune)));
		assertEquals("Dune new", text(dune));
		assertNull(presentation.getLabelTemplate(m.book), "a label in code is not a template");
		assertSame(presentation.getLabel(m.book), presentation.getLabel(m.book));
	}

	@Test
	void labelFunctionPathsAreCheckedWhenDeclared() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> factory.getPresentation().label(m.book, book -> "", "titel"));
		assertTrue(e.getMessage().contains("titel"), e.getMessage());
	}

	@Test
	void tooltipsFromTemplatesAndCode() {
		Presentation presentation = factory.getPresentation().tooltip(m.book, "{title}[, ISBN {isbn}]");
		EObject dune = m.newBook("Dune");
		EObject emma = m.newNovel("Emma");
		emma.eSet(m.bookIsbn, "978-0141439587");
		assertEquals("Dune", tooltip(dune));
		assertEquals("Emma, ISBN 978-0141439587", tooltip(emma), "subclasses inherit tooltips");
		assertNull(tooltip(m.newLibrary("City")), "no tooltip");

		presentation.tooltip(m.novel, novel -> null);
		assertNull(tooltip(emma), "a function can return no tooltip");
		presentation.tooltip(m.novel, novel -> "A novel: " + novel.eGet(m.bookTitle), "title");
		assertEquals("A novel: Emma", tooltip(emma));
	}
}
