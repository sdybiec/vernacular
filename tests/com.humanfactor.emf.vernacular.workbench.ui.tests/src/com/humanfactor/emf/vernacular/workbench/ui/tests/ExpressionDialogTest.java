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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.model.ClassLanguage;
import com.humanfactor.emf.vernacular.model.DecoratorSettings;
import com.humanfactor.emf.vernacular.model.VernacularModel;
import com.humanfactor.emf.vernacular.model.VernacularPackage;
import com.humanfactor.emf.vernacular.workbench.NavigatorDesign.Place;
import com.humanfactor.emf.vernacular.workbench.ui.ModelFileEditor;
import com.humanfactor.emf.vernacular.workbench.ui.NavigatorDesignerView;

/** Composing Librarian's labels and conditions, from the editor's form and the Navigator Designer. */
class ExpressionDialogTest extends EditorTestCase {

	private static final VernacularPackage P = VernacularPackage.eINSTANCE;

	private ModelFileEditor editor;
	private Throwable failure;
	private boolean opened;

	private ClassLanguage book() throws Exception {
		editor = open(librarian());
		return ((VernacularModel) editor.getDocument().getRoot()).getLanguage().stream()
				.filter(each -> "Book".equals(each.getName())).findFirst().orElseThrow();
	}

	private static <T extends Control> List<T> all(Composite parent, Class<T> type) {
		List<T> found = new ArrayList<>();
		for (Control child : parent.getChildren()) {
			if (type.isInstance(child)) {
				found.add(type.cast(child));
			}
			if (child instanceof Composite composite) {
				found.addAll(all(composite, type));
			}
		}
		return found;
	}

	private static void press(Composite parent, String text) {
		Button button = all(parent, Button.class).stream().filter(each -> each.getText().replace("&", "").equals(text))
				.findFirst().orElseThrow(() -> new AssertionError(text));
		assertTrue(button.isEnabled(), text);
		button.notifyListeners(SWT.Selection, new Event());
	}

	/** Presses the button beside a setting's field, and does something in the dialog, which is closed after. */
	private void compose(EObject object, EStructuralFeature setting, Consumer<Shell> steps) {
		editor.getSite().getSelectionProvider().setSelection(new StructuredSelection(object));
		settle();
		Control field = editor.getForm().getFormControl()
				.getValueField(editor.getForm().getForm().getField(setting)).getControl();
		compose(field.getParent(), steps);
	}

	private void compose(Composite beside, Consumer<Shell> steps) {
		opened = false;
		failure = null;
		Display display = Display.getCurrent();
		List<Shell> before = List.of(display.getShells());
		display.timerExec(300, () -> {
			Shell dialog = Arrays.stream(display.getShells()).filter(each -> !before.contains(each) && each.getText().startsWith("Compose"))
					.findFirst().orElse(null);
			if (dialog == null) {
				return;
			}
			opened = true;
			try {
				steps.accept(dialog);
			} catch (Throwable e) {
				failure = e;
			}
			if (!dialog.isDisposed()) {
				dialog.close();
			}
		});
		press(beside, "...");
		settle();
		if (failure != null) {
			throw new AssertionError(failure.getMessage(), failure);
		}
		assertTrue(opened);
	}

	private static List<String> results(Shell dialog) {
		return Arrays.stream(all(dialog, Table.class).get(0).getItems()).map(item -> item.getText(1)).toList();
	}

	private static String message(Shell dialog) {
		return all(dialog, Label.class).get(1).getText();
	}

	private static boolean canAccept(Shell dialog) {
		return all(dialog, Button.class).stream().filter(each -> each.getText().replace("&", "").equals("OK")).findFirst()
				.orElseThrow().isEnabled();
	}

	/** Double-clicks something to insert. */
	private static void insert(Shell dialog, String name) {
		Tree tree = all(dialog, Tree.class).get(0);
		TreeItem item = Arrays.stream(tree.getItems()).filter(each -> each.getText().split(" ")[0].equals(name)).findFirst()
				.orElseThrow(() -> new AssertionError(name));
		tree.setSelection(item);
		tree.notifyListeners(SWT.Selection, new Event());
		tree.notifyListeners(SWT.DefaultSelection, new Event());
	}

