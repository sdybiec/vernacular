/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.validation.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.XMLMemento;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsTable;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsTable.Grouping;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsView;

/** Runs the Model Problems view with an editor in a real workbench. */
@ExtendWith(NamedControls.class)
class ProblemsViewTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private IWorkbenchPage page;
	private ProblemsView view;
	private EObject library;
	private EObject dune;
	private EObject emma;

	@BeforeEach
	void setUp() throws Exception {
		page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		view = (ProblemsView) page.showView(ProblemsView.ID);
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		emma = m.newBook("Emma");
		m.books(library).addAll(List.of(dune, emma));
		dune.eSet(m.bookPages, 1000);
		emma.eSet(m.bookTitle, "");
	}

	@AfterEach
	void tearDown() {
		page.closeAllEditors(false);
		page.hideView(view);
		processEvents();
	}

	@Test
	void showsTheActiveEditorsProblems() throws Exception {
		assertEquals("No model selected", table().getSummary());
		openEditor();
		assertEquals("1 error, 1 warning", table().getSummary());
		assertEquals("Library", view.getContentDescription());

		page.closeAllEditors(false);
		processEvents();
		assertEquals("No model selected", table().getSummary());
	}

	@Test
	void openingAProblemSelectsItsElementInTheEditor() throws Exception {
		LibraryEditor editor = openEditor();
		page.activate(view);
		Problem pages = problem("pages");
		table().getViewer().setSelection(new StructuredSelection(pages));
		table().getViewer().getTree().notifyListeners(SWT.DefaultSelection, new Event());
		processEvents();
		assertSame(editor, page.getActivePart());
		assertEquals(List.of(dune), editor.getSelectedElements());
	}

	@Test
	void quickFixesRunOnTheEditorsCommandStack() throws Exception {
		LibraryEditor editor = openEditor();
		table().getViewer().setSelection(new StructuredSelection(problem("pages")));
		Menu menu = table().getViewer().getTree().getMenu();
		menu.notifyListeners(SWT.Show, new Event());
		assertEquals("Set Pages to 900", menu.getItem(0).getText());
		menu.getItem(0).notifyListeners(SWT.Selection, new Event());
		processEvents();

		assertEquals(900, dune.eGet(m.bookPages));
		assertEquals("1 error", table().getSummary());
		assertTrue(editor.getEditingDomain().getCommandStack().canUndo());

		editor.getEditingDomain().getCommandStack().undo();
		processEvents();
		assertEquals("1 error, 1 warning", table().getSummary());
	}

	@Test
	void canFollowTheEditorsSelection() throws Exception {
		LibraryEditor editor = openEditor();
		ActionContributionItem selectionOnly = null;
		for (IContributionItem item : view.getViewSite().getActionBars().getMenuManager().getItems()) {
			if (item instanceof ActionContributionItem action
					&& action.getAction().getText().startsWith("Show Only the Selected")) {
				selectionOnly = action;
			}
		}
		assertTrue(selectionOnly != null, "menu entry");
		selectionOnly.getAction().setChecked(true);
		selectionOnly.getAction().run();

		editor.selectReveal(new StructuredSelection(emma));
		processEvents();
		assertEquals(1, table().getShownProblems().size());
		assertEquals(Diagnostic.ERROR, table().getShownProblems().get(0).severity());

		editor.selectReveal(new StructuredSelection(library));
		processEvents();
		assertEquals(2, table().getShownProblems().size());

		selectionOnly.getAction().setChecked(false);
		selectionOnly.getAction().run();
		editor.selectReveal(new StructuredSelection(emma));
		processEvents();
		assertEquals(2, table().getShownProblems().size());
		assertFalse(table().getSummary().contains("shown"));
	}

	@Test
	void groupsFromTheViewMenuAndRemembersIt() throws Exception {
		openEditor();
		MenuManager groupBy = null;
		for (IContributionItem item : view.getViewSite().getActionBars().getMenuManager().getItems()) {
			if (item instanceof MenuManager menu && "Group By".equals(menu.getMenuText())) {
				groupBy = menu;
			}
		}
		assertTrue(groupBy != null, "Group By menu");
		List<String> names = new ArrayList<>();
		IAction rule = null;
		for (IContributionItem item : groupBy.getItems()) {
			IAction action = ((ActionContributionItem) item).getAction();
			names.add(action.getText());
			if (action.getText().equals("Rule")) {
				rule = action;
			}
		}
		assertEquals(List.of("None", "Rule", "Element"), names);

		rule.setChecked(true);
		rule.run();
		assertEquals(Grouping.RULE, table().getGrouping());
		assertEquals(List.of("pages", "title"), table().getGroups().stream().map(ProblemsTable.Group::key).toList());

		XMLMemento state = XMLMemento.createWriteRoot("view");
		view.saveState(state);
		assertEquals("RULE", state.getString("grouping"));

		view.setGrouping(Grouping.ELEMENT);
		assertFalse(rule.isChecked(), "the menu follows");
		// Emma's error is listed before Dune's warning.
		assertEquals(List.of(emma, dune), table().getGroups().stream().map(ProblemsTable.Group::key).toList());
		view.setGrouping(Grouping.NONE);
	}

	private LibraryEditor openEditor() throws Exception {
		ValidatorRegistry registry = new ValidatorRegistry().register(ClassValidator.of(m.book,
				Rules.notBlank("title", m.bookTitle),
				Rules.inRange("pages", m.bookPages, 0, 900, Diagnostic.WARNING, null)));
		LibraryEditor editor = (LibraryEditor) page.openEditor(new LibraryEditor.Input(library, registry),
				LibraryEditor.ID);
		processEvents();
		return editor;
	}

	private Problem problem(String ruleId) {
		return table().getInput().getProblems().stream().filter(p -> ruleId.equals(p.ruleId())).findFirst()
				.orElseThrow();
	}

	private ProblemsTable table() {
		return view.getTable();
	}

	private static void processEvents() {
		Display display = Display.getCurrent();
		while (display.readAndDispatch()) {
			// keep going
		}
	}
}
