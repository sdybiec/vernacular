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

import java.util.Map;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ComboBoxCellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.humanfactor.emf.bindery.core.EDocumentAdministration.Role;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineEngine;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;

/**
 * Lists who may use the open model on its server, and lets its
 * administrators give, change and take away roles. Each change goes to the
 * server at once; one the server refuses is shown as the server's refusal,
 * and the list shows what the server has.
 */
public class AccessDialog extends TitleAreaDialog {

	/** The names of the roles, in the order of {@link Role}. */
	private static final String[] ROLES = { Messages.AccessDialog_reader, Messages.AccessDialog_writer,
			Messages.AccessDialog_administrator };

	private static final String MESSAGE = Messages.AccessDialog_message;

	private final ModelDocument document;
	private final String documentName;
	private final OfflineEngine engine;
	private Map<String, Role> access;

	private TableViewer viewer;
	private Button remove;
	private Text user;
	private Combo role;
	private Button give;

	/** @param access each user's role now, by user name */
	public AccessDialog(Shell parent, ModelDocument document, Map<String, Role> access) {
		super(parent);
		this.document = document;
		this.documentName = document.getEDocument().getDisplayName();
		this.engine = OfflineModels.engine(document);
		this.access = access;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	/** Each user's role, as the server last said. */
	public Map<String, Role> getAccess() {
		return access;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.AccessDialog_access);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(NLS.bind(Messages.AccessDialog_whoMayUse, documentName));
		setMessage(MESSAGE);

		Composite body = new Composite(area, SWT.NONE);
		GridLayoutFactory.swtDefaults().numColumns(4).margins(10, 10).applyTo(body);
		GridDataFactory.fillDefaults().grab(true, true).applyTo(body);

		viewer = new TableViewer(body, SWT.BORDER | SWT.FULL_SELECTION | SWT.SINGLE);
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);
		GridDataFactory.fillDefaults().grab(true, true).span(3, 1).hint(440, 180).applyTo(viewer.getTable());
		ControlNames.set(viewer.getTable(), Messages.AccessDialog_users);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		column(Messages.AccessDialog_user, 240, name -> name);
		column(Messages.AccessDialog_role, 160,
				name -> ROLES[access.get(name).ordinal()]).setEditingSupport(new EditingSupport(viewer) {
			@Override
			protected CellEditor getCellEditor(Object element) {
				ComboBoxCellEditor editor = new ComboBoxCellEditor(viewer.getTable(), ROLES, SWT.READ_ONLY);
				ControlNames.setAll(editor.getControl(), Messages.AccessDialog_role);
				editor.setActivationStyle(ComboBoxCellEditor.DROP_DOWN_ON_MOUSE_ACTIVATION);
				return editor;
			}

			@Override
			protected boolean canEdit(Object element) {
				return true;
			}

			@Override
			protected Object getValue(Object element) {
				return access.get(element).ordinal();
			}

			@Override
			protected void setValue(Object element, Object value) {
				if (value instanceof Integer index && index >= 0) {
					grant((String) element, Role.values()[index]);
				}
			}
		});
		viewer.addSelectionChangedListener(event -> update());

		remove = new Button(body, SWT.PUSH);
		remove.setText(Messages.AccessDialog_remove);
		remove.addListener(SWT.Selection, event -> revoke((String) viewer.getStructuredSelection().getFirstElement()));
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.BEGINNING).applyTo(remove);

		new Label(body, SWT.NONE).setText(Messages.AccessDialog_user2);
		user = new Text(body, SWT.BORDER);
		GridDataFactory.fillDefaults().grab(true, false).align(SWT.FILL, SWT.CENTER).applyTo(user);
		user.addListener(SWT.Modify, event -> update());
		role = new Combo(body, SWT.READ_ONLY);
		ControlNames.set(role, Messages.AccessDialog_role);
		role.setItems(ROLES);
		role.select(Role.READER.ordinal());
		give = new Button(body, SWT.PUSH);
		give.setText(Messages.AccessDialog_giveRole);
		give.addListener(SWT.Selection, event -> {
			if (grant(user.getText().strip(), Role.values()[role.getSelectionIndex()])) {
				user.setText("");
				user.setFocus();
			}
		});
		GridDataFactory.fillDefaults().align(SWT.FILL, SWT.CENTER).applyTo(give);

		String note = engine == null ? null : engine.getAccessNote();
		if (note != null) {
			Label label = new Label(body, SWT.WRAP);
			label.setText(note);
			GridDataFactory.fillDefaults().grab(true, false).span(4, 1).hint(440, SWT.DEFAULT).applyTo(label);
		}
		viewer.setInput(access.keySet());
		update();
		return area;
	}

	/** Gives the user a role, once confirmed if they lose the role of administrator; whether it was done. */
	private boolean grant(String name, Role given) {
		Role now = access.get(name);
		if (now == given || now == Role.ADMINISTRATOR && !confirmLowering(name)) {
			return now == given;
		}
		return change(() -> OfflineModels.grant(document, name, given));
	}

	private void revoke(String name) {
		if (name != null && (access.get(name) != Role.ADMINISTRATOR || confirmLowering(name))) {
			change(() -> OfflineModels.revoke(document, name));
		}
	}

	/** Asks before an administrator stops being one: if it is this user, they can't undo it. */
	protected boolean confirmLowering(String name) {
		return new MessageDialog(getShell(), Messages.AccessDialog_changeAdministrator, null,
				NLS.bind(Messages.AccessDialog_noLongerAdministrator, name, documentName), MessageDialog.QUESTION, 1,
				Messages.AccessDialog_change, Messages.AccessDialog_cancel).open() == 0;
	}

	/** Makes a change on the server, then shows what the server has. */
	private boolean change(Supplier<Diagnostic> change) {
		Diagnostic[] done = new Diagnostic[1];
		BusyIndicator.showWhile(getShell().getDisplay(), () -> {
			done[0] = change.get();
			try {
				access = OfflineModels.getAccess(document);
			} catch (EDocumentException e) {
				// This user isn't an administrator any more, or the server is gone: nothing to show or change.
				access = Map.of();
				user.setEnabled(false);
				role.setEnabled(false);
				if (done[0].getSeverity() < Diagnostic.ERROR) {
					setErrorMessage(e.getDiagnostic().getMessage());
				}
			}
		});
		boolean failed = done[0].getSeverity() >= Diagnostic.ERROR;
		if (failed) {
			setErrorMessage(done[0].getMessage());
		} else if (user.isEnabled()) {
			setErrorMessage(null);
		}
		viewer.setInput(access.keySet());
		update();
		return !failed;
	}

	private void update() {
		remove.setEnabled(!viewer.getStructuredSelection().isEmpty());
		give.setEnabled(user.isEnabled() && !user.getText().isBlank());
	}

	private TableViewerColumn column(String title, int width, java.util.function.Function<String, String> text) {
		TableViewerColumn column = new TableViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return text.apply((String) element);
			}
		});
		return column;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		// Not the default button, so Enter in the user's name doesn't close the dialog.
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CLOSE_LABEL, false);
		getShell().setDefaultButton(give);
	}
}
