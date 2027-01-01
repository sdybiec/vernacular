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

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.ISaveablesSource;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.Saveable;
import org.eclipse.ui.part.EditorPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import org.osgi.framework.FrameworkUtil;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.init.Initialization;
import com.humanfactor.emf.vernacular.edit.ui.EditorContextMenu;
import com.humanfactor.emf.vernacular.validation.edit.EditorValidation;

/**
 * An editor showing part of the open document, such as {@link ModelTableEditor}
 * and {@link ModelTreeTableEditor}.
 * <p>
 * It edits the document everything else shares: its changes show in the
 * navigator at once, Undo undoes them in either, and saving saves the
 * document. It closes when the document closes, when another model is opened,
 * or when the object it shows is removed, by this user or, in a shared model,
 * by another. It has the editing context menu and
 * the Edit menu's actions, answers the Properties view with a
 * {@link DocumentPropertySheetPage}, and the Model Problems view with the
 * document's validation.
 */
public abstract class DocumentEditor extends EditorPart
		implements IEditingDomainProvider, IViewerProvider, ISaveablesSource {

	private ModelDocument document;
	private EditingDomain domain;
	private StructuredViewer viewer;
	private EditorContextMenu menu;
	private boolean closing;
	private com.humanfactor.emf.vernacular.edit.Interaction objectInteraction;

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

		@Override
		public void changedByOthers(ModelDocument changed) {
			// Another user deleted the object shown.
			if (getSubject().eResource() == null) {
				getSite().getShell().getDisplay().asyncExec(DocumentEditor.this::close);
			}
		}
	};

	// Closes later: the command stack is still notifying its listeners.
	private final CommandStackListener commandStackListener = event -> {
		if (getSubject().eResource() == null) {
			getSite().getShell().getDisplay().asyncExec(this::close);
		}
	};

	@Override
	public void init(IEditorSite site, IEditorInput input) throws PartInitException {
		document = initInput(input);
		setSite(site);
		setInput(input);
		setPartName(input.getName());
	}

	/**
	 * Reads the editor's input.
	 *
	 * @return the document it shows part of
	 * @throws PartInitException if the input is not one this editor shows
	 */
	protected abstract ModelDocument initInput(IEditorInput input) throws PartInitException;

	/** The object shown, whose removal closes the editor. */
	protected abstract EObject getSubject();

	/** Creates the editor's viewer, showing the document's editing domain. */
	protected abstract StructuredViewer createViewer(Composite parent, EditingDomain domain);

	/** Hooks the context menu to the viewer. */
	protected abstract MenuManager hookContextMenu(EditorContextMenu contextMenu);

	private com.humanfactor.emf.vernacular.edit.Interaction interaction() {
		if (objectInteraction == null) {
			objectInteraction = getInteraction();
		}
		return objectInteraction;
	}

	/** How new objects are filled in; by default from the model's annotations. */
	protected Initialization getInitialization() {
		return Initialization.fromAnnotations();
	}

	/**
	 * The object actions offered in context menus and to commands
	 * ({@link com.humanfactor.emf.vernacular.edit.ui.ObjectActionHandler}); by default the
	 * document's ({@link ModelDocument#getInteraction()}).
	 */
	protected com.humanfactor.emf.vernacular.edit.Interaction getInteraction() {
		return document.getInteraction();
	}

	/** Adds the application's menu contributions to the context menu. */
	protected void configureMenu(EditorContextMenu contextMenu) {
	}

	@Override
	public void createPartControl(Composite parent) {
		domain = document.getEditingDomain();
		DocumentBars bars = new DocumentBars(parent, getSite().getPage());
		bars.setDocument(document);
		viewer = createViewer(bars.getBody(), domain);
		menu = new EditorContextMenu(domain, getInitialization());
		menu.setInteraction(interaction());
		configureMenu(menu);
		MenuManager manager = hookContextMenu(menu);
		getSite().registerContextMenu(manager, viewer);
		getSite().setSelectionProvider(viewer);
		menu.setGlobalActionHandlers(getEditorSite().getActionBars());
		PartActions.addFind(getEditorSite().getActionBars(), getSite(), this::getDocument);
		document.addListener(documentListener);
		domain.getCommandStack().addCommandStackListener(commandStackListener);
	}

	/**
	 * A section of the application's dialog settings, for keeping the editor's
	 * layout between sessions.
	 *
	 * @param create whether to add the section if it is missing
	 * @return the section, or {@code null} if it is missing and not created
	 */
	protected IDialogSettings getSettings(String name, boolean create) {
		IDialogSettings all = PlatformUI.getDialogSettingsProvider(FrameworkUtil.getBundle(DocumentEditor.class))
				.getDialogSettings();
		IDialogSettings section = all.getSection(name);
		return section == null && create ? all.addNewSection(name) : section;
	}

	private void close() {
		if (!closing && viewer != null && !viewer.getControl().isDisposed()) {
			closing = true;
			getSite().getPage().closeEditor(this, false);
		}
	}

	@Override
	public Viewer getViewer() {
		return viewer;
	}

	/** The context menu, once the editor's controls exist. */
	public EditorContextMenu getMenu() {
		return menu;
	}

	@Override
	public EditingDomain getEditingDomain() {
		// The shown model's domain stays while the editor is open; opening another closes the editor.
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
		if (type == com.humanfactor.emf.vernacular.edit.Interaction.class) {
			return type.cast(interaction());
		}
		EditorValidation validation = document == null ? null : document.getValidation();
		T adapter = validation == null ? null : validation.getAdapter(type);
		return adapter != null ? adapter : super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		if (viewer != null) {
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
			if (diagnostic.getSeverity() != Diagnostic.CANCEL) {
				ErrorDialog.openError(getSite().getShell(), Messages.DocumentEditor_saveFailed, null,
						BasicDiagnostic.toIStatus(diagnostic));
			}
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
