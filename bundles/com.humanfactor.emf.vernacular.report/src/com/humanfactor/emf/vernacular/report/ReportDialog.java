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

import org.eclipse.core.runtime.ILog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IMessageProvider;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.accessibility.ACC;
import org.eclipse.swt.accessibility.AccessibleAdapter;
import org.eclipse.swt.accessibility.AccessibleEvent;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.report.ProblemReport.Attached;
import com.humanfactor.emf.vernacular.report.ProblemReport.Part;
import com.humanfactor.emf.vernacular.report.messages.Messages;

/**
 * Shows a problem report before it is passed on. The user says what happened,
 * and can leave parts out and change their text; what is saved, copied or sent
 * is what is shown. It doesn't block the application's other windows.
 */
class ReportDialog extends TitleAreaDialog {

	static final int COPY = IDialogConstants.CLIENT_ID;
	static final int SAVE = IDialogConstants.CLIENT_ID + 1;
	static final int SEND = IDialogConstants.CLIENT_ID + 2;
	static final int SENT = IDialogConstants.CLIENT_ID + 3;

	private final ProblemReport report;
	/** Null if reports can't be sent. */
	private final ReportOutbox outbox;
	/** The parts listed: all but the user's own words, which have a field of their own. */
	private final List<Part> parts;
	private Text words;
	private Table list;
	private Text preview;
	private Button invented;
	private Part shown;
	private Attached shownFile;

	ReportDialog(Shell parent, ProblemReport report, ReportOutbox outbox) {
		super(parent);
		this.outbox = outbox;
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
		shell.setText(Messages.ReportDialog_reportAProblem);
	}

