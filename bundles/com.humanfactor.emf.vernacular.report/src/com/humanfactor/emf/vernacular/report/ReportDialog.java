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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IMessageProvider;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.report.ProblemReport.Part;

/**
 * Shows a problem report before it is passed on. The user says what happened,
 * and can leave parts out and change their text; what is saved or copied is
 * what is shown. It doesn't block the application's other windows.
 */
class ReportDialog extends TitleAreaDialog {

	static final int COPY = IDialogConstants.CLIENT_ID;
	static final int SAVE = IDialogConstants.CLIENT_ID + 1;

	private final ProblemReport report;
	/** The parts listed: all but the user's own words, which have a field of their own. */
	private final List<Part> parts;
	private Text words;
	private Table list;
	private Text preview;
	private Part shown;

	ReportDialog(Shell parent, ProblemReport report) {
		super(parent);
		this.report = report;
		this.parts = report.getParts().stream().filter(part -> !part.getId().equals(ProblemReport.WHAT_HAPPENED))
				.toList();
		setShellStyle(SWT.SHELL_TRIM | getDefaultOrientation());
		setBlockOnOpen(false);
		setHelpAvailable(false);
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText("Report a Problem");
	}

	@Override
	protected Point getInitialSize() {
		return getShell().computeSize(convertHorizontalDLUsToPixels(480), convertVerticalDLUsToPixels(330), true);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		setTitle("Report " + report.getReference());
		showHint();
		Composite area = new Composite((Composite) super.createDialogArea(parent), SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(area);
		GridLayoutFactory.swtDefaults().margins(10, 10).applyTo(area);

		new Label(area, SWT.NONE).setText("&What were you doing, and what went wrong?");
		words = new Text(area, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
		GridDataFactory.fillDefaults().grab(true, false).hint(200, words.getLineHeight() * 4).applyTo(words);
		Part own = report.getPart(ProblemReport.WHAT_HAPPENED);
		words.setText(own == null ? "" : own.getText());

		new Label(area, SWT.NONE).setText("&Included in the report:");
		SashForm sash = new SashForm(area, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).hint(500, 220).applyTo(sash);
		list = new Table(sash, SWT.BORDER | SWT.CHECK | SWT.SINGLE);
		name(list, () -> "Parts of the report");
		preview = new Text(sash, SWT.BORDER | SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
		preview.setFont(JFaceResources.getTextFont());
		name(preview, () -> shown == null ? "Text" : shown.getTitle() + " text");
		sash.setWeights(1, 3);
		for (Part part : parts) {
			TableItem item = new TableItem(list, SWT.NONE);
			item.setText(part.getTitle());
			item.setChecked(part.isIncluded());
		}
		list.addListener(SWT.Selection, event -> {
			if (event.detail == SWT.CHECK) {
				parts.get(list.indexOf((TableItem) event.item)).setIncluded(((TableItem) event.item).getChecked());
			} else {
				show(list.getSelectionIndex());
			}
		});
		if (!parts.isEmpty()) {
			list.select(0);
			show(0);
		}
		return area;
	}

	private void showHint() {
		setMessage("Nothing is sent. Look through the parts before you pass the report on: error messages can hold names. "
				+ "You can change any text, and untick what you'd rather leave out.");
	}

	/** Shows a part's text, after keeping what the user made of the one before. */
	private void show(int index) {
		keep();
		shown = index < 0 ? null : parts.get(index);
		preview.setText(shown == null ? "" : shown.getText());
		preview.setEnabled(shown != null);
	}

	/** Puts what the user typed in the report. */
	private void keep() {
		if (shown != null) {
			shown.setText(preview.getText());
		}
		Part own = report.getPart(ProblemReport.WHAT_HAPPENED);
		if (own != null) {
			own.setText(words.getText());
		}
	}

	/** The report as it is now. */
	String getText() {
		keep();
		return report.toText();
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, SAVE, "&Save...", true);
		createButton(parent, COPY, "&Copy", false);
		createButton(parent, IDialogConstants.CLOSE_ID, IDialogConstants.CLOSE_LABEL, false);
	}

	@Override
	protected void buttonPressed(int button) {
		switch (button) {
		case COPY -> copy();
		case SAVE -> {
			FileDialog files = new FileDialog(getShell(), SWT.SAVE);
			files.setFileName(report.getReference() + ".txt");
			files.setFilterExtensions(new String[] { "*.txt" });
			files.setOverwrite(true);
			String file = files.open();
			if (file != null) {
				save(Path.of(file));
			}
		}
		case IDialogConstants.CLOSE_ID -> close();
		default -> super.buttonPressed(button);
		}
	}

	private void copy() {
		Clipboard clipboard = new Clipboard(getShell().getDisplay());
		try {
			clipboard.setContents(new Object[] { getText() }, new Transfer[] { TextTransfer.getInstance() });
			setMessage("Copied. Paste it into a message to whoever looks after the application.",
					IMessageProvider.INFORMATION);
		} finally {
			clipboard.dispose();
		}
	}

	void save(Path file) {
		try {
			Files.writeString(file, getText(), StandardCharsets.UTF_8);
			setErrorMessage(null);
			setMessage("Saved as " + file.getFileName() + ". Send it to whoever looks after the application.",
					IMessageProvider.INFORMATION);
		} catch (IOException e) {
			setErrorMessage("The report couldn't be saved there. Try another folder, or copy it.");
		}
	}

	/** Names a control for screen readers. */
	private static void name(Control control, Supplier<String> name) {
		control.getAccessible().addAccessibleListener(new AccessibleAdapter() {
			@Override
			public void getName(AccessibleEvent e) {
				// The list's rows ask here too, and have their text.
				if (e.childID == ACC.CHILDID_SELF) {
					e.result = name.get();
				}
			}
		});
	}
}
