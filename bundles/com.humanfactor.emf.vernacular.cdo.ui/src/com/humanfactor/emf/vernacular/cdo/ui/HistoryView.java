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

import java.util.List;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.WorkbenchException;
import org.eclipse.ui.part.ViewPart;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ui.Interaction;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentHistory;

/**
 * Lists a shared model's commits, newest first, with each commit's time, user
 * and comment (ON-06): the commits of the object selected in the navigator, a
 * table or another view, or of the whole model when nothing is selected. A
 * model whose repository keeps no history has none to list.
 * <p>
 * Open, or a double-click, opens the model as the selected commit left it in
 * a second window, read-only, with the same navigator, tables and views
 * ({@link ModelWorkbenchAdvisor#openWindow}). Compare with Now lists what
 * changed between that commit and now ({@link HistoryComparison}). In a
 * window showing a past commit, the view lists the commits up to it, and
 * Compare compares with the model now.
 */
public class HistoryView extends ViewPart {

	/** The view's id, as {@code com.humanfactor.emf.vernacular.cdo.ui}'s {@code plugin.xml} declares it. */
	public static final String ID = "com.humanfactor.emf.vernacular.cdo.ui.history";

	/** Shown when no shared model is open. */
	public static final String NO_MODEL = "Open a shared model to see its history.";

	private TableViewer viewer;
	private ModelDocument document;
	private EObject element;
	/** Given in place of the document's, or {@code null}. */
	private ValueEditors valueEditors;

	private final IAction openAction = new Action("&Open") {
		@Override
		public void run() {
			openSelected();
		}
	};
	private final IAction compareAction = new Action("&Compare with Now") {
		@Override
		public void run() {
			compareSelected();
		}
	};
	private final IAction newBranchAction = new Action("New &Branch from This Commit...") {
		@Override
		public void run() {
			newBranchFromSelected();
		}
	};
	private final IAction wholeModelAction = new Action("Show the &Whole Model's History") {
		@Override
		public void run() {
			show(document, null);
		}
	};

	private final ISelectionListener selectionListener = this::selectionChanged;

