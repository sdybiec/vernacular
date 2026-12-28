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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.eclipse.jface.fieldassist.IContentProposal;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.humanfactor.emf.vernacular.edit.ui.ChoiceText;

/** The field that finds one of many choices, driven by keys. */
class ChoiceTextTest {

	private final List<Object> choices = new ArrayList<>(Arrays.asList(null, "Austen", "Austin", "Dumas"));
	private final List<Object> picked = new ArrayList<>();
	private Object value = "Dumas";
	private Shell shell;
	private Text text;
	private Text other;
	private ChoiceText choice;

	@BeforeEach
	void setUp() {
		shell = new Shell(Display.getCurrent());
		shell.setLayout(new FillLayout(SWT.VERTICAL));
		text = new Text(shell, SWT.BORDER);
		other = new Text(shell, SWT.BORDER);
		choice = ChoiceText.on(text, () -> choices, String::valueOf, () -> value, chosen -> {
			picked.add(chosen);
			value = chosen;
		}, () -> {
		});
		text.addListener(SWT.DefaultSelection, e -> settle());
		text.addListener(SWT.FocusOut, e -> settle());
		shell.setSize(400, 200);
		shell.open();
		shell.forceActive();
		until(() -> Display.getCurrent().getActiveShell() == shell);
		text.setFocus();
		until(text::isFocusControl);
		assertTrue(text.isFocusControl(), "the test needs the focus");
	}

	private void settle() {
		if (!choice.isOpen()) {
			choice.settle();
		}
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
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

	private void press(int modifier, int key) {
		Event event = new Event();
		event.character = key == SWT.ARROW_DOWN ? 0 : (char) key;
		event.keyCode = key;
		event.stateMask = modifier;
		text.notifyListeners(SWT.KeyDown, event);
		if (event.doit && key == SWT.CR) {
			text.notifyListeners(SWT.DefaultSelection, new Event());
		} else if (event.doit && key >= ' ' && modifier == SWT.NONE && event.character != 0) {
			text.insert(String.valueOf((char) key));
		}
		boolean[] waited = { false };
		Display.getCurrent().timerExec(100, () -> waited[0] = true);
		until(() -> waited[0]);
	}

	private void type(String typed) {
		text.selectAll();
		typed.chars().forEach(key -> press(SWT.NONE, key));
	}

	/** What the list shows, or nothing if it isn't open. */
	private List<String> listed() {
		for (Shell child : Display.getCurrent().getShells()) {
			Table table = child == shell ? null : table(child);
			if (table != null) {
				until(() -> table.isDisposed()
						|| Arrays.stream(table.getItems()).noneMatch(item -> item.getText().isEmpty()));
				return table.isDisposed() ? List.of()
						: Arrays.stream(table.getItems()).map(item -> item.getText()).toList();
			}
		}
		return List.of();
	}

	private static Table table(Composite parent) {
		for (Control child : parent.getChildren()) {
			if (child instanceof Table table) {
				return table;
			}
			if (child instanceof Composite composite && table(composite) != null) {
				return table(composite);
			}
		}
		return null;
	}

	@Test
	void typingListsWhatMatchesAndEnterPicksIt() {
		assertEquals("Dumas", text.getText());
		assertEquals(List.of(), listed(), "not before anything is typed");
		type("aus");
		assertEquals(List.of("Austen", "Austin"), listed());
		type("austi");
		assertEquals(List.of("Austin"), listed());
		press(SWT.NONE, SWT.CR);
		assertEquals(List.of("Austin"), picked);
		assertEquals("Austin", text.getText());
		assertEquals(List.of(), listed());
	}

	@Test
	void downListsEveryChoiceAndEscapeLeavesTheValue() {
		press(SWT.NONE, SWT.ARROW_DOWN);
		assertEquals(List.of("Austen", "Austin", "Dumas"), listed());
		press(SWT.NONE, SWT.ESC);
		assertEquals(List.of(), listed());
		press(SWT.CTRL, ' ');
		assertEquals(3, listed().size());
		press(SWT.NONE, SWT.ESC);
		assertEquals(List.of(), picked);
		assertEquals("Dumas", text.getText());
	}

	@Test
	void leavingPicksAWholeLabelOrNoneAndElseGoesBack() {
		type("AUSTEN");
		press(SWT.NONE, SWT.ESC);
		other.setFocus();
		until(() -> !picked.isEmpty());
		assertEquals(List.of("Austen"), picked);
		assertEquals("Austen", text.getText());

		text.setFocus();
		until(text::isFocusControl);
		type("nobody");
		assertEquals(List.of(), listed());
		other.setFocus();
		until(() -> text.getText().equals("Austen"));
		assertEquals("Austen", text.getText());
		assertEquals(1, picked.size());

		text.setFocus();
		until(text::isFocusControl);
		text.setText("");
		other.setFocus();
		until(() -> picked.size() == 2);
		assertEquals(Arrays.asList("Austen", null), picked);
	}

	@Test
	void emptyingGoesBackWhereThereMustBeAValue() {
		choices.remove(null);
		text.setText("");
		choice.settle();
		assertEquals("Dumas", text.getText());
		assertEquals(List.of(), picked);
	}

	@Test
	void refreshingFollowsTheValueAndTheChoicesButKeepsWhatIsTyped() {
		value = "Austen";
		choice.refresh();
		assertEquals("Austen", text.getText());
		choices.add("Duras");
		choice.refresh();
		assertEquals(2, choice.proposals("du").length);
		text.setText("du");
		choice.refresh();
		assertEquals("du", text.getText());
	}

	@Test
	void aLongListSaysHowManyMoreThereAre() {
		choices.clear();
		for (int i = 0; i < 1500; i++) {
			choices.add("Writer " + i);
		}
		choice.refresh();
		IContentProposal[] proposals = choice.proposals("writer");
		assertEquals(101, proposals.length);
		assertEquals("(1,400 more: type more of the name)", proposals[100].getLabel());
		assertInstanceOf(ChoiceText.ChoiceProposal.class, proposals[0]);
	}
}
