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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/**
 * Lists what changed in a shared model between a past commit and now: each
 * object added, deleted or changed since, and for a changed object each
 * feature's value then and now ({@link HistoryComparison}).
 */
public class ComparisonDialog extends TitleAreaDialog {

	private final HistoryComparison comparison;
	private final String what;

	/**
	 * @param what what is compared, such as "Orders as of 12/11/26, 2:03 PM
	 *             and now"
	 */
	public ComparisonDialog(Shell parent, HistoryComparison comparison, String what) {
		super(parent);
		this.comparison = comparison;
		this.what = what;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.ComparisonDialog_compareWithNow);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(Messages.ComparisonDialog_changesSinceTheCommit);
		setMessage(comparison.isEmpty() ? NLS.bind(Messages.ComparisonDialog_nothingChanged, what)
				: NLS.bind(Messages.ComparisonDialog_whatChanged, what));

		TreeViewer viewer = new TreeViewer(area, SWT.BORDER | SWT.FULL_SELECTION | SWT.SINGLE);
		ControlNames.set(viewer.getTree(), Messages.ComparisonDialog_changes);
		viewer.getTree().setHeaderVisible(true);
		viewer.getTree().setLinesVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).hint(620, 300).applyTo(viewer.getTree());

		column(viewer, Messages.ComparisonDialog_object, 220, row -> row.label(), feature -> feature.name());
		column(viewer, Messages.ComparisonDialog_then, 170, row -> row.change() == HistoryComparison.Change.ADDED
				? Messages.ComparisonDialog_notYetAdded : "",
				feature -> feature.then());
		column(viewer, Messages.ComparisonDialog_now, 170, row -> row.change() == HistoryComparison.Change.DELETED
				? Messages.ComparisonDialog_deleted : "",
				feature -> feature.now());

		viewer.setContentProvider(new ITreeContentProvider() {
			@Override
			public Object[] getElements(Object input) {
				return ArrayContentProvider.getInstance().getElements(input);
			}

			@Override
			public Object[] getChildren(Object parentElement) {
				return parentElement instanceof HistoryComparison.Row row ? row.features().toArray() : new Object[0];
			}

			@Override
			public Object getParent(Object element) {
				return null;
			}

			@Override
			public boolean hasChildren(Object element) {
				return element instanceof HistoryComparison.Row row && !row.features().isEmpty();
			}
		});
		viewer.setInput(comparison.getRows());
		viewer.expandAll();
		return area;
	}

	private static void column(TreeViewer viewer, String title, int width,
			java.util.function.Function<HistoryComparison.Row, String> rowText,
			java.util.function.Function<HistoryComparison.Feature, String> featureText) {
		TreeViewerColumn column = new TreeViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof HistoryComparison.Row row) {
					return rowText.apply(row);
				}
				return element instanceof HistoryComparison.Feature feature ? featureText.apply(feature) : "";
			}
		});
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, IDialogConstants.CLOSE_LABEL, true);
	}
}
