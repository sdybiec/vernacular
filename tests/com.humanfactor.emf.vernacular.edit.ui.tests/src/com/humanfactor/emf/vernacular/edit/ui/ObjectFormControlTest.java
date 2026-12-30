/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.edit.Presentation;
import com.humanfactor.emf.vernacular.edit.PresentationAdapterFactory;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Page;
import com.humanfactor.emf.vernacular.edit.init.Initialization.Section;
import com.humanfactor.emf.vernacular.edit.init.InitializationForm.Field;
import com.humanfactor.emf.vernacular.edit.init.ObjectForm;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;

@ExtendWith(NamedControls.class)
class ObjectFormControlTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private ReflectiveItemProviderAdapterFactory itemProviders;
	private PresentationAdapterFactory factory;
	private BasicCommandStack stack;
	private AdapterFactoryEditingDomain domain;
	private Resource resource;
	private Shell shell;
	private EObject herbert;
	private EObject asimov;
	private EObject dune;
	private ObjectForm form;
	private ObjectFormControl control;

	@BeforeEach
	void setUp() {
		itemProviders = new ReflectiveItemProviderAdapterFactory();
		factory = new PresentationAdapterFactory(itemProviders,
				Presentation.empty().label(m.writer, "{name}").label(m.book, "{title}"));
		stack = new BasicCommandStack();
		domain = new AdapterFactoryEditingDomain(factory, stack, new HashMap<>());
		EObject library = m.newLibrary("City");
		herbert = m.newWriter("Frank Herbert");
		asimov = m.newWriter("Isaac Asimov");
		m.writers(library).addAll(List.of(herbert, asimov));
		dune = m.newBook("Dune");
		dune.eSet(m.bookAuthor, herbert);
		m.books(library).add(dune);
		resource = new ResourceImpl(URI.createURI("memory:/library.xmi"));
		domain.getResourceSet().getResources().add(resource);
		resource.getContents().add(library);
		shell = new Shell(Display.getCurrent());
		shell.setLayout(new FillLayout());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		if (form != null) {
			form.dispose();
		}
		factory.dispose();
		itemProviders.dispose();
	}

	private ObjectFormControl show(List<Page> pages) {
		form = new ObjectForm(dune, domain, pages, factory);
		control = new ObjectFormControl(shell, form);
		shell.setSize(500, 400);
		shell.layout(true, true);
		return control;
	}

	private ObjectFormControl show() {
		return show(List.of(new Page("Book", List.of(m.bookTitle, m.bookPages)),
				new Page("Author", List.of(m.bookAuthor))));
	}

	private Field field(Object feature) {
		return form.getFields().stream().filter(f -> f.getFeature() == feature).findFirst().orElseThrow();
	}

	private Text text(Object feature) {
		return (Text) control.getValueField(field(feature)).getControl();
	}

	private static void settle() {
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// run the scheduled updates
		}
	}

	private static void enter(Text text, String value) {
		text.setText(value);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	private List<String> tabs() {
		List<String> titles = new ArrayList<>();
		for (TabItem item : control.getTabFolder().getItems()) {
			titles.add(item.getText());
		}
		return titles;
	}

	@Test
	void eachPageIsATab() {
		show();
		assertEquals(List.of("Book", "Author"), tabs());
		assertEquals("Dune", text(m.bookTitle).getText());
	}

	@Test
	void typedTextChangesTheModelOnEnterAsOneCommand() {
		show();
		Text title = text(m.bookTitle);
		title.setText("Dune Messiah");
		settle();
		assertEquals("Dune", dune.eGet(m.bookTitle), "not while typing");
		assertFalse(stack.canUndo());
		title.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
		assertEquals("Dune Messiah", dune.eGet(m.bookTitle));
		stack.undo();
		assertFalse(stack.canUndo(), "one command");
		settle();
		assertEquals("Dune", title.getText(), "Undo shows in the field");
	}

	@Test
	void leavingAFieldChangesTheModel() {
		show();
		Text pages = text(m.bookPages);
		pages.setText("412");
		pages.notifyListeners(SWT.FocusOut, new Event());
		settle();
		assertEquals(412, dune.eGet(m.bookPages));
	}

	@Test
	void textThatCantBeSetIsKeptAndMarked() {
		show();
		Text pages = text(m.bookPages);
		enter(pages, "many");
		assertFalse(dune.eIsSet(m.bookPages));
		assertFalse(stack.canUndo());
		assertEquals("many", pages.getText(), "the user's text stays");
		assertNotNull(control.getValueField(field(m.bookPages)).getProblem());
	}

	@Test
	void changesMadeElsewhereAreShown() {
		show();
		stack.execute(SetCommand.create(domain, dune, m.bookTitle, "Children of Dune"));
		settle();
		assertEquals("Children of Dune", text(m.bookTitle).getText());
	}

	@Test
	void aDropDownChangesTheModelAtOnce() {
		show();
		Combo author = (Combo) control.getValueField(field(m.bookAuthor)).getControl();
		int index = List.of(author.getItems()).indexOf("Isaac Asimov");
		author.select(index);
		author.notifyListeners(SWT.Selection, new Event());
		settle();
		assertSame(asimov, dune.eGet(m.bookAuthor));
		stack.undo();
		settle();
		assertEquals("Frank Herbert", author.getText());
	}

	@Test
	void pagesAppearAndDisappearWithTheirConditions() {
		Page details = new Page("Details", List.of(Section.of(List.of(m.bookIsbn))),
				book -> book.eIsSet(m.bookPages));
		show(List.of(new Page("Book", List.of(m.bookTitle, m.bookPages)), details));
		assertEquals(List.of("Book"), tabs());
		enter(text(m.bookPages), "412");
		assertEquals(List.of("Book", "Details"), tabs());
		stack.undo();
		settle();
		assertEquals(List.of("Book"), tabs());
	}

	@Test
	void fieldsAreDisabledWhileTheResourceIsReadOnly() {
		show();
		assertTrue(text(m.bookTitle).isEnabled());
		domain.getResourceToReadOnlyMap().put(resource, true);
		control.update();
		assertFalse(text(m.bookTitle).isEnabled());
	}

	@Test
	void problemsAreShownBesideTheirFields() {
		form = new ObjectForm(dune, domain, List.of(new Page("Book", List.of(m.bookTitle, m.bookPages))), factory);
		form.setProblems((object, feature) -> feature == m.bookTitle ? "Title is too short" : null);
		control = new ObjectFormControl(shell, form);
		assertEquals("Title is too short", control.getValueField(field(m.bookTitle)).getProblem());
		assertNull(control.getValueField(field(m.bookPages)).getProblem());
		assertEquals("Title", NameCheckTest.name(text(m.bookTitle)));
		assertEquals("Title is too short", NameCheckTest.description(text(m.bookTitle)), "screen readers say it too");
		assertNull(NameCheckTest.description(text(m.bookPages)));
	}
}
