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
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.bindery.core.EDocumentKeyConflict.Resolution;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices.Row;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices.Value;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/**
 * Lists each key that several objects share, with the features in which they
 * differ, and lets the user keep all of them, mine or theirs, or combine them.
 * While a duplicate is to be combined, only what the user has to choose or
 * would lose is listed below it, and Resolve waits until all of it is chosen.
 * Resolve applies the choices made and leaves the other duplicates for later.
 */
public class KeyConflictDialog extends TitleAreaDialog {

	/** A feature in which a duplicate's objects differ, below its row. */
	private record Difference(Row row, ConflictChoices.Feature feature) {
	}

	/** What a duplicate's objects differ in when they are combined, below its row. */
	private record Taking(Row row, Value value) {
	}

	private final KeyConflictChoices choices;
	private final String documentName;
	private final Map<Resolution, Button> keep = new EnumMap<>(Resolution.class);
	private TreeViewer viewer;
	private Composite takes;
	private Row taking;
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
		shell.setText(Messages.KeyConflictDialog_duplicateKeys);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(Messages.KeyConflictDialog_objectsWithTheSameKey);
		setMessage(NLS.bind(Messages.KeyConflictDialog_message, documentName));

		Composite body = new Composite(area, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(body);
		GridLayoutFactory.swtDefaults().numColumns(2).applyTo(body);
		viewer = new TreeViewer(body, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI);
		ControlNames.set(viewer.getTree(), Messages.KeyConflictDialog_duplicates);
		viewer.getTree().setHeaderVisible(true);
		viewer.getTree().setLinesVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).hint(660, 260).applyTo(viewer.getTree());
		column(Messages.KeyConflictDialog_key, 150, Row::key, ConflictChoices.Feature::name, (row, value) -> value.name());
		column(Messages.KeyConflictDialog_in, 150, Row::in, feature -> "", (row, value) -> "");
		column(Messages.KeyConflictDialog_mine, 130, Row::mine, ConflictChoices.Feature::mine, (row, value) -> value.mine());
		column(Messages.KeyConflictDialog_theirs, 130, Row::theirs, ConflictChoices.Feature::theirs, (row,
				value) -> value.theirs());
		column(Messages.KeyConflictDialog_keep, 120, row -> {
			Resolution choice = choices.getChoice(row);
			return choice == null ? Messages.KeyConflictDialog_undecided : switch (choice) {
			case KEEP_ALL -> Messages.KeyConflictDialog_all;
			case KEEP_MINE -> Messages.KeyConflictDialog_mine;
			case KEEP_THEIRS -> Messages.KeyConflictDialog_theirs;
			case COMBINE -> choices.isIncomplete(row) ? Messages.KeyConflictDialog_valuesUndecided
					: Messages.KeyConflictDialog_combined;
			};
		}, feature -> "", (row, value) -> {
			EObject taken = choices.getTaken(row, value);
			return value.readOnly() ? Messages.KeyConflictDialog_cantBeChanged : taken == null
					? Messages.KeyConflictDialog_undecided : choices.getWhose(row, taken);
		});

