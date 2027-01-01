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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.provider.IItemLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.OfflineEngine;
import com.humanfactor.emf.vernacular.app.OfflineModels;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictChoices;
import com.humanfactor.emf.vernacular.app.ui.shared.ConflictResolver;
import com.humanfactor.emf.vernacular.app.ui.shared.DuplicateKeys;
import com.humanfactor.emf.vernacular.app.ui.shared.SharedStateAdapterFactory;
import com.humanfactor.emf.vernacular.edit.value.ValueEditors;

import com.humanfactor.emf.bindery.core.EDocument;
import com.humanfactor.emf.bindery.core.EDocumentConflicts;
import com.humanfactor.emf.bindery.core.EDocumentEngine;
import com.humanfactor.emf.bindery.core.EDocumentEngines;
import com.humanfactor.emf.bindery.core.EDocumentError;
import com.humanfactor.emf.bindery.core.EDocumentException;
import com.humanfactor.emf.bindery.ui.dialogs.EDocumentWaitMonitor;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;

/**
 * Shows local copies of models on a server in a Vernacular application,
 * working offline through any Bindery engine with an {@link OfflineEngine}
 * binding, such as Vellum's or the CDO engine's offline mode: Commit, Update
 * and Sync in the File menu after Save As... and in the toolbar after Save,
 * Resolve Conflicts... after them, and File &gt; Open from Server... after
 * Open..., which asks with Bindery's location dialog for a model on any of
 * those engines' servers and opens it as a local copy, checking it out the
 * first time. Update, Sync and Resolve bring other users' changes in as one
 * change batch ({@link OfflineModels}).
 * <p>
 * When the server has a newer version than the local copy, the model's top
 * objects show the Out of date overlay and the window title and status line
 * say Messages.OfflineActions_outOfDate until Update or Sync brings it in. New and Changed show on
 * the objects not yet committed, and Conflict on those an Update or Sync left
 * in conflict, as for shared models. An Update or Sync that conflicts asks
 * what to keep with Vernacular's conflict dialog, without Roll Back, which a
 * local copy doesn't need; Resolve Conflicts... asks again. Objects that share
 * a key, which a Commit, Update or Sync found, are asked about after those.
 * <p>
 * When the document's {@linkplain com.humanfactor.emf.vernacular.edit.Interaction#commitComment
 * interaction asks for commit comments}, Commit and Sync ask for one. File &gt;
 * History opens the {@link HistoryView} (ON-06).
 * <p>
 * With an engine whose models have branches, such as Vellum's, the File menu
 * has {@linkplain BranchActions Switch, New and Merge Branch} too.
 * <p>
 * Share and Checkout are offered for applications that turn off an engine's
 * sharing on New, such as Vellum's, or checking out on Open ({@link #getShareAction()},
 * {@link #getCheckoutAction()}), in no menu.
 * <p>
 * An application installs it once, when it creates its workbench advisor and
 * before the workbench window opens:
 *
 * <pre>
 * protected ModelWorkbenchAdvisor createAdvisor() {
 * 	ModelWorkbenchAdvisor advisor = new ModelWorkbenchAdvisor(document, "Librarian", PERSPECTIVE, List.of("library"));
 * 	OfflineActions.install(advisor);
 * 	return advisor;
 * }
 * </pre>
 */
public final class OfflineActions {

	/** What the window title and status line say while the local copy is out of date. */
	public static final String OUT_OF_DATE = Messages.OfflineActions_outOfDate;

	/** The bundle that draws the actions every engine shares. */
	private static final String BINDERY_ICONS = "com.humanfactor.emf.bindery.ui";

	/** What the dialog says while Sync waits for another user. */
	static final String WAITING = Messages.OfflineActions_waitingForAnotherUserToFinish;

	/** Each document's, while installed. */
	private static final java.util.Map<ModelDocument, OfflineActions> installed = java.util.Collections
			.synchronizedMap(new java.util.WeakHashMap<>());

	private final ModelDocument document;
	private final DocumentActions actions;
	private final Executor display;
	private final Runnable titleUpdater;
	private final List<SharedStateAdapterFactory> layers = new CopyOnWriteArrayList<>();

