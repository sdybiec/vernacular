/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package com.humanfactor.emf.vernacular.cdo.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;

import com.humanfactor.emf.bindery.engine.cdo.CdoRepository;
import com.humanfactor.emf.vernacular.cdo.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/**
 * What a CDO repository offers: each thing users can do there, whether this
 * repository has it, and the settings of its server it would need. Copy takes
 * it all as text, such as for a message to the server's administrator.
 */
public class RepositoryInformationDialog extends TitleAreaDialog {

	private static final int COPY_ID = IDialogConstants.CLIENT_ID;

	private final CdoRepository repository;

	/**
	 * One line of the table.
	 *
	 * @param feature what users can do, such as History
	 * @param offered whether the repository offers it
	 * @param needs   the settings it lacks, such as {@code supportingAudits = true}; empty if it offers it
	 */
	public record Row(String feature, boolean offered, String needs) {
	}

	public RepositoryInformationDialog(Shell parent, CdoRepository repository) {
		super(parent);
		this.repository = repository;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	/** What the dialog lists of a repository. */
	public static List<Row> getRows(CdoRepository repository) {
		List<Row> rows = new ArrayList<>();
		// Every repository has this.
		rows.add(new Row(Messages.RepositoryInformationDialog_editing, true, ""));
		rows.add(row(repository, CdoRepository.Offer.HISTORY, Messages.RepositoryInformationDialog_history));
		rows.add(row(repository, CdoRepository.Offer.BRANCHES, Messages.RepositoryInformationDialog_branches));
		rows.add(row(repository, CdoRepository.Offer.OFFLINE, Messages.RepositoryInformationDialog_offline));
		return rows;
	}

	private static Row row(CdoRepository repository, CdoRepository.Offer offer, String feature) {
		return new Row(feature, repository.offers(offer), repository.getMissingSettings(offer).entrySet().stream()
				.map(setting -> setting.getKey() + " = " + setting.getValue()).collect(Collectors.joining(", ")));
	}

	/** What the dialog lists, as text. */
	public static String getText(CdoRepository repository) {
		StringBuilder text = new StringBuilder(title(repository));
		for (Row row : getRows(repository)) {
			text.append('\n').append(row.offered() ? NLS.bind(Messages.RepositoryInformationDialog_offeredLine, row.feature())
					: NLS.bind(Messages.RepositoryInformationDialog_missingLine, row.feature(), row.needs()));
		}
		return text.append('\n').toString();
	}

	/** A repository's name with its server, such as {@code library on localhost:2036}. */
	static String name(CdoRepository repository) {
		URI uri = repository.uri();
		return NLS.bind(Messages.RepositoryInformationDialog_name, uri.segmentCount() == 0 ? "" : uri.segment(0),
				uri.authority());
	}

	private static String title(CdoRepository repository) {
		return NLS.bind(Messages.RepositoryInformationDialog_offers, name(repository));
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.RepositoryInformationDialog_title);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		List<Row> rows = getRows(repository);
		boolean complete = rows.stream().allMatch(Row::offered);
		setTitle(title(repository));
		setMessage(complete ? Messages.RepositoryInformationDialog_everything : Messages.RepositoryInformationDialog_some);

		Composite body = new Composite(area, SWT.NONE);
		GridLayoutFactory.swtDefaults().margins(10, 10).applyTo(body);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(body);
		Table table = new Table(body, SWT.BORDER | SWT.FULL_SELECTION | SWT.SINGLE);
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		ControlNames.set(table, Messages.RepositoryInformationDialog_table);
		GridDataFactory.fillDefaults().grab(true, true).hint(SWT.DEFAULT, 130).applyTo(table);
		column(table, Messages.RepositoryInformationDialog_feature);
		column(table, Messages.RepositoryInformationDialog_offered);
		column(table, Messages.RepositoryInformationDialog_needs);
		for (Row row : rows) {
			new TableItem(table, SWT.NONE).setText(new String[] { row.feature(),
					row.offered() ? Messages.RepositoryInformationDialog_yes : Messages.RepositoryInformationDialog_no,
					row.needs() });
		}
		for (TableColumn column : table.getColumns()) {
			column.pack();
		}
		if (!complete) {
			Label note = new Label(body, SWT.WRAP);
			note.setText(Messages.RepositoryInformationDialog_note);
			GridDataFactory.fillDefaults().grab(true, false).hint(480, SWT.DEFAULT).applyTo(note);
		}
		return area;
	}

	private static void column(Table table, String title) {
		new TableColumn(table, SWT.LEFT).setText(title);
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, COPY_ID, Messages.RepositoryInformationDialog_copy, false);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CLOSE_LABEL, true);
	}

	@Override
	protected void buttonPressed(int buttonId) {
		if (buttonId == COPY_ID) {
			Clipboard clipboard = new Clipboard(getShell().getDisplay());
			clipboard.setContents(new Object[] { getText(repository) }, new Transfer[] { TextTransfer.getInstance() });
			clipboard.dispose();
		} else {
			super.buttonPressed(buttonId);
		}
	}
}