	@Override
	protected Point getInitialSize() {
		return getShell().computeSize(convertHorizontalDLUsToPixels(600), convertVerticalDLUsToPixels(330), true);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		setTitle(NLS.bind(Messages.ReportDialog_title, report.getReference()));
		showHint();
		Composite area = new Composite((Composite) super.createDialogArea(parent), SWT.NONE);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(area);
		GridLayoutFactory.swtDefaults().margins(10, 10).applyTo(area);

		new Label(area, SWT.NONE).setText(Messages.ReportDialog_whatWereYouDoingAndWhat);
		words = new Text(area, SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
		GridDataFactory.fillDefaults().grab(true, false).hint(200, words.getLineHeight() * 4).applyTo(words);
		Part own = report.getPart(ProblemReport.WHAT_HAPPENED);
		words.setText(own == null ? "" : own.getText());

		new Label(area, SWT.NONE).setText(Messages.ReportDialog_includedInTheReport);
		SashForm sash = new SashForm(area, SWT.HORIZONTAL);
		GridDataFactory.fillDefaults().grab(true, true).hint(500, 220).applyTo(sash);
		list = new Table(sash, SWT.BORDER | SWT.CHECK | SWT.SINGLE);
		name(list, () -> Messages.ReportDialog_partsOfTheReport);
		Composite side = new Composite(sash, SWT.NONE);
		GridLayoutFactory.fillDefaults().applyTo(side);
		preview = new Text(side, SWT.BORDER | SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
		preview.setFont(JFaceResources.getTextFont());
		GridDataFactory.fillDefaults().grab(true, true).applyTo(preview);
		name(preview, () -> shown != null ? NLS.bind(Messages.ReportDialog_textOf, title(shown)) : shownFile != null
				? NLS.bind(Messages.ReportDialog_descriptionOf, shownFile.getAttachment().getTitle())
				: Messages.ReportDialog_text);
		invented = new Button(side, SWT.CHECK);
		invented.setText(Messages.ReportDialog_useInventedNamesAndPersonalDetails);
		GridDataFactory.fillDefaults().exclude(true).applyTo(invented);
		invented.setVisible(false);
		invented.addListener(SWT.Selection, event -> {
			shownFile.setInvented(invented.getSelection());
			preview.setText(shownFile.getAttachment().describe(shownFile.isInvented()));
		});
		sash.setWeights(1, 3);
		for (Part part : parts) {
			TableItem item = new TableItem(list, SWT.NONE);
			item.setText(title(part));
			item.setChecked(part.isIncluded());
		}
		for (Attached file : report.getAttachments()) {
			TableItem item = new TableItem(list, SWT.NONE);
			item.setText(file.getAttachment().getTitle());
			item.setChecked(file.isIncluded());
		}
		list.addListener(SWT.Selection, event -> {
			if (event.detail == SWT.CHECK) {
				int index = list.indexOf((TableItem) event.item);
				boolean included = ((TableItem) event.item).getChecked();
				if (index < parts.size()) {
					parts.get(index).setIncluded(included);
				} else {
					report.getAttachments().get(index - parts.size()).setIncluded(included);
					// It isn't shown whole, so say what is in it.
					list.select(index);
					show(index);
				}
			} else {
				show(list.getSelectionIndex());
			}
		});
		if (outbox != null) {
			Link about = new Link(area, SWT.NONE);
			about.setText(Messages.ReportDialog_aWhoReadsAReportAnd);
			about.addListener(SWT.Selection, event -> Program.launch(outbox.getAbout().toString()));
		}
		if (list.getItemCount() > 0) {
			list.select(0);
			show(0);
		}
		return area;
	}

	/** What a part is called here; the report itself is in English, for those who look after the application. */
	private static String title(Part part) {
		return switch (part.getId()) {
		case ProblemReport.LAST_SESSION -> Messages.ReportDialog_lastSession;
		case ProblemReport.ERRORS -> Messages.ReportDialog_errors;
		case ProblemReport.ACTIONS -> Messages.ReportDialog_actions;
		case ProblemReport.STATE -> Messages.ReportDialog_state;
		case ProblemReport.SYSTEM -> Messages.ReportDialog_system;
		case ProblemReport.BUNDLES -> Messages.ReportDialog_bundles;
		case ProblemReport.LOG -> Messages.ReportDialog_log;
		case ProblemReports.FREEZE -> Messages.ReportDialog_freeze;
		case ProblemReports.UNMASKED -> Messages.ReportDialog_unmasked;
		default -> part.getTitle();
		};
	}

	private void showHint() {
		setMessage(outbox == null ? Messages.ReportDialog_nothingSent : Messages.ReportDialog_nothingSentYet);
	}

	/** Shows a part's text, after keeping what the user made of the one before. */
	private void show(int index) {
		keep();
		shown = index < 0 || index >= parts.size() ? null : parts.get(index);
		shownFile = index < parts.size() ? null : report.getAttachments().get(index - parts.size());
		preview.setText(shown != null ? shown.getText()
				: shownFile != null ? shownFile.getAttachment().describe(shownFile.isInvented()) : "");
		preview.setEnabled(shown != null || shownFile != null);
		preview.setEditable(shown != null);
		invented.setVisible(shownFile != null);
		invented.setSelection(shownFile != null && shownFile.isInvented());
		((GridData) invented.getLayoutData()).exclude = shownFile == null;
		invented.getParent().layout();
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
		if (outbox != null) {
			if (!outbox.getEntries().isEmpty()) {
				createButton(parent, SENT, Messages.ReportDialog_reportsSent, false);
			}
			createButton(parent, SEND, Messages.ReportDialog_send, true);
		}
		createButton(parent, SAVE, Messages.ReportDialog_save, outbox == null);
		createButton(parent, COPY, Messages.ReportDialog_copy, false);
		createButton(parent, IDialogConstants.CLOSE_ID, IDialogConstants.CLOSE_LABEL, false);
	}

	@Override
	protected void buttonPressed(int button) {
		switch (button) {
		case COPY -> copy();
		case SEND -> send();
		case SENT -> new SentReportsDialog(getShell(), outbox).open();
		case SAVE -> {
			FileDialog files = new FileDialog(getShell(), SWT.SAVE);
			String type = report.hasAttachments() ? ".zip" : ".txt";
			files.setFileName(report.getReference() + type);
			files.setFilterExtensions(new String[] { "*" + type });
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
			setMessage(report.hasAttachments()
					? Messages.ReportDialog_copiedWithoutWhatIsAttachedTo
					: Messages.ReportDialog_copiedPasteItIntoAMessage,
					IMessageProvider.INFORMATION);
		} finally {
			clipboard.dispose();
		}
	}

	/** Hands the report to the outbox, which tries at once. {@link #changed} says how it went. */
	private void send() {
		keep();
		Exception[] failed = new Exception[1];
		// First, because the outbox can be quicker than this
		setErrorMessage(null);
		setMessage(NLS.bind(Messages.ReportDialog_sending, report.getReference()), IMessageProvider.INFORMATION);
		BusyIndicator.showWhile(getShell().getDisplay(), () -> {
			try {
				outbox.send(report);
			} catch (IOException | RuntimeException e) {
				failed[0] = e;
			}
		});
		if (failed[0] != null) {
			ILog.of(ReportDialog.class).error("A problem report couldn't be made ready to send", failed[0]);
			showHint();
			setErrorMessage(report.hasAttachments() ? Messages.ReportDialog_theReportCouldntBeMadeReady
					: Messages.ReportDialog_theReportCouldntBeMadeReady2);
			return;
		}
		// What was sent can't be changed any more
		getButton(SEND).setEnabled(false);
		words.setEditable(false);
		list.setEnabled(false);
		preview.setEditable(false);
		invented.setEnabled(false);
	}

	/** Says how sending went, if it was this report. */
	void changed(ReportOutbox.Entry entry) {
		if (getShell() == null || getShell().isDisposed() || !entry.reference().equals(report.getReference())) {
			return;
		}
		if (entry.state() == ReportOutbox.State.SENT) {
			setMessage(NLS.bind(Messages.ReportDialog_sent, report.getReference()),
					IMessageProvider.INFORMATION);
		} else if (entry.state() == ReportOutbox.State.REFUSED) {
			setErrorMessage(NLS.bind(Messages.ReportDialog_refused, entry.detail()));
		}
	}

	void save(Path file) {
		try {
			String text = getText();
			byte[][] content = { text.getBytes(StandardCharsets.UTF_8) };
			if (report.hasAttachments()) {
				Exception[] failed = new Exception[1];
				BusyIndicator.showWhile(getShell().getDisplay(), () -> {
					try {
						content[0] = report.toZip();
					} catch (IOException | RuntimeException e) {
						failed[0] = e;
					}
				});
				if (failed[0] != null) {
					ILog.of(ReportDialog.class).error("What is attached to a problem report couldn't be made", failed[0]);
					setErrorMessage(Messages.ReportDialog_whatIsAttachedCouldntBeMade);
					return;
				}
			}
			Files.write(file, content[0]);
			setErrorMessage(null);
			setMessage(NLS.bind(Messages.ReportDialog_saved, file.getFileName()),
					IMessageProvider.INFORMATION);
		} catch (IOException e) {
			setErrorMessage(Messages.ReportDialog_theReportCouldntBeSavedThere);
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
