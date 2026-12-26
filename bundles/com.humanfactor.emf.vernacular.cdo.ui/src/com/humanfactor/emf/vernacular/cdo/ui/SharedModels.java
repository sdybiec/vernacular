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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Predicate;

import org.eclipse.emf.cdo.CDOObject;
import org.eclipse.emf.cdo.eresource.CDOResourceNode;
import org.eclipse.emf.cdo.util.CDOUtil;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.emf.spi.cdo.InternalCDOObject;
import org.eclipse.emf.spi.cdo.InternalCDOView;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.widgets.Display;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictDialog;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictResolver;
import com.humanfactor.emf.vernacular.app.ui.shared.KeyConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.QuerySearch;
import com.humanfactor.emf.vernacular.app.ui.DocumentActions;
import com.humanfactor.emf.vernacular.app.ui.ModelWorkbenchAdvisor;
import com.humanfactor.emf.vernacular.edit.action.ObjectAction;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflicts;
import com.humanfactor.emf.bindery.core.EDocumentKeyConflict;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.core.EDocumentListener;
import com.humanfactor.emf.bindery.core.EDocumentLocks;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocument;
import com.humanfactor.emf.bindery.engine.cdo.CdoDocumentEngine;

/**
 * Shows models shared through a CDO server in a Vernacular application: each
 * object's state and locks as overlays on its icon
 * ({@link SharedStateAdapterFactory}), Commit and Rollback in the File menu
 * after Save As... and in the toolbar after Save, and File &gt; Open Shared...
 * after Open..., which asks with Bindery's location dialog. When another
 * user's commit leaves objects in conflict, or Commit is refused because of
 * one (EDOC-701), it asks what to keep with a {@link ConflictDialog}; File &gt;
 * Resolve Conflicts... asks again.
 * <p>
 * When the document's {@link com.humanfactor.emf.vernacular.edit.Interaction#commitComment
 * interaction asks for commit comments}, Commit asks for one and records it
 * with the commit. File &gt; History opens the {@link HistoryView}, which
 * lists the model's commits and opens past ones (ON-06).
 * <p>
 * When the repository has branches, File &gt; Switch Branch..., New Branch...
 * and Merge Branch... move the model to another branch, create one and move
 * to it, and merge another branch into the uncommitted changes; conflicts
 * from a merge go to the {@link ConflictDialog} like a commit's.
 * <p>
 * Lock and Unlock are object actions on the shared model's objects
 * ({@link #getLockAction()}, {@link #getUnlockAction()}), added to the
 * document's {@link com.humanfactor.emf.vernacular.edit.Interaction}: they take and release
 * CDO write locks on the selected objects, not their contents. Objects another
 * user has locked can't be changed, and their tooltips name the holder.
 * <p>
 * An application installs it once, when it creates its workbench advisor and
 * before the workbench window opens:
 *
 * <pre>
 * protected ModelWorkbenchAdvisor createAdvisor() {
 * 	ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(document, "Librarian", PERSPECTIVE, List.of("library"));
 * 	SharedModels.install(advisor);
 * 	return advisor;
 * }
 * </pre>
 */
public final class SharedModels {

	/** Each document's, while installed. */
	private static final java.util.Map<ModelDocument, SharedModels> installed = java.util.Collections
			.synchronizedMap(new java.util.WeakHashMap<>());

	private final ModelDocument document;
	private final DocumentActions actions;
	private final Executor display;
	private final List<SharedStateAdapterFactory> layers = new CopyOnWriteArrayList<>();

	private final IAction openSharedAction = action("Open S&hared...", this::openShared);
	private final IAction commitAction = action("Co&mmit", this::commit);
	private final IAction rollbackAction = action("&Rollback", this::rollback);
	private final IAction resolveAction = action("Resolve Con&flicts...", this::resolveConflicts);
	private final IAction historyAction = action("&History", this::showHistory);
	private final IAction switchBranchAction = action("Switch &Branch...", this::switchBranch);
	private final IAction newBranchAction = action("New Br&anch...", () -> newBranch(null));
	private final IAction mergeBranchAction = action("&Merge Branch...", this::mergeBranch);

