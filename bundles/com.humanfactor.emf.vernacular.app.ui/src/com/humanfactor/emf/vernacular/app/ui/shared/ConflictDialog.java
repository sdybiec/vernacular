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

import java.util.Arrays;
import java.util.List;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ComboBoxCellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.bindery.core.EDocumentConflict.Resolution;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/**
 * Lists each object in conflict, with each feature both users changed and
 * both values, and lets the user keep mine or theirs for each object, or roll
 * back every uncommitted change.
 */
public class ConflictDialog extends TitleAreaDialog {

	/** The Roll Back button's ID. */
	public static final int ROLL_BACK_ID = IDialogConstants.CLIENT_ID + 1;

	private static final String[] KEEP = { Messages.ConflictDialog_mine, Messages.ConflictDialog_theirs };

	private final ConflictChoices choices;
	private final String documentName;
	private ConflictChoices.Outcome outcome = ConflictChoices.Outcome.CANCEL;

	public ConflictDialog(Shell parent, ConflictChoices choices, String documentName) {
		super(parent);
		this.choices = choices;
		this.documentName = documentName;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	/** How the user left the dialog. */
	public ConflictChoices.Outcome getOutcome() {
		return outcome;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.ConflictDialog_conflicts);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(Messages.ConflictDialog_changesInConflict);
		setMessage(NLS.bind(Messages.ConflictDialog_message, documentName));

		Composite body = new Composite(area, SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(body);
		GridLayoutFactory.swtDefaults().numColumns(2).applyTo(body);
		TreeViewer viewer = new TreeViewer(body, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI);
		ControlNames.set(viewer.getTree(), Messages.ConflictDialog_conflicts);
		viewer.getTree().setHeaderVisible(true);
		viewer.getTree().setLinesVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).hint(560, 260).applyTo(viewer.getTree());

		column(viewer, Messages.ConflictDialog_object, 200, row -> row.label(), feature -> feature.name());
		column(viewer, Messages.ConflictDialog_mine, 130, row -> "", feature -> feature.mine());
		column(viewer, Messages.ConflictDialog_theirs, 130, row -> row.deleted() ? Messages.ConflictDialog_deleted : "",
				feature -> feature.theirs());
		TreeViewerColumn keep = column(viewer, Messages.ConflictDialog_keep, 90,
				row -> choices.getChoice(row.element()) == Resolution.KEEP_THEIRS ? KEEP[1] : KEEP[0], feature -> "");
		keep.setEditingSupport(new EditingSupport(viewer) {
			@Override
			protected CellEditor getCellEditor(Object element) {
				ComboBoxCellEditor editor = new ComboBoxCellEditor(viewer.getTree(), KEEP, SWT.READ_ONLY);
				ControlNames.setAll(editor.getControl(), Messages.ConflictDialog_keep);
				return editor;
			}

			@Override
			protected boolean canEdit(Object element) {
				return element instanceof ConflictChoices.Row row && !row.deleted();
			}

			@Override
			protected Object getValue(Object element) {
				return choices.getChoice(((ConflictChoices.Row) element).element()) == Resolution.KEEP_THEIRS ? 1 : 0;
			}

			@Override
			protected void setValue(Object element, Object value) {
				ConflictChoices.Row row = (ConflictChoices.Row) element;
				choices.choose(row.element(),
						Integer.valueOf(1).equals(value) ? Resolution.KEEP_THEIRS : Resolution.KEEP_MINE);
				viewer.update(element, null);
			}
		});

		viewer.setContentProvider(new ITreeContentProvider() {
			private final ArrayContentProvider array = ArrayContentProvider.getInstance();

			@Override
			public Object[] getElements(Object input) {
				return array.getElements(input);
			}

			@Override
			public Object[] getChildren(Object parentElement) {
				return parentElement instanceof ConflictChoices.Row row ? row.features().toArray() : new Object[0];
			}

			@Override
			public Object getParent(Object element) {
				return null;
			}

			@Override
			public boolean hasChildren(Object element) {
				return element instanceof ConflictChoices.Row row && !row.features().isEmpty();
			}
		});
		viewer.setInput(choices.getRows());
		viewer.expandAll();

		Composite buttons = new Composite(body, SWT.NONE);
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.BEGINNING).applyTo(buttons);
		GridLayoutFactory.fillDefaults().applyTo(buttons);
		button(buttons, viewer, Messages.ConflictDialog_keepMine, Resolution.KEEP_MINE);
		button(buttons, viewer, Messages.ConflictDialog_keepTheirs, Resolution.KEEP_THEIRS);
		if (!choices.getRows().isEmpty()) {
			viewer.setSelection(new StructuredSelection(choices.getRows().get(0)));
		}
		return area;
	}

	/** Chooses the same for every object selected, by itself or by one of its features. */
	private void button(Composite parent, TreeViewer viewer, String text, Resolution resolution) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(text);
		setButtonLayoutData(button);
		GridDataFactory.fillDefaults().grab(true, false).applyTo(button);
		button.addListener(SWT.Selection, event -> selected(viewer).forEach(row -> {
			choices.choose(row.element(), resolution);
			viewer.update(row, null);
		}));
		viewer.addSelectionChangedListener(event -> {
			List<ConflictChoices.Row> rows = selected(viewer);
			button.setEnabled(!rows.isEmpty()
					&& (resolution == Resolution.KEEP_THEIRS || rows.stream().noneMatch(ConflictChoices.Row::deleted)));
		});
		button.setEnabled(false);
	}

	private static List<ConflictChoices.Row> selected(TreeViewer viewer) {
		return Arrays.stream(viewer.getStructuredSelection().getPaths())
				.map(path -> (ConflictChoices.Row) path.getFirstSegment()).distinct().toList();
	}

	private static TreeViewerColumn column(TreeViewer viewer, String title, int width,
			java.util.function.Function<ConflictChoices.Row, String> rowText,
			java.util.function.Function<ConflictChoices.Feature, String> featureText) {
		TreeViewerColumn column = new TreeViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof ConflictChoices.Row row) {
					return rowText.apply(row);
				}
				return element instanceof ConflictChoices.Feature feature ? featureText.apply(feature) : "";
			}
		});
		return column;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, Messages.ConflictDialog_resolve, true);
		if (choices.isRollBackOffered()) {
			createButton(parent, ROLL_BACK_ID, Messages.ConflictDialog_rollBack, false);
		}
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
	}

	@Override
	protected void buttonPressed(int buttonId) {
		if (buttonId == IDialogConstants.OK_ID) {
			outcome = ConflictChoices.Outcome.RESOLVE;
		} else if (buttonId == ROLL_BACK_ID) {
			outcome = ConflictChoices.Outcome.ROLL_BACK;
		} else {
			outcome = ConflictChoices.Outcome.CANCEL;
		}
		setReturnCode(buttonId);
		close();
	}
}
