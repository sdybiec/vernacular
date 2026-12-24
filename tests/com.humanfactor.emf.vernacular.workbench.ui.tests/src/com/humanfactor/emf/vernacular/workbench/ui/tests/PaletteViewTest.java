/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Scale;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.model.PaletteColor;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileNavigator;
import com.humanfactor.emf.vernacular.workbench.ui.PaletteView;
import com.humanfactor.emf.vernacular.workbench.ui.VernacularPerspective;

/** The palette of the model file being edited. */
class PaletteViewTest extends EditorTestCase {

	private static final String PALETTE = "<icons name=\"Shop\" image=\"icons/Shop.svg\"><icon><shape fill=\"orange\"/></icon></icons>"
			+ "<palette><colors name=\"orange\" value=\"#d95f02\"/><colors name=\"brown\" value=\"#a6761d\"/></palette>";

	private PaletteView view;
	private Table table;

	@BeforeEach
	void showPalette() throws Exception {
		List<Control> before = controls(page().getWorkbenchWindow().getShell(), new ArrayList<>());
		view = (PaletteView) page().showView(PaletteView.ID);
		settle();
		table = find(Table.class, before).getFirst();
	}

	@AfterEach
	void hidePalette() {
		page().hideView(view);
	}

	private <T extends Control> List<T> find(Class<T> type, List<Control> without) {
		return controls(page().getWorkbenchWindow().getShell(), new ArrayList<>()).stream()
				.filter(each -> !without.contains(each)).filter(type::isInstance).map(type::cast).toList();
	}

	private static List<Control> controls(Composite parent, List<Control> found) {
		for (Control child : parent.getChildren()) {
			found.add(child);
			if (child instanceof Composite composite) {
				controls(composite, found);
			}
		}
		return found;
	}

	private ModelFileEditor shop(String settings) throws Exception {
		file("model/shop.ecore", ecore("shop", "Shop", ""));
		return open(file("model/shop.vernacular", settings("shop", settings)));
	}

	private static VernacularModel model(ModelFileEditor editor) {
		return (VernacularModel) editor.getDocument().getRoot();
	}

	private ActionContributionItem action(String text) {
		for (var item : view.getViewSite().getActionBars().getToolBarManager().getItems()) {
			if (item instanceof ActionContributionItem contributed && contributed.getAction().getText().equals(text)) {
				return contributed;
			}
		}
		throw new AssertionError(text);
	}

	private void run(String text) {
		assertTrue(action(text).getAction().isEnabled(), text);
		action(text).getAction().run();
		settle();
	}

	private List<String> names() {
		return view.getColors().stream().map(PaletteColor::getName).toList();
	}

	private void check(int row) {
		TableItem item = table.getItem(row);
		item.setChecked(true);
		Event event = new Event();
		event.item = item;
		event.detail = SWT.CHECK;
		table.notifyListeners(SWT.Selection, event);
	}

	@Test
	void makesAPalette() throws Exception {
		assertEquals(PaletteView.NO_FILE, view.getNote());
		ModelFileEditor editor = shop("");
		assertTrue(view.getNote().startsWith("The application has no palette yet."), view.getNote());
		run("Generate Palette");
		assertEquals(8, view.getColors().size());
		assertEquals(8, table.getItemCount());
		assertTrue(editor.isDirty());
		editor.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals(List.of(), view.getColors());
		run("Add Color");
		run("Add Color");
		assertEquals(2, view.getColors().size());
		assertSame(view.getColors().get(1), view.getColor(), "the new one");
		run("Remove Color");
		run("Remove Color");
		assertEquals(0, model(editor).getPalette().getColors().size());
		assertFalse(action("Remove Color").getAction().isEnabled());
	}

