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

import java.io.File;
import java.util.List;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/**
 * File &gt; Import and File &gt; Export: lists the application's importers or
 * exporters and asks for the file to read or write.
 *
 * @param <T> {@link com.humanfactor.emf.vernacular.app.Importer} or
 *            {@link com.humanfactor.emf.vernacular.app.Exporter}
 */
public class TransferWizard<T> extends Wizard {

	/** The chosen importer or exporter and its file. */
	public record Request<T>(T transfer, URI file) {
	}

	private final List<T> transfers;
	private final Function<T, String> names;
	private final Function<T, List<String>> extensions;
	private final boolean importing;
	private Request<T> request;
	private TransferPage page;

	/**
	 * @param importing {@code true} for File &gt; Import, which reads a file;
	 *                  {@code false} for Export, which writes one
	 */
	public TransferWizard(boolean importing, List<T> transfers, Function<T, String> names,
			Function<T, List<String>> extensions) {
		this.importing = importing;
		this.transfers = List.copyOf(transfers);
		this.names = names;
		this.extensions = extensions;
		setWindowTitle(importing ? Messages.TransferWizard_import : Messages.TransferWizard_export);
	}

	@Override
	public void addPages() {
		page = new TransferPage();
		addPage(page);
	}

	@Override
	public boolean performFinish() {
		request = new Request<>(transfers.get(page.list.getSelectionIndex()),
				URI.createFileURI(new File(page.file.getText().strip()).getAbsolutePath()));
		return true;
	}

	/** What the user chose, or {@code null} if they cancelled. */
	public Request<T> getRequest() {
		return request;
	}

	private final class TransferPage extends WizardPage {

		org.eclipse.swt.widgets.List list;
		Text file;

		TransferPage() {
			super("transfer");
			setTitle(importing ? Messages.TransferWizard_import : Messages.TransferWizard_export);
			setDescription(importing ? Messages.TransferWizard_chooseWhatToImportAndThe
					: Messages.TransferWizard_chooseHowToExportTheModel);
		}

		@Override
		public void createControl(Composite parent) {
			Composite area = new Composite(parent, SWT.NONE);
			GridLayoutFactory.swtDefaults().numColumns(3).applyTo(area);
			list = new org.eclipse.swt.widgets.List(area, SWT.SINGLE | SWT.BORDER | SWT.V_SCROLL);
			ControlNames.set(list, importing ? Messages.TransferWizard_whatToImport : Messages.TransferWizard_howToExport);
			transfers.forEach(t -> list.add(names.apply(t)));
			GridDataFactory.fillDefaults().span(3, 1).grab(true, true).hint(360, 120).applyTo(list);
			list.addListener(SWT.Selection, e -> update());
			new Label(area, SWT.NONE).setText(Messages.TransferWizard_file);
			file = new Text(area, SWT.BORDER);
			GridDataFactory.fillDefaults().grab(true, false).applyTo(file);
			file.addModifyListener(e -> update());
			Button browse = new Button(area, SWT.PUSH);
			browse.setText(Messages.TransferWizard_browse);
			browse.addListener(SWT.Selection, e -> browse());
			if (transfers.size() == 1) {
				list.select(0);
			}
			setControl(area);
			update();
		}

		private void browse() {
			FileDialog dialog = new FileDialog(getShell(), importing ? SWT.OPEN : SWT.SAVE);
			dialog.setOverwrite(!importing);
			int chosen = list.getSelectionIndex();
			List<String> filters = chosen < 0 ? List.of() : extensions.apply(transfers.get(chosen));
			if (!filters.isEmpty()) {
				dialog.setFilterExtensions(filters.stream().map(e -> "*." + e).toArray(String[]::new));
			}
			String path = dialog.open();
			if (path != null) {
				file.setText(path);
			}
		}

		private void update() {
			String message = null;
			if (list.getSelectionIndex() < 0) {
				message = importing ? Messages.TransferWizard_chooseWhatToImport : Messages.TransferWizard_chooseHowToExport;
			} else if (file.getText().isBlank()) {
				message = importing ? Messages.TransferWizard_chooseTheFileToRead
						: Messages.TransferWizard_chooseTheFileToWrite;
			} else if (importing && !new File(file.getText().strip()).isFile()) {
				message = NLS.bind(Messages.TransferWizard_noFile, file.getText().strip());
			}
			setErrorMessage(message != null && !file.getText().isBlank() && list.getSelectionIndex() >= 0
					? message
					: null);
			setPageComplete(message == null);
		}
	}
}
