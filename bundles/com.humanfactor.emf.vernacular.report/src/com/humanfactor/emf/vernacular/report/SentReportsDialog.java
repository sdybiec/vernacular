/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.report;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;

import org.eclipse.core.runtime.ILog;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;

import com.humanfactor.emf.vernacular.report.messages.Messages;

/** Lists the reports the user chose to send, and what became of them. */
class SentReportsDialog extends Dialog {

	private static final int DELETE = IDialogConstants.CLIENT_ID;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);

	private final ReportOutbox outbox;
	private Table table;
	private List<ReportOutbox.Entry> entries;

	SentReportsDialog(Shell parent, ReportOutbox outbox) {
		super(parent);
		this.outbox = outbox;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.SentReportsDialog_reportsSent);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		table = new Table(area, SWT.BORDER | SWT.FULL_SELECTION | SWT.SINGLE);
		table.setHeaderVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).hint(620, 200).applyTo(table);
		column(Messages.SentReportsDialog_reference, 170);
		column(Messages.SentReportsDialog_date, 170);
		column(Messages.SentReportsDialog_state, 270);
		Label hint = new Label(area, SWT.WRAP);
		hint.setText(Messages.SentReportsDialog_hint);
		GridDataFactory.fillDefaults().grab(true, false).hint(600, SWT.DEFAULT).applyTo(hint);
		table.addListener(SWT.Selection, event -> getButton(DELETE).setEnabled(true));
		return area;
	}

	private void column(String title, int width) {
		TableColumn column = new TableColumn(table, SWT.NONE);
		column.setText(title);
		column.setWidth(width);
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, DELETE, Messages.SentReportsDialog_delete, false);
		createButton(parent, IDialogConstants.OK_ID, IDialogConstants.CLOSE_LABEL, true);
		fill();
	}

	private void fill() {
		entries = outbox.getEntries();
		table.removeAll();
		for (ReportOutbox.Entry entry : entries) {
			new TableItem(table, SWT.NONE).setText(new String[] { entry.reference(),
					TIME.format(entry.since().atZone(ZoneId.systemDefault())), switch (entry.state()) {
					case WAITING -> Messages.SentReportsDialog_waitingToBeSent;
					case SENT -> Messages.SentReportsDialog_sent;
					case REFUSED -> NLS.bind(Messages.SentReportsDialog_notTaken, entry.detail());
					case FIXED -> NLS.bind(Messages.SentReportsDialog_fixedIn, entry.detail());
					} });
		}
		getButton(DELETE).setEnabled(false);
	}

	@Override
	protected void buttonPressed(int button) {
		if (button == DELETE) {
			try {
				outbox.delete(entries.get(table.getSelectionIndex()).reference());
			} catch (IOException e) {
				ILog.of(SentReportsDialog.class).error("A problem report couldn't be deleted", e);
			}
			fill();
		} else {
			super.buttonPressed(button);
		}
	}
}
