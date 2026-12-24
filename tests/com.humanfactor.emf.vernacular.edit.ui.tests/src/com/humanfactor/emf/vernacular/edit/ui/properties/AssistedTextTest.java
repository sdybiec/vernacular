/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.edit.ui.properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.provider.IItemPropertySource;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.jface.viewers.ICellEditorListener;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.assist.TextAssist.Proposal;
import com.humanfactor.emf.vernacular.edit.ui.TextComposer;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields;
import com.humanfactor.emf.vernacular.edit.ui.ValueFields.Commit;
import com.humanfactor.emf.vernacular.edit.value.EditedValue;
import com.humanfactor.emf.vernacular.edit.value.ValueEditor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

/** The list of completions below a field and a cell, driven by keys. */
class AssistedTextTest {

	private static final EClass NOTE = EcoreFactory.eINSTANCE.createEClass();
	private static final EAttribute PATH = EcoreFactory.eINSTANCE.createEAttribute();

	static {
		EPackage notes = EcoreFactory.eINSTANCE.createEPackage();
		notes.setName("notes");
		notes.setNsURI("test:assisted");
		NOTE.setName("Note");
		PATH.setName("path");
		PATH.setEType(EcorePackage.Literals.ESTRING);
		NOTE.getEStructuralFeatures().add(PATH);
		notes.getEClassifiers().add(NOTE);
	}

	private final EObject note = EcoreUtil.create(NOTE);
	private final ValueEditors editors = ValueEditors.empty().feature(PATH, ValueEditor.text().withAssist(
			(object, text, caret) -> {
				int step = text.lastIndexOf('.', caret - 1) + 1;
				return List.of("author", "authority", "title").stream()
						.filter(name -> name.startsWith(text.substring(step, caret)))
						.map(name -> text.substring(0, step) + name)
						.map(whole -> new Proposal(whole, whole.length(), whole.substring(step), null)).toList();
			}));
	private final List<Object> set = new ArrayList<>();
	private Shell shell;
	private Text other;

	@BeforeEach
	void setUp() {
		shell = new Shell(Display.getCurrent());
		shell.setLayout(new FillLayout(SWT.VERTICAL));
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
	}

	private Text field() {
		return field(editors);
	}

	private Text field(ValueEditors editors) {
		EditedValue editing = editors.edit(note, PATH);
		Text text = assertInstanceOf(Text.class, ValueFields.create(shell, new ValueFields.Binding() {
			@Override
			public EditedValue getEditing() {
				return editing;
			}

			@Override
			public Object getValue() {
				return note.eGet(PATH);
			}

			@Override
			public void setValue(Object value) {
				set.add(value);
				note.eSet(PATH, value);
			}

			@Override
			public String getText() {
				return editing.toText(getValue());
			}

			@Override
			public String setText(String text) {
				setValue(text);
				return null;
			}

			@Override
			public List<Object> getChoices() {
				return List.of();
			}
		}, String::valueOf, () -> {
		}, Commit.ON_LEAVE).getControl());
		show(text);
		return text;
	}

	private void show(Text text) {
		other = new Text(shell, SWT.BORDER);
		shell.setSize(400, 200);
		shell.open();
		shell.forceActive();
		until(() -> Display.getCurrent().getActiveShell() == shell);
		text.setFocus();
		until(text::isFocusControl);
		assertTrue(text.isFocusControl(), "the test needs the focus");
	}

	private static void until(BooleanSupplier condition) {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 3000;
		while (!condition.getAsBoolean() && System.currentTimeMillis() < end) {
			if (!display.readAndDispatch()) {
				try {
					Thread.sleep(5);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					return;
				}
			}
		}
		while (display.readAndDispatch()) {
			// what the condition led to
		}
	}

	/** Presses a key in a field: its listeners see it, and unless they refuse it, it does what it does in a text. */
	private static void press(Text text, int key) {
		press(text, SWT.NONE, key);
	}

	private static void press(Text text, int modifier, int key) {
		Event event = new Event();
		event.character = (char) key;
		event.keyCode = key;
		event.stateMask = modifier;
		text.notifyListeners(SWT.KeyDown, event);
		if (event.doit && key == SWT.CR) {
			text.notifyListeners(SWT.DefaultSelection, new Event());
		} else if (event.doit && key >= ' ' && modifier == SWT.NONE) {
			text.insert(String.valueOf((char) key));
		}
		boolean[] waited = { false };
		Display.getCurrent().timerExec(100, () -> waited[0] = true);
		until(() -> waited[0]);
	}

