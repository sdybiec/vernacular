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

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTable;
import com.humanfactor.emf.vernacular.edit.ui.table.TableColumns;

/**
 * An editor showing one list of the document in a {@link ModelTable}, such as
 * all of a library's books.
 * <p>
 * It edits the document everything else shares, as every
 * {@link DocumentEditor} does, and closes when the list's owner is removed. Its
 * column layout is kept between sessions.
 * <p>
 * Registered as {@link #ID}; subclass it and register the subclass to change
 * its columns or menu.
 */
public class ModelTableEditor extends DocumentEditor {

	/** The editor's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.tableEditor";

	private EObject owner;
	private EReference reference;
	private ModelTable table;

	/** Opens a list in this editor, or shows the editor already open on it. */
	public static ModelTableEditor open(IWorkbenchPage page, ModelDocument document, EObject owner,
			EReference reference) throws PartInitException {
		return (ModelTableEditor) page.openEditor(new ListEditorInput(document, owner, reference), ID);
	}

	@Override
	protected ModelDocument initInput(IEditorInput input) throws PartInitException {
		if (!(input instanceof ListEditorInput list)) {
			throw new PartInitException("Not a model list: " + input);
		}
		owner = list.getOwner();
		reference = list.getReference();
		return list.getDocument();
	}

	@Override
	protected EObject getSubject() {
		return owner;
	}

	/** The columns; by default from the model's annotations. */
	protected TableColumns getTableColumns() {
		return TableColumns.fromAnnotations();
	}

	@Override
	protected StructuredViewer createViewer(Composite parent, EditingDomain domain) {
		table = new ModelTable(parent, domain, getDocument().getLabelAdapterFactory(),
				getTableColumns().getColumns(reference.getEReferenceType()));
		table.setInput(owner, reference);
		String settings = "table:" + reference.getEContainingClass().getName() + "." + reference.getName();
		IDialogSettings saved = getSettings(settings, false);
		if (saved != null) {
			table.restoreState(saved);
		}
		table.getViewer().getControl().addDisposeListener(e -> table.saveState(getSettings(settings, true)));
		FilesFollower.follow(table.getViewer().getControl(), () -> owner.eClass().getEPackage(),
				() -> table.setColumns(getTableColumns().getColumns(reference.getEReferenceType())));
		return table.getViewer();
	}

	@Override
	protected MenuManager hookContextMenu(EditorContextMenu contextMenu) {
		return table.hookContextMenu(contextMenu);
	}

	/** The table, once the editor's controls exist. */
	public ModelTable getTable() {
		return table;
	}
}
