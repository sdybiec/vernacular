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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.app.ui.ObjectFormPane;
import com.humanfactor.emf.vernacular.model.ClassIcons;
import com.humanfactor.emf.vernacular.model.IconDesign;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.validation.tracking.ValidationTracker;
import com.humanfactor.emf.vernacular.workbench.ui.IconDesignerView;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.PreviewView;
import com.humanfactor.emf.vernacular.workbench.ui.VernacularPerspective;

/** The icon designs of the model file being edited. */
class IconDesignerViewTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private IconDesignerView view;

	@BeforeEach
	void showIcons() throws Exception {
		view = (IconDesignerView) page().showView(IconDesignerView.ID);
		settle();
		view.setFocus();
	}

	@AfterEach
	void hideIcons() {
		page().hideView(view);
	}

	private IFile shop(String icons) throws Exception {
		file("model/shop.ecore", ecore("shop", "Shop", ""));
		return file("model/shop.vernacular", settings("shop", icons));
	}

	private ClassIcons shopIcons(ModelFileEditor editor) {
		return ((VernacularModel) editor.getDocument().getRoot()).getIcons().get(0);
	}

	private void run(String action) {
		for (var item : view.getViewSite().getActionBars().getToolBarManager().getItems()) {
			if (item instanceof ActionContributionItem contributed && contributed.getAction().getText().equals(action)) {
				IAction found = contributed.getAction();
				assertTrue(found.isEnabled(), action);
				found.run();
				settle();
				return;
			}
		}
		throw new AssertionError(action);
	}

	private void press(String text) {
		Button button = button(page().getWorkbenchWindow().getShell(), text);
		assertTrue(button.isEnabled(), text);
		button.notifyListeners(SWT.Selection, new Event());
		settle();
	}

	private static Button button(Composite parent, String text) {
		return controls(parent, new ArrayList<>()).stream().filter(Button.class::isInstance).map(Button.class::cast)
				.filter(each -> each.getText().replace("&", "").equals(text)).findFirst()
				.orElseThrow(() -> new AssertionError(text));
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

	private void type(String part, EAttribute feature, String typed) {
		ObjectFormPane form = view.getForm(part);
		Text text = (Text) form.getFormControl().getValueField(form.getForm().getField(feature)).getControl();
		text.setText(typed);
		text.notifyListeners(SWT.DefaultSelection, new Event());
		settle();
	}

	@Test
	void saysWhatToOpen() throws Exception {
		assertEquals(IconDesignerView.NO_FILE, view.getNote());
		ModelFileEditor editor = open(shop(""));
		assertTrue(view.getNote().startsWith("No icon has a design yet."), view.getNote());
		page().closeEditor(editor, false);
		settle();
		assertEquals(IconDesignerView.NO_FILE, view.getNote());
	}

	@Test
	void generatesDesignsAndSavingWritesTheImages() throws Exception {
		ModelFileEditor editor = open(shop(""));
		run("Generate Icons");
		assertEquals(List.of("Shop"), view.getIcons());
		assertEquals("Shop's icon, icons/Shop.svg, generated.", view.getNote());
		assertTrue(editor.isDirty());
		ValidationTracker tracker = editor.getDocument().getValidation().getTracker();
		assertEquals(List.of(), tracker.getObjectsWithProblems(), "saving makes the image");
		assertFalse(project.getFile("model/icons/Shop.svg").exists());

		editor.doSave(null);
		settle();
		assertFalse(editor.isDirty());
		String drawn = text(project.getFile("model/icons/Shop.svg"));
		assertTrue(drawn.contains("<svg"));
		assertTrue(project.getFile("model/icons/Shop-disabled.svg").exists());

		project.getFile("model/icons/Shop.svg").delete(true, null);
		run("Generate Icons");
		assertFalse(editor.isDirty(), "the designs are as they were");
		assertEquals(drawn, text(project.getFile("model/icons/Shop.svg")), "with nothing to save, it is written at once");

		editor.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals(List.of(), view.getIcons());
	}

	@Test
	void eachChangeIsOneCommandAndResetGivesThemUp() throws Exception {
		ModelFileEditor editor = open(shop(""));
		run("Generate Icons");
		IconDesign design = shopIcons(editor).getIcon();
		String fill = design.getShape().getFill();
		type("Shape", P.getShapeDesign_Fill(), "#123456");
		assertEquals("#123456", design.getShape().getFill());
		assertFalse(design.isGenerated());
		assertEquals("Shop's icon, icons/Shop.svg.", view.getNote());
		editor.getEditingDomain().getCommandStack().undo();
		settle();
		assertEquals(fill, design.getShape().getFill());
		assertTrue(design.isGenerated());
		editor.getEditingDomain().getCommandStack().redo();
		settle();

		run("Reset to Generated");
		assertEquals(fill, shopIcons(editor).getIcon().getShape().getFill());
		assertEquals("Shop's icon, icons/Shop.svg, generated.", view.getNote());
		assertSame(shopIcons(editor).getIcon().getShape(), view.getForm("Shape").getInput());
	}

	@Test
	void saysWhatIsWrongWithADesign() throws Exception {
		ModelFileEditor editor = open(shop(""));
		run("Generate Icons");
		type("Shape", P.getShapeDesign_Fill(), "tael");
		assertTrue(view.getNote().contains("It colors its shape tael, which is neither"), view.getNote());
		assertEquals(List.of(shopIcons(editor).getIcon()),
				editor.getDocument().getValidation().getTracker().getObjectsWithProblems());
	}

	@Test
	void addsAndRemovesParts() throws Exception {
		ModelFileEditor editor = open(shop("<icons name=\"Shop\"><icon/></icons>"));
		assertTrue(view.getNote().contains("It has neither a shape nor a figure."), view.getNote());
		IconDesign design = shopIcons(editor).getIcon();
		assertNull(view.getForm("Shape").getInput());
		press("Add Shape");
		assertEquals("#808080", design.getShape().getFill(), "there is no palette");
		assertSame(design.getShape(), view.getForm("Shape").getInput());
		assertFalse(button(page().getWorkbenchWindow().getShell(), "Add Shape").isEnabled());
		press("Add Figure");
		assertEquals("S", design.getFigure().getText());
		press("Add Badge");
		press("Add Badge");
		assertEquals(2, design.getBadges().size());
		assertSame(design.getBadges().get(1), view.getForm("Badge").getInput(), "the new one");
		press("Remove Badge");
		assertSame(design.getBadges().get(0), view.getForm("Badge").getInput());
		press("Remove Badge");
		press("Remove Figure");
		assertNull(design.getFigure());
		assertNull(view.getForm("Figure").getInput());
	}

	@Test
	void choosesAPictureInPlaceOfTheLetters() throws Exception {
		ModelFileEditor editor = open(shop(""));
		run("Generate Icons");
		Display display = Display.getCurrent();
		List<Throwable> failures = new ArrayList<>();
		display.asyncExec(() -> {
			Shell dialog = null;
			try {
				dialog = Arrays.stream(display.getShells()).filter(each -> each.getText().equals("Choose Picture"))
						.findFirst().orElseThrow();
				assertFalse(button(dialog, "OK").isEnabled(), "none is chosen");
				Text filter = (Text) controls(dialog, new ArrayList<>()).stream().filter(Text.class::isInstance).findFirst()
						.orElseThrow();
				filter.setText("shopping-cart");
				Control gallery = filter.getParent().getChildren()[1];
				settle();
				Event down = new Event();
				down.keyCode = SWT.ARROW_DOWN;
				gallery.notifyListeners(SWT.KeyDown, down);
				button(dialog, "OK").notifyListeners(SWT.Selection, new Event());
			} catch (Throwable e) {
				failures.add(e);
				if (dialog != null) {
					dialog.close();
				}
			}
		});
		Button choose = controls(page().getWorkbenchWindow().getShell(), new ArrayList<>()).stream()
				.filter(Button.class::isInstance).map(Button.class::cast)
				.filter(each -> each.getText().equals("Choose Picture...")).findFirst().orElseThrow();
		choose.notifyListeners(SWT.Selection, new Event());
		settle();
		assertEquals(List.of(), failures);
		IconDesign design = shopIcons(editor).getIcon();
		assertEquals("fontawesome/shopping-cart", design.getFigure().getFigure());
		assertNull(design.getFigure().getText());
		editor.getEditingDomain().getCommandStack().undo();
		assertNull(design.getFigure().getFigure());
		assertNotNull(design.getFigure().getText(), "one change");
	}

	@Test
	void followsTheEditorAndTheEditorFollowsIt() throws Exception {
		ModelFileEditor editor = open(librarian());
		assertTrue(view.getIcons().containsAll(List.of("Library", "Writer", "Book")), view.getIcons().toString());
		VernacularModel model = (VernacularModel) editor.getDocument().getRoot();
		ClassIcons writer = model.getIcons().stream().filter(each -> "Writer".equals(each.getName())).findFirst()
				.orElseThrow();
		page().activate(editor);
		EObject shape = writer.getIcon().getShape();
		editor.getViewer().setSelection(new StructuredSelection(shape), true);
		settle();
		if (editor.getViewer().getStructuredSelection().isEmpty()) {
			editor.selectReveal(new StructuredSelection(writer));
			settle();
		}
		assertSame(writer, view.getIcon().settings());

		ClassIcons book = model.getIcons().stream().filter(each -> "Book".equals(each.getName())).findFirst()
				.orElseThrow();
		page().activate(view);
		view.select(book, P.getClassIcons_Icon());
		settle();
		assertSame(book.getIcon(), editor.getForm().getInput());
	}

	@Test
	void thePreviewShowsDesignsBeforeTheyAreSaved() throws Exception {
		PreviewView preview = (PreviewView) page().showView(PreviewView.ID);
		ModelFileEditor editor = open(librarian());
		var item = preview.getViewer().getTree().getItem(0);
		byte[] before = item.getImage().getImageData().data;
		view.select(((VernacularModel) editor.getDocument().getRoot()).getIcons().stream()
				.filter(each -> "Writer".equals(each.getName())).findFirst().orElseThrow(), P.getClassIcons_Icon());
		settle();
		type("Shape", P.getShapeDesign_Fill(), "plum");
		byte[] after = preview.getViewer().getTree().getItem(0).getImage().getImageData().data;
		assertFalse(Arrays.equals(before, after));
		page().hideView(preview);
	}

	@Test
	void isInThePerspective() throws Exception {
		var before = page().getPerspective();
		page().setPerspective(page().getWorkbenchWindow().getWorkbench().getPerspectiveRegistry()
				.findPerspectiveWithId(VernacularPerspective.ID));
		settle();
		try {
			assertNotNull(page().findViewReference(IconDesignerView.ID));
		} finally {
			// Or it keeps its views, and what they show, for the tests that follow.
			page().closePerspective(page().getPerspective(), false, false);
			page().setPerspective(before);
		}
	}
}