	/** What the list shows, or nothing if it isn't open. */
	private List<String> listed() {
		for (Shell child : Display.getCurrent().getShells()) {
			Table table = child == shell ? null : table(child);
			if (table != null) {
				// Its items are made as they are drawn.
				until(() -> table.isDisposed() || java.util.Arrays.stream(table.getItems())
						.noneMatch(item -> item.getText().isEmpty()));
				return table.isDisposed() ? List.of()
						: java.util.Arrays.stream(table.getItems()).map(item -> item.getText()).toList();
			}
		}
		return List.of();
	}

	private static Table table(org.eclipse.swt.widgets.Composite parent) {
		for (var child : parent.getChildren()) {
			if (child instanceof Table table) {
				return table;
			}
			if (child instanceof org.eclipse.swt.widgets.Composite composite && table(composite) != null) {
				return table(composite);
			}
		}
		return null;
	}

	@Test
	void ctrlSpaceListsAndEnterAccepts() {
		Text text = field();
		press(text, SWT.CTRL, ' ');
		assertEquals(List.of("author", "authority", "title"), listed());
		press(text, 't');
		assertEquals(List.of("title"), listed(), "typing narrows the list");
		press(text, SWT.CR);
		assertEquals("title", text.getText());
		assertEquals(5, text.getCaretPosition());
		assertEquals(List.of(), listed());
		assertEquals(List.of(), set, "accepting is still typing");
		press(text, SWT.CR);
		assertEquals(List.of("title"), set, "Enter without a list hands it over");
	}

	@Test
	void aDotListsWhatFollows() {
		Text text = field();
		text.setText("author");
		text.setSelection(6);
		press(text, '.');
		assertEquals(List.of("author", "authority", "title"), listed());
		press(text, SWT.ESC);
		assertEquals(List.of(), listed());
		assertEquals("author.", text.getText(), "Escape closes only the list");
	}

	@Test
	void leavingWhileTheListIsOpenHandsOverOnce() {
		Text text = field();
		press(text, 'a');
		press(text, SWT.CTRL, ' ');
		assertFalse(listed().isEmpty());
		assertEquals(List.of(), set);
		other.setFocus();
		until(() -> listed().isEmpty() && !set.isEmpty());
		assertEquals(List.of("a"), set);
		assertFalse(text.isFocusControl());
	}

	/** The same completion, with a dialog that makes the text. */
	private ValueEditors composed(TextComposer composer) {
		return ValueEditors.empty().feature(PATH, ValueEditor.custom(composer).withAssist(editors.find(PATH).getAssist()));
	}

	@Test
	void aComposedTextCanBeTypedOrMadeInItsDialog() {
		List<String> asked = new ArrayList<>();
		String[] made = { null };
		Text text = field(composed((shell, edited, now) -> {
			assertEquals(note, edited.getObject());
			asked.add(now);
			return made[0];
		}));
		press(text, SWT.CTRL, ' ');
		assertEquals(3, listed().size());
		press(text, SWT.ESC);
		press(text, 't');
		Button button = assertInstanceOf(Button.class, text.getParent().getChildren()[1]);
		button.notifyListeners(SWT.Selection, new Event());
		assertEquals(List.of("t"), asked, "what is typed so far");
		assertEquals("t", text.getText(), "it was cancelled");
		assertEquals(List.of(), set);
		made[0] = "title";
		button.notifyListeners(SWT.Selection, new Event());
		assertEquals("title", text.getText());
		assertEquals(List.of("title"), set, "what the dialog gives is handed over at once");
	}

	@Test
	void aCellHasTheSameList() {
		aCellCompletes(editors);
	}

	@Test
	void aCellEditsAComposedTextAsText() {
		aCellCompletes(composed((shell, edited, now) -> null));
	}

	private void aCellCompletes(ValueEditors editors) {
		var source = (IItemPropertySource) new ReflectiveItemProviderAdapterFactory().adapt(note, IItemPropertySource.class);
		var cell = ValueCellEditors.create(shell, editors, note, source.getPropertyDescriptor(note, PATH));
		Text text = assertInstanceOf(Text.class, cell.getControl());
		List<String> told = new ArrayList<>();
		cell.addListener(new ICellEditorListener() {
			@Override
			public void applyEditorValue() {
				told.add("apply " + cell.getValue());
			}

			@Override
			public void cancelEditor() {
				told.add("cancel");
			}

			@Override
			public void editorValueChanged(boolean oldValidState, boolean newValidState) {
			}
		});
		cell.setValue("");
		cell.activate();
		text.setVisible(true);
		show(text);
		press(text, SWT.CTRL, ' ');
		assertEquals(3, listed().size());
		press(text, SWT.ESC);
		assertEquals(List.of(), listed());
		assertEquals(List.of(), told, "Escape closes only the list");
		press(text, 't');
		press(text, SWT.CTRL, ' ');
		press(text, SWT.CR);
		assertEquals("title", text.getText());
		assertEquals(List.of(), told);
		press(text, SWT.CR);
		assertEquals("apply title", told.get(0));
	}
}