	@Test
	void aLabelIsComposedWithTheResultInView() throws Exception {
		ClassLanguage book = book();
		String label = book.getLabel();
		compose(book, P.getClassLanguage_Label(), dialog -> {
			assertEquals("Compose Label", dialog.getText());
			assertEquals(List.of("Title 1 by Writer 1", "Title 2 by Writer 2", "Title 3 by Writer 3", "Title 4",
					"Title 5 by Writer 5", "(no text)"), results(dialog));
			assertNotNull(all(dialog, Table.class).get(0).getItem(0).getImage(0));
			Text text = all(dialog, Text.class).get(0);
			text.setText("");
			assertEquals("Without text, the setting is left out of the file.", message(dialog));
			assertEquals("", results(dialog).get(0));
			insert(dialog, "title");
			assertEquals("{title}", text.getText());
			assertEquals("Title 1", results(dialog).get(0));
			insert(dialog, "author");
			text.setSelection(7, 15);
			press(dialog, "Italic");
			assertEquals("{title}<italic>{author}</italic>", text.getText());
			assertEquals("Title 1Writer 1", results(dialog).get(0));
			text.setText("{titel}");
			assertTrue(message(dialog).contains("titel"), message(dialog));
			assertFalse(canAccept(dialog));
			assertEquals("", results(dialog).get(0));
			text.setText("{title}[ ({pages})]");
			assertEquals(label, book.getLabel(), "not before OK");
			press(dialog, "OK");
		});
		assertEquals("{title}[ ({pages})]", book.getLabel());
		editor.getDocument().getEditingDomain().getCommandStack().undo();
		assertEquals(label, book.getLabel());
		assertFalse(editor.isDirty(), "it is one command");

		compose(book, P.getClassLanguage_Tooltip(), dialog -> {
			assertFalse(all(dialog, Button.class).stream().anyMatch(each -> each.getText().equals("Bold")), "tooltips are plain");
			all(dialog, Text.class).get(0).setText("{author.bookCount}");
			assertEquals("The application's code computes bookCount, so the values here are made up.", message(dialog));
			press(dialog, "Cancel");
		});
		assertFalse(editor.isDirty());
	}

	@Test
	void aDecoratorShowsOnTheIconsThatMeetItsCondition() throws Exception {
		book();
		DecoratorSettings decorator = ((VernacularModel) editor.getDocument().getRoot()).getIcons().stream()
				.flatMap(each -> each.getDecorators().stream()).findFirst().orElseThrow();
		compose(decorator, P.getDecoratorSettings_Condition(), dialog -> {
			assertEquals("Compose Condition", dialog.getText());
			Text text = all(dialog, Text.class).get(0);
			text.setText("no author");
			assertEquals(List.of("No", "No", "No", "Yes", "No", "Yes"), results(dialog));
			TableItem[] items = all(dialog, Table.class).get(0).getItems();
			assertEquals(items[0].getImage(0), items[1].getImage(0));
			assertFalse(items[0].getImage(0).equals(items[3].getImage(0)), "it is on this one's icon");
			text.setSelection(text.getCharCount());
			insert(dialog, "isbn");
			press(dialog, "OK");
		});
		assertEquals("no author and isbn", decorator.getCondition());
	}

	@Test
	void theNavigatorDesignerComposesAGroupsLabelAndCompletesIt() throws Exception {
		NavigatorDesignerView view = (NavigatorDesignerView) page().showView(NavigatorDesignerView.ID);
		try {
			book();
			VernacularModel file = (VernacularModel) editor.getDocument().getRoot();
			var books = view.getDesign().getRoot().getEStructuralFeature("books");
			view.getViewer().setSelection(new StructuredSelection(new Place(1, (org.eclipse.emf.ecore.EReference) books)));
			settle();
			Composite settings = (Composite) view.getSettings();
			Text label = all(settings, Text.class).stream().filter(each -> String.valueOf(each.getToolTipText()).startsWith("What the group"))
					.findFirst().orElseThrow();
			compose(label.getParent(), dialog -> {
				insert(dialog, "books");
				assertEquals("0", results(dialog).get(1));
				all(dialog, Text.class).get(0).setText("Books ({books#})");
				press(dialog, "OK");
			});
			assertEquals("Books ({books#})", file.getNavigation().get(0).getFeatures().get(0).getGrouping().getLabel());

			// Typing starts a list of what can go there.
			page().activate(view);
			label.getShell().forceActive();
			settle();
			label.setFocus();
			label.setText("{");
			label.setSelection(1);
			List<Shell> before = List.of(Display.getCurrent().getShells());
			Event typed = new Event();
			typed.character = '{';
			label.notifyListeners(SWT.KeyDown, typed);
			settle();
			assertEquals(1, Arrays.stream(Display.getCurrent().getShells()).filter(each -> !before.contains(each)).count());
			label.setText("");
			label.notifyListeners(SWT.DefaultSelection, new Event());
			settle();
		} finally {
			page().hideView(view);
		}
	}
}
