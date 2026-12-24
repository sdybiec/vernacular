/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.workbench.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/** Asks what to say about many icons of a library at once, such as those of a set with one license. */
final class ShownIconsDialog extends TitleAreaDialog {

	private final int count;
	private final Map<String, Text> fields = new LinkedHashMap<>();
	private final Map<String, String> values = new LinkedHashMap<>();

	ShownIconsDialog(Shell shell, int count) {
		super(shell);
		this.count = count;
	}

	/** What was typed in the field {@code Source}, {@code License}, {@code Categories} or {@code Tags}. */
	String get(String field) {
		return values.getOrDefault(field, "").strip();
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText("Describe Shown Icons");
	}

	@Override
	protected boolean isResizable() {
		return true;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		setTitle("Describe " + count + (count == 1 ? " icon" : " icons"));
		setMessage("A source or license replaces what each icon has; categories and tags are added. What is left empty stays as it is.");
		Composite area = new Composite((Composite) super.createDialogArea(parent), SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(area);
		for (String name : List.of("Source", "License", "Categories", "Tags")) {
			new Label(area, SWT.NONE).setText(name + ":");
			Text field = new Text(area, SWT.BORDER);
			GridDataFactory.fillDefaults().grab(true, false).applyTo(field);
			fields.put(name, field);
		}
		GridLayoutFactory.swtDefaults().numColumns(2).margins(10, 10).applyTo(area);
		return area;
	}

	@Override
	protected void okPressed() {
		fields.forEach((name, field) -> values.put(name, field.getText()));
		super.okPressed();
	}

	/** The words between commas. */
	static List<String> words(String text) {
		List<String> words = new ArrayList<>(List.of(text.split(",")));
		words.replaceAll(String::strip);
		words.removeIf(String::isEmpty);
		return words;
	}
}
