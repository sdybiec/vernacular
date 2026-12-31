/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.app.ui;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;

/**
 * Asks what to find: text, or a condition as decorators write it, in the whole
 * model or only in the selected object.
 */
public class FindDialog extends Dialog {

	/** What the user asked to find. */
	public record Request(FindQuery query, boolean inSelection) {
	}

	private final String selectionLabel;
	private Text text;
	private Button byText;
	private Button inSelection;
	private Request request;

	/**
	 * @param selectionLabel the selected object's label, offered as the place
	 *                       to search, or {@code null} for the whole model only
	 */
	public FindDialog(Shell shell, String selectionLabel) {
		super(shell);
		this.selectionLabel = selectionLabel;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.FindDialog_find);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		GridLayoutFactory.swtDefaults().numColumns(2).applyTo(area);
		new Label(area, SWT.NONE).setText(Messages.FindDialog_find2);
		text = new Text(area, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).hint(320, SWT.DEFAULT).applyTo(text);
		text.addModifyListener(e -> update());
		byText = new Button(area, SWT.RADIO);
		byText.setText(Messages.FindDialog_textInLabelsAndValues);
		byText.setSelection(true);
		GridDataFactory.fillDefaults().span(2, 1).applyTo(byText);
		Button byCondition = new Button(area, SWT.RADIO);
		byCondition.setText(Messages.FindDialog_condition);
		GridDataFactory.fillDefaults().span(2, 1).applyTo(byCondition);
		inSelection = new Button(area, SWT.CHECK);
		inSelection.setText(selectionLabel == null ? Messages.FindDialog_onlyInTheSelectedObject
				: NLS.bind(Messages.FindDialog_onlyIn, selectionLabel));
		inSelection.setEnabled(selectionLabel != null);
		GridDataFactory.fillDefaults().span(2, 1).applyTo(inSelection);
		return area;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, Messages.FindDialog_find, true);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
		update();
	}

	private void update() {
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(!text.getText().isBlank());
		}
	}

	@Override
	protected void okPressed() {
		FindQuery query = byText.getSelection() ? FindQuery.text(text.getText())
				: FindQuery.condition(text.getText());
		request = new Request(query, inSelection.getSelection());
		super.okPressed();
	}

	/** What the user asked to find, or {@code null} if they cancelled. */
	public Request getRequest() {
		return request;
	}
}
