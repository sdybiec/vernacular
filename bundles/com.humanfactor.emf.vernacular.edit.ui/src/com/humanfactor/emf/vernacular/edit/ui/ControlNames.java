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

import java.util.function.Supplier;

import org.eclipse.jface.action.LegacyActionTools;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;

import com.humanfactor.emf.vernacular.edit.ui.messages.Messages;

/**
 * Gives controls the names that screen readers say. A control takes its name
 * from a label only if that comes right before it in the same composite, and
 * then not on every platform, so tables, trees and fields with a button beside
 * them need one of their own. {@link NameCheck} finds the ones without.
 */
public final class ControlNames {

	private ControlNames() {
	}

	/** Names a control. */
	public static void set(Control control, String name) {
		set(control, () -> name);
	}

	/** Names a control as its label does now, without the label's mnemonic and colon. */
	public static void set(Control control, Label label) {
		set(control, () -> label.isDisposed() ? null : of(label.getText()));
	}

	/** Names a control whose name can change, such as the table of whatever is selected. */
	public static void set(Control control, Supplier<String> name) {
		control.getAccessible().addAccessibleListener(new AccessibleAdapter() {
			@Override
			public void getName(AccessibleEvent e) {
				// A table's or tree's rows ask here too, and have their text.
				if (e.childID == ACC.CHILDID_SELF) {
					String now = name.get();
					e.result = now == null || now.isBlank() ? e.result : now;
				}
			}
		});
	}

	/** Has a screen reader say something about a control after its name and value, such as what is wrong with it. */
	public static void describe(Control control, Supplier<String> description) {
		control.getAccessible().addAccessibleListener(new AccessibleAdapter() {
			@Override
			public void getDescription(AccessibleEvent e) {
				if (e.childID == ACC.CHILDID_SELF) {
					String now = description.get();
					e.result = now == null || now.isBlank() ? e.result : now;
				}
			}
		});
	}

	/**
	 * Names what a value is edited in, which may be a composite with the text and
	 * a button beside it: the text is named as the label, and the button with the
	 * label and what it does, as in {@code Due: Pick a day}.
	 */
	public static void setAll(Control editor, String label) {
		String name = label == null ? "" : of(label);
		if (name.isEmpty()) {
			return;
		}
		if (editor instanceof Button button) {
			boolean box = (button.getStyle() & SWT.CHECK) != 0;
			String does = NameCheck.isName(button.getText()) ? of(button.getText())
					: box ? null : NameCheck.isName(button.getToolTipText()) ? button.getToolTipText()
							: Messages.ControlNames_choose;
			set(button, does == null ? name : name + ": " + does);
		} else if (NameCheck.needsName(editor)) {
			set(editor, name);
		}
		if (editor instanceof Composite composite && !(editor instanceof Combo)) {
			for (Control child : composite.getChildren()) {
				setAll(child, label);
			}
		}
	}

	/** The name in a label's text: without its mnemonic and colon. */
	static String of(String label) {
		return LegacyActionTools.removeMnemonics(label).strip().replaceFirst("\\s*:$", "");
	}
}