		Composite buttons = new Composite(body, SWT.NONE);
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.BEGINNING).applyTo(buttons);
		GridLayoutFactory.fillDefaults().applyTo(buttons);
		button(buttons, Messages.KeyConflictDialog_keepAll, Resolution.KEEP_ALL);
		button(buttons, Messages.KeyConflictDialog_keepMine, Resolution.KEEP_MINE);
		button(buttons, Messages.KeyConflictDialog_keepTheirs, Resolution.KEEP_THEIRS);
		button(buttons, Messages.KeyConflictDialog_combine, Resolution.COMBINE);
		takes = new Composite(buttons, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, false).indent(0, 8).applyTo(takes);
		GridLayoutFactory.fillDefaults().applyTo(takes);

		note = new Label(body, SWT.WRAP);
		GridDataFactory.fillDefaults().span(2, 1).grab(true, false).hint(660, 5 * note.computeSize(SWT.DEFAULT,
				SWT.DEFAULT).y).applyTo(note);

		viewer.setContentProvider(new ITreeContentProvider() {
			@Override
			public Object[] getElements(Object input) {
				return choices.getRows().toArray();
			}

			@Override
			public Object[] getChildren(Object element) {
				return element instanceof Row row ? below(row).toArray() : new Object[0];
			}

			@Override
			public Object getParent(Object element) {
				return element instanceof Row ? null : row(element);
			}

			@Override
			public boolean hasChildren(Object element) {
				return element instanceof Row row && below(row).findAny().isPresent();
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

	/** What is listed below a duplicate: its values to take while it is to be combined, or else all that differs. */
	private Stream<Object> below(Row row) {
		return choices.getChoice(row) == Resolution.COMBINE
				? choices.getValues(row).stream().map(value -> new Taking(row, value))
				: row.features().stream().map(feature -> new Difference(row, feature));
	}

	private void column(String title, int width, Function<Row, String> rowText,
			Function<ConflictChoices.Feature, String> featureText, BiFunction<Row, Value, String> valueText) {
		TreeViewerColumn column = new TreeViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof Row row ? rowText.apply(row)
						: element instanceof Difference difference ? featureText.apply(difference.feature())
								: element instanceof Taking value ? valueText.apply(value.row(), value.value()) : "";
			}
		});
	}

	private void button(Composite parent, String text, Resolution resolution) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(text);
		setButtonLayoutData(button);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(button);
		button.addListener(SWT.Selection, event -> {
			List<Row> rows = selected();
			for (Row row : rows) {
				choices.choose(row, resolution);
				viewer.refresh(row);
				viewer.expandToLevel(row, 1);
			}
			// The rows below a duplicate can be others now. Combining goes on to the first value to choose.
			viewer.setSelection(rows.size() == 1 && choices.isIncomplete(rows.get(0))
					? new StructuredSelection(undecided(rows.get(0)))
					: new StructuredSelection(rows), true);
			showSelected();
			enableResolve();
		});
		keep.put(resolution, button);
	}

	/** The duplicates selected, by themselves or by one of their features. */
	private List<Row> selected() {
		List<Row> rows = new ArrayList<>();
		for (Object element : viewer.getStructuredSelection().toList()) {
			Row row = row(element);
			if (!rows.contains(row)) {
				rows.add(row);
			}
		}
		return rows;
	}

	private static Row row(Object element) {
		return element instanceof Difference difference ? difference.row()
				: element instanceof Taking value ? value.row() : (Row) element;
	}

	/** The first value of a duplicate to combine that the user has yet to choose. */
	private Taking undecided(Row row) {
		return choices.getValues(row).stream()
				.filter(value -> !value.readOnly() && choices.getTaken(row, value) == null).findFirst()
				.map(value -> new Taking(row, value)).orElse(null);
	}

	/** The values selected of the duplicate that {@link #takes} is for. */
	private List<Value> selectedValues() {
		return Arrays.stream(viewer.getStructuredSelection().toArray()).filter(Taking.class::isInstance)
				.map(Taking.class::cast).filter(value -> value.row().equals(taking)).map(Taking::value).toList();
	}

	/** Offers to take each object's values, while one duplicate that is to be combined is selected. */
	private void showTakes(List<Row> rows) {
		Row row = rows.size() == 1 && choices.getChoice(rows.get(0)) == Resolution.COMBINE ? rows.get(0) : null;
		if (row != taking) {
			taking = row;
			for (Control old : takes.getChildren()) {
				old.dispose();
			}
			for (EObject source : row == null ? List.<EObject>of() : choices.getSources(row)) {
				Button take = new Button(takes, SWT.PUSH);
				take.setText(NLS.bind(Messages.KeyConflictDialog_take, choices.getWhose(row, source)));
				take.setData(source);
				setButtonLayoutData(take);
				GridDataFactory.fillDefaults().grab(true, false).applyTo(take);
				take.addListener(SWT.Selection, event -> take(source));
			}
			takes.getParent().getParent().layout(true, true);
		}
		List<Value> values = selectedValues();
		for (Control take : takes.getChildren()) {
			take.setEnabled(!values.isEmpty()
					&& values.stream().allMatch(value -> choices.canTake(value, (EObject) take.getData())));
		}
	}

	/** Takes an object's values where they are selected, and goes on to the next one to choose. */
	private void take(EObject source) {
		Row row = taking;
		selectedValues().forEach(value -> choices.take(row, value, source));
		viewer.refresh(row);
		Taking next = undecided(row);
		if (next != null) {
			viewer.setSelection(new StructuredSelection(next), true);
		}
		enableResolve();
	}

	private void showSelected() {
		List<Row> rows = selected();
		showTakes(rows);
		keep.forEach((resolution, button) -> button
				.setEnabled(!rows.isEmpty() && rows.stream().allMatch(row -> choices.canChoose(row, resolution))));
		note.setText(rows.size() == 1 ? choices.getNote(rows.get(0)) : "");
	}

	private void enableResolve() {
		getButton(IDialogConstants.OK_ID).setEnabled(choices.canResolve());
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, Messages.KeyConflictDialog_resolve, true);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
		enableResolve();
	}
}