	@Test
	void showsTheColorsAndWhatToKnowAboutThem() throws Exception {
		shop(PALETTE);
		assertEquals("orange", table.getItem(0).getText(0));
		assertEquals("#d95f02", table.getItem(0).getText(1));
		assertEquals("1", table.getItem(0).getText(2), "a class's icon");
		assertEquals("", table.getItem(1).getText(2));
		assertTrue(view.getAdvice().contains("orange and brown look alike with protanopia (ΔE 2)"), view.getAdvice());
	}

	@Test
	void keepsTheColorsThatAreChecked() throws Exception {
		ModelFileEditor editor = shop(PALETTE);
		check(0);
		run("Generate Palette");
		assertEquals("orange", names().getFirst());
		assertEquals("#d95f02", view.getColors().getFirst().getValue());
		assertNotEquals("#a6761d", view.getColors().get(1).getValue());
		assertEquals(2, view.getColors().size(), "as many as there were");
		assertEquals("orange", model(editor).getIcons().getFirst().getIcon().getShape().getFill());
		assertTrue(table.getItem(0).getChecked());
	}

	@Test
	void usesAKnownPalette() throws Exception {
		ModelFileEditor editor = shop(PALETTE);
		Menu menu = action("Use Palette").getAction().getMenuCreator().getMenu(table);
		assertEquals(List.of("Dark2 (8 colors)", "Set1 (9 colors)", "Set2 (8 colors)", "Paired (12 colors)"),
				shown(menu));
		menu.getItem(1).notifyListeners(SWT.Selection, new Event());
		settle();
		assertEquals(List.of("red", "blue", "green", "purple", "orange", "yellow", "brown", "pink", "gray"), names());
		assertEquals("red", model(editor).getIcons().getFirst().getIcon().getShape().getFill(), "the color in its place");
		assertEquals("Use Set1", editor.getEditingDomain().getCommandStack().getUndoCommand().getLabel());
		assertEquals(9, find(Spinner.class, List.of()).stream().mapToInt(Spinner::getSelection).max().orElseThrow());
	}

	private static List<String> shown(Menu menu) {
		menu.notifyListeners(SWT.Show, new Event());
		List<String> texts = new ArrayList<>();
		for (var item : menu.getItems()) {
			texts.add(item.getText());
		}
		return texts;
	}

	@Test
	void draggingASliderIsOneChange() throws Exception {
		ModelFileEditor editor = shop(PALETTE);
		Scale hue = find(Scale.class, List.of()).getFirst();
		assertEquals(26, hue.getSelection());
		for (int at = 30; at <= 120; at += 30) {
			hue.setSelection(at);
			hue.notifyListeners(SWT.Selection, new Event());
			Display.getCurrent().readAndDispatch();
		}
		assertEquals("#d95f02", view.getColor().getValue(), "it hasn't rested");
		Thread.sleep(450);
		settle();
		String green = view.getColor().getValue();
		assertEquals("#02d902", green);
		assertEquals(120, hue.getSelection());
		editor.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals("#d95f02", view.getColor().getValue());
		assertEquals(26, hue.getSelection());
		assertFalse(editor.isDirty(), "one change");
	}

	@Test
	void followsTheEditorAndTheEditorFollowsIt() throws Exception {
		ModelFileEditor editor = shop(PALETTE);
		view.setColor(view.getColors().get(1));
		page().activate(view);
		view.setColor(view.getColors().get(0));
		settle();
		assertSame(view.getColors().get(0), editor.getForm().getInput());
		// The editor's tree is the application's, so the palette is in the navigator.
		ModelFileNavigator navigator = (ModelFileNavigator) page().showView(ModelFileNavigator.ID);
		settle();
		navigator.selectReveal(new StructuredSelection(view.getColors().get(1)));
		settle();
		assertEquals("brown", view.getColor().getName());
		assertEquals(1, table.getSelectionIndex());
	}

	@Test
	void isInThePerspective() throws Exception {
		new VernacularPerspective() {
			{
				assertTrue(getBottomViewIds().contains(PaletteView.ID));
			}
		};
	}
}