	private final ObjectAction lockAction = ObjectAction
			.matching(this::lockable, "com.humanfactor.emf.vernacular.cdo.ui.lock", "Lock")
			.enabledWhen(objects -> whyNot(objects, EDocumentLocks.LockState.NONE))
			.performing((domain, objects) -> lock(objects));
	private final ObjectAction unlockAction = ObjectAction
			.matching(this::lockable, "com.humanfactor.emf.vernacular.cdo.ui.unlock", "Unlock")
			.enabledWhen(objects -> whyNot(objects, EDocumentLocks.LockState.YOURS))
			.performing((domain, objects) -> unlock(objects));

	private ConflictResolver resolver = ConflictResolver.dialog();
	/** Given in place of the document's, or {@code null}. */
	private ValueEditors valueEditors;
	private boolean resolving;
	private boolean resolvePending;
	private final Predicate<Diagnostic> saveFailureHandler = this::commitRefused;

	private CommandStack stack;
	private EDocument followed;

	private final CommandStackListener stackListener = event -> refresh();

	private final EDocumentListener locksListener = new EDocumentListener() {
		@Override
		public void locksChanged(EDocument changed) {
			SharedModels.this.display.execute(SharedModels.this::refresh);
		}

		@Override
		public void committed(EDocument changed) {
			SharedModels.this.display.execute(SharedModels.this::refresh);
		}
	};

	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			follow();
			refresh();
		}

		@Override
		public void closed(ModelDocument closed) {
			follow();
			update();
		}

		@Override
		public void saved(ModelDocument saved) {
			refresh();
		}

		@Override
		public void dirtyChanged(ModelDocument changed, boolean dirty) {
			refresh();
		}

		@Override
		public void changedByOthers(ModelDocument changed) {
			refresh();
		}

		@Override
		public void conflictsChanged(ModelDocument changed, boolean conflicts) {
			refresh();
			// Another user's commit left objects in conflict: ask what to keep, once the event is over.
			if (conflicts && isCdo() && !resolving && !resolvePending) {
				resolvePending = true;
				display.execute(() -> {
					resolvePending = false;
					if (document.hasConflicts()) {
						resolveConflicts();
					}
				});
			}
		}
	};

	private SharedModels(ModelDocument document, DocumentActions actions, Executor display) {
		this.document = Objects.requireNonNull(document, "document");
		this.actions = Objects.requireNonNull(actions, "actions");
		this.display = Objects.requireNonNull(display, "display");
		openSharedAction.setId("com.humanfactor.emf.vernacular.cdo.ui.openShared");
		commitAction.setId("com.humanfactor.emf.vernacular.cdo.ui.commit");
		rollbackAction.setId("com.humanfactor.emf.vernacular.cdo.ui.rollback");
		resolveAction.setId("com.humanfactor.emf.vernacular.cdo.ui.resolveConflicts");
		historyAction.setId("com.humanfactor.emf.vernacular.cdo.ui.showHistory");
		switchBranchAction.setId("com.humanfactor.emf.vernacular.cdo.ui.switchBranch");
		newBranchAction.setId("com.humanfactor.emf.vernacular.cdo.ui.newBranch");
		mergeBranchAction.setId("com.humanfactor.emf.vernacular.cdo.ui.mergeBranch");
		document.addLabelLayer(below -> {
			SharedStateAdapterFactory layer = new SharedStateAdapterFactory(below,
					() -> document.getEDocument() instanceof CdoDocument cdo && !cdo.isOffline() ? cdo : null);
			layers.add(layer);
			return layer;
		});
		actions.addSaveFailureHandler(saveFailureHandler);
		actions.addOpenAction(openSharedAction);
		actions.addSaveAction(commitAction);
		actions.addSaveAction(rollbackAction);
		actions.addSaveAction(resolveAction);
		actions.addSaveAction(historyAction);
		actions.addMenuAction(switchBranchAction);
		actions.addMenuAction(newBranchAction);
		actions.addMenuAction(mergeBranchAction);
		com.humanfactor.emf.vernacular.edit.Interaction interaction = document.getInteraction();
		if (interaction.getActions().stream().noneMatch(action -> action.getId().equals(lockAction.getId()))) {
			interaction.action(lockAction).action(unlockAction);
		}
		if (document.getFinder().getServerSearch() instanceof QuerySearch search) {
			search.setLoaded(SharedModels::loaded);
		}
		document.addListener(listener);
		installed.put(document, this);
		follow();
		update();
	}

	/**
	 * The objects of a shared model already loaded, which Find checks for text
	 * in labels and values the server can't search, without loading more.
	 */
	static List<EObject> loaded(EObject scope) {
		CDOObject object = CDOUtil.getCDOObject(scope, false);
		if (object == null || !(object.cdoView() instanceof InternalCDOView view)) {
			return List.of();
		}
		List<EObject> loaded = new ArrayList<>();
		for (InternalCDOObject each : view.getObjectsList()) {
			EObject eObject = CDOUtil.getEObject(each);
			if (eObject != null && !(eObject instanceof CDOResourceNode)) {
				loaded.add(eObject);
			}
		}
		return loaded;
	}

	/** The one installed for a document, or {@code null}. */
	public static SharedModels of(ModelDocument document) {
		return document == null ? null : installed.get(document);
	}

	/** Installs it in an application's workbench advisor, before the workbench window opens. */
	public static SharedModels install(ModelWorkbenchAdvisor advisor) {
		return install(advisor.getDocument(), advisor.getDocumentActions());
	}

	/** Installs it for a document and its File actions, before the menus are filled. */
	public static SharedModels install(ModelDocument document, DocumentActions actions) {
		return new SharedModels(document, actions, runnable -> {
			Display current = Display.getDefault();
			if (!current.isDisposed()) {
				current.asyncExec(runnable);
			}
		});
	}

	/** Installs it, running what Bindery reports on its own threads through {@code display}, such as in tests. */
	public static SharedModels install(ModelDocument document, DocumentActions actions, Executor display) {
		return new SharedModels(document, actions, display);
	}

	/** File &gt; Open Shared...: opens a model from a server. */
	public IAction getOpenSharedAction() {
		return openSharedAction;
	}

	/** Commit: sends the changes to the server, as Save does. */
	public IAction getCommitAction() {
		return commitAction;
	}

	/** Rollback: discards the changes not yet committed, after asking. */
	public IAction getRollbackAction() {
		return rollbackAction;
	}

	/** Resolve Conflicts...: asks again what to keep for the objects in conflict. */
	public IAction getResolveConflictsAction() {
		return resolveAction;
	}

	/** History: opens the {@link HistoryView} on the model's commits. */
	public IAction getHistoryAction() {
		return historyAction;
	}

	/** Switch Branch...: moves the model to another branch, once its changes are committed or rolled back. */
	public IAction getSwitchBranchAction() {
		return switchBranchAction;
	}

	/** New Branch...: creates a branch under the model's and moves the model to it. */
	public IAction getNewBranchAction() {
		return newBranchAction;
	}

	/** Merge Branch...: merges another branch into the model's uncommitted changes. */
	public IAction getMergeBranchAction() {
		return mergeBranchAction;
	}

	/** Asks about conflicts another way, such as in tests. */
	public SharedModels setConflictResolver(ConflictResolver resolver) {
		this.resolver = Objects.requireNonNull(resolver, "resolver");
		return this;
	}

	/** Turns values into text in the conflict dialog as these value editors do; by default the document's. */
	public SharedModels setValueEditors(ValueEditors editors) {
		this.valueEditors = Objects.requireNonNull(editors, "editors");
		return this;
	}

	/** The state overlay layers, one for each set of item providers below, such as to move an overlay. */
	public List<SharedStateAdapterFactory> getStateLayers() {
		return List.copyOf(layers);
	}

	/** Enables the actions from the document's state. */
	public void update() {
		boolean writable = isCdo() && !document.isReadOnly();
		commitAction.setEnabled(writable && document.isDirty());
		rollbackAction.setEnabled(writable && document.isDirty());
		resolveAction.setEnabled(writable && (document.hasConflicts() || !document.getKeyConflicts().isEmpty()));
		openSharedAction.setEnabled(!sharedEngines().isEmpty());
		historyAction.setEnabled(document.getHistory() != null);
		boolean branches = document.getBranches() != null;
		switchBranchAction.setEnabled(branches && !document.isDirty());
		newBranchAction.setEnabled(branches && !document.isDirty());
		mergeBranchAction.setEnabled(branches && !document.isReadOnly());
	}

	/**
	 * Whether the open document is a CDO model worked on online; offline
	 * engines, the CDO engine's offline mode among them, have Vernacular's
	 * offline actions ({@link com.humanfactor.emf.vernacular.app.ui.OfflineActions}).
	 */
	private boolean isCdo() {
		return document.isOpen() && document.getEDocument() instanceof CdoDocument cdo && !cdo.isOffline();
	}

	/** Lock: takes write locks on the selected objects of a shared model, not their contents. */
	public ObjectAction getLockAction() {
		return lockAction;
	}

	/** Unlock: releases the user's locks on the selected objects before Commit or Rollback would. */
	public ObjectAction getUnlockAction() {
		return unlockAction;
	}

	/** Whether Lock and Unlock are offered for an object: one of the open, writable shared model's. */
	private boolean lockable(EObject object) {
		EDocument shared = document.getEDocument();
		return shared != null && shared.isOpen() && shared.getLocks() != null && !document.isReadOnly()
				&& object.eResource() != null && object.eResource().getResourceSet() == shared.getEditingDomain()
						.getResourceSet();
	}

	/** {@code null} if every object is in the lock state, else why not, naming the first that isn't. */
	private String whyNot(List<EObject> objects, EDocumentLocks.LockState wanted) {
		EDocumentLocks locks = document.getEDocument() == null ? null : document.getEDocument().getLocks();
		if (locks == null) {
			return "Not a shared model";
		}
		for (EObject object : objects) {
			EDocumentLocks.LockState state = locks.getLockState(object);
			if (state != wanted) {
				String name = label(object);
				return switch (state) {
				case OTHERS -> {
					String holder = locks.getLockHolder(object);
					yield name + " is locked by " + (holder == null || holder.isBlank() ? "another user" : holder);
				}
				case YOURS -> name + " is already locked by you";
				case NONE -> name + " is not locked by you";
				};
			}
		}
		return null;
	}

	private void lock(List<EObject> objects) {
		try {
			document.getEDocument().getLocks().lock(objects, null);
		} catch (EDocumentException e) {
			// Such as EDOC-704, when another user took a lock first.
			actions.getInteraction().showError(actions.getShellProvider().getShell(), "Lock Failed",
					e.getDiagnostic());
		}
		refresh();
	}

	private void unlock(List<EObject> objects) {
		document.getEDocument().getLocks().unlock(objects);
		refresh();
	}

	/** Updates the actions and the overlays of the objects shown. Call it on the display thread. */
	public void refresh() {
		update();
		layers.forEach(SharedStateAdapterFactory::refresh);
	}

	private void follow() {
		CommandStack nextStack = document.isOpen() ? document.getEditingDomain().getCommandStack() : null;
		if (nextStack != stack) {
			if (stack != null) {
				stack.removeCommandStackListener(stackListener);
			}
			stack = nextStack;
			if (stack != null) {
				stack.addCommandStackListener(stackListener);
			}
		}
		EDocument next = document.isOpen() && document.isShared() ? document.getEDocument() : null;
		if (next != followed) {
			if (followed != null) {
				followed.removeListener(locksListener);
			}
			followed = next;
			if (followed != null) {
				followed.addListener(locksListener);
			}
		}
	}

	private List<EDocumentEngine> sharedEngines() {
		EDocumentEngines engines = document.getEngines();
		return engines == null ? List.of() : engines.findEngine(CdoDocumentEngine.ID).map(List::of).orElse(List.of());
	}

	private void openShared() {
		List<EDocumentEngine> engines = sharedEngines();
		if (engines.isEmpty()) {
			return;
		}
		URI uri = actions.getInteraction().chooseShared(actions.getShellProvider().getShell(), engines);
		if (uri != null) {
			actions.open(uri);
		}
	}

	private void commit() {
		if (document.isDirty()) {
			String comment = null;
			if (document.getInteraction().isCommitComment()) {
				comment = actions.getInteraction().askCommitComment(actions.getShellProvider().getShell(),
						document.getDisplayName());
				if (comment == null) {
					return;
				}
			}
			Diagnostic committed = document.save(comment);
			if (!commitRefused(committed) && committed.getSeverity() >= Diagnostic.ERROR && committed.getSeverity() != Diagnostic.CANCEL) {
				// Such as EDOC-704, which names the locked object and the user holding it.
				actions.getInteraction().showError(actions.getShellProvider().getShell(), "Commit Failed", committed);
			}
		}
		refresh();
	}

	/**
	 * After a Commit, or Save, which is the same: if it was refused because
	 * objects are in conflict (EDOC-701) or share a key (EDOC-708), asks what
	 * to keep; then the user commits again.
	 *
	 * @return whether it was refused for that
	 */
	private boolean commitRefused(Diagnostic result) {
		if (isCdo() && (result.getCode() == EDocumentError.COMMIT_REFUSED.getNumber() && document.hasConflicts()
				|| result.getCode() == EDocumentError.DUPLICATE_KEY.getNumber()
						&& !document.getKeyConflicts().isEmpty())) {
			resolveConflicts();
			return true;
		}
		return false;
	}

	/**
	 * Shows the objects in conflict, then those that share a key, and resolves
	 * them as the user chooses, or rolls back.
	 */
	private void resolveConflicts() {
		EDocument shared = document.getEDocument();
		EDocumentConflicts conflicts = shared == null ? null : shared.getConflicts();
		if (resolving || !isCdo() || conflicts == null
				|| conflicts.getConflicts().isEmpty() && document.getKeyConflicts().isEmpty()) {
			return;
		}
		resolving = true;
		try {
			if (conflicts.getConflicts().isEmpty() || resolveObjects(shared, conflicts)) {
				resolveKeys(shared);
			}
		} catch (EDocumentException e) {
			actions.getInteraction().showError(actions.getShellProvider().getShell(), "Resolve Failed",
					e.getDiagnostic());
		} finally {
			resolving = false;
		}
		refresh();
	}

	/** Asks about the objects in conflict; whether they were resolved, not rolled back or left. */
	private boolean resolveObjects(EDocument shared, EDocumentConflicts conflicts) throws EDocumentException {
		ConflictChoices choices = new ConflictChoices(conflicts.getConflicts(), this::label, valueEditors());
		ConflictChoices.Outcome outcome = resolver.resolve(actions.getShellProvider().getShell(), choices,
				shared.getDisplayName());
		if (outcome == ConflictChoices.Outcome.RESOLVE) {
			conflicts.resolve(choices.getChoices(), null);
			return true;
		}
		if (outcome == ConflictChoices.Outcome.ROLL_BACK && shared instanceof CdoDocument cdo) {
			cdo.rollback();
		}
		return false;
	}

	/** Asks which to keep of the objects that share a key, if any do. */
	private void resolveKeys(EDocument shared) {
		List<EDocumentKeyConflict> duplicates = document.getKeyConflicts();
		if (duplicates.isEmpty()) {
			return;
		}
		KeyConflictChoices choices = new KeyConflictChoices(duplicates, shared.getDisplayName(), this::label,
				valueEditors());
		if (resolver.resolveKeys(actions.getShellProvider().getShell(), choices, shared.getDisplayName())) {
			report("Resolve Failed", document.resolveKeys(choices.getChoices()));
		}
	}

	private ValueEditors valueEditors() {
		return valueEditors != null ? valueEditors : document.getValueEditors();
	}

	private void switchBranch() {
		List<String> others = otherBranches("Switch Branch");
		if (others == null) {
			return;
		}
		String chosen = actions.getInteraction().chooseBranch(actions.getShellProvider().getShell(), "Switch Branch",
				"Switch " + document.getDisplayName() + " from " + document.getBranch() + " to:", others);
		if (chosen != null) {
			report("Switch Branch Failed", document.switchBranch(chosen));
		}
		refresh();
	}

	/**
	 * New Branch...: asks for a name, creates the branch under the model's
	 * branch, or under the branch a past commit was made on, and moves the
	 * model to it.
	 *
	 * @param from a commit of the model's history to branch from, or
	 *             {@code null} for the branch as it is now
	 * @return the new branch's path, or {@code null} if none was created
	 */
	public String newBranch(com.humanfactor.emf.bindery.core.EDocumentCommit from) {
		if (document.getBranches() == null || document.isDirty()) {
			return null;
		}
		String name = actions.getInteraction().askBranchName(actions.getShellProvider().getShell(),
				document.getBranch());
		if (name == null) {
			return null;
		}
		Diagnostic created = document.createBranch(name, from);
		if (report("New Branch Failed", created)) {
			refresh();
			return null;
		}
		String path = (String) created.getData().get(0);
		report("Switch Branch Failed", document.switchBranch(path));
		refresh();
		return path;
	}

	private void mergeBranch() {
		List<String> others = otherBranches("Merge Branch");
		if (others == null) {
			return;
		}
		String chosen = actions.getInteraction().chooseBranch(actions.getShellProvider().getShell(), "Merge Branch",
				"Merge into " + document.getDisplayName() + " on " + document.getBranch() + ":", others);
		if (chosen != null) {
			report("Merge Branch Failed", document.mergeBranch(chosen));
		}
		refresh();
	}

	/** The branches other than the model's, or {@code null} after saying why there are none to choose. */
	private List<String> otherBranches(String title) {
		com.humanfactor.emf.bindery.core.EDocumentBranches branches = document.getBranches();
		if (branches == null) {
			return null;
		}
		List<String> others;
		try {
			others = branches.getBranches(null).stream().filter(b -> !b.equals(branches.getBranch())).toList();
		} catch (EDocumentException e) {
			actions.getInteraction().showError(actions.getShellProvider().getShell(), title + " Failed",
					e.getDiagnostic());
			return null;
		}
		if (others.isEmpty()) {
			actions.getInteraction().showError(actions.getShellProvider().getShell(), title,
					new org.eclipse.emf.common.util.BasicDiagnostic(Diagnostic.INFO, ModelDocument.DIAGNOSTIC_SOURCE,
							0, document.getDisplayName() + " has no other branch; create one with New Branch....",
							null));
			return null;
		}
		return others;
	}

	/** Shows a failure; whether there was one. */
	private boolean report(String title, Diagnostic result) {
		if (result.getSeverity() >= Diagnostic.ERROR && result.getSeverity() != Diagnostic.CANCEL) {
			actions.getInteraction().showError(actions.getShellProvider().getShell(), title, result);
			return true;
		}
		return false;
	}

	private void showHistory() {
		org.eclipse.ui.IWorkbenchWindow window = org.eclipse.ui.PlatformUI.isWorkbenchRunning()
				? org.eclipse.ui.PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				: null;
		if (window == null || window.getActivePage() == null) {
			return;
		}
		try {
			window.getActivePage().showView(HistoryView.ID);
		} catch (org.eclipse.ui.PartInitException e) {
			actions.getInteraction().showError(actions.getShellProvider().getShell(), "History",
					new org.eclipse.emf.common.util.BasicDiagnostic(Diagnostic.ERROR, ModelDocument.DIAGNOSTIC_SOURCE,
							0, e.getMessage(), null));
		}
	}

	private String label(Object object) {
		Object provider = document.getLabelAdapterFactory().adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getText(object) : String.valueOf(object);
	}

	private void rollback() {
		if (!(document.getEDocument() instanceof CdoDocument cdo) || !document.isDirty()) {
			return;
		}
		if (actions.getInteraction().confirmRollback(actions.getShellProvider().getShell(), question(cdo))) {
			cdo.rollback();
			refresh();
		}
	}

	/** The question before Rollback, in Bindery's words. */
	static String question(EDocument document) {
		return "Discard the uncommitted changes to " + document.getDisplayName() + "?";
	}

	/** Stops following the document. */
	public void dispose() {
		installed.remove(document, this);
		actions.removeSaveFailureHandler(saveFailureHandler);
		document.removeListener(listener);
		if (stack != null) {
			stack.removeCommandStackListener(stackListener);
			stack = null;
		}
		if (followed != null) {
			followed.removeListener(locksListener);
			followed = null;
		}
	}

	private static IAction action(String text, Runnable run) {
		return new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
	}
}