	private final DocumentListener documentListener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			show(opened, null);
		}

		@Override
		public void closed(ModelDocument closed) {
			show(closed, null);
		}

		@Override
		public void saved(ModelDocument saved) {
			reload();
		}

		@Override
		public void changedByOthers(ModelDocument changed) {
			reload();
		}
	};

	@Override
	public void createPartControl(Composite parent) {
		viewer = new TableViewer(parent, SWT.SINGLE | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		column("Time", 160, commit -> ModelWorkbenchAdvisor.commitTime(commit));
		column("User", 110, EDocumentCommit::user);
		column("Comment", 360, EDocumentCommit::comment);
		viewer.addOpenListener(event -> openSelected());
		viewer.addSelectionChangedListener(event -> updateActions());
		openAction.setId("com.humanfactor.emf.vernacular.cdo.ui.history.open");
		compareAction.setId("com.humanfactor.emf.vernacular.cdo.ui.history.compare");
		newBranchAction.setId("com.humanfactor.emf.vernacular.cdo.ui.history.newBranch");

		MenuManager menu = new MenuManager();
		menu.add(openAction);
		menu.add(compareAction);
		menu.add(newBranchAction);
		viewer.getControl().setMenu(menu.createContextMenu(viewer.getControl()));
		getViewSite().getActionBars().getToolBarManager().add(openAction);
		getViewSite().getActionBars().getToolBarManager().add(compareAction);
		getViewSite().getActionBars().getMenuManager().add(wholeModelAction);
		getSite().setSelectionProvider(viewer);

		getSite().getPage().addPostSelectionListener(selectionListener);
		show(ModelWorkbenchAdvisor.documentOf(getSite().getWorkbenchWindow()), null);
		IWorkbenchPart active = getSite().getPage().getActivePart();
		if (active != null && active != this && active.getSite().getSelectionProvider() != null) {
			selectionChanged(active, active.getSite().getSelectionProvider().getSelection());
		}
	}

	private void column(String title, int width, java.util.function.Function<EDocumentCommit, String> text) {
		TableViewerColumn column = new TableViewerColumn(viewer, SWT.NONE);
		column.getColumn().setText(title);
		column.getColumn().setWidth(width);
		column.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return element instanceof EDocumentCommit commit ? text.apply(commit) : "";
			}
		});
	}

	private void selectionChanged(IWorkbenchPart part, ISelection selection) {
		if (part == this || viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		ModelDocument partDocument = part.getAdapter(ModelDocument.class);
		if (partDocument == null || !(selection instanceof IStructuredSelection structured)) {
			return;
		}
		Object first = structured.getFirstElement();
		if (first == null) {
			show(partDocument, null);
		} else if (first instanceof EObject object) {
			show(partDocument, object);
		}
		// Group nodes and other kinds of selection keep what is shown.
	}

	/**
	 * Shows the commits of an object of a document, or of the whole model for
	 * {@code null}, as though it had been selected.
	 */
	public void show(ModelDocument newDocument, EObject object) {
		if (newDocument != document) {
			if (document != null) {
				document.removeListener(documentListener);
			}
			document = newDocument;
			if (document != null) {
				document.addListener(documentListener);
			}
		}
		element = document == null || object == null || object.eResource() == null
				|| object == document.getRoot() ? null : object;
		reload();
	}

	/** Lists the commits again, such as after a commit. */
	public void reload() {
		if (viewer == null || viewer.getControl().isDisposed()) {
			return;
		}
		if (element != null && element.eResource() == null) {
			element = null;
		}
		EDocumentHistory history = document == null ? null : document.getHistory();
		if (history == null) {
			viewer.setInput(List.of());
			setContentDescription(document == null || !document.isOpen() ? NO_MODEL
					: document.getDisplayName() + " keeps no history.");
			updateActions();
			return;
		}
		List<EDocumentCommit>[] commits = new List[1];
		EDocumentException[] failure = new EDocumentException[1];
		BusyIndicator.showWhile(viewer.getControl().getDisplay(), () -> {
			try {
				commits[0] = element == null ? history.getCommits(null) : history.getCommits(element, null);
			} catch (EDocumentException e) {
				failure[0] = e;
			}
		});
		if (failure[0] != null) {
			viewer.setInput(List.of());
			setContentDescription(failure[0].getDiagnostic().getMessage());
		} else {
			viewer.setInput(commits[0]);
			setContentDescription("History of " + (element == null ? document.getDisplayName() : label(element)));
		}
		updateActions();
	}

	private void updateActions() {
		boolean selected = getSelectedCommit() != null;
		openAction.setEnabled(selected);
		compareAction.setEnabled(selected);
		ModelDocument present = present();
		newBranchAction.setEnabled(selected && present != null && present.getBranches() != null
				&& !present.isDirty() && SharedModels.of(present) != null);
		wholeModelAction.setEnabled(element != null);
	}

	/** The commits listed, newest first. */
	@SuppressWarnings("unchecked")
	public List<EDocumentCommit> getCommits() {
		Object input = viewer == null ? null : viewer.getInput();
		return input instanceof List<?> list ? (List<EDocumentCommit>) list : List.of();
	}

	/** The commit selected, or {@code null}. */
	public EDocumentCommit getSelectedCommit() {
		if (viewer == null) {
			return null;
		}
		Object first = viewer.getStructuredSelection().getFirstElement();
		return first instanceof EDocumentCommit commit ? commit : null;
	}

	/** Selects a commit, as the user would. */
	public void select(EDocumentCommit commit) {
		viewer.setSelection(commit == null ? StructuredSelection.EMPTY : new StructuredSelection(commit), true);
	}

	/** The document whose history is shown, or {@code null}. */
	public ModelDocument getDocument() {
		return document;
	}

	/** The object whose history is shown, or {@code null} for the whole model. */
	public EObject getElement() {
		return element;
	}

	/** Open: opens the model as the selected commit left it in a second window. */
	public IAction getOpenAction() {
		return openAction;
	}

	/** Compare with Now: lists what changed between the selected commit and now. */
	public IAction getCompareAction() {
		return compareAction;
	}

	/**
	 * New Branch from This Commit...: creates a branch from the selected
	 * commit, as it left the model, and moves the model to it.
	 */
	public IAction getNewBranchAction() {
		return newBranchAction;
	}

	/** The document of the model now: the one shown, or the one a past commit's document shows. */
	private ModelDocument present() {
		return document == null ? null : document.getPresent() != null ? document.getPresent() : document;
	}

	private void newBranchFromSelected() {
		EDocumentCommit commit = getSelectedCommit();
		SharedModels shared = SharedModels.of(present());
		if (commit != null && shared != null) {
			shared.newBranch(commit);
		}
	}

	/** Turns values into text in Compare as these value editors do; by default the document's. */
	public void setValueEditors(ValueEditors editors) {
		this.valueEditors = java.util.Objects.requireNonNull(editors, "editors");
	}

	private void openSelected() {
		EDocumentCommit commit = getSelectedCommit();
		ModelWorkbenchAdvisor advisor = ModelWorkbenchAdvisor.getRunning();
		if (commit == null || document == null || advisor == null) {
			return;
		}
		ModelDocument present = document.getPresent() != null ? document.getPresent() : document;
		ModelDocument past = present.newDocument();
		Diagnostic opened = past.openPast(present, commit);
		if (opened.getSeverity() >= Diagnostic.ERROR) {
			showError("Open Failed", opened);
			return;
		}
		try {
			advisor.openWindow(past);
		} catch (WorkbenchException e) {
			past.close();
			showError("Open Failed", new org.eclipse.emf.common.util.BasicDiagnostic(Diagnostic.ERROR,
					ModelDocument.DIAGNOSTIC_SOURCE, 0, e.getMessage(), null));
		}
	}

	private void compareSelected() {
		EDocumentCommit commit = getSelectedCommit();
		if (commit == null || document == null) {
			return;
		}
		HistoryComparison[] comparison = new HistoryComparison[1];
		BusyIndicator.showWhile(viewer.getControl().getDisplay(), () -> comparison[0] = HistoryComparison
				.compare(document, commit, this::label,
					valueEditors != null ? valueEditors : document.getValueEditors(), failed -> showError("Compare Failed", failed)));
		if (comparison[0] != null) {
			new ComparisonDialog(getSite().getShell(), comparison[0],
					(document.getPresent() != null ? document.getPresent() : document).getDisplayName() + " as of "
							+ ModelWorkbenchAdvisor.commitTime(commit) + " and now").open();
		}
	}

	private void showError(String title, Diagnostic diagnostic) {
		Shell shell = getSite().getShell();
		ModelWorkbenchAdvisor advisor = ModelWorkbenchAdvisor.getRunning();
		Interaction interaction = advisor != null ? advisor.getDocumentActions().getInteraction()
				: Interaction.dialogs();
		interaction.showError(shell, title, diagnostic);
	}

	private String label(Object object) {
		if (document == null) {
			return String.valueOf(object);
		}
		Object provider = document.getLabelAdapterFactory().adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getText(object) : String.valueOf(object);
	}

	@Override
	public void setFocus() {
		viewer.getControl().setFocus();
	}

	@Override
	public void dispose() {
		getSite().getPage().removePostSelectionListener(selectionListener);
		if (document != null) {
			document.removeListener(documentListener);
			document = null;
		}
		super.dispose();
	}
}
