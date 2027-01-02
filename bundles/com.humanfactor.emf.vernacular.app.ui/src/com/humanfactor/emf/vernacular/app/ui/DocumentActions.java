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
import java.util.function.Predicate;

import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.GroupMarker;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.window.IShellProvider;
import org.eclipse.ui.actions.CompoundContributionItem;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.Exporter;
import com.humanfactor.emf.vernacular.app.Importer;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ServerFeature;
import com.humanfactor.emf.vernacular.app.ui.Interaction.Answer;
import com.humanfactor.emf.vernacular.app.ui.messages.Messages;
import com.humanfactor.emf.vernacular.edit.find.FindQuery;
import com.humanfactor.emf.vernacular.edit.find.FindResult;

/**
 * The application's File actions on its document: New, Open, Save, Save As,
 * Close, and the recently opened models. Each enables itself from the
 * document's state. New, Open and Close ask about unsaved changes first.
 */
public class DocumentActions {

	/** The File menu group the recent models are listed in. */
	public static final String GROUP_RECENT = "recent";

	private final ModelDocument document;
	private final IShellProvider shell;
	private final List<String> extensions;
	private final RecentDocuments recent;
	private Interaction interaction = Interaction.dialogs();

	private final IAction newAction = action(Messages.DocumentActions_new, this::newDocument);
	private final IAction openAction = action(Messages.DocumentActions_open, this::open);
	private final IAction saveAction = action(Messages.DocumentActions_save, this::save);
	private final IAction saveAsAction = action(Messages.DocumentActions_saveAs, this::saveAs);
	private final IAction closeAction = action(Messages.DocumentActions_close, this::close);
	private final IAction findAction = action(Messages.DocumentActions_find, this::find);
	private final IAction importAction = action(Messages.DocumentActions_import, this::importFile);
	private final IAction exportAction = action(Messages.DocumentActions_export, this::exportFile);
	private final IAction historyAction = action(Messages.DocumentActions_history, this::showHistory);
	private final List<Predicate<Diagnostic>> saveFailureHandlers = new CopyOnWriteArrayList<>();
	private final List<IAction> openActions = new ArrayList<>();
	private final List<IAction> saveActions = new ArrayList<>();
	private final List<IAction> menuActions = new ArrayList<>();
	/** Once added, or {@code null}. */
	private IAction commitAction;
	private IAction resolveConflictsAction;
	/** Once added, or {@code null}. */
	private BranchActions branchActions;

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
			// Share gives a model its history.
			update();
		}

		@Override
		public void dirtyChanged(ModelDocument changed, boolean dirty) {
			update();
		}

		@Override
		public void connectionChanged(ModelDocument changed) {
			update();
		}
	};

	/**
	 * @param extensions the model's file extensions, without dots, such as
	 *                   {@code library}; the first is added to new files' names
	 * @param recent     where recently opened models are kept, or {@code null}
	 *                   for none
	 */
	public DocumentActions(ModelDocument document, IShellProvider shell, List<String> extensions,
			RecentDocuments recent) {
		this.document = document;
		this.shell = shell;
		this.extensions = List.copyOf(extensions);
		this.recent = recent;
		command(newAction, "org.eclipse.ui.newWizard");
		command(openAction, "com.humanfactor.emf.vernacular.app.ui.open");
		command(saveAction, "org.eclipse.ui.file.save");
		command(saveAsAction, "org.eclipse.ui.file.saveAs");
		command(closeAction, "org.eclipse.ui.file.close");
		// Ctrl+F, unless the active part handles Find itself.
		command(findAction, "org.eclipse.ui.edit.findReplace");
		command(importAction, "org.eclipse.ui.file.import");
		command(exportAction, "org.eclipse.ui.file.export");
		historyAction.setId("com.humanfactor.emf.vernacular.app.ui.showHistory");
		document.addListener(listener);
		// Bindery's questions partway through an action, and save participants' warnings, whichever part saves.
		DocumentHost.setInteraction(document, interaction);
		DocumentHost.askOver(document, shell);
		update();
	}

	/** Answers the actions' questions another way, such as in tests. */
	public DocumentActions setInteraction(Interaction interaction) {
		this.interaction = interaction;
		DocumentHost.setInteraction(document, interaction);
		return this;
	}

	/** The questions the actions ask. */
	public Interaction getInteraction() {
		return interaction;
	}

	/** The shell the actions ask their questions over. */
	public IShellProvider getShellProvider() {
		return shell;
	}

	/**
	 * Adds an action to the File menu after Open..., such as one opening a
	 * model from a server. Add it before the menu is filled.
	 */
	public void addOpenAction(IAction action) {
		openActions.add(Objects.requireNonNull(action, "action"));
	}

	/**
	 * Adds an action to the File menu after Save As..., and to the toolbar
	 * after Save, such as Commit. Add it before the menu and toolbar are filled.
	 */
	public void addSaveAction(IAction action) {
		saveActions.add(Objects.requireNonNull(action, "action"));
	}

	/**
	 * Adds Commit to the save actions, once: with several kinds of servers, each
	 * has a Commit of its own, and the one shown runs whichever is enabled for
	 * the open model.
	 */
	public void addCommitAction(IAction action) {
		commitAction = addSharedAction(commitAction, action);
	}

	/** Adds Resolve Conflicts... to the save actions, once, as {@link #addCommitAction} does Commit. */
	public void addResolveConflictsAction(IAction action) {
		resolveConflictsAction = addSharedAction(resolveConflictsAction, action);
	}

	/** Adds Rollback to the save actions, right after Commit. */
	public void addRollbackAction(IAction action) {
		// Not found is -1, which puts it first.
		saveActions.add(saveActions.indexOf(commitAction) + 1, Objects.requireNonNull(action, "action"));
	}

	private IAction addSharedAction(IAction shown, IAction action) {
		if (shown == null) {
			addSaveAction(action);
			return action;
		}
		if (shown instanceof SharedAction shared) {
			shared.add(action);
			return shared;
		}
		SharedAction shared = new SharedAction(shown);
		shared.add(action);
		saveActions.set(saveActions.indexOf(shown), shared);
		return shared;
	}

	/** One menu item for the same action of several kinds of servers, of which the open model is on one. */
	private static final class SharedAction extends Action {

		private final List<IAction> actions = new ArrayList<>();

		SharedAction(IAction first) {
			super(first.getText());
			setId(first.getId());
			setImageDescriptor(first.getImageDescriptor());
			add(first);
		}

		void add(IAction action) {
			actions.add(Objects.requireNonNull(action, "action"));
			action.addPropertyChangeListener(event -> update());
			update();
		}

		private void update() {
			setEnabled(actions.stream().anyMatch(IAction::isEnabled));
		}

		@Override
		public void run() {
			actions.stream().filter(IAction::isEnabled).findFirst().ifPresent(IAction::run);
		}
	}

	/**
	 * Adds File &gt; History after the save actions added so far, once: every
	 * kind of server an application offers may ask for it. An application
	 * without one doesn't show it, since its models have no history.
	 *
	 * @return the action, which opens the {@link HistoryView}
	 */
	public IAction addHistoryAction() {
		if (!saveActions.contains(historyAction)) {
			addSaveAction(historyAction);
		}
		return historyAction;
	}

	/**
	 * Adds File &gt; Switch Branch..., New Branch... and Merge Branch..., once:
	 * every kind of server an application offers may ask for them. They are
	 * enabled while the open model has branches, and say why when it has none.
	 */
	public BranchActions addBranchActions() {
		if (branchActions == null) {
			branchActions = new BranchActions(document, this);
			addMenuAction(branchActions.getSwitchBranchAction());
			addMenuAction(branchActions.getNewBranchAction());
			addMenuAction(branchActions.getMergeBranchAction());
		}
		return branchActions;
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
			interaction.showError(shell.getShell(), Messages.DocumentActions_history2,
					new org.eclipse.emf.common.util.BasicDiagnostic(
					Diagnostic.ERROR, ModelDocument.DIAGNOSTIC_SOURCE, 0, e.getMessage(), null));
		}
	}

	/**
	 * Adds an action to the File menu only, in a group after the save
	 * actions, such as Switch Branch.... Add it before the menu is filled.
	 */
	public void addMenuAction(IAction action) {
		menuActions.add(Objects.requireNonNull(action, "action"));
	}

	/** The actions {@link #addSaveAction} added, for the toolbar. */
	public List<IAction> getSaveActions() {
		return List.copyOf(saveActions);
	}

	/**
	 * Opens the model at a URI, as Open... does once the user has chosen it:
	 * first asks what to do with unsaved changes, then reports a failure.
	 *
	 * @return whether the model opened
	 */
	public boolean open(URI uri) {
		return confirmDiscard() && openAt(uri);
	}

	/**
	 * Saves the model at a URI, as Save As... does once the user has chosen it,
	 * reporting a failure. A name without one of the model's file extensions
	 * gets the first.
	 *
	 * @return whether it was saved
	 */
	public boolean saveAs(URI uri) {
		String name = uri.lastSegment();
		URI target = extensions.isEmpty() || name == null || extensions.stream().anyMatch(e -> name.endsWith("." + e))
				? uri
				: uri.trimSegments(1).appendSegment(name + "." + extensions.get(0));
		if (!report(Messages.DocumentActions_saveFailed, document.saveAs(target))) {
			return false;
		}
		remember(target);
		return true;
	}

	/**
	 * Saves the model, as Save does, reporting a failure.
	 *
	 * @return whether it was saved
	 */
	public boolean saveDocument() {
		Diagnostic saved = document.save();
		for (Predicate<Diagnostic> handler : saveFailureHandlers) {
			if (saved.getSeverity() >= Diagnostic.ERROR && handler.test(saved)) {
				return false;
			}
		}
		return report(Messages.DocumentActions_saveFailed, saved);
	}

	/**
	 * Adds a handler of failed saves, such as one that asks the user what to
	 * do about objects that share a key. One that returns {@code true} has
	 * dealt with the failure, which then isn't shown.
	 */
	public void addSaveFailureHandler(Predicate<Diagnostic> handler) {
		saveFailureHandlers.add(Objects.requireNonNull(handler, "handler"));
	}

	/** Removes a handler that {@link #addSaveFailureHandler} added. */
	public void removeSaveFailureHandler(Predicate<Diagnostic> handler) {
		saveFailureHandlers.remove(handler);
	}

	/** Runs an action for a workbench command, so the command's key binding runs it. */
	private static void command(IAction action, String commandId) {
		action.setId(commandId);
		action.setActionDefinitionId(commandId);
	}

	private static IAction action(String text, Runnable run) {
		return new Action(text) {
			@Override
			public void run() {
				run.run();
			}
		};
	}

	/** Enables each action from the document's state. */
	public void update() {
		saveAction.setEnabled(document.isOpen() && document.isDirty());
		saveAsAction.setEnabled(document.isOpen());
		closeAction.setEnabled(document.isOpen());
		enable(historyAction, document.whyUnavailable(ServerFeature.HISTORY));
		findAction.setEnabled(document.isOpen());
		importAction.setEnabled(document.isOpen() && !document.getImporters().isEmpty());
		exportAction.setEnabled(document.isOpen() && !document.getExporters().isEmpty());
	}

	/**
	 * Enables an action, or disables it with the reason as its tooltip, which
	 * menus and toolbars show.
	 *
	 * @param whyNot why the action can't run, in a sentence for the user, or
	 *               {@code null} if it can
	 */
	public static void enable(IAction action, String whyNot) {
		action.setEnabled(whyNot == null);
		action.setToolTipText(whyNot);
	}

	public IAction getNewAction() {
		return newAction;
	}

	public IAction getOpenAction() {
		return openAction;
	}

	public IAction getSaveAction() {
		return saveAction;
	}

	public IAction getSaveAsAction() {
		return saveAsAction;
	}

	public IAction getCloseAction() {
		return closeAction;
	}

	/** File &gt; Import: enabled while a model is open and the document has importers. */
	public IAction getImportAction() {
		return importAction;
	}

	/** File &gt; Export: enabled while a model is open and the document has exporters. */
	public IAction getExportAction() {
		return exportAction;
	}

	private void importFile() {
		if (!document.isOpen() || document.getImporters().isEmpty()) {
			return;
		}
		TransferWizard.Request<Importer> request = interaction.askImport(shell.getShell(), document.getImporters());
		if (request != null) {
			Diagnostic diagnostic = document.importFrom(request.transfer(), request.file());
			if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
				interaction.showError(shell.getShell(), Messages.DocumentActions_importFailed, diagnostic);
			}
		}
	}

	private void exportFile() {
		if (!document.isOpen() || document.getExporters().isEmpty()) {
			return;
		}
		TransferWizard.Request<Exporter> request = interaction.askExport(shell.getShell(), document.getExporters());
		if (request != null) {
			Diagnostic diagnostic = document.exportTo(request.transfer(), request.file());
			if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
				interaction.showError(shell.getShell(), Messages.DocumentActions_exportFailed, diagnostic);
			}
		}
	}

	/** Edit &gt; Find: asks what to find and lists the matches in the Find view. */
	public IAction getFindAction() {
		return findAction;
	}

	private void find() {
		DocumentFind.ask(document, shell, interaction, DocumentFind::activePage);
	}

	/**
	 * Searches the document from {@code scope}, which it contains, and shows
	 * the matches in the Find view, opening it if the workbench is running.
	 */
	public FindResult find(FindQuery query, EObject scope) {
		return DocumentFind.find(document, query, scope, shell, interaction, DocumentFind::activePage);
	}

	/** Adds the actions and the recent models to a File menu. */
	public void fillFileMenu(IMenuManager menu) {
		menu.add(newAction);
		menu.add(openAction);
		openActions.forEach(menu::add);
		menu.add(new Separator());
		menu.add(closeAction);
		menu.add(new Separator());
		menu.add(saveAction);
		menu.add(saveAsAction);
		saveActions.forEach(menu::add);
		if (!menuActions.isEmpty()) {
			menu.add(new Separator());
			menuActions.forEach(menu::add);
		}
		// Shown only to applications that have importers or exporters.
		menu.add(new Separator());
		menu.add(new ActionContributionItem(importAction) {
			@Override
			public boolean isVisible() {
				return !document.getImporters().isEmpty();
			}
		});
		menu.add(new ActionContributionItem(exportAction) {
			@Override
			public boolean isVisible() {
				return !document.getExporters().isEmpty();
			}
		});
		if (recent != null) {
			menu.add(new Separator(GROUP_RECENT));
			menu.add(new CompoundContributionItem() {
				@Override
				protected IContributionItem[] getContributionItems() {
					return getRecentActions().stream().map(ActionContributionItem::new)
							.toArray(IContributionItem[]::new);
				}
			});
		}
		menu.add(new GroupMarker(org.eclipse.ui.IWorkbenchActionConstants.MB_ADDITIONS));
	}

	/** Actions opening the recent models, "1 city.library" and so on. */
	public List<IAction> getRecentActions() {
		List<IAction> actions = new ArrayList<>();
		if (recent != null) {
			List<URI> uris = recent.get();
			for (int i = 0; i < uris.size(); i++) {
				URI uri = uris.get(i);
				IAction action = action("&" + (i + 1) + " " + uri.lastSegment(), () -> openRecent(uri));
				action.setToolTipText(uri.isFile() ? uri.toFileString() : uri.toString());
				actions.add(action);
			}
		}
		return actions;
	}

	// --- what the actions do

	/**
	 * Asks what to do with unsaved changes, and saves them if asked to.
	 *
	 * @return whether the model may now be replaced or closed
	 */
	public boolean confirmDiscard() {
		if (!document.isOpen() || !document.isDirty()) {
			return true;
		}
		return switch (interaction.askToSave(shell.getShell(), name())) {
		case SAVE -> report(Messages.DocumentActions_saveFailed, document.save());
		case DISCARD -> true;
		case CANCEL -> false;
		};
	}

	private String name() {
		URI uri = document.getURI();
		return uri == null ? Messages.DocumentActions_model : uri.lastSegment();
	}

	private boolean report(String title, Diagnostic diagnostic) {
		if (diagnostic.getSeverity() >= Diagnostic.ERROR) {
			// The user cancelled a question partway through: there is nothing to report.
			if (diagnostic.getSeverity() != Diagnostic.CANCEL) {
				interaction.showError(shell.getShell(), title, diagnostic);
			}
			return false;
		}
		return true;
	}

	private void newDocument() {
		if (!confirmDiscard()) {
			return;
		}
		URI uri = interaction.chooseToSave(shell.getShell(), extensions, null);
		if (uri != null && report(Messages.DocumentActions_newFailed, document.createNew(uri))) {
			remember(uri);
		}
	}

	private void open() {
		if (!confirmDiscard()) {
			return;
		}
		URI uri = interaction.chooseToOpen(shell.getShell(), extensions);
		if (uri != null) {
			openAt(uri);
		}
	}

	private void openRecent(URI uri) {
		if (confirmDiscard()) {
			if (!openAt(uri) && recent != null) {
				recent.remove(uri);
			}
		}
	}

	private boolean openAt(URI uri) {
		if (report(Messages.DocumentActions_openFailed, document.open(uri))) {
			remember(uri);
			return true;
		}
		return false;
	}

	private void save() {
		saveDocument();
	}

	private void saveAs() {
		URI uri = interaction.chooseToSave(shell.getShell(), extensions, document.getURI());
		if (uri != null) {
			saveAs(uri);
		}
	}

	private void close() {
		if (confirmDiscard()) {
			document.close();
		}
	}

	private void remember(URI uri) {
		if (recent != null) {
			recent.add(uri);
		}
	}

	/** Stops following the document. */
	public void dispose() {
		if (branchActions != null) {
			branchActions.dispose();
		}
		document.removeListener(listener);
	}
}
