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


import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.common.ui.viewer.IViewerProvider;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.IBaseLabelProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.views.properties.IPropertySheetPage;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.ui.FilesFollower;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.ui.ModelLabelProvider;
import com.humanfactor.emf.vernacular.edit.ui.ModelTreeViewer;

/**
 * A view that shows something about the object selected in another part of a
 * {@link ModelDocument}, such as the navigator or a table editor, and follows
 * the selection as it changes.
 * <p>
 * Subclasses say what to show for the selected object in
 * {@link #createContentProvider(AdapterFactory)}, whose input is that object.
 * The view:
 * <ul>
 * <li>follows any part that adapts to {@link ModelDocument}, including other
 * selection views, but not itself;</li>
 * <li>recomputes what it shows after each change to the model, so content that
 * depends on other objects stays current, and clears when its object is
 * deleted or the model closes;</li>
 * <li>can be pinned to keep showing one object;</li>
 * <li>opens an element by selecting it in the part the selection came from, or
 * in the navigator if that part has closed or shows another document;</li>
 * <li>undoes and redoes in its document;</li>
 * <li>is a selection provider, so the Properties view follows it too.</li>
 * </ul>
 */
public abstract class ModelSelectionView extends ViewPart implements IViewerProvider, IEditingDomainProvider {

	/** Shown while the view has no object. */
	public static final String NOTHING_SELECTED = Messages.ModelSelectionView_selectAnObjectInTheNavigator;

	private TreeViewer viewer;
	private ModelDocument document;
	private IWorkbenchPart source;
	private EObject input;
	private Action pin;
	private ModelLabelProvider labels;
	private CommandStack stack;
	private boolean refreshPending;
	private PartActions actions;

	private final ISelectionListener selectionListener = this::selectionChanged;

