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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.humanfactor.emf.vernacular.ui.testing.NamedControls;
import com.humanfactor.emf.vernacular.validation.ClassValidator;
import com.humanfactor.emf.vernacular.validation.Rules;
import com.humanfactor.emf.vernacular.validation.ValidatorRegistry;
import com.humanfactor.emf.vernacular.validation.VernacularValidator;
import com.humanfactor.emf.vernacular.validation.fix.ModelChanges;
import com.humanfactor.emf.vernacular.validation.tests.LibraryModel;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList;
import com.humanfactor.emf.vernacular.validation.tracking.ProblemList.Problem;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsTable;
import com.humanfactor.emf.vernacular.validation.ui.ProblemsTable.Grouping;

/** Drives the problems table in a real SWT shell. Needs a display. */
@ExtendWith(NamedControls.class)
class ProblemsTableTest {

	private final LibraryModel m = LibraryModel.INSTANCE;
	private Display display;
	private Shell shell;
	private ProblemsTable table;
	private ValidationTracker tracker;
	private EObject library;
	private EObject dune;

	@BeforeEach
	void setUp() {
		display = Display.getDefault();
		shell = new Shell(display);
		shell.setLayout(new FillLayout());
		shell.setSize(800, 300);
		table = new ProblemsTable(shell);
		shell.open();

		ValidatorRegistry registry = new ValidatorRegistry().register(ClassValidator.of(m.book,
				Rules.notBlank("title", m.bookTitle),
				Rules.inRange("pages", m.bookPages, 0, 900, Diagnostic.WARNING, null)));
		VernacularValidator validator = new VernacularValidator(registry);
		validator.setStructuralChecks(false);
		tracker = new ValidationTracker(validator::validate);
		library = m.newLibrary("City");
		dune = m.newBook("Dune");
		m.books(library).add(dune);
		tracker.track(library);
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
		processEvents();
	}

	@Test
	void showsNothingWithoutInput() {
		assertEquals("No model selected", table.getSummary());
		assertEquals(0, rows().getItemCount());
	}

	@Test
	void showsProblemsWithSummaryAndColumns() {
		dune.eSet(m.bookTitle, "");
		dune.eSet(m.bookPages, 1000);
		table.setInput(new ProblemList(tracker));

		assertEquals("1 error, 1 warning", table.getSummary());
		assertEquals(2, rows().getItemCount());
		TreeItem first = rows().getItem(0);
		assertTrue(first.getText(0).contains("Title"), first.getText(0));
		assertEquals("Title", first.getText(2));
		assertEquals("title", first.getText(3));
		assertNotNull(first.getImage(0), "severity icon");
		assertEquals("pages", rows().getItem(1).getText(3));
	}

	@Test
	void refreshesOnceAfterModelChanges() {
		table.setInput(new ProblemList(tracker));
		assertEquals("No problems", table.getSummary());

		dune.eSet(m.bookTitle, " ");
		dune.eSet(m.bookPages, 1200);
		assertEquals(0, rows().getItemCount(), "refresh waits for the change to finish");
		processEvents();
		assertEquals(2, rows().getItemCount());
		assertEquals("1 error, 1 warning", table.getSummary());

		m.books(library).remove(dune);
		processEvents();
		assertEquals("No problems", table.getSummary());
	}

	@Test
	void usesItemProviderLabelsWhenGivenAnAdapterFactory() {
		ReflectiveItemProviderAdapterFactory adapterFactory = new ReflectiveItemProviderAdapterFactory();
		table.setAdapterFactory(adapterFactory);
		dune.eSet(m.bookPages, 1000);
		table.setInput(new ProblemList(tracker));
		assertEquals("Book Dune", rows().getItem(0).getText(1));
		assertNotNull(rows().getItem(0).getImage(1), "item provider icon");
		adapterFactory.dispose();
	}

