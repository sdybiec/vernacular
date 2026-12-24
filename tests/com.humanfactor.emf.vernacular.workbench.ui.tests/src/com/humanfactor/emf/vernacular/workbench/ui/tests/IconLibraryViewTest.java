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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IPageLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.humanfactor.emf.vernacular.icons.IconLibrary;
import com.humanfactor.emf.vernacular.icons.IconTarget;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.workbench.ui.IconDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.IconLibraryView;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.VernacularPerspective;

/** Folders of SVG icons, and using them in the application whose model file is edited. */
class IconLibraryViewTest extends EditorTestCase {

	private static final String DRAWN = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 48 48\">"
			+ "<circle cx=\"24\" cy=\"24\" r=\"%d\" fill=\"#3465a4\"/></svg>\n";

	@TempDir
	Path folder;

	private Path tango;
	private IconLibraryView view;

	@BeforeEach
	void showLibrary() throws Exception {
		tango = Files.createDirectories(folder.resolve("tango/actions")).getParent();
		Files.writeString(tango.resolve("actions/edit-find.svg"), DRAWN.formatted(20));
		Files.writeString(tango.resolve("actions/edit-undo.svg"), DRAWN.formatted(10));
		Files.writeString(tango.resolve("home.svg"), DRAWN.formatted(15));
		Files.writeString(tango.resolve("broken.svg"), "<svg xmlns=\"http://www.w3.org/2000/svg\"><circle");
		view = (IconLibraryView) page().showView(IconLibraryView.ID);
		settle();
	}

	@AfterEach
	void hideLibrary() {
		view.doSave(new NullProgressMonitor());
		while (view.getLibrary() != null) {
			action("Close Library").run();
		}
		page().hideView(view);
	}

	private IAction action(String text) {
		for (var item : view.getViewSite().getActionBars().getMenuManager().getItems()) {
			if (item instanceof ActionContributionItem contributed && contributed.getAction().getText().equals(text)) {
				return contributed.getAction();
			}
		}
		throw new AssertionError(text);
	}