	private final CommandStackListener commandStackListener = event -> {
		actions.update();
		scheduleRefresh();
	};

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			listenTo(opened.getEditingDomain().getCommandStack());
			show(opened, null, null);
		}

		@Override
		public void closed(ModelDocument closed) {
			listenTo(closed.getEditingDomain().getCommandStack());
			show(closed, null, null);
		}

		@Override
		public void changedByOthers(ModelDocument changed) {
			// Shows another user's changes, or clears if they deleted the object shown.
			scheduleRefresh();
		}
	};

	/**
	 * Makes the content provider for this view. Its input is the selected
	 * object, and it is disposed with the view.
	 *
	 * @param adapterFactory the document's item providers
	 */
	protected abstract ITreeContentProvider createContentProvider(AdapterFactory adapterFactory);

	/** Whether the view shows this object; by default any object. */
	protected boolean accepts(EObject object) {
		return true;
	}

	/**
	 * The label provider for the view's elements: by default the document's,
	 * with styled labels, tooltips, and problem overlays when it validates.
	 * Subclasses may wrap it to label elements of their own, such as group rows.
	 */
	protected IBaseLabelProvider createLabelProvider(ModelLabelProvider documentLabels) {
		return documentLabels;
	}

	@Override
	public void createPartControl(Composite parent) {
		viewer = new ModelTreeViewer(parent, SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL);
		ControlNames.set(viewer.getControl(), this::getPartName);
		viewer.setUseHashlookup(true);
		viewer.addOpenListener(event -> open(event.getSelection()));
		getSite().setSelectionProvider(viewer);
		actions = new PartActions(getViewSite().getActionBars(), viewer.getControl());
		PartActions.addFind(getViewSite().getActionBars(), getSite(), this::getDocument);
		setContentDescription(NOTHING_SELECTED);

		pin = new Action(Messages.ModelSelectionView_pinToThisObject, IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				if (!isChecked()) {
					followCurrentSelection();
				}
			}
		};
		getViewSite().getActionBars().getToolBarManager().add(pin);
		FilesFollower.follow(viewer.getControl(), () -> input == null ? null : input.eClass().getEPackage(),
				this::refresh);

		getSite().getPage().addPostSelectionListener(selectionListener);
		followCurrentSelection();
	}

	/** Shows the selection of the active part, if it is one this view follows. */
	private void followCurrentSelection() {
		IWorkbenchPart active = getSite().getPage().getActivePart();
		if (active != null && active != this && active.getSite().getSelectionProvider() != null) {
			selectionChanged(active, active.getSite().getSelectionProvider().getSelection());
		}
	}

	private void selectionChanged(IWorkbenchPart part, ISelection selection) {
		if (part == this || isPinned() || viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		ModelDocument partDocument = part.getAdapter(ModelDocument.class);
		if (partDocument == null || !(selection instanceof IStructuredSelection structured)
				|| !(structured.getFirstElement() instanceof EObject object) || !accepts(object)) {
			// Group nodes, other kinds of selection and other parts keep the current object.
			return;
		}
		show(partDocument, part, object);
	}

	/**
	 * Shows an object of a document, or nothing for {@code null}, as though it
	 * had been selected in a part.
	 */
	public void show(ModelDocument newDocument, IWorkbenchPart newSource, EObject object) {
		if (newDocument != document) {
			unhook();
			document = newDocument;
			hook();
		}
		source = newSource;
		input = document == null ? null : object;
		viewer.setInput(input);
		updateDescription();
	}

	private void hook() {
		if (document == null) {
			return;
		}
		document.addListener(documentListener);
		listenTo(document.getEditingDomain().getCommandStack());
		labels = new ModelLabelProvider(document.getLabelAdapterFactory(), viewer);
		ColumnViewerToolTipSupport.enableFor(viewer);
		viewer.setContentProvider(createContentProvider(document.getEditingDomain().getAdapterFactory()));
		viewer.setLabelProvider(createLabelProvider(labels));
	}

	private void unhook() {
		if (document == null) {
			return;
		}
		document.removeListener(documentListener);
		listenTo(null);
		if (!viewer.getControl().isDisposed()) {
			viewer.setInput(null);
		}
		if (viewer.getContentProvider() != null) {
			viewer.getContentProvider().dispose();
		}
		if (viewer.getLabelProvider() != labels && viewer.getLabelProvider() != null) {
			viewer.getLabelProvider().dispose();
		}
		labels.dispose();
		labels = null;
	}

	/** Hears about changes on one command stack: the open model's, which changes as models open. */
	private void listenTo(CommandStack newStack) {
		if (stack != null) {
			stack.removeCommandStackListener(commandStackListener);
		}
		stack = newStack;
		if (stack != null) {
			stack.addCommandStackListener(commandStackListener);
		}
		actions.setDocument(newStack == null ? null : document);
	}

	private void updateDescription() {
		setContentDescription(input == null ? NOTHING_SELECTED : labels.getText(input));
	}

	/** Recomputes the view once, after the change that caused it has finished. */
	private void scheduleRefresh() {
		if (refreshPending || viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		refreshPending = true;
		viewer.getControl().getDisplay().asyncExec(() -> {
			refreshPending = false;
			refresh();
		});
	}

	/** Recomputes what the view shows, or clears it if its object left the model. */
	public void refresh() {
		if (viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		if (input != null && input.eResource() == null) {
			show(document, null, null);
			return;
		}
		viewer.refresh();
		if (input != null) {
			updateDescription();
		}
	}

	private void open(ISelection selection) {
		if (document != null && selection instanceof IStructuredSelection structured
				&& structured.getFirstElement() instanceof EObject object) {
			ShownDocument.reveal(getSite().getPage(), document, object, source);
		}
	}

	/** Returns the object shown, or {@code null}. */
	public EObject getInput() {
		return input;
	}

	/** Returns the document of the object shown, or {@code null}. */
	public ModelDocument getDocument() {
		return document;
	}

	public boolean isPinned() {
		return pin != null && pin.isChecked();
	}

	/** Keeps showing the current object, or follows the selection again. */
	public void setPinned(boolean pinned) {
		pin.setChecked(pinned);
		pin.run();
	}

	@Override
	public Viewer getViewer() {
		return viewer;
	}

	public TreeViewer getTreeViewer() {
		return viewer;
	}

	@Override
	public EditingDomain getEditingDomain() {
		return document == null ? null : document.getEditingDomain();
	}

	@Override
	public <T> T getAdapter(Class<T> type) {
		if (type == ModelDocument.class && document != null) {
			return type.cast(document);
		}
		if (type == IPropertySheetPage.class && document != null) {
			return type.cast(new DocumentPropertySheetPage(document));
		}
		return super.getAdapter(type);
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		getSite().getPage().removePostSelectionListener(selectionListener);
		if (viewer != null) {
			actions.dispose();
			unhook();
		}
		document = null;
		super.dispose();
	}
}
