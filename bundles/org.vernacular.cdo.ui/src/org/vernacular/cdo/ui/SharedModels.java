/*
 * Copyright (c) 2026 Vernacular contributors.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.vernacular.cdo.ui;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.swt.widgets.Display;
import org.vernacular.app.DocumentListener;
import org.vernacular.app.ModelDocument;
import org.vernacular.app.ui.DocumentActions;
import org.vernacular.app.ui.ModelWorkbenchAdvisor;

import com.humanfactor.bindery.core.EDocument;
import com.humanfactor.bindery.core.EDocumentEngine;
import com.humanfactor.bindery.core.EDocumentEngines;
import com.humanfactor.bindery.core.EDocumentListener;
import com.humanfactor.bindery.engine.cdo.CdoDocument;
import com.humanfactor.bindery.engine.cdo.CdoDocumentEngine;

/**
 * Shows models shared through a CDO server in a Vernacular application: each
 * object's state and locks as overlays on its icon
 * ({@link SharedStateAdapterFactory}), Commit and Rollback in the File menu
 * after Save As... and in the toolbar after Save, and File &gt; Open Shared...
 * after Open..., which asks with Bindery's location dialog.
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

	private final ModelDocument document;
	private final DocumentActions actions;
	private final Executor display;
	private final List<SharedStateAdapterFactory> layers = new CopyOnWriteArrayList<>();

	private final IAction openSharedAction = action("Open S&hared...", this::openShared);
	private final IAction commitAction = action("Co&mmit", this::commit);
	private final IAction rollbackAction = action("&Rollback", this::rollback);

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
		}
	};

	private SharedModels(ModelDocument document, DocumentActions actions, Executor display) {
		this.document = Objects.requireNonNull(document, "document");
		this.actions = Objects.requireNonNull(actions, "actions");
		this.display = Objects.requireNonNull(display, "display");
		openSharedAction.setId("org.vernacular.cdo.ui.openShared");
		commitAction.setId("org.vernacular.cdo.ui.commit");
		rollbackAction.setId("org.vernacular.cdo.ui.rollback");
		document.addLabelLayer(below -> {
			SharedStateAdapterFactory layer = new SharedStateAdapterFactory(below, document::getEDocument);
			layers.add(layer);
			return layer;
		});
		actions.addOpenAction(openSharedAction);
		actions.addSaveAction(commitAction);
		actions.addSaveAction(rollbackAction);
		document.addListener(listener);
		follow();
		update();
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

	/** The state overlay layers, one for each set of item providers below, such as to move an overlay. */
	public List<SharedStateAdapterFactory> getStateLayers() {
		return List.copyOf(layers);
	}

	/** Enables the actions from the document's state. */
	public void update() {
		boolean writable = document.isOpen() && document.isShared() && !document.isReadOnly();
		commitAction.setEnabled(writable && document.isDirty());
		rollbackAction.setEnabled(writable && document.isDirty());
		openSharedAction.setEnabled(!sharedEngines().isEmpty());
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
			actions.saveDocument();
		}
		refresh();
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
