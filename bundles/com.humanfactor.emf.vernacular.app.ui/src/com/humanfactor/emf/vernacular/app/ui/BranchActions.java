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
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.widgets.Shell;

import com.humanfactor.emf.bindery.core.EDocumentBranches;
import com.humanfactor.emf.bindery.core.EDocumentCommit;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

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

	private final IAction switchAction = action(Messages.BranchActions_switchBranch, "switchBranch", this::switchBranch);
	private final IAction newAction = action(Messages.BranchActions_newBranch, "newBranch", () -> newBranch(null));
	private final IAction mergeAction = action(Messages.BranchActions_mergeBranch, "mergeBranch", this::mergeBranch);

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

		@Override
		public void connectionChanged(ModelDocument changed) {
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

	/** Enables the actions from the document's state; the tooltip of one that is disabled says why. */
	public void update() {
		String whyNot = document.whyCantSwitchBranch();
		DocumentActions.enable(switchAction, whyNot);
		DocumentActions.enable(newAction, whyNot);
		DocumentActions.enable(mergeAction, document.whyCantMergeBranch());
	}

	private void switchBranch() {
		List<String> others = otherBranches(Messages.BranchActions_switch, Messages.BranchActions_switchFailed);
		if (others == null) {
			return;
		}
		String chosen = actions.getInteraction().chooseBranch(shell(), Messages.BranchActions_switchBranch2,
				NLS.bind(Messages.BranchActions_switchTo, document.getDisplayName(), document.getBranch())
						+ changesStay(), others);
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
		String name = actions.getInteraction().askBranchName(shell(), (from == null
				? NLS.bind(Messages.BranchActions_nameOfNew, document.getBranch())
				: NLS.bind(Messages.BranchActions_nameOfNewAsOf, document.getBranch(),
				ModelWorkbenchAdvisor.commitTime(from))) + changesStay());
		if (name == null) {
			return null;
		}
		Diagnostic created = document.createBranch(name, from);
		if (report(Messages.BranchActions_newBranchFailed, created)) {
			update();
			return null;
		}
		String path = (String) created.getData().get(0);
		switchTo(path);
		update();
		return path;
	}

	private void mergeBranch() {
		List<String> others = otherBranches(Messages.BranchActions_merge, Messages.BranchActions_mergeFailed);
		if (others == null) {
			return;
		}
		String chosen = actions.getInteraction().chooseBranch(shell(), Messages.BranchActions_mergeBranch2,
				NLS.bind(Messages.BranchActions_mergeInto, document.getDisplayName(), document.getBranch()), others);
		if (chosen != null && savedFirst()) {
			OfflineActions offline = OfflineModels.isOffline(document) ? OfflineActions.of(document) : null;
			if (offline != null) {
				offline.mergeBranch(chosen);
			} else {
				report(Messages.BranchActions_mergeBranchFailed, document.mergeBranch(chosen));
			}
		}
		update();
	}

	private void switchTo(String branch) {
		if (savedFirst()) {
			report(Messages.BranchActions_switchBranchFailed, document.switchBranch(branch));
		}
	}

	/** Saves a local copy's changes, as Save does, telling the user if that fails; other models aren't saved. */
	private boolean savedFirst() {
		return !document.isDirty() || !document.getBranches().isKeptPerBranch() || actions.saveDocument();
	}

	/** What to tell the user of uncommitted changes when they are about to leave the branch. */
	private String changesStay() {
		return OfflineModels.isCommitNeeded(document)
				? "\n\n" + NLS.bind(Messages.BranchActions_changesStay, document.getBranch())
				: "";
	}

	/** The branches other than the model's, or {@code null} after saying why there are none to choose. */
	private List<String> otherBranches(String title, String failed) {
		EDocumentBranches branches = document.getBranches();
		if (branches == null) {
			return null;
		}
		List<String> others;
		try {
			others = branches.getBranches(null).stream().filter(b -> !b.equals(branches.getBranch())).toList();
		} catch (EDocumentException e) {
			actions.getInteraction().showError(shell(), failed, e.getDiagnostic());
			return null;
		}
		if (others.isEmpty()) {
			actions.getInteraction().showError(shell(), title,
					new BasicDiagnostic(Diagnostic.INFO, ModelDocument.DIAGNOSTIC_SOURCE, 0,
							NLS.bind(Messages.BranchActions_noOther, document.getDisplayName()), null));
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