	private void type(String field, String typed) {
		Text text = view.getField(field);
		text.setText(typed);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	private ModelFileEditor openShop() throws Exception {
		file("model/shop.ecore", ecore("shop", "Shop", ""));
		return open(file("model/shop.vernacular", settings("shop", "")));
	}

	private void useForShop() {
		IconTarget target = view.getTargets().stream().filter(each -> each.what().equals("Shop's icon")).findFirst()
				.orElseThrow();
		view.useFor(target);
		settle();
	}

	private static ClassIcons shopIcons(ModelFileEditor editor) {
		return ((VernacularModel) editor.getDocument().getRoot()).getIcons().get(0);
	}

	@Test
	void showsTheIconsOfAFolder() throws Exception {
		assertEquals(IconLibraryView.NO_LIBRARY, view.getNote());
		view.open(tango);
		settle();
		assertEquals(List.of("broken.svg", "home.svg", "actions/edit-find.svg", "actions/edit-undo.svg"), view.getIcons());
		assertEquals("4 icons. Open a Vernacular model file to use icons in its application.", view.getNote());
		view.select("actions/edit-find.svg");
		assertEquals("edit-find", view.getField("Name").getText());
		view.open(folder.resolve("none"));
		assertTrue(view.getNote().startsWith("The icon library " + folder.resolve("none") + " can't be opened"), view.getNote());
		assertEquals("tango", view.getLibrary().getName());
	}

	@Test
	void savesWhatIsSaidAboutIcons() throws Exception {
		view.open(tango);
		view.select("actions/edit-find.svg");
		type("Categories", "Actions, Search");
		type("License", "CC0-1.0");
		assertTrue(view.isDirty());
		assertTrue(action("Save Library").isEnabled());
		view.getField("Source").setText("Tango");
		view.select("home.svg");
		assertEquals("", view.getField("License").getText());
		assertEquals("Tango", view.getLibrary().getIcons().get(2).getSource(), "taken when another icon is selected");
		view.describeShown("", "MIT", List.of("Desktop"), List.of());
		view.doSave(new NullProgressMonitor());
		assertFalse(view.isDirty());
		var saved = IconLibrary.open(tango).getIcons();
		assertEquals(List.of("Actions", "Search", "Desktop"), saved.get(2).getCategories());
		assertEquals("Tango", saved.get(2).getSource());
		assertEquals(List.of("MIT", "MIT", "MIT", "MIT"), saved.stream().map(each -> each.getLicense()).toList());
	}

	@Test
	void opensTheLibrariesAgain() throws Exception {
		Path other = Files.createDirectories(folder.resolve("other"));
		view.open(tango);
		view.open(other);
		assertTrue(view.getNote().startsWith("There are no SVG icons in " + other), view.getNote());
		view.open(tango);
		page().hideView(view);
		view = (IconLibraryView) page().showView(IconLibraryView.ID);
		settle();
		assertEquals("tango", view.getLibrary().getName());
		assertEquals(4, view.getIcons().size());
	}

	@Test
	void usesAnIconInTheApplication() throws Exception {
		ModelFileEditor editor = openShop();
		view.open(tango);
		view.select("actions/edit-find.svg");
		type("License", "CC0-1.0");
		useForShop();

		assertTrue(editor.isDirty());
		assertEquals("icons/edit-find.svg", shopIcons(editor).getImage());
		assertEquals("CC0-1.0", shopIcons(editor).getIcon().getLibrary().getLicense());
		IFile copy = project.getFile("model/icons/edit-find.svg");
		assertTrue(copy.exists());
		assertTrue(text(copy).contains("width=\"16\" height=\"16\""), text(copy));
		editor.doSave(new NullProgressMonitor());
		settle();
		assertTrue(text(project.getFile("model/icons/icon-licenses.txt")).contains("License: CC0-1.0"));

		editor.getDocument().getEditingDomain().getCommandStack().undo();
		settle();
		assertTrue(((VernacularModel) editor.getDocument().getRoot()).getIcons().isEmpty());
	}

	@Test
	void anIconDroppedOnADesignReplacesItAndCanBeDrawnInstead() throws Exception {
		IconDesignerView designer = (IconDesignerView) page().showView(IconDesignerView.ID);
		ModelFileEditor editor = openShop();
		view.open(tango);
		view.select("home.svg");
		useForShop();
		view.select("actions/edit-undo.svg");
		designer.use(view.getIcon(), designer.getIcon());
		settle();
		assertEquals("icons/edit-undo.svg", shopIcons(editor).getImage());
		assertEquals("Shop's icon, icons/edit-undo.svg. From a library: tango/actions/edit-undo.svg. Nobody has said its license.",
				designer.getNote());

		Button draw = button(page().getWorkbenchWindow().getShell(), "Draw Instead");
		assertTrue(draw.isEnabled());
		assertFalse(button(page().getWorkbenchWindow().getShell(), "Add Shape").isEnabled());
		draw.notifyListeners(SWT.Selection, new Event());
		settle();
		assertNull(shopIcons(editor).getIcon().getLibrary());
		assertNotNull(shopIcons(editor).getIcon().getShape());
		assertEquals("icons/Shop.svg", shopIcons(editor).getImage());
		page().hideView(designer);
	}

	@Test
	void isInThePerspective() {
		new VernacularPerspective() {
			@Override
			public void createInitialLayout(IPageLayout layout) {
				// only the views' names are of interest
			}

			void check() {
				assertTrue(getBottomViewIds().contains(IconLibraryView.ID));
			}
		}.check();
	}

	private static Button button(Composite parent, String text) {
		return controls(parent, new ArrayList<>()).stream().filter(Button.class::isInstance).map(Button.class::cast)
				.filter(each -> each.getText().equals(text)).findFirst().orElseThrow(() -> new AssertionError(text));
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
}
