/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.app.ui;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.part.EditorPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.osgi.framework.FrameworkUtil;
import org.vernacular.app.DocumentListener;
import org.vernacular.app.ModelDocument;
import org.vernacular.edit.init.Initialization;
import org.vernacular.validation.edit.EditorValidation;
import org.vernacular.edit.ui.EditorContextMenu;
import org.vernacular.edit.ui.table.ModelTable;
import org.vernacular.edit.ui.table.TableColumns;

/**
 * An editor showing one list of the document in a {@link ModelTable}, such as
 * all of a library's books.
 * <p>
 * It edits the document everything else shares: its changes show in the
 * navigator at once, Undo undoes them in either, and saving saves the
 * document. It closes when the document closes, or when the list's owner is
 * removed. Its column layout is kept between sessions.
 * <p>
 * Registered as {@link #ID}; subclass it and register the subclass to change
 * its columns or menu.
 */
public class ModelTableEditor extends EditorPart implements IEditingDomainProvider, IViewerProvider, ISaveablesSource {

	/** The editor's id. */
	public static final String ID = "org.vernacular.app.ui.tableEditor";

	private ModelDocument document;
	private EObject owner;
	private EReference reference;
	private ModelTable table;
	private EditingDomain domain;
	private EditorContextMenu menu;
	private boolean closing;

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void closing(ModelDocument closed) {
			close();
		}

		@Override
		public void opened(ModelDocument opened) {
			close();
		}

		@Override
		public void dirtyChanged(ModelDocument changed, boolean dirty) {
			firePropertyChange(PROP_DIRTY);
		}
	};

	// Closes later: the command stack is still notifying its listeners.
	private final CommandStackListener commandStackListener = event -> {
		if (owner.eResource() == null) {
			getSite().getShell().getDisplay().asyncExec(this::close);
		}
	};

	/** Opens a list in this editor, or shows the editor already open on it. */
	public static ModelTableEditor open(IWorkbenchPage page, ModelDocument document, EObject owner,
			EReference reference) throws PartInitException {
		return (ModelTableEditor) page.openEditor(new ListEditorInput(document, owner, reference), ID);
	}

	@Override
	public void init(IEditorSite site, IEditorInput input) throws PartInitException {
		if (!(input instanceof ListEditorInput list)) {
			throw new PartInitException("Not a model list: " + input);
		}
		setSite(site);
		setInput(input);
		setPartName(input.getName());
		document = list.getDocument();
		owner = list.getOwner();
		reference = list.getReference();
	}

	/** The columns; by default from the model's annotations. */
	protected TableColumns getTableColumns() {
		return TableColumns.fromAnnotations();
	}

	/** How new objects are filled in; by default from the model's annotations. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/** Adds the application's menu contributions to the context menu. */
	protected void configureMenu(EditorContextMenu contextMenu) {
	}

	@Override
	public void createPartControl(Composite parent) {
		domain = document.getEditingDomain();
		table = new ModelTable(parent, domain, document.getLabelAdapterFactory(),
				getTableColumns().getColumns(reference.getEReferenceType()));
		table.setInput(owner, reference);
		IDialogSettings settings = getSettings(false);
		if (settings != null) {
			table.restoreState(settings);
		}
		table.getViewer().getControl().addDisposeListener(e -> table.saveState(getSettings(true)));
		menu = new EditorContextMenu(domain, getInitialization());
		configureMenu(menu);
		MenuManager manager = table.hookContextMenu(menu);
		getSite().registerContextMenu(manager, table.getViewer());
		getSite().setSelectionProvider(table.getViewer());
		menu.setGlobalActionHandlers(getEditorSite().getActionBars());
		document.addListener(documentListener);
		domain.getCommandStack().addCommandStackListener(commandStackListener);
	}

	private IDialogSettings getSettings(boolean create) {
		IDialogSettings all = PlatformUI.getDialogSettingsProvider(FrameworkUtil.getBundle(ModelTableEditor.class))
				.getDialogSettings();
		String name = "table:" + reference.getEContainingClass().getName() + "." + reference.getName();
		IDialogSettings section = all.getSection(name);
		return section == null && create ? all.addNewSection(name) : section;
	}

	private void close() {
		if (!closing && table != null && !table.getViewer().getControl().isDisposed()) {
			closing = true;
			getSite().getPage().closeEditor(this, false);
		}
	}

	/** The table, once the editor's controls exist. */
	public ModelTable getTable() {
		return table;
	}

	@Override
	public Viewer getViewer() {
		return table == null ? null : table.getViewer();
	}

	@Override
	public EditingDomain getEditingDomain() {
		// The list's model, whose domain stays while the editor is open; opening another closes the editor.
		return domain != null ? domain : document.getEditingDomain();
	}

	public ModelDocument getDocument() {
		return document;
	}

	/** Answers the validation services when the document validates, for the Model Problems view. */
	@Override
	public <T> T getAdapter(Class<T> type) {
		if (type == ModelDocument.class && document != null) {
			return type.cast(document);
		}
		if (type == IPropertySheetPage.class && document != null) {
			return type.cast(createPropertySheetPage());
		}
		EditorValidation validation = document == null ? null : document.getValidation();
		T adapter = validation == null ? null : validation.getAdapter(type);
		return adapter != null ? adapter : super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		table.getViewer().getControl().setFocus();
	}

	@Override
	public void dispose() {
		if (table != null) {
			document.removeListener(documentListener);
			domain.getCommandStack().removeCommandStackListener(commandStackListener);
		}
		super.dispose();
	}

	// --- saving: the document's state, shared with every part showing it

	@Override
	public boolean isDirty() {
		return document.isDirty();
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		Diagnostic diagnostic = document.save();
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			ErrorDialog.openError(getSite().getShell(), "Save Failed", null, BasicDiagnostic.toIStatus(diagnostic));
			if (monitor != null) {
				monitor.setCanceled(true);
			}
		}
	}

	@Override
	public void doSaveAs() {
		// Save As belongs to the application's File menu.
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public Saveable[] getSaveables() {
		return document.isOpen() ? new Saveable[] { new DocumentSaveable(document) } : new Saveable[0];
	}

	@Override
	public Saveable[] getActiveSaveables() {
		return getSaveables();
	}

	/**
	 * Makes the Properties view's page for this part: by default a
	 * {@link DocumentPropertySheetPage} with editors chosen by annotations.
	 */
	protected IPropertySheetPage createPropertySheetPage() {
		return new DocumentPropertySheetPage(document);
	}
}
