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

import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.accessibility.AccessibleListener;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Spinner;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class NameCheckTest {

	private Shell shell;

	@BeforeEach
	void setUp() {
		shell = new Shell(Display.getCurrent());
	}

	@AfterEach
	void tearDown() {
		shell.dispose();
	}

	/** What a control's listeners give as its name, as SWT asks them. */
	public static String name(Control control) {
		AccessibleEvent event = new AccessibleEvent(control.getAccessible());
		event.childID = ACC.CHILDID_SELF;
		for (AccessibleListener listener : NameCheck.listeners(control)) {
			listener.getName(event);
		}
		return event.result;
	}

	static String description(Control control) {
		AccessibleEvent event = new AccessibleEvent(control.getAccessible());
		event.childID = ACC.CHILDID_SELF;
		for (AccessibleListener listener : NameCheck.listeners(control)) {
			listener.getDescription(event);
		}
		return event.result;
	}

	private void label(String text) {
		new Label(shell, SWT.NONE).setText(text);
	}

	@Test
	void findsEveryKindOfControlWithoutAName() {
		new Text(shell, SWT.BORDER);
		new Combo(shell, SWT.READ_ONLY);
		new CCombo(shell, SWT.READ_ONLY);
		new Spinner(shell, SWT.NONE);
		new Table(shell, SWT.NONE);
		new Tree(shell, SWT.NONE);
		new Canvas(shell, SWT.NONE);
		new Button(shell, SWT.PUSH).setText("...");
		new Button(shell, SWT.PUSH).setText("OK");
		ToolBar bar = new ToolBar(shell, SWT.NONE);
		new ToolItem(bar, SWT.SEPARATOR);
		new ToolItem(bar, SWT.PUSH);
		new ToolItem(bar, SWT.PUSH).setToolTipText("Refresh");
		assertEquals(List.of("Text in Shell", "Combo in Shell", "CCombo in Shell", "Spinner in Shell", "Table in Shell",
				"Tree in Shell", "Canvas in Shell", "Button in Shell", "ToolItem in ToolBar in Shell"),
				NameCheck.unnamed(shell));
	}

	@Test
	void theLabelRightBeforeAControlNamesIt() {
		label("&Name:");
		new Text(shell, SWT.BORDER);
		assertEquals(List.of(), NameCheck.unnamed(shell));

		label("Due:");
		Composite both = new Composite(shell, SWT.NONE);
		Text due = new Text(both, SWT.BORDER);
		Button pick = new Button(both, SWT.PUSH);
		pick.setText("...");
		pick.setToolTipText("Pick a day");
		assertEquals(List.of("Text in Shell", "Button in Shell"), NameCheck.unnamed(shell),
				"not a label beside what the control is in");
		ControlNames.setAll(both, "&Due:");
		assertEquals(List.of(), NameCheck.unnamed(shell));
		assertEquals("Due", name(due));
		assertEquals("Due: Pick a day", name(pick));
	}

	@Test
	void watchingChecksWhatOpensUntilItCloses() {
		new Text(shell, SWT.BORDER);
		NameCheck names = NameCheck.watch(Display.getCurrent());
		Shell closed = new Shell(shell);
		closed.setText("Closed");
		new Table(closed, SWT.NONE);
		closed.dispose();
		new Tree(shell, SWT.NONE);
		assertEquals(List.of("Table in Shell \"Closed\" in Shell", "Tree in Shell"), names.finish(),
				"but not what was there before");
		new Table(shell, SWT.NONE).dispose();
		assertEquals(2, names.finish().size(), "and nothing after it finished");
	}

	@Test
	void aNameIsForTheControlNotItsRows() {
		Table table = new Table(shell, SWT.NONE);
		ControlNames.set(table, "People");
		assertEquals("People", name(table));
		AccessibleEvent row = new AccessibleEvent(table.getAccessible());
		row.childID = 0;
		row.result = "Ann";
		NameCheck.listeners(table).forEach(listener -> listener.getName(row));
		assertEquals("Ann", row.result);
	}
}
