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

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.Consumer;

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
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.shared.ComparisonDialog;
import com.humanfactor.emf.vernacular.app.ui.shared.HistoryComparison;
import com.humanfactor.emf.vernacular.edit.ui.ControlNames;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentHistory;

/**
 * Lists a shared model's commits, newest first, with each commit's time, user
 * and comment (ON-06), for every engine that keeps history: CDO's, Vellum's
 * and EMFStore's. A model whose repository keeps no history has none to list,
 * and one never shared has none yet. A local copy lists the commits up to the
 * one it is based on; Update brings in newer ones.
 * <p>
 * While Follow the Selection is on, the view lists the commits of the object
 * selected in the navigator, a table or another view, or of the whole model
 * when nothing is selected. It starts on for a model worked on online, and off
 * for a local copy, whose engine may ask the server once for each commit to
 * learn which changed one object. What the user chooses then holds for every
 * model.
 * <p>
 * Each list asks the server. When it can't be reached, the view keeps the
 * commits it lists and says why it couldn't list them again.
 * <p>
 * Open, or a double-click, opens the model as the selected commit left it in
 * a second window, read-only, with the same navigator, tables and views
 * ({@link ModelWorkbenchAdvisor#openWindow}). Compare with Now lists what
 * changed between that commit and now ({@link HistoryComparison}). In a
 * window showing a past commit, the view lists the commits up to it, and
 * Compare compares with the model now.
 */
public class HistoryView extends ViewPart {

	/** The view's id, as {@code com.humanfactor.emf.vernacular.app.ui}'s {@code plugin.xml} declares it. */
	public static final String ID = "com.humanfactor.emf.vernacular.app.ui.history";

	/** Shown when no shared model is open. */
	public static final String NO_MODEL = "Open a shared model to see its history.";

	/** What creates a branch from a commit of each document whose model has branches. */
	private static final Map<ModelDocument, Consumer<EDocumentCommit>> branching = Collections
			.synchronizedMap(new WeakHashMap<>());

	private TableViewer viewer;
	private ModelDocument document;
	private EObject element;
	/** What the commits listed are of, which stay listed when the server can't be asked again. */
	private ModelDocument listedDocument;
	private EObject listedElement;
	/** What the user chose for Follow the Selection, or {@code null} for what suits the document. */
	private Boolean follow;
	/** Given in place of the document's, or {@code null}. */
	private ValueEditors valueEditors;

	/** Where the last selection was made, and it, for when Follow the Selection is turned on. */
	private IWorkbenchPart lastPart;
	private ISelection lastSelection;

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