	private final IAction openAction = action(Messages.OfflineActions_openFromServer, this::openFromServer, "checkout");
	private final IAction commitAction = action(Messages.OfflineActions_commit, this::commit, "commit");
	private final IAction updateAction = action(Messages.OfflineActions_update, this::updateFromServer, "update");
	private final IAction syncAction = action(Messages.OfflineActions_sync, this::sync, "sync");
	private final IAction resolveAction = action(Messages.OfflineActions_resolveConflicts, this::resolveConflicts, null);
	private final IAction accessAction = action(Messages.OfflineActions_access, this::access, null);
	private final IAction shareAction = action(Messages.OfflineActions_share, this::share, "share");
	private final IAction checkoutAction = action(Messages.OfflineActions_checkOut, this::openFromServer, "checkout");

	private final IAction historyAction;

	private ConflictResolver resolver = ConflictResolver.dialog();
	/** Given in place of the document's, or {@code null}. */
	private ValueEditors valueEditors;
	private boolean resolving;
	private boolean resolvePending;
	/** How many times the conflict dialog was asked, so an Update or Sync asks only once. */
	private int asks;

	private CommandStack stack;
	private final CommandStackListener stackListener = event -> refresh();

	private final DocumentListener listener = new DocumentListener() {
		@Override
		public void opened(ModelDocument opened) {
			follow();
			refresh();
		}

		@Override
		public void closed(ModelDocument closed) {
			follow();
			refresh();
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
		public void serverChanged(ModelDocument changed) {
			refresh();
		}

		@Override
		public void conflictsChanged(ModelDocument changed, boolean conflicts) {
			refresh();
			// An Update or Sync left objects in conflict: ask what to keep, once the event is over.
			if (conflicts && OfflineModels.isOffline(document) && !resolving && !resolvePending) {
				resolvePending = true;
				display.execute(() -> {
					if (!resolvePending) {
						return;
					}
					resolvePending = false;
					if (document.hasConflicts()) {
						resolveConflicts();
					}
				});
			}
		}
	};

	private OfflineActions(ModelDocument document, DocumentActions actions, Executor display, Runnable titleUpdater) {
		this.document = Objects.requireNonNull(document, "document");
		this.actions = Objects.requireNonNull(actions, "actions");
		this.display = Objects.requireNonNull(display, "display");
		this.titleUpdater = titleUpdater;
		openAction.setId("com.humanfactor.emf.vernacular.app.ui.openFromServer");
		commitAction.setId("com.humanfactor.emf.vernacular.app.ui.commit");
		updateAction.setId("com.humanfactor.emf.vernacular.app.ui.update");
		syncAction.setId("com.humanfactor.emf.vernacular.app.ui.sync");
		resolveAction.setId("com.humanfactor.emf.vernacular.app.ui.resolveConflicts");
		accessAction.setId("com.humanfactor.emf.vernacular.app.ui.access");
		shareAction.setId("com.humanfactor.emf.vernacular.app.ui.share");
		checkoutAction.setId("com.humanfactor.emf.vernacular.app.ui.checkout");
		document.addLabelLayer(below -> {
			SharedStateAdapterFactory layer = new SharedStateAdapterFactory(below, offline());
			layer.setOutOfDate(open -> {
				OfflineEngine engine = engineOf(open);
				return engine != null && engine.isOutOfDate(open);
			});
			layers.add(layer);
			return layer;
		});
		actions.addOpenAction(openAction);
		actions.addCommitAction(commitAction);
		actions.addSaveAction(updateAction);
		actions.addSaveAction(syncAction);
		actions.addResolveConflictsAction(resolveAction);
		if (offlineEngines().stream().map(EDocumentEngine::getAdministration)
				.anyMatch(administration -> administration != null && administration.hasAccess())) {
			actions.addSaveAction(accessAction);
		}
		historyAction = actions.addHistoryAction();
		if (hasBranches()) {
			actions.addBranchActions();
		}
		document.addListener(listener);
		installed.put(document, this);
		follow();
		update();
	}

	/** The one installed for a document, or {@code null}. */
	public static OfflineActions of(ModelDocument document) {
		return document == null ? null : installed.get(document);
	}

	/**
	 * Installs it in an application's workbench advisor, before the workbench
	 * window opens; the window title and status line say Messages.OfflineActions_outOfDate while
	 * the local copy is.
	 */
	public static OfflineActions install(ModelWorkbenchAdvisor advisor) {
		ModelDocument document = advisor.getDocument();
		advisor.addTitleNote(each -> OfflineModels.isOutOfDate(each) ? OUT_OF_DATE : null);
		return new OfflineActions(document, advisor.getDocumentActions(), runnable -> {
			Display current = Display.getDefault();
			if (!current.isDisposed()) {
				current.asyncExec(runnable);
			}
		}, advisor::updateTitle);
	}

	/** Installs it for a document and its File actions, before the menus are filled. */
	public static OfflineActions install(ModelDocument document, DocumentActions actions) {
		return new OfflineActions(document, actions, runnable -> {
			Display current = Display.getDefault();
			if (!current.isDisposed()) {
				current.asyncExec(runnable);
			}
		}, null);
	}

	/** Installs it, running what happens after an event through {@code display}, such as in tests. */
	public static OfflineActions install(ModelDocument document, DocumentActions actions, Executor display) {
		return new OfflineActions(document, actions, display, null);
	}

	/** File &gt; Open from Server...: opens a model on a server as a local copy, checking it out the first time. */
	public IAction getOpenFromServerAction() {
		return openAction;
	}

	/** Commit: saves, then sends the local copy's changes to the server. */
	public IAction getCommitAction() {
		return commitAction;
	}

	/** Update: brings the server's newer versions into the local copy. */
	public IAction getUpdateAction() {
		return updateAction;
	}

	/** Sync: saves, updates, then commits. While another user is syncing, a dialog says so and offers Cancel. */
	public IAction getSyncAction() {
		return syncAction;
	}

	/** Resolve Conflicts...: asks again what to keep for the objects in conflict. */
	public IAction getResolveConflictsAction() {
		return resolveAction;
	}

	/**
	 * Access...: shows who may use the model on its server, and lets its
	 * administrators change it. In the File menu if an engine installed keeps
	 * roles, as Vellum's and EMFStore's do.
	 */
	public IAction getAccessAction() {
		return accessAction;
	}

	/** History: opens the {@link HistoryView} on the commits up to the one the local copy is based on. */
	public IAction getHistoryAction() {
		return historyAction;
	}

	/** Share: publishes a model made without sharing to its server. In no menu. */
	public IAction getShareAction() {
		return shareAction;
	}

	/** Check Out...: opens a model on a server as a local copy, as Open from Server... does. In no menu. */
	public IAction getCheckoutAction() {
		return checkoutAction;
	}

	/** Asks about conflicts another way, such as in tests. */
	public OfflineActions setConflictResolver(ConflictResolver resolver) {
		this.resolver = Objects.requireNonNull(resolver, "resolver");
		return this;
	}

	/** Turns values into text in the conflict dialog as these value editors do; by default the document's. */
	public OfflineActions setValueEditors(ValueEditors editors) {
		this.valueEditors = Objects.requireNonNull(editors, "editors");
		return this;
	}

	/** The state overlay layers, one for each set of item providers below, such as to move an overlay. */
	public List<SharedStateAdapterFactory> getStateLayers() {
		return List.copyOf(layers);
	}

	/** Enables the actions from the document's state. */
	public void update() {
		boolean offline = OfflineModels.isOffline(document);
		boolean shared = offline && OfflineModels.isShared(document);
		boolean writable = offline && !document.isReadOnly();
		boolean conflicts = offline && document.hasConflicts();
		boolean duplicates = writable && !document.getKeyConflicts().isEmpty();
		boolean engines = !offlineEngines().isEmpty();
		openAction.setEnabled(engines);
		checkoutAction.setEnabled(engines);
		commitAction.setEnabled(writable && shared && !conflicts && OfflineModels.isCommitNeeded(document));
		updateAction.setEnabled(shared && !conflicts);
		syncAction.setEnabled(writable && shared && !conflicts);
		resolveAction.setEnabled(writable && conflicts || duplicates);
		accessAction.setEnabled(OfflineModels.hasAccess(document));
		shareAction.setEnabled(writable && !shared && OfflineModels.canShare(document));
	}

	/** Updates the actions, the overlays of the objects shown and the window title. Call it on the display thread. */
	public void refresh() {
		update();
		layers.forEach(SharedStateAdapterFactory::refresh);
		if (titleUpdater != null) {
			titleUpdater.run();
		}
	}

	/** Stops following the document. */
	public void dispose() {
		installed.remove(document, this);
		document.removeListener(listener);
		if (stack != null) {
			stack.removeCommandStackListener(stackListener);
			stack = null;
		}
	}

	private Supplier<EDocument> offline() {
		return () -> OfflineModels.offline(document);
	}

	private void follow() {
		CommandStack next = document.isOpen() ? document.getEditingDomain().getCommandStack() : null;
		if (next != stack) {
			if (stack != null) {
				stack.removeCommandStackListener(stackListener);
			}
			stack = next;
			if (stack != null) {
				stack.addCommandStackListener(stackListener);
			}
		}
	}

	/** The Bindery engines that work offline: those with a binding and installed. */
	private List<EDocumentEngine> offlineEngines() {
		EDocumentEngines engines = document.getEngines();
		List<EDocumentEngine> found = new ArrayList<>();
		if (engines != null) {
			for (OfflineEngine engine : OfflineModels.getEngines()) {
				engines.findEngine(engine.getEngineId()).ifPresent(found::add);
			}
		}
		return found;
	}

	/** Whether the models of any engine installed have branches. */
	private boolean hasBranches() {
		EDocumentEngines engines = document.getEngines();
		return engines != null && OfflineModels.getEngines().stream()
				.anyMatch(engine -> engine.hasBranches() && engines.findEngine(engine.getEngineId()).isPresent());
	}

	/** The binding of a Bindery document that is a local copy, or {@code null}. */
	private static OfflineEngine engineOf(EDocument open) {
		if (open == null) {
			return null;
		}
		for (OfflineEngine engine : OfflineModels.getEngines()) {
			if (engine.isOffline(open)) {
				return engine;
			}
		}
		return null;
	}

	private void openFromServer() {
		List<EDocumentEngine> engines = offlineEngines();
		if (engines.isEmpty() || !actions.confirmDiscard()) {
			return;
		}
		URI uri = actions.getInteraction().chooseShared(actions.getShellProvider().getShell(), engines);
		if (uri != null) {
			report(Messages.OfflineActions_checkOutFailed, OfflineModels.checkout(document, uri));
		}
		refresh();
	}

	/**
	 * The comment to record with what an action commits: asked for when the
	 * document's {@linkplain com.humanfactor.emf.vernacular.edit.Interaction#commitComment
	 * interaction says so}, else empty.
	 *
	 * @return the comment, or {@code null} if the user cancelled
	 */
	private String comment() {
		return document.getInteraction().isCommitComment()
				? actions.getInteraction().askCommitComment(actions.getShellProvider().getShell(),
						document.getDisplayName())
				: "";
	}

	private void commit() {
		String comment = comment();
		if (comment == null) {
			return;
		}
		Diagnostic committed = OfflineModels.commit(document, comment);
		if (committed.getCode() == EDocumentError.OUT_OF_DATE.getNumber()) {
			// The server has a version the local copy isn't based on (EDOC-703): Update or Sync first.
			actions.getInteraction().showError(actions.getShellProvider().getShell(),
					Messages.OfflineActions_commitFailed, committed);
		} else if (committed.getCode() == EDocumentError.DUPLICATE_KEY.getNumber()
				&& !document.getKeyConflicts().isEmpty()) {
			// Objects share a key (EDOC-708): ask which to keep; then the user commits again.
			resolveConflicts();
		} else {
			report(Messages.OfflineActions_commitFailed, committed);
		}
		refresh();
	}

	private void updateFromServer() {
		if (document.isDirty() && !actions.saveDocument()) {
			return;
		}
		int before = asks;
		incoming(Messages.OfflineActions_updateFailed, OfflineModels.update(document), before);
	}

	private void sync() {
		// With nothing to commit, Sync only brings in what is new.
		String comment = OfflineModels.isCommitNeeded(document) ? comment() : "";
		if (comment == null) {
			return;
		}
		int before = asks;
		Diagnostic synced;
		boolean canceled;
		// Closed before a conflict is asked about.
		try (EDocumentWaitMonitor monitor = new EDocumentWaitMonitor(actions.getShellProvider().getShell(), WAITING)) {
			synced = OfflineModels.sync(document, comment, monitor);
			canceled = monitor.wasCanceled();
		}
		if (canceled && (synced.getCode() == EDocumentError.BUSY.getNumber()
				|| synced.getCode() == EDocumentError.OUT_OF_DATE.getNumber())) {
			// The user gave up waiting: the changes stay to be committed, and there is nothing to tell.
			refresh();
			return;
		}
		incoming(Messages.OfflineActions_syncFailed, synced, before);
	}

	/** Merges a branch into the local copy, asking about conflicts and duplicate keys as Update does. */
	void mergeBranch(String branch) {
		int before = asks;
		incoming(Messages.OfflineActions_mergeBranchFailed, document.mergeBranch(branch), before);
	}

	/**
	 * After Update, Sync or Merge Branch: conflicts (EDOC-702) and objects that share a key
	 * (EDOC-702 or, before anything was merged, EDOC-708) go to the dialogs,
	 * other failures are shown.
	 */
	private void incoming(String title, Diagnostic result, int asksBefore) {
		boolean duplicates = !document.getKeyConflicts().isEmpty();
		if (result.getCode() == EDocumentError.MERGE_NEEDED.getNumber()
				|| result.getCode() == EDocumentError.DUPLICATE_KEY.getNumber() && duplicates) {
			// Ask now, unless the conflicts event already did; the event's own turn then does nothing.
			resolvePending = false;
			if (asks == asksBefore && (document.hasConflicts() || duplicates)) {
				resolveConflicts();
			}
		} else {
			report(title, result);
		}
		refresh();
	}

	private void access() {
		Shell shell = actions.getShellProvider().getShell();
		try {
			actions.getInteraction().showAccess(shell, document, OfflineModels.getAccess(document));
		} catch (EDocumentException e) {
			actions.getInteraction().showError(shell, Messages.OfflineActions_accessNotShown, e.getDiagnostic());
		}
	}

	private void share() {
		report(Messages.OfflineActions_shareFailed, OfflineModels.share(document));
		refresh();
	}

	/**
	 * Shows the objects in conflict, then those that share a key, and resolves
	 * them as the user chooses; Cancel leaves them for later.
	 */
	private void resolveConflicts() {
		EDocument open = OfflineModels.offline(document);
		EDocumentConflicts conflicts = open == null ? null : open.getConflicts();
		if (resolving || conflicts == null
				|| conflicts.getConflicts().isEmpty() && document.getKeyConflicts().isEmpty()) {
			return;
		}
		resolving = true;
		asks++;
		try {
			if (conflicts.getConflicts().isEmpty() || resolveObjects(open, conflicts)) {
				resolveKeys(open);
			}
		} finally {
			resolving = false;
		}
		refresh();
	}

	/** Asks about the objects in conflict; whether they were resolved. */
	private boolean resolveObjects(EDocument open, EDocumentConflicts conflicts) {
		ConflictChoices choices = new ConflictChoices(conflicts.getConflicts(), this::label, valueEditors())
				.setRollBackOffered(false);
		ConflictChoices.Outcome outcome = resolver.resolve(actions.getShellProvider().getShell(), choices,
				open.getDisplayName());
		return outcome == ConflictChoices.Outcome.RESOLVE
				&& !report(Messages.OfflineActions_resolveFailed, OfflineModels.resolve(document, choices.getChoices()));
	}

	/** Asks which to keep of the objects that share a key, if any do. */
	private void resolveKeys(EDocument open) {
		report(Messages.OfflineActions_resolveFailed, DuplicateKeys.resolve(document, open.getDisplayName(),
				actions.getShellProvider().getShell(), resolver, this::label, valueEditors()));
	}

	private ValueEditors valueEditors() {
		return valueEditors != null ? valueEditors : document.getValueEditors();
	}

	/** Shows a failure; whether there was one. */
	private boolean report(String title, Diagnostic result) {
		if (result.getSeverity() >= Diagnostic.ERROR && result.getSeverity() != Diagnostic.CANCEL) {
			actions.getInteraction().showError(actions.getShellProvider().getShell(), title, result);
			return true;
		}
		return false;
	}

	private String label(Object object) {
		Object provider = document.getLabelAdapterFactory().adapt(object, IItemLabelProvider.class);
		return provider instanceof IItemLabelProvider labels ? labels.getText(object) : String.valueOf(object);
	}

	private static IAction action(String text, Runnable run, String icon) {
		Action action = new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
		if (icon != null) {
			ImageDescriptor image = image(icon);
			if (image != null) {
				action.setImageDescriptor(image);
			}
		}
		return action;
	}

	/**
	 * Bindery's drawing for an action: its own for Commit, Update and Sync, which every engine shares, and
	 * otherwise that of the first offline engine whose front end has one.
	 */
	private static ImageDescriptor image(String name) {
		ImageDescriptor image = image(BINDERY_ICONS, name);
		for (OfflineEngine engine : OfflineModels.getEngines()) {
			if (image != null) {
				break;
			}
			image = image(engine.getIconBundle(), name);
		}
		return image;
	}

	private static ImageDescriptor image(String bundle, String name) {
		if (bundle == null) {
			return null;
		}
		try {
			return AbstractUIPlugin.imageDescriptorFromPlugin(bundle, "icons/" + name + ".png");
		} catch (RuntimeException e) {
			// Its front end isn't installed.
			return null;
		}
	}
}
