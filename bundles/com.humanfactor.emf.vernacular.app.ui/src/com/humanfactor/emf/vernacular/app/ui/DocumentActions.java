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

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.GroupMarker;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.window.IShellProvider;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.CompoundContributionItem;
import com.humanfactor.emf.vernacular.app.DocumentListener;
import com.humanfactor.emf.vernacular.app.Exporter;
import com.humanfactor.emf.vernacular.app.Importer;
import com.humanfactor.emf.vernacular.app.ModelDocument;
import com.humanfactor.emf.vernacular.app.ModelJobs;
import com.humanfactor.emf.vernacular.app.ui.Interaction.Answer;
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

	private final IAction newAction = action("&New...", this::newDocument);
	private final IAction openAction = action("&Open...", this::open);
	private final IAction saveAction = action("&Save", this::save);
	private final IAction saveAsAction = action("Save &As...", this::saveAs);
	private final IAction closeAction = action("&Close", this::close);
	private final IAction findAction = action("&Find...", this::find);
	private final IAction importAction = action("&Import...", this::importFile);
	private final IAction exportAction = action("&Export...", this::exportFile);
	private final List<IAction> openActions = new ArrayList<>();
	private final List<IAction> saveActions = new ArrayList<>();
	private final List<IAction> menuActions = new ArrayList<>();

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
		public void dirtyChanged(ModelDocument changed, boolean dirty) {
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
		document.addListener(listener);
		// Bindery's questions partway through an action, such as whether to upgrade an old model, are asked here.
		document.setWarningHandler(warning -> interaction.answerWarning(shell.getShell(), warning));
		// So are save participants' warnings, whichever part saves.
		document.setSaveConfirmer(warnings -> interaction.confirmSave(shell.getShell(), warnings));
		update();
	}

	/** Answers the actions' questions another way, such as in tests. */
	public DocumentActions setInteraction(Interaction interaction) {
		this.interaction = interaction;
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
	 * Saves the model, as Save does, reporting a failure.
	 *
	 * @return whether it was saved
	 */
	public boolean saveDocument() {
		return report("Save Failed", document.save());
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
		findAction.setEnabled(document.isOpen());
		importAction.setEnabled(document.isOpen() && !document.getImporters().isEmpty());
		exportAction.setEnabled(document.isOpen() && !document.getExporters().isEmpty());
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
				interaction.showError(shell.getShell(), "Import Failed", diagnostic);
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
				interaction.showError(shell.getShell(), "Export Failed", diagnostic);
			}
		}
	}

	/** Edit &gt; Find: asks what to find and lists the matches in the Find view. */
	public IAction getFindAction() {
		return findAction;
	}

	private void find() {
		if (!document.isOpen()) {
			return;
		}
		EObject selected = selectedObject();
		String label = null;
		if (selected != null) {
			AdapterFactoryLabelProvider labels = new AdapterFactoryLabelProvider(document.getLabelAdapterFactory());
			label = labels.getText(selected);
			labels.dispose();
		}
		FindDialog.Request request = interaction.askFind(shell.getShell(), label);
		if (request == null) {
			return;
		}
		EObject scope = request.inSelection() && selected != null ? selected : document.getRoot();
		// With a thread-safe model access, as transactions give, the search runs as a background job.
		ModelJobs.read(document, "Find", () -> document.getFinder().find(scope, request.query(),
				document.getLabelAdapterFactory()), shell.getShell().getDisplay()::asyncExec, result -> {
					if (!shell.getShell().isDisposed()) {
						show(result);
					}
				});
	}

	/**
	 * Searches the document from {@code scope}, which it contains, and shows
	 * the matches in the Find view, opening it if the workbench is running.
	 */
	public FindResult find(FindQuery query, EObject scope) {
		FindResult result = document.getModelAccess()
				.read(() -> document.getFinder().find(scope, query, document.getLabelAdapterFactory()));
		show(result);
		return result;
	}

	/** Shows {@code result} in the Find view, opening it if the workbench is running. */
	private void show(FindResult result) {
		IWorkbenchWindow window = PlatformUI.isWorkbenchRunning()
				? PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				: null;
		if (window != null && window.getActivePage() != null) {
			try {
				FindView view = (FindView) window.getActivePage().showView(FindView.ID);
				view.show(document, result);
			} catch (PartInitException e) {
				interaction.showError(shell.getShell(), "Find",
						new BasicDiagnostic(Diagnostic.ERROR, ModelDocument.DIAGNOSTIC_SOURCE, 0, e.getMessage(), null));
			}
		}
	}

	/** The object selected in the active part, if it is in the document. */
	private EObject selectedObject() {
		IWorkbenchWindow window = PlatformUI.isWorkbenchRunning()
				? PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				: null;
		IWorkbenchPart part = window == null || window.getActivePage() == null ? null
				: window.getActivePage().getActivePart();
		ISelectionProvider provider = part == null ? null : part.getSite().getSelectionProvider();
		if (provider != null && provider.getSelection() instanceof IStructuredSelection selection
				&& selection.getFirstElement() instanceof EObject object && document.getRoot() != null
				&& EcoreUtil.isAncestor(document.getRoot(), object)) {
			return object;
		}
		return null;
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
		case SAVE -> report("Save Failed", document.save());
		case DISCARD -> true;
		case CANCEL -> false;
		};
	}

	private String name() {
		URI uri = document.getURI();
		return uri == null ? "Model" : uri.lastSegment();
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
		if (uri != null && report("New Failed", document.createNew(uri))) {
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
		if (report("Open Failed", document.open(uri))) {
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
		if (uri != null && report("Save Failed", document.saveAs(uri))) {
			remember(uri);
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
		document.removeListener(listener);
	}
}
