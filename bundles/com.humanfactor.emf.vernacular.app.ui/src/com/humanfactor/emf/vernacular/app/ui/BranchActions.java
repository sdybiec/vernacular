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
import java.util.WeakHashMap;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.bindery.core.EDocumentBranches;
import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;

/**
 * File &gt; Switch Branch..., New Branch... and Merge Branch..., for a shared
 * model on any engine that has branches (ON-06), such as CDO's and Vellum's:
 * they move the model to another branch, create one and move to it, and merge
 * another branch into the uncommitted changes. The {@link HistoryView}'s New
 * Branch from This Commit... starts one at a past commit.
 * <p>
 * Where the engine keeps a local copy of each branch, as Vellum's does, the
 * user needn't commit first: uncommitted changes stay on the branch they were
 * made on, and the questions say so. On CDO they have to be committed or
 * rolled back before switching. A merge's conflicts, and the objects that
 * share a key because of it, are asked about as after another user's commit,
 * an Update or a Sync.
 * <p>
 * {@link OfflineActions} and CDO's {@code SharedModels} add them;
 * {@link DocumentActions#addBranchActions()} does for an application with
 * neither.
 */
public final class BranchActions {

	/** Each document's, while added. */
	private static final Map<ModelDocument, BranchActions> added = Collections.synchronizedMap(new WeakHashMap<>());

	private final ModelDocument document;
	private final DocumentActions actions;

	private final IAction switchAction = action("Switch &Branch...", "switchBranch", this::switchBranch);
	private final IAction newAction = action("New Br&anch...", "newBranch", () -> newBranch(null));
	private final IAction mergeAction = action("&Merge Branch...", "mergeBranch", this::mergeBranch);

	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			update();
		}

		@Override
		public void closed(ModelDocument closed) {
			update();
		}

		@Override
		public void saved(ModelDocument saved) {
			update();
		}

		@Override
		public void committed(ModelDocument committed) {
			// Share gives a model its branches.
			update();
		}

		@Override
		public void dirtyChanged(ModelDocument changed, boolean dirty) {
			update();
		}

		@Override
		public void branchChanged(ModelDocument changed, String branch) {
			update();
		}
	};

	BranchActions(ModelDocument document, DocumentActions actions) {
		this.document = document;
		this.actions = actions;
		document.addListener(listener);
		added.put(document, this);
		update();
	}

	/** A document's, or {@code null} if its application doesn't offer them. */
	public static BranchActions of(ModelDocument document) {
		return document == null ? null : added.get(document);
	}

	/** Switch Branch...: moves the model to another branch. */
	public IAction getSwitchBranchAction() {
		return switchAction;
	}

	/** New Branch...: creates a branch from the model's and moves the model to it. */
	public IAction getNewBranchAction() {
		return newAction;
	}

	/** Merge Branch...: merges another branch into the model's uncommitted changes. */
	public IAction getMergeBranchAction() {
		return mergeAction;
	}

	/** Enables the actions from the document's state. */
	public void update() {
		boolean movable = document.canSwitchBranch();
		switchAction.setEnabled(movable);
		newAction.setEnabled(movable);
		mergeAction.setEnabled(document.getBranches() != null && !document.isReadOnly());
	}

	private void switchBranch() {
		List<String> others = otherBranches("Switch Branch");
		if (others == null) {
			return;
		}
		String chosen = actions.getInteraction().chooseBranch(shell(), "Switch Branch",
				"Switch " + document.getDisplayName() + " from " + document.getBranch() + " to:" + changesStay(), others);
		if (chosen != null) {
			switchTo(chosen);
		}
		update();
	}

	/**
	 * New Branch...: asks for a name, creates the branch from the model's
	 * branch, or from a past commit, and moves the model to it.
	 *
	 * @param from a commit of the model's history to branch from, or
	 *             {@code null} for the branch as it is now
	 * @return the new branch's path, or {@code null} if none was created
	 */
	public String newBranch(EDocumentCommit from) {
		if (!document.canSwitchBranch()) {
			return null;
		}
		String name = actions.getInteraction().askBranchName(shell(), "Name of the new branch from " + document.getBranch()
				+ (from == null ? "" : " as of " + ModelWorkbenchAdvisor.commitTime(from)) + ":" + changesStay());
		if (name == null) {
			return null;
		}
		Diagnostic created = document.createBranch(name, from);
		if (report("New Branch Failed", created)) {
			update();
			return null;
		}
		String path = (String) created.getData().get(0);
		switchTo(path);
		update();
		return path;
	}

	private void mergeBranch() {
		List<String> others = otherBranches("Merge Branch");
		if (others == null) {
			return;
		}
		String chosen = actions.getInteraction().chooseBranch(shell(), "Merge Branch",
				"Merge into " + document.getDisplayName() + " on " + document.getBranch() + ":", others);
		if (chosen != null && savedFirst()) {
			OfflineActions offline = OfflineModels.isOffline(document) ? OfflineActions.of(document) : null;
			if (offline != null) {
				offline.mergeBranch(chosen);
			} else {
				report("Merge Branch Failed", document.mergeBranch(chosen));
			}
		}
		update();
	}

	private void switchTo(String branch) {
		if (savedFirst()) {
			report("Switch Branch Failed", document.switchBranch(branch));
		}
	}

	/** Saves a local copy's changes, as Save does, telling the user if that fails; other models aren't saved. */
	private boolean savedFirst() {
		return !document.isDirty() || !document.getBranches().isKeptPerBranch() || actions.saveDocument();
	}

	/** What to tell the user of uncommitted changes when they are about to leave the branch. */
	private String changesStay() {
		return OfflineModels.isCommitNeeded(document)
				? "\n\nYour uncommitted changes stay on " + document.getBranch() + "."
				: "";
	}

	/** The branches other than the model's, or {@code null} after saying why there are none to choose. */
	private List<String> otherBranches(String title) {
		EDocumentBranches branches = document.getBranches();
		if (branches == null) {
			return null;
		}
		List<String> others;
		try {
			others = branches.getBranches(null).stream().filter(b -> !b.equals(branches.getBranch())).toList();
		} catch (EDocumentException e) {
			actions.getInteraction().showError(shell(), title + " Failed", e.getDiagnostic());
			return null;
		}
		if (others.isEmpty()) {
			actions.getInteraction().showError(shell(), title,
					new BasicDiagnostic(Diagnostic.INFO, ModelDocument.DIAGNOSTIC_SOURCE, 0,
							document.getDisplayName() + " has no other branch; create one with New Branch....", null));
			return null;
		}
		return others;
	}

	/** Shows a failure; whether there was one. */
	private boolean report(String title, Diagnostic result) {
		if (result.getSeverity() >= Diagnostic.ERROR && result.getSeverity() != Diagnostic.CANCEL) {
			actions.getInteraction().showError(shell(), title, result);
			return true;
		}
		return false;
	}

	private Shell shell() {
		return actions.getShellProvider().getShell();
	}

	/** Stops following the document. */
	void dispose() {
		added.remove(document, this);
		document.removeListener(listener);
	}

	private static IAction action(String text, String id, Runnable run) {
		Action action = new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
		action.setId("com.humanfactor.emf.vernacular.app.ui." + id);
		return action;
	}
}
