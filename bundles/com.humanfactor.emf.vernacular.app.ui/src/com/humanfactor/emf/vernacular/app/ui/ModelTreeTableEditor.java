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

import java.util.function.Consumer;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.edit.ui.table.ModelTreeTable;
import com.humanfactor.emf.vernacular.edit.ui.table.TableColumns;

/**
 * An editor showing everything below one object of the document in a
 * {@link ModelTreeTable}: the object's contents as the navigator shows them,
 * with columns of their features beside them.
 * <p>
 * It edits the document everything else shares, as every
 * {@link DocumentEditor} does, and closes when the object is removed. Its
 * column layout is kept between sessions, per class of object.
 * <p>
 * Open it from the navigator with {@link #opener}, or on the whole document with {@link #open(IWorkbenchPage, ModelDocument)}.
 * Registered as {@link #ID}; subclass it and register the subclass to change
 * its columns or menu.
 */
public class ModelTreeTableEditor extends DocumentEditor {

	/** The editor's id. */
	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.treeTableEditor";

	/** How many levels are expanded when it opens. */
	public static final int EXPANDED_LEVELS = 2;

	private EObject root;
	private ModelTreeTable tree;

	/** Opens an object's contents in this editor, or shows the editor already open on it. */
	public static ModelTreeTableEditor open(IWorkbenchPage page, ModelDocument document, EObject root)
			throws PartInitException {
		return (ModelTreeTableEditor) page.openEditor(new ObjectEditorInput(document, root), ID);
	}

	/**
	 * Something for {@link ModelNavigator#setOpener} that opens objects in this
	 * editor, and reports any failure in a dialog.
	 */
	public static Consumer<EObject> opener(IWorkbenchPage page, ModelDocument document) {
		return object -> {
			try {
				open(page, document, object);
			} catch (PartInitException e) {
				ErrorDialog.openError(page.getWorkbenchWindow().getShell(),
						Messages.ModelTreeTableEditor_cannotOpenTreeTable, null,
						e.getStatus());
			}
		};
	}

	/** Opens the whole document in this editor. */
	public static ModelTreeTableEditor open(IWorkbenchPage page, ModelDocument document) throws PartInitException {
		return open(page, document, document.getRoot());
	}

	@Override
	protected ModelDocument initInput(IEditorInput input) throws PartInitException {
		if (!(input instanceof ObjectEditorInput object)) {
			throw new PartInitException("Not a model object: " + input);
		}
		root = object.getObject();
		return object.getDocument();
	}

	@Override
	protected EObject getSubject() {
		return root;
	}

	/** The columns; by default from the model's annotations. */
	protected TableColumns getTableColumns() {
		return TableColumns.fromAnnotations();
	}

	@Override
	protected StructuredViewer createViewer(Composite parent, EditingDomain domain) {
		tree = new ModelTreeTable(parent, domain, getDocument().getLabelAdapterFactory(),
				getTableColumns().getTreeColumns(root.eClass()));
		tree.setInput(root);
		tree.getViewer().expandToLevel(EXPANDED_LEVELS);
		String settings = "treeTable:" + root.eClass().getName();
		IDialogSettings saved = getSettings(settings, false);
		if (saved != null) {
			tree.restoreState(saved);
		}
		tree.getViewer().getControl().addDisposeListener(e -> tree.saveState(getSettings(settings, true)));
		FilesFollower.follow(tree.getViewer().getControl(), () -> root.eClass().getEPackage(),
				() -> tree.setColumns(getTableColumns().getTreeColumns(root.eClass())));
		return tree.getViewer();
	}

	@Override
	protected MenuManager hookContextMenu(EditorContextMenu contextMenu) {
		return tree.hookContextMenu(contextMenu);
	}

	/** The tree table, once the editor's controls exist. */
	public ModelTreeTable getTreeTable() {
		return tree;
	}
}