	@Test
	void openingARowReportsItsProblem() {
		dune.eSet(m.bookTitle, "");
		table.setInput(new ProblemList(tracker));
		List<Problem> opened = new ArrayList<>();
		table.addOpenListener(opened::add);

		table.getViewer().setSelection(new StructuredSelection(table.getInput().getProblems().get(0)));
		rows().notifyListeners(SWT.DefaultSelection, new Event());
		assertEquals(1, opened.size());
		assertSame(dune, opened.get(0).object());
	}

	@Test
	void contextMenuOffersTheSelectedProblemsFixes() {
		dune.eSet(m.bookPages, 1000);
		table.setInput(new ProblemList(tracker));
		List<String> chosen = new ArrayList<>();
		table.setFixHandler((problem, fix) -> {
			chosen.add(fix.getLabel());
			fix.apply(ModelChanges.direct());
		});
		table.getViewer().setSelection(new StructuredSelection(table.getInput().getProblems().get(0)));

		MenuItem[] items = showMenu();
		assertEquals(1, items.length);
		assertEquals("Set Pages to 900", items[0].getText());
		items[0].notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("Set Pages to 900"), chosen);
		assertEquals(900, dune.eGet(m.bookPages));
		processEvents();
		assertEquals("No problems", table.getSummary());
	}

	@Test
	void contextMenuSaysWhenThereIsNoFix() {
		dune.eSet(m.bookTitle, "");
		table.setInput(new ProblemList(tracker));
		table.setFixHandler((problem, fix) -> {
		});
		table.getViewer().setSelection(new StructuredSelection(table.getInput().getProblems().get(0)));
		MenuItem[] items = showMenu();
		assertEquals(1, items.length);
		assertEquals("No quick fixes available", items[0].getText());
		assertFalse(items[0].isEnabled());
	}

	@Test
	void contextMenuIsEmptyWithoutAFixHandler() {
		dune.eSet(m.bookPages, 1000);
		table.setInput(new ProblemList(tracker));
		table.getViewer().setSelection(new StructuredSelection(table.getInput().getProblems().get(0)));
		assertEquals(0, showMenu().length);
	}

	@Test
	void filtersBySeverity() {
		dune.eSet(m.bookTitle, "");
		dune.eSet(m.bookPages, 1000);
		table.setInput(new ProblemList(tracker));
		table.setSeverityShown(Diagnostic.ERROR, false);
		assertEquals(1, rows().getItemCount());
		assertEquals("pages", rows().getItem(0).getText(3));
		assertEquals("1 error, 1 warning (1 of 2 shown)", table.getSummary());
		table.setSeverityShown(Diagnostic.ERROR, true);
		assertEquals(2, table.getShownProblems().size());
		assertEquals("1 error, 1 warning", table.getSummary());
	}

	@Test
	void filtersBySubtree() {
		EObject emma = m.newBook("Emma");
		m.books(library).add(emma);
		dune.eSet(m.bookPages, 1000);
		emma.eSet(m.bookPages, 2000);
		table.setInput(new ProblemList(tracker));

		table.setScope(emma);
		assertEquals(1, table.getShownProblems().size());
		assertSame(emma, table.getShownProblems().get(0).object());
		table.setScope(library);
		assertEquals(2, table.getShownProblems().size());
		table.setScope(null);
		assertEquals(2, table.getShownProblems().size());

		table.setScope(emma);
		emma.eSet(m.bookPages, 10);
		processEvents();
		assertEquals(0, table.getShownProblems().size());
		assertEquals("1 warning (0 of 1 shown)", table.getSummary());
	}

	@Test
	void groupsByRuleAndKeepsCollapsedGroupsCollapsed() {
		EObject emma = m.newBook("Emma");
		m.books(library).add(emma);
		dune.eSet(m.bookTitle, "");
		dune.eSet(m.bookPages, 1000);
		emma.eSet(m.bookPages, 2000);
		table.setInput(new ProblemList(tracker));

		table.setGrouping(Grouping.RULE);
		assertEquals(2, rows().getItemCount());
		TreeItem pages = rows().getItem(0);
		assertEquals("pages (2)", pages.getText(0));
		assertEquals("title (1)", rows().getItem(1).getText(0));
		assertTrue(pages.getExpanded(), "groups start expanded");
		assertEquals(2, pages.getItemCount());
		assertEquals("", pages.getText(3), "a group has no rule column");
		assertEquals("pages", pages.getItem(0).getText(3));
		assertEquals(List.of("pages", "pages", "title"),
				table.getShownProblems().stream().map(Problem::ruleId).toList());

		collapse(pages);
		emma.eSet(m.bookPages, 3000);
		processEvents();
		assertFalse(rows().getItem(0).getExpanded(), "still collapsed after a refresh");
		assertTrue(rows().getItem(1).getExpanded());

		Problem title = table.getShownProblems().get(2);
		dune.eSet(m.bookTitle, "Dune");
		processEvents();
		assertEquals(1, rows().getItemCount(), "the title group is gone");
		assertFalse(table.getShownProblems().contains(title));

		table.setGrouping(Grouping.NONE);
		assertEquals(2, rows().getItemCount());
		assertEquals(0, rows().getItem(0).getItemCount());
		assertTrue(table.getGroups().isEmpty());
	}

	@Test
	void groupsByElementInListOrder() {
		EObject emma = m.newBook("Emma");
		m.books(library).add(emma);
		dune.eSet(m.bookTitle, "");
		dune.eSet(m.bookPages, 1000);
		emma.eSet(m.bookPages, 2000);
		table.setInput(new ProblemList(tracker));
		table.setGrouping(Grouping.ELEMENT);

		List<ProblemsTable.Group> groups = table.getGroups();
		assertEquals(List.of(dune, emma), groups.stream().map(ProblemsTable.Group::key).toList());
		assertEquals(Diagnostic.ERROR, groups.get(0).severity());
		assertEquals(Diagnostic.WARNING, groups.get(1).severity());
		assertTrue(rows().getItem(0).getText(0).endsWith(" (2)"), rows().getItem(0).getText(0));
		assertEquals("", rows().getItem(0).getItem(0).getText(1), "children repeat no element");

		collapse(rows().getItem(1));
		Problem emmasPages = groups.get(1).problems().get(0);
		table.getViewer().setSelection(new StructuredSelection(emmasPages), true);
		assertEquals(List.of(emmasPages), table.getSelectedProblems(), "selecting reveals a collapsed problem");
	}

	@Test
	void opensAGroupByTogglingIt() {
		dune.eSet(m.bookPages, 1000);
		table.setInput(new ProblemList(tracker));
		table.setGrouping(Grouping.RULE);
		List<Problem> opened = new ArrayList<>();
		table.addOpenListener(opened::add);

		table.getViewer().setSelection(new StructuredSelection(table.getGroups().get(0)));
		rows().notifyListeners(SWT.DefaultSelection, new Event());
		assertFalse(rows().getItem(0).getExpanded());
		assertTrue(opened.isEmpty(), "a group is not a problem to open");
		dune.eSet(m.bookPages, 1100);
		processEvents();
		assertFalse(rows().getItem(0).getExpanded(), "remembered");
		rows().notifyListeners(SWT.DefaultSelection, new Event());
		assertTrue(rows().getItem(0).getExpanded());
	}

	@Test
	void disposingDetachesFromTheList() {
		ProblemList problems = new ProblemList(tracker);
		table.setInput(problems);
		shell.dispose();
		assertNull(table.getInput());
		dune.eSet(m.bookTitle, "");
		processEvents();
	}

	private MenuItem[] showMenu() {
		Menu menu = rows().getMenu();
		menu.notifyListeners(SWT.Show, new Event());
		return menu.getItems();
	}

	/** Collapses a row as the user does, so the viewer hears of it. */
	private void collapse(TreeItem item) {
		Event event = new Event();
		event.item = item;
		rows().notifyListeners(SWT.Collapse, event);
		item.setExpanded(false);
	}

	private Tree rows() {
		return table.getViewer().getTree();
	}

	private void processEvents() {
		while (display.readAndDispatch()) {
			// keep going
		}
	}
}