	private final IAction followAction = new Action("&Follow the Selection", IAction.AS_CHECK_BOX) {
		@Override
		public void run() {
			setFollowingSelection(isChecked());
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
		public void committed(ModelDocument committed) {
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
		ControlNames.set(viewer.getTable(), "Commits");
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		column("Time", 160, commit -> ModelWorkbenchAdvisor.commitTime(commit));
		column("User", 110, EDocumentCommit::user);
		column("Comment", 360, EDocumentCommit::comment);
		viewer.addOpenListener(event -> openSelected());
		viewer.addSelectionChangedListener(event -> updateActions());
		openAction.setId(ID + ".open");
		compareAction.setId(ID + ".compare");
		newBranchAction.setId(ID + ".newBranch");
		followAction.setId(ID + ".follow");

		MenuManager menu = new MenuManager();
		menu.setRemoveAllWhenShown(true);
		menu.addMenuListener(manager -> {
			manager.add(openAction);
			manager.add(compareAction);
			if (hasBranches()) {
				manager.add(newBranchAction);
			}
		});
		viewer.getControl().setMenu(menu.createContextMenu(viewer.getControl()));
		getViewSite().getActionBars().getToolBarManager().add(openAction);
		getViewSite().getActionBars().getToolBarManager().add(compareAction);
		getViewSite().getActionBars().getMenuManager().add(followAction);
		getViewSite().getActionBars().getMenuManager().add(wholeModelAction);
		getSite().setSelectionProvider(viewer);

		getSite().getPage().addPostSelectionListener(selectionListener);
		show(ShownDocument.of(getSite().getPage()), null);
		followActivePart();
	}

	private void followActivePart() {
		IWorkbenchPart active = getSite().getPage().getActivePart();
		if (active != null && active != this && active.getSite().getSelectionProvider() != null) {
			selectionChanged(active, active.getSite().getSelectionProvider().getSelection());
		}
	}

	/** Whether the view lists the commits of what is selected, or only of whole models. */
	public boolean isFollowingSelection() {
		return isFollowing(document);
	}

	private boolean isFollowing(ModelDocument shown) {
		return follow != null ? follow : !OfflineModels.isOffline(shown);
	}

	/** Follow the Selection, as the user would choose it: turned off, the view lists the whole model's commits. */
	public void setFollowingSelection(boolean following) {
		follow = following;
		if (!following) {
			if (element != null) {
				show(document, null);
			}
		} else {
			// Choosing it makes this view the active part, so what was selected before is remembered.
			if (lastPart != null) {
				selectionChanged(lastPart, lastSelection);
			}
		}
		updateActions();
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
		lastPart = part;
		lastSelection = selection;
		if (!isFollowing(partDocument)) {
			if (partDocument != document) {
				show(partDocument, null);
			}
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

	/**
	 * Offers New Branch from This Commit... for a document's model while it
	 * has branches ({@link ModelDocument#getBranches}), as CDO's do.
	 *
	 * @param create asks for the branch's name and creates it from the commit,
	 *               or {@code null} to stop offering it
	 */
	public static void setBranching(ModelDocument document, Consumer<EDocumentCommit> create) {
		Objects.requireNonNull(document, "document");
		if (create == null) {
			branching.remove(document);
		} else {
			branching.put(document, create);
		}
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
			list(List.of());
			setContentDescription(document == null || !document.isOpen() ? NO_MODEL
					: document.getDisplayName() + (OfflineModels.isOffline(document) && !OfflineModels.isShared(document)
							? " isn't shared yet, so it has no history."
							: " keeps no history."));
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
			String reason = failure[0].getDiagnostic().getMessage();
			if (listedDocument == document && listedElement == element && !getCommits().isEmpty()) {
				setContentDescription(title() + ", as last listed. " + reason);
			} else {
				list(List.of());
				setContentDescription(reason);
			}
		} else {
			EDocumentCommit selected = getSelectedCommit();
			list(commits[0]);
			if (selected != null) {
				commits[0].stream().filter(commit -> commit.id().equals(selected.id())).findFirst().ifPresent(this::select);
			}
			setContentDescription(title());
		}
		updateActions();
	}

	private String title() {
		return "History of " + (element == null ? document.getDisplayName() : label(element));
	}

	private void list(List<EDocumentCommit> commits) {
		listedDocument = document;
		listedElement = element;
		viewer.setInput(commits);
	}

	/** Whether the model has branches, and something creates them. */
	private boolean hasBranches() {
		ModelDocument present = present();
		return present != null && present.getBranches() != null && branching.containsKey(present);
	}

	private void updateActions() {
		boolean selected = getSelectedCommit() != null;
		openAction.setEnabled(selected);
		compareAction.setEnabled(selected);
		newBranchAction.setEnabled(selected && hasBranches() && !present().isDirty());
		followAction.setChecked(isFollowingSelection());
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
	 * commit, as it left the model, and moves the model to it. In the context
	 * menu only of a model that has branches.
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
		Consumer<EDocumentCommit> create = hasBranches() ? branching.get(present()) : null;
		if (commit != null && create != null) {
			create.accept(commit);
		}
	}

	/** Turns values into text in Compare as these value editors do; by default the document's. */
	public void setValueEditors(ValueEditors editors) {
		this.valueEditors = Objects.requireNonNull(editors, "editors");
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
		Interaction interaction = DocumentHost.getInteraction(present());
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
		lastPart = null;
		lastSelection = null;
		super.dispose();
	}
}
