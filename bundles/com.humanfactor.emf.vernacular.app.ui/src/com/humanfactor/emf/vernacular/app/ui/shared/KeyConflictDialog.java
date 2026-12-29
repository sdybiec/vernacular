/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui.shared;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.bindery.core.EDocumentKeyConflict.Resolution;

import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices.Row;

/**
 * Lists each key that several objects share, with the features in which they
 * differ, and lets the user keep all of them, mine or theirs. Resolve applies
 * the choices made and leaves the other duplicates for later.
 */
public class KeyConflictDialog extends TitleAreaDialog {

	/** A feature in which a duplicate's objects differ, below its row. */
	private record Difference(Row row, ConflictChoices.Feature feature) {
	}

	private final KeyConflictChoices choices;
	private final String documentName;
	private final Map<Resolution, Button> keep = new EnumMap<>(Resolution.class);
	private TreeViewer viewer;
	private Label note;

	public KeyConflictDialog(Shell parent, KeyConflictChoices choices, String documentName) {
		super(parent);
		this.choices = choices;
		this.documentName = documentName;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText("Duplicate Keys");
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle("Objects with the same key");
		setMessage("Some objects in " + documentName + " have the same key. Choose which to keep, then commit again. "
				+ "Or cancel, and give one of them another key.");

		Composite body = new Composite(area, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(body);
		GridLayoutFactory.swtDefaults().numColumns(2).applyTo(body);
		viewer = new TreeViewer(body, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI);
		viewer.getTree().setHeaderVisible(true);
		viewer.getTree().setLinesVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).hint(660, 260).applyTo(viewer.getTree());
		column("Key", 150, Row::key, ConflictChoices.Feature::name);
		column("In", 150, Row::in, feature -> "");
		column("Mine", 130, Row::mine, ConflictChoices.Feature::mine);
		column("Theirs", 130, Row::theirs, ConflictChoices.Feature::theirs);
		column("Keep", 90, row -> {
			Resolution choice = choices.getChoice(row);
			return choice == null ? "Undecided" : switch (choice) {
			case KEEP_ALL -> "All";
			case KEEP_MINE -> "Mine";
			case KEEP_THEIRS -> "Theirs";
			case COMBINE -> "Combined";
			};
		}, feature -> "");

		Composite buttons = new Composite(body, SWT.NONE);
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.BEGINNING).applyTo(buttons);
		GridLayoutFactory.fillDefaults().applyTo(buttons);
		button(buttons, "Keep &All", Resolution.KEEP_ALL);
		button(buttons, "Keep &Mine", Resolution.KEEP_MINE);
		button(buttons, "Keep &Theirs", Resolution.KEEP_THEIRS);

		note = new Label(body, SWT.WRAP);
		GridDataFactory.fillDefaults().span(2, 1).grab(true, false).hint(660, 3 * note.computeSize(SWT.DEFAULT,
				SWT.DEFAULT).y).applyTo(note);

		viewer.setContentProvider(new ITreeContentProvider() {
			@Override
			public Object[] getElements(Object input) {
				return choices.getRows().toArray();
			}

			@Override
			public Object[] getChildren(Object element) {
				return element instanceof Row row
						? row.features().stream().map(feature -> new Difference(row, feature)).toArray()
						: new Object[0];
			}

			@Override
			public Object getParent(Object element) {
				return element instanceof Difference difference ? difference.row() : null;
			}

			@Override
			public boolean hasChildren(Object element) {
				return element instanceof Row row && !row.features().isEmpty();
			}
		});
		viewer.addSelectionChangedListener(event -> showSelected());
		viewer.setInput(choices);
		viewer.expandAll();
		if (!choices.getRows().isEmpty()) {
			viewer.setSelection(new StructuredSelection(choices.getRows().get(0)));
		}
		showSelected();
		return area;
	}

	private void column(String title, int width, Function<Row, String> rowText,
			Function<ConflictChoices.Feature, String> featureText) {
		TreeViewerColumn column = new TreeViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof Row row ? rowText.apply(row)
						: element instanceof Difference difference ? featureText.apply(difference.feature()) : "";
			}
		});
	}

	private void button(Composite parent, String text, Resolution resolution) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(text);
		setButtonLayoutData(button);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(button);
		button.addListener(SWT.Selection, event -> {
			for (Row row : selected()) {
				choices.choose(row, resolution);
				viewer.update(row, null);
			}
			enableResolve();
		});
		keep.put(resolution, button);
	}

	/** The duplicates selected, by themselves or by one of their features. */
	private List<Row> selected() {
		List<Row> rows = new ArrayList<>();
		for (Object element : viewer.getStructuredSelection().toList()) {
			Row row = element instanceof Difference difference ? difference.row() : (Row) element;
			if (!rows.contains(row)) {
				rows.add(row);
			}
		}
		return rows;
	}

	private void showSelected() {
		List<Row> rows = selected();
		keep.forEach((resolution, button) -> button
				.setEnabled(!rows.isEmpty() && rows.stream().allMatch(row -> choices.canChoose(row, resolution))));
		note.setText(rows.size() == 1 ? choices.getNote(rows.get(0)) : "");
	}

	private void enableResolve() {
		getButton(IDialogConstants.OK_ID).setEnabled(!choices.getChoices().isEmpty());
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, "Resolve", true);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
		enableResolve();
	}
}
